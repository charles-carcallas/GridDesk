package io.github.artcraftandroid.gridcraft.ui.editor

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class GridNavigationTest {
    private val axis = GridAxis(frozen = 60.0, total = 10000.0, used = 3000.0, visible = 400.0)

    @Test fun panAndRevealStayInsideTheScrollablePane() {
        assertEquals(60.0, axis.clamp(-1.0), 0.0)
        assertEquals(9600.0, axis.clamp(20000.0), 0.0)
        assertEquals(600.0, axis.reveal(600.0, 20.0, 40.0), 0.0)
        assertEquals(600.0, axis.reveal(600.0, 980.0, 1000.0), 0.0)
        assertEquals(620.0, axis.reveal(600.0, 1000.0, 1020.0), 0.0)
        assertEquals(580.0, axis.reveal(600.0, 580.0, 600.0), 0.0)
        assertEquals(800.0, axis.reveal(600.0, 800.0, 1600.0), 0.0)
    }

    @Test fun thumbGrabKeepsOffsetAndClampsBothEnds() {
        val thumb = requireNotNull(axis.thumb(460.0, 560f, 44f))
        assertEquals(460.0, thumb.drag(0f), 0.0)
        assertEquals(60.0, thumb.drag(-900f), 0.0)
        assertEquals(thumb.last, thumb.drag(900f), 0.0)
        assertEquals(60.0, thumb.drag(-thumb.offset), 0.001)
        assertEquals(thumb.last, thumb.drag(thumb.travel - thumb.offset), 0.001)
        assertEquals(560f, thumb.travel + thumb.length, 0.001f)
    }

    @Test fun shortSheetsAllowEntryAndManualPanningExtendsReach() {
        val blank = axis.copy(used = 0.0)
        val initial = requireNotNull(blank.thumb(60.0, 600f, 44f))
        assertEquals(860.0, initial.last, 0.0)
        assertEquals(0f, initial.offset, 0f)
        val extended = requireNotNull(blank.thumb(1500.0, 600f, 44f, reached = 3000.0))
        assertEquals(3000.0, extended.last, 0.0)
        assertTrue(extended.offset in 0f..extended.travel)
        assertEquals(44f, axis.copy(used = 10000.0).thumb(60.0, 300f, 44f)!!.length, 0f)
    }

    @Test fun noThumbOnEmptyTrackOrFullyFrozenPane() {
        assertNull(axis.thumb(60.0, 44f, 44f))
        assertNull(axis.copy(visible = 0.0).thumb(60.0, 300f, 44f))
        assertNull(axis.copy(visible = 10000.0).thumb(60.0, 300f, 44f))
        assertNull(axis.copy(frozen = 10000.0).thumb(60.0, 300f, 44f))
    }

    @Test fun thumbHitZonesRespectFrozenPanesAndAxis() {
        val right = GridTrack(true, 120f, 1000f, 600f, axis, 1f)
        val bottom = GridTrack(false, 120f, 600f, 1000f, axis, 1f)
        assertNotNull(right.hit(Offset(983f, 125f), 60.0))
        assertNull(right.hit(Offset(950f, 125f), 60.0))
        assertNull(right.hit(Offset(983f, 80f), 60.0))
        assertNotNull(bottom.hit(Offset(125f, 583f), 60.0))
        assertNull(bottom.hit(Offset(500f, 583f), 60.0))
    }

    @Test fun pinchKeepsTheSameCellUnderMovingFingers() {
        val after = pinchPosition(500.0, 60.0, 200f, 260f, 1f, 2f)
        assertEquals(700.0, after + 260.0 / 2, 0.0001)
        assertEquals(500.0, pinchPosition(after, 60.0, 260f, 200f, 2f, 1f), 0.0001)
        assertEquals(500.0, pinchPosition(500.0, 60.0, 20f, 40f, 1f, 2f), 0.0)
        assertEquals(60.0, pinchPosition(90.0, 60.0, 80f, 400f, 1f, 0.1f), 0.0)
    }

    @Test fun pageKeepsTheRowOffsetAndStopsAtBothSheetEdges() {
        assertEquals(800.0, axis.pageStart(400.0, 460.0, 860.0), 0.0)
        assertEquals(400.0, axis.pageStart(800.0, 860.0, 460.0), 0.0)
        assertEquals(60.0, axis.pageStart(100.0, 150.0, 0.0), 0.0)
        assertEquals(9600.0, axis.pageStart(9500.0, 9600.0, 9980.0), 0.0)
    }

    @Test fun pageMovementAndUsedBoundsRespectLimits() {
        assertEquals(-25, pageDelta(100u, 75u, false))
        assertEquals(12, pageDelta(4u, 16u, true))
        assertEquals(-1, pageDelta(5u, 5u, false))
        assertEquals(1, pageDelta(5u, 5u, true))
        assertEquals(0u, usedEnd(0u, 16384u))
        assertEquals(13u, usedEnd(14u, 1048576u))
        assertEquals(16383u, usedEnd(20000u, 16384u))
    }
}
