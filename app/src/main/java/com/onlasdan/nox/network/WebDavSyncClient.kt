package com.onlasdan.nox.network

import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL

private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 15_000
private const val HTTP_SUCCESS_MIN = 200
private const val HTTP_SUCCESS_MAX = 299
private const val MAX_BACKUP_BYTES = 32 * 1024 * 1024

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

    private fun authHeader(username: String, password: String): String {
        val token =
            Base64.encodeToString(
                "$username:$password".toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP,
            )
        return "Basic $token"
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
        val conn = openUploadConnection(target, username, password)
        try {
            return putJsonBody(conn, jsonBody)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Opens the upload connection.
     * @param target the target.
     * @param username the username.
     * @param password the password.
     * @return the upload connection.
     */
    private fun openUploadConnection(
        target: String,
        username: String,
        password: String,
    ): HttpURLConnection =
        (URL(target).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "NoxBrowser/1.0")
            if (username.isNotBlank() || password.isNotBlank()) {
                setRequestProperty("Authorization", authHeader(username, password))
            }
        }

    /**
     * Writes the JSON body and returns the response code.
     * @param conn the conn.
     * @param jsonBody the json body.
     * @return the response code.
     */
    private fun putJsonBody(conn: HttpURLConnection, jsonBody: String): Int {
        val bytes = jsonBody.toByteArray(Charsets.UTF_8)
        conn.setFixedLengthStreamingMode(bytes.size)
        conn.outputStream.use { it.write(bytes) }
        val code = conn.responseCode
        if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
            error("WebDAV PUT gagal (HTTP $code)")
        }
        return code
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
        val conn = openDownloadConnection(target, username, password)
        try {
            return readBackupBody(conn)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Opens the download connection.
     * @param target the target.
     * @param username the username.
     * @param password the password.
     * @return the download connection.
     */
    private fun openDownloadConnection(
        target: String,
        username: String,
        password: String,
    ): HttpURLConnection =
        (URL(target).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NoxBrowser/1.0")
            if (username.isNotBlank() || password.isNotBlank()) {
                setRequestProperty("Authorization", authHeader(username, password))
            }
        }

    /**
     * Reads the backup body and returns it.
     * @param conn the conn.
     * @return the backup body.
     */
    private fun readBackupBody(conn: HttpURLConnection): String {
        val code = conn.responseCode
        if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
            error("WebDAV GET gagal (HTTP $code)")
        }
        // Bound the read so a huge or length-spoofed response cannot exhaust memory.
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        conn.inputStream.use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) {
                    break
                }
                if (out.size() + read > MAX_BACKUP_BYTES) {
                    error("Backup WebDAV melebihi batas 32 MB.")
                }
                out.write(buffer, 0, read)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
