@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.BuildConfig
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ContextMenuItem
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LightNoxColors
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NightNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import kotlin.math.roundToInt

/** Duplicated string literals extracted as constants. */
private const val LOGO_CORNER_RADIUS_LABEL = "Corner radius"

private const val PERCENT_MAX = 100
private const val PERCENT_MAX_FLOAT = 100f
private const val SEARCH_CORNER_RADIUS_FACTOR = 0.28f
private const val MIN_BORDER_WIDTH_PX = 1
private const val MAX_BORDER_WIDTH_PX = 3
private const val MIN_FAVORITE_WIDTH_PX = 28
private const val MAX_FAVORITE_WIDTH_PX = 42
private const val FAVORITE_CORNER_RADIUS_FACTOR = 0.2f
private const val LOGO_HEIGHT_MAX_PX = 150
private const val LOGO_HEIGHT_MIN_PX = 96
private const val LOGO_HEIGHT_STEP_PX = 15
private const val LOGO_CORNER_RADIUS_STEP = 25
private const val LOGO_CORNER_RADIUS_CYCLE = 125
private const val SEARCH_CORNER_RADIUS_FULL = 100
private const val SEARCH_CORNER_RADIUS_HALF = 50
private const val SEARCH_CORNER_RADIUS_SMALL = 15
private const val SEARCH_OPACITY_STEP = 25
private const val SEARCH_OPACITY_CYCLE = 125
private const val BORDER_WIDTH_CYCLE = 3
private const val BACKGROUND_OPACITY_STEP = 20
private const val BACKGROUND_OPACITY_CYCLE = 120
private const val FAVORITE_WIDTH_MAX_PX = 44
private const val FAVORITE_WIDTH_MIN_PX = 32
private const val FAVORITE_WIDTH_STEP_PX = 4
private const val MAX_PROXY_PORT = 65_535
private const val DEFAULT_PROXY_PORT = 8080
private const val TAB_FAVORITES_INDEX = 3
private const val TAB_ADVANCED_INDEX = 4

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
            tabs = listOf("Logo", "Search bar", "Background", "Favorites", "Advanced"),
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
    onMoveItem: (String, Boolean) -> Unit,
    onReset: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    val query = remember { mutableStateOf("") }
    val totalCount = NoxDefaults.allCustomizeMenuItems.size
    val state =
        CustomizeMenuScreenState(
            activeItems = activeItems,
            colors = colors,
            totalCount = totalCount,
            available = customizeMenuAvailableItems(activeItems),
            filteredActive = customizeMenuFiltered(activeItems, query.value),
            filteredAvailable =
                customizeMenuFiltered(customizeMenuAvailableItems(activeItems), query.value),
            activeIndexByItem = rememberCustomizeMenuActiveIndex(activeItems),
            query = query,
            onBack = onBack,
            onToggleItem = onToggleItem,
            onMoveItem = onMoveItem,
            onReset = onReset,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    CustomizeMenuContent(state)
}

/** The menu items that are not currently active. */
private fun customizeMenuAvailableItems(activeItems: List<String>): List<String> =
    NoxDefaults.allCustomizeMenuItems.filterNot { activeItems.contains(it) }

/** Remembers the active menu item to index map for the customize menu screen. */
@Composable
private fun rememberCustomizeMenuActiveIndex(activeItems: List<String>): Map<String, Int> =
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
    onReset: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    val state =
        CustomizeContextMenuScreenState(
            settings = settings,
            colors = colors,
            onBack = onBack,
            onToggleItem = onToggleItem,
            onReset = onReset,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    CustomizeContextMenuContent(state)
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

/**
 * Returns the outer column modifier for a customization screen.
 */
private fun customizationColumnModifier(inSheet: Boolean, colors: NoxColors): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (inSheet) {
                Modifier
            } else {
                Modifier
                    .background(colors.background)
                    .navigationBarsPadding()
            },
        )

/**
 * Returns the inner column modifier for the customization screen.
 */
private fun ColumnScope.customizationInnerColumnModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()

/**
 * Returns the scrollable inner column modifier.
 */
@Composable
private fun ColumnScope.customizationScrollableColumnModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

/**
 * Returns the modifier for a customize menu list.
 */
private fun ColumnScope.customizeMenuListModifier(): Modifier =
    Modifier
        .weight(1f)
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .padding(horizontal = 16.dp)

/**
 * Holds the customization screen state.
 */
private data class CustomizationScreenState(
    val customization: CustomizationSettings,
    val colors: NoxColors,
    val ext: ExtendedFeaturesBundle,
    val tabs: List<String>,
    val selectedTab: MutableState<Int>,
    val galleryPicker: ActivityResultLauncher<PickVisualMediaRequest>,
    val previewBitmap: ImageBitmap?,
    val previewIsDark: Boolean,
    val onBack: () -> Unit,
    val onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
) {
    /**
     * Returns the colors for the live homepage preview.
     */
    val previewColors: NoxColors
        get() =
            if (previewIsDark) {
                NightNoxColors
            } else {
                LightNoxColors
            }
}

/**
 * Displays the customization screen content.
 */
@Composable
private fun CustomizationContent(state: CustomizationScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.customization_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        Column(
            modifier = customizationInnerColumnModifier(),
        ) {
            CustomizationPreviewCard(state)
            Spacer(modifier = Modifier.height(12.dp))
            CustomizationTabRow(state)
            CustomizationTabContent(state)
        }
    }
}

/**
 * Remembers the gallery picker for the homepage background image.
 */
@Composable
private fun rememberCustomizationGalleryPicker(
    ext: ExtendedFeaturesBundle,
): ActivityResultLauncher<PickVisualMediaRequest> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            ext.actions.onImportHomepageBackground(uri)
        }
    }

/**
 * Remembers the sampled preview bitmap for the background image path.
 */
@Composable
private fun rememberCustomizationPreviewBitmap(backgroundImagePath: String?): ImageBitmap? {
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, backgroundImagePath) {
        value =
            backgroundImagePath?.let {
                decodeSampledImageBitmap(
                    path = it,
                    reqWidth = 1080,
                    reqHeight = 720,
                )
            }
    }
    return previewBitmap
}

/**
 * Displays the live homepage preview card.
 */
@Composable
private fun CustomizationPreviewCard(state: CustomizationScreenState) {
    CompositionLocalProvider(LocalNoxColors provides state.previewColors) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(4.dp),
            color = customizationPreviewSurfaceColor(state.previewIsDark, state.previewColors),
            border = BorderStroke(1.dp, state.previewColors.hairline),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val bitmap = state.previewBitmap
                if (bitmap != null) {
                    CustomizationPreviewBackgroundImage(bitmap)
                    CustomizationPreviewOverlay(state)
                }
                CustomizationPreviewContent(state)
            }
        }
    }
}

/**
 * Displays the live homepage preview content.
 */
@Composable
private fun CustomizationPreviewContent(state: CustomizationScreenState) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxWordmark(fontSize = 32.sp)
        CustomizationPreviewSearchBar(state)
        CustomizationPreviewFavorites(state)
    }
}

/**
 * Displays the dim overlay over the preview background image.
 */
@Composable
private fun BoxScope.CustomizationPreviewOverlay(state: CustomizationScreenState) {
    val overlayAlpha = customizationPreviewOverlayAlpha(state.customization)
    if (overlayAlpha > 0f) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(
                        (
                            if (state.previewIsDark) {
                                Color.Black
                            } else {
                                Color.White
                            }
                        ).copy(
                            alpha = overlayAlpha,
                        ),
                    ),
        )
    }
}

/**
 * Returns the dim overlay alpha for the preview background image.
 */
private fun customizationPreviewOverlayAlpha(c: CustomizationSettings): Float =
    (c.backgroundOpacityPercent.coerceIn(0, PERCENT_MAX) / PERCENT_MAX_FLOAT)

/**
 * Returns the preview card surface color.
 */
private fun customizationPreviewSurfaceColor(previewIsDark: Boolean, previewColors: NoxColors): Color =
    if (previewIsDark) {
        previewColors.background
    } else {
        previewColors.softSurface
    }

/**
 * Displays the preview background image.
 */
@Composable
private fun BoxScope.CustomizationPreviewBackgroundImage(bitmap: ImageBitmap) {
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
    )
}

/**
 * Displays the search bar preview.
 */
@Composable
private fun CustomizationPreviewSearchBar(state: CustomizationScreenState) {
    if (state.customization.searchPartShow) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = customizationPreviewSearchShape(state.customization.searchCornerRadiusPercent),
            color = state.previewColors.surface,
            border =
                customizationPreviewSearchBorder(
                    state.customization.searchBorderWidthPx,
                    state.previewColors.hairline,
                ),
        ) {
            CustomizationPreviewSearchRow(state.previewColors)
        }
    }
}

/**
 * Displays the search bar preview row.
 */
@Composable
private fun CustomizationPreviewSearchRow(previewColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CustomizationPreviewSearchIcon(previewColors)
        Text(
            text = "Cari atau ketik alamat",
            fontSize = 13.sp,
            color = previewColors.muted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Displays the search bar preview icon.
 */
@Composable
private fun CustomizationPreviewSearchIcon(previewColors: NoxColors) {
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = previewColors.muted,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Returns the preview search bar shape.
 */
private fun customizationPreviewSearchShape(searchCornerRadiusPercent: Int): Shape =
    RoundedCornerShape(
        (
            searchCornerRadiusPercent *
                SEARCH_CORNER_RADIUS_FACTOR
        ).dp,
    )

/**
 * Returns the preview search bar border.
 */
private fun customizationPreviewSearchBorder(searchBorderWidthPx: Int, hairline: Color): BorderStroke =
    BorderStroke(
        searchBorderWidthPx.coerceIn(MIN_BORDER_WIDTH_PX, MAX_BORDER_WIDTH_PX).dp,
        hairline,
    )

/**
 * Displays the favorites preview row.
 */
@Composable
private fun CustomizationPreviewFavorites(state: CustomizationScreenState) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("W", "G", "M", "K").forEach { letter ->
            CustomizationPreviewFavoriteChip(letter, state)
        }
    }
}

/**
 * Displays one favorites preview chip.
 */
@Composable
private fun CustomizationPreviewFavoriteChip(letter: String, state: CustomizationScreenState) {
    Surface(
        modifier = Modifier.size(customizationPreviewFavoriteSize(state.customization.favoriteWidthPx)),
        shape = customizationPreviewFavoriteShape(state.customization.favoriteCornerRadiusPercent),
        color = state.previewColors.surface,
        border = BorderStroke(1.dp, state.previewColors.hairline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                letter,
                fontWeight = FontWeight.Bold,
                color = state.previewColors.ink,
                fontSize = 13.sp,
            )
        }
    }
}

/**
 * Returns the preview favorites chip size.
 */
private fun customizationPreviewFavoriteSize(favoriteWidthPx: Int): Dp =
    favoriteWidthPx
        .coerceIn(
            MIN_FAVORITE_WIDTH_PX,
            MAX_FAVORITE_WIDTH_PX,
        ).dp

/**
 * Returns the preview favorites chip shape.
 */
private fun customizationPreviewFavoriteShape(favoriteCornerRadiusPercent: Int): Shape =
    RoundedCornerShape(
        (
            favoriteCornerRadiusPercent *
                FAVORITE_CORNER_RADIUS_FACTOR
        ).dp,
    )

/**
 * Displays the customization tab row.
 */
@Composable
private fun CustomizationTabRow(state: CustomizationScreenState) {
    SecondaryScrollableTabRow(
        selectedTabIndex = state.selectedTab.value,
        containerColor = customizationTabRowContainerColor(state.inSheet, state.colors),
        contentColor = state.colors.accentLabel,
        edgePadding = customizationTabRowEdgePadding(state.inSheet),
        indicator = {
            if (state.selectedTab.value < state.tabs.size) {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(state.selectedTab.value),
                    color = state.colors.accentLabel,
                )
            }
        },
        divider = { HorizontalDivider(color = state.colors.divider) },
    ) {
        for ((index, title) in state.tabs.withIndex()) {
            CustomizationTab(index, title, state)
        }
    }
}

/**
 * Displays one customization tab.
 */
@Composable
private fun CustomizationTab(
    index: Int,
    title: String,
    state: CustomizationScreenState,
) {
    Tab(
        selected = state.selectedTab.value == index,
        onClick = { state.selectedTab.value = index },
        text = {
            Text(
                text = title,
                fontWeight =
                    if (state.selectedTab.value == index) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                color =
                    if (state.selectedTab.value == index) {
                        state.colors.accentLabel
                    } else {
                        state.colors.muted
                    },
            )
        },
    )
}

/**
 * Returns the customization tab row container color.
 */
private fun customizationTabRowContainerColor(inSheet: Boolean, colors: NoxColors): Color =
    if (inSheet) {
        Color.Transparent
    } else {
        colors.background
    }

/**
 * Returns the customization tab row edge padding.
 */
private fun customizationTabRowEdgePadding(inSheet: Boolean): Dp =
    if (inSheet) {
        12.dp
    } else {
        16.dp
    }

/**
 * Displays the selected customization tab content.
 */
@Composable
private fun ColumnScope.CustomizationTabContent(state: CustomizationScreenState) {
    Column(
        modifier = customizationTabContentModifier(),
    ) {
        when (state.selectedTab.value) {
            0 -> CustomizationLogoTab(state)
            1 -> CustomizationSearchBarTab(state)
            2 -> CustomizationBackgroundTab(state)
            TAB_FAVORITES_INDEX -> CustomizationFavoritesTab(state)
            TAB_ADVANCED_INDEX -> CustomizationAdvancedTab(state)
        }
    }
}

/**
 * Returns the modifier for the customization tab content column.
 */
@Composable
private fun ColumnScope.customizationTabContentModifier(): Modifier =
    Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp)

/**
 * Displays the logo customization tab.
 */
@Composable
private fun CustomizationLogoTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Logo width",
            options = listOf("Adaptive", "Fixed"),
            selected = state.customization.logoWidthMode,
            onSelect = { mode -> state.onUpdateCustomization { it.copy(logoWidthMode = mode) } },
        ),
    )
    CustomizationLogoHeightRow(state)
    CustomizationLogoCornerRadiusRow(state)
}

/**
 * Displays the search bar customization tab.
 */
@Composable
private fun CustomizationSearchBarTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Bar style",
            options = listOf("Line", "Filled"),
            selected = state.customization.searchBarStyle,
            onSelect = { style -> state.onUpdateCustomization { it.copy(searchBarStyle = style) } },
        ),
    )
    CustomizationSearchCornerRadiusRow(state)
    CustomizationSearchOpacityRow(state)
    CustomizationSearchBorderWidthRow(state)
}

/**
 * Displays the background customization tab.
 */
@Composable
private fun CustomizationBackgroundTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Theme color",
            options = listOf("Light", "Dark"),
            selected = state.customization.backgroundThemeColor,
            onSelect = { theme -> state.onUpdateCustomization { it.copy(backgroundThemeColor = theme) } },
        ),
    )
    CustomizationBackgroundOpacityRow(state)
    CustomizationBackgroundGalleryRow(state)
    CustomizationBackgroundRemoveRow(state)
}

/**
 * Displays the favorites customization tab.
 */
@Composable
private fun CustomizationFavoritesTab(state: CustomizationScreenState) {
    CustomizationFavoriteWidthRow(state)
    NoxRowItem(title = "Height", value = state.customization.favoriteHeightMode, showChevron = false)
    NoxRowItem(title = "Icon style", value = state.customization.favoriteIconStyle, showChevron = false)
    NoxRowItem(title = "Icon color", value = state.customization.favoriteIconColor, showChevron = false)
    CustomizationFavoriteCornerRadiusRow(state)
    CustomizationFavoriteCornerRadiusSlider(state)
}

/**
 * Displays the advanced customization tab.
 */
@Composable
private fun CustomizationAdvancedTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Search location",
            options = listOf("Top", "Center"),
            selected = state.customization.searchLocation,
            onSelect = { loc -> state.onUpdateCustomization { it.copy(searchLocation = loc) } },
        ),
    )
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Efek blur (navbar & sheet)",
            options = listOf("Blur", "Solid", "Transparan"),
            selected = state.customization.backdropStyle,
            onSelect = { style -> state.onUpdateCustomization { it.copy(backdropStyle = style) } },
        ),
    )
    CustomizationSearchPartRow(state)
}

/**
 * Displays the logo height row.
 */
@Composable
private fun CustomizationLogoHeightRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Height",
        value = "${state.customization.logoHeightPx}px",
        onClick = {
            state.onUpdateCustomization {
                it.copy(logoHeightPx = customizationNextLogoHeight(it.logoHeightPx))
            }
        },
    )
}

/**
 * Displays the logo corner radius row.
 */
@Composable
private fun CustomizationLogoCornerRadiusRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = LOGO_CORNER_RADIUS_LABEL,
        value = "${state.customization.logoCornerRadiusPercent}%",
        onClick = {
            state.onUpdateCustomization {
                it.copy(logoCornerRadiusPercent = customizationNextLogoCornerRadius(it.logoCornerRadiusPercent))
            }
        },
    )
}

/**
 * Displays the search corner radius row.
 */
@Composable
private fun CustomizationSearchCornerRadiusRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = LOGO_CORNER_RADIUS_LABEL,
        value = "${state.customization.searchCornerRadiusPercent}%",
        onClick = {
            state.onUpdateCustomization {
                it.copy(searchCornerRadiusPercent = customizationNextSearchCornerRadius(it.searchCornerRadiusPercent))
            }
        },
    )
}

/**
 * Displays the search opacity row.
 */
@Composable
private fun CustomizationSearchOpacityRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Opacity",
        value = "${state.customization.searchOpacityPercent}%",
        onClick = {
            state.onUpdateCustomization {
                it.copy(searchOpacityPercent = customizationNextSearchOpacity(it.searchOpacityPercent))
            }
        },
    )
}

/**
 * Displays the search border width row.
 */
@Composable
private fun CustomizationSearchBorderWidthRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Border width",
        value = "${state.customization.searchBorderWidthPx}px",
        onClick = {
            state.onUpdateCustomization {
                it.copy(searchBorderWidthPx = customizationNextSearchBorderWidth(it.searchBorderWidthPx))
            }
        },
    )
}

/**
 * Displays the background opacity row.
 */
@Composable
private fun CustomizationBackgroundOpacityRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Opacity",
        value = "${state.customization.backgroundOpacityPercent}%",
        onClick = {
            state.onUpdateCustomization {
                it.copy(backgroundOpacityPercent = customizationNextBackgroundOpacity(it.backgroundOpacityPercent))
            }
        },
    )
}

/**
 * Displays the background gallery row.
 */
@Composable
private fun CustomizationBackgroundGalleryRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Background from gallery",
        value = customizationBackgroundValue(state.customization.backgroundImagePath.isNotBlank()),
        modifier = Modifier.testTag("customize_background_gallery"),
        onClick = {
            state.galleryPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
    )
}

/**
 * Displays the remove background image row when one is set.
 */
@Composable
private fun CustomizationBackgroundRemoveRow(state: CustomizationScreenState) {
    if (state.customization.backgroundImagePath.isNotBlank()) {
        NoxRowItem(
            title = "Remove background image",
            showChevron = false,
            modifier = Modifier.testTag("customize_background_remove"),
            onClick = state.ext.actions.onClearHomepageBackground,
        )
    }
}

/**
 * Displays the favorite width row.
 */
@Composable
private fun CustomizationFavoriteWidthRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Width",
        value = "${state.customization.favoriteWidthPx}px",
        onClick = {
            state.onUpdateCustomization {
                it.copy(favoriteWidthPx = customizationNextFavoriteWidth(it.favoriteWidthPx))
            }
        },
    )
}

/**
 * Displays the favorite corner radius row.
 */
@Composable
private fun CustomizationFavoriteCornerRadiusRow(state: CustomizationScreenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(LOGO_CORNER_RADIUS_LABEL, style = MaterialTheme.typography.bodyLarge, color = state.colors.ink)
            Text("0–20dp", style = MaterialTheme.typography.bodyMedium, color = state.colors.muted)
        }
        Text(
            text =
                "${state.customization.favoriteCornerRadiusPercent}% · " +
                    "${(state.customization.favoriteCornerRadiusPercent * 0.2f).roundToInt()}dp",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = state.colors.accentLabel,
        )
    }
}

/**
 * Displays the favorite corner radius slider.
 */
@Composable
private fun CustomizationFavoriteCornerRadiusSlider(state: CustomizationScreenState) {
    Slider(
        value = state.customization.favoriteCornerRadiusPercent.toFloat(),
        onValueChange = { v ->
            state.onUpdateCustomization {
                it.copy(favoriteCornerRadiusPercent = v.roundToInt().coerceIn(0, PERCENT_MAX))
            }
        },
        valueRange = 0f..PERCENT_MAX_FLOAT,
        colors = customizationFavoriteSliderColors(state.colors),
        modifier = Modifier.testTag("customize_favorite_corner_radius_slider"),
    )
}

/**
 * Returns the favorite corner radius slider colors.
 */
@Composable
private fun customizationFavoriteSliderColors(colors: NoxColors): SliderColors =
    SliderDefaults.colors(
        thumbColor = colors.accentLabel,
        activeTrackColor = colors.accent,
        inactiveTrackColor = colors.hairline,
        activeTickColor = colors.surface,
        inactiveTickColor = colors.muted,
    )

/**
 * Returns the search part value label.
 */
private fun customizationSearchPartValue(show: Boolean): String =
    if (show) {
        "Show"
    } else {
        "Hide"
    }

/**
 * Displays the search part row.
 */
@Composable
private fun CustomizationSearchPartRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Search part",
        value = customizationSearchPartValue(state.customization.searchPartShow),
        onClick = { state.onUpdateCustomization { it.copy(searchPartShow = !it.searchPartShow) } },
    )
}

/**
 * Returns the next logo height in the cycle.
 */
private fun customizationNextLogoHeight(current: Int): Int =
    if (current >= LOGO_HEIGHT_MAX_PX) {
        LOGO_HEIGHT_MIN_PX
    } else {
        current + LOGO_HEIGHT_STEP_PX
    }

/**
 * Returns the next logo corner radius in the cycle.
 */
private fun customizationNextLogoCornerRadius(current: Int): Int =
    (current + LOGO_CORNER_RADIUS_STEP) % LOGO_CORNER_RADIUS_CYCLE

/**
 * Returns the next search corner radius in the cycle.
 */
private fun customizationNextSearchCornerRadius(current: Int): Int =
    when (current) {
        SEARCH_CORNER_RADIUS_FULL -> SEARCH_CORNER_RADIUS_HALF
        SEARCH_CORNER_RADIUS_HALF -> SEARCH_CORNER_RADIUS_SMALL
        else -> SEARCH_CORNER_RADIUS_FULL
    }

/**
 * Returns the next search opacity in the cycle.
 */
private fun customizationNextSearchOpacity(current: Int): Int = (current + SEARCH_OPACITY_STEP) % SEARCH_OPACITY_CYCLE

/**
 * Returns the next search border width in the cycle.
 */
private fun customizationNextSearchBorderWidth(current: Int): Int = (current % BORDER_WIDTH_CYCLE) + 1

/**
 * Returns the next background opacity in the cycle.
 */
private fun customizationNextBackgroundOpacity(current: Int): Int =
    (current + BACKGROUND_OPACITY_STEP) % BACKGROUND_OPACITY_CYCLE

/**
 * Returns the next favorite width in the cycle.
 */
private fun customizationNextFavoriteWidth(current: Int): Int =
    if (current >= FAVORITE_WIDTH_MAX_PX) {
        FAVORITE_WIDTH_MIN_PX
    } else {
        current + FAVORITE_WIDTH_STEP_PX
    }

/**
 * Returns the background gallery value label.
 */
private fun customizationBackgroundValue(hasCustomImage: Boolean): String =
    if (hasCustomImage) {
        "Custom"
    } else {
        "None"
    }

/**
 * Groups the connected option group arguments.
 */
private data class NoxConnectedOptionGroupArgs(
    val label: String,
    val options: List<String>,
    val selected: String,
    val onSelect: (String) -> Unit,
)

/**
 * Displays a connected option group.
 */
@Composable
private fun NoxConnectedOptionGroup(args: NoxConnectedOptionGroupArgs) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = args.label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            args.options.forEachIndexed { index, option ->
                NoxConnectedOptionButton(args, index, option)
            }
        }
    }
}

/**
 * Displays one connected option button.
 */
@Composable
private fun RowScope.NoxConnectedOptionButton(
    args: NoxConnectedOptionGroupArgs,
    index: Int,
    option: String,
) {
    val colors = LocalNoxColors.current
    val isSelected = option == args.selected
    val shapes = connectedOptionButtonShapes(index, args.options.lastIndex)
    ToggleButton(
        checked = isSelected,
        onCheckedChange = { args.onSelect(option) },
        shapes = shapes,
        colors = connectedOptionButtonColors(colors),
        modifier =
            Modifier
                .weight(1f)
                .semantics { role = Role.RadioButton }
                .testTag("customize_${args.label.lowercase().replace(" ", "_")}_${option.lowercase()}"),
    ) {
        NoxConnectedOptionButtonText(option, isSelected)
    }
}

/**
 * Displays the connected option button text.
 */
@Composable
private fun NoxConnectedOptionButtonText(option: String, isSelected: Boolean) {
    Text(
        text = option,
        maxLines = 1,
        fontWeight =
            if (isSelected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
    )
}

/**
 * Returns the shapes for a connected option button.
 */
@Composable
private fun connectedOptionButtonShapes(index: Int, lastIndex: Int): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

/**
 * Returns the colors for a connected option button.
 */
@Composable
private fun connectedOptionButtonColors(colors: NoxColors): ToggleButtonColors =
    ToggleButtonDefaults.toggleButtonColors(
        containerColor = colors.surface,
        contentColor = colors.ink,
        checkedContainerColor = colors.accentDeep,
        checkedContentColor = Color.White,
    )

/**
 * Holds the customize menu screen state.
 */
private data class CustomizeMenuScreenState(
    val activeItems: List<String>,
    val colors: NoxColors,
    val totalCount: Int,
    val available: List<String>,
    val filteredActive: List<String>,
    val filteredAvailable: List<String>,
    val activeIndexByItem: Map<String, Int>,
    val query: MutableState<String>,
    val onBack: () -> Unit,
    val onToggleItem: (String) -> Unit,
    val onMoveItem: (String, Boolean) -> Unit,
    val onReset: () -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the customize menu screen content.
 */
@Composable
private fun CustomizeMenuContent(state: CustomizeMenuScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = "${stringResource(R.string.customize_menu_title)} (${state.totalCount})",
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            trailing = { CustomizeMenuResetButton(state.onReset) },
        )
        CustomizeMenuSearchField(state)
        CustomizeMenuList(state)
    }
}

/**
 * Returns the menu items matching the search query.
 */
private fun customizeMenuFiltered(items: List<String>, query: String): List<String> =
    if (query.isBlank()) {
        items
    } else {
        items.filter {
            it.contains(
                query,
                ignoreCase = true,
            )
        }
    }

/**
 * Displays the customize menu reset button.
 */
@Composable
private fun CustomizeMenuResetButton(onReset: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(onClick = onReset, modifier = Modifier.testTag("customize_menu_reset")) {
        Text(
            text = stringResource(R.string.action_reset),
            color = colors.accentLabel,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Displays the customize menu search field.
 */
@Composable
private fun ColumnScope.CustomizeMenuSearchField(state: CustomizeMenuScreenState) {
    OutlinedTextField(
        value = state.query.value,
        onValueChange = { state.query.value = it },
        placeholder = { Text("Cari dari ${state.totalCount} item menu…", color = state.colors.muted) },
        leadingIcon = { CustomizeMenuSearchLeadingIcon() },
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        colors = customizeMenuTextFieldColors(state.colors),
        modifier = customizeMenuSearchFieldModifier(),
    )
}

/**
 * Displays the customize menu search leading icon.
 */
@Composable
private fun CustomizeMenuSearchLeadingIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = colors.muted,
    )
}

/**
 * Returns the customize menu search field colors.
 */
@Composable
private fun customizeMenuTextFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )

/**
 * Returns the modifier for the customize menu search field.
 */
private fun ColumnScope.customizeMenuSearchFieldModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .testTag("customize_menu_search_input")

/**
 * Displays the customize menu list.
 */
@Composable
private fun ColumnScope.CustomizeMenuList(state: CustomizeMenuScreenState) {
    LazyColumn(
        modifier = customizeMenuListModifier(),
    ) {
        customizeMenuActiveHeader(state)
        itemsIndexed(
            state.filteredActive,
            key = { _, item -> "active_$item" },
            contentType = { _, _ -> "active_menu_item" },
        ) { _, item ->
            val actualIndex = state.activeIndexByItem[item] ?: -1
            CustomizeMenuActiveItem(item, actualIndex, state)
        }

        customizeMenuAvailableHeader(state)
        itemsIndexed(
            state.filteredAvailable,
            key = { _, item -> "avail_$item" },
            contentType = { _, _ -> "avail_menu_item" },
        ) { _, item ->
            CustomizeMenuAvailableItem(item, state)
        }
    }
}

/**
 * Displays the active menu section header.
 */
private fun LazyListScope.customizeMenuActiveHeader(state: CustomizeMenuScreenState) {
    item(key = "hdr_active", contentType = "section_header") {
        Text(
            text =
                "Aktif di menu " +
                    "(${state.activeItems.size}/${state.totalCount}) — ketuk panah untuk urutkan atau - untuk lepas",
            style = MaterialTheme.typography.bodyMedium,
            color = state.colors.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

/**
 * Displays the available menu section header.
 */
private fun LazyListScope.customizeMenuAvailableHeader(state: CustomizeMenuScreenState) {
    item(key = "hdr_avail", contentType = "section_header") {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Tersedia (${state.available.size} dari ${state.totalCount}) — ketuk + untuk tambah ke menu",
            style = MaterialTheme.typography.bodyMedium,
            color = state.colors.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

/**
 * Displays one active menu item.
 */
@Composable
private fun CustomizeMenuActiveItem(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    Column {
        CustomizeMenuActiveItemRow(item, actualIndex, state)
        HorizontalDivider(color = state.colors.divider)
    }
}

/**
 * Displays one active menu item row.
 */
@Composable
private fun CustomizeMenuActiveItemRow(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item,
            style = MaterialTheme.typography.bodyLarge,
            color = state.colors.ink,
            modifier = Modifier.weight(1f),
        )
        CustomizeMenuMoveUpButton(item, actualIndex, state)
        CustomizeMenuMoveDownButton(item, actualIndex, state)
        IconButton(
            onClick = { state.onToggleItem(item) },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Keluarkan", tint = state.colors.accentLabel)
        }
    }
}

/**
 * Returns the tint for a menu move button.
 */
private fun customizeMenuMoveTint(canMove: Boolean, colors: NoxColors): Color =
    if (canMove) {
        colors.ink
    } else {
        colors.muted.copy(alpha = 0.35f)
    }

/**
 * Displays the menu move up button.
 */
@Composable
private fun CustomizeMenuMoveUpButton(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    IconButton(
        onClick = { state.onMoveItem(item, true) },
        enabled = actualIndex > 0,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Default.ArrowUpward,
            contentDescription = "Naik",
            tint = customizeMenuMoveTint(actualIndex > 0, state.colors),
        )
    }
}

/**
 * Displays the menu move down button.
 */
@Composable
private fun CustomizeMenuMoveDownButton(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    IconButton(
        onClick = { state.onMoveItem(item, false) },
        enabled = actualIndex in 0 until state.activeItems.lastIndex,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Default.ArrowDownward,
            contentDescription = "Turun",
            tint = customizeMenuMoveTint(actualIndex in 0 until state.activeItems.lastIndex, state.colors),
        )
    }
}

/**
 * Displays one available menu item.
 */
@Composable
private fun CustomizeMenuAvailableItem(item: String, state: CustomizeMenuScreenState) {
    NoxRowItem(
        title = item,
        colors = state.colors,
        onClick = { state.onToggleItem(item) },
        trailing = {
            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = state.colors.accentLabel)
        },
    )
}

/**
 * Holds the customize context menu screen state.
 */
private data class CustomizeContextMenuScreenState(
    val settings: NoxSettings,
    val colors: NoxColors,
    val onBack: () -> Unit,
    val onToggleItem: (String) -> Unit,
    val onReset: () -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the customize context menu screen content.
 */
@Composable
private fun CustomizeContextMenuContent(state: CustomizeContextMenuScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.customize_context_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            trailing = { CustomizeContextMenuResetButton(state.onReset) },
        )
        CustomizeContextMenuList(state)
    }
}

/**
 * Displays the customize context menu reset button.
 */
@Composable
private fun CustomizeContextMenuResetButton(onReset: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(onClick = onReset) {
        Text(
            text = stringResource(R.string.action_reset),
            color = colors.accentLabel,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Displays the customize context menu list.
 */
@Composable
private fun ColumnScope.CustomizeContextMenuList(state: CustomizeContextMenuScreenState) {
    LazyColumn(
        modifier = customizeMenuListModifier(),
    ) {
        itemsIndexed(
            state.settings.contextMenuItems,
            key = { _, item -> item.id },
            contentType = { _, _ -> "context_menu_item" },
        ) { _, item ->
            CustomizeContextMenuItem(item, state)
        }
    }
}

/**
 * Displays one customize context menu item.
 */
@Composable
private fun CustomizeContextMenuItem(item: ContextMenuItem, state: CustomizeContextMenuScreenState) {
    NoxRowItem(
        title = item.label,
        colors = state.colors,
        showChevron = false,
        onClick = { state.onToggleItem(item.id) },
        trailing = {
            NoxToggleSwitch(
                checked = item.enabled,
                onCheckedChange = { state.onToggleItem(item.id) },
                colors = state.colors,
            )
        },
        modifier = Modifier.testTag("customize_context_item_${item.id}"),
    )
}

/**
 * Holds the proxy settings screen state.
 */
private data class ProxySettingsScreenState(
    val colors: NoxColors,
    val enabled: MutableState<Boolean>,
    val host: MutableState<String>,
    val portText: MutableState<String>,
    val onBack: () -> Unit,
    val onApplyProxy: (Boolean, String, Int) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the proxy settings screen content.
 */
@Composable
private fun ProxySettingsContent(state: ProxySettingsScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.proxy_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        ProxySettingsFields(state)
    }
}

/**
 * Displays the proxy settings fields.
 */
@Composable
private fun ColumnScope.ProxySettingsFields(state: ProxySettingsScreenState) {
    Column(
        modifier = customizationScrollableColumnModifier(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProxySettingsIntroText()
        ProxySettingsEnableRow(state)
        ProxySettingsHostField(state)
        ProxySettingsPortField(state)
        ProxySettingsApplyButton(state)
    }
}

/**
 * Displays the proxy settings intro text.
 */
@Composable
private fun ProxySettingsIntroText() {
    val colors = LocalNoxColors.current
    Text(
        text = "Arahkan trafik System WebView melalui HTTP proxy lokal/eksternal (AndroidX ProxyController).",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
    )
}

/**
 * Displays the proxy enable row.
 */
@Composable
private fun ProxySettingsEnableRow(state: ProxySettingsScreenState) {
    NoxRowItem(
        title = "Aktifkan proxy in-app",
        showChevron = false,
        trailing = {
            NoxToggleSwitch(
                checked = state.enabled.value,
                onCheckedChange = { state.enabled.value = it },
            )
        },
    )
}

/**
 * Returns the proxy text field colors.
 */
@Composable
private fun proxyTextFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )

/**
 * Returns the proxy port to apply from the port text.
 */
private fun proxyPortToApply(portText: String): Int =
    portText.toIntOrNull()?.coerceIn(1, MAX_PROXY_PORT) ?: DEFAULT_PROXY_PORT

/**
 * Displays the proxy host field.
 */
@Composable
private fun ProxySettingsHostField(state: ProxySettingsScreenState) {
    OutlinedTextField(
        value = state.host.value,
        onValueChange = { state.host.value = it },
        label = { Text("Host (mis. 127.0.0.1)") },
        singleLine = true,
        colors = proxyTextFieldColors(state.colors),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("proxy_host_input"),
    )
}

/**
 * Displays the proxy port field.
 */
@Composable
private fun ProxySettingsPortField(state: ProxySettingsScreenState) {
    OutlinedTextField(
        value = state.portText.value,
        onValueChange = { state.portText.value = it.filter { ch -> ch.isDigit() } },
        label = { Text("Port (mis. 8080)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = proxyTextFieldColors(state.colors),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("proxy_port_input"),
    )
}

/**
 * Displays the proxy apply button.
 */
@Composable
private fun ProxySettingsApplyButton(state: ProxySettingsScreenState) {
    val colors = state.colors
    Button(
        onClick = {
            state.onApplyProxy(state.enabled.value, state.host.value, proxyPortToApply(state.portText.value))
        },
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("proxy_save_button"),
    ) {
        Text("Terapkan Proxy", fontWeight = FontWeight.Bold)
    }
}

/**
 * Holds the about screen state.
 */
private data class AboutScreenState(
    val colors: NoxColors,
    val onBack: () -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the about screen content.
 */
@Composable
private fun AboutContent(state: AboutScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.about_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        Column(
            modifier = customizationScrollableColumnModifier(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AboutHeader(state)
            AboutInfoRows()
        }
    }
}

/**
 * Displays the about screen header.
 */
@Composable
private fun AboutHeader(state: AboutScreenState) {
    val colors = state.colors
    Spacer(
        modifier =
            Modifier.height(
                if (state.inSheet) {
                    12.dp
                } else {
                    24.dp
                },
            ),
    )
    NoxWordmark(fontSize = 48.sp)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.home_tagline),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(24.dp))
}

/**
 * Displays the about screen info rows.
 */
@Composable
private fun AboutInfoRows() {
    NoxRowItem(title = "Versi", value = BuildConfig.VERSION_NAME, showChevron = false)
    NoxRowItem(title = "Package", value = "com.onlasdan.nox", showChevron = false)
    NoxRowItem(title = "Engine", value = "Android System WebView", showChevron = false)
    NoxRowItem(title = "Penyimpanan", value = "Lokal (Room + DataStore)", showChevron = false)
    NoxRowItem(title = "Lisensi", value = "MIT License", showChevron = false)
}
