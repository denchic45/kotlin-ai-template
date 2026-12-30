package com.denchic45.template.core.audio

import com.denchic45.template.core.di.ApplicationScope
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioRecorder
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVEncoderAudioQualityKey
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.AVFAudio.setActive
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970

@OptIn(ExperimentalForeignApi::class)
class IosAudioRecorder(
    private val scope: ApplicationScope,
) : AudioRecorder {

    private val _isRecording = MutableStateFlow(false)
    override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    override val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    override val isAvailable: Boolean = true

    private var recorder: AVAudioRecorder? = null
    private var outputPath: String? = null
    private var startedAtMs: Long = 0L
    private var timerJob: Job? = null

    override suspend fun start(): Boolean {
        if (_isRecording.value) return false
        val fileName = "rec_${(NSDate().timeIntervalSince1970 * 1000).toLong()}.m4a"
        val path = NSTemporaryDirectory() + fileName
        val url = NSURL.fileURLWithPath(path)

        return try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayAndRecord, error = null)
            session.setActive(true, error = null)

            val settings = mapOf<Any?, Any?>(
                AVFormatIDKey to kAudioFormatMPEG4AAC.toLong(),
                AVSampleRateKey to 44_100.0,
                AVNumberOfChannelsKey to 1,
                AVEncoderAudioQualityKey to 64, // AVAudioQualityMedium
            )
            val avRecorder = AVAudioRecorder(uRL = url, settings = settings, error = null)
            if (!avRecorder.prepareToRecord() || !avRecorder.record()) {
                return false
            }

            recorder = avRecorder
            outputPath = path
            startedAtMs = (NSDate().timeIntervalSince1970 * 1000).toLong()
            _elapsedMs.value = 0L
            _isRecording.value = true
            startTimer()
            true
        } catch (_: Throwable) {
            recorder = null
            outputPath = null
            _isRecording.value = false
            _elapsedMs.value = 0L
            false
        }
    }

    override suspend fun stop(): RecordedAudio? {
        if (!_isRecording.value) return null
        val path = outputPath
        val duration = ((NSDate().timeIntervalSince1970 * 1000).toLong() - startedAtMs).coerceAtLeast(0L)
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        _elapsedMs.value = 0L

        recorder?.stop()
        recorder = null
        outputPath = null

        return if (path != null && NSFileManager.defaultManager.fileExistsAtPath(path)) {
            RecordedAudio(path = path, durationMs = duration)
        } else {
            null
        }
    }

    override suspend fun cancel() {
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        _elapsedMs.value = 0L
        recorder?.stop()
        recorder?.deleteRecording()
        recorder = null
        outputPath = null
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_isRecording.value) {
                val now = (NSDate().timeIntervalSince1970 * 1000).toLong()
                _elapsedMs.value = (now - startedAtMs).coerceAtLeast(0L)
                delay(100L)
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
class IosAudioPlayer(
    private val scope: ApplicationScope,
) : AudioPlayer {

    private val _state = MutableStateFlow(AudioPlaybackState())
    override val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var player: AVAudioPlayer? = null
    private var currentId: String? = null
    private var progressJob: Job? = null

    override suspend fun play(id: String, filePath: String): Boolean {
        val current = player
        if (currentId == id && current != null) {
            current.play()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressLoop()
            return true
        }

        stop()

        return try {
            val url = NSURL.fileURLWithPath(filePath)
            val avPlayer = AVAudioPlayer(contentsOfURL = url, error = null)
            if (!avPlayer.prepareToPlay() || !avPlayer.play()) return false

            player = avPlayer
            currentId = id
            _state.value = AudioPlaybackState(
                playingId = id,
                isPlaying = true,
                positionMs = 0L,
                durationMs = (avPlayer.duration * 1000.0).toLong().coerceAtLeast(0L),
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
        current.pause()
        progressJob?.cancel()
        progressJob = null
        _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = (current.currentTime * 1000.0).toLong().coerceAtLeast(0L),
        )
    }

    override fun seekTo(positionMs: Long) {
        val current = player ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        current.currentTime = clamped / 1000.0
        _state.value = _state.value.copy(positionMs = clamped)
    }

    override fun stop() {
        progressJob?.cancel()
        progressJob = null
        player?.stop()
        player = null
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
                val current = player ?: break
                if (!current.isPlaying()) {
                    _state.value = AudioPlaybackState()
                    break
                }
                _state.value = _state.value.copy(
                    positionMs = (current.currentTime * 1000.0).toLong().coerceAtLeast(0L),
                )
                delay(150L)
            }
        }
    }
}
