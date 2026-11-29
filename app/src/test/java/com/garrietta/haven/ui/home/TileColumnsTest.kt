package com.garrietta.haven.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class TileColumnsTest {
    @Test
    fun aPhoneHasTwoAndWiderScreensMore() {
        assertEquals(2, tileColumns(384))   // the cover screen
        assertEquals(2, tileColumns(412))
        assertEquals(3, tileColumns(600))
        assertEquals(4, tileColumns(884))   // unfolded, upright
        assertEquals(4, tileColumns(1400))  // never more than four
    }

    @Test
    fun sectionsSitSideBySideOnceThereIsRoom() {
        assertEquals(1, layoutSectionColumns(384))
        assertEquals(2, layoutSectionColumns(884))
        assertEquals(3, layoutSectionColumns(1280))
    }
}
