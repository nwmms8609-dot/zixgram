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
    @Test fun indexAndCentreRoundTrip() {
        for (rtl in listOf(true, false)) for (i in 0..3) {
            val x = ZixNavGeometry.tabCentreX(i.toFloat(), 400f, 4, rtl)
            assertEquals(i.toFloat(), ZixNavGeometry.indexForX(x, 400f, 4, rtl), 0.01f)
        }
    }
}
