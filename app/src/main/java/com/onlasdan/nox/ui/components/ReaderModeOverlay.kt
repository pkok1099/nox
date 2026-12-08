package com.onlasdan.nox.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.LocalNoxColors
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
/**
 * Displays the reader mode overlay.
 */
public fun ReaderModeOverlay(
    readerContent: ReaderContent,
    settings: NoxSettings,
    isBookmarked: Boolean,
    onCloseReader: () -> Unit,
    onSelectReaderTheme: (ReaderTheme) -> Unit,
    onReaderTextSizeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    val rTheme = settings.readerTheme
    val bg = Color(rTheme.bgHex)
    val fg = Color(rTheme.fgHex)
    val muted = Color(rTheme.mutedHex)
    val isDarkReader = rTheme == ReaderTheme.GELAP || rTheme == ReaderTheme.ARANG
    val cardSurface =
        if (isDarkReader) {
            NoxPalette.NightElevated
        } else {
            fg.copy(alpha = 0.05f)
        }
    val articleFont =
        if (settings.readerUseSerif) {
            FontFamily.Serif
        } else {
            FontFamily.SansSerif
        }

    val scrollState = rememberScrollState()
    val readingProgress by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) {
                0f
            } else {
                (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    var appearanceOpen by remember { mutableStateOf(false) }
    var readerAcceptsInput by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        readerAcceptsInput = false
        delay(READER_INPUT_DELAY_MS)
        readerAcceptsInput = true
    }

    BackHandler(enabled = appearanceOpen) {
        appearanceOpen = false
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bg)
                .testTag("reader_mode_overlay")
                .then(
                    if (!readerAcceptsInput) {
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
                    },
                ).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (appearanceOpen) {
                        appearanceOpen = false
                    }
                }.statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal, distraction-free top bar
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onCloseReader,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("reader_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.reader_exit),
                        tint = fg,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reader_mode_badge),
                        color = fg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = readerContent.siteName.ifBlank { readerContent.byline },
                        color = muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { ext.actions.onStartReadAloud() },
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("reader_read_aloud_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = stringResource(R.string.reader_read_aloud),
                        tint = fg,
                    )
                }
                IconButton(
                    onClick = { ext.actions.onToggleActiveBookmark() },
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("reader_bookmark_button"),
                ) {
                    Icon(
                        imageVector =
                            if (isBookmarked) {
                                Icons.Filled.Bookmark
                            } else {
                                Icons.Outlined.BookmarkBorder
                            },
                        contentDescription =
                            if (isBookmarked) {
                                "Hapus bookmark"
                            } else {
                                "Simpan bookmark"
                            },
                        tint =
                            if (isBookmarked) {
                                colors.accent
                            } else {
                                fg
                            },
                    )
                }
                Surface(
                    modifier =
                        Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .testTag("reader_appearance_button")
                            .clickable { appearanceOpen = !appearanceOpen },
                    shape = RoundedCornerShape(999.dp),
                    color =
                        if (appearanceOpen) {
                            colors.accentDeep
                        } else {
                            cardSurface
                        },
                    border =
                        BorderStroke(
                            1.dp,
                            if (appearanceOpen) {
                                colors.accent
                            } else {
                                muted.copy(alpha = 0.25f)
                            },
                        ),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Aa",
                            color =
                                if (appearanceOpen) {
                                    Color.White
                                } else {
                                    fg
                                },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = articleFont,
                        )
                    }
                }
            }

            // Reading progress bar
            LinearProgressIndicator(
                progress = { readingProgress },
                color = colors.accent,
                trackColor = muted.copy(alpha = 0.16f),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .testTag("reader_scroll_progress"),
            )

            // Scrollable editorial article canvas
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Article meta pills (domain, reading time, clutter removed)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (readerContent.isArticleExtracted && readerContent.wordCount > 0) {
                            ReaderInfoChip(
                                text =
                                    stringResource(
                                        R.string.reader_meta_stats,
                                        readerContent.estimatedReadMinutes,
                                        readerContent.wordCount,
                                    ),
                                bg = cardSurface,
                                fg = muted,
                                border = muted.copy(alpha = 0.22f),
                            )
                        }
                        if (readerContent.publishedTime.isNotBlank()) {
                            ReaderInfoChip(
                                text = readerContent.publishedTime,
                                bg = cardSurface,
                                fg = muted,
                                border = muted.copy(alpha = 0.22f),
                            )
                        }
                        if (readerContent.strippedClutterCount > 0) {
                            ReaderInfoChip(
                                text =
                                    stringResource(
                                        R.string.reader_clutter_removed,
                                        readerContent.strippedClutterCount,
                                    ),
                                bg =
                                    colors.accent.copy(
                                        alpha =
                                            if (isDarkReader) {
                                                ACCENT_BG_ALPHA_DARK
                                            } else {
                                                ACCENT_BG_ALPHA_LIGHT
                                            },
                                    ),
                                fg =
                                    if (isDarkReader) {
                                        colors.accentTextOnDark
                                    } else {
                                        colors.accentLabel
                                    },
                                border = colors.accent.copy(alpha = 0.30f),
                                leadingIcon = Icons.Outlined.AutoFixHigh,
                            )
                        }
                    }

                    // Title & byline
                    Text(
                        text = readerContent.title,
                        fontSize = (settings.readerTextSizeSp + TITLE_FONT_SIZE_DELTA_SP).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (settings.readerTextSizeSp + TITLE_LINE_HEIGHT_DELTA_SP).sp,
                        letterSpacing = (TITLE_LETTER_SPACING_SP).sp,
                        fontFamily = articleFont,
                        color = fg,
                        modifier = Modifier.testTag("reader_article_title"),
                    )

                    if (readerContent.byline.isNotBlank()) {
                        Text(
                            text = readerContent.byline,
                            fontSize =
                                (settings.readerTextSizeSp - SUBTITLE_FONT_SIZE_DELTA_SP)
                                    .coerceAtLeast(
                                        MIN_FONT_SIZE_SP,
                                    ).sp,
                            fontWeight = FontWeight.Medium,
                            color = muted,
                            fontFamily = FontFamily.SansSerif,
                        )
                    }

                    HorizontalDivider(color = muted.copy(alpha = 0.22f))

                    // Selectable clean article blocks
                    SelectionContainer {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            val baseSize = settings.readerTextSizeSp
                            readerContent.blocks.forEach { block ->
                                when (block.type) {
                                    ReaderBlockType.HEADING -> {
                                        Text(
                                            text = block.text,
                                            fontSize = (baseSize + HEADING_FONT_SIZE_DELTA_SP).sp,
                                            lineHeight = (baseSize + HEADING_LINE_HEIGHT_DELTA_SP).sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = articleFont,
                                            color = fg,
                                            modifier = Modifier.padding(top = 8.dp),
                                        )
                                    }

                                    ReaderBlockType.SUBHEADING -> {
                                        Text(
                                            text = block.text,
                                            fontSize = (baseSize + SUBHEADING_FONT_SIZE_DELTA_SP).sp,
                                            lineHeight = (baseSize + SUBHEADING_LINE_HEIGHT_DELTA_SP).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = articleFont,
                                            color = fg,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    }

                                    ReaderBlockType.QUOTE -> {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Min)
                                                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                                    .background(cardSurface),
                                        ) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .width(3.5.dp)
                                                        .fillMaxHeight()
                                                        .background(colors.accent),
                                            )
                                            Text(
                                                text = block.text,
                                                fontSize = baseSize.sp,
                                                lineHeight = (baseSize * QUOTE_LINE_HEIGHT_FACTOR).sp,
                                                fontStyle = FontStyle.Italic,
                                                fontFamily = articleFont,
                                                color = fg.copy(alpha = 0.92f),
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            )
                                        }
                                    }

                                    ReaderBlockType.LIST_ITEM -> {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Text(
                                                text = "•",
                                                fontSize = baseSize.sp,
                                                lineHeight = (baseSize * LIST_LINE_HEIGHT_FACTOR).sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.accent,
                                            )
                                            Text(
                                                text = block.text,
                                                fontSize = baseSize.sp,
                                                lineHeight = (baseSize * LIST_LINE_HEIGHT_FACTOR).sp,
                                                fontFamily = articleFont,
                                                color = fg,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    ReaderBlockType.CODE -> {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(4.dp),
                                            color = cardSurface,
                                            border = BorderStroke(1.dp, muted.copy(alpha = 0.2f)),
                                        ) {
                                            Text(
                                                text = block.text,
                                                fontSize =
                                                    (baseSize - CODE_FONT_SIZE_DELTA_SP)
                                                        .coerceAtLeast(
                                                            MIN_FONT_SIZE_SP,
                                                        ).sp,
                                                lineHeight =
                                                    (
                                                        (baseSize - CODE_FONT_SIZE_DELTA_SP).coerceAtLeast(
                                                            MIN_FONT_SIZE_SP,
                                                        ) *
                                                            CODE_LINE_HEIGHT_FACTOR
                                                    ).sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = fg,
                                                modifier = Modifier.padding(16.dp),
                                            )
                                        }
                                    }

                                    ReaderBlockType.PARAGRAPH -> {
                                        Text(
                                            text = block.text,
                                            fontSize = baseSize.sp,
                                            lineHeight = (baseSize * PARAGRAPH_LINE_HEIGHT_FACTOR).sp,
                                            fontFamily = articleFont,
                                            color = fg,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = muted.copy(alpha = 0.2f))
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
                            color = muted,
                            textAlign = TextAlign.Center,
                        )
                        OutlinedButton(
                            onClick = onCloseReader,
                            border = BorderStroke(1.dp, muted.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier =
                                Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_back_to_web_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.reader_back_to_page),
                                color = fg,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Inline Appearance & Typography Popover
        AnimatedVisibility(
            visible = appearanceOpen,
            enter = fadeIn() + slideInVertically { -it / SLIDE_DIVISOR },
            exit = fadeOut() + slideOutVertically { -it / SLIDE_DIVISOR },
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp, start = 16.dp, end = 16.dp),
        ) {
            val panelBg =
                if (isDarkReader) {
                    NoxPalette.NightSurface
                } else {
                    NoxPalette.Paper
                }
            val panelFg =
                if (isDarkReader) {
                    NoxPalette.NightInk
                } else {
                    NoxPalette.Ink
                }
            val panelMuted =
                if (isDarkReader) {
                    NoxPalette.NightMuted
                } else {
                    NoxPalette.MutedLight
                }

            Surface(
                modifier =
                    Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxWidth()
                        .testTag("reader_appearance_panel")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* absorb panel taps */ },
                shape = RoundedCornerShape(4.dp),
                color = panelBg,
                border = BorderStroke(1.dp, panelMuted.copy(alpha = 0.25f)),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reader_appearance_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = panelFg,
                    )

                    // 5 Reader Themes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReaderTheme.entries.forEach { theme ->
                            val selected = settings.readerTheme == theme
                            Column(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("reader_overlay_theme_${theme.name.lowercase()}")
                                        .clickable { onSelectReaderTheme(theme) }
                                        .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                                width =
                                                    if (selected) {
                                                        2.5.dp
                                                    } else {
                                                        1.dp
                                                    },
                                                color =
                                                    if (selected) {
                                                        colors.accent
                                                    } else {
                                                        panelMuted.copy(alpha = 0.4f)
                                                    },
                                            ),
                                    ) {}
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = theme.displayName,
                                            tint = colors.accent,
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
                                            colors.accentLabel
                                        } else {
                                            panelMuted
                                        },
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Font family toggle (Sans vs Serif)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReaderFontChoicePill(
                            label = "Sans",
                            fontFamily = FontFamily.SansSerif,
                            selected = !settings.readerUseSerif,
                            onClick = {
                                if (settings.readerUseSerif) {
                                    ext.actions.onToggleReaderSerif()
                                }
                            },
                            panelFg = panelFg,
                            panelMuted = panelMuted,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag("reader_font_sans"),
                        )
                        ReaderFontChoicePill(
                            label = "Serif",
                            fontFamily = FontFamily.Serif,
                            selected = settings.readerUseSerif,
                            onClick = {
                                if (!settings.readerUseSerif) {
                                    ext.actions.onToggleReaderSerif()
                                }
                            },
                            panelFg = panelFg,
                            panelMuted = panelMuted,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag("reader_font_serif"),
                        )
                    }

                    // Text Size Controls
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.reader_text_size_label),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = panelFg,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onReaderTextSizeChange(
                                            (settings.readerTextSizeSp - 1).coerceAtLeast(MIN_READER_TEXT_SIZE_SP),
                                        )
                                    },
                                    enabled = settings.readerTextSizeSp > MIN_READER_TEXT_SIZE_SP,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, panelMuted.copy(alpha = 0.35f)),
                                    modifier =
                                        Modifier
                                            .height(44.dp)
                                            .testTag("reader_text_smaller"),
                                ) {
                                    Text("A-", color = panelFg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "${settings.readerTextSizeSp}sp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = panelFg,
                                )
                                OutlinedButton(
                                    onClick = {
                                        onReaderTextSizeChange(
                                            (settings.readerTextSizeSp + 1).coerceAtMost(MAX_READER_TEXT_SIZE_SP),
                                        )
                                    },
                                    enabled = settings.readerTextSizeSp < MAX_READER_TEXT_SIZE_SP,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, panelMuted.copy(alpha = 0.35f)),
                                    modifier =
                                        Modifier
                                            .height(44.dp)
                                            .testTag("reader_text_larger"),
                                ) {
                                    Text("A+", color = panelFg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Slider(
                            value = settings.readerTextSizeSp.toFloat(),
                            onValueChange = { onReaderTextSizeChange(it.roundToInt()) },
                            valueRange = MIN_READER_TEXT_SIZE_SP.toFloat()..MAX_READER_TEXT_SIZE_SP.toFloat(),
                            steps = 11,
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = colors.accent,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = panelMuted.copy(alpha = 0.25f),
                                ),
                        )
                    }

                    HorizontalDivider(color = panelMuted.copy(alpha = 0.2f))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .testTag("reader_open_settings_button")
                                .clickable {
                                    appearanceOpen = false
                                    ext.actions.onOpenReaderSettings()
                                }.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = colors.accentLabel,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.reader_advanced_settings),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentLabel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderInfoChip(
    text: String,
    bg: Color,
    fg: Color,
    border: Color,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReaderFontChoicePill(
    label: String,
    fontFamily: FontFamily,
    selected: Boolean,
    onClick: () -> Unit,
    panelFg: Color,
    panelMuted: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onClick),
        shape = RoundedCornerShape(4.dp),
        color =
            if (selected) {
                colors.accentDeep
            } else {
                panelMuted.copy(alpha = 0.12f)
            },
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (selected) {
                        colors.accent
                    } else {
                        panelMuted.copy(alpha = 0.25f)
                    },
            ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = fontFamily,
                fontSize = 14.sp,
                fontWeight =
                    if (selected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    },
                color =
                    if (selected) {
                        Color.White
                    } else {
                        panelFg
                    },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
/**
 * Displays the reader extraction loading overlay.
 * @param modifier the modifier.
 */
public fun ReaderExtractionLoadingOverlay(
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .testTag("reader_loading_overlay"),
        contentAlignment = Alignment.Center,
    ) {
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
                LoadingIndicator(
                    modifier = Modifier.size(24.dp),
                    color = colors.accent,
                )
                Text(
                    text = stringResource(R.string.reader_extracting_message),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
/**
 * Displays the reader confirm dialog.
 */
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
        icon = {
            Icon(
                imageVector = Icons.Outlined.Book,
                contentDescription = null,
                tint = colors.accentLabel,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.reader_confirm_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                text =
                    stringResource(
                        R.string.reader_confirm_message,
                        pageTitle.ifBlank { domain },
                    ),
            )
        },
        confirmButton = {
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
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(44.dp).testTag("reader_confirm_cancel_button"),
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.muted)
            }
        },
    )
}
