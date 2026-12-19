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
        val normalizedEndpoint = dohEndpoint.trim()
        return when {
            cleanHost.isEmpty() -> emptyList()
            isIpLiteral(cleanHost) -> listOf(InetAddress.getByName(cleanHost))
            normalizedEndpoint.isEmpty() -> InetAddress.getAllByName(cleanHost).toList()
            else -> resolveViaDohOrFallback(cleanHost, normalizedEndpoint)
        }
    }

    /** Resolves through DoH; fails closed when DoH yields nothing instead of leaking to plaintext DNS. */
    private fun resolveViaDohOrFallback(cleanHost: String, endpoint: String): List<InetAddress> {
        val query = DohQuery(cleanHost, endpoint, "$endpoint|$cleanHost", System.currentTimeMillis())
        return cachedAddresses(query.cacheKey, query.now)
            ?: queryDohAddresses(query)
            ?: emptyList()
    }

    /** The inputs needed for one DoH query round. */
    private data class DohQuery(
        val cleanHost: String,
        val endpoint: String,
        val cacheKey: String,
        val now: Long,
    )

    /**
     * Returns the lookup for diagnostics.
     * @param hostname the hostname.
     * @param dohEndpoint the doh endpoint.
     * @return the for diagnostics.
     */
    public fun lookupForDiagnostics(hostname: String, dohEndpoint: String?): DnsDiagnosticsResult {
        val cleanHost = hostname.trim().trimEnd('.')
        requireDnsDomain(cleanHost)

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
            requireDnsAddresses(ips, cleanHost)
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
                ?: throw DnsLookupException(
                    reason = DnsLookupReason.INSECURE_ENDPOINT,
                    message = "Endpoint DoH harus menggunakan HTTPS.",
                )
        return try {
            executeDohPost(conn, hostname, wireQuery)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Posts the DNS query and parses the response.
     * @param conn the conn.
     * @param hostname the hostname.
     * @param wireQuery the wire query.
     * @return the post.
     */
    private fun executeDohPost(
        conn: HttpsURLConnection,
        hostname: String,
        wireQuery: ByteArray,
    ): Pair<List<InetAddress>, Long> {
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
            throw DnsLookupException(
                reason = DnsLookupReason.HTTP_ERROR,
                httpCode = code,
                message = "DoH HTTP $code",
            )
        }
        val responseBytes = conn.inputStream.use { it.readBytes() }
        return DnsResponseParser(hostname, responseBytes).parse()
    }

    /**
     * Returns the cached addresses for [cacheKey] when still valid.
     * @param cacheKey the cache key.
     * @param now the now.
     * @return the cached addresses, or null if none.
     */
    private fun cachedAddresses(cacheKey: String, now: Long): List<InetAddress>? {
        val entry = cache[cacheKey] ?: return null
        if (entry.expiresAtMs > now && entry.addresses.isNotEmpty()) {
            return entry.addresses
        }
        return null
    }

    /**
     * Queries DoH for the host and caches a non-empty answer.
     * @param query the query.
     * @return the doh addresses, or null if none.
     */
    private fun queryDohAddresses(query: DohQuery): List<InetAddress>? {
        val dohResult =
            runCatching {
                val v4 = queryRecord(query.cleanHost, query.endpoint, RECORD_TYPE_A)
                if (v4.first.isNotEmpty()) {
                    v4
                } else {
                    queryRecord(query.cleanHost, query.endpoint, RECORD_TYPE_AAAA)
                }
            }.getOrNull()
        if (dohResult == null || dohResult.first.isEmpty()) {
            return null
        }
        val ttlMs = dohResult.second.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS) * MILLIS_PER_SECOND
        cache[query.cacheKey] = CacheEntry(addresses = dohResult.first, expiresAtMs = query.now + ttlMs)
        return dohResult.first
    }

    private fun buildDnsQuery(hostname: String, qType: Int): ByteArray {
        val asciiHost = IDN.toASCII(hostname)
        val out = ByteArrayOutputStream(QUERY_BUFFER_INITIAL_CAPACITY)
        // Header (12 bytes): ID=0, Flags=0x0100 (RD=1), QDCOUNT=1, AN/NS/AR=0
        out.write(byteArrayOf(0x00, 0x00, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00))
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

    /**
     * Parses DNS wire-format responses into addresses and a TTL.
     */
    private class DnsResponseParser(
        private val hostname: String,
        private val data: ByteArray,
    ) {
        private data class AnswerRead(
            /**
             * The address of the answer read.
             */
            val address: InetAddress?,
            /**
             * The ttl of the answer read.
             */
            val ttl: Long,
        )

        private var pos: Int = DNS_HEADER_SIZE

        private val wire = DnsWireReader(data)

        /**
         * Parses the response into addresses and the effective TTL.
         * @return the parsed addresses and TTL.
         */
        fun parse(): Pair<List<InetAddress>, Long> {
            if (data.size < DNS_HEADER_SIZE) {
                return emptyList<InetAddress>() to DEFAULT_TTL_SECONDS
            }
            val qdCount = wire.u16(DNS_QDCOUNT_OFFSET)
            val anCount = wire.u16(DNS_ANCOUNT_OFFSET)
            val answersPos =
                skipQuestions(qdCount)
                    ?: return emptyList<InetAddress>() to DEFAULT_TTL_SECONDS
            return parseAnswers(answersPos, anCount)
        }

        /**
         * Skips the question section and returns the answers position.
         * @param qdCount the qd count.
         * @return the answers position, or null when truncated.
         */
        private fun skipQuestions(qdCount: Int): Int? {
            repeat(qdCount) {
                pos = wire.skipName(pos)
                if (pos + DNS_TYPE_CLASS_SIZE > data.size) {
                    return null
                }
                pos += DNS_TYPE_CLASS_SIZE // QTYPE + QCLASS
            }
            return pos
        }

        /**
         * Parses the answer records starting at [start].
         * @param start the start.
         * @param anCount the an count.
         * @return the parsed addresses and TTL.
         */
        private fun parseAnswers(start: Int, anCount: Int): Pair<List<InetAddress>, Long> {
            val addresses = mutableListOf<InetAddress>()
            var minTtl = Long.MAX_VALUE
            pos = start
            var remainingAnswers = anCount
            while (remainingAnswers-- > 0) {
                minTtl = accumulateAnswer(readAnswer(), addresses, minTtl)
            }
            val effectiveTtl =
                if (minTtl == Long.MAX_VALUE) {
                    FALLBACK_TTL_SECONDS
                } else {
                    minTtl
                }
            return addresses to effectiveTtl
        }

        /**
         * Adds one parsed answer address to [addresses] and folds its TTL into [minTtl].
         * @param read the read answer, or null when truncated.
         * @param addresses the collected addresses.
         * @param minTtl the smallest TTL seen so far.
         * @return the updated smallest TTL.
         */
        private fun accumulateAnswer(
            read: AnswerRead?,
            addresses: MutableList<InetAddress>,
            minTtl: Long,
        ): Long {
            val address = read?.address ?: return minTtl
            addresses.add(address)
            return if (read.ttl in 1 until minTtl) {
                read.ttl
            } else {
                minTtl
            }
        }

        /**
         * Reads one answer record at the current position.
         * @return the answer, or null when truncated.
         */
        private fun readAnswer(): AnswerRead? {
            if (pos >= data.size) {
                return null
            }
            pos = wire.skipName(pos)
            return if (pos + DNS_RECORD_HEADER_SIZE > data.size) {
                null
            } else {
                readAnswerRecord()
            }
        }

        /** Reads the header and body of one answer record at the current position. */
        private fun readAnswerRecord(): AnswerRead? {
            val type = wire.u16(pos)
            val rrClass = wire.u16(pos + 2)
            val ttl = wire.u32(pos + DNS_TYPE_CLASS_SIZE)
            val rdLength = wire.u16(pos + DNS_RDLENGTH_OFFSET)
            pos += DNS_RECORD_HEADER_SIZE
            return if (pos + rdLength > data.size) {
                null
            } else {
                val address = readAddress(type, rrClass, rdLength)
                pos += rdLength
                AnswerRead(address = address, ttl = ttl)
            }
        }

        /**
         * Reads the record address when it holds an A or AAAA record.
         * @param type the type.
         * @param rrClass the rr class.
         * @param rdLength the rd length.
         * @return the address, or null if none.
         */
        private fun readAddress(
            type: Int,
            rrClass: Int,
            rdLength: Int,
        ): InetAddress? {
            if (!isAddressRecord(type, rrClass, rdLength)) {
                return null
            }
            val rawIp = data.copyOfRange(pos, pos + rdLength)
            return runCatching { InetAddress.getByAddress(hostname, rawIp) }.getOrNull()
        }

        /**
         * Returns whether the record holds an A or AAAA address in the IN class.
         * @param type the type.
         * @param rrClass the rr class.
         * @param rdLength the rd length.
         * @return whether it is an address record.
         */
        private fun isAddressRecord(
            type: Int,
            rrClass: Int,
            rdLength: Int,
        ): Boolean {
            if (rrClass != 1) {
                return false
            }
            val isIpv4Record = type == RECORD_TYPE_A && rdLength == IPV4_ADDRESS_LENGTH
            val isIpv6Record = type == RECORD_TYPE_AAAA && rdLength == IPV6_ADDRESS_LENGTH
            return isIpv4Record || isIpv6Record
        }
    }

    /** Reads big-endian values and domain names from a DNS wire-format buffer. */
    private class DnsWireReader(private val data: ByteArray) {
        /**
         * Reads a big-endian unsigned 16-bit value at [offset].
         * @param offset the offset.
         * @return the value.
         */
        fun u16(offset: Int): Int =
            ((data[offset].toInt() and BYTE_MASK) shl BYTE_SHIFT) or (data[offset + 1].toInt() and BYTE_MASK)

        /**
         * Reads a big-endian unsigned 32-bit value at [offset].
         * @param offset the offset.
         * @return the value.
         */
        fun u32(offset: Int): Long =
            ((data[offset].toLong() and BYTE_MASK.toLong()) shl BYTE_SHIFT_24) or
                ((data[offset + 1].toLong() and BYTE_MASK.toLong()) shl BYTE_SHIFT_16) or
                ((data[offset + 2].toLong() and BYTE_MASK.toLong()) shl BYTE_SHIFT) or
                (data[offset + LAST_BYTE_OFFSET].toLong() and BYTE_MASK.toLong())

        /**
         * Skips a domain name starting at [start].
         * @param start the start.
         * @return the position after the name.
         */
        fun skipName(start: Int): Int {
            var current = start
            var steps = 0
            var result = data.size
            while (current < data.size && steps < MAX_COMPRESSION_STEPS) {
                steps++
                val len = data[current].toInt() and BYTE_MASK
                val terminalResult =
                    if (len == 0) {
                        current + 1
                    } else if ((len and DNS_COMPRESSION_MASK) == DNS_COMPRESSION_MASK) {
                        (current + 2).coerceAtMost(data.size)
                    } else {
                        null
                    }
                if (terminalResult != null) {
                    result = terminalResult
                    break
                }
                current += 1 + len
            }
            return result
        }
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

/** Returns whether [host] is an IP literal (IPv4 or IPv6). */
internal fun isIpLiteral(host: String): Boolean {
    val clean = host.removePrefix("[").removeSuffix("]")
    val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    return ipv4.matches(clean) || clean.contains(':')
}

/** Rejects an empty DNS domain before any lookup. */
internal fun requireDnsDomain(domain: String) {
    if (domain.isEmpty()) {
        throw DnsLookupException(
            reason = DnsLookupReason.EMPTY_DOMAIN,
            message = "Domain tidak boleh kosong.",
        )
    }
}

/** Rejects an empty DoH answer for [host]. */
internal fun requireDnsAddresses(ips: List<String>, host: String) {
    if (ips.isEmpty()) {
        throw DnsLookupException(
            reason = DnsLookupReason.NO_ADDRESSES,
            message = "Server DoH tidak mengembalikan alamat IP untuk $host.",
        )
    }
}
