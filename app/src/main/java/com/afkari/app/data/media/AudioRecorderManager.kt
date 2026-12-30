package com.afkari.app.data.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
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
import java.io.File

data class RecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val targetIdeaId: Long? = null,
    val amplitudes: List<Float> = emptyList()
)

class AudioRecorderManager(
    private val context: Context,
    private val storageManager: MediaStorageManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    @Synchronized
    fun startRecording(ideaId: Long? = null): Result<Unit> {
        if (_state.value.isRecording) {
            return Result.success(Unit)
        }
        val file = storageManager.createAudioOutputFile()
        return try {
            val mediaRecorder = createRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            _state.value = RecordingState(
                isRecording = true,
                elapsedMs = 0L,
                targetIdeaId = ideaId,
                amplitudes = emptyList()
            )
            startTicker()
            Result.success(Unit)
        } catch (t: Throwable) {
            cleanupRecorder()
            runCatching { if (file.exists()) file.delete() }
            Result.failure(IllegalStateException("تعذّر بدء التسجيل الصوتي. تأكد من السماح بالمايكروفون.", t))
        }
    }

    @Synchronized
    fun stopRecording(): Result<Pair<File, Long>> {
        val currentRecorder = recorder
        val file = outputFile
        if (currentRecorder == null || file == null || !_state.value.isRecording) {
            cleanupState()
            return Result.failure(IllegalStateException("لا يوجد تسجيل نشط"))
        }

        val elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
        tickerJob?.cancel()
        tickerJob = null

        return try {
            currentRecorder.stop()
            cleanupRecorder()
            if (elapsedMs < 450L || !file.exists() || file.length() < 512L) {
                runCatching { if (file.exists()) file.delete() }
                Result.failure(IllegalStateException("التسجيل قصير جداً، حاول التحدث لفترة أطول قليلاً."))
            } else {
                Result.success(file to elapsedMs)
            }
        } catch (t: Throwable) {
            cleanupRecorder()
            runCatching { if (file.exists()) file.delete() }
            Result.failure(IllegalStateException("التسجيل قصير جداً أو حدث خطأ أثناء الحفظ.", t))
        }
    }

    @Synchronized
    fun cancelRecording() {
        val file = outputFile
        tickerJob?.cancel()
        tickerJob = null
        runCatching { recorder?.stop() }
        cleanupRecorder()
        runCatching { if (file != null && file.exists()) file.delete() }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            val amps = ArrayDeque<Float>(36)
            while (isActive && _state.value.isRecording) {
                val rawAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (rawAmp / 18_000f).coerceIn(0.08f, 1.0f)
                if (amps.size >= 36) amps.removeFirst()
                amps.addLast(normalized)
                _state.value = _state.value.copy(
                    elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L),
                    amplitudes = amps.toList()
                )
                delay(120L)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context.applicationContext)
        } else {
            MediaRecorder()
        }
    }

    private fun cleanupRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        outputFile = null
        cleanupState()
    }

    private fun cleanupState() {
        tickerJob?.cancel()
        tickerJob = null
        _state.value = RecordingState()
    }
}
