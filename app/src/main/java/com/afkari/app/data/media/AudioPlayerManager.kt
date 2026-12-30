package com.afkari.app.data.media

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val activeItemId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Single shared MediaPlayer controller across the whole app so playing a voice
 * note cleanly pauses/replaces any other voice note and never leaks native handles.
 */
class AudioPlayerManager(private val storageManager: MediaStorageManager) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    @Synchronized
    fun togglePlayback(itemId: Long, filePath: String?, fallbackDurationMs: Long = 0L) {
        val current = _state.value
        if (current.activeItemId == itemId && mediaPlayer != null) {
            if (current.isPlaying) {
                runCatching { mediaPlayer?.pause() }
                progressJob?.cancel()
                _state.value = current.copy(isPlaying = false, errorMessage = null)
            } else {
                runCatching {
                    mediaPlayer?.start()
                    _state.value = current.copy(isPlaying = true, errorMessage = null)
                    startProgressTicker()
                }.onFailure {
                    stop()
                    _state.value = AudioPlaybackState(errorMessage = "تعذّر تشغيل التسجيل الصوتي")
                }
            }
            return
        }

        val file = storageManager.resolveFile(filePath)
        if (file == null || !file.exists() || file.length() == 0L) {
            stop()
            _state.value = AudioPlaybackState(errorMessage = "ملف التسجيل الصوتي غير موجود")
            return
        }

        stop()
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
                    runCatching { seekTo(0) }
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    _state.value = AudioPlaybackState(errorMessage = "تعذّر تشغيل هذا التسجيل الصوتي")
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            val duration = player.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs
            _state.value = AudioPlaybackState(
                activeItemId = itemId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = duration,
                errorMessage = null
            )
            startProgressTicker()
        } catch (_: Throwable) {
            stop()
            _state.value = AudioPlaybackState(errorMessage = "تعذّر فتح ملف التسجيل الصوتي")
        }
    }

    @Synchronized
    fun seekTo(itemId: Long, positionMs: Long) {
        val player = mediaPlayer ?: return
        if (_state.value.activeItemId != itemId) return
        val maxDuration = _state.value.durationMs.coerceAtLeast(0L)
        val clamped = positionMs.coerceIn(0L, maxDuration)
        runCatching {
            player.seekTo(clamped.toInt())
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    @Synchronized
    fun stopIfPlaying(itemId: Long) {
        if (_state.value.activeItemId == itemId) {
            stop()
        }
    }

    @Synchronized
    fun stop() {
        progressJob?.cancel()
        progressJob = null
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
        _state.value = AudioPlaybackState()
    }

    fun clearError() {
        if (_state.value.errorMessage != null) {
            _state.value = _state.value.copy(errorMessage = null)
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                val playing = runCatching { player.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
                val dur = runCatching { player.duration.toLong() }.getOrDefault(_state.value.durationMs)
                _state.value = _state.value.copy(
                    positionMs = pos.coerceAtLeast(0L),
                    durationMs = dur.coerceAtLeast(_state.value.durationMs)
                )
                delay(100L)
            }
        }
    }
}
