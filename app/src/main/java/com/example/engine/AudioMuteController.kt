package com.example.engine

import android.content.Context
import android.media.AudioManager
import android.media.session.MediaController
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import com.example.data.MuteMethod
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

class AudioMuteController(context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)

    @Volatile
    private var savedVolumeIndex: Int? = null

    @Volatile
    private var mutedViaStreamFlag: Boolean = false

    @Volatile
    var isMutedByEngine: Boolean = false
        private set

    fun getMaxVolume(): Int = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15

    fun getCurrentVolumeIndex(): Int = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0

    fun getCurrentVolumePercent(): Int {
        val current = getCurrentVolumeIndex()
        val max = getMaxVolume()
        return ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun getSavedVolumePercent(): Int {
        val max = getMaxVolume()
        val index = savedVolumeIndex ?: getCurrentVolumeIndex()
        return ((index.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun isStreamCurrentlyMuted(): Boolean {
        val manager = audioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            manager.isStreamMute(AudioManager.STREAM_MUSIC) || manager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        } else {
            manager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        }
    }

    fun mute(method: MuteMethod): Int {
        val manager = audioManager ?: return 0
        if (!isMutedByEngine) {
            val currentVol = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentVol > 0) {
                savedVolumeIndex = currentVol
            }
        }

        val max = getMaxVolume()
        val savedPercent = ((savedVolumeIndex ?: manager.getStreamVolume(AudioManager.STREAM_MUSIC)).toFloat() / max * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        runCatching {
            when (method) {
                MuteMethod.STREAM_MUTE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        manager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
                        mutedViaStreamFlag = true
                    } else {
                        manager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                        mutedViaStreamFlag = false
                    }
                }

                MuteMethod.ZERO_VOLUME -> {
                    manager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                    mutedViaStreamFlag = false
                }
            }
            isMutedByEngine = true
        }
        return savedPercent
    }

    suspend fun unmute(fadeRestore: Boolean) {
        val manager = audioManager ?: run {
            resetTracking()
            return
        }

        val targetVolume = savedVolumeIndex
        val wasStreamFlag = mutedViaStreamFlag
        resetTracking()

        runCatching {
            if (wasStreamFlag && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                if (targetVolume != null && manager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                    manager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
                }
            } else if (targetVolume != null && targetVolume > 0) {
                if (fadeRestore && targetVolume > 1) {
                    val steps = targetVolume.coerceAtMost(6)
                    val delayStepMs = (600L / steps).coerceAtLeast(45L)
                    for (step in 1..steps) {
                        val level = ((targetVolume.toFloat() * step) / steps).roundToInt().coerceIn(1, targetVolume)
                        manager.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
                        if (step < steps) delay(delayStepMs)
                    }
                } else {
                    manager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
        }
    }

    fun attemptSkip(mediaController: MediaController?): String {
        val controllerSent = runCatching {
            if (mediaController != null) {
                mediaController.transportControls.skipToNext()
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (controllerSent) {
            return "Sent skipToNext via MediaController"
        }

        val keySent = runCatching {
            val manager = audioManager ?: return@runCatching false
            val now = SystemClock.uptimeMillis()
            val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT, 0)
            val up = KeyEvent(now + 20L, now + 20L, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_NEXT, 0)
            manager.dispatchMediaKeyEvent(down)
            manager.dispatchMediaKeyEvent(up)
            true
        }.getOrDefault(false)

        return if (keySent) {
            "Dispatched KEYCODE_MEDIA_NEXT"
        } else {
            "Skip command unavailable; staying muted"
        }
    }

    fun seekTo(mediaController: MediaController?, positionMs: Long): Boolean {
        if (mediaController == null) return false
        return runCatching {
            mediaController.transportControls.seekTo(positionMs.coerceAtLeast(0L))
            true
        }.getOrDefault(false)
    }

    private fun resetTracking() {
        isMutedByEngine = false
        mutedViaStreamFlag = false
        savedVolumeIndex = null
    }
}
