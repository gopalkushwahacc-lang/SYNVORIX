package com.aistudio.synvorix.kxmpzq.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicLanguage
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

object MusicVideoMuxer {
    private const val TAG = "MusicVideoMuxer"
    private const val SAMPLE_RATE = 44100
    private const val VIDEO_FPS = 6
    private const val VIDEO_BITRATE = 1_800_000
    private const val AUDIO_BITRATE = 128_000

    fun videoOutputDirectory(context: Context): File =
        File(context.filesDir, "synvorix_videos").apply { mkdirs() }

    fun thumbnailOutputDirectory(context: Context): File =
        File(context.filesDir, "synvorix_thumbs").apply { mkdirs() }

    fun saveThumbnailBitmap(
        context: Context,
        trackId: String,
        sourceBitmap: Bitmap
    ): File {
        val scaled = Bitmap.createScaledBitmap(sourceBitmap, 1280, 720, true)
        val outFile = File(thumbnailOutputDirectory(context), "${trackId}_thumb.jpg")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        if (scaled !== sourceBitmap) scaled.recycle()
        return outFile
    }

    fun buildStudioCoverBitmap(
        title: String,
        category: MusicCategory,
        language: MusicLanguage,
        mode: MusicCreationMode,
        bpm: Int,
        context: Context? = null
    ): Bitmap {
        val w = 1280
        val h = 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val photoRes = when (category) {
            MusicCategory.LOVE, MusicCategory.WEDDING, MusicCategory.SAD ->
                com.aistudio.synvorix.kxmpzq.R.drawable.img_studio_red_saree_muse
            MusicCategory.PARTY, MusicCategory.COMEDY ->
                com.aistudio.synvorix.kxmpzq.R.drawable.img_studio_pink_garden_portraits
            MusicCategory.BHAKTI, MusicCategory.MOTIVATIONAL ->
                com.aistudio.synvorix.kxmpzq.R.drawable.img_studio_crimson_flora_portrait
        }

        val photoDrawn = if (context != null) {
            runCatching {
                val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
                val raw = android.graphics.BitmapFactory.decodeResource(context.resources, photoRes, opts)
                if (raw != null) {
                    val scaled = Bitmap.createScaledBitmap(raw, w, h, true)
                    canvas.drawBitmap(scaled, 0f, 0f, null)
                    if (scaled !== raw) scaled.recycle()
                    raw.recycle()
                    true
                } else false
            }.getOrDefault(false)
        } else false

        val (c1, c2, accent) = when (category) {
            MusicCategory.LOVE -> Triple(Color.rgb(66, 8, 38), Color.rgb(168, 22, 82), Color.rgb(255, 110, 175))
            MusicCategory.SAD -> Triple(Color.rgb(14, 24, 52), Color.rgb(32, 68, 112), Color.rgb(120, 210, 255))
            MusicCategory.PARTY -> Triple(Color.rgb(58, 6, 48), Color.rgb(8, 68, 38), Color.rgb(0, 230, 118))
            MusicCategory.BHAKTI -> Triple(Color.rgb(68, 18, 10), Color.rgb(156, 52, 18), Color.rgb(255, 208, 70))
            MusicCategory.WEDDING -> Triple(Color.rgb(74, 8, 32), Color.rgb(172, 22, 58), Color.rgb(255, 195, 105))
            MusicCategory.COMEDY -> Triple(Color.rgb(8, 56, 32), Color.rgb(18, 112, 68), Color.rgb(110, 255, 170))
            MusicCategory.MOTIVATIONAL -> Triple(Color.rgb(22, 46, 34), Color.rgb(116, 18, 54), Color.rgb(255, 180, 60))
        }

        if (!photoDrawn) {
            val bgPaint = Paint().apply {
                shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                alpha = 52
            }
            canvas.drawCircle(w * 0.82f, h * 0.25f, 220f, glowPaint)
            canvas.drawCircle(w * 0.18f, h * 0.78f, 180f, glowPaint)
        } else {
            // Subtle bottom gradient scrim so track title stays legible over natural photography
            val bottomScrim = Paint().apply {
                shader = LinearGradient(
                    0f, h * 0.48f, 0f, h.toFloat(),
                    Color.TRANSPARENT, Color.argb(205, 16, 6, 14), Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, h * 0.45f, w.toFloat(), h.toFloat(), bottomScrim)
        }

        // Top line banner: www.prayag.com
        val topBarPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                Color.argb(195, 62, 8, 34),
                Color.argb(195, 8, 52, 28),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), 66f, topBarPaint)
        val topDomainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
        }
        canvas.drawText("www.prayag.com", w / 2f, 44f, topDomainPaint)

        // Colorful floral border frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 6f
            alpha = 200
        }
        canvas.drawRoundRect(RectF(20f, 20f, w - 20f, h - 20f), 26f, 26f, borderPaint)

        // Badge pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            alpha = 235
        }
        canvas.drawRoundRect(RectF(64f, 92f, 540f, 148f), 28f, 28f, pillPaint)

        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${mode.label.uppercase()} • ${language.displayName.uppercase()}", 90f, 129f, pillTextPaint)

        // Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(12f, 2f, 4f, Color.BLACK)
        }
        val safeTitle = title.trim().ifBlank { "${category.displayName} Original" }.take(34)
        canvas.drawText(safeTitle, 64f, h - 154f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 240, 250, 245)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            setShadowLayer(8f, 1f, 2f, Color.BLACK)
        }
        canvas.drawText("${category.displayName} (${category.subLabel}) • $bpm BPM", 64f, h - 102f, subPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("www.prayag.com • 100% ROYALTY-FREE ORIGINAL", 64f, h - 54f, footerPaint)
        return bmp
    }

    fun saveSeoThumbnailBitmap(
        context: Context,
        reportId: String,
        sourceBitmap: Bitmap
    ): File {
        val scaled = Bitmap.createScaledBitmap(sourceBitmap, 1280, 720, true)
        val outFile = File(thumbnailOutputDirectory(context), "${reportId}_seo_thumb.jpg")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 94, fos)
        }
        if (scaled !== sourceBitmap) scaled.recycle()
        return outFile
    }

    fun buildHighCtrFallbackBackground(niche: SeoMusicNiche): Bitmap {
        val w = 1280
        val h = 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val (c1, c2, burst) = when (niche) {
            SeoMusicNiche.LOVE -> Triple(Color.rgb(92, 8, 56), Color.rgb(220, 28, 102), Color.rgb(255, 195, 113))
            SeoMusicNiche.SAD -> Triple(Color.rgb(12, 22, 54), Color.rgb(34, 78, 148), Color.rgb(0, 220, 255))
            SeoMusicNiche.DJ -> Triple(Color.rgb(32, 6, 68), Color.rgb(162, 16, 178), Color.rgb(255, 230, 0))
            SeoMusicNiche.BHAKTI -> Triple(Color.rgb(112, 34, 4), Color.rgb(226, 108, 12), Color.rgb(255, 235, 90))
            SeoMusicNiche.PUNJABI -> Triple(Color.rgb(22, 14, 46), Color.rgb(196, 36, 56), Color.rgb(255, 214, 0))
            SeoMusicNiche.BHOJPURI -> Triple(Color.rgb(88, 10, 88), Color.rgb(255, 58, 92), Color.rgb(0, 255, 180))
        }

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val burstPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = burst
            alpha = 95
        }
        canvas.drawCircle(w * 0.78f, h * 0.44f, 290f, burstPaint)
        burstPaint.alpha = 55
        canvas.drawCircle(w * 0.78f, h * 0.44f, 410f, burstPaint)

        // Graphic equalizer bars on right side
        val eqPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 180
        }
        for (i in 0 until 14) {
            val bx = w * 0.56f + i * 36f
            val bh = 90f + ((i * 53) % 210)
            canvas.drawRoundRect(
                RectF(bx, h * 0.52f - bh / 2f, bx + 20f, h * 0.52f + bh / 2f),
                10f,
                10f,
                eqPaint
            )
        }
        return bmp
    }

    fun renderHighCtrThumbnailBitmap(
        baseBitmap: Bitmap,
        headlineText: String,
        niche: SeoMusicNiche
    ): Bitmap {
        val w = 1280
        val h = 720
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Draw base visual scaled to 16:9
        val scaledBase = Bitmap.createScaledBitmap(baseBitmap, w, h, true)
        canvas.drawBitmap(scaledBase, 0f, 0f, null)
        if (scaledBase !== baseBitmap) scaledBase.recycle()

        // High-contrast dark gradient scrim on left & bottom so text always pops
        val leftScrim = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                w * 0.78f,
                0f,
                Color.argb(215, 8, 8, 16),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), leftScrim)

        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f,
                h * 0.48f,
                0f,
                h.toFloat(),
                Color.TRANSPARENT,
                Color.argb(210, 6, 6, 14),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.45f, w.toFloat(), h.toFloat(), bottomScrim)

        val accentColor = when (niche) {
            SeoMusicNiche.DJ, SeoMusicNiche.PUNJABI -> Color.rgb(255, 232, 0) // Electric Yellow
            SeoMusicNiche.LOVE -> Color.rgb(255, 70, 160)
            SeoMusicNiche.SAD -> Color.rgb(0, 235, 255)
            SeoMusicNiche.BHAKTI -> Color.rgb(255, 195, 25)
            SeoMusicNiche.BHOJPURI -> Color.rgb(0, 255, 175)
        }

        // Bold vibrant neon frame border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }
        canvas.drawRect(7f, 7f, w - 7f, h - 7f, borderPaint)

        // Top-left TRENDING pill
        val badgeText = "TRENDING • ${niche.displayName.uppercase()}"
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 64f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        canvas.drawRoundRect(RectF(48f, 46f, 48f + badgeWidth, 110f), 18f, 18f, badgePaint)
        canvas.drawText(badgeText, 80f, 90f, badgeTextPaint)

        // Top-right www.prayag.com stamp
        val domainText = "www.prayag.com"
        val domainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
        }
        val domainWidth = domainTextPaint.measureText(domainText) + 48f
        val domainBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, 58, 8, 32)
        }
        canvas.drawRoundRect(RectF(w - 48f - domainWidth, 46f, w - 48f, 108f), 18f, 18f, domainBgPaint)
        canvas.drawText(domainText, w - 48f - domainWidth + 24f, 88f, domainTextPaint)

        // Split headline into max 2 ultra-punchy lines for massive legibility
        val words = headlineText.trim()
            .ifBlank { "${niche.displayName.uppercase()} HIT!" }
            .uppercase()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val lines = mutableListOf<String>()
        if (words.size <= 2) {
            lines.add(words.joinToString(" ").take(18))
        } else {
            val mid = (words.size + 1) / 2
            lines.add(words.take(mid).joinToString(" ").take(18))
            lines.add(words.drop(mid).joinToString(" ").take(18))
        }

        val fontSize = if (lines.any { it.length > 12 }) 104f else 124f
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeJoin = Paint.Join.ROUND
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(16f, 4f, 6f, Color.argb(220, 0, 0, 0))
        }

        val startY = if (lines.size == 1) 440f else 365f
        lines.forEachIndexed { idx, line ->
            val y = startY + idx * (fontSize * 1.15f)
            fillPaint.color = if (idx == 0) accentColor else Color.WHITE
            canvas.drawText(line, 48f, y, strokePaint)
            canvas.drawText(line, 48f, y, fillPaint)
        }

        // Bottom-left viral stamp
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 2f, 2f, Color.BLACK)
        }
        canvas.drawText("100% ROYALTY-FREE • FULL HD", 52f, h - 54f, stampPaint)

        return out
    }

    suspend fun renderMusicVideoMp4(
        context: Context,
        outputFileName: String,
        wavFile: File,
        thumbnailBitmap: Bitmap,
        trackTitle: String,
        modeLabel: String,
        languageLabel: String
    ): Result<File> = withContext(Dispatchers.Default) {
        val videoDir = videoOutputDirectory(context)
        val finalMp4 = File(videoDir, outputFileName)
        val tempVideo = File(context.cacheDir, "tmp_v_${System.currentTimeMillis()}.mp4")
        val tempAudio = File(context.cacheDir, "tmp_a_${System.currentTimeMillis()}.m4a")

        try {
            if (!wavFile.exists() || wavFile.length() <= 44L) {
                return@withContext Result.failure(IllegalStateException("WAV audio file missing or empty."))
            }

            val pcmBytes = readWavPcmBytes(wavFile)
            val totalSamples = pcmBytes.size / 2
            val durationSec = (totalSamples.toDouble() / SAMPLE_RATE).coerceAtLeast(1.0)
            val durationUs = (durationSec * 1_000_000L).toLong()

            // Compute per-frame RMS levels for audio-reactive equalizer overlay
            val totalFrames = (durationSec * VIDEO_FPS).toInt().coerceAtLeast(VIDEO_FPS)
            val frameEnergies = computeFrameEnergies(pcmBytes, totalFrames)

            val encodedVideoOk = runCatching {
                encodeSurfaceVideo(
                    outputFile = tempVideo,
                    width = 1280,
                    height = 720,
                    thumbnailBitmap = thumbnailBitmap,
                    frameEnergies = frameEnergies,
                    trackTitle = trackTitle,
                    modeLabel = modeLabel,
                    languageLabel = languageLabel
                )
            }.isSuccess

            if (!encodedVideoOk) {
                // Retry at 640x360 if device software encoder limits 720p surface
                encodeSurfaceVideo(
                    outputFile = tempVideo,
                    width = 640,
                    height = 360,
                    thumbnailBitmap = thumbnailBitmap,
                    frameEnergies = frameEnergies,
                    trackTitle = trackTitle,
                    modeLabel = modeLabel,
                    languageLabel = languageLabel
                )
            }

            encodePcmToAacM4a(
                pcmBytes = pcmBytes,
                outputFile = tempAudio,
                totalDurationUs = durationUs
            )

            muxVideoAndAudio(
                videoFile = tempVideo,
                audioFile = tempAudio,
                outputMp4 = finalMp4
            )

            if (!finalMp4.exists() || finalMp4.length() <= 0L) {
                return@withContext Result.failure(IllegalStateException("MP4 muxing produced empty file."))
            }
            Result.success(finalMp4)
        } catch (e: Exception) {
            Log.e(TAG, "MP4 render failed", e)
            runCatching { if (finalMp4.exists()) finalMp4.delete() }
            Result.failure(e)
        } finally {
            runCatching { if (tempVideo.exists()) tempVideo.delete() }
            runCatching { if (tempAudio.exists()) tempAudio.delete() }
        }
    }

    private fun readWavPcmBytes(wavFile: File): ByteArray {
        FileInputStream(wavFile).use { fis ->
            val all = fis.readBytes()
            if (all.size <= 44) return ByteArray(0)
            // Skip standard 44-byte RIFF header
            return all.copyOfRange(44, all.size)
        }
    }

    private fun computeFrameEnergies(pcmBytes: ByteArray, frameCount: Int): FloatArray {
        val energies = FloatArray(frameCount)
        val totalShorts = pcmBytes.size / 2
        if (totalShorts == 0 || frameCount == 0) return energies
        val samplesPerFrame = (totalShorts / frameCount).coerceAtLeast(1)
        val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)

        for (f in 0 until frameCount) {
            val startIdx = f * samplesPerFrame
            val endIdx = ((f + 1) * samplesPerFrame).coerceAtMost(totalShorts)
            var sumSq = 0.0
            var count = 0
            // Sample every 8th PCM sample for fast RMS
            var i = startIdx
            while (i < endIdx) {
                val s = bb.getShort(i * 2).toDouble() / 32768.0
                sumSq += s * s
                count++
                i += 8
            }
            val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
            energies[f] = (rms * 2.8f).coerceIn(0.08f, 1.0f)
        }
        return energies
    }

    private fun encodeSurfaceVideo(
        outputFile: File,
        width: Int,
        height: Int,
        thumbnailBitmap: Bitmap,
        frameEnergies: FloatArray,
        trackTitle: String,
        modeLabel: String,
        languageLabel: String
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var surface: android.view.Surface? = null
        val scaledThumb = Bitmap.createScaledBitmap(thumbnailBitmap, width, height, true)

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            surface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 255, 61, 139)
            }
            val topBarPaint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    width.toFloat(),
                    0f,
                    Color.argb(195, 58, 8, 32),
                    Color.argb(195, 8, 48, 26),
                    Shader.TileMode.CLAMP
                )
            }
            val topLineAccentPaint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    width.toFloat(),
                    0f,
                    Color.rgb(255, 61, 139),
                    Color.rgb(0, 230, 118),
                    Shader.TileMode.CLAMP
                )
                strokeWidth = (height * 0.005f).coerceAtLeast(2f)
            }
            val topDomainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = height * 0.042f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
            }
            val overlayBgPaint = Paint().apply {
                color = Color.argb(155, 16, 6, 14)
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = height * 0.048f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(105, 240, 174)
                textSize = height * 0.030f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val destRect = Rect(0, 0, width, height)
            val safeTitle = trackTitle.take(36)
            val subText = "$modeLabel • $languageLabel • www.prayag.com"
            val topBarHeight = height * 0.088f

            for (frameIdx in frameEnergies.indices) {
                val energy = frameEnergies[frameIdx]
                val canvas = surface.lockCanvas(null)
                try {
                    canvas.drawBitmap(scaledThumb, null, destRect, null)

                    // Top line header strip on every video frame: www.prayag.com
                    canvas.drawRect(0f, 0f, width.toFloat(), topBarHeight, topBarPaint)
                    canvas.drawLine(0f, topBarHeight, width.toFloat(), topBarHeight, topLineAccentPaint)
                    canvas.drawText("www.prayag.com", width * 0.5f, height * 0.060f, topDomainPaint)

                    val footerTop = height * 0.78f
                    canvas.drawRect(0f, footerTop, width.toFloat(), height.toFloat(), overlayBgPaint)
                    canvas.drawText(safeTitle, width * 0.04f, footerTop + height * 0.075f, titlePaint)
                    canvas.drawText(subText, width * 0.04f, footerTop + height * 0.13f, subPaint)

                    // Draw 18 colorful audio-reactive equalizer bars on the right side
                    val barAreaStart = width * 0.62f
                    val barStep = (width * 0.34f) / 18f
                    val baseLineY = height * 0.94f
                    val maxBarH = height * 0.13f
                    for (b in 0 until 18) {
                        val phase = ((frameIdx + b * 2) % 9) / 9f
                        val hFactor = (energy * (0.45f + 0.55f * phase)).coerceIn(0.12f, 1.0f)
                        val bx = barAreaStart + b * barStep
                        barPaint.color = when (b % 3) {
                            0 -> Color.argb(225, 255, 61, 139)  // Pink
                            1 -> Color.argb(225, 0, 230, 118)   // Emerald Green
                            else -> Color.argb(225, 255, 215, 0) // Gold
                        }
                        canvas.drawRoundRect(
                            RectF(bx, baseLineY - maxBarH * hFactor, bx + barStep * 0.65f, baseLineY),
                            4f,
                            4f,
                            barPaint
                        )
                    }
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }

                drainCodec(
                    encoder = encoder,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    endOfStream = false,
                    getTrackIndex = { trackIndex },
                    setTrackIndex = { idx ->
                        trackIndex = idx
                        muxerStarted = true
                    },
                    isMuxerStarted = { muxerStarted }
                )
            }

            encoder.signalEndOfInputStream()
            drainCodec(
                encoder = encoder,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = true,
                getTrackIndex = { trackIndex },
                setTrackIndex = { idx ->
                    trackIndex = idx
                    muxerStarted = true
                },
                isMuxerStarted = { muxerStarted }
            )
        } finally {
            if (scaledThumb !== thumbnailBitmap) scaledThumb.recycle()
            runCatching { surface?.release() }
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun encodePcmToAacM4a(
        pcmBytes: ByteArray,
        outputFile: File,
        totalDurationUs: Long
    ) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BITRATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()
            var offset = 0
            var inputDone = false

            while (true) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            if (offset >= pcmBytes.size) {
                                encoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    totalDurationUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val chunk = minOf(inBuf.remaining(), pcmBytes.size - offset)
                                inBuf.put(pcmBytes, offset, chunk)
                                val ptsUs = ((offset / 2).toLong() * 1_000_000L) / SAMPLE_RATE
                                encoder.queueInputBuffer(inIdx, 0, chunk, ptsUs, 0)
                                offset += chunk
                            }
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (inputDone) break
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun drainCodec(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        getTrackIndex: () -> Int,
        setTrackIndex: (Int) -> Unit,
        isMuxerStarted: () -> Boolean
    ) {
        val timeoutUs = if (endOfStream) 10_000L else 0L
        while (true) {
            val outIdx = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!isMuxerStarted()) {
                        val idx = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        setTrackIndex(idx)
                    }
                }
                outIdx >= 0 -> {
                    val outBuf = encoder.getOutputBuffer(outIdx)
                    if (outBuf != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && isMuxerStarted()) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(getTrackIndex(), outBuf, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun muxVideoAndAudio(
        videoFile: File,
        audioFile: File,
        outputMp4: File
    ) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            var videoTrackSrc = -1
            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    videoTrackSrc = i
                    videoExtractor.selectTrack(i)
                    break
                }
            }

            var audioTrackSrc = -1
            for (i in 0 until audioExtractor.trackCount) {
                val fmt = audioExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                    audioTrackSrc = i
                    audioExtractor.selectTrack(i)
                    break
                }
            }

            if (videoTrackSrc < 0 || audioTrackSrc < 0) {
                throw IllegalStateException("Missing encoded video or audio track for MP4 muxing.")
            }

            muxer = MediaMuxer(outputMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstVideoTrack = muxer.addTrack(videoExtractor.getTrackFormat(videoTrackSrc))
            val dstAudioTrack = muxer.addTrack(audioExtractor.getTrackFormat(audioTrackSrc))
            muxer.start()

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                val sampleSize = videoExtractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = videoExtractor.sampleTime
                info.flags = mapExtractorFlagsToBufferFlags(videoExtractor.sampleFlags)
                muxer.writeSampleData(dstVideoTrack, buffer, info)
                videoExtractor.advance()
            }

            while (true) {
                val sampleSize = audioExtractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = audioExtractor.sampleTime
                info.flags = mapExtractorFlagsToBufferFlags(audioExtractor.sampleFlags)
                muxer.writeSampleData(dstAudioTrack, buffer, info)
                audioExtractor.advance()
            }
        } finally {
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun mapExtractorFlagsToBufferFlags(sampleFlags: Int): Int {
        var flags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            flags = flags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
            flags = flags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return flags
    }
}
