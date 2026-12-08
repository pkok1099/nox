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
        controlExecutor.execute {
            if (activeDohEndpoint != cleanEndpoint) {
                resolver.clearCache()
                activeDohEndpoint = cleanEndpoint
            }
            val existing = serverSocket
            if (existing != null && !existing.isClosed && running.get()) {
                onReady(existing.localPort)
            } else {
                val bound = bindLoopbackServer()
                if (bound != null) {
                    serverSocket = bound
                    running.set(true)
                    startAcceptLoop(bound, running) { client -> clientExecutor.execute { handleClient(client) } }
                    onReady(bound.localPort)
                }
            }
        }
    }

    /**
     * Stops.
     */
    public fun stop() {
        controlExecutor.execute {
            running.set(false)
            activeDohEndpoint = ""
            runCatching { serverSocket?.close() }
            serverSocket = null
        }
    }

    /**
     * Shutdowns.
     */
    public fun shutdown() {
        running.set(false)
        activeDohEndpoint = ""
        runCatching { serverSocket?.close() }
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
            remote = serveRequest(client)
        } catch (_: Exception) {
            runCatching { remote?.close() }
            runCatching { client.close() }
        }
    }

    /** Serves one client request and returns the connected remote socket, or null when rejected. */
    private fun serveRequest(client: Socket): Socket? {
        val clientOut = client.getOutputStream()
        val request = readHttpRequest(client)
        val parts = request?.first?.split(' ')
        return when {
            request == null -> {
                null
            }

            parts == null || parts.size < MIN_REQUEST_PARTS -> {
                writeError(clientOut, HTTP_BAD_REQUEST, HTTP_REASON_BAD_REQUEST)
                client.close()
                null
            }

            else -> {
                val method = parts[0].uppercase()
                if (method == "CONNECT") {
                    serveConnect(client, clientOut, parts[1], parts[2], activeDohEndpoint)
                } else {
                    servePlainRequest(
                        client,
                        clientOut,
                        method,
                        parts[1],
                        parts[2],
                        request.second,
                        activeDohEndpoint,
                    )
                }
            }
        }
    }

    /** Serves a CONNECT request: tunnels to the resolved host and relays both directions. */
    private fun serveConnect(
        client: Socket,
        clientOut: OutputStream,
        target: String,
        version: String,
        endpoint: String,
    ): Socket? {
        val (host, port) = parseHostPort(target, defaultPort = 443)
        if (host.isEmpty()) {
            writeError(clientOut, HTTP_BAD_REQUEST, HTTP_REASON_BAD_REQUEST)
            client.close()
            return null
        }
        val remote = connectResolved(host, port, endpoint)
        clientOut.write(
            "$version 200 Connection Established\r\nProxy-Agent: NoxDoH/1.0\r\n\r\n".toByteArray(
                Charsets.US_ASCII,
            ),
        )
        clientOut.flush()
        relayFullDuplex(client, remote)
        return remote
    }

    /** Serves a plain (non-CONNECT) request: forwards it upstream and relays both directions. */
    private fun servePlainRequest(
        client: Socket,
        clientOut: OutputStream,
        method: String,
        target: String,
        version: String,
        headers: List<String>,
        endpoint: String,
    ): Socket? {
        val uri = runCatching { URI(target) }.getOrNull()
        val hostHeader =
            headers
                .firstOrNull { it.startsWith("Host:", ignoreCase = true) }
                ?.substringAfter(':')
                ?.trim()
                .orEmpty()
        val uriHost = uri?.host.orEmpty()
        val rawHostPort =
            if (uriHost.isNotBlank()) {
                val port =
                    if (uri != null && uri.port > 0) {
                        uri.port
                    } else {
                        DEFAULT_HTTP_PORT
                    }
                "$uriHost:$port"
            } else {
                hostHeader
            }
        val (host, port) = parseHostPort(rawHostPort, defaultPort = 80)
        if (host.isEmpty()) {
            writeError(clientOut, HTTP_BAD_REQUEST, HTTP_REASON_BAD_REQUEST)
            client.close()
            return null
        }
        val remote = connectResolved(host, port, endpoint)
        val remoteOut = remote.getOutputStream()
        val headerBlock = buildForwardedRequest(method, uri, target, version, headers)
        remoteOut.write(headerBlock.toByteArray(Charsets.ISO_8859_1))
        remoteOut.flush()
        relayFullDuplex(client, remote)
        return remote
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
                runCatching { sock.close() }
            }
        }
        throw lastError ?: error("Tidak dapat terhubung ke $host:$port")
    }

    private fun relayFullDuplex(client: Socket, remote: Socket) {
        val clientToRemote =
            clientExecutor.submit {
                pumpStream(client.getInputStream(), remote.getOutputStream())
                runCatching { remote.shutdownOutput() }
            }
        try {
            pumpStream(remote.getInputStream(), client.getOutputStream())
            runCatching { client.shutdownOutput() }
        } finally {
            runCatching { clientToRemote.get() }
            runCatching { remote.close() }
            runCatching { client.close() }
        }
    }
}

/** Binds a loopback server socket on an ephemeral port, or null when binding fails. */
private fun bindLoopbackServer(): ServerSocket? =
    runCatching {
        val loopback = InetAddress.getByAddress(byteArrayOf(LOOPBACK_FIRST_OCTET, 0, 0, 1))
        ServerSocket(0, SERVER_BACKLOG, loopback)
    }.getOrNull()

/** Starts the daemon thread that accepts clients on the bound loopback socket. */
private fun startAcceptLoop(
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

/**
 * Reads the request line and headers of one client request, closing the client and
 * returning null when the client sent nothing.
 */
private fun readHttpRequest(client: Socket): Pair<String, List<String>>? {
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

/** Splits a host:port string, defaulting the port and returning an empty host when malformed. */
private fun parseHostPort(hostPort: String, defaultPort: Int): Pair<String, Int> {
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
private fun writeError(
    out: OutputStream,
    code: Int,
    message: String,
) {
    runCatching {
        out.write("HTTP/1.1 $code $message\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.flush()
    }
}

/** Copies bytes until end-of-stream, ignoring close or reset failures. */
private fun pumpStream(input: InputStream, output: OutputStream) {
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
private fun buildForwardedRequest(
    method: String,
    uri: URI?,
    target: String,
    version: String,
    headers: List<String>,
): String {
    val originPath =
        uri?.let { parsedUri ->
            val path = parsedUri.rawPath.orEmpty().ifEmpty { "/" }
            val query =
                parsedUri.rawQuery
                    .orEmpty()
                    .takeIf { it.isNotEmpty() }
                    ?.let { "?$it" }
                    .orEmpty()
            "$path$query"
        } ?: target
    return buildString {
        append("$method $originPath $version\r\n")
        headers.forEach { header ->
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
