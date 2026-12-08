package com.onlasdan.nox.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.NoxToastState
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.delay

/** Duplicated string literals extracted as constants. */
private const val MENU_LABEL_HISTORY = "History"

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

/**
 * Displays the nox wordmark.
 * @param fontSize the font size.
 * @param modifier the modifier.
 */
@Composable
public fun NoxWordmark(fontSize: TextUnit = 52.sp, modifier: Modifier = Modifier) {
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

/**
 * Displays the nox screen header.
 */
@Composable
public fun NoxScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            HeaderBackButton(onBack = onBack, testTag = "header_back_button")
            Spacer(modifier = Modifier.width(4.dp))
        }
        HeaderTitleColumn(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Back button used by nox headers.
 */
@Composable
private fun HeaderBackButton(
    onBack: () -> Unit,
    testTag: String,
    colors: NoxColors = LocalNoxColors.current,
) {
    IconButton(
        onClick = onBack,
        modifier =
            Modifier
                .size(48.dp)
                .testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Kembali",
            tint = colors.ink,
        )
    }
}

/**
 * Title and optional subtitle column used by nox headers.
 */
@Composable
private fun HeaderTitleColumn(
    title: String,
    subtitle: String?,
    colors: NoxColors = LocalNoxColors.current,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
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
}

/**
 * Displays the nox sheet panel header.
 */
@Composable
public fun NoxSheetPanelHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(sheetPanelHeaderPadding(onBack = onBack, onClose = onClose)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            HeaderBackButton(onBack = onBack, testTag = "sheet_back_button")
        }
        HeaderTitleColumn(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        if (trailing != null) {
            trailing()
        }
        if (onClose != null) {
            HeaderCloseButton(onClose = onClose, testTag = "sheet_close_button_header")
        }
    }
}

/**
 * Close button used by nox sheet panel headers.
 */
@Composable
private fun HeaderCloseButton(
    onClose: () -> Unit,
    testTag: String,
    colors: NoxColors = LocalNoxColors.current,
) {
    IconButton(
        onClick = onClose,
        modifier =
            Modifier
                .size(48.dp)
                .testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Tutup panel",
            tint = colors.muted,
        )
    }
}

/**
 * Horizontal padding for a sheet panel header, tight on the side that shows a button.
 */
private fun sheetPanelHeaderPadding(onBack: (() -> Unit)?, onClose: (() -> Unit)?): PaddingValues =
    PaddingValues(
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
    )

/**
 * Displays the nox tab favicon.
 */
@Composable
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

/**
 * Displays the nox favicon letter.
 */
@Composable
public fun NoxFaviconLetter(
    letter: String,
    highlighted: Boolean = false,
    sizeDp: Int = DEFAULT_FAVICON_SIZE_DP,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val letterColors = faviconLetterColors(highlighted = highlighted, colors = colors)

    Box(
        modifier =
            modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(letterColors.background)
                .border(1.dp, letterColors.border, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.take(1).uppercase(),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = letterColors.foreground,
        )
    }
}

/**
 * Background, border and foreground colors of a favicon letter.
 */
private data class FaviconLetterColors(
    val background: Color,
    val border: Color,
    val foreground: Color,
)

/**
 * Resolves the favicon letter colors for the highlighted state.
 */
private fun faviconLetterColors(highlighted: Boolean, colors: NoxColors): FaviconLetterColors =
    if (highlighted) {
        FaviconLetterColors(
            background = colors.accentSoft,
            border = colors.accentLabel,
            foreground = colors.accentLabel,
        )
    } else {
        FaviconLetterColors(
            background = colors.softSurface,
            border = colors.hairline,
            foreground = colors.ink,
        )
    }

/**
 * Displays the nox toggle switch.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun NoxToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
) {
    val motionScheme = MaterialTheme.motionScheme
    val trackColorState = switchTrackColor(checked = checked, colors = colors, motionScheme = motionScheme)
    val knobOffsetState = switchKnobOffset(checked = checked, motionScheme = motionScheme)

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
        SwitchTrack(trackColorState = trackColorState, knobOffsetState = knobOffsetState)
    }
}

/**
 * Animated track color of the toggle switch.
 */
@Composable
private fun switchTrackColor(
    checked: Boolean,
    colors: NoxColors,
    motionScheme: MotionScheme,
): State<Color> =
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

/**
 * Animated knob offset of the toggle switch.
 */
@Composable
private fun switchKnobOffset(checked: Boolean, motionScheme: MotionScheme): State<Dp> =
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

/**
 * Track and knob of the toggle switch.
 */
@Composable
private fun SwitchTrack(trackColorState: State<Color>, knobOffsetState: State<Dp>) {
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

/**
 * Displays the nox row item.
 */
@Composable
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
                    .then(rowItemClickModifier(onClick = onClick, enabled = enabled))
                    .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RowItemLeading(leadingLetter = leadingLetter, leadingIcon = leadingIcon, colors = colors)
            RowItemTitle(title = title, subtitle = subtitle, colors = colors, modifier = Modifier.weight(1f))
            RowItemTrailing(
                value = value,
                showChevron = showChevron,
                trailing = trailing,
                colors = colors,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
    }
}

/**
 * Clickable modifier of a row item, active only when an onClick handler is set.
 */
private fun rowItemClickModifier(onClick: (() -> Unit)?, enabled: Boolean): Modifier =
    if (onClick != null) {
        Modifier.clickable(enabled = enabled, onClick = onClick)
    } else {
        Modifier
    }

/**
 * Leading letter or icon of a row item.
 */
@Composable
private fun RowItemLeading(
    leadingLetter: String?,
    leadingIcon: ImageVector?,
    colors: NoxColors = LocalNoxColors.current,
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
}

/**
 * Title and optional subtitle of a row item.
 */
@Composable
private fun RowItemTitle(
    title: String,
    subtitle: String?,
    colors: NoxColors = LocalNoxColors.current,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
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
}

/**
 * Trailing slot of a row item: custom content, or value text with an optional chevron.
 */
@Composable
private fun RowItemTrailing(
    value: String?,
    showChevron: Boolean,
    trailing: (@Composable () -> Unit)?,
    colors: NoxColors = LocalNoxColors.current,
) {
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

/**
 * Displays the nox toast overlay.
 */
@Composable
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
        ToastCard(toast = toast, onUndo = onUndo, onDismiss = onDismiss)
    }
}

/**
 * Toast card with the message, an optional undo action and a dismiss button.
 */
@Composable
private fun ToastCard(
    toast: NoxToastState,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth().testTag("nox_toast"),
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
            ToastMessage(message = toast.message)
            if (toast.canUndo) {
                ToastUndoButton(onUndo = onUndo)
            }
            ToastDismissButton(onDismiss = onDismiss)
        }
    }
}

/**
 * Message text of the toast card.
 */
@Composable
private fun RowScope.ToastMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Undo action button of the toast card.
 */
@Composable
private fun ToastUndoButton(onUndo: () -> Unit) {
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

/**
 * Dismiss button of the toast card.
 */
@Composable
private fun ToastDismissButton(onDismiss: () -> Unit) {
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

/**
 * Confirmation callbacks of a sheet.
 */
private data class SheetConfirmCallbacks(
    val onDismissTop: () -> Unit,
    val onConfirmPadam: () -> Unit,
    val onConfirmClearOnExit: (ClearDataSelection) -> Unit,
)

/**
 * Picker callbacks for user-agent and search engine sheets.
 */
private data class SheetPickerCallbacks(
    val onPickUserAgent: (String) -> Unit,
    val onOpenCustomUserAgent: () -> Unit,
    val onSaveCustomUserAgent: (String) -> Unit,
    val onPickSearchEngine: (String) -> Unit,
    val onOpenCustomSearchEngine: () -> Unit,
)

/**
 * Input callbacks for custom search engine and homepage sheets.
 */
private data class SheetInputCallbacks(
    val onSaveCustomSearchEngine: (String, String, String) -> Unit,
    val onSaveCustomHomepageUrl: (String) -> Unit,
    val onPickHomepage: (String) -> Unit,
)

/**
 * Picker callbacks for download, video, ad block and text size sheets.
 */
private data class SheetOptionCallbacks(
    val onPickDownloadManager: (String) -> Unit,
    val onPickDownloadLocation: (String) -> Unit,
    val onPickVideoPlayer: (String) -> Unit,
    val onPickAdBlock: (String) -> Unit,
    val onPickTextSize: (Int) -> Unit,
)

/**
 * Picker callbacks for display sheets.
 */
private data class SheetDisplayCallbacks(
    val onPickOrientation: (String) -> Unit,
    val onPickLanguage: (String) -> Unit,
    val onPickFont: (String) -> Unit,
)

/**
 * All sheet content callbacks, grouped by sheet family.
 */
private data class SheetContentCallbacks(
    val confirm: SheetConfirmCallbacks,
    val pickers: SheetPickerCallbacks,
    val inputs: SheetInputCallbacks,
    val options: SheetOptionCallbacks,
    val display: SheetDisplayCallbacks,
)

/**
 * Remembered stack memory: the last shown sheet and its depth.
 */
private class SheetStackMemoryState(
    val sheets: List<NoxSheet>,
    val topSheet: NoxSheet?,
    val lastSheet: MutableState<NoxSheet?>,
    val lastDepth: MutableState<Int>,
)

/**
 * Displayed sheet and its drag state inside the sheet stack.
 */
private data class SheetStackSheetState(
    val sheet: NoxSheet,
    val depth: Int,
    val dragOffsetY: MutableFloatState,
)

/**
 * Tracks the last shown sheet and clears focus when the stack size changes.
 */
@Composable
private fun rememberSheetStackMemory(sheets: List<NoxSheet>): SheetStackMemoryState {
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
    return SheetStackMemoryState(
        sheets = sheets,
        topSheet = topSheet,
        lastSheet = lastNonNullSheet,
        lastDepth = lastDepth,
    )
}

/**
 * Depth shown for the displayed sheet: the stack size, or the last depth when empty.
 */
private fun sheetDisplayDepth(sheets: List<NoxSheet>, lastDepth: Int): Int =
    if (sheets.isNotEmpty()) {
        sheets.size
    } else {
        lastDepth
    }

/**
 * Base color of a sheet: transparent, night glass, or the surface color.
 */
private fun sheetBaseColor(colors: NoxColors, isTransparan: Boolean): Color =
    when {
        isTransparan -> Color.Transparent
        colors.isNight -> NoxPalette.Glass
        else -> colors.surface
    }

/**
 * Tint color of the frosted sheet backdrop.
 */
private fun sheetBackdropTintColor(colors: NoxColors): Color =
    if (colors.isNight) {
        NoxPalette.GlassFrostedSheet
    } else {
        colors.surface.copy(alpha = 0.88f)
    }

/**
 * Noise alpha of the frosted sheet backdrop.
 */
private fun sheetBackdropNoiseAlpha(colors: NoxColors): Float =
    if (colors.isNight) {
        NOISE_ALPHA_NIGHT
    } else {
        NOISE_ALPHA_DAY
    }

/**
 * Modifier that swallows all touches while the sheet is not accepting input yet.
 */
private fun sheetInputBlockModifier(sheetGuardKey: Pair<NoxSheet, Int>, sheetAcceptsInput: Boolean): Modifier =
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
    }

/**
 * Modifier of the sheet stack scrim: dims the background and dismisses on tap.
 */
@Composable
private fun sheetStackScrimModifier(
    guardKey: Pair<NoxSheet, Int>,
    sheetAcceptsInput: Boolean,
    onDismissTop: () -> Unit,
): Modifier =
    Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.45f))
        .imePadding()
        .then(sheetInputBlockModifier(sheetGuardKey = guardKey, sheetAcceptsInput = sheetAcceptsInput))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) {
            if (sheetAcceptsInput) {
                onDismissTop()
            }
        }

/**
 * Modifier that drags the sheet vertically and dismisses it past the threshold.
 */
private fun sheetDragModifier(
    guardKey: Pair<NoxSheet, Int>,
    dragOffsetY: MutableFloatState,
    onDismissTop: () -> Unit,
): Modifier =
    Modifier.pointerInput(guardKey) {
        detectVerticalDragGestures(
            onDragEnd = {
                if (dragOffsetY.floatValue > SHEET_DRAG_DISMISS_THRESHOLD_PX) {
                    onDismissTop()
                }
                dragOffsetY.floatValue = 0f
            },
            onDragCancel = { dragOffsetY.floatValue = 0f },
            onVerticalDrag = { _, dragAmount ->
                dragOffsetY.floatValue = (dragOffsetY.floatValue + dragAmount).coerceAtLeast(0f)
            },
        )
    }

/**
 * Modifier of the sheet stack surface: enter/exit animation, drag offset and click sink.
 */
@Composable
private fun AnimatedVisibilityScope.sheetStackSurfaceModifier(dragOffsetY: MutableFloatState): Modifier =
    Modifier
        .animateEnterExit(
            enter = slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 2 },
            exit = slideOutVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) { it / 2 },
        ).graphicsLayer {
            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
            translationY = dragOffsetY.floatValue.coerceAtLeast(0f)
            clip = true
        }.widthIn(max = 600.dp)
        .fillMaxWidth()
        .animateContentSize(
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        ).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* consume click inside sheet */ }

/**
 * Modifier of the sheet stack sheet box, painting its base color behind the content.
 */
private fun sheetStackSheetBoxModifier(sheetBaseColor: Color): Modifier =
    Modifier
        .fillMaxWidth()
        .drawBehind {
            if (sheetBaseColor != Color.Transparent) {
                drawRect(sheetBaseColor)
            }
        }

/**
 * Modifier of the sheet stack content column.
 */
private fun sheetStackContentColumnModifier(): Modifier =
    Modifier
        .zIndex(2f)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)

/**
 * Frosted backdrop of the sheet stack.
 */
@Composable
private fun BoxScope.SheetStackBackdrop(
    isDraggingSheet: Boolean,
    transitionRunning: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    FrostedGlassBackdrop(
        tintColor = sheetBackdropTintColor(colors = colors),
        fallbackTintColor = colors.surface.copy(alpha = 0.94f),
        blurRadius = 28.dp,
        noiseAlpha = sheetBackdropNoiseAlpha(colors = colors),
        preferFullViewport = true,
        blurEnabled = !transitionRunning && !isDraggingSheet,
        modifier = Modifier.matchParentSize().zIndex(1f),
    )
}

/**
 * Drag handle of the sheet stack.
 */
@Composable
private fun SheetStackDragHandle(
    guardKey: Pair<NoxSheet, Int>,
    dragOffsetY: MutableFloatState,
    onDismissTop: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(sheetDragModifier(guardKey = guardKey, dragOffsetY = dragOffsetY, onDismissTop = onDismissTop))
                .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        SheetDragHandleBar()
    }
}

/**
 * Handle bar of the sheet stack drag handle.
 */
@Composable
private fun SheetDragHandleBar(colors: NoxColors = LocalNoxColors.current) {
    Box(
        modifier =
            Modifier
                .width(44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.hairline),
    )
}

/**
 * Title and optional subtitle of the sheet stack header.
 */
@Composable
private fun RowScope.SheetStackTitle(
    title: String,
    subtitle: String?,
    colors: NoxColors = LocalNoxColors.current,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle!!,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
        }
    }
}

/**
 * Header of the sheet stack content: title with a close button.
 */
@Composable
private fun SheetStackHeader(activeSheet: NoxSheet, onDismissTop: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SheetStackTitle(title = activeSheet.title, subtitle = activeSheet.subtitle)
        HeaderCloseButton(onClose = onDismissTop, testTag = "sheet_close_button_stack")
    }
}

/**
 * Forward slide transition between sheet stack contents.
 */
private fun sheetStackForwardTransition(motionScheme: MotionScheme): ContentTransform =
    (
        slideInHorizontally(motionScheme.fastSpatialSpec()) { it / SLIDE_IN_DIVISOR } +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            slideOutHorizontally(motionScheme.fastSpatialSpec()) { -it / SLIDE_OUT_DIVISOR } +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Backward slide transition between sheet stack contents.
 */
private fun sheetStackBackwardTransition(motionScheme: MotionScheme): ContentTransform =
    (
        slideInHorizontally(motionScheme.fastSpatialSpec()) { -it / SLIDE_IN_DIVISOR } +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            slideOutHorizontally(motionScheme.fastSpatialSpec()) { it / SLIDE_IN_DIVISOR } +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Slide transition between sheet stack contents, following the stack depth direction.
 */
private fun sheetStackTransitionSpec(
    motionScheme: MotionScheme,
): AnimatedContentTransitionScope<Pair<NoxSheet, Int>>.() -> ContentTransform =
    {
        if (targetState.second >= initialState.second) {
            sheetStackForwardTransition(motionScheme)
        } else {
            sheetStackBackwardTransition(motionScheme)
        }
    }

/**
 * Animated content of the sheet stack: header plus the active sheet body.
 */
@Composable
private fun SheetStackAnimatedContent(
    targetState: Pair<NoxSheet, Int>,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = targetState,
        contentKey = { "${it.first::class.simpleName}_${it.second}" },
        transitionSpec = sheetStackTransitionSpec(motionScheme = motionScheme),
        label = "fallback_sheet_stack_content",
    ) { (activeSheet, _) ->
        SheetStackContentColumn(
            activeSheet = activeSheet,
            callbacks = callbacks,
            initialClearSelection = initialClearSelection,
        )
    }
}

/**
 * Scrollable column of the sheet stack content: header plus the active sheet body.
 */
@Composable
private fun SheetStackContentColumn(
    activeSheet: NoxSheet,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
    ) {
        SheetStackHeader(activeSheet = activeSheet, onDismissTop = callbacks.confirm.onDismissTop)
        Spacer(modifier = Modifier.height(8.dp))
        SheetContentBodyCall(sheet = activeSheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/**
 * Sheet content body with its callbacks grouped.
 */
@Composable
private fun ColumnScope.SheetContentBodyCall(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetContentCallbacks,
) {
    SheetContentSections(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
}

/**
 * Surface and content of the displayed sheet.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanel(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val colors = LocalNoxColors.current
    val isTransparan = LocalFrostedBackdropState.current?.backdropStyle == "Transparan"
    val sheetBaseColor = sheetBaseColor(colors = colors, isTransparan = isTransparan)
    Surface(
        modifier = sheetStackSurfaceModifier(dragOffsetY = state.dragOffsetY),
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        color = sheetBaseColor,
        contentColor = colors.ink,
        border =
            if (colors.isNight) {
                BorderStroke(1.dp, NoxPalette.GlassBorder)
            } else {
                null
            },
        tonalElevation = 0.dp,
    ) {
        SheetStackPanelTheme(state = state, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/** The expressive theme wrapper of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanelTheme(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MaterialTheme.motionScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
        SheetStackSheetBox(state = state, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/**
 * Frosted box of the displayed sheet: backdrop, drag handle and animated content.
 */
@Composable
private fun AnimatedVisibilityScope.SheetStackSheetBox(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val colors = LocalNoxColors.current
    val isTransparan = LocalFrostedBackdropState.current?.backdropStyle == "Transparan"
    val sheetBaseColor = sheetBaseColor(colors = colors, isTransparan = isTransparan)
    val sheetGuardKey = state.sheet to state.depth
    val isDraggingSheet by remember(sheetGuardKey) {
        derivedStateOf { state.dragOffsetY.floatValue > SHEET_DRAG_EPSILON }
    }
    Box(modifier = sheetStackSheetBoxModifier(sheetBaseColor = sheetBaseColor)) {
        SheetStackBackdrop(isDraggingSheet = isDraggingSheet, transitionRunning = transition.isRunning)
        Column(modifier = sheetStackContentColumnModifier()) {
            SheetStackDragHandle(
                guardKey = sheetGuardKey,
                dragOffsetY = state.dragOffsetY,
                onDismissTop = callbacks.confirm.onDismissTop,
            )
            SheetStackAnimatedContent(
                targetState = sheetGuardKey,
                callbacks = callbacks,
                initialClearSelection = initialClearSelection,
            )
        }
    }
}

/**
 * Visible content of the sheet stack: scrim plus the displayed sheet panel.
 */
@Composable
private fun AnimatedVisibilityScope.SheetStackContent(
    memory: SheetStackMemoryState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val displayedSheet = memory.topSheet ?: memory.lastSheet.value ?: return
    val displayDepth = sheetDisplayDepth(sheets = memory.sheets, lastDepth = memory.lastDepth.value)
    val sheetGuardKey = displayedSheet to displayDepth
    val dragOffsetY = remember(sheetGuardKey) { mutableFloatStateOf(0f) }
    var sheetAcceptsInput by remember(sheetGuardKey) { mutableStateOf(false) }
    LaunchedEffect(sheetGuardKey) {
        sheetAcceptsInput = false
        delay(SHEET_INPUT_DELAY_MS)
        sheetAcceptsInput = true
    }
    val sheetState = SheetStackSheetState(sheet = displayedSheet, depth = displayDepth, dragOffsetY = dragOffsetY)
    Box(
        modifier =
            sheetStackScrimModifier(
                guardKey = sheetGuardKey,
                sheetAcceptsInput = sheetAcceptsInput,
                onDismissTop = callbacks.confirm.onDismissTop,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        SheetStackPanel(state = sheetState, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/**
 * Displays the nox bottom sheet stack.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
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
    val callbacks =
        SheetContentCallbacks(
            confirm = SheetConfirmCallbacks(onDismissTop, onConfirmPadam, onConfirmClearOnExit),
            pickers =
                SheetPickerCallbacks(
                    onPickUserAgent,
                    onOpenCustomUserAgent,
                    onSaveCustomUserAgent,
                    onPickSearchEngine,
                    onOpenCustomSearchEngine,
                ),
            inputs = SheetInputCallbacks(onSaveCustomSearchEngine, onSaveCustomHomepageUrl, onPickHomepage),
            options =
                SheetOptionCallbacks(
                    onPickDownloadManager,
                    onPickDownloadLocation,
                    onPickVideoPlayer,
                    onPickAdBlock,
                    onPickTextSize,
                ),
            display = SheetDisplayCallbacks(onPickOrientation, onPickLanguage, onPickFont),
        )
    SheetStackVisibility(sheets = sheets, callbacks = callbacks, initialClearSelection = initialClearSelection)
}

/** The animated visibility wrapper of the sheet stack. */
@Composable
private fun SheetStackVisibility(
    sheets: List<NoxSheet>,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val memory = rememberSheetStackMemory(sheets = sheets)
    AnimatedVisibility(
        visible = sheets.isNotEmpty(),
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        SheetStackContent(memory = memory, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/**
 * Displays the column scope.
 */
@Composable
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
    val callbacks =
        SheetContentCallbacks(
            confirm = SheetConfirmCallbacks(onDismissTop, onConfirmPadam, onConfirmClearOnExit),
            pickers =
                SheetPickerCallbacks(
                    onPickUserAgent,
                    onOpenCustomUserAgent,
                    onSaveCustomUserAgent,
                    onPickSearchEngine,
                    onOpenCustomSearchEngine,
                ),
            inputs = SheetInputCallbacks(onSaveCustomSearchEngine, onSaveCustomHomepageUrl, onPickHomepage),
            options =
                SheetOptionCallbacks(
                    onPickDownloadManager,
                    onPickDownloadLocation,
                    onPickVideoPlayer,
                    onPickAdBlock,
                    onPickTextSize,
                ),
            display = SheetDisplayCallbacks(onPickOrientation, onPickLanguage, onPickFont),
        )
    SheetContentSections(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
}

/** Renders the content sections of a sheet for its callbacks. */
@Composable
private fun SheetContentSections(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetContentCallbacks,
) {
    SheetConfirmContent(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks.confirm)
    SheetPickerInputContent(sheet = sheet, callbacks = callbacks)
    SheetOptionContent(sheet = sheet, callbacks = callbacks)
    SheetDisplayContent(sheet = sheet, callbacks = callbacks)
    SheetInfoContent(sheet = sheet, onDismissTop = callbacks.confirm.onDismissTop)
}

/**
 * Content of the confirm and clear-on-exit sheets.
 */
@Composable
private fun SheetConfirmContent(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetConfirmCallbacks,
) {
    when (sheet) {
        is NoxSheet.PadamConfirm -> {
            PadamConfirmContent(sheet = sheet, callbacks = callbacks)
        }

        is NoxSheet.ClearOnExit -> {
            ClearOnExitContent(initialClearSelection = initialClearSelection, callbacks = callbacks)
        }

        else -> {
            Unit
        }
    }
}

/**
 * Content of the picker and custom input sheets.
 */
@Composable
private fun SheetPickerInputContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.UserAgentPicker -> UserAgentPickerContent(sheet = sheet, pickers = callbacks.pickers)
        is NoxSheet.CustomUserAgentInput -> CustomUserAgentInputContent(pickers = callbacks.pickers)
        is NoxSheet.SearchEnginePicker -> SearchEnginePickerContent(sheet = sheet, pickers = callbacks.pickers)
        is NoxSheet.CustomSearchEngineInput -> CustomSearchEngineInputContent(inputs = callbacks.inputs)
        else -> SheetHomepageInputContent(sheet, callbacks)
    }
}

/** Content of the homepage picker and custom homepage input sheets. */
@Composable
private fun SheetHomepageInputContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.HomepagePicker -> HomepagePickerContent(sheet = sheet, inputs = callbacks.inputs)
        is NoxSheet.CustomHomepageUrlInput -> CustomHomepageUrlInputContent(sheet = sheet, inputs = callbacks.inputs)
        else -> Unit
    }
}

/**
 * Content of the download, video, ad block and text size picker sheets.
 */
@Composable
private fun SheetOptionContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.DownloadManagerPicker -> DownloadManagerPickerContent(sheet = sheet, options = callbacks.options)
        is NoxSheet.DownloadLocationPicker -> DownloadLocationContent(sheet = sheet, options = callbacks.options)
        is NoxSheet.VideoPlayerPicker -> VideoPlayerPickerContent(sheet = sheet, options = callbacks.options)
        is NoxSheet.AdBlockingPreview -> AdBlockingPreviewContent(options = callbacks.options)
        is NoxSheet.TextSizeQuickPicker -> TextSizeQuickPickerContent(sheet = sheet, options = callbacks.options)
        else -> SheetPickerOnlyContent(sheet)
    }
}

/** Content of the picker sheets that need no callbacks. */
@Composable
private fun SheetPickerOnlyContent(sheet: NoxSheet) {
    when (sheet) {
        is NoxSheet.RightSidebarPicker -> RightSidebarPickerContent(sheet = sheet)
        is NoxSheet.TabDisplayFormPicker -> TabDisplayFormPickerContent(sheet = sheet)
        is NoxSheet.AddressBarButtonPicker -> AddressBarButtonPickerContent(sheet = sheet)
        else -> Unit
    }
}

/**
 * Content of the display picker sheets.
 */
@Composable
private fun SheetDisplayContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.OrientationPicker -> OrientationPickerContent(sheet = sheet, display = callbacks.display)
        is NoxSheet.LanguagePicker -> LanguagePickerContent(sheet = sheet, display = callbacks.display)
        is NoxSheet.FontPicker -> FontPickerContent(sheet = sheet, display = callbacks.display)
        is NoxSheet.TranslatePicker -> TranslatePickerRows(sheet = sheet, onDismissTop = callbacks.confirm.onDismissTop)
        else -> Unit
    }
}

/**
 * Content of the report abuse and page info sheets.
 */
@Composable
private fun SheetInfoContent(sheet: NoxSheet, onDismissTop: () -> Unit) {
    when (sheet) {
        is NoxSheet.ReportAbuseSheet -> ReportAbuseContent(sheet = sheet, onDismissTop = onDismissTop)
        is NoxSheet.PageInfoSheet -> PageInfoContent(sheet = sheet, onDismissTop = onDismissTop)
        else -> Unit
    }
}

/**
 * Content of the padam confirm sheet.
 */
@Composable
private fun PadamConfirmContent(sheet: NoxSheet.PadamConfirm, callbacks: SheetConfirmCallbacks) {
    Text(
        text = stringResource(R.string.padam_confirm_message, sheet.tabCount),
        style = MaterialTheme.typography.bodyMedium,
        color = LocalNoxColors.current.muted,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SheetCancelButton(
            onClick = callbacks.onDismissTop,
            label = stringResource(R.string.action_cancel),
            testTag = "padam_cancel_button",
        )
        SheetPrimaryButton(
            onClick = callbacks.onConfirmPadam,
            label = stringResource(R.string.padam_label),
            testTag = "padam_confirm_button",
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Content of the clear on exit sheet.
 */
@Composable
private fun ClearOnExitContent(initialClearSelection: ClearDataSelection, callbacks: SheetConfirmCallbacks) {
    var selection by remember(initialClearSelection) { mutableStateOf(initialClearSelection) }
    ClearDataChecklist(
        selection = selection,
        onUpdate = { selection = it },
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SheetCancelButton(
            onClick = callbacks.onDismissTop,
            label = stringResource(R.string.action_cancel_en),
        )
        SheetPrimaryButton(
            onClick = { callbacks.onConfirmClearOnExit(selection) },
            label = stringResource(R.string.clear_on_exit_confirm),
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Primary action button of a sheet: half-width in action rows, full-width for inputs.
 */
@Composable
private fun SheetPrimaryButton(
    onClick: () -> Unit,
    label: String,
    testTag: String? = null,
    fillWidth: Boolean = false,
    colors: NoxColors = LocalNoxColors.current,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accentDeep, contentColor = Color.White),
        shape = RoundedCornerShape(4.dp),
        modifier =
            if (fillWidth) {
                Modifier.fillMaxWidth().height(48.dp)
            } else {
                modifier
                    .height(48.dp)
                    .then(
                        if (testTag != null) {
                            Modifier.testTag(testTag)
                        } else {
                            Modifier
                        },
                    )
            },
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

/**
 * Cancel button of a sheet action row.
 */
@Composable
private fun RowScope.SheetCancelButton(
    onClick: () -> Unit,
    label: String,
    testTag: String? = null,
    colors: NoxColors = LocalNoxColors.current,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.softSurface, contentColor = colors.ink),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .then(
                    if (testTag != null) {
                        Modifier.testTag(testTag)
                    } else {
                        Modifier
                    },
                ),
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

/**
 * Colors of a text field inside a sheet.
 */
@Composable
private fun sheetTextFieldColors(colors: NoxColors = LocalNoxColors.current): TextFieldColors =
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

/**
 * Labeled text field of a sheet input.
 */
@Composable
private fun SheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: TextFieldColors = sheetTextFieldColors(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        colors = colors,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Picker rows for a fixed list of options.
 */
@Composable
private fun OptionPickerRows(
    options: List<String>,
    current: String,
    onPick: (String) -> Unit,
) {
    options.forEach { opt ->
        PickerRow(label = opt, selected = opt == current, onClick = { onPick(opt) })
    }
}

/**
 * Content of the user agent picker sheet.
 */
@Composable
private fun UserAgentPickerContent(sheet: NoxSheet.UserAgentPicker, pickers: SheetPickerCallbacks) {
    OptionPickerRows(options = sheet.options, current = sheet.current, onPick = pickers.onPickUserAgent)
    NoxRowItem(title = "Tambah user-agent kustom…", onClick = pickers.onOpenCustomUserAgent)
}

/**
 * Content of the custom user agent input sheet.
 */
@Composable
private fun CustomUserAgentInputContent(pickers: SheetPickerCallbacks) {
    var input by remember { mutableStateOf("") }
    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        placeholder = { Text("Mozilla/5.0 …", color = LocalNoxColors.current.muted) },
        singleLine = true,
        colors = sheetTextFieldColors(),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("custom_ua_input"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    SheetPrimaryButton(
        onClick = { pickers.onSaveCustomUserAgent(input) },
        label = stringResource(R.string.action_save),
        fillWidth = true,
    )
}

/**
 * Content of the search engine picker sheet.
 */
@Composable
private fun SearchEnginePickerContent(sheet: NoxSheet.SearchEnginePicker, pickers: SheetPickerCallbacks) {
    OptionPickerRows(options = sheet.options, current = sheet.current, onPick = pickers.onPickSearchEngine)
    NoxRowItem(title = stringResource(R.string.search_engine_add_custom), onClick = pickers.onOpenCustomSearchEngine)
}

/**
 * Content of the custom search engine input sheet.
 */
@Composable
private fun CustomSearchEngineInputContent(inputs: SheetInputCallbacks) {
    var name by remember { mutableStateOf("") }
    var urlTemplate by remember { mutableStateOf("https://www.ecosia.org/search?q=%s") }
    var shortcut by remember { mutableStateOf("") }
    val nameLabel = stringResource(R.string.search_engine_name_label)
    val urlLabel = stringResource(R.string.search_engine_url_label)
    val shortcutLabel = stringResource(R.string.search_engine_shortcut_label)
    val onSave = { inputs.onSaveCustomSearchEngine(name, urlTemplate, shortcut) }
    SheetTextField(value = name, onValueChange = { name = it }, label = nameLabel)
    Spacer(modifier = Modifier.height(8.dp))
    SheetTextField(value = urlTemplate, onValueChange = { urlTemplate = it }, label = urlLabel)
    Spacer(modifier = Modifier.height(8.dp))
    SheetTextField(value = shortcut, onValueChange = { shortcut = it }, label = shortcutLabel)
    Spacer(modifier = Modifier.height(12.dp))
    SheetPrimaryButton(onClick = onSave, label = stringResource(R.string.action_save), fillWidth = true)
}

/**
 * Content of the homepage picker sheet.
 */
@Composable
private fun HomepagePickerContent(sheet: NoxSheet.HomepagePicker, inputs: SheetInputCallbacks) {
    OptionPickerRows(options = sheet.options, current = sheet.current, onPick = inputs.onPickHomepage)
}

/**
 * Content of the custom homepage url input sheet.
 */
@Composable
private fun CustomHomepageUrlInputContent(sheet: NoxSheet.CustomHomepageUrlInput, inputs: SheetInputCallbacks) {
    var url by remember(sheet.currentUrl) { mutableStateOf(sheet.currentUrl) }
    SheetTextField(
        value = url,
        onValueChange = { url = it },
        label = stringResource(R.string.homepage_url_label),
    )
    Spacer(modifier = Modifier.height(12.dp))
    SheetPrimaryButton(
        onClick = { inputs.onSaveCustomHomepageUrl(url) },
        label = stringResource(R.string.action_save),
        fillWidth = true,
    )
}

/**
 * Content of the download manager picker sheet.
 */
@Composable
private fun DownloadManagerPickerContent(sheet: NoxSheet.DownloadManagerPicker, options: SheetOptionCallbacks) {
    OptionPickerRows(
        options = listOf("Bawaan", "Sistem", "1DM"),
        current = sheet.current,
        onPick = options.onPickDownloadManager,
    )
}

/**
 * Handles a picked custom download folder: keeps its permission and stores it.
 */
private fun handleDownloadFolderPicked(
    uri: Uri?,
    context: Context,
    ext: ExtendedFeaturesBundle,
) {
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

/**
 * Content of the download location picker sheet.
 */
@Composable
private fun DownloadLocationContent(sheet: NoxSheet.DownloadLocationPicker, options: SheetOptionCallbacks) {
    val context = LocalContext.current
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val folderPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
        ) { uri ->
            handleDownloadFolderPicked(uri = uri, context = context, ext = ext)
        }
    val defaultLocationLabel = stringResource(R.string.download_location_default)
    PickerRow(
        label = defaultLocationLabel,
        selected = sheet.current == defaultLocationLabel,
        onClick = { options.onPickDownloadLocation(defaultLocationLabel) },
    )
    PickerRow(
        label = stringResource(R.string.download_location_choose_folder),
        selected = sheet.current != defaultLocationLabel,
        onClick = { folderPicker.launch(null) },
    )
}

/**
 * Content of the right sidebar picker sheet.
 */
@Composable
private fun RightSidebarPickerContent(sheet: NoxSheet.RightSidebarPicker) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    listOf("Tab Switcher", MENU_LABEL_HISTORY).forEach { opt ->
        PickerRow(
            label = opt,
            selected = opt == sheet.current,
            onClick = { ext.actions.onPickRightSidebarContent(opt) },
        )
    }
}

/**
 * Content of the tab display form picker sheet.
 */
@Composable
private fun TabDisplayFormPickerContent(sheet: NoxSheet.TabDisplayFormPicker) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    listOf("List", "Grid").forEach { opt ->
        PickerRow(label = opt, selected = opt == sheet.current, onClick = { ext.actions.onPickTabDisplayForm(opt) })
    }
}

/**
 * Content of the address bar button picker sheet.
 */
@Composable
private fun AddressBarButtonPickerContent(sheet: NoxSheet.AddressBarButtonPicker) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    listOf("Tab", MENU_LABEL_HISTORY).forEach { opt ->
        PickerRow(label = opt, selected = opt == sheet.current, onClick = { ext.actions.onPickAddressBarButton(opt) })
    }
}

/**
 * Content of the video player picker sheet.
 */
@Composable
private fun VideoPlayerPickerContent(sheet: NoxSheet.VideoPlayerPicker, options: SheetOptionCallbacks) {
    OptionPickerRows(
        options = listOf("Berbagi sistem", "Pemutar Video", "1DM", "Perambaan 1DM", "VLC"),
        current = sheet.current,
        onPick = options.onPickVideoPlayer,
    )
}

/**
 * Content of the ad blocking preview sheet.
 */
@Composable
private fun AdBlockingPreviewContent(options: SheetOptionCallbacks) {
    listOf("Disabled", "Enabled").forEach { opt ->
        PickerRow(label = opt, selected = opt == "Disabled", onClick = { options.onPickAdBlock(opt) })
    }
}

/**
 * Content of the text size quick picker sheet.
 */
@Composable
private fun TextSizeQuickPickerContent(sheet: NoxSheet.TextSizeQuickPicker, options: SheetOptionCallbacks) {
    TEXT_SIZE_QUICK_OPTIONS.forEach { pct ->
        PickerRow(label = "$pct%", selected = pct == sheet.currentPercent, onClick = { options.onPickTextSize(pct) })
    }
}

/**
 * Content of the orientation picker sheet.
 */
@Composable
private fun OrientationPickerContent(sheet: NoxSheet.OrientationPicker, display: SheetDisplayCallbacks) {
    OptionPickerRows(
        options = listOf("System", "Portrait", "Landscape"),
        current = sheet.current,
        onPick = display.onPickOrientation,
    )
}

/**
 * Content of the language picker sheet.
 */
@Composable
private fun LanguagePickerContent(sheet: NoxSheet.LanguagePicker, display: SheetDisplayCallbacks) {
    OptionPickerRows(
        options = listOf("Indonesian", "English"),
        current = sheet.current,
        onPick = display.onPickLanguage,
    )
}

/**
 * Content of the font picker sheet.
 */
@Composable
private fun FontPickerContent(sheet: NoxSheet.FontPicker, display: SheetDisplayCallbacks) {
    OptionPickerRows(
        options = listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default"),
        current = sheet.current,
        onPick = display.onPickFont,
    )
}

/**
 * Language rows of the translate picker sheet.
 */
@Composable
private fun TranslatePickerRows(sheet: NoxSheet.TranslatePicker, onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    TRANSLATE_PICKER_LANGUAGES.forEach { (code, label) ->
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

/** The languages offered by the translate picker, as code to label pairs. */
private val TRANSLATE_PICKER_LANGUAGES =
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

/**
 * Content of the report abuse sheet.
 */
@Composable
private fun ReportAbuseContent(sheet: NoxSheet.ReportAbuseSheet, onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    Text(
        text = sheet.url,
        fontSize = 12.sp,
        color = LocalNoxColors.current.muted,
        modifier = Modifier.padding(bottom = 12.dp),
    )
    ReportAbuseRows(sheet = sheet, onDismissTop = onDismissTop)
    NoxRowItem(
        title = "Salin tautan",
        onClick = {
            onDismissTop()
            ext.actions.onCopyText("URL", sheet.url)
        },
    )
}

/**
 * Report and block rows of the report abuse sheet.
 */
@Composable
private fun ReportAbuseRows(sheet: NoxSheet.ReportAbuseSheet, onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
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
}

/**
 * Content of the page info sheet.
 */
@Composable
private fun PageInfoContent(sheet: NoxSheet.PageInfoSheet, onDismissTop: () -> Unit) {
    if (sheet.domain.isNotBlank() && !sheet.domain.startsWith("nox")) {
        PageInfoSiteAdBlockRow(sheet = sheet)
    }
    PageInfoConnectionRows(sheet = sheet)
    PageInfoOpenAdBlockRow(onDismissTop = onDismissTop)
}

/**
 * Site ad blocking toggle row of the page info sheet.
 */
@Composable
private fun PageInfoSiteAdBlockRow(sheet: NoxSheet.PageInfoSheet) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    var siteBlockActive by remember(sheet.domain, sheet.isAdBlockActive) {
        mutableStateOf(sheet.isAdBlockActive)
    }
    NoxRowItem(
        title = stringResource(R.string.blocker_site_toggle, sheet.domain),
        subtitle = pageInfoSiteToggleSubtitle(siteBlockActive = siteBlockActive, blockedCount = sheet.blockedCount),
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

/**
 * Subtitle of the page info site ad blocking toggle.
 */
private fun pageInfoSiteToggleSubtitle(siteBlockActive: Boolean, blockedCount: Int): String =
    if (siteBlockActive) {
        "$blockedCount pelacak/iklan diblokir di tab ini"
    } else {
        "Dijeda untuk situs ini"
    }

/**
 * Connection and page detail rows of the page info sheet.
 */
@Composable
private fun PageInfoConnectionRows(sheet: NoxSheet.PageInfoSheet) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = pageInfoConnectionTitle(isHttps = sheet.isHttps),
        subtitle = sheet.domain,
        showChevron = false,
    )
    NoxRowItem(title = "Judul halaman", subtitle = sheet.pageTitle, showChevron = false)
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
}

/**
 * Title of the page info connection row.
 */
private fun pageInfoConnectionTitle(isHttps: Boolean): String =
    if (isHttps) {
        "Koneksi terenkripsi (HTTPS)"
    } else {
        "Koneksi tidak terenkripsi (HTTP)"
    }

/**
 * Open ad blocking settings row of the page info sheet.
 */
@Composable
private fun PageInfoOpenAdBlockRow(onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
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

/**
 * Displays the clear data checklist.
 * @param selection the selection.
 * @param onUpdate the on update.
 */
@Composable
public fun ClearDataChecklist(selection: ClearDataSelection, onUpdate: (ClearDataSelection) -> Unit) {
    val items =
        listOf(
            Triple("Cache", selection.cache) { s: ClearDataSelection -> s.copy(cache = !s.cache) },
            Triple("Form data", selection.formData) { s: ClearDataSelection -> s.copy(formData = !s.formData) },
            Triple(MENU_LABEL_HISTORY, selection.history) { s: ClearDataSelection -> s.copy(history = !s.history) },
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

/**
 * Displays the nox checkbox row.
 */
@Composable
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
            CheckboxBox(checked = checked)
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

/**
 * Checkbox square of a checkbox row.
 */
@Composable
private fun CheckboxBox(checked: Boolean, colors: NoxColors = LocalNoxColors.current) {
    val boxColor = if (checked) colors.accentDeep else Color.Transparent
    val borderColor = if (checked) colors.accentDeep else colors.hairline
    Surface(
        modifier = Modifier.size(22.dp),
        shape = RoundedCornerShape(4.dp),
        color = boxColor,
        border = BorderStroke(2.dp, borderColor),
    ) {
        if (checked) {
            CheckboxCheckIcon()
        }
    }
}

/** The check mark shown inside a checked checkbox. */
@Composable
private fun CheckboxCheckIcon() {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Displays the tab count glyph icon.
 */
@Composable
public fun TabCountGlyphIcon(
    tabCount: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val label = tabCountLabel(tabCount = tabCount)
    val fontSize = tabCountFontSize(tabCount = tabCount)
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

/**
 * Display label of the tab count glyph.
 */
private fun tabCountLabel(tabCount: Int): String =
    if (tabCount > MAX_TAB_COUNT_DISPLAY) {
        "99+"
    } else {
        "$tabCount"
    }

/**
 * Font size of the tab count glyph.
 */
private fun tabCountFontSize(tabCount: Int): TextUnit =
    when {
        tabCount > MAX_TAB_COUNT_DISPLAY -> TAB_COUNT_LARGE_FONT_SP.sp
        tabCount >= TAB_COUNT_TWO_DIGIT_THRESHOLD -> TAB_COUNT_TWO_DIGIT_FONT_SP.sp
        else -> 12.sp
    }

/**
 * Displays the nox adaptive header.
 */
@Composable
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

/**
 * Input style of the search field: placeholder and text colors.
 */
private data class SearchFieldInputStyle(
    val placeholder: String,
    val textColor: Color,
    val cursorColor: Color,
)

/**
 * Clear button style of the search field.
 */
private data class SearchFieldClearStyle(
    val clearTestTag: String?,
    val clearContentDescription: String,
    val mutedColor: Color,
)

/**
 * Displays the nox search field.
 */
@Composable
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
    val rowModifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp)
    Box(modifier = modifier.fillMaxWidth()) {
        SearchFieldSurface(containerColor = containerColor, borderColor = borderColor) {
            Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
                SearchFieldLeadingIcon(iconTint = iconTint)
                Spacer(modifier = Modifier.width(8.dp))
                SearchFieldInputArea(
                    query = query,
                    onQueryChange = onQueryChange,
                    style = SearchFieldInputStyle(placeholder, textColor, cursorColor),
                    mutedColor = mutedColor,
                    inputTestTag = inputTestTag,
                )
                SearchFieldActions(
                    query = query,
                    onQueryChange = onQueryChange,
                    trailingContent = trailingContent,
                    clearStyle = SearchFieldClearStyle(clearTestTag, clearContentDescription, mutedColor),
                )
            }
        }
    }
}

/**
 * Surface of the search field.
 */
@Composable
private fun SearchFieldSurface(
    containerColor: Color,
    borderColor: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        content()
    }
}

/**
 * Leading search icon of the search field.
 */
@Composable
private fun SearchFieldLeadingIcon(iconTint: Color) {
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Text input area of the search field.
 */
@Composable
private fun RowScope.SearchFieldInputArea(
    query: String,
    onQueryChange: (String) -> Unit,
    style: SearchFieldInputStyle,
    mutedColor: Color = LocalNoxColors.current.muted,
    inputTestTag: String? = null,
) {
    SearchFieldInput(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = style.placeholder,
        textColor = style.textColor,
        cursorColor = style.cursorColor,
        mutedColor = mutedColor,
        inputTestTag = inputTestTag,
    )
}

/**
 * Text input of the search field.
 */
@Composable
private fun RowScope.SearchFieldInput(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    textColor: Color = LocalNoxColors.current.ink,
    cursorColor: Color = LocalNoxColors.current.accent,
    mutedColor: Color = LocalNoxColors.current.muted,
    inputTestTag: String? = null,
) {
    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = TextStyle(color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(cursorColor),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        decorationBox = { innerTextField ->
            SearchFieldDecoration(
                query = query,
                placeholder = placeholder,
                mutedColor = mutedColor,
                innerTextField = innerTextField,
            )
        },
        modifier = searchFieldInputModifier(inputTestTag),
    )
}

/** The modifier of the search field input, tagging it for tests when requested. */
private fun RowScope.searchFieldInputModifier(inputTestTag: String?): Modifier =
    Modifier
        .weight(1f)
        .then(
            if (inputTestTag != null) {
                Modifier.testTag(inputTestTag)
            } else {
                Modifier
            },
        )

/**
 * Placeholder decoration of the search field input.
 */
@Composable
private fun SearchFieldDecoration(
    query: String,
    placeholder: String,
    mutedColor: Color = LocalNoxColors.current.muted,
    innerTextField: @Composable () -> Unit,
) {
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
}

/**
 * Trailing content and clear button of the search field.
 */
@Composable
private fun SearchFieldActions(
    query: String,
    onQueryChange: (String) -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
    clearStyle: SearchFieldClearStyle,
) {
    if (trailingContent != null) {
        trailingContent()
    }
    SearchFieldClearButton(
        query = query,
        onClear = { onQueryChange("") },
        clearTestTag = clearStyle.clearTestTag,
        clearContentDescription = clearStyle.clearContentDescription,
        mutedColor = clearStyle.mutedColor,
    )
}

/**
 * Clear button of the search field, shown only when there is text to clear.
 */
@Composable
private fun SearchFieldClearButton(
    query: String,
    onClear: () -> Unit,
    clearTestTag: String? = null,
    clearContentDescription: String = "Clear search",
    mutedColor: Color = LocalNoxColors.current.muted,
) {
    if (query.isNotEmpty()) {
        IconButton(
            onClick = onClear,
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
