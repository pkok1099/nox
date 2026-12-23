package com.onlasdan.nox.webview

/**
 * Pure IPv6 literal canonicalization for allowlist entries and redirect keys.
 *
 * It expands every accepted form to eight 16-bit groups and then compresses the
 * longest zero run, so `[0:0:0:0:0:0:0:1]` and `[::1]` compare equal without
 * any name resolution or network access. Zone identifiers (`%...`) are rejected
 * because they are interface-local and not part of a stable origin; an embedded
 * IPv4 address is only accepted in the final 32 bits, never before `::`.
 */
internal object HttpsOnlyIpv6 {
    private const val GROUP_COUNT = 8
    private const val MIN_COMPRESSED_RUN = 2
    private const val IPV4_OCTETS = 4
    private const val HEX_BASE = 16
    private const val LOW_16_MASK = 0xFFFF
    private const val SHIFT_24 = 24
    private const val SHIFT_16 = 16
    private const val SHIFT_8 = 8
    private const val MAX_SECTIONS = 2
    private val IPV4_OCTET_REGEX = Regex("^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$")
    private val HEX_GROUP_REGEX = Regex("^[0-9a-fA-F]{1,4}$")

    /** Returns the canonical compressed form of [raw], or null when it is not a valid IPv6 literal. */
    internal fun canonical(raw: String): String? {
        val sections =
            when {
                raw.isEmpty() -> {
                    null
                }

                !raw.contains(':') -> {
                    null
                }

                raw.contains('%') -> {
                    null
                }

                else -> {
                    raw.split("::")
                }
            }
        return sections?.let(::combineSections)?.let(::formatGroups)
    }

    private fun combineSections(sections: List<String>): List<Int>? {
        val combined =
            when (sections.size) {
                1 -> {
                    parseSection(sections[0])?.takeIf { it.size == GROUP_COUNT }
                }

                MAX_SECTIONS -> {
                    combineSplitSections(sections)
                }

                else -> {
                    null
                }
            }
        return combined
    }

    private fun combineSplitSections(sections: List<String>): List<Int>? {
        // An embedded IPv4 address is only the last 32 bits of the address, so
        // the section before `::` must not contain one (e.g. `1.2.3.4::1`).
        if (sections[0].contains('.')) {
            return null
        }
        val left = parseSection(sections[0]) ?: return null
        val right = parseSection(sections[1]) ?: return null
        val missing = GROUP_COUNT - left.size - right.size
        return if (missing <= 0) {
            null
        } else {
            left + List(missing) { 0 } + right
        }
    }

    private fun parseSection(section: String): List<Int>? {
        val tokens =
            if (section.isEmpty()) {
                emptyList()
            } else {
                section.split(':')
            }
        val groups = mutableListOf<Int>()
        tokens.forEachIndexed { index, token ->
            val parsed = parseToken(token, index == tokens.lastIndex)
            if (parsed == null) {
                return null
            }
            groups.addAll(parsed)
        }
        return groups
    }

    private fun parseToken(token: String, isLast: Boolean): List<Int>? =
        when {
            token.isEmpty() -> {
                null
            }

            token.contains('.') -> {
                parseEmbeddedIpv4(token, isLast)
            }

            !HEX_GROUP_REGEX.matches(token) -> {
                null
            }

            else -> {
                listOf(token.toInt(HEX_BASE))
            }
        }

    private fun parseEmbeddedIpv4(token: String, isLast: Boolean): List<Int>? =
        if (!isLast) {
            null
        } else {
            // The IPv4 value has its highest bit set for addresses >= 128.0.0.0,
            // so a signed shift would sign-extend the high 16-bit group.
            parseIpv4(token)?.let { listOf((it ushr SHIFT_16) and LOW_16_MASK, it and LOW_16_MASK) }
        }

    private fun parseIpv4(token: String): Int? {
        val parts = token.split('.')
        if (parts.size != IPV4_OCTETS || !parts.all(IPV4_OCTET_REGEX::matches)) {
            return null
        }
        val octets = parts.map { it.toInt() }
        return (octets[0] shl SHIFT_24) or
            (octets[1] shl SHIFT_16) or
            (octets[2] shl SHIFT_8) or
            octets.last()
    }

    private fun formatGroups(groups: List<Int>): String {
        val run = longestZeroRun(groups) ?: return groups.joinToString(":") { Integer.toHexString(it) }
        val before = groups.subList(0, run.first).joinToString(":") { Integer.toHexString(it) }
        val after = groups.subList(run.first + run.second, groups.size).joinToString(":") { Integer.toHexString(it) }
        return "$before::$after"
    }

    private fun longestZeroRun(groups: List<Int>): Pair<Int, Int>? {
        var best: Pair<Int, Int>? = null
        var index = 0
        while (index < groups.size) {
            val nextZero = groups.drop(index).indexOfFirst { it == 0 }
            if (nextZero < 0) {
                break
            }
            val start = index + nextZero
            val length = groups.drop(start).takeWhile { it == 0 }.count()
            if (best == null || length > best.second) {
                best = start to length
            }
            index = start + length
        }
        return best?.takeIf { it.second >= MIN_COMPRESSED_RUN }
    }
}
