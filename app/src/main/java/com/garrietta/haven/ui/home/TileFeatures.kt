package com.garrietta.haven.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.Screen
import com.garrietta.haven.data.HaAction
import com.garrietta.haven.data.HaEntity
import com.garrietta.haven.data.TileFeature
import com.garrietta.haven.ui.components.ChoiceRow
import com.garrietta.haven.ui.components.layoutScreen
import com.garrietta.haven.ui.controls.SelectDropdown
import com.garrietta.haven.ui.controls.ServiceSlider
import org.json.JSONObject

/*
 * Home Assistant's tile behaviour, translated: what a dashboard action
 * does, and each tile feature (the controls under a tile) as Haven's own
 * control. A feature Haven has no version of is left out rather than
 * drawn as something it is not.
 */

/** Does what a dashboard [action] says, for the tile's [entity]. */
fun performHaAction(
    action: HaAction,
    entity: HaEntity,
    vm: HavenViewModel,
    navigate: (Screen) -> Unit,
    openUrl: (String) -> Unit,
) {
    val id = entity.entityId
    when (action.action) {
        "more-info" -> navigate(Screen.EntityDetail(action.targetEntities.firstOrNull() ?: id))
        "toggle" -> when (entity.domain) {
            "cover" -> vm.toggleCover(id)
            "lock" -> vm.toggleLock(id)
            "scene", "script" -> vm.turnOn(id)
            "button", "input_button" -> vm.callService(entity.domain, "press", id)
            else -> vm.toggle(id)
        }
        "navigate" -> action.navigationPath?.let { path ->
            val view = path.trimEnd('/').substringAfterLast('/')
            if (vm.dashboardLayout.value?.page(view) != null) navigate(layoutScreen(view))
        }
        "perform-action", "call-service" -> action.service?.let { service ->
            val domain = service.substringBefore('.')
            val name = service.substringAfter('.')
            val data = JSONObject().apply { action.data.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }
            val targets = action.targetEntities.ifEmpty { listOf(id) }
            for (target in targets) vm.callService(domain, name, target, data.takeIf { it.length() > 0 })
        }
        "url" -> action.url?.let(openUrl)
        else -> Unit // "none"
    }
}

/** The features Haven draws, in the dashboard's order. */
private val DRAWN = setOf(
    "select-options", "light-brightness", "cover-open-close", "cover-position", "media-player-volume-slider",
    "media-player-volume-buttons", "media-player-playback", "target-temperature", "climate-hvac-modes", "vacuum-commands",
    "alarm-modes", "fan-speed", "target-humidity", "lock-commands", "toggle",
)

/** Whether any of [features] has a Haven control. */
fun hasDrawnFeatures(features: List<TileFeature>): Boolean = features.any { it.type in DRAWN }

/** A tile's features as Haven's controls, under its name, in the tile's own colors. */
@Composable
fun TileFeatureStrip(entity: HaEntity, features: List<TileFeature>, vm: HavenViewModel, accent: Color, ink: Color, modifier: Modifier = Modifier) {
    val drawn = features.filter { it.type in DRAWN }
    if (drawn.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (feature in drawn) Feature(entity, feature, vm, accent, ink)
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, accent: Color, ink: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick, modifier = modifier.height(44.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.copy(alpha = 0.18f), contentColor = ink),
        shape = MaterialTheme.shapes.large,
    ) { Icon(icon, contentDescription = label) }
}

@Composable
private fun Stepper(label: String?, value: Double?, accent: Color, ink: Color, modifier: Modifier = Modifier, onStep: (Int) -> Unit) {
    Row(
        modifier.background(accent.copy(alpha = 0.12f), MaterialTheme.shapes.large).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundButton(Icons.Filled.Remove, "Lower", accent.copy(alpha = 0f), ink) { onStep(-1) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (label != null) Text(label, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
            Text(value?.let { "${com.garrietta.haven.data.fmtDegrees(it)}°" } ?: "—", style = MaterialTheme.typography.titleMedium, color = ink)
        }
        RoundButton(Icons.Filled.Add, "Raise", accent.copy(alpha = 0f), ink) { onStep(1) }
    }
}

@Composable
private fun Feature(entity: HaEntity, feature: TileFeature, vm: HavenViewModel, accent: Color, ink: Color) {
    val id = entity.entityId
    when (feature.type) {
        "select-options" -> SelectDropdown(entity, vm, container = accent.copy(alpha = 0.14f), content = ink)

        "light-brightness" -> {
            val level = if (entity.state == "on") ((entity.attrInt("brightness") ?: 255) * 100f / 255f) else 0f
            ServiceSlider(level, 0f..100f, { v ->
                if (v < 1f) vm.turnOff(id) else vm.callService("light", "turn_on", id, JSONObject().put("brightness_pct", Math.round(v)))
            }, accent, formatValue = { "${Math.round(it)}%" })
        }

        "cover-position" -> ServiceSlider((entity.attrInt("current_position") ?: 0).toFloat(), 0f..100f, { v ->
            vm.callService("cover", "set_cover_position", id, JSONObject().put("position", Math.round(v)))
        }, accent, formatValue = { "${Math.round(it)}%" })

        "cover-open-close" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Icons.Filled.KeyboardArrowUp, "Open", accent, ink, Modifier.weight(1f)) { vm.callService("cover", "open_cover", id) }
            RoundButton(Icons.Filled.Stop, "Stop", accent, ink, Modifier.weight(1f)) { vm.callService("cover", "stop_cover", id) }
            RoundButton(Icons.Filled.KeyboardArrowDown, "Close", accent, ink, Modifier.weight(1f)) { vm.callService("cover", "close_cover", id) }
        }

        "media-player-volume-slider" -> Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceSlider(((entity.attrDouble("volume_level") ?: 0.0) * 100).toFloat(), 0f..100f, { v ->
                vm.callService("media_player", "volume_set", id, JSONObject().put("volume_level", v / 100.0))
            }, accent, Modifier.weight(1f), formatValue = { "${Math.round(it)}" })
            Spacer(Modifier.width(8.dp))
            val muted = entity.attrBool("is_volume_muted") == true
            RoundButton(if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, if (muted) "Unmute" else "Mute", accent, ink) {
                vm.callService("media_player", "volume_mute", id, JSONObject().put("is_volume_muted", !muted))
            }
        }

        "media-player-volume-buttons" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Icons.Filled.Remove, "Volume down", accent, ink, Modifier.weight(1f)) { vm.callService("media_player", "volume_down", id) }
            RoundButton(Icons.Filled.Add, "Volume up", accent, ink, Modifier.weight(1f)) { vm.callService("media_player", "volume_up", id) }
        }

        "media-player-playback" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Icons.Filled.SkipPrevious, "Previous", accent, ink, Modifier.weight(1f)) { vm.callService("media_player", "media_previous_track", id) }
            RoundButton(if (entity.state == "playing") Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play or pause", accent, ink, Modifier.weight(1f)) {
                vm.callService("media_player", "media_play_pause", id)
            }
            RoundButton(Icons.Filled.SkipNext, "Next", accent, ink, Modifier.weight(1f)) { vm.callService("media_player", "media_next_track", id) }
        }

        "target-temperature" -> {
            val step = com.garrietta.haven.data.setpointStep(entity)
            val low = entity.attrDouble("target_temp_low")
            val high = entity.attrDouble("target_temp_high")
            val single = entity.attrDouble("temperature")
            if (single == null && low != null && high != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stepper("Heat to", low, accent, ink, Modifier.weight(1f)) { d ->
                        vm.callService("climate", "set_temperature", id, JSONObject().put("target_temp_low", low + d * step).put("target_temp_high", high))
                    }
                    Stepper("Cool to", high, accent, ink, Modifier.weight(1f)) { d ->
                        vm.callService("climate", "set_temperature", id, JSONObject().put("target_temp_low", low).put("target_temp_high", high + d * step))
                    }
                }
            } else {
                Stepper(null, single, accent, ink, Modifier.fillMaxWidth()) { d ->
                    single?.let { vm.callService("climate", "set_temperature", id, JSONObject().put("temperature", it + d * step)) }
                }
            }
        }

        "climate-hvac-modes" -> {
            val modes = feature.options.ifEmpty { entity.attrList("hvac_modes")?.mapNotNull { it as? String }.orEmpty() }
            ChoiceRow(modes.map { it to com.garrietta.haven.data.hvacModeLabel(it) }, entity.state, { mode ->
                vm.callService("climate", "set_hvac_mode", id, JSONObject().put("hvac_mode", mode))
            })
        }

        "vacuum-commands" -> {
            val commands = feature.options.ifEmpty { listOf("start_pause", "return_home", "locate") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in commands) {
                    val (icon, label, service) = when (c) {
                        "start_pause" -> Triple(if (entity.state == "cleaning") Icons.Filled.Pause else Icons.Filled.PlayArrow, "Start or pause", if (entity.state == "cleaning") "pause" else "start")
                        "stop" -> Triple(Icons.Filled.Stop, "Stop", "stop")
                        "return_home" -> Triple(Icons.Filled.Home, "Go home", "return_to_base")
                        "locate" -> Triple(Icons.Filled.MyLocation, "Locate", "locate")
                        "clean_spot" -> Triple(Icons.Filled.MyLocation, "Clean spot", "clean_spot")
                        else -> continue
                    }
                    RoundButton(icon, label, accent, ink, Modifier.weight(1f)) { vm.callService("vacuum", service, id) }
                }
            }
        }

        "alarm-modes" -> {
            val modes = feature.options.ifEmpty { listOf("armed_home", "armed_away", "disarmed") }
            ChoiceRow(modes.map { it to alarmLabel(it) }, entity.state, { mode ->
                val service = when (mode) {
                    "disarmed" -> "alarm_disarm"
                    else -> "alarm_" + mode.replace("armed_", "arm_")
                }
                vm.callService("alarm_control_panel", service, id)
            })
        }

        "fan-speed" -> ServiceSlider((if (entity.state == "on") entity.attrInt("percentage") ?: 0 else 0).toFloat(), 0f..100f, { v ->
            if (v < 1f) vm.turnOff(id) else vm.callService("fan", "set_percentage", id, JSONObject().put("percentage", Math.round(v)))
        }, accent, formatValue = { "${Math.round(it)}%" })

        "target-humidity" -> {
            val min = (entity.attrDouble("min_humidity") ?: 0.0).toFloat()
            val max = (entity.attrDouble("max_humidity") ?: 100.0).toFloat()
            ServiceSlider((entity.attrDouble("humidity") ?: min.toDouble()).toFloat(), min..max, { v ->
                vm.callService(entity.domain, "set_humidity", id, JSONObject().put("humidity", Math.round(v)))
            }, accent, formatValue = { "${Math.round(it)}%" })
        }

        "lock-commands" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Icons.Filled.Lock, "Lock", accent, ink, Modifier.weight(1f)) { vm.callService("lock", "lock", id) }
            RoundButton(Icons.Filled.LockOpen, "Unlock", accent, ink, Modifier.weight(1f)) { vm.callService("lock", "unlock", id) }
        }

        "toggle" -> com.garrietta.haven.ui.components.PillToggle(entity.state == "on", { vm.toggle(id) }, accent)
    }
}

private fun alarmLabel(mode: String): String = when (mode) {
    "armed_home" -> "Home"
    "armed_away" -> "Away"
    "armed_night" -> "Night"
    "armed_vacation" -> "Vacation"
    "armed_custom_bypass" -> "Custom"
    "disarmed" -> "Off"
    else -> mode
}
