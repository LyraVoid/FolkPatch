package me.bmax.apatch.ui.screen.theme

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.component.folk.FolkOutlinedButton

import me.bmax.apatch.ui.component.folk.FolkButton

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import me.bmax.apatch.R
import me.bmax.apatch.data.themestore.DownloadProgress
import me.bmax.apatch.data.themestore.DownloadStatus
import me.bmax.apatch.data.themestore.RemoteTheme

@Composable
fun ThemeDownloadDialog(
    theme: RemoteTheme,
    progress: DownloadProgress?,
    onCancel: () -> Unit,
    onPause: () -> Unit,
) {
    val fraction = progress?.overallProgress ?: 0f
    val fileFraction = progress?.fileProgress ?: 0f
    val imageFraction = progress?.imageProgress ?: 0f
    val paused = progress?.status == DownloadStatus.PAUSED
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "DownloadProgress",
    )
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.theme_download_title)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(theme.previewUrl)
                            .crossfade(true)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        contentDescription = theme.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(FolkDimens.Size64)
                            .clip(RoundedCornerShape(FolkDimens.Size12)),
                    )
                    Spacer(Modifier.width(FolkDimens.Size12))
                    Column {
                        Text(theme.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            theme.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(FolkDimens.Size16))
                Text(
                    stringResource(R.string.theme_download_progress, (fraction * 100).toInt()),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(FolkDimens.Size8))
                LinearWavyProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(FolkDimens.Size12))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(R.string.theme_download_file, (fileFraction * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        stringResource(R.string.theme_download_image, (imageFraction * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (paused) {
                    Spacer(Modifier.height(FolkDimens.Size8))
                    Text(
                        stringResource(R.string.theme_download_paused),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                progress?.errorMessage?.let {
                    Spacer(Modifier.height(FolkDimens.Size8))
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            FolkButton(onClick = onCancel) {
                Text(stringResource(R.string.theme_download_cancel))
            }
        },
        dismissButton = {
            FolkOutlinedButton(
                onClick = onPause,
                enabled = paused || progress?.status == DownloadStatus.DOWNLOADING,
            ) {
                Text(
                    stringResource(
                        if (paused) R.string.theme_download_resume
                        else R.string.theme_download_pause,
                    ),
                )
            }
        },
    )
}
