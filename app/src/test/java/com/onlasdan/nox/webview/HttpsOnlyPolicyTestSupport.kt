package com.onlasdan.nox.webview

import com.onlasdan.nox.data.model.AdvancedSettings
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** Builds HTTPS-only test settings. */
internal fun httpsOnlyTestSettings(
    httpsOnly: Boolean = true,
    allowlist: List<String> = emptyList(),
    ignoreSsl: Boolean = false,
): NoxSettings =
    NoxSettings(
        privacy = PrivacySettings(httpsOnly = httpsOnly, httpAllowlist = allowlist),
        advanced = AdvancedSettings(ignoreSslWarnings = ignoreSsl),
    )

/** Builds the policy context of one test evaluation. */
internal fun httpsOnlyTestContext(settings: NoxSettings, onceOrigins: Set<String> = emptySet()): HttpsOnlyContext =
    HttpsOnlyContext(settings = settings, onceOrigins = onceOrigins)

/** Evaluates a main-frame URL through the policy. */
internal fun httpsOnlyEvaluate(
    url: String,
    settings: NoxSettings,
    onceOrigins: Set<String> = emptySet(),
): HttpsOnlyDecision = HttpsOnlyPolicy.evaluate(url, httpsOnlyTestContext(settings, onceOrigins))

/** Evaluates a subresource URL through the policy. */
internal fun httpsOnlyEvaluateSubresource(
    url: String,
    topLevelUrl: String?,
    settings: NoxSettings,
    onceOrigins: Set<String> = emptySet(),
): HttpsOnlyDecision =
    HttpsOnlyPolicy.evaluateSubresource(url, topLevelUrl, httpsOnlyTestContext(settings, onceOrigins))

/** Asserts that [url] is allowed and returns the resulting URL. */
internal fun httpsOnlyAllowUrl(url: String, settings: NoxSettings): String {
    val decision = httpsOnlyEvaluate(url, settings)
    assertTrue("expected allow for $url, got $decision", decision is HttpsOnlyDecision.Allow)
    return (decision as HttpsOnlyDecision.Allow).url
}

/** Asserts that [url] is allowed by the allowlist with its canonical entry. */
internal fun httpsOnlyAssertAllowlisted(
    url: String,
    settings: NoxSettings,
    entry: String,
) {
    val decision = httpsOnlyEvaluate(url, settings)
    assertEquals(HttpsOnlyDecision.Allow(url = url, transport = HttpsOnlyTransport.HTTP_ALLOWLISTED), decision)
    assertEquals(entry, HttpsOnlyOrigins.httpOriginEntry(url))
}

/** Asserts that [url] is upgraded to HTTPS. */
internal fun httpsOnlyAssertUpgraded(url: String, settings: NoxSettings) {
    val decision = httpsOnlyEvaluate(url, settings)
    assertTrue("expected upgrade for $url, got $decision", decision is HttpsOnlyDecision.Allow)
    assertEquals(HttpsOnlyTransport.HTTPS, (decision as HttpsOnlyDecision.Allow).transport)
    assertTrue(decision.url.startsWith("https://"))
}

/** Asserts that [url] is blocked for [reason]. */
internal fun httpsOnlyAssertBlocked(
    url: String,
    settings: NoxSettings,
    reason: HttpsOnlyBlockReason,
) {
    assertEquals(HttpsOnlyDecision.Block(reason), httpsOnlyEvaluate(url, settings))
}

/** Asserts that a decision is a block for [reason]. */
internal fun httpsOnlyAssertBlocked(decision: HttpsOnlyDecision, reason: HttpsOnlyBlockReason) {
    assertEquals(HttpsOnlyDecision.Block(reason), decision)
}
