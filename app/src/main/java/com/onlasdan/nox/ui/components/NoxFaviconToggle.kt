package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.motion.NoxMotion
import com.onlasdan.nox.ui.motion.noxMotion
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the nox tab favicon.
 */
@Composable
public fun NoxTabFavicon(
    letter: String,
    modifier: Modifier = Modifier,
    favicon: Bitmap? = null,
    highlighted: Boolean = false,
    sizeDp: Int = DEFAULT_FAVICON_SIZE_DP,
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
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    sizeDp: Int = DEFAULT_FAVICON_SIZE_DP,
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
 *
 * When [onCheckedChange] is null the switch is rendered as a non-interactive
 * indicator without its own semantics or focus target, for use inside a row
 * that is already toggleable.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun NoxToggleSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
) {
    val motion = noxMotion()
    val trackColorState = switchTrackColor(checked = checked, colors = colors, motion = motion)
    val knobOffsetState = switchKnobOffset(checked = checked, motion = motion)

    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .switchToggleable(checked = checked, onCheckedChange = onCheckedChange),
        contentAlignment = Alignment.Center,
    ) {
        SwitchTrack(trackColorState = trackColorState, knobOffsetState = knobOffsetState)
    }
}

/**
 * Native switch semantics for an interactive toggle switch, or an unchanged modifier
 * when the switch is only an indicator for its parent row.
 */
@Composable
private fun Modifier.switchToggleable(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?): Modifier =
    if (onCheckedChange != null) {
        toggleable(
            value = checked,
            role = Role.Switch,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onValueChange = onCheckedChange,
        )
    } else {
        this
    }

/**
 * Makes a custom composable a native switch toggle target.
 */
internal fun Modifier.switchToggle(
    checked: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true,
): Modifier =
    toggleable(
        value = checked,
        enabled = enabled,
        role = Role.Switch,
        onValueChange = { onToggle() },
    )

/**
 * Animated track color of the toggle switch.
 */
@Composable
private fun switchTrackColor(
    checked: Boolean,
    colors: NoxColors,
    motion: NoxMotion,
): State<Color> =
    animateColorAsState(
        targetValue =
            if (checked) {
                colors.accent
            } else {
                colors.hairline
            },
        animationSpec = motion.effectsFast(),
        label = "switch_track",
    )

/**
 * Animated knob offset of the toggle switch.
 */
@Composable
private fun switchKnobOffset(checked: Boolean, motion: NoxMotion): State<Dp> =
    animateDpAsState(
        targetValue =
            if (checked) {
                21.dp
            } else {
                3.dp
            },
        animationSpec = motion.spatialFast(),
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
