@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Go button of the address edit field: submits the address.
 */
@Composable
internal fun AddressEditGoButton(editState: AddressEditState) {
    Button(
        onClick = editState::finishAndSubmit,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = editState.colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(999.dp),
        modifier =
            Modifier
                .height(44.dp)
                .testTag("address_go_button"),
    ) {
        Text(stringResource(R.string.action_go), fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/**
 * Input row of the address edit overlay: search icon, text field, clear,
 * expand and Go buttons.
 */
@Composable
internal fun AddressEditInputRow(editState: AddressEditState, glassColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        AddressEditTextField(editState, glassColors)
        AddressEditClearButton(editState)
        AddressEditExpandButton(editState)
        AddressEditGoButton(editState)
    }
}

/**
 * Enter transition of the address edit dropdown: fade plus expand from the
 * top.
 */
internal fun addressEditDropdownEnterTransition(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Exit transition of the address edit dropdown: fade plus shrink towards
 * the top.
 */
internal fun addressEditDropdownExitTransition(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Dropdown of the address edit overlay: active page, recent searches and
 * suggestions.
 */
@Composable
internal fun AddressEditDropdown(
    editState: AddressEditState,
    glassColors: NoxColors,
    motionScheme: MotionScheme,
) {
    AnimatedVisibility(
        visible = editState.hasDropdownContent,
        enter = addressEditDropdownEnterTransition(motionScheme),
        exit = addressEditDropdownExitTransition(motionScheme),
    ) {
        AddressEditDropdownContent(editState, glassColors)
    }
}

/**
 * Content of the address edit dropdown: the active page, recent searches
 * and suggestions cards.
 */
@Composable
internal fun AddressEditDropdownContent(editState: AddressEditState, glassColors: NoxColors) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        if (editState.showActivePage) {
            AddressActivePageCard(editState, glassColors)
        }
        if (editState.recentSearches.isNotEmpty()) {
            AddressRecentSearchesCard(editState, glassColors)
        }
        if (editState.showSuggestionsCard) {
            AddressSuggestionsCard(editState, glassColors)
        }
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
