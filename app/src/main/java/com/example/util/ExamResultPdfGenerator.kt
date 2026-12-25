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
import android.text.TextPaint
import android.util.Base64
import com.example.data.model.InstituteProfile
import com.example.data.remote.ExamRecord
import com.example.data.remote.Student
import java.io.OutputStream
import kotlin.math.roundToInt

data class RankedExamEntry(
    val rank: Int,
    val student: Student,
    val marks: Int,
    val maxMarks: Int,
    val percentage: Int,
    val grade: String,
    val passed: Boolean
)

/**
 * Generates printable A4 Portrait Class Exam Result Sheets with automatic Ranking (1st/2nd/3rd),
 * Grade calculation (A+..F), Pass/Fail KPIs, School/Maktab Logo, and multi-page pagination.
 */
object ExamResultPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 32f

    private val COLOR_PRIMARY = Color.parseColor("#3730A3")
    private val COLOR_PRIMARY_LIGHT = Color.parseColor("#EEF2FF")
    private val COLOR_SUB = Color.parseColor("#E0E7FF")
    private val COLOR_CARD_BG = Color.parseColor("#F8FAFC")
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_DIVIDER = Color.parseColor("#E2E8F0")
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")
    private val COLOR_TEXT_BODY = Color.parseColor("#1E293B")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_PASS = Color.parseColor("#047857")
    private val COLOR_FAIL = Color.parseColor("#DC2626")
    private val COLOR_GOLD = Color.parseColor("#B45309")
    private val COLOR_GOLD_BG = Color.parseColor("#FFFBEB")
    private val COLOR_GOLD_BORDER = Color.parseColor("#FCD34D")

    fun gradeForPercent(pct: Int, passed: Boolean): String {
        if (!passed) return "F"
        return when {
            pct >= 90 -> "A+"
            pct >= 80 -> "A"
            pct >= 70 -> "B+"
            pct >= 60 -> "B"
            pct >= 50 -> "C"
            pct >= 35 -> "D"
            else -> "F"
        }
    }

    fun computeRankedEntries(exam: ExamRecord, students: List<Student>): List<RankedExamEntry> {
        val studentMap = students.associateBy { it.id }
        val maxM = exam.maxMarks.coerceAtLeast(1)
        val raw = exam.scores.entries.mapNotNull { (sid, marks) ->
            val st = studentMap[sid] ?: return@mapNotNull null
            val safeMarks = marks.coerceIn(0, maxM)
            val pct = ((safeMarks.toFloat() / maxM) * 100f).roundToInt()
            val passed = safeMarks >= exam.passMarks
            Triple(st, safeMarks, Pair(pct, passed))
        }.sortedWith(
            compareByDescending<Triple<Student, Int, Pair<Int, Boolean>>> { it.second }
                .thenBy { it.first.rollNumber.lowercase() }
                .thenBy { it.first.name.lowercase() }
        )

        var currentRank = 0
        var lastScore = -1
        return raw.mapIndexed { idx, (st, marks, meta) ->
            if (marks != lastScore) {
                currentRank = idx + 1
                lastScore = marks
            }
            val (pct, passed) = meta
            RankedExamEntry(
                rank = currentRank,
                student = st,
                marks = marks,
                maxMarks = maxM,
                percentage = pct,
                grade = gradeForPercent(pct, passed),
                passed = passed
            )
        }
    }

    fun writeExamResultPdf(
        outputStream: OutputStream,
        exam: ExamRecord,
        students: List<Student>,
        profile: InstituteProfile
    ) {
        val document = PdfDocument()
        val photoCache = HashMap<String, Bitmap?>()
        try {
            buildPages(document, exam, students, profile, photoCache)
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            photoCache.values.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
            photoCache.clear()
            document.close()
        }
    }

    private fun buildPages(
        document: PdfDocument,
        exam: ExamRecord,
        students: List<Student>,
        profile: InstituteProfile,
        photoCache: MutableMap<String, Bitmap?>
    ) {
        val entries = computeRankedEntries(exam, students)
        val contentW = PAGE_W - MARGIN * 2
        val footerLimitY = PAGE_H - 46f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = COLOR_BORDER
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 0.8f
        }

        val bannerTitle = makeTextPaint(16.5f, Color.WHITE, bold = true)
        val bannerSub = makeTextPaint(10f, COLOR_SUB, bold = false)
        val sectionPaint = makeTextPaint(11.5f, COLOR_TEXT_DARK, bold = true)
        val kpiValPaint = makeTextPaint(17f, COLOR_TEXT_DARK, bold = true)
        val kpiLblPaint = makeTextPaint(8.8f, COLOR_TEXT_MUTED, bold = false)
        val hdrPaint = makeTextPaint(9.2f, COLOR_PRIMARY, bold = true)
        val cellPaint = makeTextPaint(9.4f, COLOR_TEXT_BODY, bold = false)
        val cellBold = makeTextPaint(9.5f, COLOR_TEXT_DARK, bold = true)
        val footerPaint = makeTextPaint(8.2f, COLOR_TEXT_MUTED, bold = false)

        val colRankX = MARGIN + 18f
        val colRollX = MARGIN + 50f
        val colNameX = MARGIN + 102f
        val colMarksX = MARGIN + 332f
        val colPctX = MARGIN + 394f
        val colGradeX = MARGIN + 444f
        val colStatusX = MARGIN + 498f

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas

        fun drawFooter(c: Canvas, num: Int) {
            c.drawLine(MARGIN, PAGE_H - 34f, PAGE_W - MARGIN, PAGE_H - 34f, dividerPaint)
            val instName = profile.instituteName.ifBlank { "Haajiri Academy" }
            c.drawText(truncate("$instName  •  ${exam.title} (${exam.subject})", 78), MARGIN, PAGE_H - 20f, footerPaint)
            val pText = "Page $num"
            c.drawText(pText, PAGE_W - MARGIN - footerPaint.measureText(pText), PAGE_H - 20f, footerPaint)
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            fillPaint.color = COLOR_PRIMARY_LIGHT
            c.drawRoundRect(RectF(MARGIN, topY, PAGE_W - MARGIN, topY + 24f), 6f, 6f, fillPaint)
            val ty = topY + 15.5f
            drawCenteredText(c, "Rank", colRankX, ty, hdrPaint)
            c.drawText("Roll", colRollX, ty, hdrPaint)
            c.drawText("Student Name", colNameX, ty, hdrPaint)
            drawCenteredText(c, "Marks", colMarksX, ty, hdrPaint)
            drawCenteredText(c, "%", colPctX, ty, hdrPaint)
            drawCenteredText(c, "Grade", colGradeX, ty, hdrPaint)
            drawCenteredText(c, "Result", colStatusX, ty, hdrPaint)
            return topY + 26f
        }

        // Header Banner
        val bannerRect = RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 82f)
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRoundRect(bannerRect, 12f, 12f, fillPaint)

        val logoBmp = decodeBase64Bitmap(profile.logoThumb)
        var textX = MARGIN + 16f
        if (logoBmp != null) {
            val r = 24f
            drawCircularBitmap(canvas, logoBmp, MARGIN + 16f + r, MARGIN + 41f, r)
            logoBmp.recycle()
            textX = MARGIN + 16f + r * 2 + 14f
        }
        val instName = profile.instituteName.ifBlank { "Haajiri Academy" }
        canvas.drawText(truncate("${exam.title} — Result Sheet", 42), textX, MARGIN + 30f, bannerTitle)
        canvas.drawText(
            truncate("$instName  •  Subject: ${exam.subject}  •  Class: ${exam.className}", 68),
            textX,
            MARGIN + 50f,
            bannerSub
        )
        canvas.drawText(
            "Date: ${DateUtils.formatFullDate(exam.dateIso)}  •  Max Marks: ${exam.maxMarks}  •  Pass Marks: ${exam.passMarks}",
            textX,
            MARGIN + 67f,
            bannerSub
        )

        var y = MARGIN + 96f

        // 4 KPI Summary Cards
        val passedCount = entries.count { it.passed }
        val avgPct = if (entries.isEmpty()) 0 else entries.map { it.percentage }.average().roundToInt()
        val highest = entries.maxOfOrNull { it.marks } ?: 0
        val gap = 10f
        val cardW = (contentW - gap * 3) / 4f
        val cardH = 54f
        val kpis = listOf(
            Triple("${entries.size}", "Students Graded", COLOR_PRIMARY),
            Triple("$passedCount/${entries.size}", "Passed", COLOR_PASS),
            Triple("$avgPct%", "Class Average", if (avgPct >= 60) COLOR_PASS else COLOR_GOLD),
            Triple("$highest/${exam.maxMarks}", "Highest Score", COLOR_GOLD)
        )
        kpis.forEachIndexed { idx, (v, l, c) ->
            val left = MARGIN + idx * (cardW + gap)
            val rect = RectF(left, y, left + cardW, y + cardH)
            fillPaint.color = COLOR_CARD_BG
            canvas.drawRoundRect(rect, 9f, 9f, fillPaint)
            canvas.drawRoundRect(rect, 9f, 9f, strokePaint)
            kpiValPaint.color = c
            canvas.drawText(v, left + 10f, y + 25f, kpiValPaint)
            canvas.drawText(l, left + 10f, y + 42f, kpiLblPaint)
        }
        y += cardH + 14f

        // Top 3 Rankers Spotlight with Student Portraits!
        val top3 = entries.take(3)
        if (top3.isNotEmpty()) {
            val boxH = 74f
            val boxRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + boxH)
            fillPaint.color = COLOR_GOLD_BG
            canvas.drawRoundRect(boxRect, 9f, 9f, fillPaint)
            val gStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = COLOR_GOLD_BORDER
            }
            canvas.drawRoundRect(boxRect, 9f, 9f, gStroke)
            val gHdr = makeTextPaint(9.5f, COLOR_GOLD, bold = true)
            canvas.drawText("★ Top Rankers", MARGIN + 12f, y + 16f, gHdr)

            val slotGap = 8f
            val slotW = (contentW - 24f - slotGap * 2f) / 3f
            val rankBorderColors = intArrayOf(
                Color.parseColor("#D97706"),
                Color.parseColor("#64748B"),
                Color.parseColor("#B45309")
            )
            val topSubPaint = makeTextPaint(8.0f, COLOR_TEXT_MUTED, bold = false)
            top3.forEachIndexed { idx, winner ->
                val sx = MARGIN + 12f + idx * (slotW + slotGap)
                val slotRect = RectF(sx, y + 22f, sx + slotW, y + boxH - 8f)
                fillPaint.color = Color.WHITE
                canvas.drawRoundRect(slotRect, 7f, 7f, fillPaint)
                canvas.drawRoundRect(slotRect, 7f, 7f, gStroke)
                PhotoUtils.drawStudentAvatarOnCanvas(
                    canvas = canvas,
                    student = winner.student,
                    cx = sx + 21f,
                    cy = slotRect.centerY(),
                    radius = 14.5f,
                    borderColor = rankBorderColors[idx.coerceIn(0, 2)],
                    borderWidth = 1.6f,
                    decodedCache = photoCache
                )
                val tx = sx + 42f
                cellBold.color = rankBorderColors[idx.coerceIn(0, 2)]
                canvas.drawText("#${winner.rank} ${truncate(winner.student.name, 14)}", tx, slotRect.top + 17f, cellBold)
                cellBold.color = COLOR_TEXT_DARK
                canvas.drawText("${winner.marks}/${winner.maxMarks}  •  ${winner.percentage}% (${winner.grade})", tx, slotRect.top + 31f, topSubPaint)
            }
            y += boxH + 14f
        }

        // Ranked Table
        canvas.drawText("Class Merit List", MARGIN, y, sectionPaint)
        y += 8f
        y = drawTableHeader(canvas, y)

        if (entries.isEmpty()) {
            canvas.drawText("No marks entered for this exam yet.", MARGIN + 10f, y + 18f, cellPaint)
        } else {
            val rowH = 27f
            val rowPhotoR = 9.5f
            entries.forEachIndexed { idx, entry ->
                if (y + rowH > footerLimitY) {
                    drawFooter(canvas, pageNum)
                    document.finishPage(page)
                    pageNum++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    canvas = page.canvas
                    canvas.drawText("${exam.title} — Merit List (cont.)", MARGIN, MARGIN + 12f, sectionPaint)
                    y = drawTableHeader(canvas, MARGIN + 22f)
                }
                if (idx % 2 == 1) {
                    fillPaint.color = COLOR_CARD_BG
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowH, fillPaint)
                }
                val midCy = y + (rowH / 2f)
                val ty = midCy + 3.5f
                cellBold.color = if (entry.rank <= 3) COLOR_GOLD else COLOR_TEXT_DARK
                drawCenteredText(canvas, "#${entry.rank}", colRankX, ty, cellBold)
                canvas.drawText(truncate(entry.student.rollNumber, 8), colRollX, ty, cellPaint)

                // Student Portrait next to name
                PhotoUtils.drawStudentAvatarOnCanvas(
                    canvas = canvas,
                    student = entry.student,
                    cx = colNameX + rowPhotoR,
                    cy = midCy,
                    radius = rowPhotoR,
                    borderColor = if (entry.rank <= 3) COLOR_GOLD else COLOR_PRIMARY,
                    borderWidth = if (entry.rank <= 3) 1.3f else 0.9f,
                    decodedCache = photoCache
                )
                cellBold.color = COLOR_TEXT_DARK
                canvas.drawText(truncate(entry.student.name, 25), colNameX + (rowPhotoR * 2f) + 7f, ty, cellBold)
                drawCenteredText(canvas, "${entry.marks}/${entry.maxMarks}", colMarksX, ty, cellPaint)
                drawCenteredText(canvas, "${entry.percentage}%", colPctX, ty, cellBold)
                drawCenteredText(canvas, entry.grade, colGradeX, ty, cellBold)
                cellBold.color = if (entry.passed) COLOR_PASS else COLOR_FAIL
                drawCenteredText(canvas, if (entry.passed) "PASS" else "FAIL", colStatusX, ty, cellBold)
                canvas.drawLine(MARGIN, y + rowH, PAGE_W - MARGIN, y + rowH, dividerPaint)
                y += rowH
            }
        }

        drawFooter(canvas, pageNum)
        document.finishPage(page)
    }

    private fun drawCircularBitmap(canvas: Canvas, bmp: Bitmap, cx: Float, cy: Float, radius: Float) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE }
        canvas.drawCircle(cx, cy, radius + 1.5f, bg)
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
    }

    private fun decodeBase64Bitmap(thumb: String): Bitmap? {
        if (thumb.isBlank()) return null
        return runCatching {
            val pure = thumb.substringAfter(",", thumb)
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun makeTextPaint(sizePt: Float, colorInt: Int, bold: Boolean): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = sizePt
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun drawCenteredText(canvas: Canvas, text: String, cx: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, cx - w / 2f, baselineY, paint)
    }

    private fun truncate(text: String, maxLen: Int): String =
        if (text.length <= maxLen) text else text.take(maxLen - 1).trimEnd() + "…"
}
