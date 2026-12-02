package com.garrietta.haven.ui.home

import com.garrietta.haven.data.HaEntity
import com.garrietta.haven.data.parseDashboardLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCamerasTest {
    private fun e(id: String, state: String = "idle") = HaEntity(id, state, emptyMap())

    @Test
    fun homeTakesItsOwnCamerasThenSecuritysOnceEach() {
        val layout = parseDashboardLayout(
            """{"views": [
              {"path": "home", "type": "sections", "sections": [
                {"type": "grid", "cards": [{"type": "custom:retro-hero-card"}]},
                {"type": "grid", "cards": [{"type": "custom:retro-label-card", "title": "Front"},
                  {"type": "picture-entity", "entity": "camera.door"}, {"type": "tile", "entity": "lock.side"}]}
              ]},
              {"path": "security", "type": "sections", "sections": [
                {"type": "grid", "cards": [{"type": "picture-entity", "entity": "camera.garage"},
                  {"type": "picture-entity", "entity": "camera.door"}, {"type": "picture-entity", "entity": "camera.gone"}]}
              ]}
            ]}""",
        )!!
        val states = listOf(e("camera.door"), e("camera.garage"), e("camera.gone", "unavailable"), e("lock.side", "locked")).associateBy { it.entityId }
        assertEquals(listOf("camera.door", "camera.garage"), homeCameras(layout.page("home")!!, layout, states))
    }

    @Test
    fun theAccordionIsTallOnAPhoneAndWideUnfolded() {
        val (item, height) = cameraAccordionSize(384f)
        assertEquals(true, height > item)
        val (wideItem, wideHeight) = cameraAccordionSize(884f)
        assertEquals(true, wideItem > wideHeight)
    }
}
