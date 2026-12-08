package com.onlasdan.nox.network

import java.io.ByteArrayOutputStream
import java.net.IDN
import java.net.InetAddress
import java.net.Proxy
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HttpsURLConnection

/**
 * The dns diagnostics result.
 */
public data class DnsDiagnosticsResult(
    /**
     * The list of addresses.
     */
    val addresses: List<String>,
    /**
     * The latency ms of the dns diagnostics result.
     */
    val latencyMs: Long,
    /**
     * Whether it has used doh.
     */
    val usedDoh: Boolean,
)

/**
 * The dns over https resolver.
 */
public class DnsOverHttpsResolver {
    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long,
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    /**
     * Deletes the cache.
     */
    public fun clearCache() {
        cache.clear()
    }

    /**
     * Returns the resolve.
     * @param hostname the hostname.
     * @param dohEndpoint the doh endpoint.
     * @return the result.
     */
    public fun resolve(hostname: String, dohEndpoint: String): List<InetAddress> {
        val cleanHost = hostname.trim().trimEnd('.')
        if (cleanHost.isEmpty()) { return emptyList() }

        if (isIpLiteral(cleanHost)) {
            return listOf(InetAddress.getByName(cleanHost))
        }

        val normalizedEndpoint = dohEndpoint.trim()
        if (normalizedEndpoint.isEmpty()) {
            return InetAddress.getAllByName(cleanHost).toList()
        }

        val cacheKey = "$normalizedEndpoint|$cleanHost"
        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { entry ->
            if (entry.expiresAtMs > now && entry.addresses.isNotEmpty()) {
                return entry.addresses
            }
        }

        val dohResult =
            runCatching {
                val v4 = queryRecord(cleanHost, normalizedEndpoint, RECORD_TYPE_A)
                if (v4.first.isNotEmpty()) {
                    v4
                } else {
                    queryRecord(cleanHost, normalizedEndpoint, RECORD_TYPE_AAAA)
                }
            }.getOrNull()

        if (dohResult != null && dohResult.first.isNotEmpty()) {
            val ttlMs = dohResult.second.coerceIn(30L, 1800L) * 1000L
            cache[cacheKey] =
                CacheEntry(
                    addresses = dohResult.first,
                    expiresAtMs = now + ttlMs,
                )
            return dohResult.first
        }

        // Graceful fallback to platform resolver if DoH endpoint is unreachable
        return InetAddress.getAllByName(cleanHost).toList()
    }

    /**
     * Returns the lookup for diagnostics.
     * @param hostname the hostname.
     * @param dohEndpoint the doh endpoint.
     * @return the for diagnostics.
     */
    public fun lookupForDiagnostics(hostname: String, dohEndpoint: String?): DnsDiagnosticsResult {
        val cleanHost = hostname.trim().trimEnd('.')
        require(cleanHost.isNotEmpty()) { "Domain tidak boleh kosong." }

        val startedAt = System.nanoTime()
        val endpoint = dohEndpoint?.trim().orEmpty()
        return if (endpoint.isEmpty()) {
            val resolved = InetAddress.getAllByName(cleanHost).mapNotNull { it.hostAddress }.distinct()
            val elapsedMs = ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(1L)
            DnsDiagnosticsResult(addresses = resolved, latencyMs = elapsedMs, usedDoh = false)
        } else {
            val v4 = queryRecord(cleanHost, endpoint, RECORD_TYPE_A).first
            val combined =
                if (v4.isNotEmpty()) {
                    v4
                } else {
                    queryRecord(cleanHost, endpoint, RECORD_TYPE_AAAA).first
                }
            val ips = combined.mapNotNull { it.hostAddress }.distinct()
            check(ips.isNotEmpty()) { "Server DoH tidak mengembalikan alamat IP untuk $cleanHost." }
            val elapsedMs = ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(1L)
            DnsDiagnosticsResult(addresses = ips, latencyMs = elapsedMs, usedDoh = true)
        }
    }

    private fun queryRecord(
        hostname: String,
        dohEndpoint: String,
        recordType: Int,
    ): Pair<List<InetAddress>, Long> {
        val wireQuery = buildDnsQuery(hostname, recordType)
        val url = URL(dohEndpoint)
        val conn =
            (url.openConnection(Proxy.NO_PROXY) as? HttpsURLConnection)
                ?: throw IllegalArgumentException("Endpoint DoH harus menggunakan HTTPS.")
        return try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.useCaches = false
            conn.connectTimeout = 4500
            conn.readTimeout = 4500
            conn.setRequestProperty("Content-Type", "application/dns-message")
            conn.setRequestProperty("Accept", "application/dns-message")
            conn.setRequestProperty("User-Agent", "NoxBrowser/1.0")
            conn.outputStream.use { out ->
                out.write(wireQuery)
                out.flush()
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("DoH HTTP $code")
            }
            val responseBytes = conn.inputStream.use { it.readBytes() }
            parseDnsResponse(hostname, responseBytes)
        } finally {
            conn.disconnect()
        }
    }

    private fun buildDnsQuery(hostname: String, qType: Int): ByteArray {
        val asciiHost = IDN.toASCII(hostname)
        val out = ByteArrayOutputStream(64)
        // Header (12 bytes): ID=0, Flags=0x0100 (RD=1), QDCOUNT=1, AN/NS/AR=0
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)

        for (label in asciiHost.split('.')) {
            if (label.isEmpty()) { continue }
            val bytes = label.toByteArray(Charsets.US_ASCII)
            val len = bytes.size.coerceAtMost(63)
            out.write(len)
            out.write(bytes, 0, len)
        }
        out.write(0x00) // Root label terminator
        out.write((qType ushr 8) and 0xFF)
        out.write(qType and 0xFF)
        out.write(0x00)
        out.write(0x01) // QCLASS = IN
        return out.toByteArray()
    }

    private fun parseDnsResponse(hostname: String, data: ByteArray): Pair<List<InetAddress>, Long> {
        if (data.size < 12) { return emptyList<InetAddress>() to 60L }

        val qdCount = u16(data, 4)
        val anCount = u16(data, 6)
        var pos = 12

        repeat(qdCount) {
            pos = skipName(data, pos)
            if (pos + 4 > data.size) { return emptyList<InetAddress>() to 60L }
            pos += 4 // QTYPE + QCLASS
        }

        val addresses = mutableListOf<InetAddress>()
        var minTtl = Long.MAX_VALUE

        repeat(anCount) {
            if (pos >= data.size) { return@repeat }
            pos = skipName(data, pos)
            if (pos + 10 > data.size) { return@repeat }

            val type = u16(data, pos)
            val rrClass = u16(data, pos + 2)
            val ttl = u32(data, pos + 4)
            val rdLength = u16(data, pos + 8)
            pos += 10

            if (pos + rdLength > data.size) { return@repeat }
            if (rrClass == 1 &&
                ((type == RECORD_TYPE_A && rdLength == 4) || (type == RECORD_TYPE_AAAA && rdLength == 16))
            ) {
                val rawIp = data.copyOfRange(pos, pos + rdLength)
                runCatching {
                    InetAddress.getByAddress(hostname, rawIp)
                }.getOrNull()?.let { addr ->
                    addresses.add(addr)
                    if (ttl in 1 until minTtl) { minTtl = ttl }
                }
            }
            pos += rdLength
        }

        val effectiveTtl = if (minTtl == Long.MAX_VALUE) { 120L } else { minTtl }
        return addresses to effectiveTtl
    }

    private fun skipName(data: ByteArray, start: Int): Int {
        var pos = start
        var steps = 0
        while (pos < data.size && steps < 128) {
            steps++
            val len = data[pos].toInt() and 0xFF
            if (len == 0) { return pos + 1 }
            if ((len and 0xC0) == 0xC0) { return (pos + 2) }.coerceAtMost(data.size)
            pos += 1 + len
        }
        return data.size
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private fun u32(data: ByteArray, offset: Int): Long =
        ((data[offset].toLong() and 0xFF) shl 24) or
            ((data[offset + 1].toLong() and 0xFF) shl 16) or
            ((data[offset + 2].toLong() and 0xFF) shl 8) or
            (data[offset + 3].toLong() and 0xFF)

    private fun isIpLiteral(host: String): Boolean {
        val clean = host.removePrefix("[").removeSuffix("]")
        val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        return ipv4.matches(clean) || clean.contains(':')
    }

    public companion object {
        private const val RECORD_TYPE_A = 1
        private const val RECORD_TYPE_AAAA = 28
    }
}
