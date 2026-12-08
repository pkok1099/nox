package com.onlasdan.nox

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.webview.WebViewPool

/** Dependencies shared by the navigation graph destinations. */
internal data class NoxDestinationsDeps(
    /** The navigation controller. */
    val navController: NavHostController,
    /** The browser view model. */
    val viewModel: BrowserViewModel,
    /** The menu action handler. */
    val handleMenuAction: (String) -> Unit,
    /** The WebView pool. */
    val webViewPool: WebViewPool,
)

/**
 * Builds the navigation graph dependencies for the app content.
 */
internal fun buildDestinationsDeps(nav: NoxAppNavScope, handleMenuAction: (String) -> Unit): NoxDestinationsDeps =
    NoxDestinationsDeps(
        navController = nav.navController,
        viewModel = nav.scope.viewModel,
        handleMenuAction = handleMenuAction,
        webViewPool = nav.scope.webViewPool,
    )

/** The navigation host of the app content. */
@Composable
internal fun NoxNavHost(deps: NoxDestinationsDeps) {
    NavHost(
        navController = deps.navController,
        startDestination = NoxRoute.Browser,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        noxBrowserDestinations(deps)
        noxToolsDataDestinations(deps)
        noxDataSettingsDestinations(deps)
        noxReaderDestinations(deps)
        noxPrivacyDestinations(deps)
        noxAdBlockingDestinations(deps)
        noxNetworkDestinations(deps)
        noxCustomizationDestinations(deps)
        noxConnectionDestinations(deps)
        noxThemeDestinations(deps)
    }
}

/** Registers the browser, tabs and menu destinations. */
internal fun NavGraphBuilder.noxBrowserDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.Browser> {
        BrowserDestination(
            viewModel = deps.viewModel,
            webViewPool = deps.webViewPool,
            handleMenuAction = deps.handleMenuAction,
        )
    }
    composable<NoxRoute.Tabs> {
        TabsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
    composable<NoxRoute.Menu> {
        MenuDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
            handleMenuAction = deps.handleMenuAction,
        )
    }
}

/** Registers the tools, bookmarks and history destinations. */
internal fun NavGraphBuilder.noxToolsDataDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.Tools> {
        ToolsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.Bookmarks> {
        BookmarksDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.History> {
        HistoryDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the downloads, settings and clear-data destinations. */
internal fun NavGraphBuilder.noxDataSettingsDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.Downloads> {
        DownloadsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.Settings> {
        SettingsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.ClearData> {
        ClearDataDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the site config, reader mode and toolbars destinations. */
internal fun NavGraphBuilder.noxReaderDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.SiteConfig> {
        SiteConfigDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.ReaderMode> {
        ReaderModeDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.Toolbars> {
        ToolbarsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the privacy, advanced and password manager destinations. */
internal fun NavGraphBuilder.noxPrivacyDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.Privacy> {
        PrivacyDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.Advanced> {
        AdvancedDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.PasswordManager> {
        PasswordManagerDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}
