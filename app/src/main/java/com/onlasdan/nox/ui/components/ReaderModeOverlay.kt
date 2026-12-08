package com.onlasdan.nox.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.ReaderBlock
import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val READER_INPUT_DELAY_MS = 150L
private const val ACCENT_BG_ALPHA_DARK = 0.18f
private const val ACCENT_BG_ALPHA_LIGHT = 0.10f
private const val TITLE_FONT_SIZE_DELTA_SP = 8
private const val TITLE_LINE_HEIGHT_DELTA_SP = 14
private const val TITLE_LETTER_SPACING_SP = -0.4
private const val SUBTITLE_FONT_SIZE_DELTA_SP = 3
private const val MIN_FONT_SIZE_SP = 12
private const val HEADING_FONT_SIZE_DELTA_SP = 4
private const val HEADING_LINE_HEIGHT_DELTA_SP = 10
private const val SUBHEADING_FONT_SIZE_DELTA_SP = 2
private const val SUBHEADING_LINE_HEIGHT_DELTA_SP = 8
private const val QUOTE_LINE_HEIGHT_FACTOR = 1.62f
private const val LIST_LINE_HEIGHT_FACTOR = 1.66f
private const val CODE_FONT_SIZE_DELTA_SP = 2
private const val CODE_LINE_HEIGHT_FACTOR = 1.5f
private const val PARAGRAPH_LINE_HEIGHT_FACTOR = 1.68f
private const val SLIDE_DIVISOR = 4
private const val MIN_READER_TEXT_SIZE_SP = 12
private const val MAX_READER_TEXT_SIZE_SP = 24

/**
 * Holds the reader mode overlay state.
 */
private data class ReaderModeOverlayState(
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
    val modifier: Modifier,
)

/**
 * Holds the reader theme colors.
 */
private data class ReaderThemeColors(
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
private data class ReaderPanelColors(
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
    isBookmarked: Boolean,
    onCloseReader: () -> Unit,
    onSelectReaderTheme: (ReaderTheme) -> Unit,
    onReaderTextSizeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val readingProgress = rememberReaderReadingProgress(scrollState)
    val appearanceOpen = remember { mutableStateOf(false) }
    val readerAcceptsInput = rememberReaderAcceptsInput()
    val state =
        ReaderModeOverlayState(
            readerContent = readerContent,
            settings = settings,
            colors = LocalNoxColors.current,
            ext = LocalExtendedFeatures.current,
            scrollState = scrollState,
            readingProgress = readingProgress,
            appearanceOpen = appearanceOpen,
            readerAcceptsInput = readerAcceptsInput,
            isBookmarked = isBookmarked,
            onCloseReader = onCloseReader,
            onSelectReaderTheme = onSelectReaderTheme,
            onReaderTextSizeChange = onReaderTextSizeChange,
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
        modifier = readerOverlayBoxModifier(state, theme),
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
private fun readerPanelColors(isDarkReader: Boolean): ReaderPanelColors =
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
private fun readerOverlayBoxModifier(state: ReaderModeOverlayState, theme: ReaderThemeColors): Modifier =
    state.modifier
        .fillMaxSize()
        .background(theme.bg)
        .testTag("reader_mode_overlay")
        .then(readerInputBlockModifier(state.readerAcceptsInput))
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
private fun readerInputBlockModifier(acceptsInput: Boolean): Modifier =
    if (!acceptsInput) {
        Modifier.pointerInput(Unit) {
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
 * Displays the reader top bar.
 */
@Composable
private fun ReaderTopBar(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderTopBarCloseButton(state, theme)
        ReaderTopBarTitle(state, theme)
        ReaderTopBarReadAloudButton(state, theme)
        ReaderTopBarBookmarkButton(state, theme)
        ReaderTopBarAppearanceButton(state, theme)
    }
}

/**
 * Displays the reader close button.
 */
@Composable
private fun ReaderTopBarCloseButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = state.onCloseReader,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_close_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.reader_exit),
            tint = theme.fg,
        )
    }
}

/**
 * Displays the reader top bar title.
 */
@Composable
private fun RowScope.ReaderTopBarTitle(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = stringResource(R.string.reader_mode_badge),
            color = theme.fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = state.readerContent.siteName.ifBlank { state.readerContent.byline },
            color = theme.muted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Displays the reader read aloud button.
 */
@Composable
private fun ReaderTopBarReadAloudButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = { state.ext.actions.onStartReadAloud() },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_read_aloud_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = stringResource(R.string.reader_read_aloud),
            tint = theme.fg,
        )
    }
}

/**
 * Displays the reader bookmark button.
 */
@Composable
private fun ReaderTopBarBookmarkButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = { state.ext.actions.onToggleActiveBookmark() },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_bookmark_button"),
    ) {
        Icon(
            imageVector = readerBookmarkIcon(state.isBookmarked),
            contentDescription = readerBookmarkDescription(state.isBookmarked),
            tint = readerBookmarkTint(state.isBookmarked, state.colors, theme.fg),
        )
    }
}

/**
 * Returns the reader bookmark icon.
 */
private fun readerBookmarkIcon(isBookmarked: Boolean): ImageVector =
    if (isBookmarked) {
        Icons.Filled.Bookmark
    } else {
        Icons.Outlined.BookmarkBorder
    }

/**
 * Returns the reader bookmark content description.
 */
private fun readerBookmarkDescription(isBookmarked: Boolean): String =
    if (isBookmarked) {
        "Hapus bookmark"
    } else {
        "Simpan bookmark"
    }

/**
 * Returns the reader bookmark tint.
 */
private fun readerBookmarkTint(
    isBookmarked: Boolean,
    colors: NoxColors,
    fg: Color,
): Color =
    if (isBookmarked) {
        colors.accent
    } else {
        fg
    }

/**
 * Displays the reader appearance button.
 */
@Composable
private fun ReaderTopBarAppearanceButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Surface(
        modifier =
            Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(999.dp))
                .testTag("reader_appearance_button")
                .clickable { state.appearanceOpen.value = !state.appearanceOpen.value },
        shape = RoundedCornerShape(999.dp),
        color = readerAppearanceButtonColor(state.appearanceOpen.value, state.colors, theme.cardSurface),
        border =
            BorderStroke(
                1.dp,
                readerAppearanceButtonBorderColor(state.appearanceOpen.value, state.colors, theme.muted),
            ),
    ) {
        ReaderTopBarAppearanceLabel(state, theme)
    }
}

/**
 * Displays the reader appearance button label.
 */
@Composable
private fun ReaderTopBarAppearanceLabel(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Box(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Aa",
            color =
                if (state.appearanceOpen.value) {
                    Color.White
                } else {
                    theme.fg
                },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = theme.articleFont,
        )
    }
}

/**
 * Returns the reader appearance button color.
 */
private fun readerAppearanceButtonColor(
    appearanceOpen: Boolean,
    colors: NoxColors,
    cardSurface: Color,
): Color =
    if (appearanceOpen) {
        colors.accentDeep
    } else {
        cardSurface
    }

/**
 * Returns the reader appearance button border color.
 */
private fun readerAppearanceButtonBorderColor(
    appearanceOpen: Boolean,
    colors: NoxColors,
    muted: Color,
): Color =
    if (appearanceOpen) {
        colors.accent
    } else {
        muted.copy(alpha = 0.25f)
    }

/**
 * Displays the reader reading progress bar.
 */
@Composable
private fun ReaderProgressBar(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    LinearProgressIndicator(
        progress = { state.readingProgress },
        color = state.colors.accent,
        trackColor = theme.muted.copy(alpha = 0.16f),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .testTag("reader_scroll_progress"),
    )
}

/**
 * Displays the reader article box.
 */
@Composable
private fun ColumnScope.ReaderArticle(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Box(
        modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        ReaderArticleColumn(state, theme)
    }
}

/**
 * Displays the reader article column.
 */
@Composable
private fun ReaderArticleColumn(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(state.scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Article meta pills (domain, reading time, clutter removed)
        ReaderArticleMetaChips(state, theme)

        // Title & byline
        ReaderArticleTitle(state, theme)

        ReaderArticleByline(state, theme)

        HorizontalDivider(color = theme.muted.copy(alpha = 0.22f))

        // Selectable clean article blocks
        ReaderArticleBlocks(state, theme)

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = theme.muted.copy(alpha = 0.2f))
        ReaderArticleFooter(state, theme)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Displays the reader article meta chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderArticleMetaChips(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReaderArticleStatsChip(state, theme)
        ReaderArticlePublishedChip(state, theme)
        ReaderArticleClutterChip(state, theme)
    }
}

/**
 * Displays the reader article stats chip.
 */
@Composable
private fun ReaderArticleStatsChip(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.isArticleExtracted && state.readerContent.wordCount > 0) {
        ReaderInfoChip(
            ReaderInfoChipArgs(
                text =
                    stringResource(
                        R.string.reader_meta_stats,
                        state.readerContent.estimatedReadMinutes,
                        state.readerContent.wordCount,
                    ),
                bg = theme.cardSurface,
                fg = theme.muted,
                border = theme.muted.copy(alpha = 0.22f),
            ),
        )
    }
}

/**
 * Displays the reader article published time chip.
 */
@Composable
private fun ReaderArticlePublishedChip(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.publishedTime.isNotBlank()) {
        ReaderInfoChip(
            ReaderInfoChipArgs(
                text = state.readerContent.publishedTime,
                bg = theme.cardSurface,
                fg = theme.muted,
                border = theme.muted.copy(alpha = 0.22f),
            ),
        )
    }
}

/**
 * Displays the reader clutter removed chip.
 */
@Composable
private fun ReaderArticleClutterChip(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    ReaderInfoChip(
        ReaderInfoChipArgs(
            text =
                stringResource(
                    R.string.reader_clutter_removed,
                    state.readerContent.strippedClutterCount,
                ),
            bg = readerClutterChipBg(theme.isDarkReader, state.colors),
            fg = readerClutterChipFg(theme.isDarkReader, state.colors),
            border = state.colors.accent.copy(alpha = 0.30f),
            leadingIcon = Icons.Outlined.AutoFixHigh,
        ),
    )
}

/**
 * Returns the clutter chip background color.
 */
private fun readerClutterChipBg(isDarkReader: Boolean, colors: NoxColors): Color =
    colors.accent.copy(
        alpha =
            if (isDarkReader) {
                ACCENT_BG_ALPHA_DARK
            } else {
                ACCENT_BG_ALPHA_LIGHT
            },
    )

/**
 * Returns the clutter chip foreground color.
 */
private fun readerClutterChipFg(isDarkReader: Boolean, colors: NoxColors): Color =
    if (isDarkReader) {
        colors.accentTextOnDark
    } else {
        colors.accentLabel
    }

/**
 * Displays the reader article title.
 */
@Composable
private fun ReaderArticleTitle(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Text(
        text = state.readerContent.title,
        fontSize = (state.settings.readerTextSizeSp + TITLE_FONT_SIZE_DELTA_SP).sp,
        fontWeight = FontWeight.Bold,
        lineHeight = (state.settings.readerTextSizeSp + TITLE_LINE_HEIGHT_DELTA_SP).sp,
        letterSpacing = (TITLE_LETTER_SPACING_SP).sp,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.testTag("reader_article_title"),
    )
}

/**
 * Displays the reader article byline.
 */
@Composable
private fun ReaderArticleByline(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.byline.isNotBlank()) {
        Text(
            text = state.readerContent.byline,
            fontSize =
                (state.settings.readerTextSizeSp - SUBTITLE_FONT_SIZE_DELTA_SP)
                    .coerceAtLeast(
                        MIN_FONT_SIZE_SP,
                    ).sp,
            fontWeight = FontWeight.Medium,
            color = theme.muted,
            fontFamily = FontFamily.SansSerif,
        )
    }
}

/**
 * Displays the reader article footer.
 */
@Composable
private fun ReaderArticleFooter(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.reader_end_of_article),
            fontSize = 12.sp,
            color = theme.muted,
            textAlign = TextAlign.Center,
        )
        ReaderArticleBackButton(state, theme)
    }
}

/**
 * Displays the reader back to web button.
 */
@Composable
private fun ReaderArticleBackButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    OutlinedButton(
        onClick = state.onCloseReader,
        border = BorderStroke(1.dp, theme.muted.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(999.dp),
        modifier =
            Modifier
                .heightIn(min = 48.dp)
                .testTag("reader_back_to_web_button"),
    ) {
        Text(
            text = stringResource(R.string.reader_back_to_page),
            color = theme.fg,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the reader article blocks.
 */
@Composable
private fun ReaderArticleBlocks(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    SelectionContainer {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val baseSize = state.settings.readerTextSizeSp
            state.readerContent.blocks.forEach { block ->
                ReaderBlock(block, baseSize, state, theme)
            }
        }
    }
}

/**
 * Displays a single reader article block.
 */
@Composable
private fun ReaderBlock(
    block: ReaderBlock,
    baseSize: Int,
    state: ReaderModeOverlayState,
    theme: ReaderThemeColors,
) {
    when (block.type) {
        ReaderBlockType.HEADING -> ReaderBlockHeading(block.text, baseSize, theme)
        ReaderBlockType.SUBHEADING -> ReaderBlockSubheading(block.text, baseSize, theme)
        ReaderBlockType.QUOTE -> ReaderBlockQuote(block.text, baseSize, state, theme)
        ReaderBlockType.LIST_ITEM -> ReaderBlockListItem(block.text, baseSize, state, theme)
        ReaderBlockType.CODE -> ReaderBlockCode(block.text, baseSize, theme)
        ReaderBlockType.PARAGRAPH -> ReaderBlockParagraph(block.text, baseSize, theme)
    }
}

/**
 * Displays a reader heading block.
 */
@Composable
private fun ReaderBlockHeading(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = (baseSize + HEADING_FONT_SIZE_DELTA_SP).sp,
        lineHeight = (baseSize + HEADING_LINE_HEIGHT_DELTA_SP).sp,
        fontWeight = FontWeight.Bold,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/**
 * Displays a reader subheading block.
 */
@Composable
private fun ReaderBlockSubheading(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = (baseSize + SUBHEADING_FONT_SIZE_DELTA_SP).sp,
        lineHeight = (baseSize + SUBHEADING_LINE_HEIGHT_DELTA_SP).sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/**
 * Displays a reader paragraph block.
 */
@Composable
private fun ReaderBlockParagraph(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = baseSize.sp,
        lineHeight = (baseSize * PARAGRAPH_LINE_HEIGHT_FACTOR).sp,
        fontFamily = theme.articleFont,
        color = theme.fg,
    )
}

/**
 * Displays a reader quote block.
 */
@Composable
private fun ReaderBlockQuote(
    text: String,
    baseSize: Int,
    state: ReaderModeOverlayState,
    theme: ReaderThemeColors,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(theme.cardSurface),
    ) {
        ReaderBlockQuoteBar(state)
        ReaderBlockQuoteText(text, baseSize, theme)
    }
}

/**
 * Displays the reader quote bar.
 */
@Composable
private fun ReaderBlockQuoteBar(state: ReaderModeOverlayState) {
    Box(
        modifier =
            Modifier
                .width(3.5.dp)
                .fillMaxHeight()
                .background(state.colors.accent),
    )
}

/**
 * Displays the reader quote text.
 */
@Composable
private fun ReaderBlockQuoteText(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = baseSize.sp,
        lineHeight = (baseSize * QUOTE_LINE_HEIGHT_FACTOR).sp,
        fontStyle = FontStyle.Italic,
        fontFamily = theme.articleFont,
        color = theme.fg.copy(alpha = 0.92f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * Displays a reader list item block.
 */
@Composable
private fun ReaderBlockListItem(
    text: String,
    baseSize: Int,
    state: ReaderModeOverlayState,
    theme: ReaderThemeColors,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ReaderBlockListBullet(baseSize, state)
        ReaderBlockListText(text, baseSize, theme)
    }
}

/**
 * Displays the reader list item bullet.
 */
@Composable
private fun ReaderBlockListBullet(baseSize: Int, state: ReaderModeOverlayState) {
    Text(
        text = "•",
        fontSize = baseSize.sp,
        lineHeight = (baseSize * LIST_LINE_HEIGHT_FACTOR).sp,
        fontWeight = FontWeight.Bold,
        color = state.colors.accent,
    )
}

/**
 * Displays the reader list item text.
 */
@Composable
private fun RowScope.ReaderBlockListText(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = baseSize.sp,
        lineHeight = (baseSize * LIST_LINE_HEIGHT_FACTOR).sp,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Displays a reader code block.
 */
@Composable
private fun ReaderBlockCode(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = theme.cardSurface,
        border = BorderStroke(1.dp, theme.muted.copy(alpha = 0.2f)),
    ) {
        Text(
            text = text,
            fontSize = readerCodeFontSize(baseSize),
            lineHeight = readerCodeLineHeight(baseSize),
            fontFamily = FontFamily.Monospace,
            color = theme.fg,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/**
 * Returns the reader code block font size.
 */
private fun readerCodeFontSize(baseSize: Int): TextUnit =
    (baseSize - CODE_FONT_SIZE_DELTA_SP)
        .coerceAtLeast(
            MIN_FONT_SIZE_SP,
        ).sp

/**
 * Returns the reader code block line height.
 */
private fun readerCodeLineHeight(baseSize: Int): TextUnit =
    (
        (baseSize - CODE_FONT_SIZE_DELTA_SP).coerceAtLeast(
            MIN_FONT_SIZE_SP,
        ) *
            CODE_LINE_HEIGHT_FACTOR
    ).sp

/**
 * Displays the reader appearance popover.
 */
@Composable
private fun BoxScope.ReaderAppearancePopover(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    AnimatedVisibility(
        visible = state.appearanceOpen.value,
        enter = fadeIn() + slideInVertically { -it / SLIDE_DIVISOR },
        exit = fadeOut() + slideOutVertically { -it / SLIDE_DIVISOR },
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp, start = 16.dp, end = 16.dp),
    ) {
        val panel = readerPanelColors(theme.isDarkReader)

        ReaderAppearancePanel(state, panel)
    }
}

/**
 * Displays the reader appearance panel.
 */
@Composable
private fun ReaderAppearancePanel(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Surface(
        modifier = readerAppearancePanelModifier(),
        shape = RoundedCornerShape(4.dp),
        color = panel.bg,
        border = BorderStroke(1.dp, panel.muted.copy(alpha = 0.25f)),
        shadowElevation = 12.dp,
    ) {
        ReaderAppearancePanelColumn(state, panel)
    }
}

/**
 * Returns the modifier for the reader appearance panel.
 */
@Composable
private fun readerAppearancePanelModifier(): Modifier =
    Modifier
        .widthIn(max = 540.dp)
        .fillMaxWidth()
        .testTag("reader_appearance_panel")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb panel taps */ }

/**
 * Displays the reader appearance panel column.
 */
@Composable
private fun ReaderAppearancePanelColumn(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ReaderPopoverTitle(panel)

        // 5 Reader Themes
        ReaderPopoverThemeRow(state, panel)

        // Font family toggle (Sans vs Serif)
        ReaderPopoverFontRow(state, panel)

        // Text Size Controls
        ReaderPopoverTextSizeControls(state, panel)

        HorizontalDivider(color = panel.muted.copy(alpha = 0.2f))
        ReaderPopoverSettingsRow(state)
    }
}

/**
 * Displays the reader appearance panel title.
 */
@Composable
private fun ReaderPopoverTitle(panel: ReaderPanelColors) {
    Text(
        text = stringResource(R.string.reader_appearance_title),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = panel.fg,
    )
}

/**
 * Displays the reader appearance theme row.
 */
@Composable
private fun ReaderPopoverThemeRow(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReaderTheme.entries.forEach { theme ->
            ReaderPopoverThemeItem(theme, state.settings.readerTheme == theme, state, panel)
        }
    }
}

/**
 * Displays a reader appearance theme item.
 */
@Composable
private fun RowScope.ReaderPopoverThemeItem(
    theme: ReaderTheme,
    selected: Boolean,
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
) {
    Column(
        modifier =
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .testTag("reader_overlay_theme_${theme.name.lowercase()}")
                .clickable { state.onSelectReaderTheme(theme) }
                .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderPopoverThemeSwatch(theme, selected, state, panel)
        ReaderPopoverThemeLabel(theme, selected, state, panel)
    }
}

/**
 * Displays a reader appearance theme swatch.
 */
@Composable
private fun ReaderPopoverThemeSwatch(
    theme: ReaderTheme,
    selected: Boolean,
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
) {
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(theme.bgHex)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.Transparent,
            border =
                BorderStroke(
                    width = readerThemeSwatchBorderWidth(selected),
                    color = readerThemeSwatchBorderColor(selected, state.colors, panel.muted),
                ),
        ) {}
        ReaderPopoverThemeSwatchMark(theme, selected, state)
    }
}

/**
 * Displays the reader theme swatch mark.
 */
@Composable
private fun ReaderPopoverThemeSwatchMark(
    theme: ReaderTheme,
    selected: Boolean,
    state: ReaderModeOverlayState,
) {
    if (selected) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = theme.displayName,
            tint = state.colors.accent,
            modifier = Modifier.size(18.dp),
        )
    } else {
        Text(
            text = "A",
            color = Color(theme.fgHex),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Displays the reader appearance theme label.
 */
@Composable
private fun ReaderPopoverThemeLabel(
    theme: ReaderTheme,
    selected: Boolean,
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
) {
    Text(
        text = theme.displayName,
        fontSize = 11.sp,
        fontWeight =
            if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
        color =
            if (selected) {
                state.colors.accentLabel
            } else {
                panel.muted
            },
        maxLines = 1,
    )
}

/**
 * Returns the reader theme swatch border width.
 */
private fun readerThemeSwatchBorderWidth(selected: Boolean): Dp =
    if (selected) {
        2.5.dp
    } else {
        1.dp
    }

/**
 * Returns the reader theme swatch border color.
 */
private fun readerThemeSwatchBorderColor(
    selected: Boolean,
    colors: NoxColors,
    panelMuted: Color,
): Color =
    if (selected) {
        colors.accent
    } else {
        panelMuted.copy(alpha = 0.4f)
    }

/**
 * Displays the reader appearance font row.
 */
@Composable
private fun ReaderPopoverFontRow(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReaderPopoverFontPill(state, panel, useSerif = false)
        ReaderPopoverFontPill(state, panel, useSerif = true)
    }
}

/**
 * Displays a reader appearance font choice pill.
 */
@Composable
private fun RowScope.ReaderPopoverFontPill(
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
    useSerif: Boolean,
) {
    ReaderFontChoicePill(
        ReaderFontChoicePillArgs(
            label =
                if (useSerif) {
                    "Serif"
                } else {
                    "Sans"
                },
            fontFamily =
                if (useSerif) {
                    FontFamily.Serif
                } else {
                    FontFamily.SansSerif
                },
            selected =
                if (useSerif) {
                    state.settings.readerUseSerif
                } else {
                    !state.settings.readerUseSerif
                },
            onClick = {
                if (useSerif != state.settings.readerUseSerif) {
                    state.ext.actions.onToggleReaderSerif()
                }
            },
            panelFg = panel.fg,
            panelMuted = panel.muted,
            modifier =
                Modifier
                    .weight(1f)
                    .testTag(
                        if (useSerif) {
                            "reader_font_serif"
                        } else {
                            "reader_font_sans"
                        },
                    ),
        ),
    )
}

/**
 * Displays the reader text size controls.
 */
@Composable
private fun ReaderPopoverTextSizeControls(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ReaderPopoverTextSizeRow(state, panel)
        ReaderPopoverTextSizeSlider(state, panel)
    }
}

/**
 * Displays the reader text size row.
 */
@Composable
private fun ReaderPopoverTextSizeRow(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ReaderPopoverTextSizeLabel(panel)
        ReaderPopoverTextSizeButtons(state, panel)
    }
}

/**
 * Displays the reader text size label.
 */
@Composable
private fun ReaderPopoverTextSizeLabel(panel: ReaderPanelColors) {
    Text(
        text = stringResource(R.string.reader_text_size_label),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = panel.fg,
    )
}

/**
 * Displays the reader text size buttons.
 */
@Composable
private fun ReaderPopoverTextSizeButtons(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReaderPopoverTextSizeButton(state, panel, increase = false)
        Text(
            text = "${state.settings.readerTextSizeSp}sp",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = panel.fg,
        )
        ReaderPopoverTextSizeButton(state, panel, increase = true)
    }
}

/**
 * Displays a reader text size step button.
 */
@Composable
private fun ReaderPopoverTextSizeButton(
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
    increase: Boolean,
) {
    OutlinedButton(
        onClick = {
            state.onReaderTextSizeChange(
                readerTextSizeStep(increase, state.settings.readerTextSizeSp),
            )
        },
        enabled = readerTextSizeButtonEnabled(increase, state.settings.readerTextSizeSp),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, panel.muted.copy(alpha = 0.35f)),
        modifier =
            Modifier
                .height(44.dp)
                .testTag(
                    if (increase) {
                        "reader_text_larger"
                    } else {
                        "reader_text_smaller"
                    },
                ),
    ) {
        Text(
            if (increase) {
                "A+"
            } else {
                "A-"
            },
            color = panel.fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Returns the next reader text size after a step.
 */
private fun readerTextSizeStep(increase: Boolean, size: Int): Int =
    if (increase) {
        (size + 1).coerceAtMost(MAX_READER_TEXT_SIZE_SP)
    } else {
        (size - 1).coerceAtLeast(MIN_READER_TEXT_SIZE_SP)
    }

/**
 * Returns whether a reader text size step button is enabled.
 */
private fun readerTextSizeButtonEnabled(increase: Boolean, size: Int): Boolean =
    if (increase) {
        size < MAX_READER_TEXT_SIZE_SP
    } else {
        size > MIN_READER_TEXT_SIZE_SP
    }

/**
 * Displays the reader text size slider.
 */
@Composable
private fun ReaderPopoverTextSizeSlider(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Slider(
        value = state.settings.readerTextSizeSp.toFloat(),
        onValueChange = { state.onReaderTextSizeChange(it.roundToInt()) },
        valueRange = MIN_READER_TEXT_SIZE_SP.toFloat()..MAX_READER_TEXT_SIZE_SP.toFloat(),
        steps = 11,
        colors =
            SliderDefaults.colors(
                thumbColor = state.colors.accent,
                activeTrackColor = state.colors.accent,
                inactiveTrackColor = panel.muted.copy(alpha = 0.25f),
            ),
    )
}

/**
 * Displays the reader open settings row.
 */
@Composable
private fun ReaderPopoverSettingsRow(state: ReaderModeOverlayState) {
    Row(
        modifier = readerPopoverSettingsRowModifier(state),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = null,
            tint = state.colors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.reader_advanced_settings),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = state.colors.accentLabel,
        )
    }
}

/**
 * Returns the modifier for the reader open settings row.
 */
@Composable
private fun readerPopoverSettingsRowModifier(state: ReaderModeOverlayState): Modifier =
    Modifier
        .fillMaxWidth()
        .heightIn(min = 44.dp)
        .clip(RoundedCornerShape(4.dp))
        .testTag("reader_open_settings_button")
        .clickable {
            state.appearanceOpen.value = false
            state.ext.actions.onOpenReaderSettings()
        }.padding(horizontal = 8.dp, vertical = 8.dp)

/**
 * Holds the reader info chip arguments.
 */
private data class ReaderInfoChipArgs(
    val text: String,
    val bg: Color,
    val fg: Color,
    val border: Color,
    val leadingIcon: ImageVector? = null,
)

/**
 * Displays a reader info chip.
 */
@Composable
private fun ReaderInfoChip(args: ReaderInfoChipArgs) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = args.bg,
        border = BorderStroke(1.dp, args.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (args.leadingIcon != null) {
                ReaderInfoChipLeadingIcon(args.leadingIcon, args.fg)
            }
            Text(
                text = args.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = args.fg,
                maxLines = 1,
            )
        }
    }
}

/**
 * Displays the reader info chip leading icon.
 */
@Composable
private fun ReaderInfoChipLeadingIcon(leadingIcon: ImageVector, fg: Color) {
    Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Holds the reader font choice pill arguments.
 */
private data class ReaderFontChoicePillArgs(
    val label: String,
    val fontFamily: FontFamily,
    val selected: Boolean,
    val onClick: () -> Unit,
    val panelFg: Color,
    val panelMuted: Color,
    val modifier: Modifier = Modifier,
)

/**
 * Displays a reader font choice pill.
 */
@Composable
private fun ReaderFontChoicePill(args: ReaderFontChoicePillArgs) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            args.modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = args.onClick),
        shape = RoundedCornerShape(4.dp),
        color = readerFontChoicePillColor(args.selected, colors, args.panelMuted),
        border =
            BorderStroke(
                width = 1.dp,
                color = readerFontChoicePillBorderColor(args.selected, colors, args.panelMuted),
            ),
    ) {
        ReaderFontChoicePillLabel(args)
    }
}

/**
 * Displays the reader font choice pill label.
 */
@Composable
private fun ReaderFontChoicePillLabel(args: ReaderFontChoicePillArgs) {
    Box(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = args.label,
            fontFamily = args.fontFamily,
            fontSize = 14.sp,
            fontWeight = readerFontChoicePillFontWeight(args.selected),
            color = readerFontChoicePillTextColor(args.selected, args.panelFg),
        )
    }
}

/**
 * Returns the reader font choice pill color.
 */
private fun readerFontChoicePillColor(
    selected: Boolean,
    colors: NoxColors,
    panelMuted: Color,
): Color =
    if (selected) {
        colors.accentDeep
    } else {
        panelMuted.copy(alpha = 0.12f)
    }

/**
 * Returns the reader font choice pill border color.
 */
private fun readerFontChoicePillBorderColor(
    selected: Boolean,
    colors: NoxColors,
    panelMuted: Color,
): Color =
    if (selected) {
        colors.accent
    } else {
        panelMuted.copy(alpha = 0.25f)
    }

/**
 * Returns the reader font choice pill font weight.
 */
private fun readerFontChoicePillFontWeight(selected: Boolean): FontWeight =
    if (selected) {
        FontWeight.Bold
    } else {
        FontWeight.Medium
    }

/**
 * Returns the reader font choice pill text color.
 */
private fun readerFontChoicePillTextColor(selected: Boolean, panelFg: Color): Color =
    if (selected) {
        Color.White
    } else {
        panelFg
    }

/**
 * Displays the reader extraction loading overlay.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun ReaderExtractionLoadingOverlay(modifier: Modifier = Modifier) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .testTag("reader_loading_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        ReaderExtractionLoadingRow(colors)
    }
}

/**
 * Displays the reader extraction loading row.
 */
@Composable
private fun ReaderExtractionLoadingRow(colors: NoxColors) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReaderExtractionLoadingIndicator(colors)
            Text(
                text = stringResource(R.string.reader_extracting_message),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Displays the reader extraction loading indicator.
 */
@Composable
private fun ReaderExtractionLoadingIndicator(colors: NoxColors) {
    LoadingIndicator(
        modifier = Modifier.size(24.dp),
        color = colors.accent,
    )
}

/**
 * Displays the reader confirm dialog.
 */
@Composable
public fun ReaderConfirmDialog(
    pageTitle: String,
    domain: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalNoxColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        icon = { ReaderConfirmDialogIcon(colors) },
        title = { ReaderConfirmDialogTitle() },
        text = { ReaderConfirmDialogText(pageTitle, domain) },
        confirmButton = { ReaderConfirmDialogConfirmButton(colors, onConfirm) },
        dismissButton = { ReaderConfirmDialogDismissButton(colors, onDismiss) },
    )
}

/**
 * Displays the reader confirm dialog icon.
 */
@Composable
private fun ReaderConfirmDialogIcon(colors: NoxColors) {
    Icon(
        imageVector = Icons.Outlined.Book,
        contentDescription = null,
        tint = colors.accentLabel,
    )
}

/**
 * Displays the reader confirm dialog title.
 */
@Composable
private fun ReaderConfirmDialogTitle() {
    Text(
        text = stringResource(R.string.reader_confirm_title),
        fontWeight = FontWeight.Bold,
    )
}

/**
 * Displays the reader confirm dialog text.
 */
@Composable
private fun ReaderConfirmDialogText(pageTitle: String, domain: String) {
    Text(
        text =
            stringResource(
                R.string.reader_confirm_message,
                pageTitle.ifBlank { domain },
            ),
    )
}

/**
 * Displays the reader confirm dialog confirm button.
 */
@Composable
private fun ReaderConfirmDialogConfirmButton(colors: NoxColors, onConfirm: () -> Unit) {
    Button(
        onClick = onConfirm,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.height(44.dp).testTag("reader_confirm_open_button"),
    ) {
        Text(stringResource(R.string.reader_confirm_action))
    }
}

/**
 * Displays the reader confirm dialog dismiss button.
 */
@Composable
private fun ReaderConfirmDialogDismissButton(colors: NoxColors, onDismiss: () -> Unit) {
    TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(44.dp).testTag("reader_confirm_cancel_button"),
    ) {
        Text(stringResource(R.string.action_cancel), color = colors.muted)
    }
}
