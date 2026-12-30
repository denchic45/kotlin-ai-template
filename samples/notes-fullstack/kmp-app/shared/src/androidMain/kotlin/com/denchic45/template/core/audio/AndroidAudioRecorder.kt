package com.denchic45.template.core.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.denchic45.template.core.di.ApplicationScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class AndroidAudioRecorder(
    context: Context,
    private val scope: ApplicationScope,
) : AudioRecorder {

    private val appContext: Context = context.applicationContext
    private val _isRecording = MutableStateFlow(false)
    override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    override val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    override val isAvailable: Boolean = true

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private var timerJob: Job? = null

    override suspend fun start(): Boolean {
        if (_isRecording.value) return false
        val audioDir = File(appContext.cacheDir, "audio").apply { mkdirs() }
        val file = File(audioDir, "rec_${System.currentTimeMillis()}.m4a")

        return try {
            val mediaRecorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(128_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            _elapsedMs.value = 0L
            _isRecording.value = true
            startTimer()
            true
        } catch (_: Throwable) {
            releaseRecorder()
            file.delete()
            outputFile = null
            _isRecording.value = false
            _elapsedMs.value = 0L
            false
        }
    }

    override suspend fun stop(): RecordedAudio? {
        if (!_isRecording.value) return null
        val file = outputFile
        val duration = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        _elapsedMs.value = 0L

        return try {
            recorder?.stop()
            releaseRecorder()
            outputFile = null
            if (file != null && file.exists() && file.length() > 0L) {
                RecordedAudio(path = file.absolutePath, durationMs = duration)
            } else {
                file?.delete()
                null
            }
        } catch (_: Throwable) {
            releaseRecorder()
            file?.delete()
            outputFile = null
            null
        }
    }

    override suspend fun cancel() {
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        _elapsedMs.value = 0L
        runCatching { recorder?.stop() }
        releaseRecorder()
        outputFile?.delete()
        outputFile = null
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_isRecording.value) {
                _elapsedMs.value = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
                delay(100L)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            MediaRecorder()
        }
    }

    private fun releaseRecorder() {
        runCatching { recorder?.release() }
        recorder = null
    }
}
