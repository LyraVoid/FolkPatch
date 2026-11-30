package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSection
import me.bmax.apatch.ui.component.SegmentedValueItem

@Composable
fun GeneralMaintenanceSection(
    flat: Boolean,
    highlightKey: String?,
    cleanStorageTitle: String,
    cleanStorageSummary: String,
    showCleanStorageDialog: MutableState<Boolean>,
) {
    SegmentedSection(title = stringResource(R.string.settings_section_general_maintenance)) {
     SegmentedColumn(flat = flat, highlightKey = highlightKey) {

        item(key = "general_clean_storage") {
            SegmentedValueItem(
                icon = Icons.Outlined.CleaningServices,
                title = cleanStorageTitle,
                summary = cleanStorageSummary,
                onClick = { showCleanStorageDialog.value = true },
            )
        }

     }
    }
}
