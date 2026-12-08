package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.AdBlockingScreenState
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** Registers the ad blocking, scripts and resource sniffer destinations. */
internal fun NavGraphBuilder.noxAdBlockingDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.AdBlocking> {
        AdBlockingDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.Scripts> {
        ScriptsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.ResourceSniffer> {
        ResourceSnifferDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the network log, saved pages and WebDAV sync destinations. */
internal fun NavGraphBuilder.noxNetworkDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.NetworkLog> {
        NetworkLogDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.SavedPages> {
        SavedPagesDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.WebDavSync> {
        WebDavSyncDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the customization, customize menu and customize context menu destinations. */
internal fun NavGraphBuilder.noxCustomizationDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.Customization> {
        CustomizationDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.CustomizeMenu> {
        CustomizeMenuDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.CustomizeContextMenu> {
        CustomizeContextMenuDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the proxy, DNS and font settings destinations. */
internal fun NavGraphBuilder.noxConnectionDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.ProxySettings> {
        ProxySettingsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.DnsSettings> {
        DnsSettingsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.FontSettings> {
        FontSettingsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }
}

/** Registers the theme settings and about destinations. */
internal fun NavGraphBuilder.noxThemeDestinations(deps: NoxDestinationsDeps) {
    composable<NoxRoute.ThemeSettings> {
        ThemeSettingsDestination(
            viewModel = deps.viewModel,
            navController = deps.navController,
        )
    }

    composable<NoxRoute.About> {
        AboutDestination(navController = deps.navController)
    }
}

@Composable
internal fun collectAdBlockingState(viewModel: BrowserViewModel): AdBlockingScreenState {
    val adFilterSubscriptions by viewModel.state.adFilterSubscriptions.collectAsStateWithLifecycle()
    val blockedSessionCount by viewModel.state.blockedSessionCount.collectAsStateWithLifecycle()
    val activeTabBlockedCount by viewModel.state.activeTabBlockedCount.collectAsStateWithLifecycle()
    val totalAdsBlocked by viewModel.state.totalAdsBlocked.collectAsStateWithLifecycle()
    val activeAdRuleCount by viewModel.state.activeAdRuleCount.collectAsStateWithLifecycle()
    val isUpdatingFilters by viewModel.adFilterSubscriptionHandler.isUpdatingFilters.collectAsStateWithLifecycle()
    return AdBlockingScreenState(
        settings = collectEffectiveSettings(viewModel),
        subscriptions = adFilterSubscriptions,
        blockedSessionCount = blockedSessionCount,
        activeTabBlockedCount = activeTabBlockedCount,
        totalAdsBlocked = totalAdsBlocked,
        activeRuleCount = activeAdRuleCount,
        isUpdatingFilters = isUpdatingFilters,
    )
}

@Composable
internal fun AboutDestination(navController: NavHostController) {
    AboutScreen(onBack = { navController.popBackStack() })
}
