package com.denchic45.template.core.audio

import kotlinx.coroutines.flow.StateFlow

data class RecordedAudio(
    val path: String,
    val durationMs: Long,
    val mimeType: String = "audio/mp4",
)

interface AudioRecorder {
    val isAvailable: Boolean
    val isRecording: StateFlow<Boolean>
    val elapsedMs: StateFlow<Long>

    suspend fun start(): Boolean
    suspend fun stop(): RecordedAudio?
    suspend fun cancel()
}
