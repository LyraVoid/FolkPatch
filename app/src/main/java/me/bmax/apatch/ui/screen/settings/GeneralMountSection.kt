package me.bmax.apatch.ui.screen.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSection
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.util.getKernelVersionCode
import me.bmax.apatch.util.isGkiKernel
import me.bmax.apatch.util.rootShellForResult
import me.bmax.apatch.util.setMagicMountEnabled

@Composable
fun GeneralMountSection(
    flat: Boolean,
    highlightKey: String?,
    magicMountTitle: String,
    magicMountSummary: String,
    isMagicMountEnabled: Boolean,
    onMagicMountChange: (Boolean) -> Unit,
) {
    val prefs = APApplication.sharedPreferences
    val scope = rememberCoroutineScope()

    SegmentedSection(title = stringResource(R.string.settings_section_general_mount)) {
     SegmentedColumn(flat = flat, highlightKey = highlightKey) {

        item(key = "general_magic_mount", visible = true) {
            SegmentedSwitchItem(
                icon = Icons.Outlined.FolderSpecial,
                title = magicMountTitle,
                summary = magicMountSummary,
                checked = isMagicMountEnabled,
                onCheckedChange = {
                    setMagicMountEnabled(it)
                    onMagicMountChange(it)
                },
            )
        }

     }
    }
}
