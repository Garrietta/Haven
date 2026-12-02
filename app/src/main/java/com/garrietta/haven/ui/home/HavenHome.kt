package com.garrietta.haven.ui.home

import com.garrietta.haven.data.statusCardKey
import com.garrietta.haven.ui.components.reportCardBounds
import com.garrietta.haven.ui.components.hideWhenMorphSource
import com.garrietta.haven.ui.components.reportCardColor
import com.garrietta.haven.ui.components.reportCardShape
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.indication
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.Screen
import com.garrietta.haven.data.DeviceFacts
import com.garrietta.haven.data.HaEntity
import com.garrietta.haven.data.HomePlace
import com.garrietta.haven.data.SECURITY_CAMERAS
import com.garrietta.haven.data.StatusCard
import com.garrietta.haven.data.StatusKind
import com.garrietta.haven.data.GROUP_GREENHOUSE
import com.garrietta.haven.data.isLeftover
import com.garrietta.haven.data.climateLine
import com.garrietta.haven.data.curated
import com.garrietta.haven.data.homeGroups
import com.garrietta.haven.data.homeStatus
import com.garrietta.haven.data.isLightShownOnHome
import com.garrietta.haven.data.isWideTile
import com.garrietta.haven.data.peopleHome
import com.garrietta.haven.data.placeLine
import com.garrietta.haven.data.shortName
import com.garrietta.haven.data.tapToggles
import com.garrietta.haven.data.tileActive
import com.garrietta.haven.data.tileState
import com.garrietta.haven.ui.components.DomainBadge
import com.garrietta.haven.ui.components.HavenLockup
import com.garrietta.haven.ui.components.LocalWideLayout
import com.garrietta.haven.ui.components.SectionTitle
import com.garrietta.haven.ui.components.accentFor
import com.garrietta.haven.ui.components.formatCondition
import com.garrietta.haven.ui.components.isDarkBackdrop
import com.garrietta.haven.ui.controls.entityIcon
import com.garrietta.haven.ui.screens.CameraQuadrant
import com.garrietta.haven.ui.screens.rememberCardCustom
import com.garrietta.haven.ui.theme.Corner
import com.garrietta.haven.ui.theme.StateFamily
import com.garrietta.haven.ui.theme.colors
import com.garrietta.haven.ui.theme.leafCard
import com.garrietta.haven.ui.theme.pressBounce
import org.json.JSONObject

/*
 * Home (the 2026-11 redesign). It is organized the way the house is
 * lived in, top to bottom:
 *
 *  1. The house at a glance: the brand, the weather and who is home.
 *  2. The status deck: one card per kind of thing the house has
 *     (climate, security, lights, the garage, the greenhouse, the
 *     vacuum, TV and audio), each saying how it is in a word or two and
 *     colored only when something is running or wants a look. A card
 *     opens its page.
 *  3. The cameras, as a carousel of their pictures.
 *  4. The devices, in groups by what they are (climate, lights, doors,
 *     the greenhouse, plugs, the vacuum, TV and audio), each group a
 *     heading (with what is on) over its devices as tiles. A tile is the device: a tap does
 *     what a tap can safely do (lights and plugs flip; a garage door, a
 *     lock or a thermostat opens its control), a long press opens the
 *     device. The thermostat's tile is wide and takes − and + directly.
 *
 * Unfolded, the overview (1-3) takes the left pane and the places the
 * right. What is shown and how it is grouped is decided in
 * data/HomeLayout.kt; this file only draws it.
 */

@Composable
fun HavenHome(vm: HavenViewModel, navigate: (Screen) -> Unit) {
    val states by vm.states.collectAsState()
    val entityDevices by vm.entityDevices.collectAsState()
    val deviceInfo by vm.deviceInfo.collectAsState()
    val auxiliary by vm.auxiliaryEntities.collectAsState()
    val lightOverrides = vm.settingsStore.homeLightOverrides()
    // Home goes by the devices alone (not Home Assistant's areas), and
    // leaves out leftovers: what has not answered for a week.
    val now = System.currentTimeMillis()
    val tileOrder = vm.settingsStore.homeTileOrder()
    // With the household's layout dashboard, Home shows its Home page's
    // sections and devices; without one, devices grouped by what they are.
    val layout by vm.dashboardLayout.collectAsState()
    val homePage = layout?.page(com.garrietta.haven.data.LAYOUT_HOME)
    val places = remember(states, entityDevices, deviceInfo, auxiliary, lightOverrides, tileOrder, homePage) {
        if (homePage != null) com.garrietta.haven.data.layoutPlaces(
            homePage, states,
            shownOnHome = { com.garrietta.haven.data.isShownOnHome(it, lightOverrides) },
            tileOrder = tileOrder,
        ) else homeGroups(
            states, entityDevices,
            deviceInfo.mapValues { (_, d) -> DeviceFacts(d.name, d.model, d.service) },
            auxiliary,
            nowMillis = now,
            shownOnHome = { com.garrietta.haven.data.isShownOnHome(it, lightOverrides) },
            tileOrder = tileOrder,
        )
    }
    val nameOf = rememberLayoutNamer(vm, if (homePage != null) layout?.names.orEmpty() else emptyMap())
    val status = remember(states, places, nameOf, layout) { homeStatus(states, places, now, nameOf) + com.garrietta.haven.data.layoutStatusCards(layout, states) }
    val cameraIds = if (homePage != null) com.garrietta.haven.data.layoutCameras(homePage, states)
    else curated(vm.securityCameraIds(states), vm.curation(SECURITY_CAMERAS)) { id ->
        states[id]?.let { !isLeftover(it, now) } == true
    }
    val weather = states.values.firstOrNull { it.domain == "weather" }
    val people = remember(states) { peopleHome(states.values.filter { it.domain == "device_tracker" }) }
    val connection by vm.connection.collectAsState()
    val connectionLine: @Composable () -> Unit = {
        com.garrietta.haven.ui.screens.ConnectionLine(connection, states.isNotEmpty()) { vm.reconnectNow() }
    }
    var sheet by rememberSaveable { mutableStateOf<StatusKind?>(null) }

    val onStatus: (StatusCard) -> Unit = { card ->
        when (card.kind) {
            // A card opens a popup over Home, never another tab.
            StatusKind.Climate -> navigate(Screen.ClimatePopup)
            StatusKind.Security -> navigate(Screen.SecurityPopup)
            StatusKind.Garage -> card.entityIds.singleOrNull()?.let { navigate(Screen.EntityDetail(it)) } ?: run { sheet = card.kind }
            StatusKind.Greenhouse -> navigate(Screen.GreenhousePanel)
            StatusKind.Vacuum -> navigate(Screen.VacuumPanel)
            StatusKind.Lights, StatusKind.Media -> sheet = card.kind
            StatusKind.Page -> card.pagePath?.let { navigate(Screen.LayoutPagePopup(it)) }
        }
    }
    val carry = remember { TileCarry() }
    val actions = TileActions(vm, navigate, nameOf, carry)

    if (LocalWideLayout.current) {
        Row(Modifier.fillMaxSize().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
            Column(
                Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 20.dp),
            ) {
                HomeHeader(weather, people)
                connectionLine()
                Spacer(Modifier.height(20.dp))
                StatusGrid(status, onStatus)
                if (cameraIds.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle("Cameras")
                    Spacer(Modifier.height(8.dp))
                    for (id in cameraIds) {
                        CameraQuadrant(vm, id, Modifier.fillMaxWidth().aspectRatio(16f / 9f).padding(bottom = 8.dp), RoundedCornerShape(Corner.lg))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(0.58f).fillMaxHeight()) {
                // As many columns as keep a tile at least 180dp wide.
                val columns = ((maxWidth + 8.dp) / (180.dp + 8.dp)).toInt().coerceIn(2, 4)
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    places(places, states, columns = columns, actions = actions, navigate = navigate)
                }
            }
        }
    } else {
        val columns = tileColumns(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp)
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 112.dp)) {
            item(key = "header") {
                HomeHeader(weather, people, Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
                Box(Modifier.padding(horizontal = 20.dp)) { connectionLine() }
                Spacer(Modifier.height(16.dp))
            }
            item(key = "status") {
                StatusRow(status, onStatus)
            }
            if (cameraIds.isNotEmpty()) {
                item(key = "cameras") {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle("Cameras", Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(8.dp))
                    CameraCarousel(vm, cameraIds)
                }
            }
            places(places, states, columns = columns, actions = actions, navigate = navigate, horizontal = 16.dp)
        }
    }

    sheet?.let { kind ->
        val ids = status.firstOrNull { it.kind == kind }?.entityIds.orEmpty()
        CategorySheet(
            title = status.firstOrNull { it.kind == kind }?.title.orEmpty(),
            ids = ids,
            states = states,
            actions = actions,
            onDismiss = { sheet = null },
        )
    }
}

/** What a tile does when tapped, held, or nudged. */
internal class TileActions(
    val vm: HavenViewModel,
    val navigate: (Screen) -> Unit,
    val nameOf: (HaEntity) -> String,
    val carry: TileCarry = TileCarry(),
    /** Where a drop goes instead of Home's stored order: a dashboard page writes it to the dashboard. */
    val onDrop: ((place: HomePlace, moved: String, target: String) -> Unit)? = null,
) {
    /** Puts a carried tile down where it was dropped and keeps the group's new order. */
    fun drop(place: HomePlace) {
        val (moved, target) = carry.drop() ?: return
        onDrop?.let { it(place, moved, target); return }
        vm.settingsStore.setHomeTileOrder(place.id, com.garrietta.haven.data.movedOnto(place.entityIds, moved, target))
        vm.bumpCardCustom()
    }

    /** Sets a light's brightness or a fan's speed to [percent], or turns it off at 0. */
    fun setLevel(entity: HaEntity, percent: Int) {
        val id = entity.entityId
        when (entity.domain) {
            "light" -> if (percent <= 0) vm.turnOff(id) else vm.callService("light", "turn_on", id, JSONObject().put("brightness_pct", percent))
            "fan" -> if (percent <= 0) vm.turnOff(id) else vm.callService("fan", "set_percentage", id, JSONObject().put("percentage", percent))
        }
    }

    fun tap(entity: HaEntity) = when {
        tapToggles(entity) -> vm.toggle(entity.entityId)
        entity.domain == "vacuum" -> navigate(Screen.VacuumPanel)
        entity.domain == "media_player" -> navigate(Screen.MediaPanel(entity.entityId))
        else -> navigate(Screen.EntityDetail(entity.entityId))
    }

    fun open(entity: HaEntity) = navigate(Screen.EntityDetail(entity.entityId))

    /** Press and hold: the tile's options (color, icon, name). */
    fun options(entity: HaEntity) = vm.openCardSettings(entity.entityId)

    /** Moves a thermostat's set point by [delta] degrees, or both ends of its range in heat-and-cool. */
    fun nudge(entity: HaEntity, delta: Int) {
        val data = JSONObject()
        val low = entity.attrDouble("target_temp_low")
        val high = entity.attrDouble("target_temp_high")
        val single = entity.attrDouble("temperature")
        when {
            single != null -> data.put("temperature", single + delta)
            low != null && high != null -> data.put("target_temp_low", low + delta).put("target_temp_high", high + delta)
            else -> return
        }
        vm.callService("climate", "set_temperature", entity.entityId, data)
    }
}

// ---- The house at a glance ----

@Composable
internal fun HomeHeader(weather: HaEntity?, people: List<String>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HavenLockup(Modifier.weight(1f), markSize = 30.dp)
            if (weather != null) {
                val temp = weather.attrDouble("temperature")?.let { "${Math.round(it)}°" }
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = if (people.isEmpty()) 0.dp else 12.dp)) {
                    Text(temp ?: "", style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
                    Text(formatCondition(weather.state), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
            // Who is home: an initial each, overlapping like a little group.
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                people.take(4).forEachIndexed { index, name ->
                    // People are not a state: their initials take the color style's own accents.
                    val (fill, ink) = if (index % 2 == 0) scheme.primary to scheme.onPrimary else scheme.tertiary to scheme.onTertiary
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(scheme.background).padding(2.dp)
                            .clip(CircleShape).background(fill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(name.take(1), style = MaterialTheme.typography.labelLarge, color = ink)
                    }
                }
            }
        }
        if (people.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                when (people.size) {
                    1 -> "${people[0]} is home"
                    2 -> "${people[0]} and ${people[1]} are home"
                    else -> "${people.size} people are home"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

// ---- The status deck ----

private fun statusIcon(card: StatusCard): ImageVector = when (card.kind) {
    StatusKind.Climate -> Icons.Rounded.Thermostat
    StatusKind.Security -> Icons.Rounded.Security
    StatusKind.Lights -> Icons.Rounded.Lightbulb
    StatusKind.Garage -> Icons.Rounded.Garage
    StatusKind.Greenhouse -> Icons.Rounded.Grass
    StatusKind.Vacuum -> Icons.Rounded.CleaningServices
    StatusKind.Media -> Icons.Rounded.Tv
    StatusKind.Page -> when (card.pagePath) {
        com.garrietta.haven.data.LAYOUT_ROOMS -> Icons.Rounded.Weekend
        com.garrietta.haven.data.LAYOUT_HOUSE -> Icons.Rounded.Handyman
        "automations" -> Icons.Rounded.SmartToy
        else -> Icons.Rounded.Dashboard
    }
}

@Composable
internal fun StatusRow(cards: List<StatusCard>, onCard: (StatusCard) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(cards, key = { statusCardKey(it) }) { card -> StatusCardView(card, Modifier.width(136.dp)) { onCard(card) } }
    }
}

/**
 * The status deck as small pills that stay at the top of Home: each
 * card's badge, what it is about and how it is, in one line. A pill
 * opens what its card opens.
 */
@Composable
internal fun StatusPills(cards: List<StatusCard>, onCard: (StatusCard) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(cards, key = { statusCardKey(it) }) { card -> StatusPill(card) { onCard(card) } }
    }
}

@Composable
private fun StatusPill(card: StatusCard, onClick: () -> Unit) {
    val isDark = isDarkBackdrop(MaterialTheme.colorScheme.background)
    val colors = card.family.colors(isDark)
    val container by animateColorAsState(colors.container, label = "statusPill")
    val ink = colors.onContainer
    val key = statusCardKey(card)
    val shape = RoundedCornerShape(percent = 50)
    Row(
        Modifier
            .height(48.dp)
            .reportCardBounds(key)
            .reportCardShape(key, shape)
            .reportCardColor(key, container)
            .clip(shape)
            .background(container)
            .clickable(onClickLabel = card.title, role = Role.Button, onClick = onClick)
            .padding(start = 6.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(statusBadgeShape(card)).background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(statusIcon(card), contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(card.title, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.75f), maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Text(card.value, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
    }
}

@Composable
internal fun StatusGrid(cards: List<StatusCard>, onCard: (StatusCard) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in cards.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (card in row) StatusCardView(card, Modifier.weight(1f)) { onCard(card) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * A status card: its icon in a badge, what it is about, and how it is, the
 * words under the badge so a narrow card still says them whole. Quiet at
 * rest, its family's color when something is on or wants a look.
 */
@Composable
private fun StatusCardView(card: StatusCard, modifier: Modifier, onClick: () -> Unit) {
    val isDark = isDarkBackdrop(MaterialTheme.colorScheme.background)
    val colors = card.family.colors(isDark)
    val container by animateColorAsState(colors.container, label = "statusContainer")
    val ink = colors.onContainer
    val key = statusCardKey(card)
    Column(
        modifier
            .height(124.dp)
            .reportCardBounds(key)
            .reportCardShape(key, RoundedCornerShape(Corner.xl))
            .reportCardColor(key, container)
            .clip(RoundedCornerShape(Corner.xl))
            .background(container)
            .clickable(onClickLabel = card.title, role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // A badge is a shape, never a box: each kind of card wears its own.
        Box(
            Modifier.size(40.dp).clip(statusBadgeShape(card)).background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(statusIcon(card), contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(card.title, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.8f), maxLines = 1)
            Text(card.value, style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Each kind of status card's badge, one of Material's expressive shapes. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun statusBadgeShape(card: StatusCard): androidx.compose.ui.graphics.Shape {
    val polygon = when (card.kind) {
        StatusKind.Climate -> androidx.compose.material3.MaterialShapes.Cookie9Sided
        StatusKind.Security -> androidx.compose.material3.MaterialShapes.Gem
        StatusKind.Lights -> androidx.compose.material3.MaterialShapes.Sunny
        StatusKind.Garage -> androidx.compose.material3.MaterialShapes.Square
        StatusKind.Greenhouse -> androidx.compose.material3.MaterialShapes.Clover4Leaf
        StatusKind.Vacuum -> androidx.compose.material3.MaterialShapes.Circle
        StatusKind.Media -> androidx.compose.material3.MaterialShapes.Cookie4Sided
        // A page's card: Rooms an arch, House a pentagon, any other page a pill.
        StatusKind.Page -> when (card.pagePath) {
            com.garrietta.haven.data.LAYOUT_ROOMS -> androidx.compose.material3.MaterialShapes.Arch
            com.garrietta.haven.data.LAYOUT_HOUSE -> androidx.compose.material3.MaterialShapes.Pentagon
            else -> androidx.compose.material3.MaterialShapes.Pill
        }
    }
    return polygon.toShape()
}

// ---- Cameras ----

/**
 * The cameras as a tall accordion under Home's pills: the one in front
 * large, the next ones narrowing beside it, each growing as it is swiped
 * into front. Its height follows the width it has (portrait cards folded,
 * landscape unfolded) so it never runs off a short screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CameraAccordion(vm: HavenViewModel, ids: List<String>, modifier: Modifier = Modifier) {
    if (ids.isEmpty()) return
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        val (itemWidth, height) = cameraAccordionSize(maxWidth.value)
        val state = rememberCarouselState { ids.size }
        HorizontalMultiBrowseCarousel(
            state = state,
            preferredItemWidth = itemWidth.dp,
            itemSpacing = 8.dp,
            modifier = Modifier.fillMaxWidth().height(height.dp),
        ) { index ->
            CameraQuadrant(
                vm, ids[index], Modifier.fillMaxSize().maskClip(RoundedCornerShape(Corner.xl)),
                visibleWindow = { carouselItemDrawInfo.maskRect },
            )
        }
    }
}

/**
 * The camera accordion's front card width and its height, in dp, for a
 * row [widthDp] wide: on a phone's width a tall card (about 3:4) with room
 * beside it for the next ones; from 600dp a wide one (about 4:3).
 */
internal fun cameraAccordionSize(widthDp: Float): Pair<Float, Float> =
    if (widthDp < 600f) {
        val item = (widthDp * 0.66f).coerceIn(200f, 300f)
        item to (item * 4f / 3f).coerceAtMost(380f)
    } else {
        val item = (widthDp * 0.54f).coerceIn(320f, 560f)
        item to (item * 0.72f).coerceAtMost(400f)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraCarousel(vm: HavenViewModel, ids: List<String>) {
    val state = rememberCarouselState { ids.size }
    HorizontalMultiBrowseCarousel(
        state = state,
        preferredItemWidth = 260.dp,
        itemSpacing = 8.dp,
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.fillMaxWidth().height(170.dp),
    ) { index ->
        CameraQuadrant(
            vm, ids[index], Modifier.fillMaxSize().maskClip(RoundedCornerShape(Corner.lg)),
            visibleWindow = { carouselItemDrawInfo.maskRect },
        )
    }
}

// ---- Places ----

private fun LazyListScope.places(
    places: List<HomePlace>,
    states: Map<String, HaEntity>,
    columns: Int,
    actions: TileActions,
    navigate: (Screen) -> Unit,
    horizontal: Dp = 0.dp,
) {
    for (place in places) {
        item(key = "place-" + place.id) {
            PlaceHeading(place, states, navigate, actions.nameOf, Modifier.padding(horizontal = horizontal + 4.dp).padding(top = 20.dp, bottom = 8.dp))
        }
        // Rows of tiles; a wide tile takes a row of its own.
        val rows = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        for (id in place.entityIds) {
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
        rows.forEachIndexed { r, row ->
            item(key = "row-" + place.id + "-" + row.first()) {
                // A row takes its tallest tile's height, so a name on two
                // lines grows the row instead of pushing the state off the tile.
                Row(
                    Modifier.zIndex(if (actions.carry.carried in row) 1f else 0f)
                        .padding(horizontal = horizontal).padding(bottom = 8.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for ((c, id) in row.withIndex()) {
                        val entity = states[id] ?: continue
                        if (isWideTile(entity)) {
                            ThermostatTile(entity, actions, Modifier.weight(1f), r * columns + c)
                        } else {
                            DeviceTile(entity, place, actions, Modifier.weight(1f), r * columns + c)
                        }
                    }
                    val wide = row.size == 1 && states[row[0]]?.let(::isWideTile) == true
                    if (!wide) repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun PlaceHeading(place: HomePlace, states: Map<String, HaEntity>, navigate: (Screen) -> Unit, nameOf: (HaEntity) -> String, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    // The greenhouse has a page of its own (automations, watering).
    val opens: (() -> Unit)? = when (place.name) {
        GROUP_GREENHOUSE -> ({ navigate(Screen.GreenhousePanel) })
        com.garrietta.haven.data.GROUP_VACUUM -> ({ navigate(Screen.VacuumPanel) })
        else -> null
    }
    Row(
        modifier.fillMaxWidth().then(if (opens != null) Modifier.clickable(onClickLabel = "Open ${place.name}", onClick = opens) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(place.name, style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
            val line = placeLine(place, states, nameOf)
            if (line.isNotEmpty()) {
                Text(line, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (opens != null) Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant)
    }
}

/**
 * A device as a tile: its badge, its name, what it is doing. At rest it
 * sits quietly on the page; switched on, open or playing it takes its
 * family's container, or the color its owner gave it. A tap does what a
 * tap can safely do, and a light or plug's tile has a small button in the
 * corner for its full controls; press and hold for the tile's options
 * (color, icon, name). A press springs it down a little.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DeviceTile(
    entity: HaEntity,
    place: HomePlace,
    actions: TileActions,
    modifier: Modifier,
    index: Int,
    /** The dashboard's card for this tile: its actions and features are then Home Assistant's. */
    spec: com.garrietta.haven.data.LayoutCard.Tile? = null,
    onAction: ((com.garrietta.haven.data.HaAction) -> Unit)? = null,
) {
    val vm = actions.vm
    val scheme = MaterialTheme.colorScheme
    val custom = rememberCardCustom(vm)
    val isDark = isDarkBackdrop(scheme.background)
    val haptics = LocalHapticFeedback.current
    val active = tileActive(entity)
    val preset = com.garrietta.haven.data.tilePresetFor(custom.tilePresets, entity.entityId, custom.domainTilePresets, entity.domain)
    val family = when {
        !active -> StateFamily.Quiet
        preset != null -> preset.family
        else -> com.garrietta.haven.data.domainFamily(entity) ?: StateFamily.On
    }
    val colors = family.colors(isDark)
    val container by animateColorAsState(if (active) colors.container else scheme.surfaceContainer, label = "tileContainer")
    val ink = if (active) colors.onContainer else scheme.onSurface
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val carry = actions.carry
    val carried = carry.carried == entity.entityId
    val under = carry.over == entity.entityId
    val scale by animateFloatAsState(
        when {
            carried -> 1.06f
            pressed || under -> 0.94f
            else -> 1f
        },
        pressBounce(), label = "tilePress",
    )
    val name = custom.titles[entity.entityId]?.takeIf { it.isNotBlank() } ?: shortName(actions.nameOf(entity), place.name)
    val accent = accentFor(entity.entityId)
    val badge = com.garrietta.haven.ui.components.tileBadgePair(custom.tilePresets, custom.domainTilePresets, entity, isDark, scheme, accent)
    // A level slid across the tile, shown while the finger is down and sent on release.
    var sliding by remember { mutableStateOf<Float?>(null) }
    val featured = spec != null && hasDrawnFeatures(spec.features)
    // A tile with its own controls is not also slid across.
    val startLevel = if (featured) null else slideLevel(entity)
    val tapIt: () -> Unit = {
        if (spec != null && onAction != null) onAction(com.garrietta.haven.data.tileTapAction(spec)) else actions.tap(entity)
    }
    val holdIt: () -> Unit = {
        val hold = spec?.hold
        if (hold != null && onAction != null && hold.action != "none") onAction(hold) else actions.options(entity)
    }
    val canCarry = place.id != SHEET_PLACE
    val shape = leafCard(index)
    Box(
        modifier
            .heightIn(min = TILE_ROW_HEIGHT).fillMaxHeight()
            // Where the tile is, its outline and color, so its popup grows out of it and shrinks back into it.
            .reportCardBounds(entity.entityId).reportCardShape(entity.entityId, shape).reportCardColor(entity.entityId, container)
            .then(if (canCarry) Modifier.hideWhenMorphSource(entity.entityId) else Modifier)
            .onGloballyPositioned { if (canCarry) carry.place(entity.entityId, place.id, it.boundsInRoot()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (carried) {
                    translationX = carry.offset.x
                    translationY = carry.offset.y
                    shadowElevation = 16.dp.toPx()
                    this.shape = shape
                    clip = true
                }
            }
            .clip(shape)
            .background(container)
            .then(if (under) Modifier.border(3.dp, com.garrietta.haven.ui.theme.HavenChrome.capsule, shape) else Modifier)
            .indication(interaction, androidx.compose.material3.ripple())
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(label = name) { tapIt(); true }
                onLongClick(label = "Options for $name") { holdIt(); true }
            }
            .tileGestures(entity.entityId, interaction) {
                TileHand(
                    tap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tapIt()
                    },
                    hold = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        holdIt()
                    },
                    slide = startLevel?.let { level ->
                        TileSlide(
                            start = { sliding = level.toFloat() },
                            by = { fraction ->
                                val before = sliding ?: level.toFloat()
                                val next = (before + fraction * 100f).coerceIn(0f, 100f)
                                if ((before / 10).toInt() != (next / 10).toInt()) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                sliding = next
                            },
                            end = {
                                sliding?.let { actions.setLevel(entity, Math.round(it)) }
                                sliding = null
                            },
                        )
                    },
                    pickUp = {
                        if (canCarry) {
                            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            carry.pickUp(entity.entityId, place.id)
                        }
                    },
                    move = { if (canCarry) carry.move(it) },
                    drop = { if (canCarry) actions.drop(place) },
                )
            },
    ) {
        // The level being slid: a fill from the left in the family's accent.
        sliding?.let { level ->
            Box(Modifier.matchParentSize()) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(level / 100f).background(StateFamily.Light.colors(isDark).accent.copy(alpha = 0.35f)))
            }
        }
        // A 2×1 tile: half a row wide, one row tall; the badge beside the name and what it is doing.
        // A dashboard tile has no arrow (its tap and its icon do what the dashboard says) and may have controls under it.
        val opens = spec == null && tapToggles(entity)
        Column(Modifier.fillMaxSize().padding(start = 10.dp, end = if (opens) 30.dp else 12.dp, top = 10.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val iconTap = spec?.let { com.garrietta.haven.data.tileIconTapAction(it) }
                DomainBadge(
                    entity, entityIcon(custom.iconKeys, entity), accent,
                    Modifier.size(36.dp).then(
                        if (iconTap != null && onAction != null) Modifier.clip(CircleShape).clickable(
                            onClickLabel = if (iconTap.action == "toggle") "Toggle $name" else "Open $name", role = Role.Button,
                        ) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onAction(iconTap) } else Modifier,
                    ),
                    badgeOverride = badge,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        sliding?.let { if (it < 0.5f) "Off" else "${Math.round(it)}%" } ?: tileState(entity),
                        style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (featured) {
                Spacer(Modifier.height(10.dp))
                TileFeatureStrip(entity, spec!!.features, vm, accent = if (active) colors.accent else scheme.primary, ink = ink)
            }
        }
        if (opens) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 32.dp, height = 48.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Open $name", role = Role.Button) { actions.open(entity) }
                    .semantics { contentDescription = "Open $name" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = ink.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
            }
        }
    }
}

/**
 * The thermostat, two tiles wide: the temperature inside in large type,
 * what it is doing, and − and + that move the set point (both ends of the
 * range in heat-and-cool). A tap anywhere else opens the full control.
 */
@Composable
internal fun ThermostatTile(entity: HaEntity, actions: TileActions, modifier: Modifier, index: Int) {
    val isDark = isDarkBackdrop(MaterialTheme.colorScheme.background)
    val family = when (entity.attrString("hvac_action")) {
        "heating" -> StateFamily.Heat
        "cooling" -> StateFamily.Cool
        else -> StateFamily.Quiet
    }
    val colors = family.colors(isDark)
    val container by animateColorAsState(if (family == StateFamily.Quiet) MaterialTheme.colorScheme.surfaceContainer else colors.container, label = "thermostat")
    val ink = if (family == StateFamily.Quiet) MaterialTheme.colorScheme.onSurface else colors.onContainer
    val inside = entity.attrDouble("current_temperature")?.let { "${Math.round(it)}°" } ?: "—"
    val humidity = entity.attrDouble("current_humidity")?.let { " · ${Math.round(it)}%" }.orEmpty()
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val name = actions.nameOf(entity)
    Row(
        modifier
            .height(124.dp)
            .reportCardBounds(entity.entityId).reportCardShape(entity.entityId, leafCard(index)).reportCardColor(entity.entityId, container)
            .hideWhenMorphSource(entity.entityId)
            .clip(leafCard(index))
            .background(container)
            .indication(interaction, androidx.compose.material3.ripple())
            .semantics(mergeDescendants = false) {
                role = Role.Button
                onClick(label = "Open $name") { actions.open(entity); true }
                onLongClick(label = "Options for $name") { actions.options(entity); true }
            }
            // A tap opens the thermostat; press and hold for the tile's options.
            .tileGestures(entity.entityId, interaction) {
                TileHand(
                    tap = { actions.open(entity) },
                    hold = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        actions.options(entity)
                    },
                    slide = null,
                    pickUp = {},
                    move = {},
                    drop = {},
                )
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(actions.nameOf(entity), style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(inside, style = MaterialTheme.typography.displaySmall, color = ink)
            Text(climateLine(entity) + humidity, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val canNudge = entity.attrDouble("temperature") != null ||
            (entity.attrDouble("target_temp_low") != null && entity.attrDouble("target_temp_high") != null)
        if (canNudge) {
            val tonal = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (family == StateFamily.Quiet) MaterialTheme.colorScheme.surfaceContainerHighest else colors.accent,
                contentColor = if (family == StateFamily.Quiet) MaterialTheme.colorScheme.onSurface else colors.onAccent,
            )
            FilledTonalIconButton(
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); actions.nudge(entity, -1) },
                colors = tonal,
                modifier = Modifier.size(48.dp),
            ) { Icon(Icons.Rounded.Remove, contentDescription = "Lower") }
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); actions.nudge(entity, 1) },
                colors = tonal,
                modifier = Modifier.size(48.dp),
            ) { Icon(Icons.Rounded.Add, contentDescription = "Raise") }
        }
    }
}

// ---- A category's devices (lights, TV and audio) ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategorySheet(
    title: String,
    ids: List<String>,
    states: Map<String, HaEntity>,
    actions: TileActions,
    onDismiss: () -> Unit,
) {
    // Opens straight to its full height: a half-open sheet would cut the tiles off mid-row.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
            val members = ids.mapNotNull(states::get)
            for ((r, row) in members.chunked(2).withIndex()) {
                Row(Modifier.padding(bottom = 8.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((c, entity) in row.withIndex()) {
                        DeviceTile(entity, HomePlace(SHEET_PLACE, "", null, emptyList()), actions, Modifier.weight(1f), r * 2 + c)
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * A layout page's sections as Home draws its groups: each section's
 * heading (with its readings and what is on), its cameras, then its
 * devices as tiles, [columns] to a row. Used by the Rooms and House
 * popups and for the Climate page's controls. [include] narrows which
 * devices are drawn; a section left with nothing is skipped.
 */
@Composable
internal fun LayoutSections(
    vm: HavenViewModel,
    page: com.garrietta.haven.data.LayoutPage,
    navigate: (Screen) -> Unit,
    columns: Int,
    include: (HaEntity) -> Boolean = { true },
) {
    val states by vm.states.collectAsState()
    val layout by vm.dashboardLayout.collectAsState()
    val nameOf = rememberLayoutNamer(vm, layout?.names.orEmpty())
    val carry = remember { TileCarry() }
    val actions = TileActions(vm, navigate, nameOf, carry)
    val tileOrder = vm.settingsStore.homeTileOrder()
    var first = true
    for (section in page.sections) {
        val cameras = com.garrietta.haven.data.sectionCameras(section, states).filter { id -> states[id]?.let(include) == true }
        val place = com.garrietta.haven.data.layoutPlace(page.path, section, states, tileOrder = tileOrder, include = include)
        if (place == null && cameras.isEmpty()) continue
        val heading = place ?: HomePlace(com.garrietta.haven.data.layoutPlaceId(page.path, section.title), section.title, null, emptyList())
        PlaceHeading(heading, states, navigate, nameOf, Modifier.padding(horizontal = 4.dp).padding(top = if (first) 4.dp else 20.dp, bottom = 8.dp))
        first = false
        for (row in cameras.chunked(columns.coerceAtMost(2))) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (id in row) CameraQuadrant(vm, id, Modifier.weight(1f).aspectRatio(16f / 9f), RoundedCornerShape(Corner.lg))
            }
        }
        if (place == null) continue
        val rows = com.garrietta.haven.data.tileRows(place.entityIds, states, columns)
        rows.forEachIndexed { r, row ->
            Row(
                Modifier.zIndex(if (actions.carry.carried in row) 1f else 0f)
                    .padding(bottom = 8.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((c, id) in row.withIndex()) {
                    val entity = states[id] ?: continue
                    if (isWideTile(entity)) ThermostatTile(entity, actions, Modifier.weight(1f), r * columns + c)
                    else DeviceTile(entity, place, actions, Modifier.weight(1f), r * columns + c)
                }
                val wide = row.size == 1 && states[row[0]]?.let(::isWideTile) == true
                if (!wide) repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Names for tiles laid out by the dashboard: a name given in Haven first,
 * then the name the dashboard gives the tile, then Haven's own.
 */
@Composable
internal fun rememberLayoutNamer(vm: HavenViewModel, names: Map<String, String>): (HaEntity) -> String {
    val base = com.garrietta.haven.ui.screens.rememberEntityNamer(vm)
    val custom = com.garrietta.haven.ui.screens.rememberCardCustom(vm)
    return remember(base, custom, names) {
        { e -> custom.titles[e.entityId]?.trim()?.takeIf { it.isNotEmpty() } ?: names[e.entityId] ?: base(e) }
    }
}

/** A layout page as a popup over Home (Rooms, House, Automations, …): its title, then its sections. */
@Composable
fun LayoutPagePopupScreen(vm: HavenViewModel, path: String, navigate: (Screen) -> Unit) {
    val layout by vm.dashboardLayout.collectAsState()
    val page = layout?.page(path)
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        com.garrietta.haven.ui.screens.PagePopupHeader(page?.title ?: path.replaceFirstChar { it.uppercase() })
        Spacer(Modifier.height(12.dp))
        if (page == null) {
            Text(
                "This page comes from the Retro Home dashboard in Home Assistant, which Haven could not read.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LayoutSections(vm, page, navigate, columns = 2)
        }
    }
}

/** Tile columns for a page [widthDp] wide: as many as keep a 2×1 tile at least 170dp wide, two to four. */
internal fun tileColumns(widthDp: Int): Int = ((widthDp - 32 + 8) / (170 + 8)).coerceIn(2, 4)

/** A tile's height: one row. Two tiles share a row, so a tile is 2×1 in Home Assistant's terms. */
internal val TILE_ROW_HEIGHT = 64.dp

/** The place a status card's sheet gives its tiles: they cannot be carried there. */
private const val SHEET_PLACE = "sheet"

/**
 * The level a finger slides across a tile: a dimmable light's brightness
 * or a fan's speed, in percent (0 when it is off). Null for a tile with
 * no level, which a sideways slide leaves alone.
 */
internal fun slideLevel(entity: HaEntity): Int? = when (entity.domain) {
    "light" -> {
        val dimmable = entity.attrList("supported_color_modes")?.any { it != "onoff" } == true || entity.attrInt("brightness") != null
        if (!dimmable) null else if (entity.state == "on") ((entity.attrInt("brightness") ?: 255) * 100 + 127) / 255 else 0
    }
    "fan" -> entity.attrInt("percentage")?.let { if (entity.state == "on") it else 0 }
    else -> null
}
