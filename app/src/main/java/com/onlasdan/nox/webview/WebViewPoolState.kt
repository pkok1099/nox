package com.onlasdan.nox.webview

import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.WebView
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.network.DnsOverHttpsResolver
import com.onlasdan.nox.network.LocalDohProxyServer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor

/** Shared mutable state of a WebViewPool and its collaborators. */
internal class WebViewPoolState(
    internal val onWebViewCreated: () -> Unit = {},
    internal val onWebViewCreationFinished: () -> Unit = {},
) {
    internal val views = mutableMapOf<Long, WebView>()
    internal val tabDomains = ConcurrentHashMap<Long, String>()
    internal val pageBridgeTokens = ConcurrentHashMap<Long, String>()
    internal val bridgeTokenRandom = SecureRandom()
    internal val scrollObservers = ConcurrentHashMap<Long, (Int, Int) -> Unit>()
    internal val topLevelUrls = ConcurrentHashMap<Long, String>()
    internal val onceOrigins = ConcurrentHashMap<Long, MutableSet<String>>()
    internal val redirectGuards = ConcurrentHashMap<Long, HttpsOnlyRedirectGuard>()
    internal val upgradedTabs: MutableSet<Long> = ConcurrentHashMap.newKeySet()
    internal val upgradeProvenance: ConcurrentHashMap<Long, UpgradeProvenance> = ConcurrentHashMap()

    @Volatile
    internal var currentSettings: NoxSettings = NoxSettings()

    @Volatile
    internal var activeScripts: List<UserScriptEntity> = emptyList()
    internal val adBlocker = AdBlockerEngine()
    internal val dohResolver = DnsOverHttpsResolver()
    internal val dohProxyServer = LocalDohProxyServer(dohResolver)
    internal val mainHandler = Handler(Looper.getMainLooper())
    internal val mainExecutor = Executor { command -> mainHandler.post(command) }

    internal var allowNextNativeLongPress: Boolean = false

    internal fun generateBridgeToken(): String {
        val bytes = ByteArray(BRIDGE_TOKEN_LENGTH)
        bridgeTokenRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
    }

    internal fun rotatePageBridgeToken(tabId: Long): String {
        val token = generateBridgeToken()
        pageBridgeTokens[tabId] = token
        return token
    }

    internal fun getOrCreatePageBridgeToken(tabId: Long): String =
        pageBridgeTokens.computeIfAbsent(tabId) {
            generateBridgeToken()
        }

    /**
     * Clears every ephemeral HTTPS-only navigation value, including upgrade provenance.
     *
     * Used when the user turns the policy off so a later opt-in cannot inherit a
     * stale once grant, redirect history or failure recovery target.
     */
    internal fun clearHttpsOnlyNavigationState() {
        onceOrigins.clear()
        redirectGuards.clear()
        topLevelUrls.clear()
        upgradedTabs.clear()
        upgradeProvenance.clear()
    }

    internal fun isValidBridgeToken(tabId: Long, token: String?): Boolean {
        if (token.isNullOrEmpty()) {
            return false
        }
        val expected = pageBridgeTokens[tabId] ?: return false
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            token.toByteArray(Charsets.UTF_8),
        )
    }

    /** Returns the effective ad-blocking flag for a page domain. */
    internal fun effectiveAdBlocking(pageDomain: String): Boolean {
        val cfg = currentSettings
        return cfg.siteConfigOverrides[pageDomain.lowercase()]?.adBlocking
            ?: (cfg.adBlockingEnabled || cfg.siteConfig.adBlocking)
    }
}
