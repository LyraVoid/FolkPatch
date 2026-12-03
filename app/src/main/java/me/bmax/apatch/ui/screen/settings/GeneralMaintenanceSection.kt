package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedValueItem

@Composable
fun GeneralMaintenanceSection(
    flat: Boolean,
    highlightKey: String?,
    cleanStorageTitle: String,
    cleanStorageSummary: String,
    showCleanStorageDialog: MutableState<Boolean>,
) {
    SegmentedColumn(
        title = stringResource(R.string.settings_section_general_maintenance),
        flat = flat,
        highlightKey = highlightKey,
    ) {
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
