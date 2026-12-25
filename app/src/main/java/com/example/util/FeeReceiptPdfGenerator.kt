package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.FeeStatus
import com.example.data.model.InstituteProfile
import com.example.data.remote.Student
import java.io.OutputStream

/**
 * Generates an official, printable, WhatsApp-ready Fee Payment Receipt PDF featuring the
 * Maktab/School Logo, Receipt Number, Student Details, Amount Breakdown, Paid Stamp, and Ustad Signature.
 */
object FeeReceiptPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun writeFeeReceiptPdf(
        outputStream: OutputStream,
        student: Student,
        monthKey: String,
        monthLabel: String,
        totalFeeAmount: Int,
        paidAmount: Int,
        status: FeeStatus,
        paidDateIso: String,
        note: String,
        profile: InstituteProfile
    ) {
        val doc = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = doc.startPage(pageInfo)
            drawReceipt(
                canvas = page.canvas,
                student = student,
                monthKey = monthKey,
                monthLabel = monthLabel,
                totalFeeAmount = totalFeeAmount,
                paidAmount = paidAmount,
                status = status,
                paidDateIso = paidDateIso,
                note = note,
                profile = profile
            )
            doc.finishPage(page)
            doc.writeTo(outputStream)
        } finally {
            doc.close()
        }
    }

    private fun drawReceipt(
        canvas: Canvas,
        student: Student,
        monthKey: String,
        monthLabel: String,
        totalFeeAmount: Int,
        paidAmount: Int,
        status: FeeStatus,
        paidDateIso: String,
        note: String,
        profile: InstituteProfile
    ) {
        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        val margin = 36f
        val receiptBottom = 560f
        val cardRect = RectF(margin, margin, PAGE_WIDTH - margin, receiptBottom)

        // Outer crisp bordered receipt frame
        val frameBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FCFFFD") }
        val frameBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D6B56")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(cardRect, 14f, 14f, frameBg)
        canvas.drawRoundRect(cardRect, 14f, 14f, frameBorder)

        // Top emerald header banner
        val headerRect = RectF(margin, margin, PAGE_WIDTH - margin, margin + 96f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D6B56") }
        canvas.drawRoundRect(headerRect, 14f, 14f, headerPaint)
        canvas.drawRect(margin, margin + 78f, PAGE_WIDTH - margin, margin + 96f, headerPaint)

        // Optional School / Maktab Logo
        val logoBitmap = if (profile.logoThumb.isNotBlank()) PhotoUtils.decodeBase64Bitmap(profile.logoThumb) else null
        var titleLeft = margin + 22f
        if (logoBitmap != null) {
            val logoRect = RectF(margin + 18f, margin + 16f, margin + 78f, margin + 76f)
            val whiteCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(logoRect, 12f, 12f, whiteCircle)
            val inset = RectF(logoRect.left + 4f, logoRect.top + 4f, logoRect.right - 4f, logoRect.bottom - 4f)
            canvas.drawBitmap(logoBitmap, null, inset, Paint(Paint.FILTER_BITMAP_FLAG))
            titleLeft = margin + 92f
        }

        val instNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val instSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 10.5f
        }
        val instName = profile.instituteName.ifBlank { "Haajiri Academy" }
        canvas.drawText(instName.take(40), titleLeft, margin + 38f, instNamePaint)

        val subDetails = listOfNotNull(
            profile.address.takeIf { it.isNotBlank() },
            profile.contactPhone.takeIf { it.isNotBlank() }?.let { "Ph: $it" }
        ).joinToString("  •  ").ifBlank { "Academic Year ${profile.academicYear}" }
        canvas.drawText(subDetails.take(64), titleLeft, margin + 58f, instSubPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("OFFICIAL FEE PAYMENT RECEIPT", titleLeft, margin + 78f, badgePaint)

        // Receipt Meta Row (Receipt No + Date + PAID stamp)
        var y = margin + 124f
        val safeRoll = student.rollNumber.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "01" }.take(6)
        val receiptNo = "RCP-${monthKey.replace("-", "")}-$safeRoll"
        val dateDisplay = DateUtils.formatFullDate(paidDateIso.ifBlank { DateUtils.todayIso() })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("RECEIPT NO", margin + 22f, y, labelPaint)
        canvas.drawText(receiptNo, margin + 22f, y + 17f, valuePaint)

        canvas.drawText("PAYMENT DATE", margin + 195f, y, labelPaint)
        canvas.drawText(dateDisplay, margin + 195f, y + 17f, valuePaint)

        // Status Stamp Badge on right
        val isPaid = status == FeeStatus.PAID
        val stampColor = if (isPaid) Color.parseColor("#059669") else Color.parseColor("#D97706")
        val stampBgColor = if (isPaid) Color.parseColor("#ECFDF5") else Color.parseColor("#FFFBEB")
        val stampRect = RectF(PAGE_WIDTH - margin - 132f, y - 12f, PAGE_WIDTH - margin - 20f, y + 24f)
        canvas.drawRoundRect(stampRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stampBgColor })
        canvas.drawRoundRect(
            stampRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColor
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
        )
        val stampTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stampColor
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val stampText = when (status) {
            FeeStatus.PAID -> "PAID IN FULL"
            FeeStatus.PARTIAL -> "PARTIAL PAID"
            FeeStatus.PENDING -> "PENDING"
        }
        canvas.drawText(stampText, stampRect.centerX(), stampRect.centerY() + 4.5f, stampTextPaint)

        // Divider
        y += 38f
        val divPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        canvas.drawLine(margin + 20f, y, PAGE_WIDTH - margin - 20f, y, divPaint)

        // Student Info Box with Student Portrait
        y += 22f
        val infoBox = RectF(margin + 20f, y, PAGE_WIDTH - margin - 20f, y + 76f)
        canvas.drawRoundRect(infoBox, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") })

        PhotoUtils.drawStudentAvatarOnCanvas(
            canvas = canvas,
            student = student,
            cx = infoBox.left + 38f,
            cy = infoBox.centerY(),
            radius = 24f,
            borderColor = Color.parseColor("#0D6B56"),
            borderWidth = 1.8f
        )

        val leftColX = infoBox.left + 76f
        canvas.drawText("STUDENT NAME", leftColX, infoBox.top + 22f, labelPaint)
        canvas.drawText(student.name.take(28), leftColX, infoBox.top + 40f, valuePaint)
        canvas.drawText("FEE MONTH", leftColX, infoBox.top + 60f, labelPaint)
        canvas.drawText(monthLabel, leftColX + 74f, infoBox.top + 60f, valuePaint)

        val rightColX = infoBox.left + 305f
        canvas.drawText("CLASS / BATCH", rightColX, infoBox.top + 22f, labelPaint)
        canvas.drawText(student.className.take(20), rightColX, infoBox.top + 40f, valuePaint)
        canvas.drawText("ROLL NO", rightColX, infoBox.top + 60f, labelPaint)
        canvas.drawText("#${student.rollNumber}", rightColX + 60f, infoBox.top + 60f, valuePaint)

        // Fee Breakdown Table
        y = infoBox.bottom + 24f
        val tableHeaderRect = RectF(margin + 20f, y, PAGE_WIDTH - margin - 20f, y + 28f)
        canvas.drawRoundRect(tableHeaderRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") })
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val thRightPaint = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("PARTICULARS", tableHeaderRect.left + 12f, tableHeaderRect.top + 18f, thPaint)
        canvas.drawText("AMOUNT", tableHeaderRect.right - 12f, tableHeaderRect.top + 18f, thRightPaint)

        val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 12f
        }
        val rowRightPaint = Paint(rowTextPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val balanceDue = (totalFeeAmount - paidAmount).coerceAtLeast(0)
        val rows = listOf(
            "Monthly Tuition / Maktab Fee ($monthLabel)" to "Rs. $totalFeeAmount",
            "Amount Received" to "Rs. $paidAmount",
            "Balance Due" to "Rs. $balanceDue"
        )

        var rowY = tableHeaderRect.bottom + 24f
        rows.forEachIndexed { idx, (desc, amt) ->
            if (idx == 1) {
                val highlightRect = RectF(margin + 20f, rowY - 16f, PAGE_WIDTH - margin - 20f, rowY + 10f)
                canvas.drawRect(highlightRect, Paint().apply { color = Color.parseColor("#ECFDF5") })
            }
            canvas.drawText(desc, margin + 32f, rowY, rowTextPaint)
            val amtPaint = if (idx == 1) {
                Paint(rowRightPaint).apply { color = Color.parseColor("#059669"); textSize = 13f }
            } else if (idx == 2 && balanceDue > 0) {
                Paint(rowRightPaint).apply { color = Color.parseColor("#DC2626") }
            } else {
                rowRightPaint
            }
            canvas.drawText(amt, PAGE_WIDTH - margin - 32f, rowY, amtPaint)
            canvas.drawLine(margin + 20f, rowY + 10f, PAGE_WIDTH - margin - 20f, rowY + 10f, divPaint)
            rowY += 30f
        }

        // Note / Payment Mode
        if (note.isNotBlank()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 11f
            }
            canvas.drawText("Payment Mode / Note: ${note.take(70)}", margin + 24f, rowY + 6f, notePaint)
        }

        // Signature Footer
        val sigY = receiptBottom - 46f
        canvas.drawLine(margin + 24f, sigY, margin + 190f, sigY, divPaint)
        canvas.drawLine(PAGE_WIDTH - margin - 196f, sigY, PAGE_WIDTH - margin - 24f, sigY, divPaint)

        val sigCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
        }
        val sigNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Parent / Guardian Copy", margin + 24f, sigY + 14f, sigCaptionPaint)

        val ustadName = profile.teacherForClass(student.className).ifBlank { "Authorized Ustad / Admin" }
        val sigBmp = runCatching {
            val raw = profile.signatureThumb.trim()
            if (raw.isBlank()) null
            else {
                val bytes = android.util.Base64.decode(raw.substringAfter(",", raw), android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
        val rightSigAlign = Paint(sigNamePaint).apply { textAlign = Paint.Align.RIGHT }
        val rightCapAlign = Paint(sigCaptionPaint).apply { textAlign = Paint.Align.RIGHT }
        if (sigBmp != null) {
            val ratio = minOf(120f / sigBmp.width.coerceAtLeast(1), 36f / sigBmp.height.coerceAtLeast(1))
            val dw = sigBmp.width * ratio
            val dh = sigBmp.height * ratio
            val rightEdge = PAGE_WIDTH - margin - 26f
            canvas.drawBitmap(sigBmp, null, RectF(rightEdge - dw, sigY - dh - 4f, rightEdge, sigY - 4f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            sigBmp.recycle()
        } else {
            canvas.drawText(ustadName.take(30), PAGE_WIDTH - margin - 24f, sigY - 6f, rightSigAlign)
        }
        canvas.drawText("${ustadName.take(28)} • Signature", PAGE_WIDTH - margin - 24f, sigY + 14f, rightCapAlign)

        // Subtle footer below receipt card
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated digitally via Haajiri • Thank you for your timely fee payment.",
            PAGE_WIDTH / 2f,
            receiptBottom + 24f,
            footerPaint
        )
    }
}
