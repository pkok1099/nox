package com.onlasdan.nox.webview

private const val MAX_REDIRECT_HOPS = 16

/**
 * Per-navigation redirect bound: counts hops and rejects revisited URLs.
 *
 * The caller resets this guard when a new top-level navigation starts. A
 * redirect chain that loops or exceeds [MAX_REDIRECT_HOPS] must fail closed.
 */
internal class HttpsOnlyRedirectGuard {
    private var hops: Int = 0
    private val visited = mutableSetOf<String>()

    /** Records one redirect target. Returns false when the chain must stop. */
    internal fun accept(key: String): Boolean {
        if (key.isBlank()) {
            return false
        }
        hops += 1
        return hops <= MAX_REDIRECT_HOPS && visited.add(key)
    }
}
