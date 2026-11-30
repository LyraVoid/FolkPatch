package me.bmax.apatch.ui.screen.module

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.generated.destinations.OnlineKPMScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.SearchAppBarScrollBehavior
import me.bmax.apatch.ui.component.TopLevelPageTitle
import me.bmax.apatch.ui.navigation.PreviewBackSlot
import me.bmax.apatch.ui.navigation.LocalPreviewBackSlot
import me.bmax.apatch.ui.component.folk.navOrigin

@Composable
fun KPMTopBar(
    navigator: DestinationsNavigator,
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
        searchPlaceholder = stringResource(R.string.kpm_search_hint),
        title = { if (preview) TopLevelPageTitle(R.string.kpm) else Text(stringResource(R.string.kpm)) },
        searchText = searchQuery,
        onSearchTextChange = onSearchQueryChange,
        onClearClick = { onSearchQueryChange("") },
        navigationIcon = {
            PreviewBackSlot {
                IconButton(
                    onClick = dropUnlessResumed { navigator.navigate(OnlineKPMScreenDestination) },
                    modifier = androidx.compose.ui.Modifier.navOrigin(captureBitmap = true),
                ) {
                    Icon(Icons.Outlined.Cloud, stringResource(R.string.online_kpm_title))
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
