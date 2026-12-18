package com.onlasdan.nox.network

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.util.Base64

private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 15_000
private const val HTTP_SUCCESS_MIN = 200
private const val HTTP_SUCCESS_MAX = 299
private const val MAX_BACKUP_BYTES = 32 * 1024 * 1024
private const val READ_BUFFER_BYTES = 8192
private const val MAX_REDIRECTS = 5
private const val HTTP_MOVED_PERMANENTLY = 301
private const val HTTP_FOUND = 302
private const val HTTP_SEE_OTHER = 303
private const val HTTP_TEMPORARY_REDIRECT = 307
private const val HTTP_PERMANENT_REDIRECT = 308
private const val METHOD_GET = "GET"
private const val METHOD_PUT = "PUT"

private val REDIRECT_STATUSES =
    setOf(
        HTTP_MOVED_PERMANENTLY,
        HTTP_FOUND,
        HTTP_SEE_OTHER,
        HTTP_TEMPORARY_REDIRECT,
        HTTP_PERMANENT_REDIRECT,
    )

/** The method, credentials, and optional body of one WebDAV request. */
internal class WebDavRequest(
    internal val method: String,
    internal val username: String,
    internal val password: String,
    internal val body: ByteArray? = null,
)

/** Either the final response or the next validated redirect target. */
private class RequestAttempt(
    val response: Pair<Int, ByteArray?>? = null,
    val redirectUrl: URL? = null,
)

/**
 * Returns whether [candidateUrl] has the same scheme, host, and effective port
 * as [currentUrl]. This keeps credentials and request bodies on one origin
 * while following redirects.
 */
internal fun isSameOriginUrl(currentUrl: URL, candidateUrl: URL): Boolean {
    val currentHost = currentUrl.host.orEmpty()
    val candidateHost = candidateUrl.host.orEmpty()
    val sameHost = currentHost.isNotBlank() && currentHost.equals(candidateHost, ignoreCase = true)
    val sameScheme = currentUrl.protocol.equals(candidateUrl.protocol, ignoreCase = true)
    val currentPort = currentUrl.port.takeIf { it != -1 } ?: currentUrl.defaultPort
    val candidatePort = candidateUrl.port.takeIf { it != -1 } ?: candidateUrl.defaultPort
    return sameHost && sameScheme && currentPort == candidatePort
}

/** Writes [body] to [conn] when the request method carries a payload. */
internal fun sendRequestBody(conn: HttpURLConnection, body: ByteArray?) {
    if (body != null) {
        conn.setFixedLengthStreamingMode(body.size)
        conn.outputStream.use { it.write(body) }
    }
}

/** Reads at most [MAX_BACKUP_BYTES] from the response, failing when exceeded. */
private fun readLimitedBody(conn: HttpURLConnection): ByteArray {
    val buffer = ByteArray(READ_BUFFER_BYTES)
    val out = ByteArrayOutputStream()
    conn.inputStream.use { input ->
        var read = input.read(buffer)
        while (read >= 0) {
            appendChunk(out, buffer, read)
            read = input.read(buffer)
        }
    }
    return out.toByteArray()
}

/** Appends one response chunk while enforcing the backup size bound. */
private fun appendChunk(
    out: ByteArrayOutputStream,
    buffer: ByteArray,
    read: Int,
) {
    if (out.size() + read > MAX_BACKUP_BYTES) {
        error("Backup WebDAV melebihi batas 32 MB.")
    }
    out.write(buffer, 0, read)
}

/** Returns the bounded body of a successful GET and null for other requests. */
internal fun readResponseBody(
    conn: HttpURLConnection,
    method: String,
    status: Int,
): ByteArray? =
    if (method == METHOD_GET && status in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
        readLimitedBody(conn)
    } else {
        null
    }

/**
 * The web dav sync client singleton.
 */
public object WebDavSyncClient {
    private const val BACKUP_FILE_NAME = "nox-sync-backup.json"

    private fun resolveTargetUrl(serverUrl: String): String {
        val clean = serverUrl.trim().removeSuffix("/")
        // Credentials and the full backup must never travel over cleartext http.
        require(clean.startsWith("https://", ignoreCase = true)) {
            "WebDAV membutuhkan URL https."
        }
        return if (clean.endsWith(".json", ignoreCase = true)) {
            clean
        } else {
            "$clean/$BACKUP_FILE_NAME"
        }
    }

    private fun authHeader(username: String, password: String): String? {
        if (username.isBlank() && password.isBlank()) {
            return null
        }
        val encoded =
            Base64.getEncoder().encodeToString(
                "$username:$password".toByteArray(Charsets.UTF_8),
            )
        return "Basic $encoded"
    }

    /**
     * Performs the upload backup operation.
     */
    public fun uploadBackup(
        serverUrl: String,
        username: String,
        password: String = "",
        jsonBody: String,
    ): Int {
        val target = resolveTargetUrl(serverUrl)
        val request = WebDavRequest(METHOD_PUT, username, password, jsonBody.toByteArray(Charsets.UTF_8))
        val (code, _) = sendRequest(target, request)
        return requireSuccessCode(code, METHOD_PUT)
    }

    /**
     * Performs the download backup operation.
     */
    public fun downloadBackup(
        serverUrl: String,
        username: String,
        password: String,
    ): String {
        val target = resolveTargetUrl(serverUrl)
        val request = WebDavRequest(METHOD_GET, username, password)
        val (code, body) = sendRequest(target, request)
        requireSuccessCode(code, METHOD_GET)
        val bytes = requireNotNull(body) { "Respons WebDAV GET kosong." }
        return bytes.toString(Charsets.UTF_8)
    }

    /**
     * Sends one WebDAV request, following only same-origin redirects while
     * keeping the method, body, and Authorization header. The initial URL must
     * already be validated by [resolveTargetUrl]; this entry point is internal
     * so the redirect policy can be exercised against a local test server.
     */
    internal fun sendRequest(initialUrl: String, request: WebDavRequest): Pair<Int, ByteArray?> {
        var currentUrl = URL(initialUrl)
        var redirects = 0
        while (true) {
            val attempt = attemptRequest(currentUrl, request, redirects)
            val redirectUrl = attempt.redirectUrl
            if (redirectUrl == null) {
                return checkNotNull(attempt.response) { "Respons WebDAV kosong." }
            }
            currentUrl = redirectUrl
            redirects++
        }
    }

    /** Performs one request attempt, returning a final response or a redirect target. */
    private fun attemptRequest(
        currentUrl: URL,
        request: WebDavRequest,
        redirects: Int,
    ): RequestAttempt {
        val conn = openConnection(currentUrl, request.method, authHeader(request.username, request.password))
        try {
            sendRequestBody(conn, request.body)
            val status = conn.responseCode
            if (status !in REDIRECT_STATUSES) {
                return RequestAttempt(response = status to readResponseBody(conn, request.method, status))
            }
            if (status == HTTP_SEE_OTHER && request.method != METHOD_GET) {
                error("WebDAV ${request.method} tidak mengikuti redirect 303 (HTTP $status).")
            }
            if (redirects >= MAX_REDIRECTS) {
                error("WebDAV ${request.method} melebihi batas $MAX_REDIRECTS redirect.")
            }
            val targetUrl = resolveRedirectTarget(currentUrl, conn.getHeaderField("Location"), status)
            return RequestAttempt(redirectUrl = targetUrl)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Opens one connection with redirects disabled, so [sendRequest] can apply
     * its own same-origin policy instead of relying on platform behavior.
     */
    private fun openConnection(
        url: URL,
        method: String,
        authorization: String?,
    ): HttpURLConnection =
        (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "NoxBrowser/1.0")
            if (method == METHOD_PUT) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            } else {
                setRequestProperty("Accept", "application/json")
            }
            if (authorization != null) {
                setRequestProperty("Authorization", authorization)
            }
        }

    /** Returns the successful status code, or throws for a non-2xx response. */
    private fun requireSuccessCode(code: Int, method: String): Int {
        if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
            error("WebDAV $method gagal (HTTP $code)")
        }
        return code
    }

    /**
     * Resolves a redirect target and rejects missing or cross-origin redirects
     * before any connection is opened.
     */
    private fun resolveRedirectTarget(
        currentUrl: URL,
        location: String?,
        status: Int,
    ): URL {
        val rawLocation = location?.trim().orEmpty()
        if (rawLocation.isEmpty()) {
            error("WebDAV redirect tanpa header Location (HTTP $status).")
        }
        val targetUrl =
            try {
                URL(currentUrl, rawLocation)
            } catch (e: MalformedURLException) {
                error("WebDAV redirect tidak valid (HTTP $status): ${e.message}")
            }
        if (!isSameOriginUrl(currentUrl, targetUrl)) {
            error("WebDAV redirect lintas-origin ditolak (HTTP $status).")
        }
        return targetUrl
    }
}
