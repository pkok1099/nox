package com.onlasdan.nox.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.delay

private const val READER_INPUT_DELAY_MS = 150L

/**
 * Holds the reader mode overlay state.
 */
internal data class ReaderModeOverlayState(
    val readerContent: ReaderContent,
    val settings: NoxSettings,
    val colors: NoxColors,
    val ext: ExtendedFeaturesBundle,
    val scrollState: ScrollState,
    val readingProgress: Float,
    val appearanceOpen: MutableState<Boolean>,
    val readerAcceptsInput: Boolean,
    val isBookmarked: Boolean,
    val onCloseReader: () -> Unit,
    val onSelectReaderTheme: (ReaderTheme) -> Unit,
    val onReaderTextSizeChange: (Int) -> Unit,
    val onShareReader: () -> Unit,
    val onExportReader: () -> Unit,
    val onRetryReader: () -> Unit,
    val modifier: Modifier,
)

/**
 * Holds the reader theme colors.
 */
internal data class ReaderThemeColors(
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val isDarkReader: Boolean,
    val cardSurface: Color,
    val articleFont: FontFamily,
)

/**
 * Holds the reader appearance panel colors.
 */
internal data class ReaderPanelColors(
    val bg: Color,
    val fg: Color,
    val muted: Color,
)

/**
 * Displays the reader mode overlay.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun ReaderModeOverlay(
    readerContent: ReaderContent,
    settings: NoxSettings,
    modifier: Modifier = Modifier,
    isBookmarked: Boolean = false,
    onCloseReader: () -> Unit = {},
    onSelectReaderTheme: (ReaderTheme) -> Unit = {},
    onReaderTextSizeChange: (Int) -> Unit = {},
    onShareReader: () -> Unit = {},
    onExportReader: () -> Unit = {},
    onRetryReader: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val appearanceOpen = remember { mutableStateOf(false) }
    val state =
        ReaderModeOverlayState(
            readerContent = readerContent,
            settings = settings,
            colors = LocalNoxColors.current,
            ext = LocalExtendedFeatures.current,
            scrollState = scrollState,
            readingProgress = rememberReaderReadingProgress(scrollState),
            appearanceOpen = appearanceOpen,
            readerAcceptsInput = rememberReaderAcceptsInput(),
            isBookmarked = isBookmarked,
            onCloseReader = onCloseReader,
            onSelectReaderTheme = onSelectReaderTheme,
            onReaderTextSizeChange = onReaderTextSizeChange,
            onShareReader = onShareReader,
            onExportReader = onExportReader,
            onRetryReader = onRetryReader,
            modifier = modifier,
        )
    ReaderModeOverlayContent(state)
}

/**
 * Displays the reader mode overlay content.
 */
@Composable
private fun ReaderModeOverlayContent(state: ReaderModeOverlayState) {
    val theme = readerThemeColors(state.settings)
    BackHandler(enabled = state.appearanceOpen.value) {
        state.appearanceOpen.value = false
    }
    Box(
        modifier = state.modifier.readerOverlayBoxModifier(state, theme),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ReaderTopBar(state, theme)
            ReaderProgressBar(state, theme)
            ReaderArticle(state, theme)
        }
        ReaderAppearancePopover(state, theme)
    }
}

/**
 * Returns the reader theme colors for the given settings.
 */
private fun readerThemeColors(settings: NoxSettings): ReaderThemeColors {
    val rTheme = settings.readerTheme
    val isDarkReader = rTheme == ReaderTheme.GELAP || rTheme == ReaderTheme.ARANG
    val fg = Color(rTheme.fgHex)
    return ReaderThemeColors(
        bg = Color(rTheme.bgHex),
        fg = fg,
        muted = Color(rTheme.mutedHex),
        isDarkReader = isDarkReader,
        cardSurface =
            if (isDarkReader) {
                NoxPalette.NightElevated
            } else {
                fg.copy(alpha = 0.05f)
            },
        articleFont =
            if (settings.readerUseSerif) {
                FontFamily.Serif
            } else {
                FontFamily.SansSerif
            },
    )
}

/**
 * Returns the reader appearance panel colors.
 */
internal fun readerPanelColors(isDarkReader: Boolean): ReaderPanelColors =
    if (isDarkReader) {
        ReaderPanelColors(NoxPalette.NightSurface, NoxPalette.NightInk, NoxPalette.NightMuted)
    } else {
        ReaderPanelColors(NoxPalette.Paper, NoxPalette.Ink, NoxPalette.MutedLight)
    }

/**
 * Remembers the reader reading progress for the given scroll state.
 */
@Composable
private fun rememberReaderReadingProgress(scrollState: ScrollState): Float {
    val readingProgress by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) {
                0f
            } else {
                (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
            }
        }
    }
    return readingProgress
}

/**
 * Remembers whether the reader accepts input yet.
 */
@Composable
private fun rememberReaderAcceptsInput(): Boolean {
    var readerAcceptsInput by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        readerAcceptsInput = false
        delay(READER_INPUT_DELAY_MS)
        readerAcceptsInput = true
    }
    return readerAcceptsInput
}

/**
 * Returns the modifier for the reader mode overlay box.
 */
@Composable
private fun Modifier.readerOverlayBoxModifier(state: ReaderModeOverlayState, theme: ReaderThemeColors): Modifier =
    this
        .fillMaxSize()
        .background(theme.bg)
        .testTag("reader_mode_overlay")
        .then(Modifier.readerInputBlockModifier(state.readerAcceptsInput))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) {
            if (state.appearanceOpen.value) {
                state.appearanceOpen.value = false
            }
        }.statusBarsPadding()
        .navigationBarsPadding()

/**
 * Returns the modifier blocking reader input until it is accepted.
 */
private fun Modifier.readerInputBlockModifier(acceptsInput: Boolean): Modifier =
    if (!acceptsInput) {
        pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    } else {
        this
    }
