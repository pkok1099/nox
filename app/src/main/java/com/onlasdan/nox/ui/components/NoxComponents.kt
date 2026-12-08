package com.onlasdan.nox.ui.components

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.NoxToastState
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.delay

private const val LOGO_LETTER_SPACING_SP = -1.8
private const val DEFAULT_FAVICON_SIZE_DP = 34
private const val SHEET_INPUT_DELAY_MS = 150L
private const val SHEET_DRAG_EPSILON = 0.5f
private const val NOISE_ALPHA_NIGHT = 0.04f
private const val NOISE_ALPHA_DAY = 0.02f
private const val SHEET_DRAG_DISMISS_THRESHOLD_PX = 140f
private const val SLIDE_IN_DIVISOR = 5
private const val SLIDE_OUT_DIVISOR = 6
private const val MAX_TAB_COUNT_DISPLAY = 99
private const val TAB_COUNT_TWO_DIGIT_FONT_SP = 10
private const val TAB_COUNT_LARGE_FONT_SP = 8
private const val TAB_COUNT_TWO_DIGIT_THRESHOLD = 10
private const val TEXT_SIZE_90_PERCENT = 90
private const val TEXT_SIZE_100_PERCENT = 100
private const val TEXT_SIZE_110_PERCENT = 110
private const val TEXT_SIZE_125_PERCENT = 125
private const val TEXT_SIZE_150_PERCENT = 150
private val TEXT_SIZE_QUICK_OPTIONS =
    listOf(
        TEXT_SIZE_90_PERCENT,
        TEXT_SIZE_100_PERCENT,
        TEXT_SIZE_110_PERCENT,
        TEXT_SIZE_125_PERCENT,
        TEXT_SIZE_150_PERCENT,
    )

@Composable
/**
 * Displays the nox wordmark.
 * @param fontSize the font size.
 * @param modifier the modifier.
 */
public fun NoxWordmark(
    fontSize: TextUnit = 52.sp,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Text(
        text =
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.ink)) { append("nox") }
                withStyle(SpanStyle(color = colors.accent)) { append(".") }
            },
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (LOGO_LETTER_SPACING_SP).sp,
        modifier = modifier,
    )
}

@Composable
/**
 * Displays the nox screen header.
 */
public fun NoxScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier =
                    Modifier
                        .size(48.dp)
                        .testTag("header_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Kembali",
                    tint = colors.ink,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
/**
 * Displays the nox sheet panel header.
 */
public fun NoxSheetPanelHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start =
                        if (onBack != null) {
                            4.dp
                        } else {
                            16.dp
                        },
                    end =
                        if (onClose != null) {
                            8.dp
                        } else {
                            16.dp
                        },
                    top = 4.dp,
                    bottom = 8.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier =
                    Modifier
                        .size(48.dp)
                        .testTag("sheet_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Kembali",
                    tint = colors.ink,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
        if (onClose != null) {
            IconButton(
                onClick = onClose,
                modifier =
                    Modifier
                        .size(48.dp)
                        .testTag("sheet_close_button_header"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup panel",
                    tint = colors.muted,
                )
            }
        }
    }
}

@Composable
/**
 * Displays the nox tab favicon.
 */
public fun NoxTabFavicon(
    letter: String,
    favicon: Bitmap? = null,
    highlighted: Boolean = false,
    sizeDp: Int = DEFAULT_FAVICON_SIZE_DP,
    modifier: Modifier = Modifier,
) {
    if (favicon != null && !favicon.isRecycled) {
        val imageBmp = remember(favicon) { favicon.asImageBitmap() }
        Image(
            bitmap = imageBmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                modifier
                    .size(sizeDp.dp)
                    .clip(RoundedCornerShape(4.dp)),
        )
    } else {
        NoxFaviconLetter(
            letter = letter,
            highlighted = highlighted,
            sizeDp = sizeDp,
            modifier = modifier,
        )
    }
}

@Composable
/**
 * Displays the nox favicon letter.
 */
public fun NoxFaviconLetter(
    letter: String,
    highlighted: Boolean = false,
    sizeDp: Int = DEFAULT_FAVICON_SIZE_DP,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val bg =
        if (highlighted) {
            colors.accentSoft
        } else {
            colors.softSurface
        }
    val border =
        if (highlighted) {
            colors.accentLabel
        } else {
            colors.hairline
        }
    val fg =
        if (highlighted) {
            colors.accentLabel
        } else {
            colors.ink
        }

    Box(
        modifier =
            modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.take(1).uppercase(),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
/**
 * Displays the nox toggle switch.
 */
public fun NoxToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
) {
    val motionScheme = MaterialTheme.motionScheme
    val trackColorState =
        animateColorAsState(
            targetValue =
                if (checked) {
                    colors.accent
                } else {
                    colors.hairline
                },
            animationSpec = motionScheme.fastEffectsSpec(),
            label = "switch_track",
        )
    val knobOffsetState =
        animateDpAsState(
            targetValue =
                if (checked) {
                    21.dp
                } else {
                    3.dp
                },
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "switch_knob",
        )

    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .width(46.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .drawBehind { drawRect(trackColorState.value) },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(knobOffsetState.value.roundToPx(), 0) }
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White),
            )
        }
    }
}

@Composable
/**
 * Displays the nox row item.
 */
public fun NoxRowItem(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    leadingIcon: ImageVector? = null,
    leadingLetter: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: NoxColors = LocalNoxColors.current,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(enabled = enabled, onClick = onClick)
                        } else {
                            Modifier
                        },
                    ).padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingLetter != null) {
                NoxFaviconLetter(letter = leadingLetter)
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailing != null) {
                trailing()
            } else {
                if (!value.isNullOrBlank()) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
    }
}

@Composable
/**
 * Displays the nox toast overlay.
 */
public fun NoxToastOverlay(
    toast: NoxToastState?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (toast == null) {
        return
    }
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(start = 16.dp, end = 16.dp, bottom = 86.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier =
                Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .testTag("nox_toast"),
            color = NoxPalette.Glass,
            contentColor = Color.White,
            border = BorderStroke(1.dp, NoxPalette.GlassBorder),
            shape = RoundedCornerShape(4.dp),
            shadowElevation = 10.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = toast.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                if (toast.canUndo) {
                    TextButton(
                        onClick = onUndo,
                        modifier = Modifier.testTag("toast_undo_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_undo),
                            color = LocalNoxColors.current.accentTextOnDark,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier =
                        Modifier
                            .size(44.dp)
                            .testTag("toast_dismiss_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup pesan",
                        tint = NoxPalette.NightMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
/**
 * Displays the nox bottom sheet stack.
 */
public fun NoxBottomSheetStack(
    sheets: List<NoxSheet>,
    onDismissTop: () -> Unit,
    onConfirmPadam: () -> Unit,
    onConfirmClearOnExit: (ClearDataSelection) -> Unit,
    onPickUserAgent: (String) -> Unit,
    onOpenCustomUserAgent: () -> Unit,
    onSaveCustomUserAgent: (String) -> Unit,
    onPickSearchEngine: (String) -> Unit,
    onOpenCustomSearchEngine: () -> Unit,
    onSaveCustomSearchEngine: (String, String, String) -> Unit,
    onPickHomepage: (String) -> Unit,
    onSaveCustomHomepageUrl: (String) -> Unit,
    onPickDownloadManager: (String) -> Unit,
    onPickDownloadLocation: (String) -> Unit,
    onPickVideoPlayer: (String) -> Unit,
    onPickAdBlock: (String) -> Unit,
    onPickTextSize: (Int) -> Unit,
    onPickOrientation: (String) -> Unit,
    onPickLanguage: (String) -> Unit,
    onPickFont: (String) -> Unit,
    initialClearSelection: ClearDataSelection,
) {
    val colors = LocalNoxColors.current
    val focusManager = LocalFocusManager.current
    val topSheet = sheets.lastOrNull()
    val lastNonNullSheet = remember { mutableStateOf<NoxSheet?>(null) }
    val lastDepth = remember { mutableStateOf(0) }
    val lastSheetSize = remember { intArrayOf(sheets.size) }
    SideEffect {
        if (topSheet != null) {
            lastNonNullSheet.value = topSheet
            lastDepth.value = sheets.size
        }
        if (sheets.isNotEmpty() && lastSheetSize[0] != sheets.size) {
            focusManager.clearFocus()
        }
        lastSheetSize[0] = sheets.size
    }

    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = sheets.isNotEmpty(),
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
    ) {
        val displayedSheet = topSheet ?: lastNonNullSheet.value ?: return@AnimatedVisibility
        val displayDepth =
            if (sheets.isNotEmpty()) {
                sheets.size
            } else {
                lastDepth.value
            }
        val sheetGuardKey = displayedSheet to displayDepth
        var dragOffsetY by remember(sheetGuardKey) { mutableFloatStateOf(0f) }
        var sheetAcceptsInput by remember(sheetGuardKey) { mutableStateOf(false) }

        LaunchedEffect(sheetGuardKey) {
            sheetAcceptsInput = false
            delay(SHEET_INPUT_DELAY_MS)
            sheetAcceptsInput = true
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .imePadding()
                    .then(
                        if (!sheetAcceptsInput) {
                            Modifier.pointerInput(sheetGuardKey) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        },
                    ).clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (sheetAcceptsInput) {
                            onDismissTop()
                        }
                    },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier =
                    Modifier
                        .animateEnterExit(
                            enter =
                                slideInVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                ) { it / 2 },
                            exit =
                                slideOutVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                ) { it / 2 },
                        ).graphicsLayer {
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                            translationY = dragOffsetY.coerceAtLeast(0f)
                            clip = true
                        }.widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                        ).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* consume click inside sheet */ },
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color =
                    when {
                        LocalFrostedBackdropState.current?.backdropStyle == "Transparan" -> Color.Transparent
                        colors.isNight -> NoxPalette.Glass
                        else -> colors.surface
                    },
                contentColor = colors.ink,
                border =
                    if (colors.isNight) {
                        BorderStroke(1.dp, NoxPalette.GlassBorder)
                    } else {
                        null
                    },
                tonalElevation = 0.dp,
            ) {
                val isTransparan = LocalFrostedBackdropState.current?.backdropStyle == "Transparan"
                val sheetBaseColor =
                    when {
                        isTransparan -> Color.Transparent
                        colors.isNight -> NoxPalette.Glass
                        else -> colors.surface
                    }
                MaterialExpressiveTheme(
                    colorScheme = MaterialTheme.colorScheme,
                    motionScheme = MaterialTheme.motionScheme,
                    typography = MaterialTheme.typography,
                    shapes = MaterialTheme.shapes,
                ) {
                    val isDraggingSheet by remember(sheetGuardKey) {
                        derivedStateOf { dragOffsetY > SHEET_DRAG_EPSILON }
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    if (sheetBaseColor != Color.Transparent) {
                                        drawRect(sheetBaseColor)
                                    }
                                },
                    ) {
                        FrostedGlassBackdrop(
                            tintColor =
                                if (colors.isNight) {
                                    NoxPalette.GlassFrostedSheet
                                } else {
                                    colors.surface.copy(alpha = 0.88f)
                                },
                            fallbackTintColor = colors.surface.copy(alpha = 0.94f),
                            blurRadius = 28.dp,
                            noiseAlpha =
                                if (colors.isNight) {
                                    NOISE_ALPHA_NIGHT
                                } else {
                                    NOISE_ALPHA_DAY
                                },
                            preferFullViewport = true,
                            blurEnabled = !this@AnimatedVisibility.transition.isRunning && !isDraggingSheet,
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .zIndex(1f),
                        )
                        Column(
                            modifier =
                                Modifier
                                    .zIndex(2f)
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            // Drag handle
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .pointerInput(sheetGuardKey) {
                                            detectVerticalDragGestures(
                                                onDragEnd = {
                                                    if (dragOffsetY > SHEET_DRAG_DISMISS_THRESHOLD_PX) {
                                                        onDismissTop()
                                                    }
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = { dragOffsetY = 0f },
                                                onVerticalDrag = { _, dragAmount ->
                                                    dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                                },
                                            )
                                        }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(44.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.hairline),
                                )
                            }

                            AnimatedContent(
                                targetState = displayedSheet to displayDepth,
                                contentKey = { "${it.first::class.simpleName}_${it.second}" },
                                transitionSpec = {
                                    if (targetState.second >= initialState.second) {
                                        (
                                            slideInHorizontally(motionScheme.fastSpatialSpec()) {
                                                it / SLIDE_IN_DIVISOR
                                            } +
                                                fadeIn(motionScheme.fastEffectsSpec())
                                        ) togetherWith
                                            (
                                                slideOutHorizontally(motionScheme.fastSpatialSpec()) {
                                                    -it / SLIDE_OUT_DIVISOR
                                                } +
                                                    fadeOut(motionScheme.fastEffectsSpec())
                                            )
                                    } else {
                                        (
                                            slideInHorizontally(motionScheme.fastSpatialSpec()) {
                                                -it / SLIDE_IN_DIVISOR
                                            } +
                                                fadeIn(motionScheme.fastEffectsSpec())
                                        ) togetherWith
                                            (
                                                slideOutHorizontally(motionScheme.fastSpatialSpec()) {
                                                    it / SLIDE_IN_DIVISOR
                                                } +
                                                    fadeOut(motionScheme.fastEffectsSpec())
                                            )
                                    }
                                },
                                label = "fallback_sheet_stack_content",
                            ) { (activeSheet, _) ->
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState()),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeSheet.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.ink,
                                            )
                                            if (!activeSheet.subtitle.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = activeSheet.subtitle!!,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.muted,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = onDismissTop,
                                            modifier =
                                                Modifier
                                                    .size(48.dp)
                                                    .testTag("sheet_close_button_stack"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Tutup lembar",
                                                tint = colors.muted,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    NoxSheetContentBody(
                                        sheet = activeSheet,
                                        initialClearSelection = initialClearSelection,
                                        onDismissTop = onDismissTop,
                                        onConfirmPadam = onConfirmPadam,
                                        onConfirmClearOnExit = onConfirmClearOnExit,
                                        onPickUserAgent = onPickUserAgent,
                                        onOpenCustomUserAgent = onOpenCustomUserAgent,
                                        onSaveCustomUserAgent = onSaveCustomUserAgent,
                                        onPickSearchEngine = onPickSearchEngine,
                                        onOpenCustomSearchEngine = onOpenCustomSearchEngine,
                                        onSaveCustomSearchEngine = onSaveCustomSearchEngine,
                                        onPickHomepage = onPickHomepage,
                                        onSaveCustomHomepageUrl = onSaveCustomHomepageUrl,
                                        onPickDownloadManager = onPickDownloadManager,
                                        onPickDownloadLocation = onPickDownloadLocation,
                                        onPickVideoPlayer = onPickVideoPlayer,
                                        onPickAdBlock = onPickAdBlock,
                                        onPickTextSize = onPickTextSize,
                                        onPickOrientation = onPickOrientation,
                                        onPickLanguage = onPickLanguage,
                                        onPickFont = onPickFont,
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
/**
 * Displays the column scope.
 */
public fun ColumnScope.NoxSheetContentBody(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    onDismissTop: () -> Unit,
    onConfirmPadam: () -> Unit,
    onConfirmClearOnExit: (ClearDataSelection) -> Unit,
    onPickUserAgent: (String) -> Unit,
    onOpenCustomUserAgent: () -> Unit,
    onSaveCustomUserAgent: (String) -> Unit,
    onPickSearchEngine: (String) -> Unit,
    onOpenCustomSearchEngine: () -> Unit,
    onSaveCustomSearchEngine: (String, String, String) -> Unit,
    onPickHomepage: (String) -> Unit,
    onSaveCustomHomepageUrl: (String) -> Unit,
    onPickDownloadManager: (String) -> Unit,
    onPickDownloadLocation: (String) -> Unit,
    onPickVideoPlayer: (String) -> Unit,
    onPickAdBlock: (String) -> Unit,
    onPickTextSize: (Int) -> Unit,
    onPickOrientation: (String) -> Unit,
    onPickLanguage: (String) -> Unit,
    onPickFont: (String) -> Unit,
) {
    val colors = LocalNoxColors.current
    when (sheet) {
        is NoxSheet.PadamConfirm -> {
            Text(
                text = stringResource(R.string.padam_confirm_message, sheet.tabCount),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onDismissTop,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.softSurface,
                            contentColor = colors.ink,
                        ),
                    shape = RoundedCornerShape(4.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("padam_cancel_button"),
                ) {
                    Text(stringResource(R.string.action_cancel), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onConfirmPadam,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accentDeep,
                            contentColor = Color.White,
                        ),
                    shape = RoundedCornerShape(4.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("padam_confirm_button"),
                ) {
                    Text(stringResource(R.string.padam_label), fontWeight = FontWeight.Bold)
                }
            }
        }

        is NoxSheet.ClearOnExit -> {
            var selection by remember(initialClearSelection) { mutableStateOf(initialClearSelection) }
            ClearDataChecklist(
                selection = selection,
                onUpdate = { selection = it },
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onDismissTop,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.softSurface,
                            contentColor = colors.ink,
                        ),
                    shape = RoundedCornerShape(4.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel_en), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onConfirmClearOnExit(selection) },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accentDeep,
                            contentColor = Color.White,
                        ),
                    shape = RoundedCornerShape(4.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(48.dp),
                ) {
                    Text(stringResource(R.string.clear_on_exit_confirm), fontWeight = FontWeight.Bold)
                }
            }
        }

        is NoxSheet.UserAgentPicker -> {
            sheet.options.forEach { option ->
                PickerRow(
                    label = option,
                    selected = option == sheet.current,
                    onClick = { onPickUserAgent(option) },
                )
            }
            NoxRowItem(
                title = "Tambah user-agent kustom…",
                onClick = onOpenCustomUserAgent,
            )
        }

        is NoxSheet.CustomUserAgentInput -> {
            var input by remember { mutableStateOf("") }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Mozilla/5.0 …", color = colors.muted) },
                singleLine = true,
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
                        .fillMaxWidth()
                        .testTag("custom_ua_input"),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSaveCustomUserAgent(input) },
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colors.accentDeep,
                        contentColor = Color.White,
                    ),
                shape = RoundedCornerShape(4.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp),
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        }

        is NoxSheet.SearchEnginePicker -> {
            sheet.options.forEach { option ->
                PickerRow(
                    label = option,
                    selected = option == sheet.current,
                    onClick = { onPickSearchEngine(option) },
                )
            }
            NoxRowItem(
                title = stringResource(R.string.search_engine_add_custom),
                onClick = onOpenCustomSearchEngine,
            )
        }

        is NoxSheet.CustomSearchEngineInput -> {
            var name by remember { mutableStateOf("") }
            var urlTemplate by remember { mutableStateOf("https://www.ecosia.org/search?q=%s") }
            var shortcut by remember { mutableStateOf("") }
            val fieldColors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    focusedLabelColor = colors.accentLabel,
                    unfocusedLabelColor = colors.muted,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline,
                    focusedContainerColor = colors.softSurface,
                    unfocusedContainerColor = colors.softSurface,
                    cursorColor = colors.accent,
                )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.search_engine_name_label)) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = urlTemplate,
                onValueChange = { urlTemplate = it },
                label = { Text(stringResource(R.string.search_engine_url_label)) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = shortcut,
                onValueChange = { shortcut = it },
                label = { Text(stringResource(R.string.search_engine_shortcut_label)) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSaveCustomSearchEngine(name, urlTemplate, shortcut) },
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colors.accentDeep,
                        contentColor = Color.White,
                    ),
                shape = RoundedCornerShape(4.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp),
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        }

        is NoxSheet.HomepagePicker -> {
            sheet.options.forEach { option ->
                PickerRow(
                    label = option,
                    selected = option == sheet.current,
                    onClick = { onPickHomepage(option) },
                )
            }
        }

        is NoxSheet.CustomHomepageUrlInput -> {
            var url by remember(sheet.currentUrl) { mutableStateOf(sheet.currentUrl) }
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(stringResource(R.string.homepage_url_label)) },
                singleLine = true,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                        focusedLabelColor = colors.accentLabel,
                        unfocusedLabelColor = colors.muted,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        focusedContainerColor = colors.softSurface,
                        unfocusedContainerColor = colors.softSurface,
                        cursorColor = colors.accent,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSaveCustomHomepageUrl(url) },
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colors.accentDeep,
                        contentColor = Color.White,
                    ),
                shape = RoundedCornerShape(4.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp),
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        }

        is NoxSheet.DownloadManagerPicker -> {
            listOf("Bawaan", "Sistem", "1DM").forEach { opt ->
                PickerRow(label = opt, selected = opt == sheet.current, onClick = { onPickDownloadManager(opt) })
            }
        }

        is NoxSheet.DownloadLocationPicker -> {
            val context = LocalContext.current
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            val folderPicker =
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree(),
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                            )
                        }
                        ext.actions.onSelectCustomDownloadFolder(uri)
                    }
                }
            val defaultLocationLabel = stringResource(R.string.download_location_default)
            PickerRow(
                label = defaultLocationLabel,
                selected = sheet.current == defaultLocationLabel,
                onClick = { onPickDownloadLocation(defaultLocationLabel) },
            )
            PickerRow(
                label = stringResource(R.string.download_location_choose_folder),
                selected = sheet.current != defaultLocationLabel,
                onClick = { folderPicker.launch(null) },
            )
        }

        is NoxSheet.RightSidebarPicker -> {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            listOf("Tab Switcher", "History").forEach { opt ->
                PickerRow(
                    label = opt,
                    selected = opt == sheet.current,
                    onClick = { ext.actions.onPickRightSidebarContent(opt) },
                )
            }
        }

        is NoxSheet.TabDisplayFormPicker -> {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            listOf("List", "Grid").forEach { opt ->
                PickerRow(
                    label = opt,
                    selected = opt == sheet.current,
                    onClick = { ext.actions.onPickTabDisplayForm(opt) },
                )
            }
        }

        is NoxSheet.AddressBarButtonPicker -> {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            listOf("Tab", "History").forEach { opt ->
                PickerRow(
                    label = opt,
                    selected = opt == sheet.current,
                    onClick = { ext.actions.onPickAddressBarButton(opt) },
                )
            }
        }

        is NoxSheet.VideoPlayerPicker -> {
            listOf("Berbagi sistem", "Pemutar Video", "1DM", "Perambaan 1DM", "VLC").forEach { opt ->
                PickerRow(label = opt, selected = opt == sheet.current, onClick = { onPickVideoPlayer(opt) })
            }
        }

        is NoxSheet.AdBlockingPreview -> {
            listOf("Disabled", "Enabled").forEach { opt ->
                PickerRow(label = opt, selected = opt == "Disabled", onClick = { onPickAdBlock(opt) })
            }
        }

        is NoxSheet.TextSizeQuickPicker -> {
            TEXT_SIZE_QUICK_OPTIONS.forEach { pct ->
                PickerRow(
                    label = "$pct%",
                    selected = pct == sheet.currentPercent,
                    onClick = { onPickTextSize(pct) },
                )
            }
        }

        is NoxSheet.OrientationPicker -> {
            listOf("System", "Portrait", "Landscape").forEach { opt ->
                PickerRow(
                    label = opt,
                    selected = opt == sheet.current,
                    onClick = { onPickOrientation(opt) },
                )
            }
        }

        is NoxSheet.LanguagePicker -> {
            listOf("Indonesian", "English").forEach { opt ->
                PickerRow(
                    label = opt,
                    selected = opt == sheet.current,
                    onClick = { onPickLanguage(opt) },
                )
            }
        }

        is NoxSheet.FontPicker -> {
            listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default").forEach { opt ->
                PickerRow(
                    label = opt,
                    selected = opt == sheet.current,
                    onClick = { onPickFont(opt) },
                )
            }
        }

        is NoxSheet.TranslatePicker -> {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            val langs =
                listOf(
                    "id" to "Bahasa Indonesia",
                    "en" to "English",
                    "ja" to "日本語 (Japanese)",
                    "ko" to "한국어 (Korean)",
                    "zh-CN" to "中文 (Simplified)",
                    "ar" to "العربية (Arabic)",
                    "es" to "Español (Spanish)",
                    "fr" to "Français (French)",
                    "de" to "Deutsch (German)",
                )
            langs.forEach { (code, label) ->
                PickerRow(
                    label = label,
                    selected = code == sheet.currentLang,
                    onClick = {
                        onDismissTop()
                        ext.actions.onTranslateToLang(code)
                    },
                )
            }
        }

        is NoxSheet.ReportAbuseSheet -> {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            Text(
                text = sheet.url,
                fontSize = 12.sp,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            NoxRowItem(
                title = "Laporkan ke Google Safe Browsing",
                subtitle = "Buka formulir resmi pelaporan situs berbahaya",
                onClick = {
                    onDismissTop()
                    ext.actions.onOpenReportSafeBrowsing(sheet.url)
                },
            )
            NoxRowItem(
                title = "Blokir domain ${sheet.domain}",
                subtitle = "Tambahkan ke custom filter Ad blocking",
                onClick = {
                    onDismissTop()
                    ext.actions.onBlockDomainFromLog(sheet.domain)
                },
            )
            NoxRowItem(
                title = "Salin tautan",
                onClick = {
                    onDismissTop()
                    ext.actions.onCopyText("URL", sheet.url)
                },
            )
        }

        is NoxSheet.PageInfoSheet -> {
            val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            var siteBlockActive by remember(sheet.domain, sheet.isAdBlockActive) {
                mutableStateOf(sheet.isAdBlockActive)
            }
            if (sheet.domain.isNotBlank() && !sheet.domain.startsWith("nox")) {
                NoxRowItem(
                    title = stringResource(R.string.blocker_site_toggle, sheet.domain),
                    subtitle =
                        if (siteBlockActive) {
                            "${sheet.blockedCount} pelacak/iklan diblokir di tab ini"
                        } else {
                            "Dijeda untuk situs ini"
                        },
                    leadingIcon = Icons.Outlined.Shield,
                    showChevron = false,
                    trailing = {
                        NoxToggleSwitch(
                            checked = siteBlockActive,
                            onCheckedChange = { next ->
                                siteBlockActive = next
                                ext.actions.onToggleSiteAdBlocking(sheet.domain)
                            },
                            modifier = Modifier.testTag("page_info_site_adblock_toggle"),
                        )
                    },
                )
            }
            NoxRowItem(
                title =
                    if (sheet.isHttps) {
                        "Koneksi terenkripsi (HTTPS)"
                    } else {
                        "Koneksi tidak terenkripsi (HTTP)"
                    },
                subtitle = sheet.domain,
                showChevron = false,
            )
            NoxRowItem(
                title = "Judul halaman",
                subtitle = sheet.pageTitle,
                showChevron = false,
            )
            NoxRowItem(
                title = "URL lengkap",
                subtitle = sheet.url,
                showChevron = false,
                onClick = { ext.actions.onCopyText("URL", sheet.url) },
            )
            NoxRowItem(
                title = "Diblokir (tab ini / sesi)",
                value = "${sheet.blockedCount} / ${sheet.sessionBlockedCount}",
                showChevron = false,
            )
            NoxRowItem(
                title = stringResource(R.string.blocker_open_settings),
                leadingIcon = Icons.Outlined.Shield,
                onClick = {
                    onDismissTop()
                    ext.actions.onOpenAdBlocking()
                },
                modifier = Modifier.testTag("page_info_open_adblock"),
            )
        }
    }
}

@Composable
private fun PickerRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalNoxColors.current
    NoxRowItem(
        title = label,
        onClick = onClick,
        trailing = {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Terpilih",
                    tint = colors.accentLabel,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    )
}

@Composable
/**
 * Displays the clear data checklist.
 * @param selection the selection.
 * @param onUpdate the on update.
 */
public fun ClearDataChecklist(
    selection: ClearDataSelection,
    onUpdate: (ClearDataSelection) -> Unit,
) {
    val items =
        listOf(
            Triple("Cache", selection.cache) { s: ClearDataSelection -> s.copy(cache = !s.cache) },
            Triple("Form data", selection.formData) { s: ClearDataSelection -> s.copy(formData = !s.formData) },
            Triple("History", selection.history) { s: ClearDataSelection -> s.copy(history = !s.history) },
            Triple("Closed tabs", selection.closedTabs) { s: ClearDataSelection -> s.copy(closedTabs = !s.closedTabs) },
            Triple("Web storage", selection.webStorage) { s: ClearDataSelection -> s.copy(webStorage = !s.webStorage) },
            Triple(
                "Cookies / Login status",
                selection.cookies,
            ) { s: ClearDataSelection -> s.copy(cookies = !s.cookies) },
            Triple("App cache", selection.appCache) { s: ClearDataSelection -> s.copy(appCache = !s.appCache) },
        )
    items.forEach { (label, checked, toggle) ->
        NoxCheckboxRow(
            label = label,
            checked = checked,
            onToggle = { onUpdate(toggle(selection)) },
        )
    }
}

@Composable
/**
 * Displays the nox checkbox row.
 */
public fun NoxCheckboxRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(22.dp),
                shape = RoundedCornerShape(4.dp),
                color =
                    if (checked) {
                        colors.accentDeep
                    } else {
                        Color.Transparent
                    },
                border =
                    BorderStroke(
                        2.dp,
                        if (checked) {
                            colors.accentDeep
                        } else {
                            colors.hairline
                        },
                    ),
            ) {
                if (checked) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
    }
}

@Composable
/**
 * Displays the tab count glyph icon.
 */
public fun TabCountGlyphIcon(
    tabCount: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val label =
        if (tabCount > MAX_TAB_COUNT_DISPLAY) {
            "99+"
        } else {
            "$tabCount"
        }
    val fontSize =
        when {
            tabCount > MAX_TAB_COUNT_DISPLAY -> TAB_COUNT_LARGE_FONT_SP.sp
            tabCount >= TAB_COUNT_TWO_DIGIT_THRESHOLD -> TAB_COUNT_TWO_DIGIT_FONT_SP.sp
            else -> 12.sp
        }
    Box(
        modifier =
            modifier
                .size(21.dp)
                .border(width = 1.8.dp, color = tint, shape = RoundedCornerShape(5.dp))
                .semantics { contentDescription = "Tab ($tabCount)" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
/**
 * Displays the nox adaptive header.
 */
public fun NoxAdaptiveHeader(
    inSheet: Boolean,
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onCloseSheet: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    if (inSheet) {
        NoxSheetPanelHeader(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            onClose = onCloseSheet,
            trailing = trailing,
        )
    } else {
        NoxScreenHeader(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            trailing = trailing,
        )
    }
}

@Composable
/**
 * Displays the nox search field.
 */
public fun NoxSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    clearTestTag: String? = null,
    clearContentDescription: String = "Clear search",
    containerColor: Color = LocalNoxColors.current.softSurface,
    borderColor: Color = LocalNoxColors.current.hairline,
    textColor: Color = LocalNoxColors.current.ink,
    mutedColor: Color = LocalNoxColors.current.muted,
    iconTint: Color = mutedColor,
    cursorColor: Color = LocalNoxColors.current.accent,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            shape = RoundedCornerShape(4.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle =
                        TextStyle(
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    cursorBrush = SolidColor(cursorColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    color = mutedColor,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .then(
                                if (inputTestTag != null) {
                                    Modifier.testTag(inputTestTag)
                                } else {
                                    Modifier
                                },
                            ),
                )
                if (trailingContent != null) {
                    trailingContent()
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier =
                            Modifier
                                .size(44.dp)
                                .then(
                                    if (clearTestTag != null) {
                                        Modifier.testTag(clearTestTag)
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = clearContentDescription,
                            tint = mutedColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
