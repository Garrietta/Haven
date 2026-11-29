package com.garrietta.haven.data

import android.content.Context

/** Plain (non-secret) user preferences. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("haven_settings", Context.MODE_PRIVATE)

    /** "system", "light", or "dark". */
    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(value) = prefs.edit().putString("theme_mode", value).apply()

    /**
     * Stage B: Android dynamic (wallpaper) color. OPTIONAL and
     * DISABLED BY DEFAULT — the fixed Haven palettes are the
     * identity; dynamic color must never override them unless
     * the user explicitly turns this on.
     */
    var dynamicColor: Boolean
        get() = prefs.getBoolean("dynamic_color", false)
        set(value) = prefs.edit().putBoolean("dynamic_color", value).apply()

    /**
     * The color style's key (ColorStyle.key). Unset reads as Haven, or as
     * Wallpaper for someone who had turned the old wallpaper-color switch on.
     */
    var colorStyleKey: String
        get() = prefs.getString("color_style", null) ?: if (dynamicColor) "wallpaper" else "haven"
        set(value) = prefs.edit().putString("color_style", value).apply()

    /**
     * Stage C: folded pill presentation style — "floating" (the current
     * 64dp bar) or "compact" (a tighter 56dp bar). Unknown values read
     * as floating (see navStyleFromKey); the key is stored verbatim.
     */
    var navStyle: String
        get() = prefs.getString("nav_style", "floating") ?: "floating"
        set(value) = prefs.edit().putString("nav_style", value).apply()

    /**
     * Stage E §9: condition-badge visibility. Navigation dot (Home tab)
     * and room-heading dots, each on by default. Device badges are the
     * tiles' own state badges (always on — they carry tap actions, so
     * they are not a visibility preference).
     */
    var badgeNav: Boolean
        get() = prefs.getBoolean("badge_nav", true)
        set(value) = prefs.edit().putBoolean("badge_nav", value).apply()

    var badgeRoom: Boolean
        get() = prefs.getBoolean("badge_room", true)
        set(value) = prefs.edit().putBoolean("badge_room", value).apply()

    /**
     * Feedback round 15, item 3: Scenes and Energy are hideable
     * from the bar/rail (Home and Settings are locked and have no
     * flag). Both on by default, so existing installs see the bar
     * they already know; hiding one drops it from pillBarItems and
     * from the rail, while its screen stays reachable from
     * Settings → Browse.
     */
    var navShowScenes: Boolean
        get() = prefs.getBoolean("nav_show_scenes", true)
        set(value) = prefs.edit().putBoolean("nav_show_scenes", value).apply()

    var navShowEnergy: Boolean
        get() = prefs.getBoolean("nav_show_energy", true)
        set(value) = prefs.edit().putBoolean("nav_show_energy", value).apply()

    /**
     * Whether Security is on the bar, or null when it has never been
     * chosen: the ViewModel then shows it only if the bar has room
     * beside the tabs and rooms already pinned there.
     */
    var navShowSecurity: Boolean?
        get() = if (prefs.contains("nav_show_security")) prefs.getBoolean("nav_show_security", true) else null
        set(value) = prefs.edit().apply {
            if (value == null) remove("nav_show_security") else putBoolean("nav_show_security", value)
        }.apply()

    /** Climate on the bar, beside Security; null until chosen. */
    var navShowClimate: Boolean?
        get() = if (prefs.contains("nav_show_climate")) prefs.getBoolean("nav_show_climate", true) else null
        set(value) = prefs.edit().apply {
            if (value == null) remove("nav_show_climate") else putBoolean("nav_show_climate", value)
        }.apply()

    /** Set once the cameras have moved from Home to the Security tab. */
    var camerasMovedToSecurity: Boolean
        get() = prefs.getBoolean("cameras_moved_to_security", false)
        set(value) = prefs.edit().putBoolean("cameras_moved_to_security", value).apply()

    /** When on, spring animations are replaced with instant state changes. */
    var reduceMotion: Boolean
        get() = prefs.getBoolean("reduce_motion", false)
        set(value) = prefs.edit().putBoolean("reduce_motion", value).apply()

    // ---- Round 6: thermostat display-range override ----
    // Explicit dial-axis ends (°F) for the thermostat popout,
    // sheet dial, and detail. Null = unset = Automatic: the
    // decade formula in thermostatDisplayRange governs. The
    // override is display-range only — it never touches live
    // setpoints. Presence (contains) distinguishes "unset" from a
    // stored value; the resolver clamps to [40, 100] and drops
    // the pair if clamping would invert it, so the stored value
    // itself needs no validation here beyond whole degrees.
    /** Explicit thermostat dial-axis minimum, or null = Automatic. */
    var thermostatDisplayMin: Float?
        get() = if (prefs.contains("thermostat_display_min")) {
            prefs.getFloat("thermostat_display_min", 50f)
        } else {
            null
        }
        set(value) = if (value == null) {
            prefs.edit().remove("thermostat_display_min").apply()
        } else {
            prefs.edit().putFloat("thermostat_display_min", value).apply()
        }

    /** Explicit thermostat dial-axis maximum, or null = Automatic. */
    var thermostatDisplayMax: Float?
        get() = if (prefs.contains("thermostat_display_max")) {
            prefs.getFloat("thermostat_display_max", 80f)
        } else {
            null
        }
        set(value) = if (value == null) {
            prefs.edit().remove("thermostat_display_max").apply()
        } else {
            prefs.edit().putFloat("thermostat_display_max", value).apply()
        }

    /** The dashboard url_path last loaded (null = the default dashboard, sent with no url_path). */
    var selectedDashboardPath: String?
        get() = prefs.getString("selected_dashboard_path", null)
        set(value) = prefs.edit().putString("selected_dashboard_path", value).apply()

    /** True once a dashboard choice has been recorded; distinguishes "default dashboard chosen" from "never chosen". */
    var hasSelectedDashboard: Boolean
        get() = prefs.getBoolean("has_selected_dashboard", false)
        set(value) = prefs.edit().putBoolean("has_selected_dashboard", value).apply()

    // ---- Home page customization (Settings -> Manage home page) ----

    /** Custom welcome message shown on Home in place of the greeting. Empty = the automatic time-based greeting. */
    var homeWelcomeMessage: String
        get() = prefs.getString("home_welcome_message", "") ?: ""
        set(value) = prefs.edit().putString("home_welcome_message", value).apply()

    /**
     * Keys of the Home sections (see HOME_SECTIONS) the user hid.
     * UI rewrite round §4 defaults guard: when the key has NEVER been
     * stored, the fresh-state default ([DEFAULT_HIDDEN_HOME_SECTIONS]:
     * Greeting, Cameras, Home Status, Favorites shown) applies — so a
     * fresh install matches the spec without wiping anyone's stored
     * choice. A stored set, even an empty one (the user explicitly
     * showed everything), is always returned as stored.
     */
    var homeHiddenSections: Set<String>
        get() = if (prefs.contains("home_hidden_sections")) {
            prefs.getStringSet("home_hidden_sections", emptySet())?.toSet() ?: emptySet()
        } else {
            DEFAULT_HIDDEN_HOME_SECTIONS
        }
        set(value) = prefs.edit().putStringSet("home_hidden_sections", value.toSet()).apply()

    /**
     * The order the owner dragged each group's tiles into on Home, as one
     * JSON object of group id to entity ids. Tiles not in it follow,
     * in Home's own order.
     */
    fun homeTileOrder(): Map<String, List<String>> {
        val raw = prefs.getString("home_tile_order_json", null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            obj.keys().asSequence().associateWith { key ->
                val array = obj.optJSONArray(key) ?: org.json.JSONArray()
                (0 until array.length()).mapNotNull { array.optString(it).takeIf { id -> id.isNotEmpty() } }
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun setHomeTileOrder(groupId: String, entityIds: List<String>) {
        val obj = org.json.JSONObject()
        for ((id, ids) in homeTileOrder()) obj.put(id, org.json.JSONArray(ids))
        obj.put(groupId, org.json.JSONArray(entityIds))
        prefs.edit().putString("home_tile_order_json", obj.toString()).apply()
    }

    /** Explicit per-light Home visibility choices (entity id -> shown), as one JSON object string. */
    fun homeLightOverrides(): Map<String, Boolean> {
        val raw = prefs.getString("home_light_overrides_json", null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val out = mutableMapOf<String, Boolean>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                out[key] = obj.optBoolean(key)
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /** Records one explicit per-light choice; it persists and always beats the default exclusion rule. */
    fun setHomeLightOverride(entityId: String, shown: Boolean) {
        val obj = org.json.JSONObject()
        for ((id, value) in homeLightOverrides()) obj.put(id, value)
        obj.put(entityId, shown)
        prefs.edit().putString("home_light_overrides_json", obj.toString()).apply()
    }

    /**
     * Stage D: the Favorites section — an ORDERED list of entity ids,
     * stored as one JSON array like tabs_json. Corrupt or missing data
     * loads as empty, never a crash. Ids are kept even when their entity
     * is currently absent from states (an entity can go unavailable
     * temporarily); the section renders only ids that resolve, while the
     * Manage sheet lists every stored id so a stale one can be removed.
     */
    /** How a tab's section has been arranged by hand (see [PageCuration]); stored per section key. */
    /** The last layout dashboard config fetched (raw JSON), so a cold start lays pages out before connecting. */
    var layoutDashboardJson: String?
        get() = prefs.getString("layout_dashboard_json", null)
        set(value) = prefs.edit().putString("layout_dashboard_json", value).apply()

    fun pageCuration(section: String): PageCuration = PageCuration.fromJson(prefs.getString("page_curation_$section", null))

    fun setPageCuration(section: String, curation: PageCuration) {
        prefs.edit().putString("page_curation_$section", curation.toJson()).apply()
    }

    fun favoriteEntityIds(): List<String> {
        val raw = prefs.getString("favorites_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                arr.optString(i).ifEmpty { null }?.let { out.add(it) }
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setFavoriteEntityIds(ids: List<String>) {
        val arr = org.json.JSONArray()
        for (id in ids) arr.put(id)
        prefs.edit().putString("favorites_json", arr.toString()).apply()
    }

    // ---- Stage G: dashboard arrangement + room presentation ----

    /** Ordered Home section keys (see HOME_SECTION_ORDER_DEFAULT); corrupt data loads as empty (resolves to canonical). */
    fun homeSectionOrder(): List<String> {
        val raw = prefs.getString("home_section_order_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                arr.optString(i).ifEmpty { null }?.let { out.add(it) }
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setHomeSectionOrder(keys: List<String>) {
        val arr = org.json.JSONArray()
        for (key in keys) arr.put(key)
        prefs.edit().putString("home_section_order_json", arr.toString()).apply()
    }

    /** Per-area display-name overrides (presentation only — area IDs never change). */
    fun roomDisplayNames(): Map<String, String> {
        val raw = prefs.getString("room_display_names_json", null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val out = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                obj.optString(key).ifEmpty { null }?.let { out[key] = it }
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun setRoomDisplayName(areaId: String, name: String?) {
        val obj = org.json.JSONObject()
        for ((id, value) in roomDisplayNames()) obj.put(id, value)
        if (name.isNullOrBlank()) obj.remove(areaId) else obj.put(areaId, name)
        prefs.edit().putString("room_display_names_json", obj.toString()).apply()
    }

    /** Per-area icon keys (TAB_ICON_OPTIONS keys; presentation only). */
    fun roomIconKeys(): Map<String, String> {        val raw = prefs.getString("room_icon_keys_json", null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val out = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                obj.optString(key).ifEmpty { null }?.let { out[key] = it }
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun setRoomIconKey(areaId: String, iconKey: String?) {
        val obj = org.json.JSONObject()
        for ((id, value) in roomIconKeys()) obj.put(id, value)
        if (iconKey == null) obj.remove(areaId) else obj.put(areaId, iconKey)
        prefs.edit().putString("room_icon_keys_json", obj.toString()).apply()
    }

    /**
     * Feedback round 19, item 5: per-area placement (see
     * RoomPlacement) — which surface a room pins to. Stored as
     * area id -> storage key; absent means ROOM_CHIP (the
     * historical default: every room was a chip). Presentation
     * only: area IDs and HA data never change here.
     */
    fun roomPlacements(): Map<String, String> = stringMap("room_placements_json")
    fun setRoomPlacement(areaId: String, placementKey: String?) =
        setStringMap("room_placements_json", roomPlacements(), areaId, placementKey)

    /**
     * Feedback round 19, item 6: event notification toggles.
     * All three default ON — the feature is the point, and the
     * user turns a category off here (or in system settings, via
     * its own channel). The toggles gate posting only; the
     * Android 13+ runtime permission gates separately.
     */
    var notifyGarage: Boolean
        get() = prefs.getBoolean("notify_garage", true)
        set(value) = prefs.edit().putBoolean("notify_garage", value).apply()

    var notifyMotion: Boolean
        get() = prefs.getBoolean("notify_motion", true)
        set(value) = prefs.edit().putBoolean("notify_motion", value).apply()

    var notifyLights: Boolean
        get() = prefs.getBoolean("notify_lights", true)
        set(value) = prefs.edit().putBoolean("notify_lights", value).apply()

    /** Ordered area ids for Home room sections (presentation only). */
    fun roomOrder(): List<String> {
        val raw = prefs.getString("room_order_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                arr.optString(i).ifEmpty { null }?.let { out.add(it) }
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setRoomOrder(areaIds: List<String>) {
        val arr = org.json.JSONArray()
        for (id in areaIds) arr.put(id)
        prefs.edit().putString("room_order_json", arr.toString()).apply()
    }

    /**
     * Round 24, item 6: per-room ENTITY order (which card sits
     * where inside one room's grid), as a JSON object mapping
     * area id (or "unassigned" for No room) to an ordered array
     * of entity ids. Like roomOrder, this is presentation only —
     * HA area membership never changes. A missing or corrupt
     * entry loads as empty (the HA order is the fallback, via
     * resolveOrder at the render site); unknown ids are dropped
     * there, never here.
     */
    fun roomEntityOrders(): Map<String, List<String>> {
        val raw = prefs.getString("room_entity_order_json", null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val out = mutableMapOf<String, List<String>>()
            for (key in obj.keys()) {
                val arr = obj.optJSONArray(key) ?: continue
                val ids = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    arr.optString(i).ifEmpty { null }?.let { ids.add(it) }
                }
                out[key] = ids
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun roomEntityOrder(areaId: String?): List<String> =
        roomEntityOrders()[areaId ?: "unassigned"] ?: emptyList()

    fun setRoomEntityOrder(areaId: String?, entityIds: List<String>) {
        val all = roomEntityOrders().toMutableMap()
        all[areaId ?: "unassigned"] = entityIds
        val obj = org.json.JSONObject()
        for ((k, v) in all) {
            val arr = org.json.JSONArray()
            for (id in v) arr.put(id)
            obj.put(k, arr)
        }
        prefs.edit().putString("room_entity_order_json", obj.toString()).apply()
    }

    // ---- Shape picker (Settings -> Shapes, per-entity detail) ----

    /** Global default badge shape key, or null = the domain default. */
    var globalBadgeShape: String?
        get() = prefs.getString("shape_global_badge", null)
        set(value) = prefs.edit().putString("shape_global_badge", value).apply()

    /** Global default card-outline shape key, or null = the default corners. */
    var globalCardShape: String?
        get() = prefs.getString("shape_global_card", null)
        set(value) = prefs.edit().putString("shape_global_card", value).apply()

    private fun shapeOverrides(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val out = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val keyName = keys.next()
                out[keyName] = obj.optString(keyName)
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun setShapeOverride(storageKey: String, current: Map<String, String>, entityId: String, shapeKey: String?) {
        val obj = org.json.JSONObject()
        for ((id, value) in current) obj.put(id, value)
        if (shapeKey == null) obj.remove(entityId) else obj.put(entityId, shapeKey)
        prefs.edit().putString(storageKey, obj.toString()).apply()
    }

    /** Per-entity badge shape overrides (entity id -> shape key). */
    fun badgeShapeOverrides(): Map<String, String> = shapeOverrides("shape_badge_overrides_json")

    /** Records or clears one per-entity badge shape override; null clears back to the default. */
    fun setBadgeShapeOverride(entityId: String, shapeKey: String?) =
        setShapeOverride("shape_badge_overrides_json", badgeShapeOverrides(), entityId, shapeKey)

    /** Per-entity card-outline shape overrides (entity id -> shape key). */
    fun cardShapeOverrides(): Map<String, String> = shapeOverrides("shape_card_overrides_json")

    // ---- Per-entity card customization (customization round, item 2) ----
    // Same JSON-object pattern as the shape overrides: corrupt data
    // loads as empty, never a crash; a null value clears the override.

    private fun stringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val out = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val keyName = keys.next()
                obj.optString(keyName).ifEmpty { null }?.let { out[keyName] = it }
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun setStringMap(storageKey: String, current: Map<String, String>, entityId: String, value: String?) {
        val obj = org.json.JSONObject()
        for ((id, v) in current) obj.put(id, v)
        if (value == null) obj.remove(entityId) else obj.put(entityId, value)
        prefs.edit().putString(storageKey, obj.toString()).apply()
    }

    /** Per-entity display titles (entity id -> custom title). */
    fun customTitles(): Map<String, String> = stringMap("card_custom_titles_json")
    fun setCustomTitle(entityId: String, title: String?) =
        setStringMap("card_custom_titles_json", customTitles(), entityId, title?.takeIf { it.isNotBlank() })

    /** Per-entity icon keys (entity id -> CARD_ICON_OPTIONS key). */
    fun customIconKeys(): Map<String, String> = stringMap("card_custom_icons_json")
    fun setCustomIconKey(entityId: String, iconKey: String?) =
        setStringMap("card_custom_icons_json", customIconKeys(), entityId, iconKey)

    /** Per-entity tile-color preset keys (entity id -> TILE_PRESETS key). */
    fun customTilePresets(): Map<String, String> = stringMap("card_custom_tiles_json")
    fun setCustomTilePreset(entityId: String, presetKey: String?) =
        setStringMap("card_custom_tiles_json", customTilePresets(), entityId, presetKey)

    /** Records or clears one per-entity card-outline shape override; null clears back to the default. */
    fun setCardShapeOverride(entityId: String, shapeKey: String?) =
        setShapeOverride("shape_card_overrides_json", cardShapeOverrides(), entityId, shapeKey)

    // ---- Domain defaults (feedback round 15, item 5) ----
    // What "Domain default" means, per domain (e.g. "light" — a
    // socket-named lamp is still a light, so defaults key off
    // domain, never entity name). Resolution everywhere is:
    // per-entity override > domain default > global > built-in.
    // Same JSON-object pattern as the shape overrides: corrupt
    // data loads as empty, never a crash; null clears the default.

    /** Per-domain default badge shape keys (domain -> shape key). */
    fun domainBadgeShapes(): Map<String, String> = shapeOverrides("shape_domain_badge_json")
    fun setDomainBadgeShape(domain: String, shapeKey: String?) =
        setShapeOverride("shape_domain_badge_json", domainBadgeShapes(), domain, shapeKey)

    /** Per-domain default card-outline shape keys (domain -> shape key). */
    fun domainCardShapes(): Map<String, String> = shapeOverrides("shape_domain_card_json")
    fun setDomainCardShape(domain: String, shapeKey: String?) =
        setShapeOverride("shape_domain_card_json", domainCardShapes(), domain, shapeKey)

    /** Per-domain default tile-color preset keys (domain -> TILE_PRESETS key). */
    fun domainTilePresets(): Map<String, String> = stringMap("card_domain_tiles_json")
    fun setDomainTilePreset(domain: String, presetKey: String?) =
        setStringMap("card_domain_tiles_json", domainTilePresets(), domain, presetKey)
}
