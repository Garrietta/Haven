package com.garrietta.haven.ui.components

import com.garrietta.haven.Screen
import com.garrietta.haven.data.DashboardLayout
import com.garrietta.haven.data.LayoutPage
import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutBarTest {
    private val layout = DashboardLayout(
        listOf("home", "rooms", "climate", "security", "house", "automations").mapIndexed { i, p ->
            LayoutPage(p, p.replaceFirstChar { it.uppercase() }, emptyList(), icon = null, index = i)
        },
    )

    @Test
    fun theBarIsTheDashboardsViewsThenSettings() {
        val items = barItems(layout)
        assertEquals(
            listOf(Screen.Today, Screen.LayoutTab("rooms"), Screen.Climate, Screen.Security, Screen.LayoutTab("house"), Screen.LayoutTab("automations"), Screen.Settings),
            items.map { it.screen },
        )
        assertEquals("Rooms", items[1].label)
    }

    @Test
    fun withoutADashboardTheBarIsHavensOwn() {
        assertEquals(listOf(Screen.Today, Screen.Security, Screen.Climate, Screen.Settings), barItems(null).map { it.screen })
    }

    @Test
    fun aScreenKnowsItsView() {
        assertEquals("home", layoutPathOf(Screen.Today))
        assertEquals("house", layoutPathOf(Screen.LayoutTab("house")))
        assertEquals(null, layoutPathOf(Screen.Settings))
    }
}
