package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bottom-nav pill geometry copied from the regular version
 * (zixgram-regular): logical dp coordinates from the start edge,
 * shared by Modifier.offset(x) and the tab Row, so direction can
 * never disagree between pill and tabs in RTL or LTR.
 */
class ZixNavGeometryTest {

    // Bar inner width 400dp, 4 tabs -> tabWidth 100dp.
    private fun restingOffset(index: Int): Float =
        ZixNavGeometry.pillOffset(
            maxWidth = 400f,
            tabCount = 4,
            currentPos = index.toFloat(),
            pillWidth = ZixNavGeometry.pillWidth(100f, 0f)
        )

    @Test fun pillRestsExactlyUnderEachTab() {
        // Start edge -> end edge, in tab order. In Hebrew RTL the
        // start edge is the right side: chats (0) at the right,
        // profile (3) at the left, pill under the active tab.
        assertEquals(0f, restingOffset(0), 0.01f)
        assertEquals(100f, restingOffset(1), 0.01f)
        assertEquals(200f, restingOffset(2), 0.01f)
        assertEquals(300f, restingOffset(3), 0.01f)
    }

    @Test fun pillOffsetIncreasesWithIndex() {
        // Moving to a later tab always moves the pill further from
        // the start edge (leftwards on screen in RTL) — never back.
        var previous = -1f
        for (i in 0..3) {
            val offset = restingOffset(i)
            assertTrue(offset > previous)
            previous = offset
        }
    }

    @Test fun stretchedPillStaysInsideBar() {
        // Full stretch at the last tab: offset clamps so the pill
        // never leaves the bar.
        val stretchedWidth = ZixNavGeometry.pillWidth(100f, 0.36f)
        val offset = ZixNavGeometry.pillOffset(400f, 4, 3f, stretchedWidth)
        assertEquals(400f - stretchedWidth, offset, 0.01f)
        // And at the first tab it clamps to the start edge.
        assertEquals(0f, ZixNavGeometry.pillOffset(400f, 4, 0f, stretchedWidth), 0.01f)
    }

    @Test fun stretchGrowsWithTravelAndVelocityAndCaps() {
        assertEquals(
            0f,
            ZixNavGeometry.stretchRatio(2, 2f, 0f, reduceMotion = false),
            0.001f
        )
        assertTrue(ZixNavGeometry.stretchRatio(3, 0f, 0f, false) > 0f)
        assertTrue(ZixNavGeometry.stretchRatio(0, 0f, 4f, false) > 0f)
        // Caps: travel 1.5 * 0.24 = 0.36, velocity capped at 0.36.
        assertEquals(0.36f, ZixNavGeometry.stretchRatio(3, 0f, 100f, false), 0.001f)
        // Direction does not matter, only speed/distance.
        assertEquals(
            ZixNavGeometry.stretchRatio(0, 0f, 4f, false),
            ZixNavGeometry.stretchRatio(0, 0f, -4f, false),
            0.001f
        )
    }

    @Test fun reduceMotionDisablesStretch() {
        assertEquals(
            0f,
            ZixNavGeometry.stretchRatio(3, 0f, 100f, reduceMotion = true),
            0.001f
        )
    }
}
