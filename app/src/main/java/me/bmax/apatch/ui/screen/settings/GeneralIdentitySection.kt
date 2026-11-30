package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.foundation.layout.*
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
fun GeneralIdentitySection(
    flat: Boolean,
    highlightKey: String?,
    appTitleTitle: String,
    appTitleLabel: String,
    currentAppTitle: String,
    showAppTitleDialog: MutableState<Boolean>,
    customAppTitleTitle: String,
    currentCustomAppTitle: String,
    showCustomAppTitleDialog: MutableState<Boolean>,
    desktopAppNameTitle: String,
    currentDesktopAppName: String,
    showDesktopAppNameDialog: MutableState<Boolean>,
) {
    SegmentedSection(title = stringResource(R.string.settings_section_general_identity)) {
     SegmentedColumn(flat = flat, highlightKey = highlightKey) {

        item(key = "general_app_title") {
            SegmentedValueItem(
                icon = Icons.AutoMirrored.Outlined.Label,
                title = appTitleTitle,
                summary = appTitleLabel,
                onClick = { showAppTitleDialog.value = true },
            )
        }

        item(key = "general_custom_app_title", visible = currentAppTitle == "custom") {
            SegmentedValueItem(
                icon = Icons.Outlined.Edit,
                title = customAppTitleTitle,
                summary = currentCustomAppTitle,
                onClick = { showCustomAppTitleDialog.value = true },
            )
        }

        item(key = "general_desktop_app_name") {
            SegmentedValueItem(
                icon = Icons.Outlined.PhoneAndroid,
                title = desktopAppNameTitle,
                summary = currentDesktopAppName,
                onClick = { showDesktopAppNameDialog.value = true },
            )
        }

     }
    }
}
