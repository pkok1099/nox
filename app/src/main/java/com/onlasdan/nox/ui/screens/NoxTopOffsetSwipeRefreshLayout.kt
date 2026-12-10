package com.onlasdan.nox.ui.screens

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * Top-offset bounds synced into [NoxTopOffsetSwipeRefreshLayout]: the
 * requested minimum and maximum offsets and whether fullscreen. The
 * offset is pinned at the top (the maximum): it opens to the maximum
 * when the top zone is first measured so the address bar does not cover
 * the page at the start, and the finger drag is the only other path
 * that moves it. It deliberately never follows the toolbar, the page
 * scroll or recomposition: the toolbar may hide or show over the page,
 * the WebView stays put.
 */
internal data class TopOffsetBounds(
    val minOffsetPx: Float,
    val maxOffsetPx: Float,
    val fullScreen: Boolean,
)

/**
 * Fixed-size [SwipeRefreshLayout] that translates smoothly 1:1 with the user's finger for the top
 * floating address-bar clearance without ever resizing the [WebView] (preventing Chromium viewport
 * re-layout flicker and Compose-vs-RenderThread desync during slow scroll).
 */
internal class NoxTopOffsetSwipeRefreshLayout(context: android.content.Context) : SwipeRefreshLayout(context) {
    /**
     * The target web view of the nox top offset swipe refresh layout.
     */
    var targetWebView: android.webkit.WebView? = null

    /**
     * The min top offset px of the nox top offset swipe refresh layout.
     */
    var minTopOffsetPx: Float = 0f
        private set

    /**
     * The max top offset px of the nox top offset swipe refresh layout.
     */
    var maxTopOffsetPx: Float = 0f
        private set

    /**
     * The current top offset px of the nox top offset swipe refresh layout.
     */
    internal var currentTopOffsetPx: Float = 0f

    internal var isFullScreenMode = false
    internal val touchSlop =
        android.view.ViewConfiguration
            .get(context)
            .scaledTouchSlop
            .toFloat()
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawY = 0f
    internal var isDraggingTopOffset = false
    internal var isHorizontalGesture = false

    /**
     * Syncs the top-offset bounds from [bounds]: the safe minimum and
     * maximum and the fullscreen flag. The offset is pinned at the top
     * and never follows the toolbar: it only opens to the maximum when
     * the maximum itself grows (the top zone measured for the first
     * time, or the address edit field opening), and it is clamped when
     * the maximum shrinks. Otherwise the offset is left exactly where
     * the finger drag left it, so a scroll-driven toolbar show/hide can
     * no longer snap the WebView up and down against the drag. The drag
     * handlers remain the only path that moves the offset 1:1 with the
     * finger.
     */
    fun syncTopOffsetBounds(bounds: TopOffsetBounds) {
        val (safeMin, safeMax) =
            resolveSafeTopOffsetBounds(bounds.minOffsetPx, bounds.maxOffsetPx, bounds.fullScreen)
        val previousMaxOffsetPx = maxTopOffsetPx
        minTopOffsetPx = safeMin
        maxTopOffsetPx = safeMax
        isFullScreenMode = bounds.fullScreen
        if (resetTopOffsetForFullscreen(bounds.fullScreen)) {
            return
        }
        currentTopOffsetPx =
            if (safeMax > previousMaxOffsetPx) {
                safeMax
            } else {
                currentTopOffsetPx.coerceIn(safeMin, safeMax)
            }
        syncTranslationY()
    }

    /**
     * Records a touch down: the gesture start and a reset drag state.
     */
    private fun onTouchDown(ev: android.view.MotionEvent): Boolean {
        downRawX = ev.rawX
        downRawY = ev.rawY
        lastRawY = ev.rawY
        isDraggingTopOffset = false
        isHorizontalGesture = false
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Records a touch end or cancel: a reset drag state.
     */
    private fun onTouchEnd(ev: android.view.MotionEvent): Boolean {
        isDraggingTopOffset = false
        isHorizontalGesture = false
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Starts an offset drag: cancels the touch stream so the WebView stops
     * scrolling, then re-dispatches it as a fresh down on release.
     */
    private fun startTopOffsetDrag(ev: android.view.MotionEvent) {
        if (!isDraggingTopOffset) {
            isDraggingTopOffset = true
            val cancel =
                android.view.MotionEvent.obtain(ev).apply {
                    action = android.view.MotionEvent.ACTION_CANCEL
                }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
        }
    }

    /**
     * Ends an offset drag: re-dispatches a fresh down so the WebView resumes
     * the touch stream.
     */
    private fun restartTouchAfterDrag(ev: android.view.MotionEvent) {
        if (isDraggingTopOffset) {
            isDraggingTopOffset = false
            val down =
                android.view.MotionEvent.obtain(ev).apply {
                    action = android.view.MotionEvent.ACTION_DOWN
                }
            super.dispatchTouchEvent(down)
            down.recycle()
        }
    }

    /**
     * Consumes a scroll move through the top offset, starting or ending the
     * drag as needed. Returns whether the touch was consumed.
     */
    private fun consumeTopOffsetDrag(
        ev: android.view.MotionEvent,
        wv: android.webkit.WebView,
        dy: Float,
    ): Boolean {
        val totalDy = kotlin.math.abs(ev.rawY - downRawY)
        val consumed = handleTopOffsetMove(wv, dy, totalDy)
        if (consumed > 0f) {
            startTopOffsetDrag(ev)
            translationY = currentTopOffsetPx
            return true
        }
        restartTouchAfterDrag(ev)
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Handles a scroll move: latches horizontal gestures, otherwise routes
     * the move through the top offset.
     */
    private fun onTouchMove(ev: android.view.MotionEvent, wv: android.webkit.WebView): Boolean {
        val totalDx = kotlin.math.abs(ev.rawX - downRawX)
        val totalDy = kotlin.math.abs(ev.rawY - downRawY)
        if (updateHorizontalGestureState(totalDx, totalDy)) {
            return super.dispatchTouchEvent(ev)
        }
        val dy = ev.rawY - lastRawY
        lastRawY = ev.rawY
        return consumeTopOffsetDrag(ev, wv, dy)
    }

    /**
     * Dispatches a touch action to its handler.
     */
    private fun dispatchTouchAction(ev: android.view.MotionEvent, wv: android.webkit.WebView): Boolean =
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> onTouchDown(ev)
            android.view.MotionEvent.ACTION_MOVE -> onTouchMove(ev, wv)
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> onTouchEnd(ev)
            else -> super.dispatchTouchEvent(ev)
        }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        val wv = targetWebView
        if (isTouchPassthrough(ev, wv) || wv == null) {
            return super.dispatchTouchEvent(ev)
        }
        return dispatchTouchAction(ev, wv)
    }
}

/**
 * Resolves the safe top-offset bounds: zero minimum in fullscreen,
 * otherwise the requested minimum clamped at zero, with the maximum
 * clamped to at least the minimum.
 */
internal fun resolveSafeTopOffsetBounds(
    minOffsetPx: Float,
    maxOffsetPx: Float,
    fullScreen: Boolean,
): Pair<Float, Float> {
    val safeMin =
        if (fullScreen) {
            0f
        } else {
            minOffsetPx.coerceAtLeast(0f)
        }
    return safeMin to maxOffsetPx.coerceAtLeast(safeMin)
}

/**
 * Resets the top offset for fullscreen: offset and translation to zero.
 * Returns whether fullscreen was active.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.resetTopOffsetForFullscreen(fullScreen: Boolean): Boolean {
    if (fullScreen) {
        currentTopOffsetPx = 0f
        translationY = 0f
        return true
    }
    return false
}

/**
 * Syncs the translation with the current top offset.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.syncTranslationY() {
    if (translationY != currentTopOffsetPx) {
        translationY = currentTopOffsetPx
    }
}

/**
 * Reports whether a touch should pass through untouched: no offset to
 * drag in fullscreen, with a zero range, or without a WebView; a
 * multi-touch also passes through and cancels any offset drag.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.isTouchPassthrough(
    ev: android.view.MotionEvent,
    wv: android.webkit.WebView?,
): Boolean {
    val noOffsetToDrag = isFullScreenMode || maxTopOffsetPx <= 0f || wv == null
    if (noOffsetToDrag) {
        return true
    }
    val multiTouch = ev.pointerCount > 1
    if (multiTouch) {
        isDraggingTopOffset = false
    }
    return multiTouch
}

/**
 * Updates the horizontal-gesture latch from the total drag distance, and
 * reports whether the gesture is horizontal.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.updateHorizontalGestureState(totalDx: Float, totalDy: Float): Boolean {
    val isHorizontalSwipe = !isDraggingTopOffset && !isHorizontalGesture && totalDx > touchSlop && totalDx > totalDy
    if (isHorizontalSwipe) {
        isHorizontalGesture = true
    }
    return isHorizontalGesture
}

/**
 * Hides the top offset while scrolling up, taking at most the remaining
 * offset. Returns how much was consumed.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.hideTopOffsetTake(dy: Float): Float {
    val take = (-dy).coerceAtMost(currentTopOffsetPx - minTopOffsetPx)
    currentTopOffsetPx = (currentTopOffsetPx - take).coerceAtLeast(minTopOffsetPx)
    return take
}

/**
 * Pulls the top offset down while the page is at the top, taking at most
 * the remaining offset. Returns how much was consumed.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.pullDownTopOffsetTake(dy: Float): Float {
    val take = dy.coerceAtMost(maxTopOffsetPx - currentTopOffsetPx)
    currentTopOffsetPx = (currentTopOffsetPx + take).coerceAtMost(maxTopOffsetPx)
    return take
}

/**
 * Reports whether a downward move may pull the top offset down: the page
 * is at the top and offset remains.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.canPullDownTopOffset(wv: android.webkit.WebView, dy: Float): Boolean =
    dy > 0f &&
        wv.scrollY <= 0 &&
        !wv.canScrollVertically(-1) &&
        currentTopOffsetPx < maxTopOffsetPx

/**
 * Applies a scroll move to the top offset. Returns how much of the move
 * was consumed by the offset.
 */
internal fun NoxTopOffsetSwipeRefreshLayout.handleTopOffsetMove(
    wv: android.webkit.WebView,
    dy: Float,
    totalDy: Float,
): Float {
    val pastSlop = isDraggingTopOffset || totalDy > touchSlop
    if (!pastSlop) {
        return 0f
    }
    return if (dy < 0f && currentTopOffsetPx > minTopOffsetPx) {
        hideTopOffsetTake(dy)
    } else if (canPullDownTopOffset(wv, dy)) {
        pullDownTopOffsetTake(dy)
    } else {
        0f
    }
}
