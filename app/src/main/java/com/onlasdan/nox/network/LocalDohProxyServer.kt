package com.onlasdan.nox.network

import java.io.ByteArrayOutputStream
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
                return@execute
            }

            val bound =
                runCatching {
                    val loopback = InetAddress.getByAddress(byteArrayOf(LOOPBACK_FIRST_OCTET, 0, 0, 1))
                    ServerSocket(0, SERVER_BACKLOG, loopback)
                }.getOrNull() ?: return@execute

            serverSocket = bound
            running.set(true)
            val port = bound.localPort

            Thread({
                while (running.get() && !bound.isClosed) {
                    val client = runCatching { bound.accept() }.getOrNull() ?: break
                    clientExecutor.execute { handleClient(client) }
                }
            }, "NoxDohProxyAccept").apply {
                isDaemon = true
                start()
            }

            onReady(port)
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
            val clientIn = client.getInputStream()
            val clientOut = client.getOutputStream()

            val requestLine =
                readLineRaw(clientIn) ?: run {
                    client.close()
                    return
                }
            val headers = mutableListOf<String>()
            while (true) {
                val line = readLineRaw(clientIn) ?: break
                if (line.isEmpty()) {
                    break
                }
                headers.add(line)
            }

            val parts = requestLine.split(' ')
            if (parts.size < MIN_REQUEST_PARTS) {
                writeError(clientOut, HTTP_BAD_REQUEST, "Bad Request")
                client.close()
                return
            }

            val method = parts[0].uppercase()
            val target = parts[1]
            val version = parts[2]
            val endpoint = activeDohEndpoint

            if (method == "CONNECT") {
                val (host, port) = parseHostPort(target, defaultPort = 443)
                if (host.isEmpty()) {
                    writeError(clientOut, HTTP_BAD_REQUEST, "Bad Request")
                    client.close()
                    return
                }
                remote = connectResolved(host, port, endpoint)
                clientOut.write(
                    "$version 200 Connection Established\r\nProxy-Agent: NoxDoH/1.0\r\n\r\n".toByteArray(
                        Charsets.US_ASCII,
                    ),
                )
                clientOut.flush()
                relayFullDuplex(client, remote)
            } else {
                val uri = runCatching { URI(target) }.getOrNull()
                val hostHeader =
                    headers
                        .firstOrNull { it.startsWith("Host:", ignoreCase = true) }
                        ?.substringAfter(':')
                        ?.trim()
                        .orEmpty()
                val rawHostPort =
                    if (!uri?.host.isNullOrBlank()) {
                        val h = uri!!.host
                        val p =
                            if (uri.port > 0) {
                                uri.port
                            } else {
                                DEFAULT_HTTP_PORT
                            }
                        "$h:$p"
                    } else {
                        hostHeader
                    }
                val (host, port) = parseHostPort(rawHostPort, defaultPort = 80)
                if (host.isEmpty()) {
                    writeError(clientOut, HTTP_BAD_REQUEST, "Bad Request")
                    client.close()
                    return
                }

                remote = connectResolved(host, port, endpoint)
                val remoteOut = remote.getOutputStream()

                val originPath =
                    if (uri != null && !uri.rawPath.isNullOrEmpty()) {
                        buildString {
                            append(uri.rawPath)
                            if (!uri.rawQuery.isNullOrEmpty()) {
                                append('?')
                                append(uri.rawQuery)
                            }
                        }
                    } else if (uri != null) {
                        if (!uri.rawQuery.isNullOrEmpty()) {
                            "/?${uri.rawQuery}"
                        } else {
                            "/"
                        }
                    } else {
                        target
                    }

                val headerBlock =
                    buildString {
                        append("$method $originPath $version\r\n")
                        headers.forEach { h ->
                            if (!h.startsWith("Proxy-Connection:", ignoreCase = true) &&
                                !h.startsWith("Proxy-Authorization:", ignoreCase = true)
                            ) {
                                append(h).append("\r\n")
                            }
                        }
                        append("\r\n")
                    }
                remoteOut.write(headerBlock.toByteArray(Charsets.ISO_8859_1))
                remoteOut.flush()
                relayFullDuplex(client, remote)
            }
        } catch (_: Exception) {
            runCatching { remote?.close() }
            runCatching { client.close() }
        }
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
            } catch (e: Exception) {
                lastError = e
                runCatching { sock.close() }
            }
        }
        throw lastError ?: IllegalStateException("Tidak dapat terhubung ke $host:$port")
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

    private fun pumpStream(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(BUFFER_SIZE_KB * BYTES_PER_KB)
        try {
            while (true) {
                val read = input.read(buffer)
                if (read < 0) {
                    break
                }
                output.write(buffer, 0, read)
                output.flush()
            }
        } catch (_: Exception) {
            // Stream closed or reset cleanly
        }
    }

    private fun readLineRaw(input: InputStream): String? {
        val buf = ByteArrayOutputStream(INITIAL_OUTPUT_BUFFER_SIZE)
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (buf.size() == 0) {
                    null
                } else {
                    buf.toString(Charsets.ISO_8859_1.name())
                }
            }
            if (b == '\n'.code) {
                val raw = buf.toByteArray()
                val end =
                    if (prev == '\r'.code && raw.isNotEmpty()) {
                        raw.size - 1
                    } else {
                        raw.size
                    }
                return String(raw, 0, end, Charsets.ISO_8859_1)
            }
            buf.write(b)
            prev = b
            if (buf.size() > MAX_RESPONSE_BUFFER_SIZE) {
                break
            }
        }
        return buf.toString(Charsets.ISO_8859_1.name())
    }

    private fun parseHostPort(hostPort: String, defaultPort: Int): Pair<String, Int> {
        val trimmed = hostPort.trim()
        if (trimmed.isEmpty()) {
            return "" to defaultPort
        }
        return if (trimmed.startsWith("[")) {
            val closeIdx = trimmed.indexOf(']')
            if (closeIdx > 1) {
                val h = trimmed.substring(1, closeIdx)
                val p = trimmed.substring(closeIdx + 1).removePrefix(":").toIntOrNull() ?: defaultPort
                h to p
            } else {
                "" to defaultPort
            }
        } else {
            val colonIdx = trimmed.lastIndexOf(':')
            if (colonIdx > 0) {
                val h = trimmed.substring(0, colonIdx)
                val p = trimmed.substring(colonIdx + 1).toIntOrNull() ?: defaultPort
                h to p
            } else {
                trimmed to defaultPort
            }
        }
    }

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
}
