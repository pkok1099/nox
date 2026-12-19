@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.FrostedGlassBackdrop
import com.onlasdan.nox.ui.components.StagedSheetBody
import com.onlasdan.nox.ui.components.rememberSyncedTextFieldValueState
import com.onlasdan.nox.ui.motion.NoxMotion
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme

/**
 * Content of the address edit surface: frosted backdrop, input row and the
 * dropdown. Both are drawn from the first morph frame; the dropdown adds no
 * fade of its own because the surface above it already fades by morph progress
 * (see BrowserAddressEditOverlay), and two clocks on one opacity kept the rows
 * dimmer than the surface for the whole morph.
 */
@Composable
internal fun AddressEditSurfaceContent(
    editState: AddressEditState,
    motion: NoxMotion,
    backdropStyle: String,
    stageKey: Int,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (backdropStyle == "Blur" || backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
            FrostedGlassBackdrop(
                tintColor = NoxPalette.GlassFrostedSheet,
                blurRadius = 30.dp,
                noiseAlpha = 0.015f,
                preferFullViewport = true,
                modifier = Modifier.matchParentSize(),
            )
        }
        NoxPillGlassTheme {
            val glassColors = LocalNoxColors.current
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = motion.spatialFast()),
            ) {
                AddressEditInputRow(editState, glassColors)
                StagedSheetBody(key = stageKey, fade = false) {
                    AddressEditDropdown(editState, glassColors, motion)
                }
            }
        }
    }
}

/**
 * Placeholder of the address edit field, shown while the query is empty.
 */
@Composable
internal fun AddressEditTextFieldDecoration(text: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (text.isEmpty()) {
            Text(
                text = stringResource(R.string.search_hint),
                color = NoxPalette.NightMuted,
                fontSize = 15.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        content()
    }
}

/**
 * Address input text field of the edit overlay.
 */
@Composable
internal fun RowScope.AddressEditTextField(editState: AddressEditState, glassColors: NoxColors) {
    val textFieldState =
        rememberSyncedTextFieldValueState(value = editState.textFieldValue.value) { updated ->
            editState.textFieldValue.value = updated.also { editState.onUpdateInput(it.text) }
        }
    BasicTextField(
        state = textFieldState,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        cursorBrush = SolidColor(glassColors.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        onKeyboardAction = { _ -> editState.finishAndSubmit() },
        decorator =
            TextFieldDecorator { inner ->
                AddressEditTextFieldDecoration(textFieldState.text.toString(), inner)
            },
        modifier =
            Modifier
                .weight(1f)
                .focusRequester(editState.focusRequester)
                .padding(vertical = 8.dp)
                .testTag("address_edit_input"),
    )
}

/**
 * Clear button of the address edit field: clears the input and keeps focus.
 */
@Composable
internal fun AddressEditClearButton(editState: AddressEditState) {
    IconButton(
        onClick = {
            editState.onClear()
            editState.focusRequester.requestFocus()
        },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("address_clear_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.browser_address_clear),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Expand button of the address edit field: expands the full URL.
 */
@Composable
internal fun AddressEditExpandButton(editState: AddressEditState) {
    IconButton(
        onClick = editState.onExpand,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("address_expand_button"),
    ) {
        Icon(
            imageVector = Icons.Default.UnfoldMore,
            contentDescription = stringResource(R.string.browser_address_expand),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}
