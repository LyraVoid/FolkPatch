package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.theme.refreshTheme

@Composable
fun GeneralInterfaceSection(
    flat: Boolean,
    highlightKey: String?,
) {
    val prefs = APApplication.sharedPreferences

    SegmentedColumn(
        title = stringResource(R.string.settings_section_general_interface),
        flat = flat,
        highlightKey = highlightKey,
    ) {
        item(key = "general_expressive_motion") {
            var expressiveMotion by remember { mutableStateOf(prefs.getBoolean("expressive_motion", false)) }
            SegmentedSwitchItem(
                icon = Icons.Outlined.Waves,
                title = stringResource(R.string.settings_expressive_motion),
                summary = stringResource(R.string.settings_expressive_motion_summary),
                checked = expressiveMotion,
                onCheckedChange = {
                    expressiveMotion = it
                    prefs.edit { putBoolean("expressive_motion", it) }
                    refreshTheme.value = true
                },
            )
        }
    }
}
