package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSection
import me.bmax.apatch.ui.component.SegmentedValueItem
import me.bmax.apatch.ui.component.SegmentedChoiceMenu

@Composable
fun GeneralIdentitySection(
    flat: Boolean,
    highlightKey: String?,
    appTitleTitle: String,
    currentAppTitle: String,
    onAppTitleSelected: (String) -> Unit,
    customAppTitleTitle: String,
    currentCustomAppTitle: String,
    showCustomAppTitleDialog: MutableState<Boolean>,
    desktopAppNameTitle: String,
    currentDesktopAppName: String,
    onDesktopAppNameSelected: (String) -> Unit,
) {
    SegmentedSection(title = stringResource(R.string.settings_section_general_identity)) {
     SegmentedColumn(flat = flat, highlightKey = highlightKey) {

        item(key = "general_app_title") {
            val titles = listOf(
                "custom" to stringResource(R.string.app_title_custom),
                "fpatch" to stringResource(R.string.app_title_fpatch),
                "apatch_folk" to stringResource(R.string.app_title_apatch_folk),
                "apatchx" to stringResource(R.string.app_title_apatchx),
                "apatch" to stringResource(R.string.app_title_apatch),
                "folkpatch" to stringResource(R.string.app_title_folkpatch),
                "kernelpatch" to stringResource(R.string.app_title_kernelpatch),
                "kernelsu" to stringResource(R.string.app_title_kernelsu),
                "supersu" to stringResource(R.string.app_title_supersu),
                "folksu" to stringResource(R.string.app_title_fpatch),
                "superuser" to stringResource(R.string.app_title_superuser),
                "superpatch" to stringResource(R.string.app_title_superpatch),
                "magicpatch" to stringResource(R.string.app_title_magicpatch),
            )
            SegmentedChoiceMenu(
                icon = Icons.Rounded.TextFields,
                title = appTitleTitle,
                summary = currentCustomAppTitle.takeIf { currentAppTitle == "custom" },
                choices = titles,
                selected = currentAppTitle,
                onSelect = onAppTitleSelected,
            )
        }

        item(key = "general_custom_app_title", visible = currentAppTitle == "custom") {
            SegmentedValueItem(
                icon = Icons.Filled.Edit,
                title = customAppTitleTitle,
                summary = currentCustomAppTitle,
                onClick = { showCustomAppTitleDialog.value = true },
            )
        }

        item(key = "general_desktop_app_name") {
            SegmentedChoiceMenu(
                icon = Icons.Filled.PhoneAndroid,
                title = desktopAppNameTitle,
                choices = listOf("FolkPatch" to "FolkPatch", "FPatch" to "FPatch"),
                selected = currentDesktopAppName,
                onSelect = onDesktopAppNameSelected,
            )
        }

     }
    }
}
