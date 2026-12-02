package me.bmax.apatch.ui.screen.home

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import me.bmax.apatch.ui.theme.MusicConfig
import me.bmax.apatch.ui.theme.LocalThemeDark
import me.bmax.apatch.ui.theme.currentTitleSurface
import me.bmax.apatch.ui.theme.LocalThemePreviewSnapshot
import me.bmax.apatch.util.MusicManager
import me.bmax.apatch.ui.theme.BackgroundConfig
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import me.bmax.apatch.ui.component.folk.navOrigin
import me.bmax.apatch.ui.navigation.PreviewBackSlot
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.WallpaperAwareDropdownMenu
import me.bmax.apatch.ui.component.WallpaperAwareDropdownMenuItem
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.util.reboot
import me.bmax.apatch.ui.component.folk.folkDefaultAppBarColors

data class RebootOption(
    @param:StringRes val titleRes: Int,
    val reason: String,
    val icon: ImageVector
)

@Composable
fun getRebootOptions(): List<RebootOption> = listOf(
    RebootOption(R.string.reboot, "", Icons.Filled.Refresh),
    RebootOption(R.string.reboot_recovery, "recovery", Icons.Filled.SystemUpdate),
    RebootOption(R.string.reboot_bootloader, "bootloader", Icons.Filled.Memory),
    RebootOption(R.string.reboot_download, "download", Icons.Filled.Download),
    RebootOption(R.string.reboot_edl, "edl", Icons.Filled.DeveloperMode),
    RebootOption(R.string.reboot_fastbootd, "fastboot", Icons.Filled.RestartAlt),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopBar(
    onInstallClick: () -> Unit, navigator: Navigator, kpState: APApplication.State
) {
    val uriHandler = LocalUriHandler.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var showDropdownReboot by remember { mutableStateOf(false) }
    val prefs = APApplication.sharedPreferences
    
    val currentTitle = prefs.getString("app_title", "folkpatch") ?: "folkpatch"
    val customAppTitle = prefs.getString("custom_app_title", "FolkPatch") ?: "FolkPatch"
    val isCustomTitle = currentTitle == "custom"
    val titleResId = when (currentTitle) {
        "custom" -> null
        "fpatch" -> R.string.app_title_fpatch
        "apatch_folk" -> R.string.app_title_apatch_folk
        "apatchx" -> R.string.app_title_apatchx
        "apatch" -> R.string.app_title_apatch
        "kernelpatch" -> R.string.app_title_kernelpatch
        "kernelsu" -> R.string.app_title_kernelsu
        "supersu" -> R.string.app_title_supersu
        "folksu" -> R.string.app_title_fpatch
        "superuser" -> R.string.app_title_superuser
        "superpatch" -> R.string.app_title_superpatch
        "magicpatch" -> R.string.app_title_magicpatch
        else -> R.string.app_title_folkpatch
    }

    val preview = LocalThemePreviewSnapshot.current
    val title = preview?.title ?: currentTitleSurface(LocalThemeDark.current)
    val titleOffsetX = (preview?.titleOffsetX ?: BackgroundConfig.titleImageOffsetX) * 100f

    TopAppBar(
        colors = folkDefaultAppBarColors(),
        navigationIcon = {
            PreviewBackSlot()
        },
        title = {
        if (!title.uri.isNullOrEmpty()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(title.uri)
                    .crossfade(true)
                    .build(),
                contentDescription = titleResId?.let { stringResource(it) } ?: customAppTitle,
                modifier = Modifier
                    .height(FolkDimens.Size40)
                    .offset(x = titleOffsetX.dp)
                    .alpha(title.opacity)
                    .graphicsLayer {
                        if (title.dim > 0f) {
                            colorFilter = ColorFilter.colorMatrix(
                                ColorMatrix().apply {
                                    setToScale(
                                        1f - title.dim,
                                        1f - title.dim,
                                        1f - title.dim,
                                        1f
                                    )
                                }
                            )
                        }
                    },
                contentScale = ContentScale.Fit
            )
        } else {
            Text(if (isCustomTitle) customAppTitle else stringResource(titleResId!!))
        }
    }, actions = {
        if (preview == null && !me.bmax.apatch.ui.screen.settings.LocalSettingsAvailability.current.kernelReady) {
            IconButton(onClick = { navigator.selectTab(me.bmax.apatch.ui.navigation.Route.Settings) }) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings))
            }
        }
        if (preview?.musicEnabled ?: MusicConfig.isMusicEnabled) {
            val isPlaying by MusicManager.isPlaying.collectAsStateWithLifecycle()
            IconButton(onClick = { MusicManager.toggle() }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.home_more_menu_music_pause else R.string.home_more_menu_music_play
                    ),
                )
            }
        }

        IconButton(
            onClick = onInstallClick,
            modifier = Modifier.navOrigin(captureBitmap = true),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoFixHigh,
                contentDescription = stringResource(id = R.string.mode_select_page_title)
            )
        }

        if (kpState != APApplication.State.UNKNOWN_STATE) {
            // Download/EDL drop the device into flashing modes that look dead to
            // a normal user, so they get a confirmation step first.
            val downloadTitle = stringResource(id = R.string.reboot_download)
            val downloadConfirmText = stringResource(id = R.string.reboot_download_confirm)
            val edlTitle = stringResource(id = R.string.reboot_edl)
            val edlConfirmText = stringResource(id = R.string.reboot_edl_confirm)
            var pendingRebootReason by remember { mutableStateOf<String?>(null) }
            val rebootConfirmDialog = rememberConfirmDialog(onConfirm = {
                pendingRebootReason?.let { reboot(it) }
            })

            Box {
                IconButton(onClick = { showDropdownReboot = true }) {
                    Icon(
                        imageVector = Icons.Filled.PowerSettingsNew,
                        contentDescription = stringResource(id = R.string.reboot)
                    )
                }
                WallpaperAwareDropdownMenu(
                    expanded = showDropdownReboot,
                    onDismissRequest = { showDropdownReboot = false }
                ) {
                    getRebootOptions().forEach { option ->
                        WallpaperAwareDropdownMenuItem(
                            text = { Text(stringResource(option.titleRes)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showDropdownReboot = false
                                when (option.reason) {
                                    "download" -> {
                                        pendingRebootReason = "download"
                                        rebootConfirmDialog.showConfirm(
                                            title = downloadTitle, content = downloadConfirmText
                                        )
                                    }
                                    "edl" -> {
                                        pendingRebootReason = "edl"
                                        rebootConfirmDialog.showConfirm(
                                            title = edlTitle, content = edlConfirmText
                                        )
                                    }
                                    else -> reboot(option.reason)
                                }
                            }
                        )
                    }
                }
            }
        }

    })
}
