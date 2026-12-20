package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZixNavGeometryTest {
    @Test fun rtlChatsTabIsAtRight() {
        assertEquals(350f, ZixNavGeometry.tabCentreX(0f, 400f, 4, isRtl = true), 0.01f)
        assertEquals(50f, ZixNavGeometry.tabCentreX(3f, 400f, 4, isRtl = true), 0.01f)
    }
    @Test fun rtlDraggingLeftIncreasesIndexAndMovesLensLeft() {
        val right = ZixNavGeometry.indexForX(350f, 400f, 4, isRtl = true)
        val left = ZixNavGeometry.indexForX(150f, 400f, 4, isRtl = true)
        assertTrue(left > right)
        assertTrue(
            ZixNavGeometry.tabCentreX(left, 400f, 4, true) <
                ZixNavGeometry.tabCentreX(right, 400f, 4, true)
        )
    }
    @Test fun settleTargetPicksNearestTabAndClamps() {
        assertEquals(3, ZixNavGeometry.settleTarget(2.6f, 4))
        assertEquals(0, ZixNavGeometry.settleTarget(-0.4f, 4))
        assertEquals(3, ZixNavGeometry.settleTarget(3.4f, 4))
        assertEquals(1, ZixNavGeometry.settleTarget(1.2f, 4))
    }
    @Test fun afterSelectingProfilePillRestsUnderProfileInRtl() {
        // Tap on the leftmost tab (profile, index 3 in RTL): the
        // settled pill centre must be the leftmost centre, not chats.
        val raw = ZixNavGeometry.indexForX(50f, 400f, 4, isRtl = true)
        val target = ZixNavGeometry.settleTarget(raw, 4)
        assertEquals(3, target)
        assertEquals(50f, ZixNavGeometry.tabCentreX(target.toFloat(), 400f, 4, true), 0.01f)
    }
    @Test fun restingTargetIsDerivedFromActiveTabProfileLeftInRtl() {
        // No drag: the pill target IS the active tab (profile = 3),
        // whose centre is the leftmost in RTL — never chats (0).
        val target = ZixNavGeometry.displayTarget(activeIndex = 3, dragIndex = null)
        assertEquals(3f, target, 0.01f)
        assertEquals(50f, ZixNavGeometry.tabCentreX(target, 400f, 4, true), 0.01f)
        // While dragging, the finger wins; on release it is cleared
        // and the target falls back to the newly active tab.
        assertEquals(1.5f, ZixNavGeometry.displayTarget(3, 1.5f), 0.01f)
        assertEquals(0f, ZixNavGeometry.displayTarget(0, null), 0.01f)
    }
    @Test fun pillStretchGrowsWithVelocityAndCaps() {
        assertEquals(1f, ZixNavGeometry.stretchForVelocity(0f), 0.001f)
        assertTrue(ZixNavGeometry.stretchForVelocity(2f) > 1f)
        // Direction does not matter, only speed.
        assertEquals(
            ZixNavGeometry.stretchForVelocity(2f),
            ZixNavGeometry.stretchForVelocity(-2f), 0.001f
        )
        assertEquals(1.28f, ZixNavGeometry.stretchForVelocity(100f), 0.001f)
    }
    @Test fun pillSquashKeepsAreaAndRestsAtOne() {
        assertEquals(1f, ZixNavGeometry.squashForStretch(1f), 0.001f)
        val stretch = ZixNavGeometry.stretchForVelocity(3f)
        assertTrue(ZixNavGeometry.squashForStretch(stretch) < 1f)
        assertTrue(ZixNavGeometry.squashForStretch(stretch) > 0.8f)
    }
    @Test fun indexAndCentreRoundTrip() {
        for (rtl in listOf(true, false)) for (i in 0..3) {
            val x = ZixNavGeometry.tabCentreX(i.toFloat(), 400f, 4, rtl)
            assertEquals(i.toFloat(), ZixNavGeometry.indexForX(x, 400f, 4, rtl), 0.01f)
        }
    }
}
