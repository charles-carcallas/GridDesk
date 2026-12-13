package io.github.artcraftandroid.gridcraft.ui.editor

import io.github.artcraftandroid.gridcraft.core.CellRange
import io.github.artcraftandroid.gridcraft.core.SelectionStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabletEditorTest {
    @Test fun cellAndRangeNames() {
        assertEquals("A1", rangeAddress(CellRange(0u, 0u, 0u, 0u)))
        assertEquals("B5:C15", rangeAddress(CellRange(4u, 1u, 14u, 2u)))
        assertEquals("Z9:AA11", rangeAddress(CellRange(8u, 25u, 10u, 26u)))
        assertEquals("XFD1048576", rangeAddress(CellRange(1048575u, 16383u, 1048575u, 16383u)))
    }

    @Test fun statisticsPreserveFormattingAndDistinguishMinAndMax() {
        val stats = SelectionStats(4uL, 3uL, "18.00", "6.00", "10.00", "2.00")
        assertEquals(listOf("Count  4", "Sum  18.00", "Average  6.00", "Min  2.00", "Max  10.00"), selectionFigures(stats))
    }

    @Test fun noBogusTotalsForTextOrSingleCell() {
        assertTrue(selectionFigures(null).isEmpty())
        assertEquals(listOf("Count  2"), selectionFigures(SelectionStats(2uL, 0uL, "", "", "", "")))
    }

    @Test fun zoomStaysInGridLimits() {
        assertEquals(0.1f, stepZoom(0.15f, -10))
        assertEquals(4f, stepZoom(3.99f, 10))
        assertEquals(1f, stepZoom(stepZoom(1f, 10), -10))
        assertEquals(1.33f, stepZoom(1.229f, 10))
    }

    @Test fun badgeRequiresSavedDestinationAndNoPendingChanges() {
        assertEquals("Saved", workbookBadge(true, false, false, false))
        assertEquals("Draft", workbookBadge(true, false, true, false))
        assertEquals("Draft", workbookBadge(true, false, false, true))
        assertEquals("Draft", workbookBadge(false, false, false, false))
        assertEquals("Read-only", workbookBadge(false, true, false, false))
    }

    @Test fun ribbonUsesKnownCommandsAndPickers() {
        assertEquals(listOf("Home", "Insert", "Draw", "Formulas", "Data", "Review", "View"), PALETTE_TABS)
        val commands = listOf("Paste", "Cut", "Copy", "Bold", "Italic", "Underline", "Strikethrough", "Fill Color",
            "Font Color", "Align Left", "Center", "Align Right", "Wrap Text", "Merge & Center", "Decrease Decimal",
            "Increase Decimal", "Find", "Insert Table", "Insert Text Box", "Insert Comment", "Checkbox", "Calculate Now",
            "Sort Ascending", "Sort Descending", "Add or Remove Filters", "Clear All Filters", "Reapply All", "Show Detail",
            "Hide Detail", "Refresh", "Show Comments", "Convert All Notes", "Replace", "Show Formula Bar", "Show Gridlines",
            "Show Headings", "Toggle Sheet Right-to-Left Direction", "Zoom Out", "Zoom In")
        for (name in commands) assertTrue(name, name in ribbonCommands)
        val panels = listOf("borders", "fillColor", "fontColor", "numberFormat", "autoSum", "sortFilter", "cellStyles",
            "insertDelete", "cellSize", "clear", "pictures", "shapes", "insertChart", "recommendedCharts", "links",
            "addPen", "pen", "fn:Recent", "fn:Financial", "fn:Logical", "fn:Text", "fn:DateTime", "fn:Lookup",
            "fn:MathTrig", "fn:Statistical", "freeze")
        for (panel in panels) assertTrue(panel, panel in PANEL_TITLES)
    }
}
