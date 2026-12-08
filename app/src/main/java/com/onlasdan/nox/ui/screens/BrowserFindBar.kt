package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextFieldDecorator
import androidx.compose.foundation.text.TextFieldLineLimits
import androidx.compose.foundation.text.TextFieldState
import androidx.compose.foundation.text.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/**
 * Modifier of the find bar surface: absorbs non-button taps.
 */
@Composable
internal fun Modifier.findBarSurfaceModifier(): Modifier =
    fillMaxWidth()
        .testTag("find_in_page_bar")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb non-button taps on find bar */ }

/**
 * Placeholder of the find bar text field, shown while the query is empty.
 */
@Composable
internal fun BrowserFindBarDecoration(query: String, content: @Composable () -> Unit) {
    val colors = LocalNoxColors.current
    if (query.isEmpty()) {
        Text(
            stringResource(R.string.find_in_page_hint),
            color = colors.muted,
            fontSize = 14.sp,
        )
    }
    content()
}

/**
 * Text field of the find bar.
 */
@Composable
internal fun RowScope.BrowserFindBarField(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    val textFieldState = rememberTextFieldState(initialText = scope.state.findQuery)
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.drop(1).collectLatest {
            scope.actions.onFindQueryChange(it)
        }
    }
    LaunchedEffect(scope.state.findQuery) {
        if (textFieldState.text.toString() != scope.state.findQuery) {
            textFieldState.setTextAndPlaceCursorAtEnd(scope.state.findQuery)
        }
    }
    BasicTextField(
        state = textFieldState,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = TextStyle(color = colors.ink, fontSize = 14.sp),
        cursorBrush = SolidColor(colors.accent),
        decorator = TextFieldDecorator { inner ->
            BrowserFindBarDecoration(textFieldState.text.toString(), inner)
        },
        modifier =
            Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
                .testTag("find_input"),
    )
}

/**
 * Match count of the find bar, shown while a query is typed.
 */
@Composable
internal fun BrowserFindBarMatchCount(scope: BrowserTopZoneScope) {
    val state = scope.state
    if (state.findQuery.isNotEmpty()) {
        val idxText =
            if (state.findMatchCount > 0) {
                " · ${state.findActiveIndex + 1}/$state.findMatchCount"
            } else {
                ""
            }
        Text(
            text = "$state.findMatchCount hasil$idxText",
            fontSize = 13.sp,
            color = LocalNoxColors.current.muted,
        )
    }
}

/**
 * Previous/next step button of the find bar.
 */
@Composable
internal fun BrowserFindBarStepButton(scope: BrowserTopZoneScope, forward: Boolean) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = { scope.actions.onFindStep(forward) },
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector =
                if (forward) {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft
                },
            contentDescription =
                if (forward) {
                    "Berikutnya"
                } else {
                    "Sebelumnya"
                },
            tint = colors.ink,
        )
    }
}

/**
 * Close button of the find bar: clears focus, hides the keyboard and closes
 * the bar.
 */
@Composable
internal fun BrowserFindBarCloseButton(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    IconButton(
        onClick = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            scope.actions.onCloseFind()
        },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("find_close_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Tutup cari",
            tint = colors.ink,
        )
    }
}

/**
 * Find in Page bar below the address row.
 */
@Composable
internal fun BrowserFindBar(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    if (scope.state.isFindOpen) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = Modifier.findBarSurfaceModifier(),
            shape = RoundedCornerShape(4.dp),
            color = colors.softSurface,
            border = BorderStroke(1.dp, colors.hairline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BrowserFindBarField(scope)
                BrowserFindBarMatchCount(scope)
                BrowserFindBarStepButton(scope, forward = false)
                BrowserFindBarStepButton(scope, forward = true)
                BrowserFindBarCloseButton(scope)
            }
        }
    }
}
