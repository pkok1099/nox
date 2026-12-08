package com.onlasdan.nox.network

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Duplicated string literals extracted as constants. */
private const val HTTP_REASON_BAD_REQUEST = "Bad Request"

private const val LOOPBACK_FIRST_OCTET: Byte = 127

private const val SERVER_BACKLOG = 64
private const val SOCKET_TIMEOUT_MS = 30_000
private const val MIN_REQUEST_PARTS = 3
private const val HTTP_BAD_REQUEST = 400
private const val DEFAULT_HTTP_PORT = 80
private const val CONNECT_TIMEOUT_MS = 8000
private const val BUFFER_SIZE_KB = 16
private const val BYTES_PER_KB = 1024
private const val INITIAL_OUTPUT_BUFFER_SIZE = 128
private const val MAX_RESPONSE_BUFFER_SIZE = 8192

/**
 * The local doh proxy server.
 */
public class LocalDohProxyServer(private val resolver: DnsOverHttpsResolver = DnsOverHttpsResolver()) {
    private val controlExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val clientExecutor: ExecutorService = Executors.newCachedThreadPool()
    private val requestHandler = DohProxyRequestHandler(resolver, clientExecutor)
    private val running = AtomicBoolean(false)

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var activeDohEndpoint: String = ""

    /**
     * Starts the or update.
     * @param dohEndpoint the doh endpoint.
     * @param onReady the on ready.
     */
    public fun startOrUpdate(dohEndpoint: String, onReady: (Int) -> Unit) {
        val cleanEndpoint = dohEndpoint.trim()
        if (cleanEndpoint.isEmpty()) {
            stop()
            return
        }
        controlExecutor.execute { startOrUpdateOnControlThread(cleanEndpoint, onReady) }
    }

    /** Applies an endpoint change and (re)binds the loopback server on the control thread. */
    private fun startOrUpdateOnControlThread(cleanEndpoint: String, onReady: (Int) -> Unit) {
        if (activeDohEndpoint != cleanEndpoint) {
            resolver.clearCache()
            activeDohEndpoint = cleanEndpoint
        }
        val existing = serverSocket
        if (isServerRunning(existing)) {
            existing?.let { onReady(it.localPort) }
        } else {
            bindAndStart(onReady)
        }
    }

    /** Returns whether [server] is bound, open, and accepting clients. */
    private fun isServerRunning(server: ServerSocket?): Boolean = server != null && !server.isClosed && running.get()

    /** Binds a fresh loopback server and starts accepting clients on it. */
    private fun bindAndStart(onReady: (Int) -> Unit) {
        val bound = bindLoopbackServer() ?: return
        serverSocket = bound
        running.set(true)
        startAcceptLoop(bound, running) { client -> clientExecutor.execute { handleClient(client) } }
        onReady(bound.localPort)
    }

    /**
     * Stops.
     */
    public fun stop() {
        controlExecutor.execute {
            running.set(false)
            activeDohEndpoint = ""
            try {
                serverSocket?.close()
            } catch (_: Throwable) {
            }
            serverSocket = null
        }
    }

    /**
     * Shutdowns.
     */
    public fun shutdown() {
        running.set(false)
        activeDohEndpoint = ""
        try {
            serverSocket?.close()
        } catch (_: Throwable) {
        }
        serverSocket = null
        controlExecutor.shutdownNow()
        clientExecutor.shutdownNow()
    }

    private fun handleClient(client: Socket) {
        /**
         * The remote of the local doh proxy server.
         */
        var remote: Socket? = null
        try {
            client.soTimeout = SOCKET_TIMEOUT_MS
            remote = requestHandler.serveRequest(client) { activeDohEndpoint }
        } catch (_: Exception) {
            try {
                remote?.close()
            } catch (_: Throwable) {
            }
            try {
                client.close()
            } catch (_: Throwable) {
            }
        }
    }
}

/** The socket and output of one proxied client, with its captured DoH endpoint. */
private data class RequestContext(
    val client: Socket,
    val clientOut: OutputStream,
    val endpoint: String,
)

/** The parsed request line of one proxied client request. */
internal data class RequestHead(
    val method: String,
    val target: String,
    val version: String,
    val headers: List<String>,
)

/** Serves proxied client requests, resolving upstream hosts through DoH. */
private class DohProxyRequestHandler(
    private val resolver: DnsOverHttpsResolver,
    private val clientExecutor: ExecutorService,
) {
    /** Serves one client request and returns the connected remote socket, or null when rejected. */
    fun serveRequest(client: Socket, endpoint: () -> String): Socket? {
        val clientOut = client.getOutputStream()
        val request = HttpRequestReader.readHttpRequest(client)
        val parts = request?.first?.split(' ')
        return when {
            request == null -> {
                null
            }

            parts == null || parts.size < MIN_REQUEST_PARTS -> {
                rejectMalformedRequest(client, clientOut)
            }

            else -> {
                val head = RequestHead(parts[0].uppercase(), parts[1], parts[2], request.second)
                serveWithMethod(RequestContext(client, clientOut, endpoint()), head)
            }
        }
    }

    /** Writes a 400 response for a malformed request line and closes the client. */
    private fun rejectMalformedRequest(client: Socket, clientOut: OutputStream): Socket? {
        writeError(clientOut, HTTP_BAD_REQUEST, HTTP_REASON_BAD_REQUEST)
        client.close()
        return null
    }

    /** Dispatches a parsed request line to the CONNECT or plain-request handler. */
    private fun serveWithMethod(context: RequestContext, head: RequestHead): Socket? =
        if (head.method == "CONNECT") {
            serveConnect(context, head.target, head.version)
        } else {
            servePlainRequest(context, head)
        }

    /** Serves a CONNECT request: tunnels to the resolved host and relays both directions. */
    private fun serveConnect(
        context: RequestContext,
        target: String,
        version: String,
    ): Socket? {
        val (host, port) = parseHostPort(target, defaultPort = 443)
        if (host.isEmpty()) {
            writeError(context.clientOut, HTTP_BAD_REQUEST, HTTP_REASON_BAD_REQUEST)
            context.client.close()
            return null
        }
        val remote = connectResolved(host, port, context.endpoint)
        context.clientOut.write(
            "$version 200 Connection Established\r\nProxy-Agent: NoxDoH/1.0\r\n\r\n".toByteArray(
                Charsets.US_ASCII,
            ),
        )
        context.clientOut.flush()
        relayFullDuplex(context.client, remote)
        return remote
    }

    /** Serves a plain (non-CONNECT) request: forwards it upstream and relays both directions. */
    private fun servePlainRequest(context: RequestContext, head: RequestHead): Socket? {
        val uri = runCatching { URI(head.target) }.getOrNull()
        val rawHostPort = plainRequestHostPort(uri, head.headers)
        val (host, port) = parseHostPort(rawHostPort, defaultPort = 80)
        if (host.isEmpty()) {
            writeError(context.clientOut, HTTP_BAD_REQUEST, HTTP_REASON_BAD_REQUEST)
            context.client.close()
            return null
        }
        val remote = connectResolved(host, port, context.endpoint)
        val headerBlock = buildForwardedRequest(head, uri)
        relayToRemote(context.client, remote, headerBlock)
        return remote
    }

    /** Resolves the host:port of a plain request from its URI, falling back to the Host header. */
    private fun plainRequestHostPort(uri: URI?, headers: List<String>): String {
        val uriHost = uri?.host.orEmpty()
        return if (uriHost.isNotBlank()) {
            val port =
                if (uri != null && uri.port > 0) {
                    uri.port
                } else {
                    DEFAULT_HTTP_PORT
                }
            "$uriHost:$port"
        } else {
            headers
                .firstOrNull { it.startsWith("Host:", ignoreCase = true) }
                ?.substringAfter(':')
                ?.trim()
                .orEmpty()
        }
    }

    /** Writes the forwarded header block upstream and relays both directions. */
    private fun relayToRemote(
        client: Socket,
        remote: Socket,
        headerBlock: String,
    ) {
        val remoteOut = remote.getOutputStream()
        remoteOut.write(headerBlock.toByteArray(Charsets.ISO_8859_1))
        remoteOut.flush()
        relayFullDuplex(client, remote)
    }

    private fun connectResolved(
        host: String,
        port: Int,
        dohEndpoint: String,
    ): Socket {
        val addresses = resolver.resolve(host, dohEndpoint)

        /**
         * The last error of the local doh proxy server.
         */
        var lastError: Exception? = null
        for (addr in addresses) {
            val sock = Socket()
            try {
                sock.soTimeout = SOCKET_TIMEOUT_MS
                sock.connect(InetSocketAddress(addr, port), CONNECT_TIMEOUT_MS)
                return sock
            } catch (e: IOException) {
                lastError = e
                try {
                    sock.close()
                } catch (_: Throwable) {
                }
            }
        }
        throw lastError ?: error("Tidak dapat terhubung ke $host:$port")
    }

    private fun relayFullDuplex(client: Socket, remote: Socket) {
        val clientToRemote =
            clientExecutor.submit {
                pumpStream(client.getInputStream(), remote.getOutputStream())
                try {
                    remote.shutdownOutput()
                } catch (_: Throwable) {
                }
            }
        try {
            pumpStream(remote.getInputStream(), client.getOutputStream())
            try {
                client.shutdownOutput()
            } catch (_: Throwable) {
            }
        } finally {
            try {
                clientToRemote.get()
            } catch (_: Throwable) {
            }
            try {
                remote.close()
            } catch (_: Throwable) {
            }
            try {
                client.close()
            } catch (_: Throwable) {
            }
        }
    }
}

/** Binds a loopback server socket on an ephemeral port, or null when binding fails. */
internal fun bindLoopbackServer(): ServerSocket? =
    runCatching {
        val loopback = InetAddress.getByAddress(byteArrayOf(LOOPBACK_FIRST_OCTET, 0, 0, 1))
        ServerSocket(0, SERVER_BACKLOG, loopback)
    }.getOrNull()

/** Starts the daemon thread that accepts clients on the bound loopback socket. */
internal fun startAcceptLoop(
    bound: ServerSocket,
    running: AtomicBoolean,
    onClient: (Socket) -> Unit,
) {
    Thread({
        while (running.get() && !bound.isClosed) {
            val client = runCatching { bound.accept() }.getOrNull() ?: break
            onClient(client)
        }
    }, "NoxDohProxyAccept").apply {
        isDaemon = true
        start()
    }
}

/** Reads raw HTTP request lines from a client socket. */
private object HttpRequestReader {
    /**
     * Reads the request line and headers of one client request, closing the client and
     * returning null when the client sent nothing.
     */
    fun readHttpRequest(client: Socket): Pair<String, List<String>>? {
        val input = client.getInputStream()
        val requestLine = readLineRaw(input) ?: return null.also { client.close() }
        val headers = mutableListOf<String>()
        var line = readLineRaw(input)
        while (line != null && line.isNotEmpty()) {
            headers.add(line)
            line = readLineRaw(input)
        }
        return requestLine to headers
    }

    /** Reads one raw line, returning null at end-of-stream when nothing was read. */
    private fun readLineRaw(input: InputStream): String? {
        val buf = ByteArrayOutputStream(INITIAL_OUTPUT_BUFFER_SIZE)
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1 || b == '\n'.code) {
                return finishLine(b, buf, prev)
            }
            buf.write(b)
            prev = b
            if (buf.size() > MAX_RESPONSE_BUFFER_SIZE) {
                break
            }
        }
        return buf.toString(Charsets.ISO_8859_1.name())
    }

    /**
     * Returns the line buffered so far: null at end-of-stream with nothing read, otherwise
     * the buffered bytes without a trailing carriage return.
     */
    private fun finishLine(
        b: Int,
        buf: ByteArrayOutputStream,
        prev: Int,
    ): String? {
        if (b == -1) {
            return if (buf.size() == 0) {
                null
            } else {
                buf.toString(Charsets.ISO_8859_1.name())
            }
        }
        val raw = buf.toByteArray()
        val endsWithCr = prev == '\r'.code && raw.isNotEmpty()
        val end =
            if (endsWithCr) {
                raw.size - 1
            } else {
                raw.size
            }
        return String(raw, 0, end, Charsets.ISO_8859_1)
    }
}

/** Splits a host:port string, defaulting the port and returning an empty host when malformed. */
internal fun parseHostPort(hostPort: String, defaultPort: Int): Pair<String, Int> {
    val trimmed = hostPort.trim()
    if (trimmed.isEmpty()) {
        return "" to defaultPort
    }
    return if (trimmed.startsWith("[")) {
        val closeIdx = trimmed.indexOf(']')
        if (closeIdx > 1) {
            trimmed.substring(1, closeIdx) to
                (trimmed.substring(closeIdx + 1).removePrefix(":").toIntOrNull() ?: defaultPort)
        } else {
            "" to defaultPort
        }
    } else {
        val colonIdx = trimmed.lastIndexOf(':')
        if (colonIdx > 0) {
            trimmed.substring(0, colonIdx) to
                (trimmed.substring(colonIdx + 1).toIntOrNull() ?: defaultPort)
        } else {
            trimmed to defaultPort
        }
    }
}

/** Writes a minimal HTTP error response, ignoring write failures. */
internal fun writeError(
    out: OutputStream,
    code: Int,
    message: String,
) {
    try {
        out.write("HTTP/1.1 $code $message\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.flush()
    } catch (_: Throwable) {
    }
}

/** Copies bytes until end-of-stream, ignoring close or reset failures. */
internal fun pumpStream(input: InputStream, output: OutputStream) {
    val buffer = ByteArray(BUFFER_SIZE_KB * BYTES_PER_KB)
    try {
        var read = input.read(buffer)
        while (read >= 0) {
            output.write(buffer, 0, read)
            output.flush()
            read = input.read(buffer)
        }
    } catch (_: Exception) {
        // Stream closed or reset cleanly
    }
}

/** Builds the header block forwarded upstream, stripping proxy-only headers. */
internal fun buildForwardedRequest(head: RequestHead, uri: URI?): String {
    val originPath = forwardedOriginPath(uri) ?: head.target
    return buildString {
        append("${head.method} $originPath ${head.version}\r\n")
        head.headers.forEach { header ->
            val isProxyHeader =
                header.startsWith("Proxy-Connection:", ignoreCase = true) ||
                    header.startsWith("Proxy-Authorization:", ignoreCase = true)
            if (!isProxyHeader) {
                append(header).append("\r\n")
            }
        }
        append("\r\n")
    }
}

/** Builds the origin-form path (path + query) for a parsed URI, or null when unparsed. */
private fun forwardedOriginPath(uri: URI?): String? =
    uri?.let { parsedUri ->
        val path = parsedUri.rawPath.orEmpty().ifEmpty { "/" }
        val query =
            parsedUri.rawQuery
                .orEmpty()
                .takeIf { it.isNotEmpty() }
                ?.let { "?$it" }
                .orEmpty()
        "$path$query"
    }
