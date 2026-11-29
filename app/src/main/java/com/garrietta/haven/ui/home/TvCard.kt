package com.garrietta.haven.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.TvOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.Screen
import com.garrietta.haven.data.LayoutCard
import com.garrietta.haven.ui.controls.SelectDropdown
import com.garrietta.haven.ui.controls.ServiceSlider
import com.garrietta.haven.ui.theme.Corner
import com.garrietta.haven.ui.theme.leafCard
import org.json.JSONObject

/*
 * The dashboard's TV card (custom:retro-tv-card) as Haven draws it: the
 * TV's name, input and power; a live screenshot of what the streaming
 * stick shows, with the title, app and playing/paused over it; the input
 * dropdown; back, rewind, play/pause, fast-forward and home for the stick;
 * and the TV's volume with mute. The screenshot is the stick's media
 * player picture (the ADB integration's screen capture), shown only while
 * the TV is on and on the stick's input.
 */

/** Whether the stick's screenshot is what the TV is showing. */
internal fun tvShowsPlayer(tvState: String?, sourceState: String?, playerState: String?, playerSource: String): Boolean =
    tvState != null && tvState != "off" && tvState != "unavailable" &&
        playerState != null && playerState != "off" && playerState != "unavailable" &&
        (sourceState == null || sourceState == playerSource)

@Composable
internal fun TvCard(vm: HavenViewModel, card: LayoutCard.Tv, navigate: (Screen) -> Unit, index: Int) {
    val states by vm.states.collectAsState()
    val tv = states[card.tv]
    val source = card.source?.let(states::get)
    val player = card.player?.let(states::get)
    val scheme = MaterialTheme.colorScheme
    val on = tv != null && tv.state != "off" && tv.state != "unavailable"
    val sourceName = source?.state?.takeIf { it != "unknown" && it != "unavailable" } ?: tv?.attrString("source")
    val showing = tvShowsPlayer(tv?.state, source?.state, player?.state, card.playerSource)
    val title = card.title?.let { states[it]?.state }?.takeIf { it !in setOf("Nothing playing", "unknown", "unavailable", "") }
    val app = card.app?.let { states[it]?.state }?.takeIf { it !in setOf("unknown", "unavailable", "") }
    val playback = card.playback?.let { states[it]?.state }?.takeIf { it !in setOf("unknown", "unavailable", "", "Idle") }

    // The screenshot: the player's picture, fetched again whenever its address changes (each capture).
    val picture = if (showing) player?.attrString("entity_picture") else null
    var shot by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(picture) {
        if (picture == null) { shot = null; return@LaunchedEffect }
        vm.client.fetchImageBitmap(picture)?.let { shot = it }
    }
    fun call(domain: String, service: String, entity: String?, data: JSONObject? = null) { if (entity != null) vm.callService(domain, service, entity, data) }
    fun key(command: String) { card.remote?.let { vm.callService("remote", "send_command", it, JSONObject().put("command", command)) } }

    Surface(color = scheme.surfaceContainer, shape = leafCard(index), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // The TV: name, what it is on, power.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tv, contentDescription = null, tint = scheme.primary, modifier = Modifier.padding(horizontal = 4.dp).size(26.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.name ?: tv?.friendlyName ?: "TV", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    Text(
                        when { tv == null -> ""; on -> sourceName ?: "On"; tv.state == "unavailable" -> "Unavailable"; else -> "Off" },
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalIconButton(
                    onClick = { call("media_player", if (on) "turn_off" else "turn_on", card.tv) },
                    colors = if (on) IconButtonDefaults.filledTonalIconButtonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
                    else IconButtonDefaults.filledTonalIconButtonColors(),
                    shape = MaterialTheme.shapes.large,
                ) { Icon(Icons.Filled.PowerSettingsNew, contentDescription = if (on) "Turn off" else "Turn on") }
            }

            // The screen. Video surfaces are black by design (as camera tiles), with white text over a dark fade.
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(Corner.lg))
                    .background(Color.Black)
                    .clickable(onClickLabel = "Open") { navigate(Screen.EntityDetail(if (showing && card.player != null) card.player else card.tv)) },
            ) {
                val bitmap = shot
                if (showing && bitmap != null) {
                    Image(bitmap.asImageBitmap(), contentDescription = title ?: "What the TV is showing", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.TvOff, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(32.dp))
                        Text(if (!on) "TV is off" else sourceName ?: "On", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
                    }
                }
                if (showing) {
                    Column(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                            .padding(start = 14.dp, end = 14.dp, top = 24.dp, bottom = 12.dp),
                    ) {
                        Text(title ?: "Nothing playing", style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val line = listOfNotNull(app, playback).joinToString(" · ")
                        if (line.isNotEmpty()) Text(line.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }

            // The input.
            if (source != null) SelectDropdown(source, vm)

            // The stick's keys.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable
                fun keyButton(icon: ImageVector, label: String, main: Boolean = false, onClick: () -> Unit) = FilledTonalIconButton(
                    onClick = onClick, enabled = showing, modifier = Modifier.weight(1f).height(46.dp), shape = MaterialTheme.shapes.large,
                    colors = if (main) IconButtonDefaults.filledTonalIconButtonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
                    else IconButtonDefaults.filledTonalIconButtonColors(),
                ) { Icon(icon, contentDescription = label) }
                keyButton(Icons.AutoMirrored.Filled.ArrowBack, "Back") { key("BACK") }
                keyButton(Icons.Filled.FastRewind, "Rewind") { key("MEDIA_REWIND") }
                keyButton(if (playback == "Playing") Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play or pause", main = true) {
                    call("media_player", "media_play_pause", card.player)
                }
                keyButton(Icons.Filled.FastForward, "Fast forward") { key("MEDIA_FAST_FORWARD") }
                keyButton(Icons.Filled.Home, "Home") { key("HOME") }
            }

            // The TV's volume.
            if (tv != null) Row(verticalAlignment = Alignment.CenterVertically) {
                val muted = tv.attrBool("is_volume_muted") == true
                FilledTonalIconButton(
                    onClick = { call("media_player", "volume_mute", card.tv, JSONObject().put("is_volume_muted", !muted)) },
                    enabled = on, shape = MaterialTheme.shapes.large, modifier = Modifier.size(46.dp),
                ) { Icon(if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = if (muted) "Unmute" else "Mute") }
                Spacer(Modifier.width(8.dp))
                ServiceSlider(((tv.attrDouble("volume_level") ?: 0.0) * 100).toFloat(), 0f..100f, { v ->
                    call("media_player", "volume_set", card.tv, JSONObject().put("volume_level", v / 100.0))
                }, scheme.primary, Modifier.weight(1f), formatValue = { "${Math.round(it)}" })
            }
        }
    }
}
