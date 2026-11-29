package com.garrietta.haven.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garrietta.haven.HavenViewModel
import com.garrietta.haven.data.HaEntity
import org.json.JSONObject

/**
 * A select's (or input select's) options as a dropdown, as Home
 * Assistant shows them in a tile's select-options feature and in the
 * entity's more-info: the current option on a field, the list opening
 * under it, the chosen one checked. Picking one calls `select_option`.
 */
@Composable
fun SelectDropdown(
    entity: HaEntity,
    vm: HavenViewModel,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    val options = entity.attrList("options")?.mapNotNull { it as? String }.orEmpty()
    var expanded by remember { mutableStateOf(false) }
    val current = entity.state.takeIf { it in options }
    // The list opens under the field at the field's width, as Home Assistant's does.
    var fieldWidth by remember { mutableStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .onSizeChanged { fieldWidth = it.width }
                .background(container, MaterialTheme.shapes.large)
                .clickable(enabled = options.isNotEmpty(), role = Role.DropdownList, onClickLabel = "Choose") { expanded = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                current ?: if (entity.state == "unavailable" || entity.state == "unknown") "—" else entity.state,
                style = MaterialTheme.typography.bodyLarge, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = content)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(with(density) { fieldWidth.toDp() }),
            offset = androidx.compose.ui.unit.DpOffset(0.dp, 4.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(option) },
                    trailingIcon = if (option == current) ({ Icon(Icons.Filled.Check, contentDescription = "Chosen") }) else null,
                    onClick = {
                        expanded = false
                        vm.callService(entity.domain, "select_option", entity.entityId, JSONObject().put("option", option))
                    },
                )
            }
        }
    }
}
