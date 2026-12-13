package io.github.artcraftandroid.gridcraft.ui.editor

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import io.github.artcraftandroid.gridcraft.ui.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop

/** A track starts after the headers and frozen panes and stops short of the other thumb. */
internal class GridTrack(
    val vertical: Boolean, val start: Float, val edge: Float, extent: Float,
    private val axis: GridAxis, private val density: Float,
) {
    val length = extent - start - 16f * density
    private var reached = axis.frozen

    fun thumb(position: Double): GridThumb? {
        reached = maxOf(reached, position)
        return axis.thumb(position, length, 44f * density, reached)
    }

    fun along(point: Offset) = if (vertical) point.y else point.x

    fun hit(point: Offset, position: Double): GridThumb? {
        val cross = if (vertical) point.x else point.y
        if (edge - cross !in 0f..(28f * density)) return null
        val thumb = thumb(position) ?: return null
        if (along(point) !in start..(start + length)) return null
        val distance = along(point) - start - thumb.offset
        return thumb.takeIf { distance in (-6f * density)..(thumb.length + 6f * density) }
    }
}

/** The overlay has no pointer modifier. GridView arbitrates handles, taps and thumb drags. */
@Composable
internal fun GridScrollbars(vm: AppViewModel, vertical: GridTrack, horizontal: GridTrack,
    dragging: GridTrack?, palette: SheetPalette) {
    val density = LocalDensity.current.density
    var recent by remember { mutableStateOf(false) }
    var label by remember(dragging) { mutableStateOf("") }
    LaunchedEffect(vm) {
        snapshotFlow { vm.scrollX to vm.scrollY }.drop(1).collectLatest {
            recent = true
            delay(1200)
            recent = false
        }
    }
    LaunchedEffect(dragging) {
        if (dragging == null) return@LaunchedEffect
        // Resolve actual line boundaries, including hidden rows and non-standard column widths.
        snapshotFlow { vm.scrollX to vm.scrollY }.conflate().collect { (x, y) ->
            val cell = vm.positionAt(x, y) ?: return@collect
            label = if (dragging.vertical) "Row ${cell.row + 1u}" else "Col ${columnLetters(cell.col.toInt())}"
        }
    }
    val opacity by animateFloatAsState(if (recent || dragging != null) 0.95f else 0.55f, label = "Grid scrollbars")
    val text = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textSize = 13f * density
            textAlign = Paint.Align.CENTER
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        fun drawBar(track: GridTrack, position: Double) {
            val thumb = track.thumb(position) ?: return
            val active = dragging?.vertical == track.vertical
            val width = (if (active) 10f else 6f) * density
            val side = track.edge - width - 4f * density
            val start = track.start + thumb.offset
            val radius = CornerRadius(width / 2)
            fun pill(at: Float, length: Float, color: Color) {
                val origin = if (track.vertical) Offset(side, at) else Offset(at, side)
                val bounds = if (track.vertical) Size(width, length) else Size(length, width)
                drawRoundRect(color, origin, bounds, radius)
            }
            val idle = if (palette.dark) Color(0xFFC4D1DF) else Color(0xFF637488)
            pill(track.start, track.length, palette.onHeader.copy(alpha = if (active) 0.18f else 0.08f))
            pill(start, thumb.length, if (active) palette.sheetAccent else idle.copy(alpha = opacity))
            if (!active || label.isEmpty()) return
            val w = text.measureText(label) + 26f * density
            val h = 32f * density
            val middle = start + thumb.length / 2
            val x = (if (track.vertical) side - w - 12f * density else middle - w / 2)
                .coerceIn(0f, (size.width - w).coerceAtLeast(0f))
            val y = (if (track.vertical) middle - h / 2 else side - h - 12f * density)
                .coerceIn(0f, (size.height - h).coerceAtLeast(0f))
            drawRoundRect(Color(0xF0253542), Offset(x, y), Size(w, h), CornerRadius(h / 2))
            drawContext.canvas.nativeCanvas.drawText(label, x + w / 2, y + (h - text.ascent() - text.descent()) / 2, text)
        }
        drawBar(vertical, vm.scrollY)
        drawBar(horizontal, vm.scrollX)
    }
}
