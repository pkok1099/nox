package com.onlasdan.nox.webview

private const val HTTPS_SCHEME = "https"

/**
 * Pure, deterministic HTTPS-only policy for main-frame and subresource requests.
 *
 * The policy never fetches, probes or repairs a URL. It validates the input,
 * applies the exact-origin allowlist, upgrades only conservative public HTTP
 * hosts on the default port, and fails closed on userinfo, malformed URLs,
 * dangerous schemes and unresolved redirect loops.
 */
internal object HttpsOnlyPolicy {
    /** Evaluates a main-frame navigation. */
    internal fun evaluate(url: String, context: HttpsOnlyContext): HttpsOnlyDecision {
        val scheme = HttpsOnlyUrlParser.scheme(url)
        return when {
            !context.settings.privacy.httpsOnly -> HttpsOnlyDecision.PassThrough
            scheme == null -> HttpsOnlyDecision.Block(HttpsOnlyBlockReason.MALFORMED)
            !HttpsOnlyUrlParser.isWebScheme(scheme) -> nonWebSchemeDecision(scheme)
            else -> evaluateWeb(url, context)
        }
    }

    /** Evaluates a subresource of [topLevelUrl]. HTTP is only allowed same-origin on an allowed page. */
    internal fun evaluateSubresource(
        url: String,
        topLevelUrl: String?,
        context: HttpsOnlyContext,
    ): HttpsOnlyDecision =
        if (!context.settings.privacy.httpsOnly) {
            HttpsOnlyDecision.PassThrough
        } else {
            evaluateSubresourceEnabled(url, topLevelUrl, context)
        }

    private fun nonWebSchemeDecision(scheme: String): HttpsOnlyDecision =
        if (HttpsOnlyUrlParser.isDangerousScheme(scheme)) {
            HttpsOnlyDecision.Block(HttpsOnlyBlockReason.DANGEROUS_SCHEME)
        } else {
            HttpsOnlyDecision.PassThrough
        }

    private fun evaluateWeb(url: String, context: HttpsOnlyContext): HttpsOnlyDecision =
        if (HttpsOnlyUrlParser.isUserInfo(url)) {
            HttpsOnlyDecision.Block(HttpsOnlyBlockReason.USERINFO)
        } else {
            HttpsOnlyUrlParser.parse(url)?.let { parsed -> evaluateParsed(url, parsed, context) }
                ?: HttpsOnlyDecision.Block(HttpsOnlyBlockReason.MALFORMED)
        }

    private fun evaluateParsed(
        url: String,
        parsed: ParsedWebUrl,
        context: HttpsOnlyContext,
    ): HttpsOnlyDecision =
        if (parsed.scheme == HTTPS_SCHEME) {
            HttpsOnlyDecision.Allow(url = url, transport = HttpsOnlyTransport.HTTPS)
        } else {
            evaluateHttp(url, parsed, context)
        }

    private fun evaluateHttp(
        url: String,
        parsed: ParsedWebUrl,
        context: HttpsOnlyContext,
    ): HttpsOnlyDecision {
        val entry = HttpsOnlyOrigins.originEntry(parsed)
        val allowlist = HttpsOnlyAllowlist.canonicalEntries(context.settings)
        return when {
            entry in allowlist -> {
                HttpsOnlyDecision.Allow(url = url, transport = HttpsOnlyTransport.HTTP_ALLOWLISTED)
            }

            entry in context.onceOrigins -> {
                HttpsOnlyDecision.Allow(url = url, transport = HttpsOnlyTransport.HTTP_ONCE)
            }

            HttpsOnlyOrigins.isUpgradeSafe(parsed) -> {
                HttpsOnlyDecision.Allow(
                    url = HttpsOnlyOrigins.upgradeUrl(parsed),
                    transport = HttpsOnlyTransport.HTTPS,
                )
            }

            else -> {
                HttpsOnlyDecision.Block(HttpsOnlyBlockReason.HTTP_BLOCKED)
            }
        }
    }

    private fun evaluateSubresourceEnabled(
        url: String,
        topLevelUrl: String?,
        context: HttpsOnlyContext,
    ): HttpsOnlyDecision {
        val scheme = HttpsOnlyUrlParser.scheme(url)
        return when {
            scheme == null -> HttpsOnlyDecision.Block(HttpsOnlyBlockReason.MALFORMED)
            !HttpsOnlyUrlParser.isWebScheme(scheme) -> nonWebSchemeDecision(scheme)
            HttpsOnlyUrlParser.isUserInfo(url) -> HttpsOnlyDecision.Block(HttpsOnlyBlockReason.USERINFO)
            scheme == HTTPS_SCHEME -> HttpsOnlyDecision.PassThrough
            else -> evaluateHttpSubresource(url, topLevelUrl, context)
        }
    }

    private fun evaluateHttpSubresource(
        url: String,
        topLevelUrl: String?,
        context: HttpsOnlyContext,
    ): HttpsOnlyDecision {
        val target = HttpsOnlyUrlParser.parse(url)
        val top = HttpsOnlyOrigins.httpOrigin(topLevelUrl.orEmpty())
        return when {
            target == null -> {
                HttpsOnlyDecision.Block(HttpsOnlyBlockReason.MALFORMED)
            }

            top == null -> {
                HttpsOnlyDecision.Block(HttpsOnlyBlockReason.HTTP_BLOCKED)
            }

            else -> {
                decideHttpSubresource(
                    input = HttpsOnlySubresourceInput(url = url, target = target, top = top),
                    context = context,
                )
            }
        }
    }

    private fun decideHttpSubresource(input: HttpsOnlySubresourceInput, context: HttpsOnlyContext): HttpsOnlyDecision {
        val topEntry = "${input.top.host}:${input.top.port}"
        val targetEntry = HttpsOnlyOrigins.originEntry(input.target)
        val allowlist = HttpsOnlyAllowlist.canonicalEntries(context.settings)
        return when {
            topEntry != targetEntry -> {
                HttpsOnlyDecision.Block(HttpsOnlyBlockReason.HTTP_BLOCKED)
            }

            topEntry !in allowlist && topEntry !in context.onceOrigins -> {
                HttpsOnlyDecision.Block(HttpsOnlyBlockReason.HTTP_BLOCKED)
            }

            topEntry in allowlist -> {
                HttpsOnlyDecision.Allow(url = input.url, transport = HttpsOnlyTransport.HTTP_ALLOWLISTED)
            }

            else -> {
                HttpsOnlyDecision.Allow(url = input.url, transport = HttpsOnlyTransport.HTTP_ONCE)
            }
        }
    }
}
