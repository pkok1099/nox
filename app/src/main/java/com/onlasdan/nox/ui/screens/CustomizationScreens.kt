@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.BuildConfig
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.theme.LightNoxColors
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NightNoxColors
import kotlin.math.roundToInt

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
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val tabs = listOf("Logo", "Search bar", "Background", "Favorites", "Advanced")
    var selectedTab by remember { mutableIntStateOf(0) }
    val c = settings.customization
    if (!inSheet) {
        BackHandler { onBack() }
    }

    val galleryPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                ext.actions.onImportHomepageBackground(uri)
            }
        }

    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, c.backgroundImagePath) {
        value =
            decodeSampledImageBitmap(
                path = c.backgroundImagePath,
                reqWidth = 1080,
                reqHeight = 720,
            )
    }

    val previewIsDark = c.backgroundThemeColor == "Dark" || colors.isNight
    val previewColors =
        if (previewIsDark) {
            NightNoxColors
        } else {
            LightNoxColors
        }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.customization_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize(),
        ) {
            // Live Homepage Preview Card
            CompositionLocalProvider(LocalNoxColors provides previewColors) {
                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(4.dp),
                    color =
                        if (previewIsDark) {
                            previewColors.background
                        } else {
                            previewColors.softSurface
                        },
                    border = BorderStroke(1.dp, previewColors.hairline),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val bitmap = previewBitmap
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                            val overlayAlpha = (c.backgroundOpacityPercent.coerceIn(0, PERCENT_MAX) / PERCENT_MAX_FLOAT)
                            if (overlayAlpha > 0f) {
                                Box(
                                    modifier =
                                        Modifier
                                            .matchParentSize()
                                            .background(
                                                (
                                                    if (previewIsDark) {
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
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            NoxWordmark(fontSize = 32.sp)
                            if (c.searchPartShow) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape =
                                        RoundedCornerShape(
                                            (
                                                c.searchCornerRadiusPercent *
                                                    SEARCH_CORNER_RADIUS_FACTOR
                                            ).dp,
                                        ),
                                    color = previewColors.surface,
                                    border =
                                        BorderStroke(
                                            c.searchBorderWidthPx.coerceIn(MIN_BORDER_WIDTH_PX, MAX_BORDER_WIDTH_PX).dp,
                                            previewColors.hairline,
                                        ),
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = previewColors.muted,
                                            modifier = Modifier.size(18.dp),
                                        )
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
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("W", "G", "M", "K").forEach { letter ->
                                    Surface(
                                        modifier =
                                            Modifier.size(
                                                c.favoriteWidthPx
                                                    .coerceIn(
                                                        MIN_FAVORITE_WIDTH_PX,
                                                        MAX_FAVORITE_WIDTH_PX,
                                                    ).dp,
                                            ),
                                        shape =
                                            RoundedCornerShape(
                                                (
                                                    c.favoriteCornerRadiusPercent *
                                                        FAVORITE_CORNER_RADIUS_FACTOR
                                                ).dp,
                                            ),
                                        color = previewColors.surface,
                                        border = BorderStroke(1.dp, previewColors.hairline),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                letter,
                                                fontWeight = FontWeight.Bold,
                                                color = previewColors.ink,
                                                fontSize = 13.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor =
                    if (inSheet) {
                        Color.Transparent
                    } else {
                        colors.background
                    },
                contentColor = colors.accentLabel,
                edgePadding =
                    if (inSheet) {
                        12.dp
                    } else {
                        16.dp
                    },
                indicator = {
                    if (selectedTab < tabs.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(selectedTab),
                            color = colors.accentLabel,
                        )
                    }
                },
                divider = { HorizontalDivider(color = colors.divider) },
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight =
                                    if (selectedTab == index) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                color =
                                    if (selectedTab == index) {
                                        colors.accentLabel
                                    } else {
                                        colors.muted
                                    },
                            )
                        },
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        NoxConnectedOptionGroup(
                            label = "Logo width",
                            options = listOf("Adaptive", "Fixed"),
                            selected = c.logoWidthMode,
                            onSelect = { mode -> onUpdateCustomization { it.copy(logoWidthMode = mode) } },
                        )
                        NoxRowItem(title = "Height", value = "${c.logoHeightPx}px", onClick = {
                            onUpdateCustomization {
                                val next =
                                    if (it.logoHeightPx >=
                                        LOGO_HEIGHT_MAX_PX
                                    ) {
                                        LOGO_HEIGHT_MIN_PX
                                    } else {
                                        it.logoHeightPx +
                                            LOGO_HEIGHT_STEP_PX
                                    }
                                it.copy(logoHeightPx = next)
                            }
                        })
                        NoxRowItem(title = "Corner radius", value = "${c.logoCornerRadiusPercent}%", onClick = {
                            onUpdateCustomization {
                                it.copy(
                                    logoCornerRadiusPercent =
                                        (it.logoCornerRadiusPercent + LOGO_CORNER_RADIUS_STEP) %
                                            LOGO_CORNER_RADIUS_CYCLE,
                                )
                            }
                        })
                    }

                    1 -> {
                        NoxConnectedOptionGroup(
                            label = "Bar style",
                            options = listOf("Line", "Filled"),
                            selected = c.searchBarStyle,
                            onSelect = { style -> onUpdateCustomization { it.copy(searchBarStyle = style) } },
                        )
                        NoxRowItem(title = "Corner radius", value = "${c.searchCornerRadiusPercent}%", onClick = {
                            onUpdateCustomization {
                                val next =
                                    when (it.searchCornerRadiusPercent) {
                                        SEARCH_CORNER_RADIUS_FULL -> SEARCH_CORNER_RADIUS_HALF
                                        SEARCH_CORNER_RADIUS_HALF -> SEARCH_CORNER_RADIUS_SMALL
                                        else -> SEARCH_CORNER_RADIUS_FULL
                                    }
                                it.copy(searchCornerRadiusPercent = next)
                            }
                        })
                        NoxRowItem(title = "Opacity", value = "${c.searchOpacityPercent}%", onClick = {
                            onUpdateCustomization {
                                it.copy(
                                    searchOpacityPercent =
                                        (it.searchOpacityPercent + SEARCH_OPACITY_STEP) % SEARCH_OPACITY_CYCLE,
                                )
                            }
                        })
                        NoxRowItem(title = "Border width", value = "${c.searchBorderWidthPx}px", onClick = {
                            onUpdateCustomization {
                                val next = (it.searchBorderWidthPx % BORDER_WIDTH_CYCLE) + 1
                                it.copy(searchBorderWidthPx = next)
                            }
                        })
                    }

                    2 -> {
                        NoxConnectedOptionGroup(
                            label = "Theme color",
                            options = listOf("Light", "Dark"),
                            selected = c.backgroundThemeColor,
                            onSelect = { theme -> onUpdateCustomization { it.copy(backgroundThemeColor = theme) } },
                        )
                        NoxRowItem(title = "Opacity", value = "${c.backgroundOpacityPercent}%", onClick = {
                            onUpdateCustomization {
                                it.copy(
                                    backgroundOpacityPercent =
                                        (it.backgroundOpacityPercent + BACKGROUND_OPACITY_STEP) %
                                            BACKGROUND_OPACITY_CYCLE,
                                )
                            }
                        })
                        NoxRowItem(
                            title = "Background from gallery",
                            value =
                                if (c.backgroundImagePath.isNotBlank()) {
                                    "Custom"
                                } else {
                                    "None"
                                },
                            modifier = Modifier.testTag("customize_background_gallery"),
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        )
                        if (c.backgroundImagePath.isNotBlank()) {
                            NoxRowItem(
                                title = "Remove background image",
                                showChevron = false,
                                modifier = Modifier.testTag("customize_background_remove"),
                                onClick = ext.actions.onClearHomepageBackground,
                            )
                        }
                    }

                    TAB_FAVORITES_INDEX -> {
                        NoxRowItem(title = "Width", value = "${c.favoriteWidthPx}px", onClick = {
                            onUpdateCustomization {
                                val next =
                                    if (it.favoriteWidthPx >=
                                        FAVORITE_WIDTH_MAX_PX
                                    ) {
                                        FAVORITE_WIDTH_MIN_PX
                                    } else {
                                        it.favoriteWidthPx +
                                            FAVORITE_WIDTH_STEP_PX
                                    }
                                it.copy(favoriteWidthPx = next)
                            }
                        })
                        NoxRowItem(title = "Height", value = c.favoriteHeightMode, showChevron = false)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Corner radius", style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                                Text("0–20dp", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                            }
                            Text(
                                text =
                                    "${c.favoriteCornerRadiusPercent}% · " +
                                        "${(c.favoriteCornerRadiusPercent * 0.2f).roundToInt()}dp",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentLabel,
                            )
                        }
                        Slider(
                            value = c.favoriteCornerRadiusPercent.toFloat(),
                            onValueChange = { v ->
                                onUpdateCustomization {
                                    it.copy(favoriteCornerRadiusPercent = v.roundToInt().coerceIn(0, PERCENT_MAX))
                                }
                            },
                            valueRange = 0f..PERCENT_MAX_FLOAT,
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = colors.accentLabel,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = colors.hairline,
                                    activeTickColor = colors.surface,
                                    inactiveTickColor = colors.muted,
                                ),
                            modifier = Modifier.testTag("customize_favorite_corner_radius_slider"),
                        )
                        NoxRowItem(title = "Icon style", value = c.favoriteIconStyle, showChevron = false)
                        NoxRowItem(title = "Icon color", value = c.favoriteIconColor, showChevron = false)
                    }

                    TAB_ADVANCED_INDEX -> {
                        NoxConnectedOptionGroup(
                            label = "Search location",
                            options = listOf("Top", "Center"),
                            selected = c.searchLocation,
                            onSelect = { loc -> onUpdateCustomization { it.copy(searchLocation = loc) } },
                        )
                        NoxConnectedOptionGroup(
                            label = "Efek blur (navbar & sheet)",
                            options = listOf("Blur", "Solid", "Transparan"),
                            selected = c.backdropStyle,
                            onSelect = { style -> onUpdateCustomization { it.copy(backdropStyle = style) } },
                        )
                        NoxRowItem(
                            title = "Search part",
                            value =
                                if (c.searchPartShow) {
                                    "Show"
                                } else {
                                    "Hide"
                                },
                            onClick = { onUpdateCustomization { it.copy(searchPartShow = !it.searchPartShow) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoxConnectedOptionGroup(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option == selected
                val shapes =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { onSelect(option) },
                    shapes = shapes,
                    colors =
                        ToggleButtonDefaults.toggleButtonColors(
                            containerColor = colors.surface,
                            contentColor = colors.ink,
                            checkedContainerColor = colors.accentDeep,
                            checkedContentColor = Color.White,
                        ),
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton }
                            .testTag("customize_${label.lowercase().replace(" ", "_")}_${option.lowercase()}"),
                ) {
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
            }
        }
    }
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
    var query by remember { mutableStateOf("") }
    val totalCount = NoxDefaults.allCustomizeMenuItems.size
    val available = NoxDefaults.allCustomizeMenuItems.filterNot { activeItems.contains(it) }
    val filteredActive =
        if (query.isBlank()) {
            activeItems
        } else {
            activeItems.filter {
                it.contains(
                    query,
                    ignoreCase = true,
                )
            }
        }
    val filteredAvailable =
        if (query.isBlank()) {
            available
        } else {
            available.filter {
                it.contains(
                    query,
                    ignoreCase = true,
                )
            }
        }
    if (!inSheet) {
        BackHandler { onBack() }
    }

    /**
     * The reset action of the .
     */
    val resetAction: @Composable () -> Unit = {
        TextButton(onClick = onReset, modifier = Modifier.testTag("customize_menu_reset")) {
            Text(
                text = stringResource(R.string.action_reset),
                color = colors.accentLabel,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "${stringResource(R.string.customize_menu_title)} ($totalCount)",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = resetAction,
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari dari $totalCount item menu…", color = colors.muted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.muted,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(4.dp),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline,
                    focusedContainerColor = colors.softSurface,
                    unfocusedContainerColor = colors.softSurface,
                    cursorColor = colors.accent,
                ),
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("customize_menu_search_input"),
        )

        val activeIndexByItem =
            remember(activeItems) {
                activeItems.withIndex().associate { (i, item) -> item to i }
            }
        LazyColumn(
            modifier =
                Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        ) {
            item(key = "hdr_active", contentType = "section_header") {
                Text(
                    text =
                        "Aktif di menu " +
                            "(${activeItems.size}/$totalCount) — ketuk panah untuk urutkan atau - untuk lepas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            itemsIndexed(filteredActive, key = {
                _,
                item,
                ->
                "active_$item"
            }, contentType = { _, _ -> "active_menu_item" }) { _, item ->
                val actualIndex = activeIndexByItem[item] ?: -1
                Column {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onMoveItem(item, true) },
                            enabled = actualIndex > 0,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Default.ArrowUpward,
                                contentDescription = "Naik",
                                tint =
                                    if (actualIndex > 0) {
                                        colors.ink
                                    } else {
                                        colors.muted.copy(alpha = 0.35f)
                                    },
                            )
                        }
                        IconButton(
                            onClick = { onMoveItem(item, false) },
                            enabled = actualIndex in 0 until activeItems.lastIndex,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Default.ArrowDownward,
                                contentDescription = "Turun",
                                tint =
                                    if (actualIndex in 0 until activeItems.lastIndex) {
                                        colors.ink
                                    } else {
                                        colors.muted.copy(alpha = 0.35f)
                                    },
                            )
                        }
                        IconButton(
                            onClick = { onToggleItem(item) },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Keluarkan", tint = colors.accentLabel)
                        }
                    }
                    HorizontalDivider(color = colors.divider)
                }
            }

            item(key = "hdr_avail", contentType = "section_header") {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Tersedia (${available.size} dari $totalCount) — ketuk + untuk tambah ke menu",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            itemsIndexed(filteredAvailable, key = {
                _,
                item,
                ->
                "avail_$item"
            }, contentType = { _, _ -> "avail_menu_item" }) { _, item ->
                NoxRowItem(
                    title = item,
                    colors = colors,
                    onClick = { onToggleItem(item) },
                    trailing = {
                        Icon(Icons.Default.Add, contentDescription = "Tambah", tint = colors.accentLabel)
                    },
                )
            }
        }
    }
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
    if (!inSheet) {
        BackHandler { onBack() }
    }

    /**
     * The reset action of the .
     */
    val resetAction: @Composable () -> Unit = {
        TextButton(onClick = onReset) {
            Text(
                text = stringResource(R.string.action_reset),
                color = colors.accentLabel,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.customize_context_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = resetAction,
        )
        LazyColumn(
            modifier =
                Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        ) {
            itemsIndexed(settings.contextMenuItems, key = {
                _,
                item,
                ->
                item.id
            }, contentType = { _, _ -> "context_menu_item" }) { _, item ->
                NoxRowItem(
                    title = item.label,
                    colors = colors,
                    showChevron = false,
                    onClick = { onToggleItem(item.id) },
                    trailing = {
                        NoxToggleSwitch(
                            checked = item.enabled,
                            onCheckedChange = { onToggleItem(item.id) },
                            colors = colors,
                        )
                    },
                    modifier = Modifier.testTag("customize_context_item_${item.id}"),
                )
            }
        }
    }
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
    var enabled by remember(settings.proxyEnabled) { mutableStateOf(settings.proxyEnabled) }
    var host by remember(settings.proxyHost) { mutableStateOf(settings.proxyHost) }
    var portText by remember(settings.proxyPort) { mutableStateOf(settings.proxyPort.toString()) }
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.proxy_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Arahkan trafik System WebView melalui HTTP proxy lokal/eksternal (AndroidX ProxyController).",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
            NoxRowItem(
                title = "Aktifkan proxy in-app",
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                    )
                },
            )
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host (mis. 127.0.0.1)") },
                singleLine = true,
                colors =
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
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("proxy_host_input"),
            )
            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Port (mis. 8080)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors =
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
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("proxy_port_input"),
            )
            Button(
                onClick = {
                    val port = portText.toIntOrNull()?.coerceIn(1, MAX_PROXY_PORT) ?: DEFAULT_PROXY_PORT
                    onApplyProxy(enabled, host, port)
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
    }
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
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.about_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(
                modifier =
                    Modifier.height(
                        if (inSheet) {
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
            NoxRowItem(title = "Versi", value = BuildConfig.VERSION_NAME, showChevron = false)
            NoxRowItem(title = "Package", value = "com.onlasdan.nox", showChevron = false)
            NoxRowItem(title = "Engine", value = "Android System WebView", showChevron = false)
            NoxRowItem(title = "Penyimpanan", value = "Lokal (Room + DataStore)", showChevron = false)
            NoxRowItem(title = "Lisensi", value = "MIT License", showChevron = false)
        }
    }
}
