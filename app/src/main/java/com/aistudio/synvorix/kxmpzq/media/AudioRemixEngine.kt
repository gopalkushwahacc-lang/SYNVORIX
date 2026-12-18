package com.aistudio.synvorix.kxmpzq.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class DjVoiceClipInput(
    val requestedStartSec: Double,
    val file: File
)

data class MixedTrackOutput(
    val wavFile: File,
    val durationSec: Int,
    val cueStartTimesSec: List<Double>,
    val cueEndTimesSec: List<Double>
)

object AudioRemixEngine {
    private const val TAG = "AudioRemixEngine"
    private const val SAMPLE_RATE = 44100
    private const val TRACK_DURATION_SEC = 24
    private const val DUCKED_BG_GAIN = 0.20f

    fun musicOutputDirectory(context: Context): File =
        File(context.filesDir, "synvorix_music").apply { mkdirs() }

    suspend fun synthesizeAndMixTrack(
        context: Context,
        trackId: String,
        category: MusicCategory,
        mode: MusicCreationMode,
        bpm: Int,
        djVoiceClips: List<DjVoiceClipInput>,
        scriptOnlyCueStartsSec: List<Double> = emptyList()
    ): Result<MixedTrackOutput> = withContext(Dispatchers.Default) {
        try {
            val safeBpm = bpm.coerceIn(68, 145)
            val totalSamples = SAMPLE_RATE * TRACK_DURATION_SEC
            val mixBuffer = FloatArray(totalSamples)

            // 1. Synthesize 100% Copyright-Free Category Beat + Chords + Melody
            synthesizeInstrumentalBed(
                buffer = mixBuffer,
                category = category,
                mode = mode,
                bpm = safeBpm
            )

            // 2. Decode any DJ voice clips (ElevenLabs MP3 / Google TTS WAV / Android TTS WAV)
            val decodedClips = djVoiceClips.mapNotNull { clip ->
                val pcm = decodeAudioFileToMono44100(clip.file)
                if (pcm != null && pcm.isNotEmpty()) {
                    Triple(clip.requestedStartSec, pcm, clip.file.name)
                } else {
                    null
                }
            }

            // 3. Apply Real Audio Ducking (Music drops to 20% while DJ speaks, then Beat Drop!)
            val duckEnvelope = FloatArray(totalSamples) { 1.0f }
            val actualCueStarts = mutableListOf<Double>()
            val actualCueEnds = mutableListOf<Double>()

            val fadeSamples = (SAMPLE_RATE * 0.14).toInt()
            var cursorSample = 0

            for ((reqSec, voicePcm, _) in decodedClips) {
                val startSample = (reqSec * SAMPLE_RATE).toInt()
                    .coerceAtLeast(cursorSample + (SAMPLE_RATE * 0.5).toInt())
                    .coerceIn(0, (totalSamples - SAMPLE_RATE).coerceAtLeast(0))
                val endSample = (startSample + voicePcm.size).coerceAtMost(totalSamples - 1)
                if (endSample <= startSample) continue

                actualCueStarts.add(startSample.toDouble() / SAMPLE_RATE)
                actualCueEnds.add(endSample.toDouble() / SAMPLE_RATE)
                cursorSample = endSample

                // Duck background music over [startSample - fadeSamples .. endSample + fadeSamples]
                val duckStart = (startSample - fadeSamples).coerceAtLeast(0)
                val duckEnd = (endSample + fadeSamples).coerceAtMost(totalSamples - 1)
                for (i in duckStart..duckEnd) {
                    val target = when {
                        i < startSample -> {
                            val t = (i - duckStart).toFloat() / fadeSamples.coerceAtLeast(1)
                            1.0f - (1.0f - DUCKED_BG_GAIN) * t
                        }
                        i > endSample -> {
                            val t = (i - endSample).toFloat() / fadeSamples.coerceAtLeast(1)
                            DUCKED_BG_GAIN + (1.0f - DUCKED_BG_GAIN) * t
                        }
                        else -> DUCKED_BG_GAIN
                    }
                    if (target < duckEnvelope[i]) {
                        duckEnvelope[i] = target
                    }
                }
            }

            // If Remix mode has no external Voice API key, still apply Beat Drop riser & optional script cue windows
            if (mode == MusicCreationMode.DJ_REMIX && decodedClips.isEmpty() && scriptOnlyCueStartsSec.isNotEmpty()) {
                for (cueSec in scriptOnlyCueStartsSec) {
                    val startSample = (cueSec * SAMPLE_RATE).toInt().coerceIn(0, totalSamples - 1)
                    val endSample = (startSample + (SAMPLE_RATE * 1.8).toInt()).coerceAtMost(totalSamples - 1)
                    actualCueStarts.add(startSample.toDouble() / SAMPLE_RATE)
                    actualCueEnds.add(endSample.toDouble() / SAMPLE_RATE)
                    // Light Beat-Break / Drop dip even without voice file so Remix Beat Drop is audible
                    val duckStart = (startSample - fadeSamples).coerceAtLeast(0)
                    val duckEnd = (endSample + fadeSamples).coerceAtMost(totalSamples - 1)
                    for (i in duckStart..duckEnd) {
                        val target = when {
                            i < startSample -> 1.0f - 0.65f * ((i - duckStart).toFloat() / fadeSamples.coerceAtLeast(1))
                            i > endSample -> 0.35f + 0.65f * ((i - endSample).toFloat() / fadeSamples.coerceAtLeast(1))
                            else -> 0.35f
                        }
                        if (target < duckEnvelope[i]) duckEnvelope[i] = target
                    }
                }
            }

            // Apply ducking envelope to instrumental buffer
            for (i in 0 until totalSamples) {
                mixBuffer[i] *= duckEnvelope[i]
            }

            // Mix decoded DJ voices cleanly on top + inject Beat Drop punch at cue ends
            for (idx in decodedClips.indices) {
                val voicePcm = decodedClips[idx].second
                val startSample = (actualCueStarts[idx] * SAMPLE_RATE).toInt()
                val copyLen = minOf(voicePcm.size, totalSamples - startSample)
                for (j in 0 until copyLen) {
                    mixBuffer[startSample + j] += voicePcm[j] * 1.15f
                }
                if (mode == MusicCreationMode.DJ_REMIX) {
                    val dropSample = (actualCueEnds[idx] * SAMPLE_RATE).toInt()
                    injectBeatDropImpact(mixBuffer, dropSample)
                }
            }

            // Soft limiter & normalize
            var peak = 0.001f
            for (sample in mixBuffer) {
                val a = abs(sample)
                if (a > peak) peak = a
            }
            val normScale = if (peak > 0.95f) 0.92f / peak else 1.0f
            for (i in 0 until totalSamples) {
                mixBuffer[i] = tanh((mixBuffer[i] * normScale * 1.08f).toDouble()).toFloat()
            }

            val outFile = File(musicOutputDirectory(context), "synvorix_${trackId}.wav")
            withContext(Dispatchers.IO) {
                writeWavFile(outFile, mixBuffer, SAMPLE_RATE)
            }

            Result.success(
                MixedTrackOutput(
                    wavFile = outFile,
                    durationSec = TRACK_DURATION_SEC,
                    cueStartTimesSec = actualCueStarts,
                    cueEndTimesSec = actualCueEnds
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Audio synthesis/mix failed", e)
            Result.failure(e)
        }
    }

    private fun synthesizeInstrumentalBed(
        buffer: FloatArray,
        category: MusicCategory,
        mode: MusicCreationMode,
        bpm: Int
    ) {
        val totalSamples = buffer.size
        val stepSec = 60.0 / bpm / 4.0 // 16th-note step
        val stepSamples = (stepSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val totalSteps = totalSamples / stepSamples

        val rootMidi = when (category) {
            MusicCategory.LOVE -> 57 // A3
            MusicCategory.SAD -> 52 // E3
            MusicCategory.PARTY -> 53 // F3
            MusicCategory.BHAKTI -> 50 // D3
            MusicCategory.WEDDING -> 55 // G3
            MusicCategory.COMEDY -> 60 // C4
            MusicCategory.MOTIVATIONAL -> 55 // G3
        }

        val scaleIntervals = if (category.isMinorScale) {
            intArrayOf(0, 2, 3, 5, 7, 8, 10, 12)
        } else {
            intArrayOf(0, 2, 4, 5, 7, 9, 11, 12)
        }

        val chordRoots = if (category.isMinorScale) {
            intArrayOf(0, 5, 3, 7) // i - iv - III - v
        } else {
            intArrayOf(0, 7, 9, 5) // I - V - vi - IV
        }

        val melodyPattern = when (category) {
            MusicCategory.LOVE -> intArrayOf(0, 2, 4, 7, 4, 2, 5, 4)
            MusicCategory.SAD -> intArrayOf(4, 3, 2, 0, 2, 1, 0, -1)
            MusicCategory.PARTY -> intArrayOf(0, 7, 4, 7, 2, 7, 5, 7)
            MusicCategory.BHAKTI -> intArrayOf(0, 2, 4, 4, 5, 4, 2, 0)
            MusicCategory.WEDDING -> intArrayOf(0, 4, 5, 7, 7, 5, 4, 2)
            MusicCategory.COMEDY -> intArrayOf(0, 4, 7, 4, 9, 7, 5, 2)
            MusicCategory.MOTIVATIONAL -> intArrayOf(0, 4, 7, 12, 7, 4, 5, 7)
        }

        val rng = Random(category.ordinal * 97 + mode.ordinal * 31)
        val isRemix = mode == MusicCreationMode.DJ_REMIX

        for (step in 0 until totalSteps) {
            val stepStart = step * stepSamples
            val barStep = step % 16
            val barIdx = (step / 16) % 4
            val chordOffset = chordRoots[barIdx]

            // Kick drum pattern
            val playKick = when {
                isRemix -> barStep % 4 == 0
                category == MusicCategory.PARTY || category == MusicCategory.MOTIVATIONAL -> barStep % 4 == 0
                category == MusicCategory.WEDDING -> barStep == 0 || barStep == 3 || barStep == 6 || barStep == 8 || barStep == 12
                category == MusicCategory.COMEDY -> barStep == 0 || barStep == 6 || barStep == 8 || barStep == 14
                category == MusicCategory.LOVE || category == MusicCategory.BHAKTI -> barStep == 0 || barStep == 8
                else -> barStep == 0 || barStep == 10
            }
            if (playKick) {
                addKick(buffer, stepStart, punch = if (isRemix) 0.72f else 0.48f)
            }

            // Snare / Clap
            val playSnare = when {
                isRemix -> barStep == 4 || barStep == 12
                category == MusicCategory.SAD -> barStep == 8
                else -> barStep == 4 || barStep == 12
            }
            if (playSnare) {
                addSnare(buffer, stepStart, rng, gain = if (isRemix) 0.42f else 0.25f)
            }

            // Snare buildup right before Beat Drop around 13s-15s in DJ Remix mode
            val timeSec = stepStart.toDouble() / SAMPLE_RATE
            if (isRemix && timeSec in 12.2..13.5) {
                addSnare(buffer, stepStart, rng, gain = 0.28f)
            }

            // Hi-hat on off-beats
            if (isRemix && (barStep % 2 == 1)) {
                addHiHat(buffer, stepStart, rng, gain = 0.16f)
            } else if (!isRemix && barStep % 4 == 2) {
                addHiHat(buffer, stepStart, rng, gain = 0.09f)
            }

            // Bassline
            if (barStep % 2 == 0) {
                val bassMidi = rootMidi - 12 + chordOffset
                val bassFreq = midiToFreq(bassMidi)
                val bassGain = if (isRemix) 0.36f else 0.24f
                addBassNote(buffer, stepStart, stepSamples * 2, bassFreq, bassGain, gritty = isRemix)
            }

            // Chords on bar start
            if (barStep == 0) {
                val padGain = if (category == MusicCategory.SAD || category == MusicCategory.LOVE || category == MusicCategory.BHAKTI) 0.13f else 0.09f
                val third = if (category.isMinorScale) 3 else 4
                addPadChord(
                    buffer = buffer,
                    start = stepStart,
                    length = (stepSamples * 15).coerceAtMost(totalSamples - stepStart),
                    freqs = doubleArrayOf(
                        midiToFreq(rootMidi + chordOffset),
                        midiToFreq(rootMidi + chordOffset + third),
                        midiToFreq(rootMidi + chordOffset + 7)
                    ),
                    gain = padGain
                )
            }

            // Lead melody
            if (barStep % 2 == 0) {
                val deg = melodyPattern[(step / 2) % melodyPattern.size]
                val interval = if (deg >= 0) {
                    scaleIntervals[deg % scaleIntervals.size] + 12 * (deg / scaleIntervals.size)
                } else {
                    -2
                }
                val leadMidi = rootMidi + 12 + chordOffset + interval
                addLeadPluck(
                    buffer = buffer,
                    start = stepStart,
                    length = (stepSamples * 2).coerceAtMost(totalSamples - stepStart),
                    freq = midiToFreq(leadMidi),
                    gain = if (category == MusicCategory.BHAKTI) 0.14f else 0.18f,
                    bright = (isRemix || category == MusicCategory.WEDDING || category == MusicCategory.COMEDY)
                )
            }
        }
    }

    private fun injectBeatDropImpact(buffer: FloatArray, startSample: Int) {
        if (startSample < 0 || startSample >= buffer.size) return
        addKick(buffer, startSample, punch = 0.90f)
        val crashLen = minOf((SAMPLE_RATE * 1.2).toInt(), buffer.size - startSample)
        val rng = Random(startSample)
        for (i in 0 until crashLen) {
            val env = exp(-4.5 * i / SAMPLE_RATE).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f) * 0.24f * env
            val sub = sin(2.0 * PI * 48.0 * i / SAMPLE_RATE).toFloat() * 0.35f * env
            buffer[startSample + i] += noise + sub
        }
    }

    private fun addKick(buffer: FloatArray, start: Int, punch: Float) {
        val len = minOf((SAMPLE_RATE * 0.24).toInt(), buffer.size - start)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 46.0 + 135.0 * exp(-28.0 * t)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-14.0 * t).toFloat()
            buffer[start + i] += sin(phase).toFloat() * punch * env
        }
    }

    private fun addSnare(buffer: FloatArray, start: Int, rng: Random, gain: Float) {
        val len = minOf((SAMPLE_RATE * 0.16).toInt(), buffer.size - start)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-22.0 * t).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f) * 0.7f
            val tone = sin(2.0 * PI * 185.0 * t).toFloat() * 0.45f * exp(-35.0 * t).toFloat()
            buffer[start + i] += (noise + tone) * env * gain
        }
    }

    private fun addHiHat(buffer: FloatArray, start: Int, rng: Random, gain: Float) {
        val len = minOf((SAMPLE_RATE * 0.05).toInt(), buffer.size - start)
        var prev = 0f
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-60.0 * t).toFloat()
            val white = rng.nextFloat() * 2f - 1f
            val hp = white - prev
            prev = white
            buffer[start + i] += hp * env * gain * 0.55f
        }
    }

    private fun addBassNote(
        buffer: FloatArray,
        start: Int,
        duration: Int,
        freq: Double,
        gain: Float,
        gritty: Boolean
    ) {
        val len = minOf(duration, buffer.size - start)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (minOf(1f, i / 120f)) * exp(-5.0 * t).toFloat()
            val fund = sin(2.0 * PI * freq * t)
            val harm = if (gritty) 0.35 * sin(4.0 * PI * freq * t) else 0.12 * sin(4.0 * PI * freq * t)
            buffer[start + i] += (fund + harm).toFloat() * env * gain
        }
    }

    private fun addPadChord(
        buffer: FloatArray,
        start: Int,
        length: Int,
        freqs: DoubleArray,
        gain: Float
    ) {
        val len = minOf(length, buffer.size - start)
        val attack = (SAMPLE_RATE * 0.12).toInt().coerceAtLeast(1)
        val release = (SAMPLE_RATE * 0.18).toInt().coerceAtLeast(1)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = when {
                i < attack -> i.toFloat() / attack
                i > len - release -> ((len - i).coerceAtLeast(0)).toFloat() / release
                else -> 1f
            }
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) * 0.34
            }
            buffer[start + i] += sum.toFloat() * env * gain
        }
    }

    private fun addLeadPluck(
        buffer: FloatArray,
        start: Int,
        length: Int,
        freq: Double,
        gain: Float,
        bright: Boolean
    ) {
        val len = minOf(length, buffer.size - start)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = minOf(1f, i / 90f) * exp(-7.5 * t).toFloat()
            var wave = sin(2.0 * PI * freq * t)
            if (bright) {
                wave += 0.35 * sin(2.0 * PI * freq * 2.0 * t) + 0.15 * sin(2.0 * PI * freq * 3.0 * t)
            } else {
                wave += 0.2 * sin(2.0 * PI * freq * 2.0 * t)
            }
            buffer[start + i] += wave.toFloat() * env * gain
        }
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun decodeAudioFileToMono44100(file: File): FloatArray? {
        if (!file.exists() || file.length() <= 44L) return null
        return if (file.extension.equals("wav", ignoreCase = true)) {
            decodeWavToMono44100(file)
        } else {
            decodeViaMediaCodecToMono44100(file)
        }
    }

    private fun decodeWavToMono44100(file: File): FloatArray? {
        return try {
            val bytes = file.readBytes()
            if (bytes.size < 44) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = bb.getShort(22).toInt().coerceIn(1, 2)
            val srcRate = bb.getInt(24).coerceIn(8000, 96000)
            val bitsPerSample = bb.getShort(34).toInt()
            // Find 'data' chunk
            var offset = 12
            var dataStart = 44
            var dataSize = bytes.size - 44
            while (offset + 8 < bytes.size) {
                val id = String(bytes, offset, 4, Charsets.US_ASCII)
                val size = bb.getInt(offset + 4)
                if (id == "data") {
                    dataStart = offset + 8
                    dataSize = minOf(size, bytes.size - dataStart)
                    break
                }
                offset += 8 + size.coerceAtLeast(0)
            }
            if (bitsPerSample != 16 || dataSize <= 0) return null
            val totalFrames = dataSize / (2 * channels)
            val monoSrc = FloatArray(totalFrames)
            var p = dataStart
            for (f in 0 until totalFrames) {
                var sum = 0f
                for (c in 0 until channels) {
                    val sample = bb.getShort(p).toFloat() / 32768f
                    sum += sample
                    p += 2
                }
                monoSrc[f] = sum / channels
            }
            resampleLinear(monoSrc, srcRate, SAMPLE_RATE)
        } catch (e: Exception) {
            Log.w(TAG, "WAV decode failed: ${e.message}")
            null
        }
    }

    private fun decodeViaMediaCodecToMono44100(file: File): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null
            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            var srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val outShorts = ArrayList<Short>(SAMPLE_RATE * 4)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val arr = ShortArray(shortBuf.remaining())
                            shortBuf.get(arr)
                            for (s in arr) outShorts.add(s)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }

            val ch = channels.coerceIn(1, 2)
            val frameCount = outShorts.size / ch
            if (frameCount <= 0) return null
            val mono = FloatArray(frameCount)
            for (f in 0 until frameCount) {
                var sum = 0f
                for (c in 0 until ch) {
                    sum += outShorts[f * ch + c].toFloat() / 32768f
                }
                mono[f] = sum / ch
            }
            resampleLinear(mono, srcRate, SAMPLE_RATE)
        } catch (e: Exception) {
            Log.w(TAG, "MediaCodec decode failed: ${e.message}")
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun resampleLinear(src: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (srcRate == dstRate || src.isEmpty()) return src
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (src.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, src.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, src.lastIndex)
            val frac = (pos - idx0).toFloat()
            out[i] = src[idx0] * (1f - frac) + src[idx1] * frac
        }
        return out
    }

    private fun writeWavFile(file: File, pcm: FloatArray, sampleRate: Int) {
        val numSamples = pcm.size
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        BufferedOutputStream(FileOutputStream(file), 32768).use { out ->
            out.write(header)
            val chunkBytes = ByteArray(8192)
            var idx = 0
            while (idx < numSamples) {
                var b = 0
                while (idx < numSamples && b + 1 < chunkBytes.size) {
                    val clamped = (pcm[idx] * 32767f).toInt().coerceIn(-32768, 32767)
                    chunkBytes[b++] = (clamped and 0xFF).toByte()
                    chunkBytes[b++] = ((clamped shr 8) and 0xFF).toByte()
                    idx++
                }
                out.write(chunkBytes, 0, b)
            }
            out.flush()
        }
    }
}
