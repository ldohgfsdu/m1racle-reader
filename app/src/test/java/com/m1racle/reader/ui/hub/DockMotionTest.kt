package com.m1racle.reader.ui.hub

import org.junit.Assert.*
import org.junit.Test

class DockMotionTest {
    @Test fun fourDestinationsHaveContiguousHitAreasOutsideTheImportButton() {
        assertEquals(4, HubDestination.entries.size)
        assertEquals(listOf("home", "library", "bookmarks", "settings"),
            (0..3).map { HubDestination.entries[dockSlotAt(it * 100f + 50f, 400f, false)].route })
        assertEquals(2, dockSlotAt(200f, 400f, false))
        assertEquals(3, dockSlotAt(300f, 400f, false))
    }
    @Test fun `upstream signed velocity deforms both directions and remains bounded`() {
        assertEquals(0f, dockLensStretch(0f), 0f)
        for (speed in listOf(.1f, 3f, 1000f)) {
            assertEquals(-dockLensStretch(speed), dockLensStretch(-speed), 0f)
            assertTrue(dockLensStretch(speed) in 0f..1f)
        }
        assertTrue(dockLensScaleX(dockLensStretch(20f)) > 1.15f)
        assertTrue(dockLensScaleY(dockLensStretch(20f)) < .95f)
    }
    @Test fun `shape settles at rest and allows bounded spring rebound`() {
        assertEquals(1f, dockLensScaleX(0f), 0f)
        assertEquals(1f, dockLensScaleY(0f), 0f)
        assertTrue(dockLensScaleX(-.2f) < 1f)
        assertTrue(dockLensScaleY(-.2f) > 1f)
        for (strain in listOf(-100f, -.2f, 0f, 1f, 100f)) {
            assertTrue(dockLensScaleX(strain) in (1f / 1.2f)..1.251f)
            assertTrue(dockLensScaleY(strain) in .8f..1.2f)
        }
    }
    @Test fun `soft selection stays within rail with bounded rebound`() {
        assertEquals(1f, dockLensPickupScale(0f), 0f)
        assertEquals(.90f, dockLensPickupScale(1f), .001f)
        assertEquals(43.2f, 48f * dockLensPickupScale(1f), .001f)
        assertTrue(dockLensPickupScale(-.2f) > 1f)
        assertEquals(dockLensPickupScale(1.3f), dockLensPickupScale(100f), 0f)
        assertEquals(dockLensPickupScale(-.3f), dockLensPickupScale(-100f), 0f)
    }
    @Test fun `upstream panel follow is directional bounded and returns to zero`() {
        assertEquals(0f, dockPanelOffset(0f, 400f, 4f), 0f)
        assertTrue(dockPanelOffset(120f, 400f, 4f) in 0f..4f)
        assertEquals(-dockPanelOffset(120f, 400f, 4f), dockPanelOffset(-120f, 400f, 4f), 0f)
        assertEquals(4f, dockPanelOffset(900f, 400f, 4f), 0f)
        assertEquals(0f, dockPanelOffset(90f, 0f, 4f), 0f)
    }
    @Test fun `physical pointer mapping mirrors in RTL and clamps the edges`() {
        for (slot in 0..3) {
            val x = slot * 100f + 50f
            assertEquals(slot, dockSlotAt(x, 400f, false))
            assertEquals(3 - slot, dockSlotAt(x, 400f, true))
        }
        assertEquals(0, dockSlotAt(-900f, 400f, false))
        assertEquals(3, dockSlotAt(900f, 400f, false))
        assertEquals(0, dockSlotAt(10f, 0f, false))
    }
}

