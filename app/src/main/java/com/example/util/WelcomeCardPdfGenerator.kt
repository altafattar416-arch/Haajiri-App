package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import com.example.data.model.InstituteProfile
import com.example.data.remote.Student
import java.io.OutputStream

/**
 * Generates a warm, dignified A4 Portrait Welcome / Admission Card PDF for newly joined students
 * (with Photo, Maktab Logo, Roll No, Class, Assigned Ustad, QR Code, Dua/Welcome note, and Digital Signature).
 * Teachers can print it or share directly to parents via WhatsApp.
 */
object WelcomeCardPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842

    private val COLOR_BG = Color.parseColor("#F8FAFC")
    private val COLOR_EMERALD_DEEP = Color.parseColor("#065F46")
    private val COLOR_EMERALD = Color.parseColor("#10B981")
    private val COLOR_EMERALD_SOFT = Color.parseColor("#ECFDF5")
    private val COLOR_INDIGO = Color.parseColor("#3730A3")
    private val COLOR_GOLD = Color.parseColor("#D97706")
    private val COLOR_GOLD_SOFT = Color.parseColor("#FEF3C7")
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")
    private val COLOR_TEXT_BODY = Color.parseColor("#334155")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_LINE = Color.parseColor("#CBD5E1")

    fun writeWelcomeCardPdf(
        outputStream: OutputStream,
        student: Student,
        profile: InstituteProfile,
        joinDateIso: String = DateUtils.todayIso(),
        classTimingNote: String = "",
        welcomeMessage: String = "Assalamu Alaikum! We warmly welcome your child to our learning family. May Allah grant them beneficial knowledge, strong character, and success."
    ) {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
            val page = document.startPage(pageInfo)
            drawWelcomeCard(page.canvas, student, profile, joinDateIso, classTimingNote, welcomeMessage)
            document.finishPage(page)
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun drawWelcomeCard(
        canvas: Canvas,
        student: Student,
        profile: InstituteProfile,
        joinDateIso: String,
        classTimingNote: String,
        welcomeMessage: String
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        canvas.drawColor(COLOR_BG)

        // Outer Card Sheet
        val cardRect = RectF(28f, 28f, PAGE_W - 28f, PAGE_H - 28f)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(cardRect, 20f, 20f, fillPaint)
        strokePaint.color = COLOR_EMERALD
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(cardRect, 20f, 20f, strokePaint)

        // Header Emerald Banner
        val headerRect = RectF(28f, 28f, PAGE_W - 28f, 210f)
        val headerPath = Path().apply {
            addRoundRect(
                headerRect,
                floatArrayOf(20f, 20f, 20f, 20f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        fillPaint.color = COLOR_EMERALD_DEEP
        canvas.drawPath(headerPath, fillPaint)

        // Subtle gold strip under header
        fillPaint.color = COLOR_GOLD
        canvas.drawRect(28f, 206f, PAGE_W - 28f, 212f, fillPaint)

        val centerX = PAGE_W / 2f

        // Institute logo crest
        val logoBmp = decodeBase64Bitmap(profile.logoThumb)
        if (logoBmp != null) {
            drawCircularBitmap(canvas, logoBmp, centerX, 76f, 26f, COLOR_GOLD)
            logoBmp.recycle()
        } else {
            fillPaint.color = COLOR_GOLD_SOFT
            canvas.drawCircle(centerX, 76f, 24f, fillPaint)
            drawCenteredText(canvas, "✦", centerX, 84f, makeTextPaint(22f, COLOR_GOLD, bold = true))
        }

        val instName = profile.instituteName.trim().ifBlank { "Haajiri Academy" }.uppercase()
        drawCenteredText(canvas, truncate(instName, 40), centerX, 130f, makeTextPaint(16.5f, Color.WHITE, bold = true, serif = true))
        val sub = listOf(profile.address.trim(), if (profile.academicYear.isNotBlank()) "Session ${profile.academicYear}" else "")
            .filter { it.isNotBlank() }
            .joinToString("  •  ")
            .ifBlank { "New Student Admission & Welcome Card" }
        drawCenteredText(canvas, truncate(sub, 62), centerX, 148f, makeTextPaint(9.5f, Color.parseColor("#D1FAE5"), false))

        // Welcome Banner Pill
        val welcomePill = RectF(centerX - 132f, 162f, centerX + 132f, 192f)
        fillPaint.color = COLOR_GOLD
        canvas.drawRoundRect(welcomePill, 15f, 15f, fillPaint)
        drawCenteredText(canvas, "WELCOME TO OUR FAMILY", centerX, 181f, makeTextPaint(11.5f, Color.WHITE, bold = true))

        // Student Photo Medallion overlapping border
        val photoCy = 266f
        val photoR = 52f
        fillPaint.color = Color.WHITE
        canvas.drawCircle(centerX, photoCy, photoR + 6f, fillPaint)
        PhotoUtils.drawStudentAvatarOnCanvas(
            canvas = canvas,
            student = student,
            cx = centerX,
            cy = photoCy,
            radius = photoR,
            borderColor = COLOR_GOLD,
            borderWidth = 3.2f
        )

        var y = 348f
        drawCenteredText(
            canvas,
            truncate(student.name.ifBlank { "Student" }, 30),
            centerX,
            y,
            makeTextPaint(26f, COLOR_TEXT_DARK, bold = true, serif = true)
        )
        y += 22f
        val badgeText = "Class: ${student.className}   •   Roll #${student.rollNumber}"
        drawCenteredText(canvas, badgeText, centerX, y, makeTextPaint(12.5f, COLOR_EMERALD_DEEP, bold = true))

        y += 26f
        // Student Details Card
        val infoRect = RectF(56f, y, PAGE_W - 56f, y + 134f)
        fillPaint.color = COLOR_EMERALD_SOFT
        canvas.drawRoundRect(infoRect, 14f, 14f, fillPaint)
        strokePaint.color = Color.parseColor("#A7F3D0")
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(infoRect, 14f, 14f, strokePaint)

        val assignedTeacher = profile.teacherForClass(student.className).trim().ifBlank { "Class Ustad / Teacher" }
        val details = buildList {
            add("Joining Date" to DateUtils.formatFullDate(joinDateIso.ifBlank { DateUtils.todayIso() }))
            add("Assigned Ustad / Teacher" to assignedTeacher)
            if (student.parentContact.isNotBlank()) add("Parent Contact" to student.parentContact)
            if (profile.contactPhone.isNotBlank()) add("Institute Contact" to profile.contactPhone)
            if (classTimingNote.isNotBlank()) add("Class Timing" to classTimingNote)
        }.take(4)

        var rowY = y + 28f
        val lblPaint = makeTextPaint(10f, COLOR_TEXT_MUTED, bold = true)
        val valPaint = makeTextPaint(11.5f, COLOR_TEXT_DARK, bold = true)
        details.forEachIndexed { idx, (k, v) ->
            canvas.drawText(k, 76f, rowY, lblPaint)
            val vt = truncate(v, 30)
            canvas.drawText(vt, PAGE_W - 76f - valPaint.measureText(vt), rowY, valPaint)
            if (idx < details.lastIndex) {
                strokePaint.color = Color.parseColor("#D1FAE5")
                strokePaint.strokeWidth = 1f
                canvas.drawLine(76f, rowY + 9f, PAGE_W - 76f, rowY + 9f, strokePaint)
            }
            rowY += 29f
        }

        y = infoRect.bottom + 26f
        // Warm Dua & Welcome Message
        val msgBox = RectF(56f, y, PAGE_W - 56f, y + 116f)
        fillPaint.color = COLOR_GOLD_SOFT
        canvas.drawRoundRect(msgBox, 14f, 14f, fillPaint)
        strokePaint.color = Color.parseColor("#FCD34D")
        strokePaint.strokeWidth = 1.1f
        canvas.drawRoundRect(msgBox, 14f, 14f, strokePaint)

        drawCenteredText(canvas, "✦  A Warm Welcome & Dua  ✦", centerX, y + 24f, makeTextPaint(11f, COLOR_GOLD, bold = true))
        val msgPaint = makeTextPaint(11.2f, COLOR_TEXT_BODY, bold = false, serif = true)
        val msgW = (msgBox.width() - 40f).toInt()
        val msgLayout = StaticLayout.Builder
            .obtain(welcomeMessage, 0, welcomeMessage.length, msgPaint, msgW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(3.5f, 1.15f)
            .setMaxLines(4)
            .build()
        canvas.save()
        canvas.translate(msgBox.left + 20f, y + 36f)
        msgLayout.draw(canvas)
        canvas.restore()

        // Footer: Student Attendance QR on Left, Ustad Signature on Right
        val footY = PAGE_H - 138f
        val qrBmp = QrCodeUtils.generateQrBitmap(QrCodeUtils.studentQrPayload(student.id), 160)
        if (qrBmp != null) {
            val qrSize = 72f
            val qrX = 64f
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(RectF(qrX - 4f, footY - 4f, qrX + qrSize + 4f, footY + qrSize + 4f), 6f, 6f, fillPaint)
            strokePaint.color = COLOR_LINE
            strokePaint.strokeWidth = 1f
            canvas.drawRoundRect(RectF(qrX - 4f, footY - 4f, qrX + qrSize + 4f, footY + qrSize + 4f), 6f, 6f, strokePaint)
            canvas.drawBitmap(qrBmp, null, RectF(qrX, footY, qrX + qrSize, footY + qrSize), Paint(Paint.FILTER_BITMAP_FLAG))
            qrBmp.recycle()
            drawCenteredText(canvas, "Attendance QR", qrX + qrSize / 2f, footY + qrSize + 15f, makeTextPaint(8.5f, COLOR_TEXT_MUTED, true))
        }

        val sigCx = PAGE_W - 154f
        val sigLineY = footY + 60f
        val sigBmp = decodeBase64Bitmap(profile.signatureThumb)
        if (sigBmp != null) {
            val ratio = minOf(124f / sigBmp.width.coerceAtLeast(1), 40f / sigBmp.height.coerceAtLeast(1))
            val dw = sigBmp.width * ratio
            val dh = sigBmp.height * ratio
            canvas.drawBitmap(sigBmp, null, RectF(sigCx - dw / 2f, sigLineY - dh - 4f, sigCx + dw / 2f, sigLineY - 4f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            sigBmp.recycle()
        } else {
            drawCenteredText(canvas, truncate(assignedTeacher, 24), sigCx, sigLineY - 8f, makeTextPaint(11f, COLOR_INDIGO, true))
        }
        strokePaint.color = COLOR_LINE
        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(sigCx - 85f, sigLineY, sigCx + 85f, sigLineY, strokePaint)
        drawCenteredText(canvas, truncate(assignedTeacher, 24), sigCx, sigLineY + 14f, makeTextPaint(9.5f, COLOR_TEXT_DARK, true))
        drawCenteredText(canvas, "Authorized Signature", sigCx, sigLineY + 26f, makeTextPaint(8f, COLOR_TEXT_MUTED, false))

        // Bottom encouragement note
        drawCenteredText(
            canvas,
            "Please keep this welcome card safe for daily attendance and parent reference.",
            centerX,
            PAGE_H - 44f,
            makeTextPaint(8.2f, COLOR_TEXT_MUTED, false)
        )
    }

    private fun drawCircularBitmap(canvas: Canvas, bmp: Bitmap, cx: Float, cy: Float, r: Float, borderColor: Int) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE }
        canvas.drawCircle(cx, cy, r + 2.5f, bg)
        canvas.save()
        canvas.clipPath(Path().apply { addCircle(cx, cy, r, Path.Direction.CW) })
        val size = minOf(bmp.width, bmp.height)
        val sx = (bmp.width - size) / 2
        val sy = (bmp.height - size) / 2
        canvas.drawBitmap(bmp, Rect(sx, sy, sx + size, sy + size), RectF(cx - r, cy - r, cx + r, cy + r), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        canvas.drawCircle(cx, cy, r + 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = borderColor })
    }

    private fun decodeBase64Bitmap(thumb: String): Bitmap? {
        if (thumb.isBlank()) return null
        return runCatching {
            val pure = thumb.substringAfter(",", thumb)
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun makeTextPaint(sizePt: Float, colorInt: Int, bold: Boolean, serif: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = sizePt
            typeface = Typeface.create(
                if (serif) Typeface.SERIF else Typeface.SANS_SERIF,
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
        }

    private fun drawCenteredText(canvas: Canvas, text: String, cx: Float, baselineY: Float, paint: Paint) {
        canvas.drawText(text, cx - paint.measureText(text) / 2f, baselineY, paint)
    }

    private fun truncate(text: String, maxLen: Int): String =
        if (text.length <= maxLen) text else text.take(maxLen - 1).trimEnd() + "…"
}
