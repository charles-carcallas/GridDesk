package io.github.artcraftandroid.gridcraft.ui.editor

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

internal fun nextSheetOverride(override: Boolean?, themeDark: Boolean): Boolean? =
    (!(override ?: themeDark)).takeUnless { it == themeDark }

/** Display colours only. No changes to the engine's workbook, cell or chart models. */
internal class SheetPalette private constructor(val dark: Boolean) {
    private fun pick(day: Long, night: Long) = Color(if (dark) night else day)
    val cells = pick(0xFFFFFFFF, 0xFF171E28)
    val gridLine = pick(0xFFE1E1E1, 0xFF364353)
    val headerFill = pick(0xFFF3F3F3, 0xFF222D3C)
    val headerLine = pick(0xFFD4D4D4, 0xFF475769)
    val onHeader = pick(0xFF616161, 0xFFD2DBE7)
    val headerSelected = pick(0xFFD3EBDD, 0xFF164E39)
    val onHeaderSelected = pick(0xFF187A42, 0xFFAAFFD0)
    val filteredRow = pick(0xFF1F5FC9, 0xFF8EBEFF)
    val onCells = pick(0xFF242424, 0xFFF1F5FA)
    val sheetAccent = pick(0xFF1E8A4C, 0xFF53DE95)
    val selection = pick(0x261E8A4C, 0x3053DE95)
    val outlineBand = pick(0xFFFFFFFF, 0xFF202A36)
    val outlineButton = pick(0xFFD2D2D2, 0xFF354557)
    val outlineInk = onHeader

    companion object {
        val Light = SheetPalette(false)
        val Dark = SheetPalette(true)
    }
}

// Linear sRGB components are reused across every visible cell.
private val linear = DoubleArray(256) {
    val channel = it / 255.0
    if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}

private fun luminance(argb: Int) = 0.2126 * linear[argb ushr 16 and 255] +
    0.7152 * linear[argb ushr 8 and 255] + 0.0722 * linear[argb and 255]

internal fun contrastRatio(a: Int, b: Int): Double {
    val x = luminance(a) + 0.05
    val y = luminance(b) + 0.05
    return maxOf(x, y) / minOf(x, y)
}

/** Keep explicit and conditional fills intact. Retain the original ink whenever it reads well. */
internal fun sheetText(ink: Int, fill: Int?, dark: Boolean): Int {
    if (!dark) return ink
    val background = fill ?: 0xFF171E28.toInt()
    if (contrastRatio(ink, background) >= 4.5) return ink
    val light = 0xFFF1F5FA.toInt()
    val black = 0xFF000000.toInt()
    return when {
        contrastRatio(light, background) >= 4.5 -> light
        contrastRatio(black, background) >= 4.5 -> black
        else -> 0xFFFFFFFF.toInt()
    }
}
