package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

/**
 * Fast, zero-permission student photo processor & in-memory ImageBitmap LRU cache.
 * Supports both Gallery (Photo Picker) and Camera capture (FileProvider / TakePicturePreview),
 * corrects EXIF camera rotation, crops square 160x160 JPEG thumbnails (< 42,000 base64 chars),
 * and caches decoded ImageBitmaps in memory for smooth 60fps scrolling.
 */
object PhotoUtils {
    private const val MAX_BASE64_CHARS = 42_000
    private const val TARGET_SIZE_PX = 160

    private val bitmapCache = LruCache<String, ImageBitmap>(120)

    fun clearCache() {
        bitmapCache.evictAll()
    }

    fun createTempCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        // Clean stale temporary captures so cache never grows
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 10 * 60 * 1000L) {
                old.delete()
            }
        }
        val file = File(dir, "student_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun encodeUriToThumbnailBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver

                val orientation = runCatching {
                    resolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                // 1. Decode bounds only to compute safe inSampleSize
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val rawW = boundsOpts.outWidth
                val rawH = boundsOpts.outHeight
                if (rawW <= 0 || rawH <= 0) return@runCatching null

                var sampleSize = 1
                while (rawW / (sampleSize * 2) >= TARGET_SIZE_PX * 2 &&
                    rawH / (sampleSize * 2) >= TARGET_SIZE_PX * 2
                ) {
                    sampleSize *= 2
                }

                // 2. Decode downsampled bitmap
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val oriented = applyExifOrientation(decoded, orientation)
                if (oriented !== decoded) decoded.recycle()

                compressSquareThumbnail(oriented, recycleSource = true)
            }.getOrNull()
        }

    suspend fun encodeBitmapToThumbnailBase64(bitmap: Bitmap): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                compressSquareThumbnail(bitmap, recycleSource = false)
            }.getOrNull()
        }

    private fun compressSquareThumbnail(source: Bitmap, recycleSource: Boolean): String? {
        val side = min(source.width, source.height)
        if (side <= 0) {
            if (recycleSource) source.recycle()
            return null
        }
        val xOff = (source.width - side) / 2
        val yOff = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, xOff, yOff, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
        if (cropped !== source) cropped.recycle()
        if (recycleSource && scaled !== source) source.recycle()

        var quality = 82
        var encoded: String? = null
        val out = ByteArrayOutputStream()
        while (quality >= 40) {
            out.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= MAX_BASE64_CHARS) {
                encoded = b64
                break
            }
            quality -= 12
        }
        scaled.recycle()
        return encoded
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val pure = base64.substringAfter(",", base64).trim()
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private val PDF_AVATAR_COLORS = intArrayOf(
        android.graphics.Color.parseColor("#4F46E5"),
        android.graphics.Color.parseColor("#0D9488"),
        android.graphics.Color.parseColor("#D97706"),
        android.graphics.Color.parseColor("#DB2777"),
        android.graphics.Color.parseColor("#2563EB"),
        android.graphics.Color.parseColor("#7C3AED"),
        android.graphics.Color.parseColor("#059669"),
        android.graphics.Color.parseColor("#EA580C")
    )

    /**
     * Draws a crisp circular student portrait (center-cropped from [student.photoThumb]) onto a PDF
     * Canvas, or a clean color-coded initials circle if no photo has been uploaded yet.
     * Pass an optional [decodedCache] across a multi-page PDF to decode each photo once and recycle
     * cached bitmaps cleanly in a finally block.
     */
    fun drawStudentAvatarOnCanvas(
        canvas: android.graphics.Canvas,
        student: com.example.data.remote.Student,
        cx: Float,
        cy: Float,
        radius: Float,
        borderColor: Int = android.graphics.Color.parseColor("#CBD5E1"),
        borderWidth: Float = 1.1f,
        decodedCache: MutableMap<String, Bitmap?>? = null
    ) {
        val whiteBg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            color = android.graphics.Color.WHITE
        }
        canvas.drawCircle(cx, cy, radius + 0.8f, whiteBg)

        val bmp: Bitmap? = if (student.photoThumb.isBlank()) {
            null
        } else if (decodedCache != null) {
            if (decodedCache.containsKey(student.id)) {
                decodedCache[student.id]
            } else {
                val d = decodeBase64Bitmap(student.photoThumb)
                decodedCache[student.id] = d
                d
            }
        } else {
            decodeBase64Bitmap(student.photoThumb)
        }

        if (bmp != null && !bmp.isRecycled) {
            canvas.save()
            val clip = android.graphics.Path().apply {
                addCircle(cx, cy, radius, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clip)
            val side = min(bmp.width, bmp.height)
            val sx = (bmp.width - side) / 2
            val sy = (bmp.height - side) / 2
            canvas.drawBitmap(
                bmp,
                android.graphics.Rect(sx, sy, sx + side, sy + side),
                android.graphics.RectF(cx - radius, cy - radius, cx + radius, cy + radius),
                android.graphics.Paint(
                    android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
                )
            )
            canvas.restore()
            if (decodedCache == null) {
                bmp.recycle()
            }
        } else {
            val bgColor = PDF_AVATAR_COLORS[student.avatarColorIndex.coerceAtLeast(0) % PDF_AVATAR_COLORS.size]
            val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = bgColor
            }
            canvas.drawCircle(cx, cy, radius, fill)
            val initials = student.name
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "S" }
            val txtPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = (radius * 0.86f).coerceIn(6.5f, 22f)
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.SANS_SERIF,
                    android.graphics.Typeface.BOLD
                )
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val fm = txtPaint.fontMetrics
            val textY = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(initials, cx, textY, txtPaint)
        }

        if (borderWidth > 0f) {
            val ring = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = borderWidth
                color = borderColor
            }
            canvas.drawCircle(cx, cy, radius + (borderWidth * 0.3f), ring)
        }
    }

    fun decodeThumbnailCached(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        val key = "${base64.length}_${base64.hashCode()}"
        bitmapCache.get(key)?.let { return it }
        return runCatching {
            val pure = base64.substringAfter(",", base64).trim()
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            bitmapCache.put(key, imageBitmap)
            imageBitmap
        }.getOrNull()
    }
}
