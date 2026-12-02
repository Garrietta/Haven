package com.garrietta.haven.screenshots

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.garrietta.haven.HavenApp
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.data.HaDeviceInfo
import com.garrietta.haven.data.HaEntity
import com.github.takahirom.roborazzi.captureRoboImage
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The app drawn from a snapshot of a real home rather than the demo one,
 * to judge a change on the devices it will actually show. It runs only
 * when a snapshot is present in `app/build/real-home/` (inside the build
 * directory, so it is never committed):
 *
 *   states.json     Home Assistant's /api/states, as served
 *   registry.json   {"entityDevices": {entity: device}, "devices": {id:
 *                   {"name", "model", "service"}}, "auxiliary": [entity]}
 *   dashboard.json  optional: the layout dashboard's lovelace/config
 *                   result, which then lays out Home, Rooms, Climate,
 *                   Security and House
 *
 * The pages are drawn in a window as tall as they are, so one image shows
 * a whole page. PNGs land beside the others, prefixed `real_`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class RealHomeScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val dir = File("build/real-home")

    /** A snapshot with the layout dashboard too: the dashboard's own tabs need it, and skip without it. */
    private fun realDashboardHome(dark: Boolean): HavenViewModel {
        assumeTrue("no dashboard.json in the real-home snapshot", File(dir, "dashboard.json").isFile)
        return realHome(dark)
    }

    private fun realHome(dark: Boolean, style: String = "haven"): HavenViewModel {
        assumeTrue("no real-home snapshot", File(dir, "states.json").isFile && File(dir, "registry.json").isFile)
        val states = JSONArray(File(dir, "states.json").readText()).let { array ->
            (0 until array.length()).map { HaEntity.fromJson(array.getJSONObject(it)) }.associateBy { it.entityId }
        }
        val registry = JSONObject(File(dir, "registry.json").readText())
        val entityDevices = registry.getJSONObject("entityDevices").let { o -> o.keys().asSequence().associateWith { o.getString(it) } }
        val devices = registry.getJSONObject("devices").let { o ->
            o.keys().asSequence().associateWith { id ->
                val d = o.getJSONObject(id)
                HaDeviceInfo(d.optString("name"), d.optString("model").takeIf { it.isNotEmpty() && it != "null" }, null, d.optBoolean("service"))
            }
        }
        val auxiliary = registry.optJSONArray("auxiliary")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }.orEmpty()
        // The layout is read from the cache when the ViewModel starts, so it goes in first.
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.garrietta.haven.data.SettingsStore(app).layoutDashboardJson = File(dir, "dashboard.json").takeIf { it.isFile }?.readText()
        val vm = HavenViewModel(app)
        vm.settingsStore.themeMode = if (dark) "dark" else "light"
        vm.settingsStore.colorStyleKey = style
        vm.client.restoreCachedStates(states, emptyList(), emptyMap(), entityDevices, devices, auxiliary)
        vm.loginWithToken("http://127.0.0.1:9", "screenshot-token")
        return vm
    }

    private fun shoot(name: String, qualifiers: String, vm: HavenViewModel, then: (() -> Unit)? = null) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        compose.mainClock.autoAdvance = false
        compose.activityRule.scenario.recreate()
        compose.setContent { HavenApp(vm) }
        compose.mainClock.advanceTimeBy(1_500)
        if (then != null) {
            then()
            compose.mainClock.advanceTimeBy(1_500)
        }
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun tapTab(label: String) = compose.onAllNodesWithContentDescription(label).onLast().performClick()

    @Test fun real_home_light() = shoot("real_home_light", TALL, realHome(dark = false))

    @Test fun real_home_dark() = shoot("real_home_dark", TALL, realHome(dark = true))

    @Test fun real_home_home_assistant() = shoot("real_home_home_assistant", TALL, realHome(dark = false, style = "home_assistant"))

    @Test fun real_climate_light() = shoot("real_climate_light", TALL, realHome(dark = false)) { tapTab("Climate") }

    @Test fun real_security_light() = shoot("real_security_light", TALL, realHome(dark = false)) { tapTab("Security") }

    /**
     * A layout page's popup (Rooms, House, Automations) drawn on its own.
     * Reaching it by scrolling the status deck would wait for the UI to go
     * idle, which never happens; the popup's body is the same either way.
     */
    private fun shootPage(name: String, path: String) {
        val vm = realHome(dark = false)
        RuntimeEnvironment.setQualifiers(TALL)
        compose.mainClock.autoAdvance = false
        compose.activityRule.scenario.recreate()
        compose.setContent {
            com.garrietta.haven.ui.theme.HavenTheme(darkTheme = false) {
                androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                    com.garrietta.haven.ui.home.LayoutPagePopupScreen(vm, path) {}
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_500)
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun real_rooms_popup() = shootPage("real_rooms_popup", "rooms")

    @Test fun real_house_popup() = shootPage("real_house_popup", "house")

    @Test fun real_automations_popup() = shootPage("real_automations_popup", "automations")

    @Test fun real_rooms_tab() = shoot("real_rooms_tab", TALL, realDashboardHome(dark = false)) { tapTab("Rooms") }

    @Test fun real_house_tab() = shoot("real_house_tab", TALL, realDashboardHome(dark = false)) { tapTab("House") }

    @Test fun real_autos_tab() = shoot("real_autos_tab", TALL, realDashboardHome(dark = false)) { tapTab("Automations") }

    /** A finger (not an accessibility click) on Source's dropdown on its tile: the list opens; the tile's popup does not. */
    @Test fun real_source_dropdown() = shoot("real_source_dropdown", TALL, realDashboardHome(dark = false)) {
        compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.DropdownList))
            .onFirst().performTouchInput { click() }
        compose.mainClock.advanceTimeBy(600)
        // The list is open (its options are on screen) and the tile's popup is not.
        compose.onAllNodes(androidx.compose.ui.test.hasText("PS5")).fetchSemanticsNodes().let { check(it.isNotEmpty()) { "the dropdown did not open" } }
        check(compose.onAllNodes(androidx.compose.ui.test.hasText("In Home Assistant")).fetchSemanticsNodes().isEmpty()) { "the tile's popup opened" }
    }

    @Test fun real_home_unfolded() = shoot("real_home_unfolded", "w884dp-h1500dp-xhdpi", realHome(dark = false))

    private companion object {
        /** The cover screen's width, tall enough for a whole page. */
        const val TALL = "w384dp-h2600dp-xhdpi"
    }
}
