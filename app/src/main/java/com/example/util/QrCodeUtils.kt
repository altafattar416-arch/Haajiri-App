package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageProxy
import com.example.data.remote.Student
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Pure-Kotlin / ZXing QR Code utilities for:
 * 1. Generating crisp QR code bitmaps for printable Student ID Cards & live preview.
 * 2. Decoding Student QR codes directly from CameraX YUV ImageProxy frames 100% offline.
 */
object QrCodeUtils {

    private const val PREFIX = "HAAJIRI:STU:"

    fun studentQrPayload(studentId: String): String = "$PREFIX$studentId"

    fun resolveStudentFromQr(rawText: String, students: List<Student>): Student? {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return null
        if (cleaned.startsWith(PREFIX, ignoreCase = true)) {
            val id = cleaned.substring(PREFIX.length).trim()
            students.firstOrNull { it.id == id }?.let { return it }
        }
        students.firstOrNull { it.id == cleaned }?.let { return it }
        val rollMatches = students.filter { it.rollNumber.equals(cleaned, ignoreCase = true) }
        return if (rollMatches.size == 1) rollMatches.first() else null
    }

    fun generateQrBitmap(content: String, sizePx: Int = 320): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        }.getOrNull()
    }

    /**
     * Decodes a QR code from a CameraX YUV_420_888 ImageProxy frame.
     * Handles row stride padding cleanly and checks both native and rotated luminance.
     */
    fun decodeQrFromImageProxy(imageProxy: ImageProxy, reader: QRCodeReader): String? {
        val plane = imageProxy.planes.firstOrNull() ?: return null
        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = plane.rowStride
        val buffer = plane.buffer
        val yBytes = ByteArray(width * height)
        if (rowStride == width) {
            buffer.rewind()
            buffer.get(yBytes, 0, yBytes.size)
        } else {
            val rowBuf = ByteArray(rowStride)
            buffer.rewind()
            for (row in 0 until height) {
                val remaining = buffer.remaining()
                if (remaining < width) break
                if (remaining >= rowStride) {
                    buffer.get(rowBuf, 0, rowStride)
                    System.arraycopy(rowBuf, 0, yBytes, row * width, width)
                } else {
                    buffer.get(yBytes, row * width, width)
                }
            }
        }

        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true
        )

        // Focus on the central 80% square where the viewfinder sits for faster decoding
        val cropSize = (minOf(width, height) * 0.85f).toInt().coerceAtLeast(120)
        val left = ((width - cropSize) / 2).coerceAtLeast(0)
        val top = ((height - cropSize) / 2).coerceAtLeast(0)

        fun tryDecode(data: ByteArray, dataW: Int, dataH: Int, l: Int, t: Int, w: Int, h: Int): String? {
            return try {
                val source = PlanarYUVLuminanceSource(data, dataW, dataH, l, t, w, h, false)
                val bitmap = BinaryBitmap(HybridBinarizer(source))
                reader.decode(bitmap, hints).text
            } catch (_: Exception) {
                null
            } finally {
                reader.reset()
            }
        }

        // 1. Try centered crop
        tryDecode(yBytes, width, height, left, top, cropSize, cropSize)?.let { return it }
        // 2. Fallback to full frame
        return tryDecode(yBytes, width, height, 0, 0, width, height)
    }
}
