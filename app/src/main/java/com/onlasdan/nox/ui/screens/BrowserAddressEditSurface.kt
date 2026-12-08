@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.FrostedGlassBackdrop
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme

/**
 * Background color of the address edit container: transparent on a
 * transparent backdrop, glass otherwise.
 */
internal fun addressEditContainerColor(backdropStyle: String): Color =
    if (backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.Glass
    }

/**
 * Animated corner radius of the address edit container: small while the
 * dropdown is open, large otherwise.
 */
@Composable
internal fun rememberAddressMorphCornerRadius(hasDropdownContent: Boolean, motionScheme: MotionScheme): Dp {
    val morphCornerRadius by animateDpAsState(
        targetValue =
            if (hasDropdownContent) {
                8.dp
            } else {
                24.dp
            },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "address_morph_corner_radius",
    )
    return morphCornerRadius
}

/**
 * Modifier of the address edit surface: absorbs non-control taps inside the
 * address morph container.
 */
@Composable
internal fun addressEditSurfaceModifier(motionScheme: MotionScheme): Modifier =
    Modifier
        .fillMaxWidth()
        .imePadding()
        .animateContentSize(
            animationSpec = motionScheme.fastSpatialSpec(),
        ).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb non-control taps inside address morph container */ }

/**
 * Content of the address edit surface: frosted backdrop, input row and the
 * dropdown.
 */
@Composable
internal fun AddressEditSurfaceContent(
    editState: AddressEditState,
    motionScheme: MotionScheme,
    backdropStyle: String,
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
            Column(modifier = Modifier.fillMaxWidth()) {
                AddressEditInputRow(editState, glassColors)
                AddressEditDropdown(editState, glassColors, motionScheme)
            }
        }
    }
}

/**
 * Address edit overlay: the morphing address input with its suggestion
 * dropdown.
 */
@Composable
internal fun AddressEditOverlay(state: BrowserScreenState, actions: BrowserScreenActions) {
    val editState = rememberAddressEditState(state, actions)
    val motionScheme = MaterialTheme.motionScheme
    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
    val glassContainerColor = addressEditContainerColor(backdropStyle)
    val morphCornerRadius = rememberAddressMorphCornerRadius(editState.hasDropdownContent, motionScheme)
    Surface(
        modifier = addressEditSurfaceModifier(motionScheme),
        shape = RoundedCornerShape(morphCornerRadius),
        color = glassContainerColor,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        AddressEditSurfaceContent(editState, motionScheme, backdropStyle)
    }
}

/**
 * Keyboard actions of the address edit field: Go and Done both submit.
 */
internal fun addressEditKeyboardActions(editState: AddressEditState): KeyboardActions =
    KeyboardActions(
        onGo = { editState.finishAndSubmit() },
        onDone = { editState.finishAndSubmit() },
    )

/**
 * Placeholder of the address edit field, shown while the query is empty.
 */
@Composable
internal fun AddressEditTextFieldDecoration(editState: AddressEditState, inner: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (editState.textFieldValue.value.text
                .isEmpty()
        ) {
            Text(
                text = stringResource(R.string.search_hint),
                color = NoxPalette.NightMuted,
                fontSize = 15.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        inner()
    }
}

/**
 * Address input text field of the edit overlay.
 */
@Composable
internal fun RowScope.AddressEditTextField(editState: AddressEditState, glassColors: NoxColors) {
    BasicTextField(
        value = editState.textFieldValue.value,
        onValueChange = { updated ->
            editState.textFieldValue.value = updated
            editState.onUpdateInput(updated.text)
        },
        singleLine = true,
        maxLines = 1,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        cursorBrush = SolidColor(glassColors.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = addressEditKeyboardActions(editState),
        decorationBox = { inner -> AddressEditTextFieldDecoration(editState, inner) },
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
            contentDescription = "Hapus alamat",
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
            contentDescription = "Perluas URL",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}
