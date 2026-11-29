package com.garrietta.haven.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.Screen
import com.garrietta.haven.data.LayoutCard
import com.garrietta.haven.ui.components.isDarkBackdrop
import com.garrietta.haven.ui.theme.Corner
import com.garrietta.haven.ui.theme.StateFamily
import com.garrietta.haven.ui.theme.leafCard
import com.garrietta.haven.ui.theme.colors
import kotlinx.coroutines.delay

/*
 * The dashboard's device cards as Haven draws them: the garage door as one
 * big button whose door rolls up, lamps that glow, and the vacuum driving
 * along a track as it cleans. Colors come from the state families; the
 * rules (when the door moves, how far the vacuum has got) are pure
 * functions beside them, tested.
 */

/** How far the garage door is open, 0 (shut) to 1 (open), for a cover state. */
internal fun garageOpenFraction(state: String?): Float = if (state == "open" || state == "opening") 1f else 0f

/** The service a tap on the garage asks for, by the door's state. */
internal fun garageService(state: String?): String = if (state == "closed" || state == "closing") "open_cover" else "close_cover"

/**
 * How far along its run the vacuum is, 0..0.94: the larger of area and
 * time so far against its average run (lifetime totals over lifetime
 * runs), held short of the end until the run is reported done. Area is in
 * m² ([totalArea] in ft² or m²), time in seconds ([totalHours] in hours).
 */
internal fun vacuumProgress(area: Double, seconds: Double, totalArea: Double?, areaInFeet: Boolean, totalHours: Double?, runs: Double?): Float {
    if (runs == null || runs <= 0) return 0f
    val areaAvg = totalArea?.let { (if (areaInFeet) it / 10.764 else it) / runs }
    val timeAvg = totalHours?.let { it * 3600 / runs }
    val byArea = if (areaAvg != null && areaAvg > 0) area / areaAvg else 0.0
    val byTime = if (timeAvg != null && timeAvg > 0) seconds / timeAvg else 0.0
    return maxOf(byArea, byTime).coerceIn(0.0, 0.94).toFloat()
}

private fun since(iso: String?): String {
    val ms = iso?.let { runCatching { java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() } ?: return ""
    val s = (System.currentTimeMillis() - ms) / 1000
    return when {
        s < 60 -> "just now"
        s < 3600 -> "${s / 60} min"
        s < 86400 -> "${s / 3600} h ${(s % 3600) / 60} min"
        else -> "${s / 86400} d"
    }
}

/** The garage door: tap twice to move it; the door rolls up at the opener's real speed while it moves. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GarageCard(vm: HavenViewModel, card: LayoutCard.Garage, navigate: (Screen) -> Unit, index: Int) {
    val states by vm.states.collectAsState()
    val door = states[card.entity]
    val state = door?.state
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkBackdrop(scheme.background)
    val haptics = LocalHapticFeedback.current
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
    val moving = state == "opening" || state == "closing"
    val travelMs = ((door?.attrDouble("transition_duration") ?: 15.0) * 1000).toInt().coerceAtLeast(4000)
    val open by animateFloatAsState(garageOpenFraction(state), tween(if (moving) travelMs else 900), label = "garageDoor")
    val family = (if (state == "open" || state == "opening") StateFamily.Alert else StateFamily.Secure).colors(dark)
    val words = when (state) { "open" -> "Open"; "closed" -> "Closed"; "opening" -> "Opening…"; "closing" -> "Closing…"; else -> "Unavailable" }
    val action = if (garageService(state) == "open_cover") "open" else "close"

    Surface(
        color = scheme.surfaceContainer, shape = leafCard(index),
        modifier = Modifier.fillMaxWidth().combinedClickable(
            role = Role.Button,
            onClickLabel = if (armed) "${action.replaceFirstChar { it.uppercase() }} the garage" else "Get ready to $action",
            onLongClick = { navigate(Screen.EntityDetail(card.entity)) },
        ) {
            if (door == null) return@combinedClickable
            if (!armed) { armed = true; haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); return@combinedClickable }
            armed = false
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            vm.callService("cover", garageService(state), card.entity)
        },
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(card.name ?: "Garage door", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    Text(
                        words + if (state == "open" || state == "closed") " · ${since(door?.lastChanged)}" else "",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (armed) "Tap again to $action" else "Tap to $action",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (armed) family.accent else scheme.onSurfaceVariant,
                )
            }
            // The front of the house: the long low metal roof, the brick front, the windows and porch, and
            // the garage door rolling up into the house over the car.
            val roofColor = StateFamily.Alert.colors(dark).accent
            val brick = StateFamily.Heat.colors(dark)
            val green = StateFamily.On.colors(dark)
            val edge = if (armed) family.accent else scheme.outline
            Canvas(Modifier.fillMaxWidth().aspectRatio(400f / 132f)) {
                val sx = size.width / 400f; val sy = size.height / 132f
                fun o(x: Float, y: Float) = Offset(x * sx, (y - 24f) * sy)
                fun sz(w: Float, h: Float) = Size(w * sx, h * sy)
                fun rect(c: androidx.compose.ui.graphics.Color, x: Float, y: Float, w: Float, h: Float) = drawRect(c, o(x, y), sz(w, h))
                // driveway and lawn
                drawPath(Path().apply { val a = o(26f, 140f); moveTo(a.x, a.y); o(130f, 140f).let { lineTo(it.x, it.y) }; o(156f, 156f).let { lineTo(it.x, it.y) }; o(4f, 156f).let { lineTo(it.x, it.y) }; close() }, scheme.outline)
                rect(green.container, 0f, 140f, 400f, 16f)
                // the brick front, and the darker garage wing
                rect(brick.accent, 14f, 56f, 378f, 84f)
                var y = 56f
                while (y < 140f) { drawLine(brick.container.copy(alpha = 0.5f), o(14f, y), o(392f, y), strokeWidth = 0.8f * sy); y += 6f }
                rect(brick.onContainer.copy(alpha = 0.85f), 14f, 56f, 128f, 84f)
                // the garage: inside with the car, and the door slid up by how open it is
                rect(scheme.inverseSurface, 26f, 68f, 104f, 72f)
                val car = scheme.inverseOnSurface.copy(alpha = 0.45f)
                drawRoundRect(car, o(50f, 118f), sz(56f, 16f), CornerRadius(5f * sx))
                drawPath(Path().apply { o(58f, 118f).let { moveTo(it.x, it.y) }; o(64f, 106f).let { lineTo(it.x, it.y) }; o(92f, 106f).let { lineTo(it.x, it.y) }; o(99f, 118f).let { lineTo(it.x, it.y) }; close() }, car)
                drawCircle(car, 4.5f * sx, o(62f, 135f)); drawCircle(car, 4.5f * sx, o(94f, 135f))
                val lift = 62f * open
                clipRect(26f * sx, (68f - 24f) * sy, 130f * sx, (140f - 24f) * sy) {
                    rect(scheme.surfaceContainerLowest, 26f, 68f - lift, 104f, 72f)
                    for (sy0 in listOf(86f, 104f, 122f)) drawLine(scheme.outlineVariant, o(26f, sy0 - lift), o(130f, sy0 - lift), strokeWidth = 1.2f * sy)
                    for (px in listOf(32f, 56f, 82f, 106f)) rect(scheme.inverseSurface.copy(alpha = 0.8f), px, 73f - lift, 18f, 6f)
                }
                drawRect(edge, o(26f, 68f), sz(104f, 72f), style = Stroke(if (armed) 3f * sx else 1.5f * sx))
                // windows with shutters
                fun window(x: Float, wy: Float, w: Float, h: Float, shutter: Float) {
                    rect(scheme.surfaceContainerLowest, x - shutter - 2f, wy, shutter, h)
                    rect(scheme.inverseSurface, x, wy, w, h)
                    drawRect(scheme.surfaceContainerLowest, o(x, wy), sz(w, h), style = Stroke(2f * sx))
                    rect(scheme.surfaceContainerLowest, x + w + 2f, wy, shutter, h)
                }
                window(169f, 72f, 40f, 42f, 7f); window(314f, 72f, 22f, 40f, 6f); window(357f, 74f, 20f, 36f, 5f)
                // the porch: front door and railing
                rect(scheme.surfaceContainerLowest, 246f, 76f, 20f, 64f)
                rect(scheme.inverseSurface, 250f, 80f, 12f, 16f)
                val rail = brick.onContainer
                drawLine(rail, o(234f, 116f), o(302f, 116f), strokeWidth = 2f * sx)
                for (rx in listOf(234f, 242f, 250f, 258f, 274f, 282f, 290f, 302f)) drawLine(rail, o(rx, 116f), o(rx, 139f), strokeWidth = 2f * sx)
                // the long low metal roof, its seams and eave
                drawPath(Path().apply { o(4f, 58f).let { moveTo(it.x, it.y) }; o(30f, 30f).let { lineTo(it.x, it.y) }; o(370f, 30f).let { lineTo(it.x, it.y) }; o(398f, 58f).let { lineTo(it.x, it.y) }; close() }, roofColor)
                for (i in 0 until 33) { val x = 22f + i * 11.4f; drawLine(scheme.scrim.copy(alpha = 0.12f), o(x, 58f), o((x - 200f) * 0.88f + 200f, 31f), strokeWidth = 0.9f * sx) }
                drawLine(scheme.surfaceContainerLowest, o(2f, 58f), o(398f, 58f), strokeWidth = 3f * sy, cap = StrokeCap.Round)
                // shrubs
                for ((bx, r) in listOf(150f to 6f, 228f to 7f, 312f to 6f)) drawCircle(green.accent, r * sx, o(bx, 138f))
            }
        }
    }
}

/** A lamp drawn as one: tap to switch, hold for its options. Its shade glows when on. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LampCard(vm: HavenViewModel, card: LayoutCard.Lamp, modifier: Modifier, index: Int) {
    val states by vm.states.collectAsState()
    val lamp = states[card.entity]
    val on = lamp?.state == "on"
    val scheme = MaterialTheme.colorScheme
    val light = StateFamily.Light.colors(isDarkBackdrop(scheme.background))
    val haptics = LocalHapticFeedback.current
    val glow by animateFloatAsState(if (on) 1f else 0f, tween(400), label = "lampGlow")
    val name = card.name ?: lamp?.friendlyName ?: "Lamp"
    Surface(
        color = if (on) light.container else scheme.surfaceContainer, shape = leafCard(index),
        modifier = modifier.heightIn(min = TILE_ROW_HEIGHT + 12.dp).combinedClickable(
            role = Role.Switch, onClickLabel = if (on) "Turn off $name" else "Turn on $name",
            onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); vm.openCardSettings(card.entity) },
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            vm.toggle(card.entity)
        },
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(width = 40.dp, height = 54.dp)) {
                val w = size.width; val h = size.height
                if (glow > 0f) drawCircle(
                    Brush.radialGradient(listOf(light.accent.copy(alpha = 0.55f * glow), light.accent.copy(alpha = 0f)), Offset(w / 2, h * 0.35f), w * 1.1f),
                    radius = w * 1.1f, center = Offset(w / 2, h * 0.35f),
                )
                val shadeFill = if (on) light.accent else scheme.surfaceContainerHighest
                val ink = if (on) light.onContainer else scheme.onSurfaceVariant
                val floor = card.style == "floor"
                val shade = Path().apply {
                    if (floor) { moveTo(w * 0.30f, h * 0.06f); lineTo(w * 0.70f, h * 0.06f); lineTo(w * 0.80f, h * 0.34f); lineTo(w * 0.20f, h * 0.34f) }
                    else { moveTo(w * 0.25f, h * 0.18f); lineTo(w * 0.75f, h * 0.18f); lineTo(w * 0.88f, h * 0.48f); lineTo(w * 0.12f, h * 0.48f) }
                    close()
                }
                drawPath(shade, shadeFill)
                drawPath(shade, ink, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                if (floor) {
                    drawRect(ink, Offset(w * 0.47f, h * 0.34f), Size(w * 0.06f, h * 0.58f))
                    drawOval(ink, Offset(w * 0.28f, h * 0.90f), Size(w * 0.44f, h * 0.08f))
                } else {
                    drawRect(ink, Offset(w * 0.47f, h * 0.48f), Size(w * 0.06f, h * 0.26f))
                    drawRoundRect(ink, Offset(w * 0.26f, h * 0.74f), Size(w * 0.48f, h * 0.12f), CornerRadius(4.dp.toPx()))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = if (on) light.onContainer else scheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    when { lamp == null || lamp.state == "unavailable" -> "Unavailable"; on -> "On"; else -> "Off" },
                    style = MaterialTheme.typography.bodySmall, color = (if (on) light.onContainer else scheme.onSurfaceVariant).copy(alpha = 0.8f),
                )
            }
        }
    }
}

/** The vacuum on a track: at its dock when parked, driving right as a clean goes on. */
@Composable
internal fun VacuumCard(vm: HavenViewModel, card: LayoutCard.Vacuum, navigate: (Screen) -> Unit, index: Int) {
    val states by vm.states.collectAsState()
    val v = states[card.entity]
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkBackdrop(scheme.background)
    val on = StateFamily.On.colors(dark)
    val state = v?.state
    val cleaning = state == "cleaning"; val paused = state == "paused"; val returning = state == "returning"
    val area = v?.attrDouble("cleaning_area") ?: 0.0
    val seconds = v?.attrDouble("cleaning_time") ?: 0.0
    fun num(id: String?): Double? = if (id == null) null else states[id]?.state?.toDoubleOrNull()
    val progress = if (cleaning || paused) vacuumProgress(
        area, seconds, num(card.totalArea), card.totalArea?.let { states[it]?.attrString("unit_of_measurement") } == "ft²", num(card.totalTime), num(card.totalCount),
    ) else 0f
    val pos by animateFloatAsState(progress, tween(1200), label = "vacuumPos")
    val run = "${Math.round(area)} m² · ${Math.round(seconds / 60)} min"
    val line = when {
        v == null -> "Unavailable"
        cleaning -> "Cleaning · $run"
        returning -> "Heading home"
        paused -> "Paused · $run"
        state == "error" -> v.attrString("error_message")?.takeIf { it.isNotBlank() } ?: "Needs help"
        state == "docked" -> if (area > 0) "Docked · last clean $run" else "Docked"
        else -> state?.replaceFirstChar { it.uppercase() } ?: ""
    }
    val battery = num(card.battery)
    Surface(color = scheme.surfaceContainer, shape = leafCard(index), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(card.name ?: v?.friendlyName ?: "Vacuum", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (battery != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Battery5Bar, contentDescription = null, tint = on.accent, modifier = Modifier.size(18.dp))
                    Text("${Math.round(battery)}%", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                }
            }
            // The track.
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerHighest)
                    .clickable(onClickLabel = "Open the vacuum") { navigate(Screen.VacuumPanel) },
            ) {
                val dockW = 34.dp; val bot = 42.dp
                val travel = maxWidth - dockW - 12.dp - bot - 10.dp
                Box(
                    Modifier.padding(start = dockW / 2 + 6.dp).align(Alignment.CenterStart).height(30.dp)
                        .width(travel * pos + bot / 2 + dockW / 2).clip(RoundedCornerShape(15.dp)).background(on.container),
                )
                Box(
                    Modifier.padding(start = 6.dp).align(Alignment.CenterStart).size(width = dockW, height = 44.dp)
                        .clip(RoundedCornerShape(10.dp)).background(scheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Home, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                Box(
                    Modifier.align(Alignment.CenterStart).offset(x = dockW + 12.dp + travel * pos).size(bot)
                        .clip(CircleShape).background(scheme.inverseSurface),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(Modifier.padding(top = 8.dp).size(8.dp).clip(CircleShape).background(if (cleaning || returning) StateFamily.Heat.colors(dark).accent else on.accent))
                }
                if (cleaning || paused) Text(
                    "~${Math.round(progress * 100)}%", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 10.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable
                fun key(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, main: Boolean = false, onClick: () -> Unit) = FilledTonalButton(
                    onClick = onClick, modifier = Modifier.weight(1f).height(44.dp), shape = MaterialTheme.shapes.large,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                    colors = if (main) ButtonDefaults.filledTonalButtonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary) else ButtonDefaults.filledTonalButtonColors(),
                ) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) }
                key(if (cleaning) "Pause" else if (paused) "Resume" else "Clean", if (cleaning) Icons.Filled.Pause else Icons.Filled.PlayArrow, main = true) {
                    vm.callService("vacuum", if (cleaning) "pause" else "start", card.entity)
                }
                key("Dock", Icons.Filled.Home) { vm.callService("vacuum", "return_to_base", card.entity) }
                key("Find", Icons.Filled.MyLocation) { vm.callService("vacuum", "locate", card.entity) }
            }
        }
    }
}
