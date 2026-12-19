package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the nox wordmark.
 * @param fontSize the font size.
 * @param modifier the modifier.
 */
@Composable
public fun NoxWordmark(modifier: Modifier = Modifier, fontSize: TextUnit = 52.sp) {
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
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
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
        if (content != null) {
            content()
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
            contentDescription = stringResource(R.string.browser_nav_back),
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
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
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
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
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
        if (content != null) {
            content()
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
internal fun HeaderCloseButton(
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
            contentDescription = stringResource(R.string.browser_close_panel),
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
