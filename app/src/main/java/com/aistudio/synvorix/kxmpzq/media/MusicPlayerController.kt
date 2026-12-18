package com.aistudio.synvorix.kxmpzq.media

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MusicPlaybackState(
    val activeTrackId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

class MusicPlayerController(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var loadJob: Job? = null
    private var isPrepared: Boolean = false

    private val _playbackState = MutableStateFlow(MusicPlaybackState())
    val playbackState: StateFlow<MusicPlaybackState> = _playbackState.asStateFlow()

    fun togglePlayPause(
        trackId: String,
        preferredPath: String,
        fallbackPath: String = "",
        onError: (String) -> Unit = {}
    ) {
        val current = _playbackState.value
        val activeMp = mediaPlayer
        if (current.activeTrackId == trackId && activeMp != null && isPrepared) {
            runCatching {
                if (current.isPlaying) {
                    activeMp.pause()
                    _playbackState.value = current.copy(isPlaying = false)
                    tickerJob?.cancel()
                } else {
                    activeMp.start()
                    _playbackState.value = current.copy(isPlaying = true)
                    startTicker()
                }
            }.onFailure {
                stop()
                onError(it.localizedMessage ?: "Audio state error.")
            }
            return
        }

        stop()
        loadJob = scope.launch(Dispatchers.Main) {
            val validFile = withContext(Dispatchers.IO) {
                val primary = preferredPath.takeIf { it.isNotBlank() }?.let { File(it) }
                if (primary != null && primary.exists() && primary.length() > 44L) {
                    primary
                } else {
                    val fb = fallbackPath.takeIf { it.isNotBlank() }?.let { File(it) }
                    if (fb != null && fb.exists() && fb.length() > 44L) fb else null
                }
            }
            if (validFile == null) {
                onError("Audio file not found on device.")
                return@launch
            }

            try {
                val mp = MediaPlayer().apply {
                    setDataSource(validFile.absolutePath)
                    setOnPreparedListener { preparedMp ->
                        if (mediaPlayer !== preparedMp) {
                            runCatching { preparedMp.release() }
                            return@setOnPreparedListener
                        }
                        isPrepared = true
                        runCatching {
                            preparedMp.start()
                            _playbackState.value = MusicPlaybackState(
                                activeTrackId = trackId,
                                isPlaying = true,
                                positionMs = 0,
                                durationMs = preparedMp.duration.coerceAtLeast(1)
                            )
                            startTicker()
                        }.onFailure { err ->
                            stop()
                            onError(err.localizedMessage ?: "Audio start failed.")
                        }
                    }
                    setOnCompletionListener {
                        tickerJob?.cancel()
                        _playbackState.value = _playbackState.value.copy(
                            isPlaying = false,
                            positionMs = 0
                        )
                    }
                    setOnErrorListener { _, _, _ ->
                        stop()
                        onError("Audio playback failed.")
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (e: Exception) {
                Log.e("MusicPlayerController", "Playback failed", e)
                stop()
                onError(e.localizedMessage ?: "Audio playback failed.")
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                if (!isPrepared) {
                    delay(100L)
                    continue
                }
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration.coerceAtLeast(1) }.getOrDefault(1)
                    _playbackState.value = _playbackState.value.copy(
                        positionMs = pos,
                        durationMs = dur
                    )
                }
                delay(150L)
            }
        }
    }

    fun stop() {
        loadJob?.cancel()
        loadJob = null
        tickerJob?.cancel()
        tickerJob = null
        isPrepared = false
        try {
            mediaPlayer?.let { mp ->
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.release() }
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        _playbackState.value = MusicPlaybackState()
    }
}
