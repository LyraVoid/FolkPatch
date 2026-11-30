package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.blur
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.compose.ui.viewinterop.AndroidView
import com.ramcosta.composedestinations.generated.destinations.APModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AppProfileScreenDestination
import com.ramcosta.composedestinations.generated.destinations.HomeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.KPModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SuperUserScreenDestination

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

/**
 * Resolves the page wallpaper URI for [route] according to the current background mode.
 */
internal data class WallpaperAppearance(
    val enabled: Boolean,
    val imageUri: String?,
    val multi: Boolean,
    val pages: Map<String, String?>,
    val videoUri: String?,
    val videoVolume: Float,
    val opacity: Float,
    val blur: Float,
    val dim: DayNightValue,
) {
    fun imageFor(route: String?): String? = if (!multi) imageUri else when (route) {
        AppProfileScreenDestination.route -> pages[SuperUserScreenDestination.route]
        in pageWallpaperSlots -> pages[route]
        else -> pages[HomeScreenDestination.route]
    }

    fun activeUri(route: String?): String? = if (enabled) videoUri ?: imageFor(route) else null
}

internal val pageWallpaperSlots = mapOf(
    HomeScreenDestination.route to "background_home",
    KPModuleScreenDestination.route to "background_kernel",
    SuperUserScreenDestination.route to "background_superuser",
    APModuleScreenDestination.route to "background_system_module",
    SettingScreenDestination.route to "background_settings",
)

internal fun currentWallpaperAppearance() = WallpaperAppearance(
    enabled = BackgroundConfig.isCustomBackgroundEnabled,
    imageUri = BackgroundConfig.customBackgroundUri,
    multi = BackgroundConfig.isMultiBackgroundEnabled,
    pages = mapOf(
        HomeScreenDestination.route to BackgroundConfig.homeBackgroundUri,
        KPModuleScreenDestination.route to BackgroundConfig.kernelBackgroundUri,
        SuperUserScreenDestination.route to BackgroundConfig.superuserBackgroundUri,
        APModuleScreenDestination.route to BackgroundConfig.systemModuleBackgroundUri,
        SettingScreenDestination.route to BackgroundConfig.settingsBackgroundUri,
    ),
    videoUri = BackgroundConfig.videoBackgroundUri?.takeIf { it.isNotEmpty() && BackgroundConfig.isVideoBackgroundEnabled },
    videoVolume = BackgroundConfig.videoVolume,
    opacity = BackgroundConfig.customBackgroundOpacity,
    blur = BackgroundConfig.customBackgroundBlur,
    dim = DayNightValue(BackgroundConfig.customBackgroundDim, BackgroundConfig.isDualBackgroundDimEnabled,
        BackgroundConfig.customBackgroundDayDim, BackgroundConfig.customBackgroundNightDim),
)

/**
 * Background Layer Component
 * Priority: Video > Multi/Single Image > Default
 */
@Composable
fun BackgroundLayer(
    currentRoute: String? = null,
) {
    val appearance = LocalThemePreviewSnapshot.current?.wallpaper ?: currentWallpaperAppearance()
    val isDarkTheme = LocalThemeDark.current
    val dim = LocalWallpaperDim.current ?: appearance.dim.resolve(isDarkTheme)
    
    // Video Background Logic
    // Only show video if Custom Background is enabled AND Video Background is enabled
    val videoBackgroundUri = appearance.videoUri
    if (appearance.enabled && !videoBackgroundUri.isNullOrEmpty()) {
        var mediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
        var videoView by remember { mutableStateOf<VideoView?>(null) }

        DisposableEffect(Unit) {
            onDispose {
                try {
                    videoView?.stopPlayback()
                    mediaPlayer?.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        key(videoBackgroundUri) {
            AndroidView(
                factory = { ctx ->
                    object : VideoView(ctx) {
                        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                            val width = getDefaultSize(0, widthMeasureSpec)
                            val height = getDefaultSize(0, heightMeasureSpec)
                            setMeasuredDimension(width, height)
                        }
                    }.apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setVideoPath(videoBackgroundUri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVideoScalingMode(android.media.MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                            mediaPlayer = mp
                            val vol = appearance.videoVolume
                            mp.setVolume(vol, vol)
                            start()
                        }
                        setOnErrorListener { _, _, _ ->
                            true
                        }
                        videoView = this
                    }
                },
                update = {
                    mediaPlayer?.let { mp ->
                        val vol = appearance.videoVolume
                        mp.setVolume(vol, vol)
                    }
                },
                onRelease = { view ->
                    try {
                        view.stopPlayback()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                },
                modifier = Modifier.fillMaxSize().zIndex(-2f)
            )
        }
        
        // Dim overlay for video
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(-1f)
                .background(
                    Color.Black.copy(
                        alpha = dim
                    )
                )
        )
        return
    }

    // Default background (fallback)
    // Fix: When custom background is enabled, MaterialTheme.colorScheme.background is Transparent.
    // We need a solid color here to prevent the window background (often white) from flashing during animations.
    val fallbackColor = if (appearance.enabled) {
        if (isDarkTheme) Color.Black else Color.White
    } else {
        me.bmax.apatch.ui.theme.tokens.FolkTheme.palette.groupedBackground
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(-2f)
            .background(fallbackColor)
    )

    // Image Background Logic
    if (appearance.enabled) {
        if (appearance.multi) {
            AnimatedContent(
                targetState = currentRoute,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    fadeIn(animationSpec = tween(340)) togetherWith fadeOut(animationSpec = tween(340))
                },
                label = "BackgroundAnimation"
            ) { route ->
                RenderBackgroundImage(appearance.imageFor(route), appearance.blur, dim)
            }
        } else {
            RenderBackgroundImage(appearance.imageFor(currentRoute), appearance.blur, dim)
        }
    }
}

@Composable
private fun RenderBackgroundImage(rawTargetUri: String?, blur: Float, dim: Float) {
    val targetModel = rawTargetUri

    if (!targetModel.isNullOrEmpty()) {
        val painter = rememberAsyncImagePainter(
            model = targetModel,
            onError = { error ->
                android.util.Log.e("BackgroundLayer", "Failed to load background: ${error.result.throwable.message}")
            }
        )

        // Use Image composable instead of Box + paint for better compatibility with Modifier.blur
        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(-2f)
                .let {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && blur > 0f) {
                        it.blur(radius = blur.dp)
                    } else {
                        it
                    }
                }
        )

        // Dim overlay for image
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(-1f)
                .background(
                    Color.Black.copy(
                        alpha = dim
                    )
                )
        )
    }
}

/**
 * 扩展函数，用于保存自定义背景
 */
@OptIn(DelicateCoroutinesApi::class)
fun Context.saveCustomBackground(uri: Uri?) {
    if (uri != null) {
        // 使用IO调度器在后台线程中处理
        kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
            BackgroundManager.saveAndApplyCustomBackground(this@saveCustomBackground, uri)
        }
    } else {
        BackgroundManager.clearCustomBackground(this)
    }
}
