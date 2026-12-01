package me.bmax.apatch.ui.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import me.bmax.apatch.ui.component.folk.FolkScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineDownloadScaffold(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    searchPlaceholder: String = "",
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (LazyGridState, Modifier, Boolean, () -> Unit) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val searchState = rememberLazyGridState()
    val scroll = rememberSearchAppBarScrollBehavior(
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState()),
    )
    FolkScaffold(snackbarHostState = snackbarHostState, topBar = {
        SearchAppBar(
            title = { Text(title) },
            largeTitle = true,
            collapsibleSearch = true,
            scrollBehavior = scroll,
            searchText = query,
            onSearchTextChange = onQueryChange,
            onClearClick = { onQueryChange("") },
            onBackClick = onBack,
            searchPlaceholder = searchPlaceholder,
            snackbarHostState = snackbarHostState,
            defaultContent = { bottom, close ->
                content(searchState, Modifier.fillMaxSize().padding(bottom = bottom), true, close)
            },
            searchContent = { bottom, close ->
                content(searchState, Modifier.fillMaxSize().padding(bottom = bottom), true, close)
            },
        )
    }) { padding ->
        content(gridState, Modifier.fillMaxSize().padding(padding).nestedScroll(scroll.nestedScrollConnection), false, {})
    }
}
