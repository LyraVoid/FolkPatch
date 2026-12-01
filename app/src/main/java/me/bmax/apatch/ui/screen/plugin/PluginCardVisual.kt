package me.bmax.apatch.ui.screen.plugin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.BackgroundOptionsDialog
import me.bmax.apatch.ui.component.ModuleInfoData
import me.bmax.apatch.ui.component.ModuleCardBanner
import me.bmax.apatch.ui.component.ModuleCardFrame
import me.bmax.apatch.ui.component.moduleCardBannerAlpha
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.ui.theme.LocalThemePreviewSnapshot
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens
import me.bmax.apatch.ui.screen.misc.BannerApiService
import me.bmax.apatch.ui.viewmodel.PluginViewModel
import me.bmax.apatch.util.CustomModuleInfo
import me.bmax.apatch.util.pluginBannerStorage
import me.bmax.apatch.util.pluginCustomInfoStorage
import me.bmax.apatch.util.ui.LocalSnackbarHost

@Composable
internal fun PluginCardVisual(
    plugin: PluginViewModel.PluginInfo,
    onClick: () -> Unit,
    content: @Composable (CustomModuleInfo?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHost.current
    var showEditor by remember { mutableStateOf(false) }
    val revision = remember { mutableIntStateOf(0) }
    var banner by remember(plugin.id) { mutableStateOf<ByteArray?>(null) }
    var custom by remember(plugin.id) { mutableStateOf<CustomModuleInfo?>(null) }
    LaunchedEffect(plugin.id, revision.intValue, BackgroundConfig.isBannerEnabled, BackgroundConfig.isFolkBannerEnabled, BackgroundConfig.isBannerApiModeEnabled, BackgroundConfig.bannerApiSource) {
        withContext(Dispatchers.IO) {
            val customBanner = if (BackgroundConfig.isFolkBannerEnabled) pluginBannerStorage.read(plugin.id) else null
            val apiBanner = if (BackgroundConfig.isBannerApiModeEnabled && BackgroundConfig.isBannerEnabled) {
                BannerApiService.getModuleBanner(context, "plugin:${plugin.id}", BackgroundConfig.getEffectiveBannerApiSource())
            } else null
            (apiBanner ?: customBanner) to pluginCustomInfoStorage.read(plugin.id)
        }.let { (image, info) -> banner = image; custom = info }
    }
    val saved = stringResource(R.string.apm_folk_banner_saved)
    val failed = stringResource(R.string.apm_folk_banner_failed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { pluginBannerStorage.write(context, plugin.id, uri) }.getOrNull() }
            revision.intValue++
            snackbar.showSnackbar((if (result == null) failed else saved).format(plugin.name))
        }
    }
    val wallpaper = LocalFolkWallpaperTokens.current != null
    val opacity = (LocalThemePreviewSnapshot.current?.wallpaper?.opacity ?: BackgroundConfig.customBackgroundOpacity).coerceAtLeast(0.35f)
    val bannerAlpha = moduleCardBannerAlpha(wallpaper, opacity)
    ModuleCardFrame(
        onClick = onClick,
        onLongClick = { showEditor = true },
    ) {
        Box(Modifier.fillMaxWidth()) {
            val bannerModel = banner?.takeIf { BackgroundConfig.isBannerEnabled }?.let {
                ImageRequest.Builder(context).data(it).build()
            }
            ModuleCardBanner(bannerModel, wallpaper, bannerAlpha)
            content(custom)
        }
    }
    BackgroundOptionsDialog(
        showDialog = showEditor,
        onDismiss = { showEditor = false },
        title = stringResource(R.string.apm_folk_banner_title),
        selectLabel = stringResource(R.string.apm_folk_banner_select),
        clearLabel = stringResource(R.string.apm_folk_banner_clear),
        showBannerSection = BackgroundConfig.isBannerEnabled && BackgroundConfig.isFolkBannerEnabled,
        hasExisting = banner != null,
        onSelectImage = { picker.launch("image/*") },
        onClearImage = { scope.launch { withContext(Dispatchers.IO) { pluginBannerStorage.clear(plugin.id) }; revision.intValue++ } },
        customInfoTitle = stringResource(R.string.folk_banner_custom_info_title),
        customInfoNameLabel = stringResource(R.string.folk_banner_custom_info_name),
        customInfoVersionLabel = stringResource(R.string.folk_banner_custom_info_version),
        customInfoAuthorLabel = stringResource(R.string.folk_banner_custom_info_author),
        customInfoDescriptionLabel = stringResource(R.string.folk_banner_custom_info_description),
        saveLabel = stringResource(R.string.folk_banner_custom_info_save),
        resetLabel = stringResource(R.string.folk_banner_custom_info_reset),
        initialModuleInfo = ModuleInfoData(custom?.name ?: plugin.name, custom?.version ?: plugin.version, custom?.author ?: plugin.author, custom?.description ?: pluginDescription(plugin)),
        hasSavedCustomInfo = custom?.hasAnyInfo() == true,
        onSaveModuleInfo = { info -> scope.launch {
            withContext(Dispatchers.IO) { pluginCustomInfoStorage.write(plugin.id, CustomModuleInfo(info.name, info.version, info.author, info.description)) }
            revision.intValue++
        } },
        onResetModuleInfo = { scope.launch { withContext(Dispatchers.IO) { pluginCustomInfoStorage.clear(plugin.id) }; revision.intValue++ } },
    )
}
