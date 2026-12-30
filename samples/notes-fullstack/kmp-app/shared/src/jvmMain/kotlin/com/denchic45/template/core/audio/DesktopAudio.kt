package com.denchic45.template.core.audio

import com.denchic45.template.core.di.ApplicationScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.File
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.LineEvent

class DesktopAudioRecorder : AudioRecorder {
    override val isAvailable: Boolean = false
    override val isRecording: StateFlow<Boolean> = MutableStateFlow(false)
    override val elapsedMs: StateFlow<Long> = MutableStateFlow(0L)

    override suspend fun start(): Boolean = false
    override suspend fun stop(): RecordedAudio? = null
    override suspend fun cancel() = Unit
}

class DesktopAudioPlayer(
    private val scope: ApplicationScope,
) : AudioPlayer {

    private val _state = MutableStateFlow(AudioPlaybackState())
    override val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var clip: Clip? = null
    private var currentId: String? = null
    private var progressJob: Job? = null

    override suspend fun play(id: String, filePath: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false

        if (!file.extension.equals("wav", ignoreCase = true)) {
            return withContext(Dispatchers.IO) {
                runCatching {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                        Desktop.getDesktop().open(file)
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)
            }
        }

        val currentClip = clip
        if (currentId == id && currentClip != null) {
            currentClip.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressLoop()
            return true
        }

        stop()

        return withContext(Dispatchers.IO) {
            runCatching {
                val audioInputStream = AudioSystem.getAudioInputStream(file)
                val newClip = AudioSystem.getClip()
                newClip.open(audioInputStream)
                newClip.addLineListener { event ->
                    if (event.type == LineEvent.Type.STOP &&
                        newClip.microsecondPosition >= newClip.microsecondLength
                    ) {
                        progressJob?.cancel()
                        progressJob = null
                        _state.value = AudioPlaybackState()
                    }
                }
                newClip.start()
                clip = newClip
                currentId = id
                _state.value = AudioPlaybackState(
                    playingId = id,
                    isPlaying = true,
                    positionMs = 0L,
                    durationMs = (newClip.microsecondLength / 1000L).coerceAtLeast(0L),
                )
                startProgressLoop()
                true
            }.getOrDefault(false)
        }
    }

    override fun pause() {
        val currentClip = clip ?: return
        currentClip.stop()
        progressJob?.cancel()
        progressJob = null
        _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = (currentClip.microsecondPosition / 1000L).coerceAtLeast(0L),
        )
    }

    override fun seekTo(positionMs: Long) {
        val currentClip = clip ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        currentClip.microsecondPosition = clamped * 1000L
        _state.value = _state.value.copy(positionMs = clamped)
    }

    override fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { clip?.stop() }
        runCatching { clip?.close() }
        clip = null
        currentId = null
        _state.value = AudioPlaybackState()
    }

    override fun release() {
        stop()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (_state.value.isPlaying) {
                val currentClip = clip ?: break
                _state.value = _state.value.copy(
                    positionMs = (currentClip.microsecondPosition / 1000L).coerceAtLeast(0L),
                )
                delay(150L)
            }
        }
    }
}
