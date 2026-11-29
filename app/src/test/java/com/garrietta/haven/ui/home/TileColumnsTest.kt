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
}
