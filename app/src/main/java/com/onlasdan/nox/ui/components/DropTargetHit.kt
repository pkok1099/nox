package com.onlasdan.nox.ui.components

import androidx.compose.ui.util.unpackFloat1
import androidx.compose.ui.util.unpackFloat2

/** A row hit by the dragged tab center. */
internal data class DropTargetHit(
    val id: Long,
    val top: Float,
    val bottom: Float,
)

/** Hit for one row when the dragged center falls inside its bounds. */
private fun dropTargetHitForRow(
    id: Long,
    packed: Long,
    centerY: Float,
): DropTargetHit? {
    val top = unpackFloat1(packed)
    val bottom = unpackFloat2(packed)
    return if (centerY in top..bottom) {
        DropTargetHit(id, top, bottom)
    } else {
        null
    }
}

/** Finds the first row whose bounds contain the dragged center. */
internal fun findDropTargetHit(
    centerY: Float,
    rowBounds: Map<Long, Long>,
    draggedId: Long,
): DropTargetHit? {
    for ((id, packed) in rowBounds) {
        if (id == draggedId) {
            continue
        }
        val hit = dropTargetHitForRow(id, packed, centerY)
        if (hit != null) {
            return hit
        }
    }
    return null
}
