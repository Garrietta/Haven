package com.garrietta.haven.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardLayoutTest {

    /** The shape of the household's Retro Home dashboard: chrome cards, labels, tiles, combined cards, a filter. */
    private val config = JSONObject(
        """
        {"views": [
          {"path": "home", "title": "Home", "type": "sections", "sections": [
            {"type": "grid", "cards": [
              {"type": "custom:retro-nav-card", "items": [{"name": "Home", "path": "/retro/home"}]},
              {"type": "custom:retro-hero-card", "weather": "weather.forecast_home",
               "readouts": [{"entity": "climate.thermostat"}], "chips": [{"entity": "cover.garage"}]}
            ]},
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Living Room", "count": {"entities": ["light.lamp"]}},
              {"type": "tile", "entity": "light.lamp", "name": "Lamp"},
              {"type": "custom:retro-combo-card", "cards": [
                {"type": "tile", "entity": "media_player.tv"},
                {"type": "tile", "entity": "select.tv_source"}
              ]}
            ]},
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Greenhouse"},
              {"type": "custom:retro-combo-card", "cards": [
                {"type": "tile", "entity": "sensor.gh_temp"},
                {"type": "tile", "entity": "sensor.gh_humidity"}
              ]},
              {"type": "tile", "entity": "switch.heater"}
            ]},
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Security"},
              {"type": "tile", "entity": "cover.garage"},
              {"type": "picture-entity", "entity": "camera.front_door"}
            ]}
          ]},
          {"path": "house", "title": "House", "type": "sections", "sections": [
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Updates"},
              {"type": "entity-filter", "entities": ["update.a", "update.b"], "state_filter": ["on"],
               "card": {"type": "entities"}}
            ]},
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Feedback"},
              {"type": "custom:retro-automations-card", "mode": "log"}
            ]}
          ]},
          {"path": "automations", "title": "Automations", "type": "sections", "sections": [
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Feedback"},
              {"type": "custom:retro-automations-card", "mode": "log"}
            ]},
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Garage"},
              {"type": "custom:retro-automations-card", "match": ["Garage"]}
            ]},
            {"type": "grid", "cards": [
              {"type": "custom:retro-label-card", "title": "Other"},
              {"type": "custom:retro-automations-card", "rest": true, "exclude": ["Garage"]}
            ]}
          ]},
          {"path": "garden", "title": "Garden", "type": "sections", "sections": [
            {"type": "grid", "cards": [{"type": "custom:retro-label-card", "title": "Beds"}, {"type": "tile", "entity": "switch.heater"}]}
          ]},
          {"title": "No path", "cards": [{"type": "tile", "entity": "light.x"}]}
        ]}
        """.trimIndent(),
    )

    private fun e(id: String, state: String = "on", vararg attrs: Pair<String, Any?>) = id to HaEntity(id, state, mapOf(*attrs))

    private val states = mapOf(
        e("light.lamp"), e("media_player.tv", "off"), e("select.tv_source", "PS5"),
        e("sensor.gh_temp", "71", "device_class" to "temperature", "unit_of_measurement" to "°F"),
        e("sensor.gh_humidity", "60", "device_class" to "humidity", "unit_of_measurement" to "%"),
        e("switch.heater", "off"), e("cover.garage", "closed", "device_class" to "garage"),
        e("camera.front_door", "idle"), e("update.a", "on"), e("update.b", "off"),
        e("automation.b", "on", "friendly_name" to "Garage · open at 10 PM"),
        e("automation.a", "off", "friendly_name" to "Garage · left open alert"),
        e("automation.c", "on", "friendly_name" to "Front Door Snapshot Update"),
    )

    @Test
    fun pagesAndSectionsFollowTheDashboard() {
        val layout = parseDashboardLayout(config)
        assertEquals(listOf("home", "house", "automations", "garden"), layout.pages.map { it.path })
        val home = layout.page(LAYOUT_HOME)!!
        // The nav + hero section carries no devices of its own and is left out.
        assertEquals(listOf("Living Room", "Greenhouse", "Security"), home.sections.map { it.title })
        assertEquals(listOf("light.lamp", "media_player.tv", "select.tv_source"), home.sections[0].entityIds)
    }

    @Test
    fun aSectionOfOnlyChromeIsLeftOut() {
        val house = parseDashboardLayout(config).page(LAYOUT_HOUSE)!!
        assertEquals(listOf("Updates"), house.sections.map { it.title })
    }

    @Test
    fun anEntityFilterShowsOnlyInItsStates() {
        val updates = parseDashboardLayout(config).page(LAYOUT_HOUSE)!!.sections.single()
        assertEquals(listOf("update.a"), updates.visibleIds(states))
    }

    @Test
    fun placesPutReadingsInTheHeadingAndLeaveCamerasOut() {
        val home = parseDashboardLayout(config).page(LAYOUT_HOME)!!
        val places = layoutPlaces(home, states)
        val greenhouse = places.first { it.name == "Greenhouse" }
        assertEquals(listOf("switch.heater"), greenhouse.entityIds)
        assertEquals(listOf("sensor.gh_temp", "sensor.gh_humidity"), greenhouse.readingIds)
        assertEquals(listOf("cover.garage"), places.first { it.name == "Security" }.entityIds)
        assertEquals(listOf("camera.front_door"), layoutCameras(home, states))
    }

    @Test
    fun missingDevicesAndHiddenTilesDrop() {
        val home = parseDashboardLayout(config).page(LAYOUT_HOME)!!
        val places = layoutPlaces(home, states - "select.tv_source", shownOnHome = { it.entityId != "light.lamp" })
        assertEquals(listOf("media_player.tv"), places.first { it.name == "Living Room" }.entityIds)
    }

    @Test
    fun aDraggedOrderIsKept() {
        val home = parseDashboardLayout(config).page(LAYOUT_HOME)!!
        val id = layoutPlaceId("home", "Living Room")
        val places = layoutPlaces(home, states, tileOrder = mapOf(id to listOf("select.tv_source", "light.lamp")))
        assertEquals(listOf("select.tv_source", "light.lamp", "media_player.tv"), places.first { it.id == id }.entityIds)
    }

    @Test
    fun readingsComeOnePerSection() {
        val home = parseDashboardLayout(config).page(LAYOUT_HOME)!!
        val readings = layoutReadings(home, states)
        assertEquals(1, readings.size)
        assertEquals("Greenhouse", readings[0].name)
        assertEquals("sensor.gh_temp", readings[0].temperature?.entityId)
        assertEquals("sensor.gh_humidity", readings[0].humidity?.entityId)
    }

    @Test
    fun wideTilesTakeARowOfTheirOwn() {
        val s = mapOf(e("light.a"), e("climate.t", "heat"), e("light.b"), e("light.c"))
        assertEquals(listOf(listOf("light.a"), listOf("climate.t"), listOf("light.b", "light.c")), tileRows(listOf("light.a", "climate.t", "light.b", "light.c"), s, 2))
    }

    @Test
    fun houseCardSaysWhatWantsALook() {
        val layout = parseDashboardLayout(config)
        val house = layoutStatusCards(layout, states).single { it.pagePath == LAYOUT_HOUSE }
        assertEquals("1 update", house.value)
        val low = layoutStatusCards(layout, states + e("sensor.batt", "12", "device_class" to "battery")).single { it.pagePath == LAYOUT_HOUSE }
        assertEquals("1 update", low.value) // the battery is not on the House page, so it does not count
        assertTrue(layoutStatusCards(null, states).isEmpty())
    }

    @Test
    fun automationsCardsListAutomationsByName() {
        val autos = parseDashboardLayout(config).page("automations")!!
        // The feedback log lists none, so its section is left out.
        assertEquals(listOf("Garage", "Other"), autos.sections.map { it.title })
        assertEquals(listOf("automation.a", "automation.b"), autos.sections[0].visibleIds(states))
        assertEquals(listOf("automation.c"), autos.sections[1].visibleIds(states))
    }

    @Test
    fun everyOtherPageGetsACard() {
        val cards = layoutStatusCards(parseDashboardLayout(config), states)
        // Home has places of its own; every other page, including one added later, has a card.
        assertEquals(listOf("house", "automations", "garden"), cards.map { it.pagePath })
        assertTrue(cards.all { it.kind == StatusKind.Page })
        assertEquals("Garden", cards.last().title)
        assertEquals("1 off", cards.single { it.pagePath == "automations" }.value)
        assertEquals("status:page:garden", statusCardKey(cards.last()))
    }

    @Test
    fun tilesKeepTheDashboardsNamesButNotTheHerosOrNavs() {
        val names = parseDashboardLayout(config).names
        assertEquals("Lamp", names["light.lamp"])
        // The hero's readout and chip labels are not tile names.
        assertNull(names["climate.thermostat"])
    }

    @Test
    fun aGroupsNameAndItsSeparatorComeOffATilesName() {
        assertEquals("Open at 10 PM", shortName("Garage · open at 10 PM", "Garage"))
        assertEquals("Heater", shortName("Greenhouse Heater", "Greenhouse"))
        assertEquals("Front Door Snapshot Update", shortName("Front Door Snapshot Update", "Other"))
        assertEquals("Garage", shortName("Garage", "Garage"))
    }

    @Test
    fun aPageKnowsItsHeroAndASectionItsCards() {
        val home = parseDashboardLayout(config).page(LAYOUT_HOME)!!
        assertTrue(home.hero)
        assertEquals(0, home.index)
        val living = home.sections.first { it.title == "Living Room" }
        assertEquals(1, living.index)
        // The combined card is opened out into its tiles.
        assertEquals(listOf(LayoutCard.Tile("light.lamp"), LayoutCard.Tile("media_player.tv"), LayoutCard.Tile("select.tv_source")), living.cards)
        val security = home.sections.first { it.title == "Security" }
        assertEquals(listOf(LayoutCard.Tile("cover.garage"), LayoutCard.Camera("camera.front_door")), security.cards)
    }

    private fun sectionEntities(c: JSONObject, view: Int, section: Int): List<String> {
        val out = mutableListOf<String>()
        fun walk(a: org.json.JSONArray) {
            for (i in 0 until a.length()) {
                val card = a.getJSONObject(i)
                card.optString("entity").takeIf { it.isNotEmpty() }?.let { out += it }
                card.optJSONArray("cards")?.let(::walk)
            }
        }
        walk(c.getJSONArray("views").getJSONObject(view).getJSONArray("sections").getJSONObject(section).getJSONArray("cards"))
        return out
    }

    @Test
    fun aDropMovesTheCardInTheDashboard() {
        // light.lamp dropped onto the TV (inside the combined card) takes its place there.
        val moved = layoutMove(config, 0, 1, "light.lamp", "media_player.tv")
        assertEquals(listOf("light.lamp", "media_player.tv", "select.tv_source"), sectionEntities(moved, 0, 1))
        val back = layoutMove(config, 0, 1, "select.tv_source", "media_player.tv")
        assertEquals(listOf("light.lamp", "select.tv_source", "media_player.tv"), sectionEntities(back, 0, 1))
        // The original is untouched.
        assertEquals(listOf("light.lamp", "media_player.tv", "select.tv_source"), sectionEntities(config, 0, 1))
    }

    @Test
    fun aRenameNamesEveryCardForTheDevice() {
        val named = parseDashboardLayout(layoutRename(config, "switch.heater", "Space heater"))
        assertEquals("Space heater", named.names["switch.heater"])
        assertNull(parseDashboardLayout(layoutRename(config, "light.lamp", null)).names["light.lamp"])
    }

    @Test
    fun takingOffRemovesItsCardsAndEmptiedCards() {
        val off = layoutRemove(config, 0, "camera.front_door")
        assertEquals(listOf("cover.garage"), sectionEntities(off, 0, 3))
        val updates = parseDashboardLayout(layoutRemove(config, 1, "update.a")).page(LAYOUT_HOUSE)!!
        assertEquals(listOf("update.b"), updates.sections.single().entityIds)
        // A combined card left with nothing is removed too.
        val bare = layoutRemove(layoutRemove(config, 0, "media_player.tv"), 0, "select.tv_source")
        assertEquals(listOf("light.lamp"), sectionEntities(bare, 0, 1))
    }

    @Test
    fun addingPutsATileAtTheEndOfTheSection() {
        val added = layoutAdd(config, 0, 3, "light.porch")
        assertEquals(listOf("cover.garage", "camera.front_door", "light.porch"), sectionEntities(added, 0, 3))
        val card = added.getJSONArray("views").getJSONObject(0).getJSONArray("sections").getJSONObject(3).getJSONArray("cards").let { it.getJSONObject(it.length() - 1) }
        assertEquals("tile", card.getString("type"))
    }

    @Test
    fun tilesCarryHomeAssistantsActionsAndFeatures() {
        val card = JSONObject("""{"views":[{"path":"p","sections":[{"type":"grid","cards":[
          {"type":"tile","entity":"select.src","features":[{"type":"select-options"}]},
          {"type":"tile","entity":"vacuum.v","features":[{"type":"vacuum-commands","commands":["start_pause","locate"]}],
           "tap_action":{"action":"navigate","navigation_path":"/retro/house"},
           "hold_action":{"action":"perform-action","perform_action":"vacuum.locate","target":{"entity_id":"vacuum.v"}}},
          {"type":"tile","entity":"sensor.t"}
        ]}]}]}""")
        val tiles = parseDashboardLayout(card).page("p")!!.sections.single().cards.filterIsInstance<LayoutCard.Tile>()
        assertEquals(listOf(TileFeature("select-options")), tiles[0].features)
        assertEquals(listOf("start_pause", "locate"), tiles[1].features.single().options)
        assertEquals(HaAction("navigate", navigationPath = "/retro/house"), tiles[1].tap)
        assertEquals("vacuum.locate", tiles[1].hold?.service)
        assertEquals(listOf("vacuum.v"), tiles[1].hold?.targetEntities)
        // Home Assistant's defaults: a tap opens the popup; the icon toggles what can be toggled.
        assertEquals("more-info", tileTapAction(tiles[0]).action)
        assertEquals("navigate", tileTapAction(tiles[1]).action)
        assertEquals("toggle", tileIconTapAction(LayoutCard.Tile("light.lamp")).action)
        assertEquals("more-info", tileIconTapAction(tiles[2]).action)
    }

    @Test
    fun theTvCardIsReadWithItsParts() {
        val card = JSONObject("""{"views":[{"path":"p","sections":[{"type":"grid","cards":[
          {"type":"custom:retro-label-card","title":"Living Room"},
          {"type":"custom:retro-tv-card","name":"Vizio TV","tv":"media_player.tv","source":"select.src","player":"media_player.stick",
           "remote":"remote.stick","title":"input_text.t","app":"input_text.a","playback":"input_text.p","player_source":"Fire TV"}
        ]}]}]}""")
        val section = parseDashboardLayout(card).page("p")!!.sections.single()
        assertEquals(LayoutCard.Tv("media_player.tv", "Vizio TV", "select.src", "media_player.stick", "remote.stick", "input_text.t", "input_text.a", "input_text.p", "Fire TV"), section.cards.single())
        assertEquals(listOf("media_player.tv", "select.src", "media_player.stick"), section.entityIds)
    }

    @Test
    fun theDeviceCardsAreReadAsTheirOwn() {
        val c = JSONObject("""{"views":[{"path":"p","sections":[{"type":"grid","cards":[
          {"type":"custom:retro-garage-card","entity":"cover.g","name":"Garage door"},
          {"type":"custom:retro-lamp-card","entity":"light.l","name":"Standing lamp","style":"floor"},
          {"type":"custom:retro-vacuum-card","entity":"vacuum.v","battery":"sensor.b","total_area":"sensor.a","total_time":"sensor.t","total_count":"sensor.c"}
        ]}]}]}""")
        assertEquals(
            listOf(LayoutCard.Garage("cover.g", "Garage door"), LayoutCard.Lamp("light.l", "Standing lamp", "floor"),
                LayoutCard.Vacuum("vacuum.v", null, "sensor.b", "sensor.a", "sensor.t", "sensor.c")),
            parseDashboardLayout(c).page("p")!!.sections.single().cards,
        )
    }

    @Test
    fun badJsonIsNoLayout() {
        assertNull(parseDashboardLayout("not json"))
        assertNull(parseDashboardLayout(null as String?))
    }
}
