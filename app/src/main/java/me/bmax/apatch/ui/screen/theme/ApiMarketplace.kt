package me.bmax.apatch.ui.screen.theme

import me.bmax.apatch.ui.component.folk.FolkFilledTonalButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.TonalCard
import me.bmax.apatch.ui.component.folk.FolkDialogSurface
import me.bmax.apatch.ui.component.folk.FolkLoadingIndicator
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.FolkStateTone
import me.bmax.apatch.ui.component.folk.FolkStateView
import me.bmax.apatch.ui.component.folk.FolkTextButton
import me.bmax.apatch.ui.component.folk.FolkTitleStyle
import me.bmax.apatch.ui.component.folk.folkSupportingColor
import me.bmax.apatch.ui.model.ApiMarketplaceItem
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.theme.tokens.FolkShape
import me.bmax.apatch.ui.theme.tokens.FolkType
import me.bmax.apatch.ui.viewmodel.ApiMarketplaceViewModel
import me.bmax.apatch.util.ui.showToast

@Composable
fun ApiMarketplaceScreen(
    navigator: Navigator,
) {
    val viewModel = viewModel<ApiMarketplaceViewModel>()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()

    var previewItem by remember { mutableStateOf<ApiMarketplaceItem?>(null) }

    val appliedMessage = stringResource(R.string.apm_api_apply_success)

    LaunchedEffect(Unit) {
        if (viewModel.items.isEmpty()) {
            viewModel.fetchMarketplaceItems()
        }
    }

    LaunchedEffect(viewModel.verificationState) {
        when (viewModel.verificationState) {
            is ApiMarketplaceViewModel.VerificationState.Success -> {
                showToast(context, appliedMessage)
                previewItem = null
                navigator.popBackStack()
            }
            else -> Unit
        }
    }

    FolkScaffold(
        title = stringResource(R.string.apm_api_marketplace_title),
        titleStyle = FolkTitleStyle.Flexible,
        subtitle = stringResource(R.string.apm_api_marketplace_subtitle),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackbarHostState,
    ) { paddingValues ->
        val items = viewModel.items
        PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            isRefreshing = viewModel.isLoading && items.isNotEmpty(),
            onRefresh = { viewModel.fetchMarketplaceItems() },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = viewModel.isLoading,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            when {
                viewModel.isLoading && items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        FolkLoadingIndicator(text = stringResource(R.string.loading_apis))
                    }
                }

                viewModel.errorMessage != null && items.isEmpty() -> {
                    FolkStateView(
                        title = stringResource(R.string.apm_api_load_failed),
                        modifier = Modifier.fillMaxSize(),
                        icon = Icons.Outlined.CloudOff,
                        tone = FolkStateTone.Critical,
                        hint = viewModel.errorMessage,
                        action = {
                            FolkFilledTonalButton(onClick = { viewModel.retry() }) {
                                Text(stringResource(R.string.apm_api_retry))
                            }
                        },
                    )
                }

                items.isEmpty() -> {
                    FolkStateView(
                        title = stringResource(R.string.apm_api_empty),
                        modifier = Modifier.fillMaxSize(),
                        icon = Icons.Outlined.Api,
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = FolkDimens.Size16,
                            end = FolkDimens.Size16,
                            top = FolkDimens.Size8,
                            bottom = FolkDimens.Size24,
                        ),
                        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
                    ) {
                        items(items = items, key = { it.url }) { item ->
                            ApiMarketplaceItemCard(
                                item = item,
                                isApplying = viewModel.applyingUrl == item.url,
                                onPreview = { previewItem = item },
                                onApply = { viewModel.verifyAndApplyApi(item.url) },
                            )
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        ApiPreviewDialog(
            item = item,
            verificationState = viewModel.verificationState,
            onDismiss = {
                previewItem = null
                viewModel.resetVerificationState()
            },
            onApply = { viewModel.verifyAndApplyApi(item.url) },
        )
    }
}

@Composable
private fun ApiMarketplaceItemCard(
    item: ApiMarketplaceItem,
    isApplying: Boolean,
    onPreview: () -> Unit,
    onApply: () -> Unit,
) {
    val context = LocalContext.current
    TonalCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onPreview,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FolkDimens.Size12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.url)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(FolkDimens.Size72)
                    .clip(FolkShape.Corner12),
            )
            Spacer(Modifier.width(FolkDimens.Size12))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name.ifBlank { item.url },
                    style = FolkType.Title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val description = item.getLocalizedDescription()
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = FolkType.Summary,
                        color = folkSupportingColor(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(FolkDimens.Size12))
            FolkFilledTonalButton(
                onClick = onApply,
                enabled = !isApplying,
            ) {
                if (isApplying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(FolkDimens.Size16),
                        strokeWidth = FolkDimens.Size2,
                    )
                } else {
                    Text(stringResource(R.string.apm_api_apply))
                }
            }
        }
    }
}

@Composable
private fun ApiPreviewDialog(
    item: ApiMarketplaceItem,
    verificationState: ApiMarketplaceViewModel.VerificationState,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
) {
    val context = LocalContext.current
    val cacheBuster = remember(item.url) { System.currentTimeMillis() }
    val previewUrl = remember(item.url, cacheBuster) {
        val separator = if (item.url.contains("?")) "&" else "?"
        "${item.url}${separator}t=$cacheBuster"
    }
    val applying = verificationState is ApiMarketplaceViewModel.VerificationState.Loading
    val error = (verificationState as? ApiMarketplaceViewModel.VerificationState.Error)?.message

    FolkDialogSurface(onDismissRequest = onDismiss, width = FolkDimens.Size340) {
        Column(
            modifier = Modifier
                .padding(FolkDimens.Size24)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = item.name.ifBlank { item.url },
                style = MaterialTheme.typography.headlineSmall,
            )
            val description = item.getLocalizedDescription()
            if (description.isNotBlank()) {
                Spacer(Modifier.height(FolkDimens.Size8))
                Text(
                    text = description,
                    style = FolkType.Summary,
                    color = folkSupportingColor(),
                )
            }

            Spacer(Modifier.height(FolkDimens.Size16))

            var previewFailed by remember(previewUrl) { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(FolkDimens.Size200)
                    .clip(FolkShape.Corner16),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(previewUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = { state ->
                        previewFailed = state is AsyncImagePainter.State.Error
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (previewFailed) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(FolkDimens.Size32),
                        )
                        Spacer(Modifier.height(FolkDimens.Size8))
                        Text(
                            text = stringResource(R.string.apm_api_preview_failed),
                            style = FolkType.Caption,
                            color = folkSupportingColor(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(FolkDimens.Size12))

            Text(
                text = stringResource(R.string.apm_api_url_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = item.url,
                style = FolkType.Caption,
                color = folkSupportingColor(),
            )

            if (error != null) {
                Spacer(Modifier.height(FolkDimens.Size12))
                Text(
                    text = error,
                    style = FolkType.Caption,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(FolkDimens.Size20))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolkTextButton(onClick = onDismiss, enabled = !applying) {
                    Text(stringResource(android.R.string.cancel))
                }
                Spacer(Modifier.width(FolkDimens.Size8))
                FolkFilledTonalButton(onClick = onApply, enabled = !applying) {
                    if (applying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(FolkDimens.Size16),
                            strokeWidth = FolkDimens.Size2,
                        )
                        Spacer(Modifier.width(FolkDimens.Size8))
                        Text(stringResource(R.string.apm_api_verifying))
                    } else {
                        Text(stringResource(R.string.apm_api_apply))
                    }
                }
            }
        }
    }
}
