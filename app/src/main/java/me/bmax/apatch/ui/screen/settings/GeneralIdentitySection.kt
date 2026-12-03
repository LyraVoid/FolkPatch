package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedValueItem
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import me.bmax.apatch.ui.model.AppTitle

@Composable
internal fun GeneralIdentitySection(
    highlightKey: String?,
    appTitleTitle: String,
    currentAppTitle: AppTitle,
    onAppTitleSelected: (AppTitle) -> Unit,
    customAppTitleTitle: String,
    currentCustomAppTitle: String,
    onEditCustomAppTitle: () -> Unit,
    desktopAppNameTitle: String,
    currentDesktopAppName: String,
    onDesktopAppNameSelected: (String) -> Unit,
) {
    SegmentedColumn(
        title = stringResource(R.string.settings_section_general_identity),
        highlightKey = highlightKey,
    ) {
        item(key = "general_app_title") {
            SegmentedChoiceMenu(
                icon = Icons.Rounded.TextFields,
                title = appTitleTitle,
                summary = currentCustomAppTitle.takeIf { currentAppTitle == AppTitle.CUSTOM },
                choices = AppTitle.entries.map { it to stringResource(it.label) },
                selected = currentAppTitle,
                onSelect = onAppTitleSelected,
            )
        }

        item(key = "general_custom_app_title", visible = currentAppTitle == AppTitle.CUSTOM) {
            SegmentedValueItem(
                icon = Icons.Filled.Edit,
                title = customAppTitleTitle,
                summary = currentCustomAppTitle,
                onClick = onEditCustomAppTitle,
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
