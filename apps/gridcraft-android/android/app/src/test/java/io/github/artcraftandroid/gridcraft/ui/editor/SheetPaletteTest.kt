package io.github.artcraftandroid.gridcraft.ui.editor

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.*
import org.junit.Test

class SheetPaletteTest {
    @Test fun toggleReturnsToFollowingAppTheme() {
        for (dark in listOf(true, false)) {
            val override = nextSheetOverride(null, dark)
            assertEquals(!dark, override)
            assertNull(nextSheetOverride(override, dark))
            assertEquals(dark, nextSheetOverride(override, !dark))
        }
    }

    @Test fun lightSheetAlwaysKeepsWorkbookInk() {
        for (ink in listOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF123456.toInt())) {
            assertEquals(ink, sheetText(ink, null, false))
            assertEquals(ink, sheetText(ink, ink, false))
        }
    }

    @Test fun originalReadableColoursSurviveConditionalFormatting() {
        val red = 0xFF9C0006.toInt()
        val pink = 0xFFFFC7CE.toInt()
        assertEquals(red, sheetText(red, pink, true))
        val white = 0xFFFFFFFF.toInt()
        assertEquals(white, sheetText(white, 0xFF145036.toInt(), true))
    }

    @Test fun defaultTextAndHeadersAreReadableOnSlate() {
        val palette = SheetPalette.Dark
        assertEquals(palette.onCells.toArgb(), sheetText(0xFF000000.toInt(), null, true))
        assertTrue(contrastRatio(palette.onCells.toArgb(), palette.cells.toArgb()) >= 7.0)
        assertTrue(contrastRatio(palette.onHeader.toArgb(), palette.headerFill.toArgb()) >= 4.5)
        assertTrue(contrastRatio(palette.onHeaderSelected.toArgb(), palette.headerSelected.toArgb()) >= 4.5)
        assertTrue(contrastRatio(palette.sheetAccent.toArgb(), palette.cells.toArgb()) >= 3.0)
    }

    @Test fun lowContrastInkIsCorrectedAcrossTheFullGreyScale() {
        for (level in 0..255) {
            val fill = 0xFF000000.toInt() or (level * 0x010101)
            assertTrue(contrastRatio(sheetText(fill, fill, true), fill) >= 4.5)
        }
    }
}
