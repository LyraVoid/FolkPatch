package me.bmax.apatch.ui.screen.sui

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.component.folk.FolkTextButton

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import me.bmax.apatch.R
import me.bmax.apatch.sui.SuiApp
import me.bmax.apatch.sui.SuiMode
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.SegmentedRadioItem
import me.bmax.apatch.ui.component.splicedLazyColumnGroup

@Composable
internal fun SuiAppSearchList(
    apps: List<SuiApp>,
    listState: LazyListState,
    bottomPadding: Dp,
    enabled: Boolean,
    onOpenApp: (SuiApp) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        contentPadding = PaddingValues(bottom = FolkDimens.Size16 + bottomPadding),
    ) {
        if (apps.isEmpty()) {
            item(key = "sui_empty") {
                SegmentedColumn {
                    item {
                        SegmentedPreferenceItem(
                            title = stringResource(R.string.sui_permissions_empty),
                        )
                    }
                }
            }
        }
        splicedLazyColumnGroup(
            items = apps,
            key = { _, app -> app.uid },
            contentType = { _, _ -> "SuiApp" },
        ) { _, app ->
            SuiAppItem(app = app, enabled = enabled, onClick = { onOpenApp(app) })
        }
    }
}

@Composable
internal fun SuiAppItem(
    app: SuiApp,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    SegmentedPreferenceItem(
        title = app.label,
        summary = app.packageName,
        enabled = enabled,
        onClick = onClick,
        titleMaxLines = 1,
        summaryMaxLines = 1,
        leading = app.packageInfo?.let { packageInfo ->
            {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(packageInfo)
                        .crossfade(true)
                        .build(),
                    contentDescription = app.label,
                    modifier = Modifier.size(FolkDimens.Size48),
                )
            }
        },
        trailing = { SuiModeTag(app.suiMode, app.suiMode.labelRes) },
    )
}

@Composable
internal fun SuiModeTag(mode: SuiMode, @StringRes labelRes: Int) {
    val (background, content) = when (mode) {
        SuiMode.ROOT -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        SuiMode.SHELL -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.onTertiary
        SuiMode.DENY ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        SuiMode.HIDDEN ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SuiMode.DEFAULT ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .padding(end = FolkDimens.Size4)
            .background(color = background, shape = RoundedCornerShape(FolkDimens.Size4)),
    ) {
        Text(
            text = stringResource(labelRes),
            modifier = Modifier.padding(vertical = FolkDimens.Size2, horizontal = FolkDimens.Size4),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
        )
    }
}

@Composable
internal fun SuiModeDialog(
    title: String,
    current: SuiMode,
    labelOf: (SuiMode) -> Int,
    onConfirm: (SuiMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(current) { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            SegmentedColumn(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalPadding = FolkDimens.Size0,
            ) {
                SuiMode.entries.forEach { mode ->
                    item(key = mode) {
                        SegmentedRadioItem(
                            title = stringResource(labelOf(mode)),
                            selected = mode == selected,
                            onClick = { selected = mode },
                        )
                    }
                }
            }
        },
        confirmButton = {
            FolkTextButton(
                onClick = {
                    onConfirm(selected)
                    onDismiss()
                },
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            FolkTextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

/** Sui's own labels, including the "ask" wording for the default permission. */
internal val SuiMode.labelRes: Int
    get() = when (this) {
        SuiMode.DEFAULT -> R.string.sui_mode_default
        SuiMode.ROOT -> R.string.sui_mode_root
        SuiMode.SHELL -> R.string.sui_mode_shell
        SuiMode.DENY -> R.string.sui_mode_deny
        SuiMode.HIDDEN -> R.string.sui_mode_hide
    }

internal val SuiMode.defaultLabelRes: Int
    get() = if (this == SuiMode.DEFAULT) R.string.sui_mode_ask else labelRes
