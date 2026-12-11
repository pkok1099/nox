@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.motion.noxMotion
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Height of the strip of the sheet that stays visible behind a stacked sub-sheet.
 */
private const val STACK_PEEK_DP = 92

/**
 * Corner radius of the top edges of a stacked sub-sheet.
 */
private const val STACK_CARD_CORNER_DP = 28

/**
 * Width of the border of a stacked sub-sheet card, in dp.
 */
private const val STACK_CARD_BORDER_DP = 1

/**
 * Scale of the sheet that stays behind a stacked sub-sheet.
 */
private const val STACK_PEEK_SCALE = 0.94f

/**
 * Dimming of the sheet that stays behind a stacked sub-sheet.
 */
private const val STACK_PEEK_DIM_ALPHA = 0.42f

/**
 * Horizontal and vertical origin of the scale of the strip behind a stacked sub-sheet.
 */
private const val STACK_PEEK_ORIGIN_X = 0.5f

/**
 * Vertical origin of the scale of the strip behind a stacked sub-sheet: it shrinks downwards.
 */
private const val STACK_PEEK_ORIGIN_Y = 0f

/**
 * Stack fraction: no sheet stacked, and a fully stacked sub-sheet.
 */
private const val STACK_NONE = 0f

/**
 * Stack fraction of a fully stacked sub-sheet.
 */
private const val STACK_FULL = 1f

/**
 * Distance below which the stack fraction counts as settled.
 */
private const val STACK_SETTLED_EPSILON = 0.001f

/**
 * Accessibility label of the tap that goes back to the sheet below a stacked sub-sheet.
 */
private const val STACK_PEEK_BACK_LABEL = "Kembali ke halaman sebelumnya"

/**
 * Height of the strip of the sheet below a stacked sub-sheet.
 */
internal val STACK_PEEK_HEIGHT = STACK_PEEK_DP.dp

/**
 * Sheet that stays behind the displayed one, or null when the displayed sheet is not stacked on
 * another one.
 *
 * The rule is the same for every sheet: a sub-sheet stacks on the sheet it was opened from,
 * whatever that sheet is. A root destination never stacks - Menu -> Settings pushes Settings onto
 * the stack, but the user is moving between two top-level screens, so that step keeps the whole
 * panel. Keeping the rule independent of the parent is what makes the strip look the same for a
 * sub-menu of Settings and for a sheet opened from the Menu.
 */
internal fun morphStackedPeekSheet(content: MorphPillLayoutContent): MorphSheet? {
    val parent = content.parentSheet ?: return null
    return when {
        content.displayedSheet == parent -> null
        content.displayedSheet.isRootDockTab -> null
        else -> parent
    }
}

/**
 * Stack fraction of the sub-menu area plus the sheet that stays behind it. The fraction is one
 * animation for both directions: the strip and the card grow out of the same value, so a pop is
 * the exact reverse of a push.
 *
 * The fraction runs on the spatial token of the pill panel height (the panel height is animated
 * with the same token), so the card's top edge and the panel's top edge move on one clock. Two
 * different clocks is what made the strip drift against the panel mid-step.
 */
@Composable
private fun rememberStackedPeekState(peekSheet: MorphSheet?): Pair<State<Float>, MorphSheet?> {
    val shownPeek = remember { mutableStateOf(peekSheet) }
    val target =
        if (peekSheet != null) {
            STACK_FULL
        } else {
            STACK_NONE
        }
    val stack =
        animateFloatAsState(
            targetValue = target,
            animationSpec = noxMotion().stackFraction(),
            label = "morph_stacked_sheet",
        )
    // Read in the body, not only inside SideEffect: a read inside an effect does not subscribe
    // this scope, and the settle cleanup below would then never run after a pop.
    val fraction = stack.value
    val retained = shownPeek.value.takeIf { fraction > STACK_NONE + STACK_SETTLED_EPSILON }
    SideEffect { shownPeek.value = peekSheet ?: retained }
    return stack to shownPeek.value
}

/**
 * Content of the sub-menu area of the pill sheet: the content of the displayed sheet, plus, when
 * a sub-sheet is open, the dimmed strip of the sheet it was opened from and a card that slides
 * up over that strip - the bottom sheet behaves like a real stack instead of swapping the
 * content of one surface.
 */
@Composable
internal fun MorphSubmenuContent(all: MorphPillBranchInput, submenuTransition: Transition<Pair<MorphSheet, Int>>) {
    val peekSheet = morphStackedPeekSheet(all.content)
    val (stack, shownPeek) = rememberStackedPeekState(peekSheet = peekSheet)
    val motion = noxMotion()
    Box(modifier = Modifier.fillMaxSize()) {
        if (shownPeek != null) {
            MorphStackedPeek(sheet = shownPeek, all = all, stack = stack)
        }
        MorphStackedCard(stack = stack) {
            submenuTransition.AnimatedContent(
                contentKey = { "${it.first.stackKey}_${it.second}" },
                transitionSpec = morphSubmenuTransitionSpec(motion),
                modifier = Modifier.fillMaxSize(),
            ) { (targetSheet, _) ->
                MorphStackedSheetContent(
                    targetSheet = targetSheet,
                    state = all.content.sheetContentState,
                    actions = all.content.sheetContentActions,
                )
            }
        }
    }
}

/**
 * One sheet of the submenu content. On a Solid backdrop the sheet paints its
 * own opaque backing: without it, the outgoing and incoming sheets draw on
 * top of each other during a transition with nothing opaque between them, so
 * the outgoing sheet ghosts transparently over the incoming one instead of
 * sliding away as an opaque card. Blur and Transparan keep their own
 * backdrop treatment and are left alone.
 */
@Composable
private fun MorphStackedSheetContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
    val modifier =
        if (backdropStyle == "Solid") {
            Modifier.fillMaxSize().background(pillSurfaceColor())
        } else {
            Modifier.fillMaxSize()
        }
    Box(modifier = modifier) {
        MorphSheetContent(
            targetSheet = targetSheet,
            state = state,
            actions = actions,
        )
    }
}

/**
 * Strip of the sheet below a stacked sub-sheet: it grows with the stack fraction and shrinks back
 * with it, so it appears and disappears together with the card.
 */
@Composable
private fun MorphStackedPeek(
    sheet: MorphSheet,
    all: MorphPillBranchInput,
    stack: State<Float>,
) {
    val fraction = stack.value.coerceIn(STACK_NONE, STACK_FULL)
    if (fraction <= STACK_NONE) {
        return
    }
    val corner = STACK_CARD_CORNER_DP.dp * fraction
    val stripModifier =
        Modifier
            .fillMaxWidth()
            .height(STACK_PEEK_HEIGHT * fraction)
            .clip(RoundedCornerShape(topStart = corner, topEnd = corner))
    Box(modifier = stripModifier) {
        MorphStackedPeekBody(sheet = sheet, all = all, stack = stack)
        MorphStackedPeekDim(stack = stack, onPop = all.callbacks.onPopMorph)
    }
}

/**
 * Content of the strip of the sheet below a stacked sub-sheet: its own top, shrunk with the stack
 * fraction so it grows and shrinks together with the card.
 */
@Composable
private fun MorphStackedPeekBody(
    sheet: MorphSheet,
    all: MorphPillBranchInput,
    stack: State<Float>,
) {
    val peekModifier =
        Modifier
            .fillMaxSize()
            .clearAndSetSemantics {}
            .graphicsLayer {
                val fraction = stack.value.coerceIn(STACK_NONE, STACK_FULL)
                val peekScale = STACK_PEEK_SCALE + (STACK_FULL - fraction) * (STACK_FULL - STACK_PEEK_SCALE)
                scaleX = peekScale
                scaleY = peekScale
                transformOrigin = TransformOrigin(STACK_PEEK_ORIGIN_X, STACK_PEEK_ORIGIN_Y)
            }
    Box(modifier = peekModifier) {
        MorphSheetContent(
            targetSheet = sheet,
            state = all.content.sheetContentState,
            actions = all.content.sheetContentActions,
        )
    }
}

/**
 * Dimming of the strip below a stacked sub-sheet. It also swallows taps and goes back to that
 * sheet, so the exposed parent behaves like a stacked sheet instead of a decorative strip. The
 * label is what TalkBack announces for it, since the strip body itself is hidden from a11y.
 */
@Composable
private fun MorphStackedPeekDim(stack: State<Float>, onPop: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .graphicsLayer { alpha = STACK_PEEK_DIM_ALPHA * stack.value.coerceIn(STACK_NONE, STACK_FULL) }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClickLabel = STACK_PEEK_BACK_LABEL,
                    onClick = onPop,
                ),
    )
}

/**
 * Card of the sub-menu content: while a sub-sheet is stacked it keeps the strip free at the top
 * and becomes its own surface with rounded top edges; the fraction drives the inset, the shape,
 * the border and the body colour, so it is a stack forming and unforming rather than a snap.
 *
 * The card draws itself in the draw phase instead of being a Material Surface: a Surface rebuilds
 * its shadow, its shape outline and its border on every frame of the slide, which is what made
 * the first open and close of a sub-sheet feel heavy. The inset is still a layout value, but it
 * cancels the panel growth (panel = base + peek, inset = peek * fraction), so the content keeps a
 * constant measured height and no extra layer is created.
 */
@Composable
private fun MorphStackedCard(stack: State<Float>, content: @Composable () -> Unit) {
    val surfaceColor = pillSurfaceColor()
    val fraction = stack.value.coerceIn(STACK_NONE, STACK_FULL)
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = STACK_PEEK_HEIGHT * fraction)
                .drawWithContent { drawStackedCard(stack = fraction, surfaceColor = surfaceColor) },
    ) {
        content()
    }
}

/**
 * Draws the stacked card under and around its content: body, clipped content, border.
 */
private fun ContentDrawScope.drawStackedCard(stack: Float, surfaceColor: Color) {
    if (stack <= STACK_NONE) {
        drawContent()
        return
    }
    val path = stackedSurfacePath(size = size, cornerPx = (STACK_CARD_CORNER_DP * stack).dp.toPx())
    drawPath(path = path, color = surfaceColor.copy(alpha = surfaceColor.alpha * stack))
    clipPath(path = path) { this@drawStackedCard.drawContent() }
    drawPath(
        path = path,
        color = NoxPalette.GlassBorder.copy(alpha = stack),
        style = Stroke(width = STACK_CARD_BORDER_DP.dp.toPx()),
    )
}

/**
 * Path of the card of the sub-menu content: top edges rounded only while it is stacked.
 */
private fun stackedSurfacePath(size: Size, cornerPx: Float): Path =
    Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(left = 0f, top = 0f, right = size.width, bottom = size.height),
                topLeft = CornerRadius(cornerPx),
                topRight = CornerRadius(cornerPx),
                bottomRight = CornerRadius.Zero,
                bottomLeft = CornerRadius.Zero,
            ),
        )
    }
