package com.denchic45.template.core.audio

import kotlinx.coroutines.flow.StateFlow

data class AudioPlaybackState(
    val playingId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

interface AudioPlayer {
    val state: StateFlow<AudioPlaybackState>

    suspend fun play(id: String, filePath: String): Boolean
    fun pause()
    fun seekTo(positionMs: Long)
    fun stop()
    fun release()
}
