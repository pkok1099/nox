@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.components.SHEET_CONTENT_ALPHA_GAIN
import com.onlasdan.nox.ui.components.morphProgressCornerRadius
import com.onlasdan.nox.ui.motion.noxMotion
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlin.math.roundToInt

/** Delay before the edit field takes focus, letting the morph spring run unopposed. */
private const val ADDRESS_MORPH_FOCUS_DELAY_MS = 60L

/** Collapsed height of the address morph container: the pill row height. */
private val ADDRESS_MORPH_COLLAPSED_HEIGHT_DP = 48.dp

/**
 * Dim background of the address morph: a full-screen dim whose alpha follows
 * the morph progress (Draw phase, no recomposition), mirroring the pill
 * scrim. Tapping it cancels the edit. It never intercepts touches while
 * closed: the clickable is only attached while editing, and the dim is
 * not composed at all while the morph is inactive (see
 * [BrowserScreenAddressMorph]). A disabled clickable must never be relied
 * on to let touches through.
 */
@Composable
private fun Modifier.addressMorphDimClickable(actions: BrowserScreenActions): Modifier {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            actions.onCancelEditAddress()
        },
    )
}

@Composable
internal fun AddressMorphDim(
    morphProgress: Animatable<Float, AnimationVector1D>,
    isEditing: Boolean,
    actions: BrowserScreenActions,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = morphProgress.value.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.18f))
                .then(
                    if (isEditing) {
                        Modifier.addressMorphDimClickable(actions)
                    } else {
                        Modifier
                    },
                ),
    )
}

/**
 * Layout modifier of the address morph container: exact height lerped by
 * morph progress, mirroring the pill dock's pillSurfaceLayoutModifier. The
 * child (collapsed row + edit content overlaid) is measured at its natural
 * height; the container grows from the 48dp pill to that height. Reads
 * progress in the Layout phase, never in composition.
 */
internal fun Modifier.addressMorphLayoutModifier(
    morphProgress: Animatable<Float, AnimationVector1D>,
    collapsedHeightPx: Int,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val openHeightPx = placeable.height
        val progress = morphProgress.value.coerceIn(0f, 1f)
        val heightPx =
            (collapsedHeightPx + ((openHeightPx - collapsedHeightPx) * progress).roundToInt())
                .coerceAtLeast(collapsedHeightPx)
        layout(placeable.width, heightPx) {
            placeable.placeRelative(0, 0)
        }
    }.clipToBounds()

/**
 * Corner radius of the address morph container, mirroring the pill dock:
 * the pill capsule radius when collapsed, the sheet radius when open.
 */
@Composable
private fun rememberAddressMorphCornerRadius(
    morphProgress: Animatable<Float, AnimationVector1D>,
): State<Dp> =
    remember(morphProgress) {
        derivedStateOf { morphProgressCornerRadius(morphProgress.value.coerceIn(0f, 1f)) }
    }

/**
 * Single morphing address container, mirroring the pill dock: ONE Surface
 * driven by morph progress. The pill really expands into the edit field —
 * no separate overlay, no fade/slide between two surfaces. The collapsed
 * row crossfades out as the edit content crossfades in, inside the same
 * growing container.
 */
@Composable
internal fun AddressMorphRow(
    scope: BrowserTopZoneScope,
    morphProgress: Animatable<Float, AnimationVector1D>,
) {
    val state = scope.state
    val activeTab = state.activeTab
    val hasPill = activeTab != null && !activeTab.isHomepage
    // On home there is no pill to morph from; the container only exists
    // while editing, growing from an empty 48dp surface into the edit field.
    if (!hasPill && !state.isEditingAddress) {
        return
    }
    val motion = noxMotion()
    val density = LocalDensity.current
    val collapsedHeightPx = with(density) { ADDRESS_MORPH_COLLAPSED_HEIGHT_DP.toPx() }.roundToInt()
    val cornerRadius by rememberAddressMorphCornerRadius(morphProgress)
    val isEditing = state.isEditingAddress
    // The edit content stays composed while the morph is active (open or
    // still animating closed), so the reverse morph keeps its content.
    // derivedStateOf only recomposes when this boolean flips, never per frame.
    val morphActive by remember(isEditing, morphProgress) {
        derivedStateOf { isEditing || morphProgress.value > 0.01f }
    }
    // Session key of the dropdown: increments on every edit open, and does NOT
    // reset when the edit closes (which would restart the dropdown mid
    // reverse-morph). The dropdown no longer fades itself - the surface above
    // it does - so this key now only marks a fresh edit session.
    var editSession by remember { mutableIntStateOf(0) }
    LaunchedEffect(isEditing) {
        if (isEditing) {
            editSession++
        }
    }
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .addressMorphLayoutModifier(morphProgress, collapsedHeightPx)
                .testTag("address_morph_container")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = isEditing,
                ) { /* absorb non-control taps while editing */ },
        shape = RoundedCornerShape(cornerRadius),
        color = topChromeColor(scope.chrome.backdropState),
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Collapsed row: always composed, crossfades out as the morph opens.
            // Its clickables are disabled while editing (topChromeEnabled).
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = 1f - morphProgress.value.coerceIn(0f, 1f) },
            ) {
                BrowserTopZoneAddressRow(scope)
            }
            // Edit content: only composed while the morph is active, crossfades in.
            if (morphActive) {
                val editState =
                    rememberAddressEditState(state, scope.actions, ADDRESS_MORPH_FOCUS_DELAY_MS)
                val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha =
                                    (morphProgress.value * SHEET_CONTENT_ALPHA_GAIN).coerceIn(0f, 1f)
                            },
                ) {
                    AddressEditSurfaceContent(editState, motion, backdropStyle, editSession)
                }
            }
        }
    }
}

/**
 * Address morph of [BrowserScreenTopZone]: the dim behind the morphing
 * address container. The container itself lives in the top zone column, so
 * it morphs in place where the pill sits.
 *
 * The dim is only composed while the morph is active (open, or still
 * animating closed): when closed it truly does not exist in the
 * composition — not just alpha 0 with a disabled clickable — so it can
 * never intercept touches meant for the page below. The boolean only
 * flips at the threshold, never per animation frame.
 */
@Composable
internal fun BrowserScreenAddressMorph(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    morphProgress: Animatable<Float, AnimationVector1D>,
) {
    val isEditing = state.isEditingAddress
    val morphActive by remember(isEditing, morphProgress) {
        derivedStateOf { isEditing || morphProgress.value > 0.01f }
    }
    if (!morphActive) {
        return
    }
    AddressMorphDim(
        morphProgress = morphProgress,
        isEditing = isEditing,
        actions = actions,
    )
}
