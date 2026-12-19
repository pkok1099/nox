@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Duplicated string literals extracted as constants. */
internal const val PREVIEW_MIN_FAVORITE_WIDTH_PX = 28

internal const val PREVIEW_MAX_FAVORITE_WIDTH_PX = 42

internal const val LOGO_HEIGHT_MAX_PX = 150

internal const val LOGO_HEIGHT_MIN_PX = 96

internal const val LOGO_HEIGHT_STEP_PX = 15

internal const val LOGO_CORNER_RADIUS_STEP = 25

internal const val LOGO_CORNER_RADIUS_CYCLE = 125

internal const val SEARCH_CORNER_RADIUS_FULL = 100

internal const val SEARCH_CORNER_RADIUS_HALF = 50

internal const val SEARCH_CORNER_RADIUS_SMALL = 15

internal const val SEARCH_OPACITY_STEP = 25

internal const val SEARCH_OPACITY_CYCLE = 125

internal const val BORDER_WIDTH_CYCLE = 3

internal const val BACKGROUND_OPACITY_STEP = 20

internal const val BACKGROUND_OPACITY_CYCLE = 120

internal const val FAVORITE_WIDTH_MAX_PX = 44

internal const val FAVORITE_WIDTH_MIN_PX = 32

internal const val FAVORITE_WIDTH_STEP_PX = 4

internal const val MAX_PROXY_PORT = 65_535

internal const val DEFAULT_PROXY_PORT = 8080

internal const val TAB_FAVORITES_INDEX = 3

internal const val TAB_ADVANCED_INDEX = 4

/**
 * Returns the localized titles of the customization tabs.
 */
@Composable
private fun customizationTabTitles(): List<String> =
    listOf(
        stringResource(R.string.prefs_title_logo),
        stringResource(R.string.prefs_title_search_bar),
        stringResource(R.string.prefs_title_background),
        stringResource(R.string.section_favorites),
        stringResource(R.string.advanced_title),
    )

/**
 * Displays the customization screen.
 */
@Composable
public fun CustomizationScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    val selectedTab = remember { mutableIntStateOf(0) }
    val galleryPicker = rememberCustomizationGalleryPicker(ext)
    val previewBitmap = rememberCustomizationPreviewBitmap(settings.customization.backgroundImagePath)
    val state =
        CustomizationScreenState(
            customization = settings.customization,
            colors = colors,
            ext = ext,
            tabs = customizationTabTitles(),
            selectedTab = selectedTab,
            galleryPicker = galleryPicker,
            previewBitmap = previewBitmap,
            previewIsDark = settings.customization.backgroundThemeColor == "Dark" || colors.isNight,
            onBack = onBack,
            onUpdateCustomization = onUpdateCustomization,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    CustomizationContent(state)
}

/**
 * Displays the customize menu screen.
 */
@Composable
public fun CustomizeMenuScreen(
    activeItems: List<String>,
    onBack: () -> Unit,
    onToggleItem: (String) -> Unit,
    onMoveItem: (String, Boolean) -> Unit = { _, _ -> },
    onReset: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    CustomizeMenuScreenImpl(
        CustomizeMenuScreenArgs(
            activeItems = activeItems,
            onBack = onBack,
            onToggleItem = onToggleItem,
            onMoveItem = onMoveItem,
            onReset = onReset,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** The menu items that are not currently active. */
internal fun customizeMenuAvailableItems(activeItems: List<String>): List<String> =
    NoxDefaults.allCustomizeMenuItems.filterNot { activeItems.contains(it) }

/** Remembers the active menu item to index map for the customize menu screen. */
@Composable
internal fun rememberCustomizeMenuActiveIndex(activeItems: List<String>): Map<String, Int> =
    remember(activeItems) {
        activeItems.withIndex().associate { (i, item) -> item to i }
    }

/**
 * Displays the customize context menu screen.
 */
@Composable
public fun CustomizeContextMenuScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleItem: (String) -> Unit,
    onReset: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    CustomizeContextMenuScreenImpl(
        CustomizeContextMenuScreenArgs(
            settings = settings,
            onBack = onBack,
            onToggleItem = onToggleItem,
            onReset = onReset,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Displays the proxy settings screen.
 */
@Composable
public fun ProxySettingsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onApplyProxy: (Boolean, String, Int) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    val enabledState = remember(settings.proxyEnabled) { mutableStateOf(settings.proxyEnabled) }
    val hostState = remember(settings.proxyHost) { mutableStateOf(settings.proxyHost) }
    val portTextState = remember(settings.proxyPort) { mutableStateOf(settings.proxyPort.toString()) }
    val state =
        ProxySettingsScreenState(
            colors = colors,
            enabled = enabledState,
            host = hostState,
            portText = portTextState,
            onBack = onBack,
            onApplyProxy = onApplyProxy,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    ProxySettingsContent(state)
}

/**
 * Displays the about screen.
 */
@Composable
public fun AboutScreen(
    onBack: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    val state =
        AboutScreenState(
            colors = colors,
            onBack = onBack,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    AboutContent(state)
}
