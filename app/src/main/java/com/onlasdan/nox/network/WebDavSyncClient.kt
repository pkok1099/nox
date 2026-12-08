package com.onlasdan.nox.network

import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 15_000
private const val HTTP_SUCCESS_MIN = 200
private const val HTTP_SUCCESS_MAX = 299


/**
 * The web dav sync client singleton.
 */
public object WebDavSyncClient {
    private const val BACKUP_FILE_NAME = "nox-sync-backup.json"

    private fun resolveTargetUrl(serverUrl: String): String {
        val clean = serverUrl.trim().removeSuffix("/")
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
        password: String,
        jsonBody: String,
    ): Int {
        val target = resolveTargetUrl(serverUrl)
        val conn =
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
        try {
            val bytes = jsonBody.toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                throw IllegalStateException("WebDAV PUT gagal (HTTP $code)")
            }
            return code
        } finally {
            conn.disconnect()
        }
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
        val conn =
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
        try {
            val code = conn.responseCode
            if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                throw IllegalStateException("WebDAV GET gagal (HTTP $code)")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
