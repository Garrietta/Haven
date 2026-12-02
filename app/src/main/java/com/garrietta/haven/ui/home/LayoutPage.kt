package com.garrietta.haven.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.garrietta.haven.ui.components.SectionTitle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.Screen
import com.garrietta.haven.data.DashboardLayout
import com.garrietta.haven.data.HaEntity
import com.garrietta.haven.data.HomePlace
import com.garrietta.haven.data.LayoutCard
import com.garrietta.haven.data.LayoutPage
import com.garrietta.haven.data.LayoutSection
import com.garrietta.haven.data.StatusKind
import com.garrietta.haven.data.addedReading
import com.garrietta.haven.data.homeStatus
import com.garrietta.haven.data.isHeadingReading
import com.garrietta.haven.data.isHumiditySensor
import com.garrietta.haven.data.isTemperatureSensor
import com.garrietta.haven.data.isWideTile
import com.garrietta.haven.data.layoutPlaces
import com.garrietta.haven.data.peopleHome
import com.garrietta.haven.ui.components.LocalWideLayout
import com.garrietta.haven.ui.components.ScreenTitle
import com.garrietta.haven.ui.components.hideWhenMorphSource
import com.garrietta.haven.ui.components.reportCardBounds
import com.garrietta.haven.ui.screens.CameraQuadrant
import com.garrietta.haven.ui.theme.Corner
import com.garrietta.haven.ui.components.isDarkBackdrop

/*
 * A view of the household's layout dashboard drawn natively: Haven's own
 * header and status deck for the dashboard's hero, a heading per section,
 * and each card as Haven's version of it (a tile, the thermostat's panel,
 * a camera's picture, a reading with its chart, the weather). The bar
 * replaces the dashboard's navigation card.
 *
 * Edits made here are made on the dashboard: a tile dropped onto another
 * takes its place there, a tile renamed or taken off in its options is
 * renamed or taken off there, and holding a section's heading adds a
 * device to it. Home Assistant then tells every open dashboard, and
 * Haven, that it changed, so the two never differ.
 */

/** Whether the layout dashboard has a view at [path]. */
@Composable
fun hasLayoutPage(vm: HavenViewModel, path: String): Boolean {
    val layout by vm.dashboardLayout.collectAsState()
    return layout?.page(path) != null
}

/** How many columns of sections a page [widthDp] wide has: one on a phone, two from 600dp, three from 1200dp. */
internal fun layoutSectionColumns(widthDp: Int): Int = when {
    widthDp >= 1200 -> 3
    widthDp >= 600 -> 2
    else -> 1
}

/** One thing in a section's flow: a half-row tile, or a card that takes the whole row. */
private sealed class Cell {
    abstract val key: String
    data class Tile(val entity: HaEntity, val spec: LayoutCard.Tile? = null) : Cell() { override val key get() = entity.entityId }
    /** A place's air: its temperature and humidity in one card, as Haven draws readings. */
    /** A lamp card: half a row, like a tile. */
    data class Lamp(val card: LayoutCard.Lamp) : Cell() { override val key get() = "lamp:" + card.entity }
    data class Reading(val reading: com.garrietta.haven.data.ClimateReading) : Cell() { override val key get() = "reading:" + reading.key }
    data class Row(override val key: String, val card: LayoutCard, val entity: HaEntity) : Cell()
}

/** A section's cards as cells, for [states]: what is gone is left out, an entity filter shows only what passes. */
private fun cellsOf(section: LayoutSection, states: Map<String, HaEntity>): List<Cell> {
    val out = mutableListOf<Cell>()
    // A section's temperature and humidity sensor cards become one reading card, where the first of them was.
    val readingSensors = section.cards.filterIsInstance<LayoutCard.Reading>().mapNotNull { states[it.entity] }
    val temperature = readingSensors.firstOrNull(::isTemperatureSensor)
    val humidity = readingSensors.firstOrNull(::isHumiditySensor)
    var readingPlaced = false
    val seen = mutableSetOf<String>()
    fun tile(id: String, spec: LayoutCard.Tile = LayoutCard.Tile(id)) {
        val e = states[id] ?: return
        if (!seen.add(id)) return
        when {
            isWideTile(e) -> out += Cell.Row("thermostat-tile:$id", spec.copy(wide = true), e)
            // A section's temperature and humidity are in its heading.
            isHeadingReading(e) -> Unit
            // A tile the dashboard gives a whole row, or one with controls under it, takes the row.
            spec.wide || com.garrietta.haven.ui.home.hasDrawnFeatures(spec.features) -> out += Cell.Row("wide:$id", spec, e)
            else -> out += Cell.Tile(e, spec)
        }
    }
    for (card in section.cards) {
        when (card) {
            is LayoutCard.Tile -> tile(card.entity, card)
            is LayoutCard.Filtered -> card.entities.filter { id -> states[id]?.state?.let { card.states.isEmpty() || it in card.states } == true }.forEach { tile(it) }
            is LayoutCard.Automations -> card.filter.resolve(states).forEach { tile(it) }
            is LayoutCard.Reading -> states[card.entity]?.let { e ->
                if (!seen.add(e.entityId)) return@let
                if (e == temperature || e == humidity) {
                    if (!readingPlaced) {
                        readingPlaced = true
                        out += Cell.Reading(
                            com.garrietta.haven.data.ClimateReading(
                                key = section.title.ifEmpty { e.entityId }, name = section.title.ifEmpty { e.friendlyName }, areaId = null,
                                temperature = temperature, humidity = humidity, outdoor = false,
                            ),
                        )
                    }
                } else if (isTemperatureSensor(e) || isHumiditySensor(e)) {
                    out += Cell.Reading(addedReading(e, emptyMap()))
                } else out += Cell.Tile(e)
            }
            is LayoutCard.Camera -> states[card.entity]?.let { if (seen.add(it.entityId)) out += Cell.Row("camera:" + it.entityId, card, it) }
            is LayoutCard.Thermostat -> states[card.entity]?.let { if (seen.add(it.entityId)) out += Cell.Row("thermostat:" + it.entityId, card, it) }
            is LayoutCard.Weather -> states[card.entity]?.let { out += Cell.Row("weather:" + it.entityId, card, it) }
            is LayoutCard.Garage -> states[card.entity]?.let { if (seen.add(it.entityId)) out += Cell.Row("garage:" + it.entityId, card, it) }
            is LayoutCard.Vacuum -> states[card.entity]?.let { if (seen.add(it.entityId)) out += Cell.Row("vacuum:" + it.entityId, card, it) }
            is LayoutCard.Lamp -> states[card.entity]?.let { if (seen.add(it.entityId)) out += Cell.Lamp(card) }
            is LayoutCard.Tv -> states[card.tv]?.let { tv ->
                listOfNotNull(card.tv, card.source, card.player).forEach { seen += it }
                out += Cell.Row("tv:" + card.tv, card, tv)
            }
        }
    }
    return out
}

/** The section's place for tiles: its id says which section a carried tile belongs to. */
private fun placeOf(page: LayoutPage, section: LayoutSection, cells: List<Cell>, readings: List<String>): HomePlace = HomePlace(
    id = "layout:${page.path}:${section.index}",
    name = section.title,
    areaId = null,
    entityIds = cells.filterIsInstance<Cell.Tile>().map { it.entity.entityId },
    readingIds = readings,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutPageScreen(vm: HavenViewModel, path: String, navigate: (Screen) -> Unit) {
    val layout by vm.dashboardLayout.collectAsState()
    val page = layout?.page(path) ?: return
    val states by vm.states.collectAsState()
    SideEffect { vm.activeLayoutPage = path }
    val nameOf = rememberLayoutNamer(vm, layout?.names.orEmpty())
    val carry = remember { TileCarry() }
    val actions = TileActions(vm, navigate, nameOf, carry, onDrop = { place, moved, target ->
        val section = place.id.substringAfterLast(':').toIntOrNull() ?: return@TileActions
        vm.moveInLayout(page.index, section, moved, target)
    })
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val perform: (HaEntity, com.garrietta.haven.data.HaAction) -> Unit = { e, a ->
        performHaAction(a, e, vm, navigate) { url -> runCatching { uri.openUri(url) } }
    }
    val wide = LocalWideLayout.current
    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    // As Home Assistant's sections view: sections side by side once there is room, each two tiles wide.
    val sectionColumns = layoutSectionColumns(widthDp)
    val columns = if (sectionColumns > 1) 2 else tileColumns(widthDp)
    var addTo by remember { mutableStateOf<LayoutSection?>(null) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 20.dp else 16.dp).padding(top = 12.dp, bottom = 112.dp),
    ) {
        if (page.hero) LayoutHero(vm, page, states, navigate, nameOf, actions)
        else ScreenTitle(page.title, Modifier.padding(start = 4.dp, bottom = 4.dp))
        val sections = page.sections
        if (sectionColumns > 1) {
            // The sections in columns, each section kept whole, each going to the shortest column so far.
            val cols = List(sectionColumns) { mutableListOf<LayoutSection>() }
            val heights = IntArray(sectionColumns)
            for (s in sections) {
                val weight = 2 + cellsOf(s, states).sumOf { if (it is Cell.Row) 3 else 1 }
                val i = heights.indices.minBy { heights[it] }
                cols[i] += s
                heights[i] += weight
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                for (col in cols) {
                    Column(Modifier.weight(1f)) {
                        col.forEachIndexed { i, s -> LayoutSectionView(vm, page, s, states, actions, navigate, columns, first = i == 0 && !page.hero, perform = perform) { addTo = s } }
                    }
                }
            }
        } else {
            sections.forEachIndexed { i, s -> LayoutSectionView(vm, page, s, states, actions, navigate, columns, first = i == 0 && !page.hero, perform = perform) { addTo = s } }
        }
    }

    addTo?.let { section ->
        AddToSectionSheet(vm, page, section, states, onDismiss = { addTo = null })
    }
}

/** The dashboard's hero as Haven's: the house at a glance and the status deck. */
@Composable
private fun LayoutHero(
    vm: HavenViewModel,
    page: LayoutPage,
    states: Map<String, HaEntity>,
    navigate: (Screen) -> Unit,
    nameOf: (HaEntity) -> String,
    actions: TileActions,
) {
    val weather = states.values.firstOrNull { it.domain == "weather" }
    val people = remember(states) { peopleHome(states.values.filter { it.domain == "device_tracker" }) }
    val connection by vm.connection.collectAsState()
    val now = System.currentTimeMillis()
    val places = remember(states, page) { layoutPlaces(page, states) }
    val status = remember(states, places, nameOf) { homeStatus(states, places, now, nameOf) }
    var sheet by rememberSaveable { mutableStateOf<StatusKind?>(null) }
    HomeHeader(weather, people, Modifier.padding(start = 4.dp))
    com.garrietta.haven.ui.screens.ConnectionLine(connection, states.isNotEmpty()) { vm.reconnectNow() }
    Spacer(Modifier.height(16.dp))
    Box(Modifier.padding(horizontal = 0.dp)) {
        StatusPills(status) { card ->
            when (card.kind) {
                StatusKind.Climate -> navigate(Screen.ClimatePopup)
                StatusKind.Security -> navigate(Screen.SecurityPopup)
                StatusKind.Garage -> card.entityIds.singleOrNull()?.let { navigate(Screen.EntityDetail(it)) } ?: run { sheet = card.kind }
                StatusKind.Greenhouse -> navigate(Screen.GreenhousePanel)
                StatusKind.Vacuum -> navigate(Screen.VacuumPanel)
                StatusKind.Lights, StatusKind.Media -> sheet = card.kind
                StatusKind.Page -> card.pagePath?.let { navigate(Screen.LayoutPagePopup(it)) }
            }
        }
    }
    // The cameras come right under the pills, as one tall accordion.
    val layout by vm.dashboardLayout.collectAsState()
    val cameras = remember(states, layout, page) { homeCameras(page, layout, states) }
    if (cameras.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        SectionTitle("Cameras", Modifier.padding(start = 4.dp))
        Spacer(Modifier.height(8.dp))
        CameraAccordion(vm, cameras)
    }
    sheet?.let { kind ->
        val card = status.firstOrNull { it.kind == kind }
        CategorySheet(title = card?.title.orEmpty(), ids = card?.entityIds.orEmpty(), states = states, actions = actions, onDismiss = { sheet = null })
    }
}

/** A section: its heading (hold it to add a device), then its cards as Haven draws them. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LayoutSectionView(
    vm: HavenViewModel,
    page: LayoutPage,
    section: LayoutSection,
    states: Map<String, HaEntity>,
    actions: TileActions,
    navigate: (Screen) -> Unit,
    columns: Int,
    first: Boolean,
    perform: (HaEntity, com.garrietta.haven.data.HaAction) -> Unit,
    onAdd: () -> Unit,
) {
    // On the page with the hero, the cameras are in its accordion, not repeated in their sections.
    val cells = cellsOf(section, states).filterNot { page.hero && it is Cell.Row && it.card is LayoutCard.Camera }
    // The heading carries the readings that are not drawn as a card of their own.
    val drawn = cells.filterIsInstance<Cell.Reading>().flatMap { listOfNotNull(it.reading.temperature?.entityId, it.reading.humidity?.entityId) }.toSet()
    val readings = section.visibleIds(states).mapNotNull(states::get).filter(::isHeadingReading).map { it.entityId }.filter { it !in drawn }
    if (cells.isEmpty() && readings.isEmpty()) return
    val place = placeOf(page, section, cells, readings)
    val dark = isDarkBackdrop(MaterialTheme.colorScheme.background)
    if (section.title.isNotEmpty() || readings.isNotEmpty()) {
        Box(
            Modifier.combinedClickable(onClick = {}, onLongClick = onAdd, onLongClickLabel = "Add a device to ${section.title}")
                .semantics { customActions = listOf(CustomAccessibilityAction("Add a device") { onAdd(); true }) },
        ) {
            PlaceHeading(place, states, navigate, actions.nameOf, Modifier.padding(horizontal = 4.dp).padding(top = if (first) 8.dp else 20.dp, bottom = 8.dp))
        }
    }
    // Half-row tiles fill rows of [columns]; cameras side by side two to a row; anything else takes a row of its own.
    var row = mutableListOf<Cell>()
    val rows = mutableListOf<List<Cell>>()
    fun isCamera(c: Cell) = c is Cell.Row && c.card is LayoutCard.Camera
    for (cell in cells) {
        if (isCamera(cell)) {
            if (row.isNotEmpty() && !isCamera(row[0])) { rows += row; row = mutableListOf() }
            row += cell
            if (row.size == 2) { rows += row; row = mutableListOf() }
        } else if (cell is Cell.Row) {
            if (row.isNotEmpty()) { rows += row; row = mutableListOf() }
            rows += listOf(cell)
        } else {
            if (row.isNotEmpty() && isCamera(row[0])) { rows += row; row = mutableListOf() }
            row += cell
            if (row.size == columns) { rows += row; row = mutableListOf() }
        }
    }
    if (row.isNotEmpty()) rows += row
    rows.forEachIndexed { r, items ->
        val single = items.singleOrNull()
        if (items.size > 1 && items.all(::isCamera)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (cell in items) CameraQuadrant(vm, (cell as Cell.Row).entity.entityId, Modifier.weight(1f).aspectRatio(16f / 9f), RoundedCornerShape(Corner.lg))
            }
        } else if (single is Cell.Row) {
            Box(Modifier.padding(bottom = 8.dp)) { RowCard(vm, single, actions, navigate, place, dark, r, perform) }
        } else {
            Row(
                Modifier.zIndex(if (items.any { it is Cell.Tile && actions.carry.carried == it.entity.entityId }) 1f else 0f)
                    .padding(bottom = 8.dp)
                    // Tiles share their tallest one's height; a reading's chart measures lazily, so its row cannot ask.
                    .then(if (items.none { it is Cell.Reading }) Modifier.height(IntrinsicSize.Min) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEachIndexed { c, cell ->
                    when (cell) {
                        is Cell.Tile -> DeviceTile(cell.entity, place, actions, Modifier.weight(1f), r * columns + c, cell.spec) { a -> perform(cell.entity, a) }
                        is Cell.Reading -> com.garrietta.haven.ui.screens.ReadingCard(
                            cell.reading, null, vm, dark, r * columns + c,
                            onOpen = { (cell.reading.temperature ?: cell.reading.humidity)?.let { navigate(Screen.EntityDetail(it.entityId)) } },
                            modifier = Modifier.weight(1f),
                        )
                        is Cell.Lamp -> LampCard(vm, cell.card, Modifier.weight(1f), r * columns + c)
                        is Cell.Row -> Unit
                    }
                }
                repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A card that takes a whole row: the thermostat's tile or panel, a camera, the weather, a tile the dashboard made wide. */
@Composable
private fun RowCard(
    vm: HavenViewModel, cell: Cell.Row, actions: TileActions, navigate: (Screen) -> Unit, place: HomePlace, dark: Boolean, index: Int,
    perform: (HaEntity, com.garrietta.haven.data.HaAction) -> Unit,
) {
    val e = cell.entity
    when (val card = cell.card) {
        is LayoutCard.Thermostat -> com.garrietta.haven.ui.screens.ThermostatControl(
            e, vm,
            Modifier.fillMaxWidth()
                .reportCardBounds(e.entityId).hideWhenMorphSource(e.entityId),
            shapeIndex = index,
            onOpen = { navigate(Screen.EntityDetail(e.entityId)) }, onLongPress = { actions.options(e) },
        )
        is LayoutCard.Camera -> CameraQuadrant(vm, e.entityId, Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(Corner.lg))
        is LayoutCard.Weather -> com.garrietta.haven.ui.screens.WeatherCard(e, dark, onOpen = { navigate(Screen.EntityDetail(e.entityId)) })
        is LayoutCard.Tv -> TvCard(vm, card, navigate, index)
        is LayoutCard.Garage -> GarageCard(vm, card, navigate, index)
        is LayoutCard.Vacuum -> VacuumCard(vm, card, navigate, index)
        is LayoutCard.Tile ->
            if (isWideTile(e)) ThermostatTile(e, actions, Modifier.fillMaxWidth(), index)
            else Row(Modifier.height(IntrinsicSize.Min)) {
                DeviceTile(e, place.copy(entityIds = place.entityIds + e.entityId), actions, Modifier.weight(1f), index, card) { a -> perform(e, a) }
            }
        else -> Unit
    }
}

/** Adds a device to a section of the dashboard: a search over the home's devices, those already on the page left out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToSectionSheet(vm: HavenViewModel, page: LayoutPage, section: LayoutSection, states: Map<String, HaEntity>, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val onPage = remember(page, states) { page.sections.flatMap { it.visibleIds(states) }.toSet() }
    val nameOf = com.garrietta.haven.ui.screens.rememberEntityNamer(vm)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(
                "Add to ${section.title.ifEmpty { page.title }}",
                style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "It is added to the dashboard in Home Assistant too.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search devices") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            Spacer(Modifier.height(12.dp))
            val q = query.trim().lowercase()
            val found = states.values
                .filter { it.entityId !in onPage && it.domain !in setOf("update", "event", "zone", "sun", "persistent_notification") }
                .filter { q.isEmpty() || nameOf(it).lowercase().contains(q) || it.entityId.contains(q) }
                .sortedBy { nameOf(it).lowercase() }
                .take(30)
            com.garrietta.haven.ui.components.MenuGroup(Modifier.fillMaxWidth()) {
                found.forEachIndexed { i, e ->
                    if (i > 0) com.garrietta.haven.ui.components.MenuDivider()
                    com.garrietta.haven.ui.components.MenuRow(
                        e.entityId, com.garrietta.haven.ui.components.shapeForDomain(e.domain), com.garrietta.haven.ui.controls.domainIcon(e),
                        nameOf(e), com.garrietta.haven.data.tileState(e),
                        onClick = {
                            vm.addToLayout(page.index, section.index, e.entityId)
                            onDismiss()
                        },
                        trailing = { androidx.compose.material3.Icon(Icons.Filled.Add, contentDescription = "Add") },
                        flat = true,
                    )
                }
            }
        }
    }
}

/**
 * The cameras Home's accordion shows: those on the Home page, then those
 * on the Security page, each once, leaving out any that are unavailable.
 */
internal fun homeCameras(home: LayoutPage, layout: com.garrietta.haven.data.DashboardLayout?, states: Map<String, HaEntity>): List<String> {
    val security = layout?.pages?.firstOrNull { it.path == "security" }
    val ids = com.garrietta.haven.data.layoutCameras(home, states) + (security?.let { com.garrietta.haven.data.layoutCameras(it, states) } ?: emptyList())
    return ids.distinct().filter { id -> states[id]?.state.let { it != null && it != "unavailable" } }
}
