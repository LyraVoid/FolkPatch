package me.bmax.apatch.ui.screen.superuser

import me.bmax.apatch.ui.theme.tokens.FolkColors
import me.bmax.apatch.ui.component.folk.FolkTextButton

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import me.bmax.apatch.R
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.nestedscroll.nestedScroll
import me.bmax.apatch.ui.component.folk.FolkDialogSurface
import me.bmax.apatch.ui.component.folk.FolkLogEmptyState
import me.bmax.apatch.ui.component.folk.folkSegmentedListItemColors
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import me.bmax.apatch.ui.component.folk.folkInsetColor
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens

@Composable
internal fun AuditLogBody(
    rows: List<AuditRow>,
    tabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
    scrollConnection: NestedScrollConnection?,
    onEntryClick: (AuditRow) -> Unit,
) {
    Column(modifier = modifier) {
        AuditTabRow(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = onTabSelected,
        )
        AuditLogContent(
            rows = rows,
            listState = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            scrollConnection = scrollConnection,
            onEntryClick = onEntryClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuditTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val containerColor = if (LocalFolkWallpaperTokens.current != null) {
        FolkColors.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    PrimaryTabRow(
        selectedTabIndex = selectedIndex,
        containerColor = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = selectedIndex == index,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onSelect(index)
                },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                text = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

@Composable
internal fun AuditLogContent(
    rows: List<AuditRow>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
    scrollConnection: NestedScrollConnection?,
    onEntryClick: (AuditRow) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = if (scrollConnection != null) {
            modifier.nestedScroll(scrollConnection)
        } else {
            modifier
        },
        contentPadding = PaddingValues(
            start = FolkDimens.Size16,
            end = FolkDimens.Size16,
            top = FolkDimens.Size8,
            bottom = FolkDimens.Size8,
        ),
    ) {
        if (rows.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FolkDimens.Size300),
                    contentAlignment = Alignment.Center,
                ) {
                    FolkLogEmptyState(
                        icon = Icons.AutoMirrored.Outlined.Article,
                        title = stringResource(R.string.su_audit_log_empty),
                    )
                }
            }
        } else {
            itemsIndexed(rows, key = { _, row -> row.key }) { index, row ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index, rows.size),
                    colors = folkSegmentedListItemColors(),
                    leadingContent = {
                        RowAppIcon(packageName = row.packageName, fallback = row.headline)
                    },
                    content = {
                        Text(
                            text = row.headline,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = row.supporting,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = row.trailing?.let { trailing ->
                        {
                            Text(
                                text = trailing,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = { onEntryClick(row) },
                    modifier = Modifier.padding(top = if (index == 0) FolkDimens.Size0 else ListItemDefaults.SegmentedGap),
                )
            }
        }

        item {
            Spacer(
                Modifier.height(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                            WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
                )
            )
        }
    }
}

@Composable
private fun RowAppIcon(packageName: String?, fallback: String) {
    val context = LocalContext.current
    val info = remember(packageName) {
        packageName?.let {
            try {
                context.packageManager.getPackageInfo(it, 0)
            } catch (_: Exception) {
                null
            }
        }
    }
    if (info != null) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(info).crossfade(true).build(),
            contentDescription = null,
            modifier = Modifier
                .size(FolkDimens.Size40)
                .clip(CircleShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(FolkDimens.Size40)
                .clip(CircleShape)
                .background(folkInsetColor()),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallback.take(1).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuditDetailDialog(
    entry: AuditRow,
    onDismiss: () -> Unit,
) {
    FolkDialogSurface(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = entry.headline,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(FolkDimens.Size16))
            SelectionContainer {
                Text(
                    text = entry.detail,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
            Spacer(Modifier.height(FolkDimens.Size16))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                FolkTextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}
