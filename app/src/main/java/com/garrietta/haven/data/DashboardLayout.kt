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
    /** The section's place in its view's sections, for writing an edit back to the dashboard (-1: a masonry card). */
    val index: Int = -1,
    /** What the section draws, in order: its cards with stacks and combined cards opened out. */
    val cards: List<LayoutCard> = emptyList(),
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

/**
 * One page: its path, title and sections, its icon (an `mdi:` name), its
 * place among the views, and whether it opens with the dashboard's hero
 * (the clock, weather and status chips), which Haven draws as its header
 * and status deck.
 */
data class LayoutPage(
    val path: String,
    val title: String,
    val sections: List<LayoutSection>,
    val icon: String? = null,
    val index: Int = 0,
    val hero: Boolean = false,
)

/**
 * A dashboard action (`tap_action`, `icon_tap_action`, `hold_action`,
 * `double_tap_action`): what Home Assistant does, and so what Haven does.
 * [action] is Home Assistant's word for it: more-info, toggle, navigate,
 * perform-action (or call-service), url, none.
 */
data class HaAction(
    val action: String,
    val navigationPath: String? = null,
    /** "domain.service" for perform-action. */
    val service: String? = null,
    val data: Map<String, Any?> = emptyMap(),
    /** Entities the action targets, when it names its own. */
    val targetEntities: List<String> = emptyList(),
    val url: String? = null,
)

/** A tile feature (`features:`): Home Assistant's control strip under a tile, drawn as Haven's. */
data class TileFeature(
    val type: String,
    /** Choices the feature limits itself to (vacuum commands, alarm or HVAC modes), when it lists them. */
    val options: List<String> = emptyList(),
    /** "dropdown" or "icons", where the feature offers both. */
    val style: String? = null,
)

/** One thing a section draws, in Haven's own components. */
sealed class LayoutCard {
    /**
     * A device as a tile; [wide] when the dashboard gives it a whole row.
     * [features] are its controls; its actions are Home Assistant's, each
     * null when the dashboard leaves it to the tile's default.
     */
    data class Tile(
        val entity: String,
        val wide: Boolean = false,
        val features: List<TileFeature> = emptyList(),
        val tap: HaAction? = null,
        val iconTap: HaAction? = null,
        val hold: HaAction? = null,
        val doubleTap: HaAction? = null,
    ) : LayoutCard()
    data class Camera(val entity: String) : LayoutCard()
    data class Thermostat(val entity: String) : LayoutCard()
    data class Weather(val entity: String) : LayoutCard()
    /** A sensor card: a reading with its chart. */
    data class Reading(val entity: String) : LayoutCard()
    /** Tiles shown only while their entity is in one of [states] (an entity filter). */
    data class Filtered(val entities: List<String>, val states: Set<String>) : LayoutCard()
    /** An automations card: the automations it lists, as tiles. */
    data class Automations(val filter: AutomationFilter) : LayoutCard()
    /**
     * The TV card (custom:retro-tv-card): the TV ([tv]: power, volume), its input ([source]),
     * the streaming stick ([player]: screenshot, playback; [remote]: back and home) and what is
     * playing ([title], [app], [playback]). The screenshot shows while the input is [playerSource].
     */
    /** The garage door card (custom:retro-garage-card): one big button whose door rolls up. */
    data class Garage(val entity: String, val name: String? = null) : LayoutCard()
    /** A lamp card (custom:retro-lamp-card): a drawn lamp that glows; [style] "table" or "floor". */
    data class Lamp(val entity: String, val name: String? = null, val style: String = "table") : LayoutCard()
    /** The vacuum card (custom:retro-vacuum-card): the vacuum driving along a track as it cleans. */
    data class Vacuum(
        val entity: String,
        val name: String? = null,
        val battery: String? = null,
        val totalArea: String? = null,
        val totalTime: String? = null,
        val totalCount: String? = null,
    ) : LayoutCard()
    data class Tv(
        val tv: String,
        val name: String? = null,
        val source: String? = null,
        val player: String? = null,
        val remote: String? = null,
        val title: String? = null,
        val app: String? = null,
        val playback: String? = null,
        val playerSource: String = "Fire TV Stick 4K",
    ) : LayoutCard()
}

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
        var hero = false
        val rawSections = view.optJSONArray("sections")
        if (rawSections != null) {
            for (s in 0 until rawSections.length()) {
                val section = rawSections.optJSONObject(s) ?: continue
                val cards = section.optJSONArray("cards")
                if (hasType(cards, "custom:retro-hero-card")) hero = true
                sectionFrom(cards, s)?.let { sections += it }
            }
        } else {
            // A masonry view: each top-level card is its own section.
            view.optJSONArray("cards")?.let { cards ->
                for (c in 0 until cards.length()) {
                    val card = cards.optJSONObject(c) ?: continue
                    if (card.optString("type") == "custom:retro-hero-card") hero = true
                    sectionFrom(JSONArray().put(card), -1)?.let { sections += it }
                }
            }
        }
        pages += LayoutPage(
            path, view.optString("title").ifEmpty { path.replaceFirstChar { it.uppercase() } }, sections,
            icon = view.optString("icon").ifEmpty { null }, index = v, hero = hero,
        )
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

private fun hasType(cards: JSONArray?, type: String): Boolean =
    cards != null && (0 until cards.length()).any { cards.optJSONObject(it)?.optString("type") == type }

private fun sectionFrom(cards: JSONArray?, index: Int): LayoutSection? {
    if (cards == null) return null
    var title: String? = null
    val ids = mutableListOf<String>()
    val showWhen = mutableMapOf<String, Set<String>>()
    var automations: AutomationFilter? = null
    val drawn = mutableListOf<LayoutCard>()
    for (i in 0 until cards.length()) {
        val card = cards.optJSONObject(i) ?: continue
        val type = card.optString("type")
        layoutCards(card, drawn)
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
    if (distinct.isEmpty() && automations == null && drawn.isEmpty()) return null
    return LayoutSection(title ?: "", distinct, showWhen, automations, index, drawn)
}

/** Adds what [card] draws to [out], opening stacks and combined cards out. */
private fun layoutCards(card: JSONObject, out: MutableList<LayoutCard>) {
    val type = card.optString("type")
    val entity = card.optString("entity").takeIf { it.contains('.') }
    val columns = card.optJSONObject("grid_options")?.opt("columns")
    val wide = columns == "full" || (columns as? Number)?.toInt()?.let { it >= 12 } == true
    fun opt(k: String) = card.optString(k).ifEmpty { null }
    when {
        type == "custom:retro-garage-card" && entity != null -> out += LayoutCard.Garage(entity, opt("name"))
        type == "custom:retro-lamp-card" && entity != null -> out += LayoutCard.Lamp(entity, opt("name"), opt("style") ?: "table")
        type == "custom:retro-vacuum-card" && entity != null -> out += LayoutCard.Vacuum(
            entity, opt("name"), opt("battery"), opt("total_area"), opt("total_time"), opt("total_count"),
        )
        type == "custom:retro-tv-card" -> card.optString("tv").takeIf { it.contains('.') }?.let { tv ->
            fun opt(k: String) = card.optString(k).ifEmpty { null }
            out += LayoutCard.Tv(
                tv = tv, name = opt("name"), source = opt("source"), player = opt("player"), remote = opt("remote"),
                title = opt("title"), app = opt("app"), playback = opt("playback"), playerSource = opt("player_source") ?: "Fire TV Stick 4K",
            )
        }
        type == "custom:retro-automations-card" -> {
            strings(card.optJSONArray("entities")).forEach { out += LayoutCard.Tile(it) }
            automationFilter(card)?.let { out += LayoutCard.Automations(it) }
        }
        type in CHROME_CARDS -> Unit
        type == "entity-filter" -> {
            val states = strings(card.optJSONArray("state_filter")).toSet()
            val ids = card.optJSONArray("entities")?.let { list ->
                (0 until list.length()).mapNotNull { i -> list.optString(i).takeIf { it.contains('.') } ?: list.optJSONObject(i)?.optString("entity") }
            }.orEmpty()
            if (ids.isNotEmpty()) out += LayoutCard.Filtered(ids, states)
        }
        card.has("cards") -> card.optJSONArray("cards")?.let { list -> for (i in 0 until list.length()) list.optJSONObject(i)?.let { layoutCards(it, out) } }
        card.has("card") -> card.optJSONObject("card")?.let { layoutCards(it, out) }
        entity == null -> card.optJSONArray("entities")?.let { list ->
            for (i in 0 until list.length()) {
                val id = list.optString(i).takeIf { it.contains('.') } ?: list.optJSONObject(i)?.optString("entity")
                if (id != null && id.contains('.')) out += LayoutCard.Tile(id)
            }
        }
        entity.startsWith("weather.") -> out += LayoutCard.Weather(entity)
        entity.startsWith("camera.") -> out += LayoutCard.Camera(entity)
        type == "thermostat" -> out += LayoutCard.Thermostat(entity)
        type == "sensor" -> out += LayoutCard.Reading(entity)
        else -> out += LayoutCard.Tile(
            entity, wide,
            features = tileFeatures(card),
            tap = haAction(card.optJSONObject("tap_action")),
            iconTap = haAction(card.optJSONObject("icon_tap_action")),
            hold = haAction(card.optJSONObject("hold_action")),
            doubleTap = haAction(card.optJSONObject("double_tap_action")),
        )
    }
}

private fun jsonToMap(o: JSONObject?): Map<String, Any?> {
    if (o == null) return emptyMap()
    val out = LinkedHashMap<String, Any?>()
    val keys = o.keys()
    while (keys.hasNext()) { val k = keys.next(); out[k] = o.opt(k).takeUnless { it == JSONObject.NULL } }
    return out
}

/** A card's action object as an [HaAction]; null when absent. */
fun haAction(o: JSONObject?): HaAction? {
    if (o == null) return null
    val action = o.optString("action").ifEmpty { null } ?: return null
    val target = o.optJSONObject("target")
    val targets = when (val ids = target?.opt("entity_id") ?: o.optJSONObject("data")?.opt("entity_id") ?: o.optJSONObject("service_data")?.opt("entity_id")) {
        is String -> listOf(ids)
        is JSONArray -> strings(ids)
        else -> emptyList()
    }
    return HaAction(
        action = action,
        navigationPath = o.optString("navigation_path").ifEmpty { null },
        service = (o.optString("perform_action").ifEmpty { null } ?: o.optString("service").ifEmpty { null }),
        data = jsonToMap(o.optJSONObject("data") ?: o.optJSONObject("service_data")).filterKeys { it != "entity_id" },
        targetEntities = targets,
        url = o.optString("url_path").ifEmpty { null },
    )
}

private fun tileFeatures(card: JSONObject): List<TileFeature> {
    val list = card.optJSONArray("features") ?: return emptyList()
    return (0 until list.length()).mapNotNull { i ->
        val f = list.optJSONObject(i) ?: return@mapNotNull null
        val type = f.optString("type").ifEmpty { null } ?: return@mapNotNull null
        val options = strings(f.optJSONArray("commands")) + strings(f.optJSONArray("modes")) + strings(f.optJSONArray("hvac_modes")) +
            strings(f.optJSONArray("preset_modes")) + strings(f.optJSONArray("fan_modes")) + strings(f.optJSONArray("options"))
        TileFeature(type, options, f.optString("style").ifEmpty { null })
    }
}

/** Domains whose tile icon toggles by default in Home Assistant. */
private val ICON_TOGGLES = setOf("light", "switch", "fan", "input_boolean", "automation", "siren", "humidifier", "cover", "media_player", "valve", "script", "scene", "button", "input_button", "lock")

/** What a tile does when tapped, as Home Assistant's tile does: [Tile.tap], else its popup (more-info). */
fun tileTapAction(tile: LayoutCard.Tile): HaAction = tile.tap ?: HaAction("more-info")

/** What a tile's icon does when tapped: [Tile.iconTap], else toggling what can be toggled, else its popup. */
fun tileIconTapAction(tile: LayoutCard.Tile): HaAction =
    tile.iconTap ?: HaAction(if (tile.entity.substringBefore('.') in ICON_TOGGLES) "toggle" else "more-info")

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
    if (type == "custom:retro-tv-card") {
        for (k in listOf("tv", "source", "player")) add(card.optString(k).ifEmpty { null })
        return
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


/*
 * Edits made in Haven, written back to the dashboard. Each takes the
 * dashboard's raw config and returns a changed copy (the original is not
 * touched), which is saved with lovelace/config/save; Home Assistant then
 * tells every open dashboard, and Haven, that it changed.
 */

private fun copyOf(config: JSONObject) = JSONObject(config.toString())

private fun sectionCards(config: JSONObject, view: Int, section: Int): JSONArray? {
    val v = config.optJSONArray("views")?.optJSONObject(view) ?: return null
    return if (section < 0) v.optJSONArray("cards") else v.optJSONArray("sections")?.optJSONObject(section)?.optJSONArray("cards")
}

/** Where a card showing [entity] sits: the list holding it and its place in that list, looking inside stacks. */
private fun findCard(cards: JSONArray, entity: String): Pair<JSONArray, Int>? {
    for (i in 0 until cards.length()) {
        val card = cards.optJSONObject(i) ?: continue
        if (card.optString("entity") == entity) return cards to i
        card.optJSONArray("cards")?.let { findCard(it, entity)?.let { found -> return found } }
    }
    return null
}

private fun JSONArray.removeAt(index: Int): Any? = remove(index)

private fun JSONArray.insertAt(index: Int, value: Any) {
    val items = (0 until length()).map { opt(it) }.toMutableList()
    items.add(index.coerceIn(0, items.size), value)
    while (length() > 0) remove(length() - 1)
    items.forEach { put(it) }
}

/**
 * [moved]'s card put where [target]'s is within one section, the cards
 * between shifting along: a tile dropped onto another takes its place.
 */
fun layoutMove(config: JSONObject, view: Int, section: Int, moved: String, target: String): JSONObject {
    val out = copyOf(config)
    val cards = sectionCards(out, view, section) ?: return config
    val (fromList, fromIndex) = findCard(cards, moved) ?: return config
    val (toList, toIndex) = findCard(cards, target) ?: return config
    val card = fromList.optJSONObject(fromIndex) ?: return config
    fromList.removeAt(fromIndex)
    toList.insertAt(toIndex, card)
    return out
}

/** Every card showing [entity] named [name], or back to the device's own name when [name] is null. */
fun layoutRename(config: JSONObject, entity: String, name: String?): JSONObject {
    val out = copyOf(config)
    fun walk(node: Any?) {
        when (node) {
            is JSONArray -> for (i in 0 until node.length()) walk(node.opt(i))
            is JSONObject -> {
                if (node.optString("entity") == entity && node.has("type")) {
                    if (name.isNullOrBlank()) node.remove("name") else node.put("name", name)
                }
                node.optJSONArray("cards")?.let(::walk)
                node.optJSONArray("sections")?.let(::walk)
                node.optJSONArray("views")?.let(::walk)
                node.optJSONObject("card")?.let(::walk)
            }
        }
    }
    walk(out)
    return out
}

/** [entity] taken off a page: its cards removed, a combined card left empty removed too, and it dropped from any filter's list. */
fun layoutRemove(config: JSONObject, view: Int, entity: String): JSONObject {
    val out = copyOf(config)
    val v = out.optJSONArray("views")?.optJSONObject(view) ?: return config
    fun prune(cards: JSONArray) {
        var i = 0
        while (i < cards.length()) {
            val card = cards.optJSONObject(i)
            if (card == null) { i++; continue }
            card.optJSONArray("cards")?.let { prune(it) }
            card.optJSONArray("entities")?.let { list ->
                var j = 0
                while (j < list.length()) {
                    val id = list.optString(j).takeIf { it.contains('.') } ?: list.optJSONObject(j)?.optString("entity")
                    if (id == entity) list.remove(j) else j++
                }
            }
            val emptied = (card.has("cards") && card.optJSONArray("cards")?.length() == 0) ||
                (card.optString("type") == "entity-filter" && card.optJSONArray("entities")?.length() == 0)
            if (card.optString("entity") == entity || emptied) cards.remove(i) else i++
        }
    }
    v.optJSONArray("cards")?.let { prune(it) }
    v.optJSONArray("sections")?.let { sections ->
        for (s in 0 until sections.length()) sections.optJSONObject(s)?.optJSONArray("cards")?.let { prune(it) }
    }
    return out
}

/** [entity] added to the end of a section as a tile (a thermostat as its panel). */
fun layoutAdd(config: JSONObject, view: Int, section: Int, entity: String): JSONObject {
    val out = copyOf(config)
    val cards = sectionCards(out, view, section) ?: return config
    val card = when (entity.substringBefore('.')) {
        "camera" -> JSONObject().put("type", "picture-entity").put("entity", entity).put("show_state", false)
            .put("grid_options", JSONObject().put("columns", 12))
        "climate" -> JSONObject().put("type", "thermostat").put("entity", entity).put("grid_options", JSONObject().put("columns", "full"))
        else -> JSONObject().put("type", "tile").put("entity", entity).put("grid_options", JSONObject().put("columns", 6))
    }
    cards.put(card)
    return out
}
