@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxSearchField
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val FRAME_DELAY_MS = 16L
private const val MENU_GRID_COLUMNS = 5
private const val LONG_PRESS_BLOCK_MS = 5000L
private const val LONG_PRESS_FEEDBACK_MS = 180L
private const val FADE_ALPHA_EPSILON = 0.01f
private const val DIMMED_ALPHA = 0.38f
private const val DRAG_SCALE = 1.10f
private const val DRAGGING_Z_INDEX = 10f

@Composable
/**
 * Displays the menu screen.
 */
public fun MenuScreen(
    settings: NoxSettings,
    isDesktopActive: Boolean,
    isIncognitoNext: Boolean,
    onMenuItemClick: (String) -> Unit,
    onReorderMenuItems: (List<String>) -> Unit = {},
    onCustomizeMenu: (() -> Unit)? = null,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(NoxPalette.GlassMenu)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
        ) {
            MenuPanelContent(
                settings = settings,
                isDesktopActive = isDesktopActive,
                isIncognitoNext = isIncognitoNext,
                onMenuItemClick = onMenuItemClick,
                onReorderMenuItems = onReorderMenuItems,
                onCustomizeMenu = onCustomizeMenu,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onClose,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("menu_close_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    color = NoxPalette.GlassCloseText,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
/**
 * Displays the menu panel content.
 */
public fun MenuPanelContent(
    settings: NoxSettings,
    isDesktopActive: Boolean,
    isIncognitoNext: Boolean,
    onMenuItemClick: (String) -> Unit,
    onReorderMenuItems: (List<String>) -> Unit = {},
    onCustomizeMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val gridSpacing = 8.dp
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val touchSlopPx = LocalViewConfiguration.current.touchSlop
    val latestActiveMenuItems by rememberUpdatedState(settings.activeMenuItems)
    val latestOnReorderMenuItems by rememberUpdatedState(onReorderMenuItems)

    var searchQuery by remember { mutableStateOf("") }
    val isFiltering = searchQuery.isNotBlank()
    val latestIsFiltering by rememberUpdatedState(isFiltering)

    var orderedItems by remember { mutableStateOf(settings.activeMenuItems) }
    var draggedItemKey by remember { mutableStateOf<String?>(null) }
    var longPressedItemKey by remember { mutableStateOf<String?>(null) }
    val longPressBlockUntilMs = remember { longArrayOf(0L) }
    var fingerPosition by remember { mutableStateOf(Offset.Zero) }
    var dragStartPosition by remember { mutableStateOf(Offset.Zero) }
    var fingerOffsetInItem by remember { mutableStateOf(Offset.Zero) }
    var draggedItemSize by remember { mutableStateOf(IntSize.Zero) }
    var hasDraggedBeyondSlop by remember { mutableStateOf(false) }
    var autoScrollVelocity by remember { mutableFloatStateOf(0f) }
    var activeTooltipLabel by remember { mutableStateOf<String?>(null) }
    var activeTooltipOffset by remember { mutableStateOf(IntOffset.Zero) }
    var activeTooltipSize by remember { mutableStateOf(IntSize.Zero) }

    val orderedIndexMap =
        remember(orderedItems) {
            orderedItems.withIndex().associate { (i, item) -> item to i }
        }
    val allIconsOrdered =
        remember(orderedItems) {
            orderedItems + NoxDefaults.allCustomizeMenuItems.filterNot { orderedItems.contains(it) }
        }
    val matchCount =
        remember(searchQuery, allIconsOrdered) {
            val trimmed = searchQuery.trim()
            if (trimmed.isEmpty()) {
                orderedItems.size
            } else {
                allIconsOrdered.count { it.contains(trimmed, ignoreCase = true) }
            }
        }
    val displayedItems =
        remember(searchQuery, orderedItems, allIconsOrdered) {
            val trimmed = searchQuery.trim()
            if (trimmed.isEmpty()) {
                orderedItems
            } else {
                val matches = allIconsOrdered.filter { it.contains(trimmed, ignoreCase = true) }
                val nonMatches = allIconsOrdered.filterNot { it.contains(trimmed, ignoreCase = true) }
                matches + nonMatches
            }
        }

    SideEffect {
        if (draggedItemKey == null && orderedItems != settings.activeMenuItems) {
            orderedItems = settings.activeMenuItems
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) {
            draggedItemKey = null
            autoScrollVelocity = 0f
            gridState.scrollToItem(0)
        }
    }

    fun trySwapAtPosition(
        pointerPos: Offset,
        itemKey: String,
        offsetInItem: Offset,
        itemSize: IntSize,
    ) {
        val center = (pointerPos - offsetInItem) + Offset(itemSize.width / 2f, itemSize.height / 2f)
        val targetInfo =
            gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                val targetKey = info.key as? String ?: return@firstOrNull false
                targetKey != itemKey &&
                    center.x >= info.offset.x &&
                    center.x <= info.offset.x + info.size.width &&
                    center.y >= info.offset.y &&
                    center.y <= info.offset.y + info.size.height
            } ?: return
        val targetKey = targetInfo.key as? String ?: return

        val currentList = orderedItems
        val fromIdx = orderedIndexMap[itemKey] ?: -1
        val toIdx = orderedIndexMap[targetKey] ?: -1
        if (fromIdx in currentList.indices && toIdx in currentList.indices && fromIdx != toIdx) {
            val updated = currentList.toMutableList()
            val moved = updated.removeAt(fromIdx)
            updated.add(toIdx, moved)
            orderedItems = updated
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(draggedItemKey) {
        val activeKey = draggedItemKey
        if (activeKey == null) {
            autoScrollVelocity = 0f
            return@LaunchedEffect
        }
        while (isActive) {
            if (autoScrollVelocity != 0f) {
                val scrolled = gridState.scrollBy(autoScrollVelocity)
                if (scrolled != 0f) {
                    trySwapAtPosition(fingerPosition, activeKey, fingerOffsetInItem, draggedItemSize)
                }
            }
            delay(FRAME_DELAY_MS)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.menu_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            if (draggedItemKey != null) {
                Surface(
                    modifier = Modifier.padding(end = 8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentDeep.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = draggedItemKey.orEmpty(),
                        color = colors.accentTextOnDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .widthIn(max = 140.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            if (onCustomizeMenu != null) {
                Surface(
                    modifier =
                        Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onCustomizeMenu)
                            .testTag("menu_customize_button"),
                    shape = RoundedCornerShape(4.dp),
                    color = Color.White.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DashboardCustomize,
                            contentDescription = stringResource(R.string.customize_menu_title),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Atur (${orderedItems.size}/${NoxDefaults.allCustomizeMenuItems.size})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        NoxSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Cari ${NoxDefaults.allCustomizeMenuItems.size} ikon menu…",
            inputTestTag = "menu_search_input",
            clearTestTag = "menu_search_clear_button",
            clearContentDescription = "Hapus pencarian",
            containerColor = Color.White.copy(alpha = 0.08f),
            borderColor =
                if (isFiltering) {
                    colors.accent.copy(alpha = 0.55f)
                } else {
                    Color.White.copy(alpha = 0.14f)
                },
            textColor = Color.White,
            mutedColor = NoxPalette.GlassMutedText,
            iconTint =
                if (isFiltering) {
                    colors.accentTextOnDark
                } else {
                    NoxPalette.GlassMutedText
                },
            cursorColor = colors.accent,
            modifier = Modifier.padding(bottom = 12.dp),
            trailingContent =
                if (isFiltering) {
                    {
                        Text(
                            text = "$matchCount/${NoxDefaults.allCustomizeMenuItems.size}",
                            color =
                                if (matchCount > 0) {
                                    colors.accentTextOnDark
                                } else {
                                    NoxPalette.GlassMutedText
                                },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                } else {
                    null
                },
        )
        NoxStandardMotionTheme {
            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
            val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
            val fastTileSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
            val hasMoreBelow by remember { derivedStateOf { gridState.canScrollForward } }
            val bottomFadeAlphaState =
                animateFloatAsState(
                    targetValue =
                        if (hasMoreBelow) {
                            1f
                        } else {
                            0f
                        },
                    animationSpec = fastEffects,
                    label = "menu_grid_bottom_fade",
                )

            // K-08: resolve LocalExtendedFeatures sekali di parent (di atas grid) dan
            // teruskan nilai turunan sebagai Boolean biasa — sebelumnya tiap tile
            // membaca Local di dalam items(), sehingga setiap perubahan extendedState
            // (game mode / read-aloud / dst.) menginvalidasi semua tile.
            val extendedState = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state
            val isGameModeActive = extendedState.isGameMode
            val isReadAloudActive = extendedState.readAloudState.isActive

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(MENU_GRID_COLUMNS),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .testTag("menu_icon_grid")
                            .pointerInput(Unit) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startOffset ->
                                        val hit =
                                            gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                startOffset.x >= info.offset.x &&
                                                    startOffset.x <= info.offset.x + info.size.width &&
                                                    startOffset.y >= info.offset.y &&
                                                    startOffset.y <= info.offset.y + info.size.height
                                            }
                                        val hitKey = hit?.key as? String
                                        if (hit != null && hitKey != null) {
                                            longPressedItemKey = hitKey
                                            longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_BLOCK_MS
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            activeTooltipLabel = hitKey
                                            activeTooltipOffset = hit.offset
                                            activeTooltipSize = hit.size
                                            if (!latestIsFiltering) {
                                                draggedItemKey = hitKey
                                                dragStartPosition = startOffset
                                                fingerPosition = startOffset
                                                fingerOffsetInItem = startOffset -
                                                    Offset(
                                                        hit.offset.x.toFloat(),
                                                        hit.offset.y.toFloat(),
                                                    )
                                                draggedItemSize = hit.size
                                                hasDraggedBeyondSlop = false
                                                autoScrollVelocity = 0f
                                            }
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        val activeKey = draggedItemKey ?: return@detectDragGesturesAfterLongPress
                                        change.consume()
                                        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_BLOCK_MS
                                        fingerPosition += dragAmount
                                        if (!hasDraggedBeyondSlop &&
                                            (fingerPosition - dragStartPosition).getDistance() > touchSlopPx
                                        ) {
                                            hasDraggedBeyondSlop = true
                                            activeTooltipLabel = null
                                        }
                                        val edgeThresholdPx = 52.dp.toPx()
                                        val maxSpeed = 12.dp.toPx()
                                        autoScrollVelocity =
                                            when {
                                                fingerPosition.y < edgeThresholdPx -> {
                                                    val factor =
                                                        ((edgeThresholdPx - fingerPosition.y) / edgeThresholdPx)
                                                            .coerceIn(
                                                                0f,
                                                                1f,
                                                            )
                                                    -maxSpeed * factor
                                                }

                                                fingerPosition.y > size.height - edgeThresholdPx -> {
                                                    val factor =
                                                        (
                                                            (fingerPosition.y - (size.height - edgeThresholdPx)) /
                                                                edgeThresholdPx
                                                        ).coerceIn(0f, 1f)
                                                    maxSpeed * factor
                                                }

                                                else -> {
                                                    0f
                                                }
                                            }
                                        trySwapAtPosition(
                                            pointerPos = fingerPosition,
                                            itemKey = activeKey,
                                            offsetInItem = fingerOffsetInItem,
                                            itemSize = draggedItemSize,
                                        )
                                    },
                                    onDragEnd = {
                                        val activeKey = draggedItemKey
                                        val releasedLongKey = longPressedItemKey
                                        draggedItemKey = null
                                        autoScrollVelocity = 0f
                                        hasDraggedBeyondSlop = false
                                        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_FEEDBACK_MS
                                        coroutineScope.launch {
                                            delay(LONG_PRESS_FEEDBACK_MS)
                                            if (longPressedItemKey == releasedLongKey) {
                                                longPressedItemKey = null
                                            }
                                        }
                                        if (activeKey != null && orderedItems != latestActiveMenuItems) {
                                            latestOnReorderMenuItems(orderedItems)
                                        }
                                    },
                                    onDragCancel = {
                                        val releasedLongKey = longPressedItemKey
                                        draggedItemKey = null
                                        autoScrollVelocity = 0f
                                        hasDraggedBeyondSlop = false
                                        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_FEEDBACK_MS
                                        coroutineScope.launch {
                                            delay(LONG_PRESS_FEEDBACK_MS)
                                            if (longPressedItemKey == releasedLongKey) {
                                                longPressedItemKey = null
                                            }
                                        }
                                        orderedItems = latestActiveMenuItems
                                    },
                                )
                            }.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithCache {
                                val fadeHeightPx = 24.dp.toPx().coerceAtMost(size.height)
                                val fadeBrush =
                                    if (fadeHeightPx > 0f) {
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black),
                                            startY = size.height - fadeHeightPx,
                                            endY = size.height,
                                        )
                                    } else {
                                        null
                                    }
                                onDrawWithContent {
                                    drawContent()
                                    val fadeAlpha = bottomFadeAlphaState.value
                                    if (fadeBrush != null && fadeAlpha > FADE_ALPHA_EPSILON) {
                                        drawRect(
                                            brush = fadeBrush,
                                            topLeft = Offset(0f, size.height - fadeHeightPx),
                                            size = Size(size.width, fadeHeightPx),
                                            alpha = fadeAlpha,
                                            blendMode = BlendMode.DstOut,
                                        )
                                    }
                                }
                            },
                ) {
                    items(
                        items = displayedItems,
                        key = { it },
                        contentType = { label ->
                            if (isToggleMenuItem(label)) {
                                "menu_tile_toggle"
                            } else {
                                "menu_tile"
                            }
                        },
                    ) { label ->
                        val isToggleItem = isToggleMenuItem(label)
                        val isStatusActive =
                            when (label) {
                                "Night mode" -> settings.nightMode
                                "Desktop site" -> isDesktopActive
                                "Incognito mode" -> isIncognitoNext
                                "Show images" -> settings.showImages
                                "Ad blocking" -> settings.adBlockingEnabled
                                "Game mode" -> isGameModeActive
                                "Read aloud" -> isReadAloudActive
                                else -> false
                            }
                        val trimmedQuery = searchQuery.trim()
                        val isSearchMatch = isFiltering && label.contains(trimmedQuery, ignoreCase = true)
                        val isDimmedBySearch = isFiltering && !isSearchMatch
                        // K-08: nilai animasi dibaca di fase Draw (graphicsLayer di bawah),
                        // bukan via `by` di Composition — tile tidak recompose tiap frame
                        // tween filter (180ms) / drag (120ms); hanya Draw yang jalan ulang.
                        val tileAlphaState =
                            animateFloatAsState(
                                targetValue =
                                    if (isDimmedBySearch) {
                                        DIMMED_ALPHA
                                    } else {
                                        1f
                                    },
                                animationSpec = fastEffects,
                                label = "menu_tile_search_alpha",
                            )
                        val isDragging = label == draggedItemKey
                        val dragScaleState =
                            animateFloatAsState(
                                targetValue =
                                    if (isDragging) {
                                        DRAG_SCALE
                                    } else {
                                        1f
                                    },
                                animationSpec = fastTileSpatial,
                                label = "menu_tile_drag_scale",
                            )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .zIndex(
                                        if (isDragging) {
                                            1f
                                        } else {
                                            0f
                                        },
                                    ).then(
                                        if (!isDragging) {
                                            Modifier.animateItem()
                                        } else {
                                            Modifier
                                        },
                                    ).graphicsLayer {
                                        if (isDragging) {
                                            val currentItemInfo =
                                                gridState.layoutInfo.visibleItemsInfo.firstOrNull {
                                                    it.key ==
                                                        label
                                                }
                                            if (currentItemInfo != null) {
                                                val offset =
                                                    (fingerPosition - fingerOffsetInItem) -
                                                        Offset(
                                                            currentItemInfo.offset.x.toFloat(),
                                                            currentItemInfo.offset.y.toFloat(),
                                                        )
                                                translationX = offset.x
                                                translationY = offset.y
                                            }
                                        }
                                        scaleX = dragScaleState.value
                                        scaleY = dragScaleState.value
                                        alpha = tileAlphaState.value
                                    },
                        ) {
                            if (isToggleItem) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .testTag("menu_item_${label.lowercase().replace(" ", "_")}")
                                            .clickable(
                                                enabled = draggedItemKey == null && longPressedItemKey == null,
                                            ) {
                                                if (draggedItemKey == null &&
                                                    longPressedItemKey == null &&
                                                    SystemClock.uptimeMillis() > longPressBlockUntilMs[0]
                                                ) {
                                                    focusManager.clearFocus()
                                                    onMenuItemClick(label)
                                                }
                                            },
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isStatusActive) {
                                                        colors.accent
                                                    } else {
                                                        Color.White.copy(
                                                            alpha = 0.26f,
                                                        )
                                                    },
                                                ),
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = iconForMenuItem(label),
                                            contentDescription = label,
                                            tint =
                                                if (isStatusActive || isSearchMatch) {
                                                    colors.accent
                                                } else {
                                                    Color.White
                                                },
                                            modifier = Modifier.size(24.dp),
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = displayLabelForMenuItem(label),
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .testTag("menu_item_${label.lowercase().replace(" ", "_")}")
                                            .clickable(
                                                enabled = draggedItemKey == null && longPressedItemKey == null,
                                            ) {
                                                if (draggedItemKey == null &&
                                                    longPressedItemKey == null &&
                                                    SystemClock.uptimeMillis() > longPressBlockUntilMs[0]
                                                ) {
                                                    focusManager.clearFocus()
                                                    onMenuItemClick(label)
                                                }
                                            },
                                ) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 4.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = iconForMenuItem(label),
                                            contentDescription = label,
                                            tint =
                                                if (isSearchMatch) {
                                                    colors.accent
                                                } else {
                                                    Color.White
                                                },
                                            modifier = Modifier.size(24.dp),
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = displayLabelForMenuItem(label),
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                val tooltipLabel = activeTooltipLabel
                if (tooltipLabel != null) {
                    Surface(
                        color = NoxPalette.NightElevated,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(4.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        modifier =
                            Modifier
                                .offset {
                                    val centerX = activeTooltipOffset.x + activeTooltipSize.width / 2
                                    val y = (activeTooltipOffset.y - 40.dp.roundToPx()).coerceAtLeast(0)
                                    IntOffset((centerX - 48.dp.roundToPx()).coerceAtLeast(0), y)
                                }.zIndex(DRAGGING_Z_INDEX),
                    ) {
                        Text(
                            text = tooltipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** Tile dengan dot status (toggle) vs tile biasa — dipakai contentType grid + item. */
private fun isToggleMenuItem(label: String): Boolean =
    label == "Night mode" ||
        label == "Desktop site" ||
        label == "Incognito mode" ||
        label == "Show images" ||
        label == "Ad blocking" ||
        label == "Game mode" ||
        label == "Read aloud"

/** Label pendek untuk grid menu (kunci item tetap label penuh, hanya tampilan dipendekkan). */
private fun displayLabelForMenuItem(label: String): String =
    when (label) {
        "Add to home screen" -> "Add to home"
        "Site configuration" -> "Site config"
        else -> label
    }

private fun iconForMenuItem(label: String): ImageVector =
    when (label) {
        "Night mode" -> Icons.Outlined.DarkMode
        "Bookmarks" -> Icons.Outlined.BookmarkBorder
        "History" -> Icons.Outlined.History
        "Downloads" -> Icons.Outlined.Download
        "Incognito mode" -> Icons.Outlined.VisibilityOff
        "Share" -> Icons.Outlined.Share
        "Add bookmark" -> Icons.Outlined.AddCircleOutline
        "Add favorite" -> Icons.Outlined.StarOutline
        "Desktop site" -> Icons.Outlined.DesktopWindows
        "Tools" -> Icons.Outlined.Build
        "Settings" -> Icons.Outlined.Settings
        "Find in page" -> Icons.Outlined.Search
        "Translate" -> Icons.Outlined.Translate
        "View source", "Scripts" -> Icons.Outlined.Code
        "Show images" -> Icons.Outlined.Image
        "Resource sniffer" -> Icons.Outlined.Layers
        "User-agent" -> Icons.Outlined.Devices
        "Network log" -> Icons.Outlined.Terminal
        "Site configuration" -> Icons.Outlined.Tune
        "Read aloud" -> Icons.AutoMirrored.Outlined.VolumeUp
        "Reload" -> Icons.Outlined.Refresh
        "Reader mode" -> Icons.Outlined.Book
        "AI" -> Icons.Outlined.AutoAwesome
        "Save" -> Icons.Outlined.Save
        "Saved pages" -> Icons.Outlined.Bookmarks
        "Text size" -> Icons.Outlined.FormatSize
        "Print/PDF" -> Icons.Outlined.Print
        "Add to home screen" -> Icons.AutoMirrored.Outlined.AddToHomeScreen
        "Customize menu" -> Icons.Outlined.DashboardCustomize
        "Open with" -> Icons.AutoMirrored.Outlined.OpenInNew
        "Report abuse" -> Icons.Outlined.Flag
        "Full-screen" -> Icons.Outlined.Fullscreen
        "Mark as ad" -> Icons.Outlined.Block
        "Ad blocking" -> Icons.Outlined.Shield
        "Orientation" -> Icons.Outlined.ScreenRotation
        "Clear data" -> Icons.Outlined.DeleteSweep
        "Game mode" -> Icons.Outlined.SportsEsports
        else -> Icons.Outlined.Folder
    }

@Composable
/**
 * Displays the tools screen.
 */
public fun ToolsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit,
    onReaderMode: () -> Unit,
    onToggleShowImages: () -> Unit,
    onOpenUserAgent: () -> Unit,
    onOpenSiteConfig: () -> Unit,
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
            title = stringResource(R.string.tools_title),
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
        ) {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            NoxRowItem(
                title = "Find in page",
                leadingIcon = Icons.Outlined.Search,
                onClick = onFindInPage,
                modifier = Modifier.testTag("tool_find_in_page"),
            )
            NoxRowItem(
                title = "Translate",
                subtitle = "Terjemahkan halaman aktif",
                value = settings.translateTargetLang.uppercase(),
                leadingIcon = Icons.Outlined.Translate,
                onClick = ext.actions.onOpenTranslate,
                modifier = Modifier.testTag("tool_translate"),
            )
            NoxRowItem(
                title = "View source",
                leadingIcon = Icons.Outlined.Code,
                onClick = onViewSource,
                modifier = Modifier.testTag("tool_view_source"),
            )
            NoxRowItem(
                title = "Read aloud",
                subtitle =
                    if (ext.state.readAloudState.isActive) {
                        "Sedang membacakan…"
                    } else {
                        "Bacakan artikel dengan TTS perangkat"
                    },
                leadingIcon = Icons.AutoMirrored.Outlined.VolumeUp,
                onClick = ext.actions.onStartReadAloud,
                modifier = Modifier.testTag("tool_read_aloud"),
            )
            NoxRowItem(
                title = "Reader mode",
                leadingIcon = Icons.Outlined.Book,
                onClick = onReaderMode,
                modifier = Modifier.testTag("tool_reader_mode"),
            )
            NoxRowItem(
                title = "Show images",
                subtitle =
                    if (settings.showImages) {
                        "Gambar dimuat"
                    } else {
                        "Gambar disembunyikan"
                    },
                leadingIcon = Icons.Outlined.Image,
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.showImages,
                        onCheckedChange = { onToggleShowImages() },
                    )
                },
                modifier = Modifier.testTag("tool_show_images"),
            )
            NoxRowItem(
                title = "Resource sniffer",
                subtitle = "Deteksi video, audio, dan gambar",
                value =
                    ext.state.sniffedResources.size
                        .takeIf { it > 0 }
                        ?.toString(),
                leadingIcon = Icons.Outlined.Layers,
                onClick = ext.actions.onOpenResourceSniffer,
                modifier = Modifier.testTag("tool_resource_sniffer"),
            )
            NoxRowItem(
                title = "Network log",
                subtitle = "Catatan permintaan jaringan & blokir iklan",
                value =
                    ext.state.networkLogs.size
                        .takeIf { it > 0 }
                        ?.toString(),
                leadingIcon = Icons.Outlined.Terminal,
                onClick = ext.actions.onOpenNetworkLog,
                modifier = Modifier.testTag("tool_network_log"),
            )
            NoxRowItem(
                title = "Scripts",
                subtitle =
                    if (settings.scriptsEnabled) {
                        "${ext.state.userScripts.count {
                            it.enabled
                        }} aktif"
                    } else {
                        "Nonaktif"
                    },
                leadingIcon = Icons.Outlined.Code,
                onClick = ext.actions.onOpenScripts,
                modifier = Modifier.testTag("tool_scripts"),
            )
            NoxRowItem(
                title = "Ad blocking",
                subtitle =
                    if (settings.adBlockingEnabled) {
                        "${ext.state.blockedSessionCount} diblokir sesi ini"
                    } else {
                        "Nonaktif"
                    },
                value =
                    if (settings.adBlockingEnabled) {
                        "ON"
                    } else {
                        "OFF"
                    },
                leadingIcon = Icons.Outlined.Shield,
                onClick = ext.actions.onOpenAdBlocking,
                modifier = Modifier.testTag("tool_ad_blocking"),
            )
            NoxRowItem(
                title = "Mark as ad",
                subtitle = "Pilih elemen di halaman untuk disembunyikan",
                leadingIcon = Icons.Outlined.Block,
                onClick = ext.actions.onStartMarkAsAd,
                modifier = Modifier.testTag("tool_mark_as_ad"),
            )
            NoxRowItem(
                title = "Save",
                subtitle = "Simpan halaman untuk dibaca offline",
                leadingIcon = Icons.Outlined.Save,
                onClick = ext.actions.onSaveActivePageOffline,
                modifier = Modifier.testTag("tool_save_page"),
            )
            NoxRowItem(
                title = "Saved pages",
                value =
                    ext.state.savedPages.size
                        .takeIf { it > 0 }
                        ?.toString(),
                leadingIcon = Icons.Outlined.Bookmarks,
                onClick = ext.actions.onOpenSavedPages,
                modifier = Modifier.testTag("tool_saved_pages"),
            )
            NoxRowItem(
                title = "User-agent",
                value = settings.userAgentName,
                leadingIcon = Icons.Outlined.Language,
                onClick = onOpenUserAgent,
                modifier = Modifier.testTag("tool_user_agent"),
            )
            NoxRowItem(
                title = "Site configuration",
                subtitle = "All sites & per-situs",
                leadingIcon = Icons.Outlined.Tune,
                onClick = onOpenSiteConfig,
                modifier = Modifier.testTag("tool_site_config"),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
