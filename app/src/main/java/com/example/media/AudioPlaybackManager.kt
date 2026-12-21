package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackUiState(
    val activeMessageId: Long? = null,
    val activePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f
)

class AudioPlaybackManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null

    // True between prepareAsync() and onPrepared: start()/pause()
    // are illegal in that window, so a tap then cancels instead.
    private var preparing: Boolean = false

    private val _state = MutableStateFlow(AudioPlaybackUiState())
    val state: StateFlow<AudioPlaybackUiState> = _state.asStateFlow()

    fun togglePlay(messageId: Long, localPath: String, onError: (String) -> Unit = {}) {
        val current = _state.value
        if (current.activeMessageId == messageId && preparing) {
            stop()
            return
        }
        if (current.activeMessageId == messageId && player != null) {
            if (current.isPlaying) {
                runCatching { player?.pause() }
                _state.value = current.copy(isPlaying = false)
                tickerJob?.cancel()
            } else {
                runCatching {
                    applySpeed(player, current.speed)
                    player?.start()
                }
                _state.value = current.copy(isPlaying = true)
                startTicker()
            }
            return
        }

        stop()
        val file = File(localPath)
        if (!file.exists()) {
            onError("קובץ השמע אינו נמצא")
            return
        }

        try {
            // prepareAsync: synchronous prepare() blocked the main
            // thread on file I/O. Playback starts in onPrepared.
            val mp = MediaPlayer()
            player = mp
            preparing = true
            _state.value = _state.value.copy(
                activeMessageId = messageId,
                activePath = localPath,
                isPlaying = false,
                positionMs = 0,
                durationMs = 0
            )
            mp.setOnPreparedListener { prepared ->
                if (player !== prepared) return@setOnPreparedListener
                preparing = false
                applySpeed(prepared, _state.value.speed)
                runCatching { prepared.start() }
                    .onFailure {
                        stop()
                        onError("לא ניתן לנגן את קובץ השמע")
                        return@setOnPreparedListener
                    }
                _state.value = _state.value.copy(
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = prepared.duration.coerceAtLeast(1)
                )
                startTicker()
            }
            mp.setOnErrorListener { failed, _, _ ->
                if (player === failed) {
                    stop()
                    onError("לא ניתן לנגן את קובץ השמע")
                }
                true
            }
            mp.setOnCompletionListener {
                tickerJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = 0
                )
                runCatching { it.seekTo(0) }
            }
            mp.setDataSource(localPath)
            mp.prepareAsync()
        } catch (t: Throwable) {
            stop()
            onError("לא ניתן לנגן את קובץ השמע: ${t.message ?: "שגיאה"}")
        }
    }

    fun cycleSpeed() {
        val next = when {
            _state.value.speed < 1.25f -> 1.5f
            _state.value.speed < 1.75f -> 2.0f
            else -> 1.0f
        }
        _state.value = _state.value.copy(speed = next)
        applySpeed(player, next)
    }

    fun seekTo(positionMs: Int) {
        val mp = player ?: return
        runCatching {
            mp.seekTo(positionMs.coerceIn(0, mp.duration.coerceAtLeast(1)))
            _state.value = _state.value.copy(positionMs = mp.currentPosition)
        }
    }

    /** Cancel the internal scope; call when the owner ViewModel clears. */
    fun release() {
        stop()
        scope.cancel()
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        preparing = false
        // stop() is illegal while preparing; release() below is enough.
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _state.value = AudioPlaybackUiState(speed = _state.value.speed)
    }

    private fun applySpeed(mp: MediaPlayer?, speed: Float) {
        if (mp == null) return
        runCatching {
            val params = PlaybackParams().apply { this.speed = speed }
            mp.playbackParams = params
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (_state.value.isPlaying && player != null) {
                val pos = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
                val dur = runCatching { player?.duration ?: _state.value.durationMs }.getOrDefault(_state.value.durationMs)
                _state.value = _state.value.copy(positionMs = pos, durationMs = dur.coerceAtLeast(1))
                delay(120)
            }
        }
    }
}

data class RecordedVoiceResult(
    val filePath: String,
    val durationSec: Int,
    val waveform: ByteArray,
    val previewBars: List<Int> = emptyList()
)

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var segmentStartedAtMs: Long = 0L
    private var accumulatedActiveMs: Long = 0L
    private var paused: Boolean = false
    private val samples = mutableListOf<Int>()

    @Suppress("DEPRECATION")
    fun startRecording(): Result<Unit> {
        stopAndDelete()
        val voiceDir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        val attemptConfigs = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Triple("ogg", MediaRecorder.OutputFormat.OGG to MediaRecorder.AudioEncoder.OPUS, 48000 to 32000))
                add(Triple("ogg", MediaRecorder.OutputFormat.OGG to MediaRecorder.AudioEncoder.OPUS, 16000 to 24000))
            }
            add(Triple("m4a", MediaRecorder.OutputFormat.MPEG_4 to MediaRecorder.AudioEncoder.AAC, 44100 to 64000))
        }

        var lastError: Throwable? = null
        for ((ext, formatPair, rates) in attemptConfigs) {
            val file = File(voiceDir, "voice_${System.currentTimeMillis()}.$ext")
            var mr: MediaRecorder? = null
            try {
                mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    MediaRecorder()
                }
                mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                mr.setOutputFormat(formatPair.first)
                mr.setAudioEncoder(formatPair.second)
                mr.setAudioChannels(1)
                mr.setAudioSamplingRate(rates.first)
                mr.setAudioEncodingBitRate(rates.second)
                mr.setOutputFile(file.absolutePath)
                mr.prepare()
                mr.start()

                recorder = mr
                outputFile = file
                segmentStartedAtMs = System.currentTimeMillis()
                accumulatedActiveMs = 0L
                paused = false
                samples.clear()
                return Result.success(Unit)
            } catch (t: Throwable) {
                lastError = t
                runCatching { mr?.reset() }
                runCatching { mr?.release() }
                runCatching { file.delete() }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("לא ניתן לאתחל מקליט קול"))
    }

    fun pauseRecording(): Boolean {
        val mr = recorder ?: return false
        if (paused) return true
        return runCatching {
            mr.pause()
            accumulatedActiveMs += (System.currentTimeMillis() - segmentStartedAtMs).coerceAtLeast(0L)
            paused = true
            true
        }.getOrDefault(false)
    }

    fun resumeRecording(): Boolean {
        val mr = recorder ?: return false
        if (!paused) return true
        return runCatching {
            mr.resume()
            segmentStartedAtMs = System.currentTimeMillis()
            paused = false
            true
        }.getOrDefault(false)
    }

    fun sampleAmplitude(): Int {
        if (paused) return 0
        val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        val norm = ((amp / 32767f) * 31f).toInt().coerceIn(0, 31)
        samples.add(norm)
        return norm
    }

    fun recentSamples(maxCount: Int = 36): List<Int> {
        return if (samples.size <= maxCount) samples.toList() else samples.takeLast(maxCount)
    }

    fun activeElapsedSeconds(): Int {
        val activeMs = accumulatedActiveMs + if (paused || recorder == null) 0L else {
            (System.currentTimeMillis() - segmentStartedAtMs).coerceAtLeast(0L)
        }
        return ((activeMs + 200L) / 1000L).toInt().coerceAtLeast(0)
    }

    fun stopAndBuild(): RecordedVoiceResult? {
        val mr = recorder ?: return null
        val file = outputFile
        val totalActiveMs = accumulatedActiveMs + if (paused) 0L else {
            (System.currentTimeMillis() - segmentStartedAtMs).coerceAtLeast(0L)
        }
        val elapsedSec = ((totalActiveMs + 500L) / 1000L).toInt().coerceAtLeast(1)
        recorder = null
        outputFile = null
        paused = false
        accumulatedActiveMs = 0L
        val stoppedOk = runCatching {
            mr.stop()
            true
        }.getOrDefault(false)
        runCatching { mr.release() }
        if (!stoppedOk || file == null || !file.exists() || file.length() < 64L || totalActiveMs < 250L) {
            file?.delete()
            samples.clear()
            return null
        }
        val bars = if (samples.isEmpty()) List(28) { 6 } else {
            List(28) { idx ->
                val src = (idx * samples.size / 28).coerceIn(0, samples.lastIndex)
                samples[src].coerceIn(2, 31)
            }
        }
        val waveform = packTdWaveform(samples)
        samples.clear()
        return RecordedVoiceResult(
            filePath = file.absolutePath,
            durationSec = elapsedSec,
            waveform = waveform,
            previewBars = bars
        )
    }

    fun stopAndDelete() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        paused = false
        accumulatedActiveMs = 0L
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        file?.delete()
        samples.clear()
    }

    /**
     * TDLib packs voice note waveforms as 5-bit values (0..31), up to 100 samples.
     */
    private fun packTdWaveform(rawSamples: List<Int>): ByteArray {
        val count = 32
        val picked = if (rawSamples.isEmpty()) {
            IntArray(count) { 4 }
        } else {
            IntArray(count) { idx ->
                val srcIdx = (idx * rawSamples.size / count).coerceIn(0, rawSamples.lastIndex)
                rawSamples[srcIdx].coerceIn(0, 31)
            }
        }
        val bitCount = count * 5
        val out = ByteArray((bitCount + 7) / 8)
        for (i in picked.indices) {
            val v = picked[i]
            val bitPos = i * 5
            val byteIdx = bitPos / 8
            val bitOffset = bitPos % 8
            out[byteIdx] = (out[byteIdx].toInt() or ((v shl bitOffset) and 0xFF)).toByte()
            if (bitOffset > 3 && byteIdx + 1 < out.size) {
                out[byteIdx + 1] = (out[byteIdx + 1].toInt() or (v ushr (8 - bitOffset))).toByte()
            }
        }
        return out
    }
}
