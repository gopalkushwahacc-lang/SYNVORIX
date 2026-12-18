package com.aistudio.synvorix.kxmpzq.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ExtractedMediaPayload(
    val displayName: String,
    val isVideo: Boolean,
    val durationSec: Long,
    val resolution: String,
    val jpegFrames: List<ByteArray>,
    val previewBitmap: Bitmap?
)

object MediaVisionExtractor {

    suspend fun extractFromUri(context: Context, uri: Uri): Result<ExtractedMediaPayload> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri).orEmpty().lowercase()
                val name = resolveDisplayName(context, uri)
                val isVideo = mime.startsWith("video") ||
                    name.endsWith(".mp4", true) ||
                    name.endsWith(".mov", true) ||
                    name.endsWith(".mkv", true) ||
                    name.endsWith(".webm", true)

                if (isVideo) {
                    extractVideoFrames(context, uri, name)
                } else {
                    extractSingleImage(context, uri, name)
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Could not read media: ${e.localizedMessage}"))
            }
        }

    private fun extractSingleImage(
        context: Context,
        uri: Uri,
        name: String
    ): Result<ExtractedMediaPayload> {
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return Result.failure(IllegalStateException("Unable to decode selected image."))

        val scaled = scaleBitmap(decoded, maxSide = 1024)
        val jpeg = compressJpeg(scaled, quality = 85)
        return Result.success(
            ExtractedMediaPayload(
                displayName = name,
                isVideo = false,
                durationSec = 0L,
                resolution = "${decoded.width}x${decoded.height}",
                jpegFrames = listOf(jpeg),
                previewBitmap = scaled
            )
        )
    }

    private fun extractVideoFrames(
        context: Context,
        uri: Uri,
        name: String
    ): Result<ExtractedMediaPayload> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).orEmpty()
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).orEmpty()
            val res = if (w.isNotBlank() && h.isNotBlank()) "${w}x${h}" else "Video"

            val fractions = if (durationMs > 1000L) {
                listOf(0.08, 0.35, 0.62, 0.88)
            } else {
                listOf(0.0)
            }

            val frames = mutableListOf<ByteArray>()
            var preview: Bitmap? = null
            for (frac in fractions) {
                val timeUs = ((durationMs * frac).toLong() * 1000L).coerceAtLeast(0L)
                val bmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(timeUs)
                if (bmp != null) {
                    val scaled = scaleBitmap(bmp, maxSide = 768)
                    if (preview == null) preview = scaled
                    frames.add(compressJpeg(scaled, quality = 80))
                }
            }

            if (frames.isEmpty()) {
                return Result.failure(IllegalStateException("Could not extract frames from this video."))
            }

            Result.success(
                ExtractedMediaPayload(
                    displayName = name,
                    isVideo = true,
                    durationSec = (durationMs / 1000L).coerceAtLeast(1L),
                    resolution = res,
                    jpegFrames = frames,
                    previewBitmap = preview
                )
            )
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                } ?: uri.lastPathSegment ?: "selected_media"
        } catch (_: Exception) {
            uri.lastPathSegment ?: "selected_media"
        }
    }

    private fun scaleBitmap(source: Bitmap, maxSide: Int): Bitmap {
        val maxCur = maxOf(source.width, source.height)
        if (maxCur <= maxSide) return source
        val ratio = maxSide.toFloat() / maxCur.toFloat()
        val targetW = (source.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    fun exportDirectory(context: Context): File {
        return File(context.cacheDir, "synvorix_exports").apply { mkdirs() }
    }

    suspend fun saveThumbnailAndShare(context: Context, bitmap: Bitmap, title: String): Result<Unit> {
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(exportDirectory(context), "synvorix_thumb_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                file
            }
        }
        return fileResult.fold(
            onSuccess = { file -> shareFile(context, file, "image/png", "Share AI Thumbnail: $title") },
            onFailure = { err -> Result.failure(err) }
        )
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Result<Unit> {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
