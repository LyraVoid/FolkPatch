package me.bmax.apatch.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T> SegmentedChoiceMenu(
    title: String,
    icon: ImageVector? = null,
    choices: List<Pair<T, String>>,
    selected: T?,
    summary: String? = null,
    valueLabel: String? = null,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var press by remember { mutableStateOf<IntOffset?>(null) }
    var anchor by remember { mutableStateOf<IntOffset?>(null) }
    Box(Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            press = down.position.round()
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                } while (event.changes.any { it.pressed })
            } finally {
                press = null
            }
        }
    }) {
        SegmentedValueItem(
            title = title,
            icon = icon,
            summary = summary,
            value = valueLabel ?: choices.firstOrNull { it.first == selected }?.second,
            showChevron = false,
            enabled = enabled && choices.isNotEmpty(),
            onClick = {
                anchor = press
                expanded = true
            },
        )
        Box(Modifier.matchParentSize().layout { measurable, constraints ->
            val point = anchor ?: IntOffset(constraints.maxWidth / 2, constraints.maxHeight)
            val placeable = measurable.measure(Constraints.fixed(0, 0))
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeable.place(point.x, point.y)
            }
        }) {
            DropdownMenuPopup(
                expanded = expanded && enabled && choices.isNotEmpty(),
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(index = 0, count = 1),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    choices.forEachIndexed { index, (value, label) ->
                        SelectableDropdownMenuItem(
                            text = { Text(label) },
                            selected = value == selected,
                            selectedLeadingIcon = { Icon(Icons.Filled.Check, contentDescription = null) },
                            shapes = MenuDefaults.itemShape(index = index, count = choices.size),
                            onClick = {
                                expanded = false
                                if (value != selected) onSelect(value)
                            },
                        )
                    }
                }
            }
        }
    }
}
