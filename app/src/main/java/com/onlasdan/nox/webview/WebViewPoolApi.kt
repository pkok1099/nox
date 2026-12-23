package com.onlasdan.nox.webview

import android.app.Activity
import android.graphics.Bitmap
import android.webkit.WebView
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ReaderContent

/**
 * The configuration surface of a WebViewPool: settings, ad blocking, and network.
 */
public interface WebViewPoolConfiguration {
    /**
     * Updates the ad blocker.
     */
    public fun updateAdBlocker(
        enabled: Boolean,
        includeBuiltin: Boolean = true,
        customFilters: List<String>,
        customCosmeticByDomain: Map<String, List<String>>,
        subscriptionRulesTexts: List<String> = emptyList(),
    )

    /**
     * Returns the total ad rules.
     * @return the ad rules.
     */
    public fun totalAdRules(): Int

    /**
     * Updates the user scripts.
     * @param scripts the scripts.
     */
    public fun updateUserScripts(scripts: List<UserScriptEntity>)

    /**
     * Applies the settings.
     */
    public fun applySettings(
        webView: WebView,
        tab: BrowserTab,
        settings: NoxSettings,
    )

    /**
     * Updates the all tabs settings.
     * @param tabs the tabs.
     * @param settings the settings.
     */
    public fun updateAllTabsSettings(tabs: List<BrowserTab>, settings: NoxSettings)

    /**
     * Clears all ephemeral HTTPS-only navigation state after the policy is turned off:
     * one-time grants, redirect guards, top-level URLs and upgrade provenance.
     */
    public fun clearHttpsOnlyNavigationState()

    /**
     * Applies the network settings.
     * @param settings the settings.
     */
    public fun applyNetworkSettings(settings: NoxSettings)

    /**
     * Applies the proxy.
     */
    public fun applyProxy(
        enabled: Boolean,
        host: String,
        port: Int,
    )

    /**
     * Deletes the web data.
     */
    public fun clearWebData(
        cache: Boolean,
        formData: Boolean,
        webStorage: Boolean,
        cookies: Boolean = false,
    )
}

/**
 * The tab lifecycle surface of a WebViewPool.
 */
public interface WebViewPoolTabs {
    /**
     * Returns the or create web view.
     * @param tab the tab.
     * @param settings the settings.
     * @return the or create web view.
     */
    public fun getOrCreateWebView(tab: BrowserTab, settings: NoxSettings): WebView

    /**
     * Returns whether has web view.
     * @param tabId the tab id.
     * @return the web view.
     */
    public fun hasWebView(tabId: Long): Boolean

    /**
     * Performs the park at homepage operation.
     * @param tabId the tab id.
     */
    public fun parkAtHomepage(tabId: Long)

    /**
     * Performs the destroy tab operation.
     */
    public fun destroyTab(
        tabId: Long,
        clearPrivacyData: Boolean = false,
        clearSharedStorageAndCookies: Boolean = false,
    )

    /**
     * Performs the destroy all operation.
     */
    public fun destroyAll()

    /**
     * Returns whether has active views.
     * @return the active views.
     */
    public fun hasActiveViews(): Boolean

    /**
     * Returns the print page.
     * @param tabId the tab id.
     * @param activity the activity.
     * @return the page.
     */
    public fun printPage(tabId: Long, activity: Activity): Boolean

    /**
     * Returns the capture tab thumbnail.
     * @param tabId the tab id.
     * @return the tab thumbnail, or null if not found.
     */
    public fun captureTabThumbnail(tabId: Long): Bitmap?

    /**
     * Updates the web archive.
     */
    public fun saveWebArchive(
        tabId: Long,
        filePath: String,
        onDone: (String?) -> Unit,
    )
}

/**
 * The navigation surface of a WebViewPool.
 */
public interface WebViewPoolNavigation {
    /**
     * Returns the url.
     */
    public fun loadUrl(
        tab: BrowserTab,
        url: String,
        settings: NoxSettings,
    )

    /**
     * Loads [url] with a one-time, in-memory HTTP grant for its exact origin.
     *
     * The grant is cleared on the next top-level navigation, when the tab is
     * closed, or when the process dies. It never enters settings or backup.
     */
    public fun loadUrlOnce(
        tab: BrowserTab,
        url: String,
        settings: NoxSettings,
    )

    /**
     * Performs the reload operation.
     * @param tabId the tab id.
     */
    public fun reload(tabId: Long)

    /**
     * Returns whether can go back.
     * @param tabId the tab id.
     * @return the go back.
     */
    public fun canGoBack(tabId: Long): Boolean

    /**
     * Returns the go back.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the back.
     */
    public fun goBack(tabId: Long, withoutReloading: Boolean = true): Boolean

    /**
     * Returns the go forward.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the forward.
     */
    public fun goForward(tabId: Long, withoutReloading: Boolean = true): Boolean

    /**
     * Returns the in page.
     * @param tabId the tab id.
     * @param query the query.
     */
    public fun findInPage(tabId: Long, query: String)

    /**
     * Returns the next.
     * @param tabId the tab id.
     * @param forward the forward.
     */
    public fun findNext(tabId: Long, forward: Boolean)

    /**
     * Deletes the find.
     * @param tabId the tab id.
     */
    public fun clearFind(tabId: Long)
}

/**
 * The interaction surface of a WebViewPool: native text selection and scroll observation.
 */
public interface WebViewPoolInteraction {
    /**
     * Performs the enable next native text selection operation.
     */
    public fun enableNextNativeTextSelection()

    /**
     * Sets the scroll observer.
     * @param tabId the tab id.
     * @param observer the observer.
     * @param scrollY the scroll y.
     */
    public fun setScrollObserver(tabId: Long, observer: ((scrollX: Int, scrollY: Int) -> Unit)?)
}

/**
 * The page-tool surface of a WebViewPool: DOM media scan and ad picker.
 */
public interface WebViewPoolPageTools {
    /**
     * Performs the scan dom media for tab operation.
     * @param tabId the tab id.
     */
    public fun scanDomMediaForTab(tabId: Long)

    /**
     * Starts the mark as ad picker.
     * @param tabId the tab id.
     * @return the mark as ad picker.
     */
    public fun startMarkAsAdPicker(tabId: Long): Boolean

    /**
     * Performs the extract source operation.
     * @param tabId the tab id.
     * @param onResult the on result.
     */
    public fun extractSource(tabId: Long, onResult: (String) -> Unit)

    /**
     * Performs the extract reader content operation.
     * @param tabId the tab id.
     * @param onResult the on result.
     */
    public fun extractReaderContent(tabId: Long, onResult: (ReaderContent) -> Unit)
}
