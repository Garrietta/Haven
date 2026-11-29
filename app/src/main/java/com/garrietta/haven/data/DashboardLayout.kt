package com.garrietta.haven.data

import org.json.JSONArray
import org.json.JSONObject

/*
 * The household's layout, read from one of its Home Assistant dashboards
 * (the "Retro Home" dashboard, url path [LAYOUT_DASHBOARD_PATH]) so Haven
 * and that dashboard always show the same devices on the same pages.
 *
 * Only the layout is taken: which pages there are, the sections on each
 * page and each section's devices in order. How they look is Haven's own.
 * A page is a dashboard view (by its path: home, rooms, climate, security,
 * house); a section is a sections-view section, named by its first label
 * card. Navigation, hero and label cards carry no devices of their own.
 * Everything here is pure, so it is tested without a screen.
 */

/** The dashboard Haven takes its layout from. */
const val LAYOUT_DASHBOARD_PATH = "retro"

/** Page paths Haven knows how to show. */
const val LAYOUT_HOME = "home"
const val LAYOUT_ROOMS = "rooms"
const val LAYOUT_CLIMATE = "climate"
const val LAYOUT_SECURITY = "security"
const val LAYOUT_HOUSE = "house"

/** One section of a page: its title and its devices, in the dashboard's order. */
data class LayoutSection(
    val title: String,
    val entityIds: List<String>,
    /**
     * Entities shown only in some states (an entity filter: an update
     * entity listed only while one is available), by entity id.
     */
    val showWhen: Map<String, Set<String>> = emptyMap(),
    /** Automations chosen by name rather than listed (an automations card), resolved against the states. */
    val automations: AutomationFilter? = null,
) {
    /** The section's devices as they should show for [states]: present, and in a listed state where one is required. */
    fun visibleIds(states: Map<String, HaEntity>): List<String> {
        val listed = entityIds.filter { id ->
            val e = states[id] ?: return@filter false
            val want = showWhen[id]
            want == null || e.state in want
        }
        return (listed + (automations?.resolve(states) ?: emptyList())).distinct()
    }
}

/**
 * The automations an automations card lists: those whose name starts with
 * one of [match], or with [rest] every automation whose name starts with
 * none of [exclude]; sorted by name, as the card sorts them.
 */
data class AutomationFilter(val match: List<String>, val rest: Boolean = false, val exclude: List<String> = emptyList()) {
    fun resolve(states: Map<String, HaEntity>): List<String> {
        fun starts(name: String, prefixes: List<String>) = prefixes.any { name.lowercase().startsWith(it.lowercase()) }
        return states.values.filter { it.domain == "automation" }
            .filter { if (rest) !starts(it.friendlyName, exclude) else starts(it.friendlyName, match) }
            .sortedBy { it.friendlyName.lowercase() }
            .map { it.entityId }
    }
}

/** One page: its path, title and sections. */
data class LayoutPage(val path: String, val title: String, val sections: List<LayoutSection>)

data class DashboardLayout(val pages: List<LayoutPage>, val names: Map<String, String> = emptyMap()) {
    fun page(path: String): LayoutPage? = pages.firstOrNull { it.path == path }
}

/** Cards that hold no devices of their own: the dashboard's own chrome. */
private val CHROME_CARDS = setOf(
    "custom:retro-nav-card", "custom:retro-hero-card", "custom:retro-label-card",
    "markdown", "heading",
)

/** Domains that are not devices on a page: the weather is Haven's own header. */
private val NOT_TILES = setOf("weather")

/**
 * Reads a Lovelace dashboard config (the `lovelace/config` result) into
 * pages. A view without a path, or a section with no devices, is left out.
 */
fun parseDashboardLayout(config: JSONObject): DashboardLayout {
    val views = config.optJSONArray("views") ?: JSONArray()
    val pages = mutableListOf<LayoutPage>()
    val names = mutableMapOf<String, String>()
    collectNames(views, names)
    for (v in 0 until views.length()) {
        val view = views.optJSONObject(v) ?: continue
        val path = view.optString("path").ifEmpty { null } ?: continue
        val sections = mutableListOf<LayoutSection>()
        val rawSections = view.optJSONArray("sections")
        if (rawSections != null) {
            for (s in 0 until rawSections.length()) {
                val section = rawSections.optJSONObject(s) ?: continue
                sectionFrom(section.optJSONArray("cards"))?.let { sections += it }
            }
        } else {
            // A masonry view: each top-level card is its own section.
            view.optJSONArray("cards")?.let { cards ->
                for (c in 0 until cards.length()) {
                    sectionFrom(JSONArray().put(cards.optJSONObject(c) ?: continue))?.let { sections += it }
                }
            }
        }
        pages += LayoutPage(path, view.optString("title").ifEmpty { path.replaceFirstChar { it.uppercase() } }, sections)
    }
    return DashboardLayout(pages, names)
}

/**
 * The names the dashboard gives its tiles ("Z Fold 8" for the phone's
 * battery level, "CPU" for the Pi's processor use), by entity id; the
 * first name given to an entity wins.
 */
private fun collectNames(node: Any?, out: MutableMap<String, String>) {
    when (node) {
        is JSONArray -> for (i in 0 until node.length()) collectNames(node.opt(i), out)
        is JSONObject -> {
            val id = node.optString("entity")
            val name = node.opt("name") as? String
            if (id.contains('.') && !name.isNullOrBlank() && id !in out) out[id] = name.trim()
            val keys = node.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k == "chips" || k == "readouts" || k == "people" || k == "items") continue  // the hero's and nav's own labels
                collectNames(node.opt(k), out)
            }
        }
    }
}

/** Same, from the raw JSON text (as cached); null if it does not parse. */
fun parseDashboardLayout(text: String?): DashboardLayout? {
    if (text.isNullOrBlank()) return null
    return runCatching { parseDashboardLayout(JSONObject(text)) }.getOrNull()
}

private fun sectionFrom(cards: JSONArray?): LayoutSection? {
    if (cards == null) return null
    var title: String? = null
    val ids = mutableListOf<String>()
    val showWhen = mutableMapOf<String, Set<String>>()
    var automations: AutomationFilter? = null
    for (i in 0 until cards.length()) {
        val card = cards.optJSONObject(i) ?: continue
        val type = card.optString("type")
        if (title == null) {
            title = when (type) {
                "custom:retro-label-card" -> card.optString("title").takeIf { it.isNotEmpty() && card.optString("size") != "page" }
                "heading" -> card.optString("heading").ifEmpty { null }
                else -> card.optString("title").ifEmpty { null }?.takeIf { type !in CHROME_CARDS }
            }
        }
        if (type == "custom:retro-automations-card") {
            ids += strings(card.optJSONArray("entities"))
            automationFilter(card)?.let { automations = it }
            continue
        }
        collectEntities(card, ids, showWhen)
    }
    val distinct = ids.distinct()
    if (distinct.isEmpty() && automations == null) return null
    return LayoutSection(title ?: "", distinct, showWhen, automations)
}

private fun strings(a: JSONArray?): List<String> = a?.let { (0 until it.length()).mapNotNull { i -> it.optString(i).ifEmpty { null } } }.orEmpty()

/** An automations card as a filter; its feedback log (mode: log) lists no automations. */
private fun automationFilter(card: JSONObject): AutomationFilter? {
    if (card.optString("mode") == "log") return null
    val rest = card.optBoolean("rest")
    val match = strings(card.optJSONArray("match"))
    if (!rest && match.isEmpty()) return null
    return AutomationFilter(match, rest, strings(card.optJSONArray("exclude")))
}

/** Adds every device a card shows to [out], in order, looking inside stacks and combined cards. */
private fun collectEntities(card: JSONObject, out: MutableList<String>, showWhen: MutableMap<String, Set<String>>) {
    val type = card.optString("type")
    if (type in CHROME_CARDS) return
    fun add(id: String?) {
        if (id.isNullOrEmpty() || !id.contains('.')) return
        if (id.substringBefore('.') in NOT_TILES) return
        out += id
    }
    if (type == "entity-filter") {
        val states = card.optJSONArray("state_filter")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).ifEmpty { null } }.toSet() }
        card.optJSONArray("entities")?.let { list ->
            for (i in 0 until list.length()) {
                val id = list.optString(i).takeIf { it.contains('.') } ?: list.optJSONObject(i)?.optString("entity")
                add(id)
                if (id != null && !states.isNullOrEmpty()) showWhen[id] = states
            }
        }
        return
    }
    add(card.optString("entity").ifEmpty { null })
    card.optJSONArray("entities")?.let { list ->
        for (i in 0 until list.length()) add(list.optString(i).takeIf { it.contains('.') } ?: list.optJSONObject(i)?.optString("entity"))
    }
    card.optJSONArray("cards")?.let { list ->
        for (i in 0 until list.length()) list.optJSONObject(i)?.let { collectEntities(it, out, showWhen) }
    }
    card.optJSONObject("card")?.let { collectEntities(it, out, showWhen) }
}

/** The key a section's tile order is stored under. */
fun layoutPlaceId(page: String, title: String): String =
    "layout:$page:" + title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

/** A temperature or humidity reading, which a section shows in its heading rather than as a tile. */
fun isHeadingReading(e: HaEntity): Boolean =
    e.domain == "sensor" && e.attrString("device_class") in setOf("temperature", "humidity")

/**
 * A page's sections as Home's groups: cameras and the readings in a
 * section's heading are not tiles. [shownOnHome] keeps tiles the owner
 * took off; [tileOrder] is the order they dragged them into.
 */
fun layoutPlaces(
    page: LayoutPage,
    states: Map<String, HaEntity>,
    shownOnHome: (HaEntity) -> Boolean = { true },
    tileOrder: Map<String, List<String>> = emptyMap(),
): List<HomePlace> = page.sections.mapNotNull { layoutPlace(page.path, it, states, shownOnHome, tileOrder) }

/**
 * One section as a group of tiles, or null when it has neither tiles nor
 * readings. [include] narrows which devices are tiles (Climate draws its
 * thermostats and readings itself and wants only the rest).
 */
fun layoutPlace(
    pagePath: String,
    section: LayoutSection,
    states: Map<String, HaEntity>,
    shownOnHome: (HaEntity) -> Boolean = { true },
    tileOrder: Map<String, List<String>> = emptyMap(),
    include: (HaEntity) -> Boolean = { true },
): HomePlace? {
    val visible = section.visibleIds(states).mapNotNull(states::get).filter(include)
    val readings = visible.filter(::isHeadingReading).map { it.entityId }
    val tiles = visible.filter { it.domain != "camera" && !isHeadingReading(it) && shownOnHome(it) }.map { it.entityId }
    if (tiles.isEmpty() && readings.isEmpty()) return null
    val id = layoutPlaceId(pagePath, section.title)
    return HomePlace(id = id, name = section.title, areaId = null, entityIds = orderedTiles(tiles, tileOrder[id].orEmpty()), readingIds = readings)
}

/** A group's tiles in rows of [columns]; a wide tile (the thermostat) takes a row of its own. */
fun tileRows(ids: List<String>, states: Map<String, HaEntity>, columns: Int): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var current = mutableListOf<String>()
    for (id in ids) {
        val entity = states[id] ?: continue
        if (isWideTile(entity)) {
            if (current.isNotEmpty()) { rows += current; current = mutableListOf() }
            rows += listOf(id)
        } else {
            current += id
            if (current.size == columns) { rows += current; current = mutableListOf() }
        }
    }
    if (current.isNotEmpty()) rows += current
    return rows
}

/** The section's cameras, in order. */
fun sectionCameras(section: LayoutSection, states: Map<String, HaEntity>): List<String> =
    section.visibleIds(states).filter { it.startsWith("camera.") }

/** Pages that have places of their own (Home itself, and the Climate and Security tabs); every other page gets a card. */
val PAGES_WITH_PLACES = setOf(LAYOUT_HOME, LAYOUT_CLIMATE, LAYOUT_SECURITY)

/**
 * A card on Home's status deck for every other page of the layout (Rooms,
 * House, Automations, and any page added later), each opening that page.
 * Rooms says what is on in it; House what wants a look (a battery under
 * 20%, an update) or that all is well; any other page how many of its
 * devices are on, or how many it has.
 */
fun layoutStatusCards(layout: DashboardLayout?, states: Map<String, HaEntity>): List<StatusCard> {
    if (layout == null) return emptyList()
    return layout.pages.filter { it.path !in PAGES_WITH_PLACES }.mapNotNull { page ->
        val sections = page.sections.map { it.visibleIds(states) }.filter { it.isNotEmpty() }
        if (sections.isEmpty()) return@mapNotNull null
        val ids = sections.flatten().distinct()
        val entities = ids.mapNotNull(states::get)
        val (value, family) = when (page.path) {
            LAYOUT_ROOMS -> {
                val lit = entities.count { it.domain == "light" && it.state == "on" }
                if (lit > 0) "$lit on" to com.garrietta.haven.ui.theme.StateFamily.Light
                else "${sections.size} rooms" to com.garrietta.haven.ui.theme.StateFamily.Quiet
            }
            LAYOUT_HOUSE -> {
                val updates = entities.count { it.domain == "update" && it.state == "on" }
                val low = entities.count { it.attrString("device_class") == "battery" && (it.state.toDoubleOrNull() ?: 100.0) < 20.0 }
                when {
                    low > 0 -> (if (low == 1) "Battery low" else "$low batteries low") to com.garrietta.haven.ui.theme.StateFamily.Alert
                    updates > 0 -> (if (updates == 1) "1 update" else "$updates updates") to com.garrietta.haven.ui.theme.StateFamily.On
                    else -> "All good" to com.garrietta.haven.ui.theme.StateFamily.Quiet
                }
            }
            else -> if (entities.isNotEmpty() && entities.all { it.domain == "automation" }) {
                val off = entities.count { it.state == "off" }
                (if (off > 0) "$off off" else "${entities.size} automations") to com.garrietta.haven.ui.theme.StateFamily.Quiet
            } else {
                val on = entities.count { tileActive(it) }
                if (on > 0) "$on on" to com.garrietta.haven.ui.theme.StateFamily.On
                else (if (ids.size == 1) "1 device" else "${ids.size} devices") to com.garrietta.haven.ui.theme.StateFamily.Quiet
            }
        }
        StatusCard(StatusKind.Page, page.title, value, family, ids, pagePath = page.path)
    }
}

/** Every camera a page shows, in order. */
fun layoutCameras(page: LayoutPage, states: Map<String, HaEntity>): List<String> =
    page.sections.flatMap { it.visibleIds(states) }.filter { it.startsWith("camera.") }.distinct()

/** Every entity on a page of a [domain] (or one of several), in order. */
fun layoutIds(page: LayoutPage, states: Map<String, HaEntity>, vararg domains: String): List<String> =
    page.sections.flatMap { it.visibleIds(states) }.filter { it.substringBefore('.') in domains }.distinct()

/**
 * The Climate page's readings from its sections: a section's first
 * temperature and first humidity make one card named for the section
 * ("Indoors", "Greenhouse"); any further reading is a card of its own.
 */
fun layoutReadings(page: LayoutPage, states: Map<String, HaEntity>, entityAreas: Map<String, String> = emptyMap()): List<ClimateReading> {
    val out = mutableListOf<ClimateReading>()
    val seen = mutableSetOf<String>()
    for (section in page.sections) {
        val sensors = section.visibleIds(states).mapNotNull(states::get).filter { it.domain == "sensor" && it.entityId !in seen }
        val temperature = sensors.firstOrNull(::isTemperatureSensor)
        val humidity = sensors.firstOrNull(::isHumiditySensor)
        if (temperature != null || humidity != null) {
            out += ClimateReading(
                key = layoutPlaceId(page.path, section.title),
                name = section.title.ifEmpty { climateName((temperature ?: humidity)!!.friendlyName) },
                areaId = null,
                temperature = temperature,
                humidity = humidity,
                outdoor = soundsOutdoor(section.title),
            )
        }
        for (s in sensors) {
            if (s == temperature || s == humidity) continue
            if (isTemperatureSensor(s) || isHumiditySensor(s)) out += addedReading(s, entityAreas)
        }
        seen += sensors.map { it.entityId }
    }
    return out
}
