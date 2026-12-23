package com.dohmazoor.app.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import com.dohmazoor.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, zero-latency UI click sound player backed by `res/raw/ui_click.wav`.
 * Respects both the in-app Sound toggle (persisted) and the device ringer mode.
 */
class SoundEffects(context: Context) {

    private val prefs = context.getSharedPreferences("doh_mazoor_prefs", Context.MODE_PRIVATE)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, true))
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build()
    }.getOrNull()

    private var clickSoundId: Int = 0
    private var loaded: Boolean = false

    init {
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId == clickSoundId) {
                loaded = true
            }
        }
        clickSoundId = runCatching {
            soundPool?.load(context, R.raw.ui_click, 1) ?: 0
        }.getOrDefault(0)
    }

    fun toggle() {
        val next = !_enabled.value
        _enabled.value = next
        prefs.edit().putBoolean(KEY_ENABLED, next).apply()
        if (next) playClick()
    }

    fun playClick() {
        if (!_enabled.value) return
        val ringer = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringer != AudioManager.RINGER_MODE_NORMAL) return
        if (loaded && clickSoundId != 0) {
            soundPool?.play(clickSoundId, 0.45f, 0.45f, 1, 0, 1.0f)
        } else {
            runCatching {
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
            }
        }
    }

    fun release() {
        runCatching { soundPool?.release() }
    }

    companion object {
        private const val KEY_ENABLED = "sound_enabled"
    }
}

val LocalPlayClick = staticCompositionLocalOf<() -> Unit> { {} }
