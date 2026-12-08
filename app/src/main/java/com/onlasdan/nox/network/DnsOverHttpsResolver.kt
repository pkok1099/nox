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
        /**
         * The addresses of the cache entry.
         */
        val addresses: List<InetAddress>,
        /**
         * The expires at ms of the cache entry.
         */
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
        if (cleanHost.isEmpty()) {
            return emptyList()
        }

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
            val ttlMs = dohResult.second.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS) * MILLIS_PER_SECOND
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
            val elapsedMs = ((System.nanoTime() - startedAt) / NANOS_PER_MILLISECOND).coerceAtLeast(1L)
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
            val elapsedMs = ((System.nanoTime() - startedAt) / NANOS_PER_MILLISECOND).coerceAtLeast(1L)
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
            conn.connectTimeout = DOH_TIMEOUT_MS
            conn.readTimeout = DOH_TIMEOUT_MS
            conn.setRequestProperty("Content-Type", "application/dns-message")
            conn.setRequestProperty("Accept", "application/dns-message")
            conn.setRequestProperty("User-Agent", "NoxBrowser/1.0")
            conn.outputStream.use { out ->
                out.write(wireQuery)
                out.flush()
            }
            val code = conn.responseCode
            if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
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
        val out = ByteArrayOutputStream(QUERY_BUFFER_INITIAL_CAPACITY)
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
            if (label.isEmpty()) {
                continue
            }
            val bytes = label.toByteArray(Charsets.US_ASCII)
            val len = bytes.size.coerceAtMost(MAX_LABEL_LENGTH)
            out.write(len)
            out.write(bytes, 0, len)
        }
        out.write(0x00) // Root label terminator
        out.write((qType ushr BYTE_SHIFT) and BYTE_MASK)
        out.write(qType and BYTE_MASK)
        out.write(0x00)
        out.write(0x01) // QCLASS = IN
        return out.toByteArray()
    }

    private fun parseDnsResponse(hostname: String, data: ByteArray): Pair<List<InetAddress>, Long> {
        if (data.size < DNS_HEADER_SIZE) {
            return emptyList<InetAddress>() to DEFAULT_TTL_SECONDS
        }

        val qdCount = u16(data, DNS_QDCOUNT_OFFSET)
        val anCount = u16(data, DNS_ANCOUNT_OFFSET)
        var pos = DNS_HEADER_SIZE

        repeat(qdCount) {
            pos = skipName(data, pos)
            if (pos + DNS_TYPE_CLASS_SIZE > data.size) {
                return emptyList<InetAddress>() to DEFAULT_TTL_SECONDS
            }
            pos += DNS_TYPE_CLASS_SIZE // QTYPE + QCLASS
        }

        val addresses = mutableListOf<InetAddress>()
        var minTtl = Long.MAX_VALUE

        repeat(anCount) {
            if (pos >= data.size) {
                return@repeat
            }
            pos = skipName(data, pos)
            if (pos + DNS_RECORD_HEADER_SIZE > data.size) {
                return@repeat
            }

            val type = u16(data, pos)
            val rrClass = u16(data, pos + 2)
            val ttl = u32(data, pos + DNS_TYPE_CLASS_SIZE)
            val rdLength = u16(data, pos + DNS_RDLENGTH_OFFSET)
            pos += DNS_RECORD_HEADER_SIZE

            if (pos + rdLength > data.size) {
                return@repeat
            }
            if (rrClass == 1 &&
                (
                    (type == RECORD_TYPE_A && rdLength == IPV4_ADDRESS_LENGTH) ||
                        (type == RECORD_TYPE_AAAA && rdLength == IPV6_ADDRESS_LENGTH)
                )
            ) {
                val rawIp = data.copyOfRange(pos, pos + rdLength)
                runCatching {
                    InetAddress.getByAddress(hostname, rawIp)
                }.getOrNull()?.let { addr ->
                    addresses.add(addr)
                    if (ttl in 1 until minTtl) {
                        minTtl = ttl
                    }
                }
            }
            pos += rdLength
        }

        val effectiveTtl =
            if (minTtl == Long.MAX_VALUE) {
                FALLBACK_TTL_SECONDS
            } else {
                minTtl
            }
        return addresses to effectiveTtl
    }

    private fun skipName(data: ByteArray, start: Int): Int {
        var pos = start
        var steps = 0
        while (pos < data.size && steps < MAX_COMPRESSION_STEPS) {
            steps++
            val len = data[pos].toInt() and BYTE_MASK
            if (len == 0) {
                return pos + 1
            }
            if ((len and DNS_COMPRESSION_MASK) == DNS_COMPRESSION_MASK) {
                return (pos + 2).coerceAtMost(data.size)
            }
            pos += 1 + len
        }
        return data.size
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and BYTE_MASK) shl BYTE_SHIFT) or (data[offset + 1].toInt() and BYTE_MASK)

    private fun u32(data: ByteArray, offset: Int): Long =
        ((data[offset].toLong() and BYTE_MASK.toLong()) shl BYTE_SHIFT_24) or
            ((data[offset + 1].toLong() and BYTE_MASK.toLong()) shl BYTE_SHIFT_16) or
            ((data[offset + 2].toLong() and BYTE_MASK.toLong()) shl BYTE_SHIFT) or
            (data[offset + LAST_BYTE_OFFSET].toLong() and BYTE_MASK.toLong())

    private fun isIpLiteral(host: String): Boolean {
        val clean = host.removePrefix("[").removeSuffix("]")
        val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        return ipv4.matches(clean) || clean.contains(':')
    }

    /**
     * The companion object.
     */
    public companion object {
        private const val RECORD_TYPE_A = 1
        private const val RECORD_TYPE_AAAA = 28
        private const val MIN_TTL_SECONDS = 30L
        private const val MAX_TTL_SECONDS = 1800L
        private const val MILLIS_PER_SECOND = 1000L
        private const val NANOS_PER_MILLISECOND = 1_000_000L
        private const val DOH_TIMEOUT_MS = 4500
        private const val HTTP_SUCCESS_MIN = 200
        private const val HTTP_SUCCESS_MAX = 299
        private const val QUERY_BUFFER_INITIAL_CAPACITY = 64
        private const val MAX_LABEL_LENGTH = 63
        private const val BYTE_SHIFT = 8
        private const val BYTE_SHIFT_16 = 16
        private const val BYTE_SHIFT_24 = 24
        private const val BYTE_MASK = 0xFF
        private const val DNS_HEADER_SIZE = 12
        private const val DEFAULT_TTL_SECONDS = 60L
        private const val FALLBACK_TTL_SECONDS = 120L
        private const val DNS_QDCOUNT_OFFSET = 4
        private const val DNS_ANCOUNT_OFFSET = 6
        private const val DNS_TYPE_CLASS_SIZE = 4
        private const val DNS_RECORD_HEADER_SIZE = 10
        private const val DNS_RDLENGTH_OFFSET = 8
        private const val IPV4_ADDRESS_LENGTH = 4
        private const val IPV6_ADDRESS_LENGTH = 16
        private const val MAX_COMPRESSION_STEPS = 128
        private const val DNS_COMPRESSION_MASK = 0xC0
        private const val LAST_BYTE_OFFSET = 3
    }
}
