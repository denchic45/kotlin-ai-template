package com.denchic45.template.core.audio

import android.media.MediaPlayer
import com.denchic45.template.core.di.ApplicationScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AndroidAudioPlayer(
    private val scope: ApplicationScope,
) : AudioPlayer {

    private val _state = MutableStateFlow(AudioPlaybackState())
    override val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var currentId: String? = null
    private var progressJob: Job? = null

    override suspend fun play(id: String, filePath: String): Boolean {
        val current = player
        if (currentId == id && current != null) {
            return try {
                current.start()
                _state.value = _state.value.copy(isPlaying = true)
                startProgressLoop()
                true
            } catch (_: Throwable) {
                stop()
                false
            }
        }

        stop()

        return try {
            val mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    progressJob?.cancel()
                    progressJob = null
                    _state.value = AudioPlaybackState()
                    releasePlayer()
                }
                start()
            }
            player = mediaPlayer
            currentId = id
            _state.value = AudioPlaybackState(
                playingId = id,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mediaPlayer.duration.toLong().coerceAtLeast(0L),
            )
            startProgressLoop()
            true
        } catch (_: Throwable) {
            stop()
            false
        }
    }

    override fun pause() {
        val current = player ?: return
        runCatching {
            if (current.isPlaying) current.pause()
        }
        progressJob?.cancel()
        progressJob = null
        _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = runCatching { current.currentPosition.toLong() }.getOrDefault(_state.value.positionMs),
        )
    }

    override fun seekTo(positionMs: Long) {
        val current = player ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        runCatching { current.seekTo(clamped.toInt()) }
        _state.value = _state.value.copy(positionMs = clamped)
    }

    override fun stop() {
        progressJob?.cancel()
        progressJob = null
        releasePlayer()
        _state.value = AudioPlaybackState()
    }

    override fun release() {
        stop()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (_state.value.isPlaying) {
                val current = player ?: break
                val pos = runCatching { current.currentPosition.toLong() }.getOrDefault(0L)
                _state.value = _state.value.copy(positionMs = pos.coerceAtLeast(0L))
                delay(150L)
            }
        }
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        currentId = null
    }
}
