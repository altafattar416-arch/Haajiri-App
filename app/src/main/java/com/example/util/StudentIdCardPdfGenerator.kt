package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.util.Base64
import com.example.data.model.InstituteProfile
import com.example.data.remote.Student
import java.io.OutputStream

/**
 * Generates printable A4 Portrait sheets of Student QR ID Cards (2 columns x 4 rows = 8 cards/page).
 * Each card carries the School / Maktab Name, Teacher / Ustad Name, Academic Session, Student Photo,
 * Roll #, Class, Parent Contact, Institute Address/Phone, and a scannable Attendance QR Code.
 */
object StudentIdCardPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 28f
    private const val MARGIN_Y = 34f
    private const val GAP_X = 16f
    private const val GAP_Y = 14f
    private const val COLS = 2
    private const val ROWS = 4
    private const val CARDS_PER_PAGE = COLS * ROWS

    private val COLOR_PRIMARY = Color.parseColor("#3730A3")
    private val COLOR_PRIMARY_ACCENT = Color.parseColor("#4F46E5")
    private val COLOR_GOLD = Color.parseColor("#F59E0B")
    private val COLOR_CARD_BG = Color.WHITE
    private val COLOR_SUBTLE_BG = Color.parseColor("#F8FAFC")
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_CUT_LINE = Color.parseColor("#94A3B8")
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")
    private val COLOR_TEXT_BODY = Color.parseColor("#334155")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_QR_BORDER = Color.parseColor("#E2E8F0")

    private val AVATAR_COLORS = listOf(
        Color.parseColor("#4F46E5"),
        Color.parseColor("#059669"),
        Color.parseColor("#D97706"),
        Color.parseColor("#E11D48"),
        Color.parseColor("#7C3AED"),
        Color.parseColor("#0284C7")
    )

    fun writeIdCardsPdf(
        outputStream: OutputStream,
        students: List<Student>,
        profile: InstituteProfile
    ) {
        val document = PdfDocument()
        try {
            buildPages(document, students, profile)
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun buildPages(
        document: PdfDocument,
        students: List<Student>,
        profile: InstituteProfile
    ) {
        if (students.isEmpty()) return

        val cardW = (PAGE_W - MARGIN_X * 2 - GAP_X) / COLS
        val cardH = (PAGE_H - MARGIN_Y * 2 - 22f - GAP_Y * (ROWS - 1)) / ROWS

        val pages = students.chunked(CARDS_PER_PAGE)
        val headerPaint = makeTextPaint(9.5f, COLOR_TEXT_MUTED, bold = true)
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.65f
            color = COLOR_CUT_LINE
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }

        pages.forEachIndexed { pageIdx, pageStudents ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageIdx + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            // Sheet header
            val sheetTitle = "${profile.instituteName.ifBlank { "Haajiri Academy" }} — Student QR ID Cards (Page ${pageIdx + 1}/${pages.size})"
            canvas.drawText(truncate(sheetTitle, 80), MARGIN_X, 22f, headerPaint)

            pageStudents.forEachIndexed { idx, student ->
                val col = idx % COLS
                val row = idx / COLS
                val left = MARGIN_X + col * (cardW + GAP_X)
                val top = MARGIN_Y + row * (cardH + GAP_Y)
                val cardRect = RectF(left, top, left + cardW, top + cardH)

                // Outer cut guide
                canvas.drawRoundRect(
                    RectF(left - 2f, top - 2f, left + cardW + 2f, top + cardH + 2f),
                    12f,
                    12f,
                    cutPaint
                )

                drawSingleIdCard(canvas, cardRect, student, profile)
            }

            // Sheet footer
            val footerPaint = makeTextPaint(7.8f, COLOR_TEXT_MUTED)
            canvas.drawText(
                "Cut along dashed lines • Scan QR code with Haajiri Camera to mark Present instantly",
                MARGIN_X,
                PAGE_H - 12f,
                footerPaint
            )
            document.finishPage(page)
        }
    }

    private fun drawSingleIdCard(
        canvas: Canvas,
        rect: RectF,
        student: Student,
        profile: InstituteProfile
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = COLOR_BORDER
        }

        // Clip to card rounded rectangle
        val clipPath = Path().apply { addRoundRect(rect, 10f, 10f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        // Card background
        fillPaint.color = COLOR_CARD_BG
        canvas.drawRect(rect, fillPaint)

        // Header banner
        val headerH = 42f
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + headerH, fillPaint)

        // Gold accent stripe under header
        fillPaint.color = COLOR_GOLD
        canvas.drawRect(rect.left, rect.top + headerH, rect.right, rect.top + headerH + 2.5f, fillPaint)

        // Institute Name + Subtitle + Session Pill
        val instPaint = makeTextPaint(10.5f, Color.WHITE, bold = true)
        val subPaint = makeTextPaint(7.3f, Color.parseColor("#E0E7FF"), bold = false)
        val sessionPaint = makeTextPaint(6.8f, Color.WHITE, bold = true)

        val instName = profile.instituteName.ifBlank { "Haajiri Academy" }
        val subtitle = profile.cardSubtitle.ifBlank { "Student Identity Card" }
        val sessionText = profile.academicYear.ifBlank { "2026-2027" }

        val pillW = (sessionPaint.measureText(sessionText) + 10f).coerceAtMost(64f)
        val pillRect = RectF(rect.right - 8f - pillW, rect.top + 8f, rect.right - 8f, rect.top + 21f)
        fillPaint.color = COLOR_PRIMARY_ACCENT
        canvas.drawRoundRect(pillRect, 4f, 4f, fillPaint)
        val sessW = sessionPaint.measureText(sessionText)
        canvas.drawText(sessionText, pillRect.centerX() - sessW / 2f, pillRect.top + 9.2f, sessionPaint)

        val logoBmp = decodeThumb(profile.logoThumb)
        var headerTextX = rect.left + 10f
        if (logoBmp != null) {
            val lr = 13.5f
            val lcx = rect.left + 10f + lr
            val lcy = rect.top + headerH / 2f
            fillPaint.color = Color.WHITE
            canvas.drawCircle(lcx, lcy, lr + 1.2f, fillPaint)
            canvas.save()
            val clip = Path().apply { addCircle(lcx, lcy, lr, Path.Direction.CW) }
            canvas.clipPath(clip)
            val s = minOf(logoBmp.width, logoBmp.height)
            val sx = (logoBmp.width - s) / 2
            val sy = (logoBmp.height - s) / 2
            canvas.drawBitmap(
                logoBmp,
                Rect(sx, sy, sx + s, sy + s),
                RectF(lcx - lr, lcy - lr, lcx + lr, lcy + lr),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
            logoBmp.recycle()
            headerTextX = lcx + lr + 7f
        }

        val maxInstChars = if (profile.logoThumb.isNotBlank()) 20 else 26
        canvas.drawText(truncate(instName, maxInstChars), headerTextX, rect.top + 18f, instPaint)
        canvas.drawText(truncate(subtitle, if (profile.logoThumb.isNotBlank()) 26 else 34), headerTextX, rect.top + 31f, subPaint)

        // Body area
        val bodyTop = rect.top + headerH + 9f
        val qrSize = 72f
        val qrLeft = rect.right - qrSize - 10f
        val qrTop = bodyTop + 2f

        // Student Photo / Avatar Circle on top-left
        val avatarSize = 44f
        val avatarCx = rect.left + 10f + avatarSize / 2f
        val avatarCy = bodyTop + avatarSize / 2f + 2f
        drawAvatar(canvas, avatarCx, avatarCy, avatarSize / 2f, student)

        // Student Name & Details next to photo (constrained before QR box)
        val textLeft = rect.left + 10f + avatarSize + 8f
        val namePaint = makeTextPaint(10.2f, COLOR_TEXT_DARK, bold = true)
        val classPaint = makeTextPaint(7.8f, COLOR_PRIMARY_ACCENT, bold = true)
        val metaLabelPaint = makeTextPaint(7.2f, COLOR_TEXT_MUTED, bold = false)
        val metaValPaint = makeTextPaint(7.6f, COLOR_TEXT_BODY, bold = true)

        canvas.drawText(truncate(student.name, 17), textLeft, bodyTop + 14f, namePaint)
        canvas.drawText(truncate(student.className, 20), textLeft, bodyTop + 26f, classPaint)
        canvas.drawText("Roll #${truncate(student.rollNumber, 12)}", textLeft, bodyTop + 37f, metaValPaint)

        // Additional details under avatar
        var detailY = bodyTop + avatarSize + 15f
        if (student.parentContact.isNotBlank()) {
            canvas.drawText("Parent: ${truncate(student.parentContact, 18)}", rect.left + 10f, detailY, metaLabelPaint)
            detailY += 11f
        }
        val classTeacher = profile.teacherForClass(student.className)
        if (classTeacher.isNotBlank()) {
            canvas.drawText("Ustad: ${truncate(classTeacher, 18)}", rect.left + 10f, detailY, metaValPaint)
            detailY += 11f
        }
        if (profile.contactPhone.isNotBlank() && detailY < rect.bottom - 26f) {
            canvas.drawText("Office: ${truncate(profile.contactPhone, 18)}", rect.left + 10f, detailY, metaLabelPaint)
        }

        // QR Code box on the right
        val qrFrame = RectF(qrLeft - 3f, qrTop - 3f, qrLeft + qrSize + 3f, qrTop + qrSize + 3f)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(qrFrame, 6f, 6f, fillPaint)
        strokePaint.color = COLOR_QR_BORDER
        canvas.drawRoundRect(qrFrame, 6f, 6f, strokePaint)

        val qrBmp = QrCodeUtils.generateQrBitmap(QrCodeUtils.studentQrPayload(student.id), 220)
        if (qrBmp != null) {
            canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)
            qrBmp.recycle()
        }

        val scanLabelPaint = makeTextPaint(6.2f, COLOR_PRIMARY, bold = true)
        val scanTxt = "SCAN ATTENDANCE"
        val scanW = scanLabelPaint.measureText(scanTxt)
        canvas.drawText(scanTxt, qrFrame.centerX() - scanW / 2f, qrFrame.bottom + 8.5f, scanLabelPaint)

        // Bottom Footer Strip
        val footerH = 22f
        val footerTop = rect.bottom - footerH
        fillPaint.color = COLOR_SUBTLE_BG
        canvas.drawRect(rect.left, footerTop, rect.right, rect.bottom, fillPaint)
        strokePaint.color = COLOR_QR_BORDER
        canvas.drawLine(rect.left, footerTop, rect.right, footerTop, strokePaint)

        val footLeft = profile.address.ifBlank { profile.contactPhone.ifBlank { "Official Student ID" } }
        val footPaint = makeTextPaint(6.6f, COLOR_TEXT_MUTED, bold = false)
        canvas.drawText(truncate(footLeft, 30), rect.left + 10f, footerTop + 13.5f, footPaint)

        val sigText = "Teacher Sign"
        val sigW = footPaint.measureText(sigText)
        canvas.drawText(sigText, rect.right - 10f - sigW, footerTop + 13.5f, footPaint)

        canvas.restore()

        // Outer crisp border
        strokePaint.color = COLOR_BORDER
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
    }

    private fun drawAvatar(canvas: Canvas, cx: Float, cy: Float, radius: Float, student: Student) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val bmp = decodeThumb(student.photoThumb)
        if (bmp != null) {
            val path = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(path)
            val srcSize = minOf(bmp.width, bmp.height)
            val srcX = (bmp.width - srcSize) / 2
            val srcY = (bmp.height - srcSize) / 2
            val src = Rect(srcX, srcY, srcX + srcSize, srcY + srcSize)
            val dst = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawBitmap(bmp, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            bmp.recycle()
        } else {
            val bgColor = AVATAR_COLORS[student.avatarColorIndex.coerceAtLeast(0) % AVATAR_COLORS.size]
            fillPaint.color = bgColor
            canvas.drawCircle(cx, cy, radius, fillPaint)
            val initials = student.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { parts ->
                when {
                    parts.isEmpty() -> "ST"
                    parts.size == 1 -> parts[0].take(2).uppercase()
                    else -> "${parts.first().first()}${parts.last().first()}".uppercase()
                }
            }
            val textPaint = makeTextPaint(13f, Color.WHITE, bold = true)
            val w = textPaint.measureText(initials)
            canvas.drawText(initials, cx - w / 2f, cy + 4.8f, textPaint)
        }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = COLOR_PRIMARY_ACCENT
        }
        canvas.drawCircle(cx, cy, radius, ring)
    }

    private fun decodeThumb(photoThumb: String): Bitmap? {
        if (photoThumb.isBlank()) return null
        return runCatching {
            val pure = photoThumb.substringAfter(",", photoThumb)
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun makeTextPaint(sizeSp: Float, color: Int, bold: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizeSp
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun truncate(text: String, maxLen: Int): String =
        if (text.length <= maxLen) text else text.take(maxLen - 1).trimEnd() + "…"
}
