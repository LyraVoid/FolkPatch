package me.bmax.apatch.util

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.bmax.apatch.ui.theme.MusicConfig
import java.io.File

object MusicManager : DefaultLifecycleObserver {
    private const val TAG = "MusicManager"
    private var mediaPlayer: MediaPlayer? = null
    private var isPreparing = false
    private var context: Context? = null

    private val isForeground: Boolean
        get() = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0)
    val currentPosition: StateFlow<Int> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0)
    val duration: StateFlow<Int> = _duration.asStateFlow()

    fun init(ctx: Context) {
        // 仅主进程管理背景音乐：WebUIActivity 位于独立 ":webui" 进程，
        // 若在子进程初始化会创建第二个 MediaPlayer 与主进程实例重叠播放
        if (!isMainProcess(ctx)) return

        context = ctx.applicationContext
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    private fun isMainProcess(ctx: Context): Boolean {
        val processName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return true
            val pid = android.os.Process.myPid()
            am.runningAppProcesses?.find { it.pid == pid }?.processName
        }
        return processName == null || processName == ctx.packageName
    }

    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                if (mediaPlayer?.isPlaying == true) {
                    _currentPosition.value = mediaPlayer?.currentPosition ?: 0
                }
                delay(1000)
            }
        }
    }

    private fun prepareAndPlay() {
        if (context == null) return
        val file = MusicConfig.getMusicFile(context!!) ?: return

        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            } else {
                mediaPlayer?.reset()
            }

            mediaPlayer?.apply {
                setDataSource(context!!, Uri.fromFile(file))
                setVolume(MusicConfig.volume, MusicConfig.volume)
                isLooping = MusicConfig.isLoopingEnabled
                setOnPreparedListener { mp ->
                    if (mp !== mediaPlayer) return@setOnPreparedListener
                    isPreparing = false
                    _duration.value = mp.duration
                    play()
                }
                setOnCompletionListener {
                    if (!isLooping) {
                        _isPlaying.value = false
                        _currentPosition.value = 0
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                    isPreparing = false
                    _isPlaying.value = false
                    true
                }
                isPreparing = true
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play music", e)
            isPreparing = false
            _isPlaying.value = false
        }
    }

    fun play() {
        if (!isForeground || !MusicConfig.isMusicEnabled || isPreparing) return
        if (mediaPlayer == null) {
            prepareAndPlay()
        } else {
            try {
                if (!mediaPlayer!!.isPlaying) {
                    mediaPlayer?.start()
                    _isPlaying.value = true
                    startProgressUpdater()
                }
            } catch (e: Exception) {
                 Log.e(TAG, "Error in play()", e)
                 // Try to recover
                 prepareAndPlay()
            }
        }
    }

    fun seekTo(position: Int) {
        try {
            mediaPlayer?.seekTo(position)
            _currentPosition.value = position
        } catch (e: Exception) {
            Log.e(TAG, "Error in seekTo()", e)
        }
    }

    fun pause() {
        try {
            if (_isPlaying.value) {
                mediaPlayer?.pause()
                _isPlaying.value = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in pause()", e)
        }
    }

    fun toggle() {
        if (_isPlaying.value) {
            pause()
        } else {
            play()
        }
    }

    fun stop() {
        try {
            progressJob?.cancel()
            mediaPlayer?.release()
            mediaPlayer = null
            isPreparing = false
            _isPlaying.value = false
            _currentPosition.value = 0
            _duration.value = 0
        } catch (e: Exception) {
            Log.e(TAG, "Error in stop()", e)
        }
    }

    fun updateVolume(volume: Float) {
        try {
            mediaPlayer?.setVolume(volume, volume)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting volume", e)
        }
    }

    fun updateLooping(looping: Boolean) {
        try {
            mediaPlayer?.isLooping = looping
        } catch (e: Exception) {
            Log.e(TAG, "Error setting looping", e)
        }
    }
    
    fun reload() {
        // Called when settings change (e.g. new file selected)
        stop()
        if (MusicConfig.isAutoPlayEnabled) {
            play()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        // App comes to foreground
        if (MusicConfig.isAutoPlayEnabled) {
            play()
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        // App goes to background
        pause()
    }
}
