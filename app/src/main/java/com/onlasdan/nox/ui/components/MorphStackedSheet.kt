@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.motion.noxMotion
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Height of the top edge of the sheet below that stays visible behind a stacked sub-sheet.
 */
private const val STACK_REVEAL_DP = 16

/**
 * Corner radius of the top edges of a stacked sub-sheet.
 */
private const val STACK_CARD_CORNER_DP = 28

/**
 * Width of the border of a stacked sub-sheet card, in dp.
 */
private const val STACK_CARD_BORDER_DP = 1

/**
 * Scale of the sheet below a stacked sub-sheet, shrunk as one piece behind it.
 */
private const val STACK_BELOW_SCALE = 0.94f

/**
 * Dimming of the sheet below a stacked sub-sheet.
 */
private const val STACK_BELOW_DIM_ALPHA = 0.42f

/**
 * Horizontal origin of the scale of the sheet below a stacked sub-sheet.
 */
private const val STACK_BELOW_ORIGIN_X = 0.5f

/**
 * Vertical origin of the scale of the sheet below a stacked sub-sheet: it shrinks downwards,
 * so its top edge stays at the panel top, visible behind the sub-sheet card.
 */
private const val STACK_BELOW_ORIGIN_Y = 0f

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
 * Height the panel grows by while a sub-sheet is stacked, so the card inset
 * cancels the panel growth and the content keeps a constant measured height.
 */
internal val STACK_REVEAL_HEIGHT = STACK_REVEAL_DP.dp

/**
 * Sheet that stays below the displayed one, or null when the displayed sheet is not stacked on
 * another one.
 *
 * The rule is the same for every sheet: a sub-sheet stacks on the sheet it was opened from,
 * whatever that sheet is. A root destination never stacks - Menu -> Settings pushes Settings onto
 * the stack, but the user is moving between two top-level screens, so that step keeps the whole
 * panel. Keeping the rule independent of the parent is what makes the stack look the same for a
 * sub-menu of Settings and for a sheet opened from the Menu.
 */
internal fun morphStackedParentSheet(content: MorphPillLayoutContent): MorphSheet? {
    val parent = content.parentSheet ?: return null
    return when {
        content.displayedSheet == parent -> null
        content.displayedSheet.isRootDockTab -> null
        else -> parent
    }
}

/**
 * Stack fraction of the sub-menu area plus the sheet that stays below it. The fraction is one
 * animation for both directions: the sheet below and the card move out of the same value, so a
 * pop is the exact reverse of a push.
 *
 * The fraction runs on the spatial token of the pill panel height (the panel height is animated
 * with the same token), so the card's top edge and the panel's top edge move on one clock. Two
 * different clocks is what made the stack drift against the panel mid-step.
 */
@Composable
private fun rememberStackedState(parentSheet: MorphSheet?): Pair<State<Float>, MorphSheet?> {
    val shownParent = remember { mutableStateOf(parentSheet) }
    val target =
        if (parentSheet != null) {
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
    val retained = shownParent.value.takeIf { fraction > STACK_NONE + STACK_SETTLED_EPSILON }
    SideEffect { shownParent.value = parentSheet ?: retained }
    return stack to shownParent.value
}

/**
 * Content of the sub-menu area of the pill sheet: the content of the displayed sheet, plus, when
 * a sub-sheet is open, the sheet it was opened from shrunk as one piece behind it - the bottom
 * sheet behaves like a real stack instead of swapping the content of one surface. The sub-sheet
 * card slides up over the sheet below, which scales down and dims; its top edge stays visible
 * behind the card, and a pop reverses the whole movement.
 */
@Composable
internal fun MorphSubmenuContent(all: MorphPillBranchInput, submenuTransition: Transition<Pair<MorphSheet, Int>>) {
    val parentSheet = morphStackedParentSheet(all.content)
    val (stack, shownParent) = rememberStackedState(parentSheet = parentSheet)
    val motion = noxMotion()
    Box(modifier = Modifier.fillMaxSize()) {
        if (shownParent != null) {
            MorphStackedBelow(sheet = shownParent, all = all, stack = stack)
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
        if (stackedCardPaintsBody(backdropStyle)) {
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
 * Height, in the below sheet's own (unscaled) coordinate space, of the reveal strip that stays
 * visible above the card. The below sheet is scaled by [belowScale], so the screen reveal
 * [revealPx] has to be divided by that scale; it also shrinks with [fraction] while the stack
 * forms or unforms.
 */
internal fun stackedBelowVisibleHeightPx(
    revealPx: Float,
    fraction: Float,
    belowScale: Float,
): Float {
    val clampedFraction = fraction.coerceIn(STACK_NONE, STACK_FULL)
    return if (clampedFraction <= STACK_NONE || belowScale <= 0f) {
        0f
    } else {
        revealPx * clampedFraction / belowScale
    }
}

/**
 * Sheet below a stacked sub-sheet: the whole sheet, scaled down and dimmed with the stack
 * fraction, so it shrinks away behind the card on a push and grows back on a pop. It only draws
 * its reveal strip and never takes input; going back uses the affordances the sub-sheet itself
 * offers.
 */
@Composable
private fun MorphStackedBelow(
    sheet: MorphSheet,
    all: MorphPillBranchInput,
    stack: State<Float>,
) {
    val fraction = stack.value.coerceIn(STACK_NONE, STACK_FULL)
    if (fraction <= STACK_NONE) {
        return
    }
    val corner = STACK_CARD_CORNER_DP.dp * fraction
    val belowScale = STACK_FULL - fraction * (STACK_FULL - STACK_BELOW_SCALE)
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clearAndSetSemantics {}
                .graphicsLayer {
                    scaleX = belowScale
                    scaleY = belowScale
                    transformOrigin = TransformOrigin(STACK_BELOW_ORIGIN_X, STACK_BELOW_ORIGIN_Y)
                }.clip(RoundedCornerShape(topStart = corner, topEnd = corner))
                .drawWithContent {
                    // The card covers the rest of the panel: only the strip above its top edge
                    // may draw, or the below sheet would show through a Transparent/Blur card
                    // and ghost during push and pop.
                    clipRect(
                        right = size.width,
                        bottom =
                            stackedBelowVisibleHeightPx(
                                revealPx = STACK_REVEAL_HEIGHT.toPx(),
                                fraction = fraction,
                                belowScale = belowScale,
                            ),
                    ) {
                        drawContent()
                    }
                },
    ) {
        MorphStackedSheetContent(
            targetSheet = sheet,
            state = all.content.sheetContentState,
            actions = all.content.sheetContentActions,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .graphicsLayer { alpha = STACK_BELOW_DIM_ALPHA * fraction },
        )
        // Touch barrier of the below sheet. It is drawn below the card and never participates in
        // semantics, but it is the topmost child of this layer, so within the below layer it
        // swallows every touch that the card does not claim. Semantics alone does not stop the
        // hidden controls of the below sheet from receiving input.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
        )
    }
}

/**
 * Whether the stacked card paints its own opaque body on the given backdrop style. Only a Solid
 * backdrop needs it: Blur and Transparan keep the shared surface backdrop visible through the
 * card, and an opaque body would cover that backdrop (and the blur) inside the sub-sheet.
 */
internal fun stackedCardPaintsBody(backdropStyle: String): Boolean = backdropStyle == "Solid"

/**
 * Card of the sub-menu content: while a sub-sheet is stacked it leaves the top edge of the sheet
 * below visible and becomes its own surface with rounded top edges; the fraction drives the
 * inset, the shape, the border and the body colour, so it is a stack forming and unforming
 * rather than a snap.
 *
 * The card draws itself in the draw phase instead of being a Material Surface: a Surface rebuilds
 * its shadow, its shape outline and its border on every frame of the slide, which is what made
 * the first open and close of a sub-sheet feel heavy. The inset is still a layout value, but it
 * cancels the panel growth (panel = base + reveal, inset = reveal * fraction), so the content
 * keeps a constant measured height and no extra layer is created.
 */
@Composable
private fun MorphStackedCard(stack: State<Float>, content: @Composable () -> Unit) {
    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
    val surfaceColor = pillSurfaceColor()
    val paintsBody = stackedCardPaintsBody(backdropStyle)
    val fraction = stack.value.coerceIn(STACK_NONE, STACK_FULL)
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = STACK_REVEAL_HEIGHT * fraction)
                .drawWithContent {
                    drawStackedCard(
                        stack = fraction,
                        surfaceColor = surfaceColor,
                        paintsBody = paintsBody,
                    )
                },
    ) {
        content()
    }
}

/**
 * Draws the stacked card under and around its content: optional body, clipped content, border.
 */
private fun ContentDrawScope.drawStackedCard(
    stack: Float,
    surfaceColor: Color,
    paintsBody: Boolean,
) {
    if (stack <= STACK_NONE) {
        drawContent()
        return
    }
    val path = stackedSurfacePath(size = size, cornerPx = (STACK_CARD_CORNER_DP * stack).dp.toPx())
    if (paintsBody) {
        drawPath(path = path, color = surfaceColor.copy(alpha = surfaceColor.alpha * stack))
    }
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
