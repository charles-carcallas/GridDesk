package io.github.artcraftandroid.gridcraft.ui.editor

import kotlin.math.roundToInt

/** Positions are absolute sheet units. Frozen cells occupy no part of the scrolling window. */
internal data class GridAxis(val frozen: Double, val total: Double, val used: Double, val visible: Double) {
    val end = maxOf(frozen, total - visible.coerceAtLeast(0.0))
    fun clamp(position: Double) = position.coerceIn(frozen, end)

    fun reveal(position: Double, start: Double, finish: Double): Double = clamp(when {
        visible <= 0 || start < frozen -> position
        start < position || finish - start >= visible -> start
        finish > position + visible -> finish - visible
        else -> position
    })

    /** Moving one page keeps the selected row at the same screen offset where possible. */
    fun pageStart(position: Double, rowTop: Double, targetTop: Double): Double {
        val offset = (rowTop - position).coerceIn(0.0, visible.coerceAtLeast(0.0))
        return clamp(targetTop - offset)
    }

    // Use the populated area plus room to enter data. A million blank rows would make
    // a one-pixel drag skip thousands of rows. Manual panning extends this range.
    fun thumb(position: Double, track: Float, minimum: Float, reached: Double = position): GridThumb? {
        if (track <= minimum || visible <= 0 || end <= frozen) return null
        val limit = clamp(maxOf(used - visible * 0.65, frozen + 2 * visible, position, reached))
        val length = (track * visible / (limit - frozen + visible)).toFloat().coerceIn(minimum, track)
        return GridThumb(frozen, limit, clamp(position), track - length, length)
    }
}

internal data class GridThumb(
    val first: Double, val last: Double, val position: Double, val travel: Float, val length: Float,
) {
    val offset = (travel * ((position - first) / (last - first))).toFloat()
    // Capture the original grab point and range for the entire gesture.
    fun drag(delta: Float): Double = if (travel <= 0f) position
        else (position + delta.toDouble() / travel * (last - first)).coerceIn(first, last)
}

internal fun pinchPosition(position: Double, frozen: Double, previousCenter: Float, currentCenter: Float,
    oldUnit: Float, newUnit: Float): Double {
    if (previousCenter <= frozen * oldUnit) return position
    return (position + previousCenter / oldUnit - currentCenter / newUnit).coerceAtLeast(frozen)
}

internal fun stepZoom(value: Float, delta: Int): Float =
    ((value * 100).roundToInt() + delta).coerceIn(10, 400) / 100f

internal fun pageDelta(row: UInt, target: UInt, down: Boolean): Int {
    val delta = target.toInt() - row.toInt()
    return if (down) maxOf(1, delta) else minOf(-1, delta)
}

internal fun usedEnd(count: UInt, maximum: UInt) = count.coerceIn(1u, maximum.coerceAtLeast(1u)) - 1u
