package me.bmax.apatch.ui.screen.module

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.SearchAppBarScrollBehavior
import me.bmax.apatch.ui.viewmodel.APModuleViewModel
import com.ramcosta.composedestinations.generated.destinations.OnlineModuleScreenDestination
import me.bmax.apatch.ui.component.TopLevelPageTitle
import me.bmax.apatch.ui.navigation.PreviewBackSlot
import me.bmax.apatch.ui.navigation.LocalPreviewBackSlot
import me.bmax.apatch.ui.component.folk.folkPressScale
import me.bmax.apatch.ui.component.folk.navOrigin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    navigator: DestinationsNavigator,
    viewModel: APModuleViewModel,
    snackBarHost: SnackbarHostState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    scrollBehavior: SearchAppBarScrollBehavior?,
    searchContent: @Composable (bottomPadding: Dp, closeSearch: () -> Unit) -> Unit,
) {
    val preview = LocalPreviewBackSlot.current != null
    SearchAppBar(
        largeTitle = scrollBehavior != null,
        topSearch = scrollBehavior == null,
        collapsibleSearch = scrollBehavior != null,
        scrollBehavior = scrollBehavior,
        searchPlaceholder = stringResource(R.string.apm_search_hint),
        title = { if (preview) TopLevelPageTitle(R.string.apm) else Text(stringResource(R.string.apm)) },
        searchText = searchQuery,
        onSearchTextChange = onSearchQueryChange,
        onClearClick = { onSearchQueryChange("") },
        snackbarHostState = snackBarHost,
        navigationIcon = {
            PreviewBackSlot {
                IconButton(
                    onClick = { navigator.navigate(OnlineModuleScreenDestination) },
                    modifier = Modifier.navOrigin(captureBitmap = true),
                ) {
                    Icon(Icons.Outlined.Cloud, stringResource(R.string.online_module_title))
                }
            }
        },
        dropdownContent = {
            var showSortMenu by remember { mutableStateOf(false) }
            val haptic = LocalHapticFeedback.current
            val interactionSource = remember { MutableInteractionSource() }
            CompositionLocalProvider(LocalRippleConfiguration provides RippleConfiguration(color = Color.Transparent)) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSortMenu = true
                    },
                    modifier = Modifier.folkPressScale(interactionSource),
                    interactionSource = interactionSource,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.module_sort))
                    ModuleSortMenu(
                        expanded = showSortMenu,
                        groups = viewModel.sortGroups,
                        enabledFirst = viewModel.sortEnabledFirst,
                        nameOrder = viewModel.sortNameOrder,
                        customOrder = viewModel.customOrder,
                        customOrderEnabled = viewModel.customOrderEnabled,
                        onDismiss = { showSortMenu = false },
                        onGroupChange = viewModel::setSortGroup,
                        onEnabledFirstChange = viewModel::updateSortEnabledFirst,
                        onNameOrderChange = viewModel::updateSortNameOrder,
                        onCustomOrderEnabledChange = viewModel::updateCustomOrderEnabled,
                        onResetCustomOrder = viewModel::resetCustomModuleOrder,
                    )
                }
            }
        },
        defaultContent = { bottomPadding, closeSearch ->
            searchContent(bottomPadding, closeSearch)
        },
        searchContent = { bottomPadding, closeSearch ->
            searchContent(bottomPadding, closeSearch)
        },
    )
}
