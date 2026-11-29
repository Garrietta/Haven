package com.garrietta.haven.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceCardsTest {
    @Test
    fun theGarageDoorIsUpWhileOpenOrOpening() {
        assertEquals(1f, garageOpenFraction("open"))
        assertEquals(1f, garageOpenFraction("opening"))
        assertEquals(0f, garageOpenFraction("closing"))
        assertEquals(0f, garageOpenFraction("closed"))
        assertEquals("open_cover", garageService("closed"))
        assertEquals("close_cover", garageService("open"))
    }

    @Test
    fun theVacuumGoesByTheLargerOfAreaAndTimeAgainstItsAverageRun() {
        // 41 runs, 11506.6 ft² and 26.38 h in all: about 26.1 m² and 38.6 min a run.
        val p = vacuumProgress(13.0, 600.0, 11506.6, true, 26.38, 41.0)
        assertEquals(0.5f, p, 0.02f)
        // held short of the end until the run is reported done
        assertEquals(0.94f, vacuumProgress(60.0, 6000.0, 11506.6, true, 26.38, 41.0), 0.001f)
        assertEquals(0f, vacuumProgress(10.0, 100.0, null, false, null, null))
    }
}
