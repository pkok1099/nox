package com.onlasdan.nox.network

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.net.URI
import java.net.URL
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

private const val LOOPBACK_HOST = "127.0.0.1"
private const val USER = "alice"
private const val PASSWORD = "s3cret"
private const val BACKUP_JSON = "{\"backup\":true}"

/** Parses a URL without the deprecated JDK URL constructors. */
private fun testUrl(spec: String): URL = URI(spec).toURL()

/** Starts a local HTTP server whose handler runs for every request. */
private fun startServer(handler: (HttpExchange) -> Unit): HttpServer {
    val server = HttpServer.create(InetSocketAddress(LOOPBACK_HOST, 0), 0)
    server.createContext("/") { exchange ->
        try {
            handler(exchange)
        } finally {
            exchange.close()
        }
    }
    server.start()
    return server
}

/** Writes a complete response, or a bodyless response when [body] is null. */
private fun respond(
    exchange: HttpExchange,
    status: Int,
    body: String? = null,
) {
    if (body == null) {
        exchange.sendResponseHeaders(status, -1)
        return
    }
    val bytes = body.toByteArray(Charsets.UTF_8)
    exchange.sendResponseHeaders(status, bytes.size.toLong())
    exchange.responseBody.use { it.write(bytes) }
}

/** Writes a redirect response pointing at [location]. */
private fun respondRedirect(
    exchange: HttpExchange,
    status: Int,
    location: String,
) {
    exchange.responseHeaders.add("Location", location)
    exchange.sendResponseHeaders(status, -1)
}

/** Builds the Basic authorization value the client should send. */
private fun basicAuth(username: String, password: String): String {
    val token = Base64.getEncoder().encodeToString("$username:$password".toByteArray(Charsets.UTF_8))
    return "Basic $token"
}

/** Asserts a redirect to another origin is rejected before being followed. */
private fun assertRedirectRejected(originUrl: String, request: WebDavRequest) {
    val error = runCatching { WebDavSyncClient.sendRequest(originUrl, request) }.exceptionOrNull()
    assertTrue(error is IllegalStateException)
    assertTrue(error?.message?.contains("lintas-origin") == true)
}

/** Starts a server that records any request and always answers 200. */
private fun startAttackerServer(requests: AtomicInteger, authorization: AtomicReference<String?>): HttpServer =
    startServer { exchange ->
        exchange.requestBody.use { it.readAllBytes() }
        requests.incrementAndGet()
        authorization.set(exchange.requestHeaders.getFirst("Authorization"))
        respond(exchange, 200, "attacker")
    }

/** Starts a server that redirects every request to [targetUrl]. */
private fun startRedirectServer(targetUrl: String): HttpServer =
    startServer { exchange ->
        exchange.requestBody.use { it.readAllBytes() }
        respondRedirect(exchange, 302, targetUrl)
    }

/** Request headers and bodies recorded by the same-origin redirect server. */
private class RecordedRequests {
    val authByPath = ConcurrentHashMap<String, String>()
    val methodByPath = ConcurrentHashMap<String, String>()
    val bodyByPath = ConcurrentHashMap<String, String>()

    /** Records one request against its path. */
    fun record(exchange: HttpExchange) {
        val path = exchange.requestURI.path
        authByPath[path] = exchange.requestHeaders.getFirst("Authorization").orEmpty()
        methodByPath[path] = exchange.requestMethod
        bodyByPath[path] = exchange.requestBody.use { it.readAllBytes().toString(Charsets.UTF_8) }
    }
}

/** Starts a server that redirects GET and PUT start paths to their final paths. */
private fun startSameOriginServer(status: Int, recorded: RecordedRequests): HttpServer =
    startServer { exchange ->
        val path = exchange.requestURI.path
        recorded.record(exchange)
        when {
            path == "/get-start.json" -> respondRedirect(exchange, status, "/get-final.json")
            path == "/get-final.json" -> respond(exchange, 200, "backup-json")
            path == "/put-start.json" -> respondRedirect(exchange, status, "/put-final.json")
            path == "/put-final.json" -> respond(exchange, 200, "created")
            else -> respond(exchange, 404, "not found")
        }
    }

/**
 * Tests that WebDAV redirects keep the Authorization header on the original
 * origin and never follow cross-origin or scheme-changing targets.
 */
public class WebDavSyncClientRedirectTest {
    /** Verifies a cross-host redirect is rejected before the attacker is contacted. */
    @Test
    public fun `cross-host redirect is rejected and authorization never reaches the other host`() {
        val attackerRequests = AtomicInteger()
        val attackerAuthorization = AtomicReference<String?>()
        val attacker = startAttackerServer(attackerRequests, attackerAuthorization)
        val attackerUrl = "http://localhost:${attacker.address.port}/nox-sync-backup.json"
        val origin = startRedirectServer(attackerUrl)
        try {
            val originUrl = "http://$LOOPBACK_HOST:${origin.address.port}/nox-sync-backup.json"
            assertRedirectRejected(originUrl, WebDavRequest("GET", USER, PASSWORD))
            assertRedirectRejected(
                originUrl,
                WebDavRequest("PUT", USER, PASSWORD, BACKUP_JSON.toByteArray(Charsets.UTF_8)),
            )
            assertEquals(0, attackerRequests.get())
            assertNull(attackerAuthorization.get())
        } finally {
            attacker.stop(0)
            origin.stop(0)
        }
    }

    /** Verifies same-origin 301/302/307/308 redirects keep auth and method for GET and PUT. */
    @Test
    public fun `same-origin redirects preserve authorization and method for get and put`() {
        for (status in listOf(301, 302, 307, 308)) {
            assertSameOriginRedirect(status)
        }
    }

    /** Verifies scheme downgrades, host changes, and port changes are not same-origin. */
    @Test
    public fun `isSameOriginUrl rejects downgrade cross-host and port changes`() {
        assertTrue(isSameOriginUrl(testUrl("https://site.example/a"), testUrl("https://site.example/b")))
        assertTrue(isSameOriginUrl(testUrl("https://site.example/"), testUrl("https://site.example:443/b")))
        assertFalse(isSameOriginUrl(testUrl("https://site.example/"), testUrl("http://site.example/b")))
        assertFalse(isSameOriginUrl(testUrl("https://site.example/"), testUrl("https://evil.example/b")))
        assertFalse(isSameOriginUrl(testUrl("https://site.example/"), testUrl("https://site.example:8443/b")))
        assertFalse(isSameOriginUrl(testUrl("http://site.example/"), testUrl("https://site.example/b")))
    }

    /** Verifies the manual redirect loop stops at the configured maximum. */
    @Test
    public fun `redirect loop is bounded`() {
        val requests = AtomicInteger()
        val server =
            startServer { exchange ->
                exchange.requestBody.use { it.readAllBytes() }
                requests.incrementAndGet()
                respondRedirect(exchange, 302, "/loop.json")
            }
        try {
            val error =
                runCatching {
                    WebDavSyncClient.sendRequest(
                        "http://$LOOPBACK_HOST:${server.address.port}/loop.json",
                        WebDavRequest("GET", USER, PASSWORD),
                    )
                }.exceptionOrNull()
            assertTrue(error is IllegalStateException)
            assertTrue(error?.message?.contains("redirect") == true)
            assertEquals(6, requests.get())
        } finally {
            server.stop(0)
        }
    }

    /** Exercises GET and PUT through one same-origin redirect status. */
    private fun assertSameOriginRedirect(status: Int) {
        val recorded = RecordedRequests()
        val server = startSameOriginServer(status, recorded)
        try {
            val base = "http://$LOOPBACK_HOST:${server.address.port}"
            val (getCode, getBody) =
                WebDavSyncClient.sendRequest("$base/get-start.json", WebDavRequest("GET", USER, PASSWORD))
            assertEquals(200, getCode)
            assertEquals("backup-json", getBody?.toString(Charsets.UTF_8))

            val (putCode, putBody) =
                WebDavSyncClient.sendRequest(
                    "$base/put-start.json",
                    WebDavRequest("PUT", USER, PASSWORD, BACKUP_JSON.toByteArray(Charsets.UTF_8)),
                )
            assertEquals(200, putCode)
            assertNull(putBody)
            assertRedirectAuthAndMethod(recorded)
        } finally {
            server.stop(0)
        }
    }

    /** Asserts both redirect hops kept the expected credentials, method, and body. */
    private fun assertRedirectAuthAndMethod(recorded: RecordedRequests) {
        val expectedAuth = basicAuth(USER, PASSWORD)
        assertEquals(expectedAuth, recorded.authByPath["/get-start.json"])
        assertEquals(expectedAuth, recorded.authByPath["/get-final.json"])
        assertEquals("GET", recorded.methodByPath["/get-final.json"])
        assertEquals(expectedAuth, recorded.authByPath["/put-start.json"])
        assertEquals(expectedAuth, recorded.authByPath["/put-final.json"])
        assertEquals("PUT", recorded.methodByPath["/put-final.json"])
        assertEquals(BACKUP_JSON, recorded.bodyByPath["/put-final.json"])
    }
}
