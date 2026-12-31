package com.onlasdan.nox.webview

import android.content.Context

/**
 * The web view pool.
 */
public class WebViewPool private constructor(wiring: WebViewPoolWiring) :
    WebViewPoolConfiguration by wiring.configuration,
    WebViewPoolTabs by wiring.tabs,
    WebViewPoolNavigation by wiring.navigation,
    WebViewPoolPageTools by wiring.pageTools,
    WebViewPoolInteraction by wiring.interaction {
        /**
         * Creates a web view pool.
         * @param context the context.
         * @param callbacks the callbacks.
         * @param onWebViewCreated invoked before a WebView is created.
         * @param onWebViewCreationFinished invoked after a WebView creation attempt finishes.
         */
        public constructor(
            context: Context,
            callbacks: WebViewCallbacks,
            onWebViewCreated: () -> Unit = {},
            onWebViewCreationFinished: () -> Unit = {},
        ) : this(WebViewPoolWiring(context, callbacks, onWebViewCreated, onWebViewCreationFinished))
    }

/** Wires a WebViewPool's collaborators around one shared state. */
internal class WebViewPoolWiring(
    context: Context,
    callbacks: WebViewCallbacks,
    onWebViewCreated: () -> Unit = {},
    onWebViewCreationFinished: () -> Unit = {},
) {
    internal val state = WebViewPoolState(onWebViewCreated, onWebViewCreationFinished)
    internal val settingsApplier = WebViewSettingsApplier(state)
    internal val networkConfigurator = WebViewNetworkConfigurator(state)
    internal val scriptInjector = UserScriptInjector(state, context.applicationContext)
    internal val pageFinishedHandler =
        WebViewPageFinishedHandler(state, callbacks, scriptInjector)
    internal val interceptor = WebViewRequestInterceptor(state, callbacks)
    internal val urlLoadingHandler = WebViewUrlLoadingHandler(context, state, callbacks)
    internal val permissionHandler = WebViewPermissionHandler(state, callbacks)
    internal val clientHandlers =
        WebViewClientHandlers(interceptor, urlLoadingHandler, pageFinishedHandler)
    internal val factory =
        WebViewFactory(context, state, callbacks, permissionHandler, clientHandlers)
    internal val configuration: WebViewPoolConfiguration =
        WebViewPoolConfigurationDelegate(state, settingsApplier, networkConfigurator)
    internal val tabs: WebViewPoolTabs =
        WebViewTabManager(state, callbacks, factory, settingsApplier)
    internal val navigation: WebViewPoolNavigation =
        WebViewNavigationController(state, callbacks, settingsApplier, tabs)
    internal val pageTools: WebViewPoolPageTools = scriptInjector
    internal val interaction: WebViewPoolInteraction = WebViewPoolInteractionDelegate(state)
}
