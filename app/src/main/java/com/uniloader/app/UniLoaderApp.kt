package com.uniloader.app

import android.app.Application
import android.util.Log
import com.uniloader.app.analytics.AppAnalytics
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class EngineInitState {
    data object Initializing : EngineInitState()
    data object Ready : EngineInitState()
    data class Error(val message: String) : EngineInitState()
}

class UniLoaderApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _engineState = MutableStateFlow<EngineInitState>(EngineInitState.Initializing)
    val engineState: StateFlow<EngineInitState> = _engineState.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        AppAnalytics.init(this)
        initEngines()
    }

    fun initEngines() {
        if (_engineState.value is EngineInitState.Ready) return
        _engineState.value = EngineInitState.Initializing
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(this@UniLoaderApp)
                FFmpeg.getInstance().init(this@UniLoaderApp)
                _engineState.value = EngineInitState.Ready
            } catch (e: Exception) {
                Log.e("UniLoaderApp", "Failed to initialize engines", e)
                _engineState.value = EngineInitState.Error(
                    e.message ?: "Failed to initialize yt-dlp / FFmpeg engine"
                )
            }
        }
    }
}
