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
 * Generates an ornate A4 Landscape Certificate of Appreciation PDF for any student.
 * Includes the School/Maktab Logo (if uploaded), Institute Name, Award Title, Student Name,
 * Class & Roll Number, Citation text, Date, and Teacher/Principal Signature lines.
 */
object CertificatePdfGenerator {

    private const val PAGE_W = 842
    private const val PAGE_H = 595

    private val COLOR_BG_CREAM = Color.parseColor("#FFFDF7")
    private val COLOR_NAVY = Color.parseColor("#1E1B4B")
    private val COLOR_INDIGO = Color.parseColor("#4338CA")
    private val COLOR_GOLD = Color.parseColor("#D97706")
    private val COLOR_GOLD_LIGHT = Color.parseColor("#F59E0B")
    private val COLOR_GOLD_SOFT = Color.parseColor("#FEF3C7")
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")
    private val COLOR_TEXT_BODY = Color.parseColor("#334155")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_LINE = Color.parseColor("#CBD5E1")

    data class BulkCertificateItem(
        val student: Student,
        val awardTitle: String,
        val citation: String,
        val dateIso: String,
        val serialNumber: String = "",
        val periodLabel: String = ""
    )

    fun writeCertificatePdf(
        outputStream: OutputStream,
        student: Student,
        awardTitle: String,
        citation: String,
        dateIso: String,
        profile: InstituteProfile,
        serialNumber: String = "",
        periodLabel: String = ""
    ) {
        val document = PdfDocument()
        val logoBmp = decodeBase64Bitmap(profile.logoThumb)
        val sigBmp = decodeBase64Bitmap(profile.signatureThumb)
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
            val page = document.startPage(pageInfo)
            drawCertificate(page.canvas, student, awardTitle, citation, dateIso, profile, serialNumber, periodLabel, logoBmp, sigBmp)
            document.finishPage(page)
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            logoBmp?.recycle()
            sigBmp?.recycle()
            document.close()
        }
    }

    /**
     * Generates a single multi-page A4 Landscape PDF containing all selected winners' certificates
     * so Ustad can print the entire batch in one tap. Pre-decodes logo & signature once for speed!
     */
    fun writeBulkCertificatesPdf(
        outputStream: OutputStream,
        items: List<BulkCertificateItem>,
        profile: InstituteProfile
    ) {
        val document = PdfDocument()
        val logoBmp = decodeBase64Bitmap(profile.logoThumb)
        val sigBmp = decodeBase64Bitmap(profile.signatureThumb)
        try {
            items.forEachIndexed { idx, item ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, idx + 1).create()
                val page = document.startPage(pageInfo)
                drawCertificate(
                    canvas = page.canvas,
                    student = item.student,
                    awardTitle = item.awardTitle,
                    citation = item.citation,
                    dateIso = item.dateIso,
                    profile = profile,
                    serialNumber = item.serialNumber,
                    periodLabel = item.periodLabel,
                    cachedLogoBmp = logoBmp,
                    cachedSigBmp = sigBmp
                )
                document.finishPage(page)
            }
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            logoBmp?.recycle()
            sigBmp?.recycle()
            document.close()
        }
    }

    private fun drawCertificate(
        canvas: Canvas,
        student: Student,
        awardTitle: String,
        citation: String,
        dateIso: String,
        profile: InstituteProfile,
        serialNumber: String = "",
        periodLabel: String = "",
        cachedLogoBmp: Bitmap? = null,
        cachedSigBmp: Bitmap? = null
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Warm parchment background
        canvas.drawColor(COLOR_BG_CREAM)

        // Outer Navy Royal Frame
        strokePaint.color = COLOR_NAVY
        strokePaint.strokeWidth = 6f
        canvas.drawRect(22f, 22f, PAGE_W - 22f, PAGE_H - 22f, strokePaint)

        // Inner Gold Ornate Frame
        strokePaint.color = COLOR_GOLD
        strokePaint.strokeWidth = 2f
        canvas.drawRect(34f, 34f, PAGE_W - 34f, PAGE_H - 34f, strokePaint)

        // Subtle innermost hairline
        strokePaint.color = COLOR_GOLD_LIGHT
        strokePaint.strokeWidth = 0.8f
        canvas.drawRect(40f, 40f, PAGE_W - 40f, PAGE_H - 40f, strokePaint)

        // Corner diamond accents
        drawCornerAccent(canvas, 34f, 34f, fillPaint)
        drawCornerAccent(canvas, PAGE_W - 34f, 34f, fillPaint)
        drawCornerAccent(canvas, 34f, PAGE_H - 34f, fillPaint)
        drawCornerAccent(canvas, PAGE_W - 34f, PAGE_H - 34f, fillPaint)

        // Top Gold Ribbon Accent Bar
        fillPaint.color = COLOR_NAVY
        canvas.drawRect(40f, 40f, PAGE_W - 40f, 52f, fillPaint)
        fillPaint.color = COLOR_GOLD
        canvas.drawRect(40f, 52f, PAGE_W - 40f, 55f, fillPaint)

        // Serial Number & Verification QR in top-right corner
        val resolvedSerial = serialNumber.trim().ifBlank {
            val year = dateIso.take(4).ifBlank { "2026" }
            val roll = student.rollNumber.filter { it.isLetterOrDigit() }.ifBlank { "01" }.take(6)
            "HJ-$year-$roll"
        }
        val serialPaint = makeTextPaint(8.5f, COLOR_TEXT_MUTED, bold = true)
        val serialText = "Cert No: $resolvedSerial"
        canvas.drawText(serialText, PAGE_W - 56f - serialPaint.measureText(serialText), 72f, serialPaint)

        val qrPayload = "HAAJIRI:CERT:$resolvedSerial|${student.name.take(30)}|${student.className.take(20)}|$dateIso"
        val qrBmp = QrCodeUtils.generateQrBitmap(qrPayload, 140)
        if (qrBmp != null) {
            val qrSize = 54f
            val qrLeft = 56f
            val qrTop = 66f
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(RectF(qrLeft - 3f, qrTop - 3f, qrLeft + qrSize + 3f, qrTop + qrSize + 3f), 4f, 4f, fillPaint)
            strokePaint.color = COLOR_LINE
            strokePaint.strokeWidth = 0.8f
            canvas.drawRoundRect(RectF(qrLeft - 3f, qrTop - 3f, qrLeft + qrSize + 3f, qrTop + qrSize + 3f), 4f, 4f, strokePaint)
            canvas.drawBitmap(
                qrBmp,
                Rect(0, 0, qrBmp.width, qrBmp.height),
                RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            qrBmp.recycle()
            val qrLblPaint = makeTextPaint(6.8f, COLOR_TEXT_MUTED, bold = true)
            drawCenteredText(canvas, "SCAN TO VERIFY", qrLeft + qrSize / 2f, qrTop + qrSize + 10f, qrLblPaint)
        }

        val centerX = PAGE_W / 2f
        var y = 76f

        // Optional School/Maktab Logo Crest centered at top (reuses cached bitmap for bulk speed)
        val ownLogo = cachedLogoBmp == null
        val logoBmp = cachedLogoBmp ?: decodeBase64Bitmap(profile.logoThumb)
        if (logoBmp != null) {
            val logoR = 21f
            val logoCy = y + 8f
            drawCircularBitmap(canvas, logoBmp, centerX, logoCy, logoR, COLOR_GOLD)
            if (ownLogo) logoBmp.recycle()
            y = logoCy + logoR + 18f
        } else {
            // Gold emblem circle with star
            fillPaint.color = COLOR_GOLD_SOFT
            canvas.drawCircle(centerX, y + 6f, 18f, fillPaint)
            strokePaint.color = COLOR_GOLD
            strokePaint.strokeWidth = 1.6f
            canvas.drawCircle(centerX, y + 6f, 18f, strokePaint)
            val starPaint = makeTextPaint(17f, COLOR_GOLD, bold = true)
            drawCenteredText(canvas, "★", centerX, y + 12f, starPaint)
            y += 38f
        }

        // Institute Name & Academic Session
        val instName = profile.instituteName.trim().ifBlank { "Haajiri Academy" }.uppercase()
        val instPaint = makeTextPaint(15.5f, COLOR_NAVY, bold = true, serif = true)
        drawCenteredText(canvas, truncate(instName, 54), centerX, y, instPaint)
        y += 15f

        val subLine = buildString {
            if (profile.address.isNotBlank()) append(profile.address.trim())
            if (profile.academicYear.isNotBlank()) {
                if (isNotEmpty()) append("  •  ")
                append("Session ${profile.academicYear.trim()}")
            }
        }.ifBlank { "Official Certificate of Excellence" }
        val subPaint = makeTextPaint(9.5f, COLOR_TEXT_MUTED, bold = false)
        drawCenteredText(canvas, truncate(subLine, 84), centerX, y, subPaint)
        y += 28f

        // Certificate Banner Title
        val titleText = awardTitle.trim().ifBlank { "CERTIFICATE OF APPRECIATION" }.uppercase()
        val certTitlePaint = makeTextPaint(24f, COLOR_GOLD, bold = true, serif = true)
        drawCenteredText(canvas, truncate(titleText, 40), centerX, y, certTitlePaint)
        y += 10f

        // Optional Period Pill Ribbon (e.g., Weekly Champion • Dec 16 – Dec 22)
        if (periodLabel.isNotBlank()) {
            val pillPaint = makeTextPaint(9.2f, COLOR_NAVY, bold = true)
            val pillText = truncate(periodLabel.trim(), 48)
            val pillW = pillPaint.measureText(pillText) + 26f
            val pillRect = RectF(centerX - pillW / 2f, y + 2f, centerX + pillW / 2f, y + 18f)
            fillPaint.color = COLOR_GOLD_SOFT
            canvas.drawRoundRect(pillRect, 8f, 8f, fillPaint)
            strokePaint.color = COLOR_GOLD_LIGHT
            strokePaint.strokeWidth = 0.8f
            canvas.drawRoundRect(pillRect, 8f, 8f, strokePaint)
            drawCenteredText(canvas, pillText, centerX, y + 13.5f, pillPaint)
            y += 24f
        } else {
            strokePaint.color = COLOR_GOLD
            strokePaint.strokeWidth = 1.4f
            canvas.drawLine(centerX - 160f, y + 2f, centerX + 160f, y + 2f, strokePaint)
            y += 14f
        }

        // "This certificate is proudly presented to"
        val presentedPaint = makeTextPaint(11f, COLOR_TEXT_BODY, bold = false, serif = true)
        drawCenteredText(canvas, "This certificate is proudly presented to", centerX, y + 4f, presentedPaint)
        y += 15f

        // Proud Gold-Ringed Student Portrait Medallion!
        val studentPhotoR = 32f
        val studentPhotoCy = y + studentPhotoR + 2f
        strokePaint.color = COLOR_GOLD_LIGHT
        strokePaint.strokeWidth = 1.2f
        canvas.drawCircle(centerX, studentPhotoCy, studentPhotoR + 5f, strokePaint)
        PhotoUtils.drawStudentAvatarOnCanvas(
            canvas = canvas,
            student = student,
            cx = centerX,
            cy = studentPhotoCy,
            radius = studentPhotoR,
            borderColor = COLOR_GOLD,
            borderWidth = 2.6f
        )
        y = studentPhotoCy + studentPhotoR + 30f

        // Student Name (Hero Display Typography)
        val studentNamePaint = makeTextPaint(28.5f, COLOR_NAVY, bold = true, serif = true)
        drawCenteredText(canvas, truncate(student.name.ifBlank { "Student" }, 34), centerX, y, studentNamePaint)
        y += 9f

        // Underline beneath Student Name
        strokePaint.color = COLOR_INDIGO
        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(centerX - 210f, y, centerX + 210f, y, strokePaint)
        y += 18f

        // Class & Roll Pill
        val metaText = "Class: ${student.className}   •   Roll #${student.rollNumber}"
        val metaPaint = makeTextPaint(11.2f, COLOR_INDIGO, bold = true)
        drawCenteredText(canvas, metaText, centerX, y, metaPaint)
        y += 14f

        // Citation paragraph (auto-wrapped centered)
        val citationText = citation.trim().ifBlank {
            "In recognition of outstanding attendance, dedication, and exemplary discipline in class."
        }
        val citationPaint = makeTextPaint(11.4f, COLOR_TEXT_BODY, bold = false, serif = true)
        val citationWidth = (PAGE_W - 220).coerceAtLeast(320)
        val layout = StaticLayout.Builder
            .obtain(citationText, 0, citationText.length, citationPaint, citationWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(3.2f, 1.1f)
            .setMaxLines(3)
            .build()
        canvas.save()
        canvas.translate(centerX - citationWidth / 2f, y)
        layout.draw(canvas)
        canvas.restore()

        // Bottom Signature & Date Area
        val sigLineY = PAGE_H - 86f
        strokePaint.color = COLOR_LINE
        strokePaint.strokeWidth = 1.2f

        // Left: Date
        val leftCx = 185f
        val dateText = DateUtils.formatFullDate(dateIso.ifBlank { DateUtils.todayIso() })
        val sigValPaint = makeTextPaint(11f, COLOR_TEXT_DARK, bold = true)
        val sigLblPaint = makeTextPaint(9.2f, COLOR_TEXT_MUTED, bold = false)
        drawCenteredText(canvas, dateText, leftCx, sigLineY - 8f, sigValPaint)
        canvas.drawLine(leftCx - 95f, sigLineY, leftCx + 95f, sigLineY, strokePaint)
        drawCenteredText(canvas, "Date Awarded", leftCx, sigLineY + 15f, sigLblPaint)

        // Center: Gold Seal Badge
        fillPaint.color = COLOR_GOLD
        canvas.drawCircle(centerX, sigLineY - 2f, 24f, fillPaint)
        strokePaint.color = COLOR_GOLD_SOFT
        strokePaint.strokeWidth = 2f
        canvas.drawCircle(centerX, sigLineY - 2f, 19f, strokePaint)
        val sealPaint = makeTextPaint(8f, Color.WHITE, bold = true)
        drawCenteredText(canvas, "OFFICIAL", centerX, sigLineY - 4f, sealPaint)
        drawCenteredText(canvas, "AWARD", centerX, sigLineY + 6f, sealPaint)

        // Right: Teacher / Ustad Signature (reuses cached bitmap for bulk speed)
        val rightCx = PAGE_W - 185f
        val teacherLabel = profile.teacherForClass(student.className).trim().ifBlank { "Class Teacher / Principal" }
        val ownSig = cachedSigBmp == null
        val sigBmp = cachedSigBmp ?: decodeBase64Bitmap(profile.signatureThumb)
        if (sigBmp != null) {
            val maxW = 128f
            val maxH = 38f
            val ratio = minOf(maxW / sigBmp.width.coerceAtLeast(1), maxH / sigBmp.height.coerceAtLeast(1))
            val drawW = sigBmp.width * ratio
            val drawH = sigBmp.height * ratio
            val dst = RectF(rightCx - drawW / 2f, sigLineY - drawH - 3f, rightCx + drawW / 2f, sigLineY - 3f)
            canvas.drawBitmap(sigBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (ownSig) sigBmp.recycle()
        } else {
            drawCenteredText(canvas, truncate(teacherLabel, 28), rightCx, sigLineY - 8f, sigValPaint)
        }
        canvas.drawLine(rightCx - 95f, sigLineY, rightCx + 95f, sigLineY, strokePaint)
        drawCenteredText(canvas, truncate(teacherLabel, 28), rightCx, sigLineY + 15f, sigLblPaint)
        drawCenteredText(canvas, "Authorized Signature", rightCx, sigLineY + 26f, makeTextPaint(7.8f, COLOR_TEXT_MUTED, false))
    }

    private fun drawCornerAccent(canvas: Canvas, cx: Float, cy: Float, fillPaint: Paint) {
        fillPaint.color = COLOR_GOLD
        val path = Path().apply {
            moveTo(cx, cy - 8f)
            lineTo(cx + 8f, cy)
            lineTo(cx, cy + 8f)
            lineTo(cx - 8f, cy)
            close()
        }
        canvas.drawPath(path, fillPaint)
    }

    private fun drawCircularBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        cx: Float,
        cy: Float,
        radius: Float,
        borderColor: Int
    ) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawCircle(cx, cy, radius + 2f, bg)
        canvas.save()
        val clip = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        canvas.clipPath(clip)
        val size = minOf(bmp.width, bmp.height)
        val sx = (bmp.width - size) / 2
        val sy = (bmp.height - size) / 2
        canvas.drawBitmap(
            bmp,
            Rect(sx, sy, sx + size, sy + size),
            RectF(cx - radius, cy - radius, cx + radius, cy + radius),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        canvas.restore()
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = borderColor
        }
        canvas.drawCircle(cx, cy, radius + 1f, ring)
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
        val w = paint.measureText(text)
        canvas.drawText(text, cx - w / 2f, baselineY, paint)
    }

    private fun truncate(text: String, maxLen: Int): String =
        if (text.length <= maxLen) text else text.take(maxLen - 1).trimEnd() + "…"
}
