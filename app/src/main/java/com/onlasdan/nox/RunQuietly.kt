package com.onlasdan.nox

/**
 * Runs [block], silently ignoring any [Throwable] it throws.
 *
 * Drop-in replacement for a statement-position `runCatching { ... }` whose result
 * is unused (Kotlin 2.5 warns on that under `-Werror`), without the extra nesting
 * level a `try`/`catch` would add inside already-deep functions.
 */
internal inline fun runQuietly(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {
    }
}
