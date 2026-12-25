package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.AttendanceStatus
import com.example.data.model.ReportTimeframe
import com.example.ui.HaajiriAnalytics
import com.example.ui.MonthlyReportBucket
import com.example.ui.PeriodAnalyticsReport
import com.example.ui.StudentAchievement
import com.example.ui.StudentPeriodReport
import java.io.OutputStream
import java.util.Locale
import kotlin.math.max

enum class PdfReportFormat(val label: String, val description: String) {
    NORMAL("Normal", "Parent-friendly summary + month-wise totals"),
    REGISTER_SHEET("Register Sheet", "Classic day-by-day (1–31) P/A/L/H register")
}

/**
 * Generates crisp, multi-page A4 PDF attendance reports in two parent-friendly formats:
 * 1. NORMAL (A4 Portrait): Full wrapped student names, full-period Working Days, clear Present
 *    & Absent counts, Top Active Students & Achievements spotlight, plus complete Month-by-Month pages for 3-Month / Custom / Yearly reports.
 * 2. REGISTER_SHEET (A4 Landscape): Full day-by-day register grid (1..31) with colored P/A/L/H cells,
 *    auto-split into per-month register sheets for multi-month & yearly ranges + Overall Summary page.
 */
object PdfReportGenerator {
    private const val PORTRAIT_W = 595
    private const val PORTRAIT_H = 842
    private const val LANDSCAPE_W = 842
    private const val LANDSCAPE_H = 595
    private const val MARGIN = 32f

    // Palette
    private val COLOR_INDIGO = Color.parseColor("#4F46E5")
    private val COLOR_INDIGO_DARK = Color.parseColor("#312E81")
    private val COLOR_INDIGO_LIGHT = Color.parseColor("#EEF2FF")
    private val COLOR_INDIGO_SUB = Color.parseColor("#E0E7FF")
    private val COLOR_CARD_BG = Color.parseColor("#F8FAFC")
    private val COLOR_CARD_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_ALT_ROW = Color.parseColor("#F8FAFC")
    private val COLOR_DIVIDER = Color.parseColor("#E2E8F0")
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")
    private val COLOR_TEXT_BODY = Color.parseColor("#1E293B")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_PRESENT = Color.parseColor("#047857")
    private val COLOR_PRESENT_BG = Color.parseColor("#D1FAE5")
    private val COLOR_ABSENT = Color.parseColor("#DC2626")
    private val COLOR_ABSENT_BG = Color.parseColor("#FEE2E2")
    private val COLOR_LATE = Color.parseColor("#B45309")
    private val COLOR_LATE_BG = Color.parseColor("#FEF3C7")
    private val COLOR_LEAVE = Color.parseColor("#0284C7")
    private val COLOR_LEAVE_BG = Color.parseColor("#E0F2FE")
    private val COLOR_HOLIDAY = Color.parseColor("#4338CA")
    private val COLOR_HOLIDAY_BG = Color.parseColor("#E0E7FF")
    private val COLOR_GOLD = Color.parseColor("#B45309")
    private val COLOR_GOLD_BG = Color.parseColor("#FFFBEB")
    private val COLOR_GOLD_BORDER = Color.parseColor("#FCD34D")

    fun writeReportPdf(
        outputStream: OutputStream,
        report: PeriodAnalyticsReport,
        classFilter: String?,
        format: PdfReportFormat = PdfReportFormat.NORMAL
    ) {
        val document = PdfDocument()
        val photoCache = HashMap<String, android.graphics.Bitmap?>()
        try {
            when (format) {
                PdfReportFormat.NORMAL -> buildNormalReportPdf(document, report, classFilter, photoCache)
                PdfReportFormat.REGISTER_SHEET -> buildRegisterSheetPdf(document, report, classFilter, photoCache)
            }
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

    // =========================================================================
    // FORMAT 1: NORMAL (PARENT-FRIENDLY SUMMARY + MULTI-MONTH FULL BREAKDOWN)
    // =========================================================================

    private fun buildNormalReportPdf(
        document: PdfDocument,
        report: PeriodAnalyticsReport,
        classFilter: String?,
        photoCache: MutableMap<String, android.graphics.Bitmap?>
    ) {
        val pageW = PORTRAIT_W
        val pageH = PORTRAIT_H
        val contentW = pageW - MARGIN * 2
        val footerLimitY = pageH - 46f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = COLOR_CARD_BORDER
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 0.8f
        }
        val titlePaint = makeTextPaint(19f, Color.WHITE, bold = true)
        val subtitlePaint = makeTextPaint(10.5f, COLOR_INDIGO_SUB, bold = false)
        val sectionPaint = makeTextPaint(12.5f, COLOR_TEXT_DARK, bold = true)
        val kpiValuePaint = makeTextPaint(17f, COLOR_TEXT_DARK, bold = true)
        val kpiLabelPaint = makeTextPaint(8.8f, COLOR_TEXT_MUTED, bold = false)
        val kpiSubPaint = makeTextPaint(8.2f, COLOR_INDIGO_DARK, bold = false)
        val legendPaint = makeTextPaint(8.8f, COLOR_TEXT_BODY, bold = false)
        val headerTextPaint = makeTextPaint(9.2f, COLOR_INDIGO_DARK, bold = true)
        val cellNamePaint = makeTextPaint(9.8f, COLOR_TEXT_DARK, bold = true)
        val cellPaint = makeTextPaint(9.4f, COLOR_TEXT_BODY, bold = false)
        val cellBoldPaint = makeTextPaint(9.6f, COLOR_TEXT_DARK, bold = true)
        val footerPaint = makeTextPaint(8.2f, COLOR_TEXT_MUTED, bold = false)

        // Generous column layout across 531pt content width (Name gets 175pt with auto multi-line wrap!)
        val colRollX = MARGIN + 6f
        val colNameX = MARGIN + 48f
        val colNameW = 174f
        val colClassX = MARGIN + 228f
        val colClassW = 78f
        val colPresentX = MARGIN + 324f // centered
        val colAbsentX = MARGIN + 368f  // centered
        val colLateX = MARGIN + 408f    // centered
        val colWorkX = MARGIN + 454f    // centered
        val colRateX = MARGIN + 502f    // centered

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas

        fun drawPortraitFooter(c: Canvas, num: Int) {
            c.drawLine(MARGIN, pageH - 34f, pageW - MARGIN, pageH - 34f, dividerPaint)
            c.drawText(
                "Haajiri Attendance Report  •  ${report.periodLabel}",
                MARGIN,
                pageH - 20f,
                footerPaint
            )
            val pText = "Page $num"
            c.drawText(pText, pageW - MARGIN - footerPaint.measureText(pText), pageH - 20f, footerPaint)
        }

        fun startNextPortraitPage(continuationTitle: String): Float {
            drawPortraitFooter(canvas, pageNum)
            document.finishPage(page)
            pageNum++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            canvas.drawText(continuationTitle, MARGIN, MARGIN + 14f, sectionPaint)
            return MARGIN + 24f
        }

        fun drawStudentTableHeader(c: Canvas, startY: Float): Float {
            fillPaint.color = COLOR_INDIGO_LIGHT
            c.drawRoundRect(RectF(MARGIN, startY, pageW - MARGIN, startY + 26f), 6f, 6f, fillPaint)
            val ty = startY + 16.5f
            c.drawText("Roll", colRollX, ty, headerTextPaint)
            c.drawText("Student Name", colNameX, ty, headerTextPaint)
            c.drawText("Class", colClassX, ty, headerTextPaint)
            drawCenteredText(c, "Present", colPresentX, ty, headerTextPaint)
            drawCenteredText(c, "Absent", colAbsentX, ty, headerTextPaint)
            drawCenteredText(c, "Late", colLateX, ty, headerTextPaint)
            drawCenteredText(c, "Work Days", colWorkX, ty, headerTextPaint)
            drawCenteredText(c, "Rate", colRateX, ty, headerTextPaint)
            return startY + 28f
        }

        fun drawStudentRows(
            rows: List<StudentPeriodReport>,
            workingDaysInSection: Int,
            startY: Float,
            continuationHeader: String
        ): Float {
            var y = drawStudentTableHeader(canvas, startY)
            if (rows.isEmpty()) {
                canvas.drawText("No student records found for this period.", MARGIN + 10f, y + 18f, cellPaint)
                return y + 32f
            }

            val badgeSubPaint = makeTextPaint(7.6f, COLOR_GOLD, bold = true)
            val photoRadius = 9.5f
            val photoCx = colNameX + photoRadius
            val nameTextX = colNameX + (photoRadius * 2f) + 6f
            val nameTextW = (colNameW - (photoRadius * 2f) - 6f).coerceAtLeast(80f)
            rows.forEachIndexed { idx, row ->
                val nameLayout = createWrappedLayout(row.student.name.ifBlank { "Unnamed Student" }, cellNamePaint, nameTextW.toInt())
                val classLayout = createWrappedLayout(row.student.className.ifBlank { "—" }, cellPaint, colClassW.toInt())
                val badgeLine = buildString {
                    row.achievementTier?.let { append("★ ${it.badgeLabel}") }
                    if (row.currentStreak >= 3) {
                        if (isNotEmpty()) append(" • ")
                        append("${row.currentStreak}d streak")
                    }
                }
                val nameExtraH = if (badgeLine.isNotEmpty()) 11f else 0f
                val textBlockH = max(nameLayout.height + nameExtraH, classLayout.height.toFloat())
                val rowH = max(28f, textBlockH + 12f)

                if (y + rowH > footerLimitY) {
                    y = startNextPortraitPage(continuationHeader)
                    y = drawStudentTableHeader(canvas, y)
                }

                if (idx % 2 == 1) {
                    fillPaint.color = COLOR_ALT_ROW
                    canvas.drawRect(MARGIN, y, pageW - MARGIN, y + rowH, fillPaint)
                }

                val midBaseline = y + (rowH / 2f) + 3.5f
                canvas.drawText(truncateEllipsis(row.student.rollNumber, 7), colRollX, midBaseline, cellPaint)

                // Student portrait avatar (or initials badge)
                PhotoUtils.drawStudentAvatarOnCanvas(
                    canvas = canvas,
                    student = row.student,
                    cx = photoCx,
                    cy = y + (rowH / 2f),
                    radius = photoRadius,
                    borderColor = if (row.achievementTier != null) COLOR_GOLD else COLOR_INDIGO,
                    borderWidth = if (row.achievementTier != null) 1.3f else 0.9f,
                    decodedCache = photoCache
                )

                // Draw full wrapped student name + optional inline Achievement / Streak badge
                val nameTop = y + (rowH - (nameLayout.height + nameExtraH)) / 2f
                canvas.save()
                canvas.translate(nameTextX, nameTop)
                nameLayout.draw(canvas)
                canvas.restore()
                if (badgeLine.isNotEmpty()) {
                    canvas.drawText(badgeLine, nameTextX, nameTop + nameLayout.height + 9f, badgeSubPaint)
                }

                // Draw wrapped class name cleanly
                canvas.save()
                canvas.translate(colClassX, y + (rowH - classLayout.height) / 2f)
                classLayout.draw(canvas)
                canvas.restore()

                cellBoldPaint.color = COLOR_PRESENT
                drawCenteredText(canvas, row.present.toString(), colPresentX, midBaseline, cellBoldPaint)

                cellBoldPaint.color = COLOR_ABSENT
                drawCenteredText(canvas, row.absent.toString(), colAbsentX, midBaseline, cellBoldPaint)

                cellBoldPaint.color = COLOR_LATE
                drawCenteredText(canvas, row.late.toString(), colLateX, midBaseline, cellBoldPaint)

                // Show Marked / Working Days so parents see full month working days clearly (e.g., 24/30)
                cellPaint.color = COLOR_TEXT_BODY
                val daysLabel = if (workingDaysInSection > 0) "${row.total}/$workingDaysInSection" else row.total.toString()
                drawCenteredText(canvas, daysLabel, colWorkX, midBaseline, cellPaint)

                cellBoldPaint.color = when {
                    row.total == 0 -> COLOR_TEXT_MUTED
                    row.percentage >= 80 -> COLOR_PRESENT
                    row.percentage >= 60 -> COLOR_LATE
                    else -> COLOR_ABSENT
                }
                val pctStr = if (row.total == 0) "—" else "${row.percentage}%"
                drawCenteredText(canvas, pctStr, colRateX, midBaseline, cellBoldPaint)
                cellBoldPaint.color = COLOR_TEXT_DARK

                canvas.drawLine(MARGIN, y + rowH, pageW - MARGIN, y + rowH, dividerPaint)
                y += rowH
            }
            return y
        }

        // --- Page 1 Header Banner ---
        fillPaint.color = COLOR_INDIGO
        canvas.drawRoundRect(RectF(MARGIN, MARGIN, pageW - MARGIN, MARGIN + 84f), 14f, 14f, fillPaint)
        canvas.drawText("Haajiri — Attendance Report", MARGIN + 16f, MARGIN + 30f, titlePaint)
        val filterDesc = classFilter?.let { "Class: $it" } ?: "All Classes"
        canvas.drawText(
            "${report.timeframe.label} Summary  •  ${report.periodLabel}  •  $filterDesc",
            MARGIN + 16f,
            MARGIN + 50f,
            subtitlePaint
        )
        val rangeDesc = if (report.startIso.isNotBlank() && report.endIso.isNotBlank()) {
            "Period: ${DateUtils.formatMediumDate(report.startIso)} to ${DateUtils.formatMediumDate(report.endIso)}  •  Generated ${DateUtils.formatTimestamp(System.currentTimeMillis())}"
        } else {
            "Generated on ${DateUtils.formatTimestamp(System.currentTimeMillis())}"
        }
        canvas.drawText(rangeDesc, MARGIN + 16f, MARGIN + 68f, subtitlePaint)

        var y = MARGIN + 98f

        // --- 4 KPI Cards (Full Period Working Days!) ---
        val gap = 10f
        val cardW = (contentW - gap * 3) / 4f
        val cardH = 62f
        val kpis = listOf(
            Quad("${report.overallPercentage}%", "Overall Attendance", "${report.studentReports.size} Students", COLOR_INDIGO),
            Quad(
                "${report.workingDaysInPeriod}",
                "Working Days",
                "${report.workingDaysRecorded} Marked • ${report.holidayCount} Holidays",
                COLOR_TEXT_DARK
            ),
            Quad("${report.totalPresent}", "Total Present", "Avg ${String.format(Locale.getDefault(), "%.1f", report.averagePresent)} / day", COLOR_PRESENT),
            Quad("${report.totalAbsent}", "Total Absent", "Avg ${String.format(Locale.getDefault(), "%.1f", report.averageAbsent)} / day", COLOR_ABSENT)
        )

        kpis.forEachIndexed { idx, kpi ->
            val left = MARGIN + idx * (cardW + gap)
            val rect = RectF(left, y, left + cardW, y + cardH)
            fillPaint.color = COLOR_CARD_BG
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
            kpiValuePaint.color = kpi.accentColor
            canvas.drawText(kpi.value, left + 10f, y + 25f, kpiValuePaint)
            canvas.drawText(kpi.label, left + 10f, y + 40f, kpiLabelPaint)
            canvas.drawText(kpi.subLabel, left + 10f, y + 53f, kpiSubPaint)
        }
        y += cardH + 12f

        // Parent-friendly Legend Strip
        fillPaint.color = COLOR_INDIGO_LIGHT
        canvas.drawRoundRect(RectF(MARGIN, y, pageW - MARGIN, y + 24f), 8f, 8f, fillPaint)
        canvas.drawText(
            "Total Days: ${report.totalPeriodDays}   •   Working Days: ${report.workingDaysInPeriod}   •   Holidays: ${report.holidayCount}   •   Late: ${report.totalLate}   •   Work Days = Marked / Working",
            MARGIN + 10f,
            y + 15.5f,
            legendPaint
        )
        y += 34f

        // --- Top Active Students & Achievements Spotlight Box ---
        val topStars = report.topAchievements.take(5)
        if (topStars.isNotEmpty()) {
            val rowH = 25f
            val boxH = 30f + topStars.size * rowH + 8f
            if (y + boxH > footerLimitY) {
                y = startNextPortraitPage("Top Active Students & Achievements — ${report.periodLabel}")
            }
            val starRect = RectF(MARGIN, y, pageW - MARGIN, y + boxH)
            fillPaint.color = COLOR_GOLD_BG
            canvas.drawRoundRect(starRect, 10f, 10f, fillPaint)
            val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.0f
                color = COLOR_GOLD_BORDER
            }
            canvas.drawRoundRect(starRect, 10f, 10f, goldStroke)

            val starHeaderPaint = makeTextPaint(10.5f, COLOR_GOLD, bold = true)
            canvas.drawText(
                "★ Active Star Performers & Achievements (${report.periodLabel})",
                MARGIN + 12f,
                y + 19f,
                starHeaderPaint
            )

            var rowTop = y + 28f
            topStars.forEachIndexed { rankIdx, item ->
                val centerY = rowTop + (rowH / 2f)
                val baselineY = centerY + 3.5f
                PhotoUtils.drawStudentAvatarOnCanvas(
                    canvas = canvas,
                    student = item.student,
                    cx = MARGIN + 22f,
                    cy = centerY,
                    radius = 9.5f,
                    borderColor = COLOR_GOLD,
                    borderWidth = 1.3f,
                    decodedCache = photoCache
                )
                val streakPart = if (item.currentStreak >= 2) "  •  ${item.currentStreak}-day streak" else ""
                val leftText = "#${rankIdx + 1}  ${truncateEllipsis(item.student.name, 23)} (${truncateEllipsis(item.student.className, 12)})"
                val rightText = "${item.tier.badgeLabel}  •  ${item.percentage}% (${item.presentDays}/${item.totalMarkedDays}d)$streakPart"
                canvas.drawText(leftText, MARGIN + 38f, baselineY, cellNamePaint)
                cellBoldPaint.color = COLOR_PRESENT
                val rightW = cellBoldPaint.measureText(rightText)
                canvas.drawText(rightText, pageW - MARGIN - 12f - rightW, baselineY, cellBoldPaint)
                cellBoldPaint.color = COLOR_TEXT_DARK
                rowTop += rowH
            }
            y += boxH + 16f
        } else {
            y += 4f
        }

        // --- Class-Wise Attendance Comparison (when 2+ classes are present) ---
        if (report.classComparisons.size >= 2) {
            val compHeaderH = 24f
            val compRowH = 21f
            val neededH = 28f + compHeaderH + (report.classComparisons.size.coerceAtMost(6) * compRowH) + 12f
            if (y + neededH > footerLimitY) {
                y = startNextPortraitPage("Class-Wise Attendance Comparison — ${report.periodLabel}")
            } else {
                canvas.drawText("Class-Wise Attendance Comparison (${report.periodLabel})", MARGIN, y, sectionPaint)
                y += 10f
            }

            val ccRankX = MARGIN + 16f
            val ccClassX = MARGIN + 40f
            val ccStuX = MARGIN + 245f
            val ccPresX = MARGIN + 320f
            val ccAbsX = MARGIN + 390f
            val ccMarkX = MARGIN + 448f
            val ccPctX = MARGIN + 502f

            fillPaint.color = COLOR_INDIGO_LIGHT
            canvas.drawRoundRect(RectF(MARGIN, y, pageW - MARGIN, y + compHeaderH), 6f, 6f, fillPaint)
            val hty = y + 15.5f
            drawCenteredText(canvas, "#", ccRankX, hty, headerTextPaint)
            canvas.drawText("Class / Batch", ccClassX, hty, headerTextPaint)
            drawCenteredText(canvas, "Students", ccStuX, hty, headerTextPaint)
            drawCenteredText(canvas, "Attended", ccPresX, hty, headerTextPaint)
            drawCenteredText(canvas, "Absent", ccAbsX, hty, headerTextPaint)
            drawCenteredText(canvas, "Total", ccMarkX, hty, headerTextPaint)
            drawCenteredText(canvas, "Rate", ccPctX, hty, headerTextPaint)
            y += compHeaderH + 2f

            report.classComparisons.forEachIndexed { cIdx, cls ->
                if (y + compRowH > footerLimitY) {
                    y = startNextPortraitPage("Class-Wise Attendance Comparison (cont.)")
                }
                if (cIdx % 2 == 1) {
                    fillPaint.color = COLOR_ALT_ROW
                    canvas.drawRect(MARGIN, y, pageW - MARGIN, y + compRowH, fillPaint)
                }
                val rty = y + 14f
                val absentCnt = (cls.totalMarked - cls.presentCount).coerceAtLeast(0)
                cellBoldPaint.color = if (cIdx == 0) COLOR_GOLD else COLOR_TEXT_MUTED
                drawCenteredText(canvas, "#${cIdx + 1}", ccRankX, rty, cellBoldPaint)
                cellBoldPaint.color = COLOR_TEXT_DARK
                val clsLabel = if (cIdx == 0) "★ ${truncateEllipsis(cls.className, 26)}" else truncateEllipsis(cls.className, 28)
                canvas.drawText(clsLabel, ccClassX, rty, cellNamePaint)
                drawCenteredText(canvas, cls.studentCount.toString(), ccStuX, rty, cellPaint)
                cellBoldPaint.color = COLOR_PRESENT
                drawCenteredText(canvas, cls.presentCount.toString(), ccPresX, rty, cellBoldPaint)
                cellBoldPaint.color = COLOR_ABSENT
                drawCenteredText(canvas, absentCnt.toString(), ccAbsX, rty, cellBoldPaint)
                drawCenteredText(canvas, cls.totalMarked.toString(), ccMarkX, rty, cellPaint)
                cellBoldPaint.color = when {
                    cls.totalMarked == 0 -> COLOR_TEXT_MUTED
                    cls.attendanceRate >= 80 -> COLOR_PRESENT
                    cls.attendanceRate >= 60 -> COLOR_LATE
                    else -> COLOR_ABSENT
                }
                drawCenteredText(canvas, if (cls.totalMarked == 0) "—" else "${cls.attendanceRate}%", ccPctX, rty, cellBoldPaint)
                cellBoldPaint.color = COLOR_TEXT_DARK
                canvas.drawLine(MARGIN, y + compRowH, pageW - MARGIN, y + compRowH, dividerPaint)
                y += compRowH
            }
            y += 16f
        }

        // --- Main Student-Wise Breakdown ---
        if (y + 64f > footerLimitY) {
            y = startNextPortraitPage("Student-Wise Attendance Summary (${report.periodLabel})")
        } else {
            canvas.drawText("Student-Wise Attendance Summary (${report.periodLabel})", MARGIN, y, sectionPaint)
            y += 10f
        }
        y = drawStudentRows(
            rows = report.studentReports,
            workingDaysInSection = report.workingDaysInPeriod,
            startY = y,
            continuationHeader = "Student-Wise Attendance Summary (cont.) — ${report.periodLabel}"
        )

        // --- Multi-Month Complete Breakdown (Automatically added for 3-Month / Custom / Yearly reports!) ---
        val monthlyBuckets = HaajiriAnalytics.buildMonthlyBuckets(report)
        if (monthlyBuckets.size > 1) {
            // 1. Month-by-Month Overview Table
            y += 22f
            if (y + 90f > footerLimitY) {
                y = startNextPortraitPage("Month-by-Month Attendance Overview — ${report.periodLabel}")
            } else {
                canvas.drawText("Month-by-Month Overview (${monthlyBuckets.size} Months)", MARGIN, y, sectionPaint)
                y += 10f
            }

            val mMonthX = MARGIN + 8f
            val mDaysX = MARGIN + 178f
            val mChuttiX = MARGIN + 230f
            val mWorkX = MARGIN + 284f
            val mMarkX = MARGIN + 336f
            val mPresX = MARGIN + 386f
            val mAbsX = MARGIN + 432f
            val mLateX = MARGIN + 472f
            val mPctX = MARGIN + 510f

            fun drawMonthSummaryHeader(c: Canvas, sy: Float): Float {
                fillPaint.color = COLOR_INDIGO_LIGHT
                c.drawRoundRect(RectF(MARGIN, sy, pageW - MARGIN, sy + 24f), 6f, 6f, fillPaint)
                val ty = sy + 15.5f
                c.drawText("Month", mMonthX, ty, headerTextPaint)
                drawCenteredText(c, "Days", mDaysX, ty, headerTextPaint)
                drawCenteredText(c, "Holidays", mChuttiX, ty, headerTextPaint)
                drawCenteredText(c, "Work", mWorkX, ty, headerTextPaint)
                drawCenteredText(c, "Marked", mMarkX, ty, headerTextPaint)
                drawCenteredText(c, "P", mPresX, ty, headerTextPaint)
                drawCenteredText(c, "A", mAbsX, ty, headerTextPaint)
                drawCenteredText(c, "L", mLateX, ty, headerTextPaint)
                drawCenteredText(c, "Rate", mPctX, ty, headerTextPaint)
                return sy + 26f
            }

            y = drawMonthSummaryHeader(canvas, y)
            monthlyBuckets.forEachIndexed { idx, bucket ->
                val rowH = 23f
                if (y + rowH > footerLimitY) {
                    y = startNextPortraitPage("Month-by-Month Overview (cont.)")
                    y = drawMonthSummaryHeader(canvas, y)
                }
                if (idx % 2 == 1) {
                    fillPaint.color = COLOR_ALT_ROW
                    canvas.drawRect(MARGIN, y, pageW - MARGIN, y + rowH, fillPaint)
                }
                val ty = y + 15f
                canvas.drawText(bucket.monthLabel, mMonthX, ty, cellNamePaint)
                drawCenteredText(canvas, bucket.totalDays.toString(), mDaysX, ty, cellPaint)
                drawCenteredText(canvas, bucket.holidayCount.toString(), mChuttiX, ty, cellPaint)
                drawCenteredText(canvas, bucket.workingDays.toString(), mWorkX, ty, cellBoldPaint)
                drawCenteredText(canvas, bucket.markedDays.toString(), mMarkX, ty, cellPaint)

                cellBoldPaint.color = COLOR_PRESENT
                drawCenteredText(canvas, bucket.totalPresent.toString(), mPresX, ty, cellBoldPaint)
                cellBoldPaint.color = COLOR_ABSENT
                drawCenteredText(canvas, bucket.totalAbsent.toString(), mAbsX, ty, cellBoldPaint)
                cellBoldPaint.color = COLOR_LATE
                drawCenteredText(canvas, bucket.totalLate.toString(), mLateX, ty, cellBoldPaint)
                cellBoldPaint.color = if (bucket.markedDays == 0) COLOR_TEXT_MUTED else COLOR_INDIGO
                drawCenteredText(canvas, if (bucket.markedDays == 0) "—" else "${bucket.overallPercentage}%", mPctX, ty, cellBoldPaint)
                cellBoldPaint.color = COLOR_TEXT_DARK

                canvas.drawLine(MARGIN, y + rowH, pageW - MARGIN, y + rowH, dividerPaint)
                y += rowH
            }

            // 2. Per-Month Detailed Student Tables (every month that has records, or all months if <= 4 months)
            val bucketsToDetail = if (monthlyBuckets.size <= 4) {
                monthlyBuckets
            } else {
                monthlyBuckets.filter { it.markedDays > 0 || it.holidayCount > 0 }.ifEmpty { monthlyBuckets }
            }

            val monthGoldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                color = COLOR_GOLD_BORDER
            }
            val monthStarTitlePaint = makeTextPaint(9.2f, COLOR_GOLD, bold = true)
            val monthStarBodyPaint = makeTextPaint(8.6f, COLOR_TEXT_DARK, bold = false)

            bucketsToDetail.forEach { bucket ->
                y = startNextPortraitPage(
                    "${bucket.monthLabel} — Working Days: ${bucket.workingDays} (Marked: ${bucket.markedDays}, Holidays: ${bucket.holidayCount})"
                )
                if (bucket.topAchievements.isNotEmpty()) {
                    val mStars = bucket.topAchievements.take(3)
                    val summaryLine = mStars.mapIndexed { idx, item ->
                        "#${idx + 1} ${truncateEllipsis(item.student.name, 18)} (${item.tier.badgeLabel}, ${item.percentage}%)"
                    }.joinToString("  •  ")
                    val stripH = 26f
                    val stripRect = RectF(MARGIN, y, pageW - MARGIN, y + stripH)
                    fillPaint.color = COLOR_GOLD_BG
                    canvas.drawRoundRect(stripRect, 7f, 7f, fillPaint)
                    canvas.drawRoundRect(stripRect, 7f, 7f, monthGoldStroke)
                    val prefix = "★ Active Stars: "
                    canvas.drawText(prefix, MARGIN + 10f, y + 16.5f, monthStarTitlePaint)
                    val prefixW = monthStarTitlePaint.measureText(prefix)
                    canvas.drawText(
                        truncateEllipsis(summaryLine, 84),
                        MARGIN + 10f + prefixW,
                        y + 16.5f,
                        monthStarBodyPaint
                    )
                    y += stripH + 8f
                } else {
                    y += 4f
                }
                y = drawStudentRows(
                    rows = bucket.studentReports,
                    workingDaysInSection = bucket.workingDays,
                    startY = y,
                    continuationHeader = "${bucket.monthLabel} (cont.) — Working Days: ${bucket.workingDays}"
                )
            }
        }

        drawPortraitFooter(canvas, pageNum)
        document.finishPage(page)
    }

    // =========================================================================
    // FORMAT 2: REGISTER SHEET (CLASSIC DAY-BY-DAY 1..31 GRID IN A4 LANDSCAPE)
    // =========================================================================

    private fun buildRegisterSheetPdf(
        document: PdfDocument,
        report: PeriodAnalyticsReport,
        classFilter: String?,
        photoCache: MutableMap<String, android.graphics.Bitmap?>
    ) {
        val pageW = LANDSCAPE_W
        val pageH = LANDSCAPE_H
        val contentW = pageW - MARGIN * 2
        val footerLimitY = pageH - 42f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
            color = COLOR_CARD_BORDER
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 0.8f
        }

        val bannerTitlePaint = makeTextPaint(15.5f, Color.WHITE, bold = true)
        val bannerSubPaint = makeTextPaint(9.5f, COLOR_INDIGO_SUB, bold = false)
        val headerPaint = makeTextPaint(7.8f, COLOR_INDIGO_DARK, bold = true)
        val headerDayPaint = makeTextPaint(7.2f, COLOR_INDIGO_DARK, bold = true)
        val studentNamePaint = makeTextPaint(8.6f, COLOR_TEXT_DARK, bold = true)
        val studentMetaPaint = makeTextPaint(7.0f, COLOR_TEXT_MUTED, bold = false)
        val cellStatusPaint = makeTextPaint(7.8f, COLOR_TEXT_DARK, bold = true)
        val totalBoldPaint = makeTextPaint(8.0f, COLOR_TEXT_DARK, bold = true)
        val legendPaint = makeTextPaint(8.2f, COLOR_TEXT_BODY, bold = false)
        val footerPaint = makeTextPaint(8.0f, COLOR_TEXT_MUTED, bold = false)

        val filterDesc = classFilter?.let { "Class: $it" } ?: "All Classes"

        // Build Register Sections:
        // - Weekly: 1 section with all 7 dates (capped cell width + Class column so cells never stretch awkwardly)
        // - Monthly / 3-Month / Custom / Yearly: 1 uniform full-month (1..28/30/31) Register Sheet per calendar month!
        val sections: List<RegisterSection> = if (report.timeframe == ReportTimeframe.WEEKLY) {
            val dates = report.registerDates.ifEmpty { DateUtils.datesBetween(report.startIso, report.endIso, 7) }
            val holidayCnt = dates.count { it in report.holidayDateMap }
            val workDays = (dates.size - holidayCnt).coerceAtLeast(0)
            listOf(
                RegisterSection(
                    title = "Weekly Register — ${report.periodLabel}",
                    subtitle = "$filterDesc  •  Total Days: ${dates.size}  •  Working Days: $workDays  •  Holidays: $holidayCnt",
                    dates = dates,
                    activeDates = dates.toHashSet(),
                    workingDays = workDays,
                    showWeekday = true,
                    studentReports = report.studentReports,
                    topAchievements = report.topAchievements
                )
            )
        } else {
            val buckets = HaajiriAnalytics.buildMonthlyBuckets(report)
            buckets.map { b ->
                val parts = b.dates.firstOrNull()?.take(7)?.split("-").orEmpty()
                val year = parts.getOrNull(0)?.toIntOrNull()
                val monthOneBased = parts.getOrNull(1)?.toIntOrNull()
                val fullMonthDates = if (year != null && monthOneBased != null && monthOneBased in 1..12) {
                    DateUtils.daysInMonth(year, monthOneBased - 1)
                } else {
                    b.dates
                }
                val activeSet = b.dates.toHashSet()
                val isPartialMonth = b.dates.size < fullMonthDates.size && b.dates.isNotEmpty()
                val subtitle = if (isPartialMonth) {
                    val rangeText = "${DateUtils.formatShortDayMonth(b.dates.first())} – ${DateUtils.formatShortDayMonth(b.dates.last())}"
                    "$filterDesc  •  Selected: $rangeText (${b.totalDays} days)  •  Working: ${b.workingDays}  •  Marked: ${b.markedDays}  •  Holidays: ${b.holidayCount}"
                } else {
                    "$filterDesc  •  Total Days: ${b.totalDays}  •  Working Days: ${b.workingDays}  •  Marked: ${b.markedDays}  •  Holidays: ${b.holidayCount}"
                }
                RegisterSection(
                    title = "${b.monthLabel} — Attendance Register Sheet",
                    subtitle = subtitle,
                    dates = fullMonthDates,
                    activeDates = activeSet,
                    workingDays = b.workingDays,
                    showWeekday = false,
                    studentReports = b.studentReports,
                    topAchievements = b.topAchievements
                )
            }
        }

        var pageNum = 0

        fun drawLandscapeFooter(c: Canvas, sectionTitle: String, num: Int) {
            c.drawLine(MARGIN, pageH - 30f, pageW - MARGIN, pageH - 30f, dividerPaint)
            c.drawText("Haajiri Register Sheet  •  $sectionTitle", MARGIN, pageH - 16f, footerPaint)
            val pText = "Page $num"
            c.drawText(pText, pageW - MARGIN - footerPaint.measureText(pText), pageH - 16f, footerPaint)
        }

        sections.forEach { section ->
            val dates = section.dates
            val dayCount = dates.size.coerceAtLeast(1)

            // Balanced column sizing: Weekly gets a wider Student Name + Class column & capped day width;
            // Monthly/Multi-Month always renders the full 1..28/30/31 calendar grid with crisp uniform cells!
            val rollColW = 34f
            val showClassCol = section.showWeekday && dayCount <= 10
            val classColW = if (showClassCol) 110f else 0f
            val summaryColW = if (showClassCol) 30f else 24f // P, A, L
            val pctColW = if (showClassCol) 42f else 34f     // %
            val totalRightW = summaryColW * 3 + pctColW
            val baseNameW = if (showClassCol) 196f else 142f
            val rawDayAreaW = contentW - rollColW - baseNameW - classColW - totalRightW
            val maxDayColW = if (showClassCol) 48f else 24f
            val dayColW = (rawDayAreaW / dayCount).coerceAtMost(maxDayColW)
            // Give any leftover width cleanly to Student Name (never stretching day cells into huge bars)
            val usedWithoutExtraName = rollColW + baseNameW + classColW + (dayColW * dayCount) + totalRightW
            val nameColW = baseNameW + (contentW - usedWithoutExtraName).coerceAtLeast(0f)
            val tableRight = MARGIN + rollColW + nameColW + classColW + (dayColW * dayCount) + totalRightW

            val students = section.studentReports
            var studentIndex = 0
            var partIndex = 0

            do {
                pageNum++
                val page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                val canvas = page.canvas

                // Top Banner
                fillPaint.color = COLOR_INDIGO
                canvas.drawRoundRect(RectF(MARGIN, MARGIN, pageW - MARGIN, MARGIN + 52f), 10f, 10f, fillPaint)
                val titleSuffix = if (partIndex > 0) " (cont.)" else ""
                canvas.drawText("${section.title}$titleSuffix", MARGIN + 14f, MARGIN + 22f, bannerTitlePaint)
                canvas.drawText(section.subtitle, MARGIN + 14f, MARGIN + 40f, bannerSubPaint)

                // Parent-friendly Legend Row
                val legendY = MARGIN + 60f
                fillPaint.color = COLOR_INDIGO_LIGHT
                canvas.drawRoundRect(RectF(MARGIN, legendY, pageW - MARGIN, legendY + 20f), 6f, 6f, fillPaint)
                canvas.drawText(
                    "Legend:   P = Present    •    A = Absent    •    L = Late    •    H = Holiday    •    ★ = Active Star Performer    •    · = Not Marked / Outside Range",
                    MARGIN + 10f,
                    legendY + 13.5f,
                    legendPaint
                )

                var y = legendY + 26f

                // Active Star Performers & Achievements Strip on EVERY Register Sheet!
                if (partIndex == 0 && section.topAchievements.isNotEmpty()) {
                    val starBoxRect = RectF(MARGIN, y, pageW - MARGIN, y + 22f)
                    fillPaint.color = COLOR_GOLD_BG
                    canvas.drawRoundRect(starBoxRect, 6f, 6f, fillPaint)
                    val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 0.85f
                        color = COLOR_GOLD_BORDER
                    }
                    canvas.drawRoundRect(starBoxRect, 6f, 6f, goldStroke)
                    val starLinePaint = makeTextPaint(8.2f, COLOR_GOLD, bold = true)
                    val starsText = section.topAchievements.take(4).mapIndexed { i, ach ->
                        val streakTag = if (ach.currentStreak >= 2) ", ${ach.currentStreak}d streak" else ""
                        "#${i + 1} ${truncateEllipsis(ach.student.name, 18)} (${ach.tier.badgeLabel}, ${ach.percentage}%$streakTag)"
                    }.joinToString("   •   ")
                    canvas.drawText(
                        truncateEllipsis("★ Active Star Performers & Achievements:  $starsText", 142),
                        MARGIN + 10f,
                        y + 14.5f,
                        starLinePaint
                    )
                    y += 28f
                }

                // Table Header Row
                val headerH = 26f
                fillPaint.color = COLOR_INDIGO_LIGHT
                canvas.drawRect(MARGIN, y, tableRight, y + headerH, fillPaint)
                canvas.drawRect(MARGIN, y, tableRight, y + headerH, gridBorderPaint)

                var x = MARGIN
                drawCenteredText(canvas, "Roll", x + rollColW / 2f, y + 16f, headerPaint)
                x += rollColW
                canvas.drawLine(x, y, x, y + headerH, gridBorderPaint)
                canvas.drawText("Student Name", x + 6f, y + 16f, headerPaint)
                x += nameColW

                if (showClassCol) {
                    canvas.drawLine(x, y, x, y + headerH, gridBorderPaint)
                    canvas.drawText("Class", x + 6f, y + 16f, headerPaint)
                    x += classColW
                }

                dates.forEach { iso ->
                    canvas.drawLine(x, y, x, y + headerH, gridBorderPaint)
                    val inRange = iso in section.activeDates
                    val isHol = inRange && iso in report.holidayDateMap
                    if (isHol) {
                        fillPaint.color = COLOR_HOLIDAY_BG
                        canvas.drawRect(x + 0.5f, y + 0.5f, x + dayColW - 0.5f, y + headerH - 0.5f, fillPaint)
                    } else if (!inRange) {
                        fillPaint.color = COLOR_CARD_BG
                        canvas.drawRect(x + 0.5f, y + 0.5f, x + dayColW - 0.5f, y + headerH - 0.5f, fillPaint)
                    }
                    val dayNum = iso.takeLast(2).toIntOrNull()?.toString() ?: iso.takeLast(2)
                    val cx = x + dayColW / 2f
                    val dayPaint = if (inRange) headerDayPaint else studentMetaPaint
                    if (section.showWeekday) {
                        drawCenteredText(canvas, DateUtils.formatWeekdayShort(iso), cx, y + 11f, dayPaint)
                        drawCenteredText(canvas, dayNum, cx, y + 21f, headerPaint)
                    } else {
                        drawCenteredText(canvas, dayNum, cx, y + 16f, dayPaint)
                    }
                    x += dayColW
                }

                // Right Summary Headers: P | A | L | %
                val sumHeaders = listOf("P" to summaryColW, "A" to summaryColW, "L" to summaryColW, "%" to pctColW)
                sumHeaders.forEach { (lbl, w) ->
                    canvas.drawLine(x, y, x, y + headerH, gridBorderPaint)
                    drawCenteredText(canvas, lbl, x + w / 2f, y + 16f, headerPaint)
                    x += w
                }
                y += headerH

                if (students.isEmpty()) {
                    canvas.drawText("No students in this class filter.", MARGIN + 10f, y + 20f, studentNamePaint)
                } else {
                    val regPhotoRadius = 8.5f
                    while (studentIndex < students.size) {
                        val stReport = students[studentIndex]
                        val st = stReport.student
                        val displayName = if (stReport.achievementTier != null) {
                            "★ ${st.name.ifBlank { "Unnamed Student" }}"
                        } else {
                            st.name.ifBlank { "Unnamed Student" }
                        }
                        val nameLayout = createWrappedLayout(
                            displayName,
                            studentNamePaint,
                            (nameColW - 28f).toInt()
                        )
                        val rowH = max(25f, nameLayout.height + 10f)
                        if (y + rowH > footerLimitY) break

                        if (studentIndex % 2 == 1) {
                            fillPaint.color = COLOR_ALT_ROW
                            canvas.drawRect(MARGIN, y, tableRight, y + rowH, fillPaint)
                        }

                        var rx = MARGIN
                        val midY = y + (rowH / 2f) + 3f

                        // Roll
                        drawCenteredText(canvas, truncateEllipsis(st.rollNumber, 6), rx + rollColW / 2f, midY, studentMetaPaint)
                        rx += rollColW
                        canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)

                        // Student circular portrait + full wrapped student name
                        PhotoUtils.drawStudentAvatarOnCanvas(
                            canvas = canvas,
                            student = st,
                            cx = rx + 13f,
                            cy = y + (rowH / 2f),
                            radius = regPhotoRadius,
                            borderColor = if (stReport.achievementTier != null) COLOR_GOLD else COLOR_INDIGO,
                            borderWidth = 0.9f,
                            decodedCache = photoCache
                        )
                        canvas.save()
                        canvas.translate(rx + 25f, y + (rowH - nameLayout.height) / 2f)
                        nameLayout.draw(canvas)
                        canvas.restore()
                        rx += nameColW

                        if (showClassCol) {
                            canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)
                            canvas.drawText(truncateEllipsis(st.className, 16), rx + 6f, midY, studentMetaPaint)
                            rx += classColW
                        }

                        val stGrid = report.registerStatusGrid[st.id].orEmpty()
                        dates.forEach { iso ->
                            canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)
                            val inRange = iso in section.activeDates
                            if (!inRange) {
                                fillPaint.color = COLOR_CARD_BG
                                canvas.drawRect(rx + 0.5f, y + 0.5f, rx + dayColW - 0.5f, y + rowH - 0.5f, fillPaint)
                                cellStatusPaint.color = COLOR_CARD_BORDER
                                drawCenteredText(canvas, "·", rx + dayColW / 2f, midY, cellStatusPaint)
                            } else {
                                val isHol = iso in report.holidayDateMap
                                val stStatus = if (isHol) null else stGrid[iso]
                                val (cellBg, cellFg, symbol) = when {
                                    isHol -> Triple(COLOR_HOLIDAY_BG, COLOR_HOLIDAY, "H")
                                    stStatus == AttendanceStatus.PRESENT -> Triple(COLOR_PRESENT_BG, COLOR_PRESENT, "P")
                                    stStatus == AttendanceStatus.ABSENT -> Triple(COLOR_ABSENT_BG, COLOR_ABSENT, "A")
                                    stStatus == AttendanceStatus.LATE -> Triple(COLOR_LATE_BG, COLOR_LATE, "L")
                                    stStatus == AttendanceStatus.LEAVE -> Triple(COLOR_LEAVE_BG, COLOR_LEAVE, "LV")
                                    else -> Triple(Color.TRANSPARENT, COLOR_TEXT_MUTED, "·")
                                }
                                if (cellBg != Color.TRANSPARENT) {
                                    fillPaint.color = cellBg
                                    canvas.drawRect(rx + 0.5f, y + 0.5f, rx + dayColW - 0.5f, y + rowH - 0.5f, fillPaint)
                                }
                                cellStatusPaint.color = cellFg
                                drawCenteredText(canvas, symbol, rx + dayColW / 2f, midY, cellStatusPaint)
                            }
                            rx += dayColW
                        }

                        // P, A, L, %
                        canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)
                        totalBoldPaint.color = COLOR_PRESENT
                        drawCenteredText(canvas, stReport.present.toString(), rx + summaryColW / 2f, midY, totalBoldPaint)
                        rx += summaryColW

                        canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)
                        totalBoldPaint.color = COLOR_ABSENT
                        drawCenteredText(canvas, stReport.absent.toString(), rx + summaryColW / 2f, midY, totalBoldPaint)
                        rx += summaryColW

                        canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)
                        totalBoldPaint.color = COLOR_LATE
                        drawCenteredText(canvas, stReport.late.toString(), rx + summaryColW / 2f, midY, totalBoldPaint)
                        rx += summaryColW

                        canvas.drawLine(rx, y, rx, y + rowH, gridBorderPaint)
                        totalBoldPaint.color = when {
                            stReport.total == 0 -> COLOR_TEXT_MUTED
                            stReport.percentage >= 80 -> COLOR_PRESENT
                            stReport.percentage >= 60 -> COLOR_LATE
                            else -> COLOR_ABSENT
                        }
                        val pctText = if (stReport.total == 0) "—" else "${stReport.percentage}%"
                        drawCenteredText(canvas, pctText, rx + pctColW / 2f, midY, totalBoldPaint)

                        canvas.drawRect(MARGIN, y, tableRight, y + rowH, gridBorderPaint)
                        y += rowH
                        studentIndex++
                    }
                }

                drawLandscapeFooter(canvas, section.title, pageNum)
                document.finishPage(page)
                partIndex++
            } while (studentIndex < students.size)
        }

        // If multi-month Register Sheet (e.g., 3 Months or Yearly), append a crisp Overall Grand Summary Page!
        if (sections.size > 1 && report.studentReports.isNotEmpty()) {
            val students = report.studentReports
            var idx = 0
            while (idx < students.size) {
                pageNum++
                val page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                val canvas = page.canvas

                fillPaint.color = COLOR_INDIGO
                canvas.drawRoundRect(RectF(MARGIN, MARGIN, pageW - MARGIN, MARGIN + 52f), 10f, 10f, fillPaint)
                canvas.drawText("Overall Period Totals — ${report.periodLabel}", MARGIN + 14f, MARGIN + 22f, bannerTitlePaint)
                canvas.drawText(
                    "$filterDesc  •  Total Days: ${report.totalPeriodDays}  •  Working Days: ${report.workingDaysInPeriod}  •  Marked: ${report.workingDaysRecorded}  •  Holidays: ${report.holidayCount}  •  Overall: ${report.overallPercentage}%",
                    MARGIN + 14f,
                    MARGIN + 40f,
                    bannerSubPaint
                )

                var y = MARGIN + 62f
                if (idx == 0 && report.topAchievements.isNotEmpty()) {
                    val topRegStars = report.topAchievements.take(4)
                    val starRowH = 22f
                    val boxH = 24f + topRegStars.size * starRowH + 6f
                    val starRect = RectF(MARGIN, y, pageW - MARGIN, y + boxH)
                    fillPaint.color = COLOR_GOLD_BG
                    canvas.drawRoundRect(starRect, 8f, 8f, fillPaint)
                    val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 0.9f
                        color = COLOR_GOLD_BORDER
                    }
                    canvas.drawRoundRect(starRect, 8f, 8f, goldStroke)
                    val goldHdrPaint = makeTextPaint(9.4f, COLOR_GOLD, bold = true)
                    canvas.drawText(
                        "★ Active Star Performers & Achievements — ${report.periodLabel}",
                        MARGIN + 12f,
                        y + 16f,
                        goldHdrPaint
                    )
                    var sTop = y + 23f
                    topRegStars.forEachIndexed { rIdx, ach ->
                        val cy = sTop + (starRowH / 2f)
                        val sy = cy + 3f
                        PhotoUtils.drawStudentAvatarOnCanvas(
                            canvas = canvas,
                            student = ach.student,
                            cx = MARGIN + 21f,
                            cy = cy,
                            radius = 8.5f,
                            borderColor = COLOR_GOLD,
                            borderWidth = 1.1f,
                            decodedCache = photoCache
                        )
                        val streakPart = if (ach.currentStreak >= 2) "  •  ${ach.currentStreak}-day streak" else ""
                        val left = "#${rIdx + 1}  ${truncateEllipsis(ach.student.name, 26)} (${truncateEllipsis(ach.student.className, 16)})"
                        val right = "${ach.tier.badgeLabel}  •  ${ach.percentage}% (${ach.presentDays}/${ach.totalMarkedDays}d)$streakPart"
                        canvas.drawText(left, MARGIN + 35f, sy, studentNamePaint)
                        totalBoldPaint.color = COLOR_PRESENT
                        val rw = totalBoldPaint.measureText(right)
                        canvas.drawText(right, pageW - MARGIN - 12f - rw, sy, totalBoldPaint)
                        totalBoldPaint.color = COLOR_TEXT_DARK
                        sTop += starRowH
                    }
                    y += boxH + 10f
                }

                fillPaint.color = COLOR_INDIGO_LIGHT
                canvas.drawRoundRect(RectF(MARGIN, y, pageW - MARGIN, y + 24f), 6f, 6f, fillPaint)
                val cRoll = MARGIN + 10f
                val cName = MARGIN + 70f
                val cClass = MARGIN + 340f
                val cPres = MARGIN + 495f
                val cAbs = MARGIN + 565f
                val cLate = MARGIN + 630f
                val cWork = MARGIN + 695f
                val cPct = MARGIN + 752f

                canvas.drawText("Roll", cRoll, y + 15.5f, headerPaint)
                canvas.drawText("Student Name", cName, y + 15.5f, headerPaint)
                canvas.drawText("Class", cClass, y + 15.5f, headerPaint)
                drawCenteredText(canvas, "Present", cPres, y + 15.5f, headerPaint)
                drawCenteredText(canvas, "Absent", cAbs, y + 15.5f, headerPaint)
                drawCenteredText(canvas, "Late", cLate, y + 15.5f, headerPaint)
                drawCenteredText(canvas, "Marked / Work", cWork, y + 15.5f, headerPaint)
                drawCenteredText(canvas, "Rate", cPct, y + 15.5f, headerPaint)
                y += 26f

                while (idx < students.size) {
                    val row = students[idx]
                    val nameLabel = if (row.achievementTier != null) {
                        "★ ${row.student.name} (${row.achievementTier.badgeLabel})"
                    } else {
                        row.student.name
                    }
                    val nameLayout = createWrappedLayout(nameLabel, studentNamePaint, 232)
                    val rowH = max(26f, nameLayout.height + 10f)
                    if (y + rowH > footerLimitY) break

                    if (idx % 2 == 1) {
                        fillPaint.color = COLOR_ALT_ROW
                        canvas.drawRect(MARGIN, y, pageW - MARGIN, y + rowH, fillPaint)
                    }
                    val midY = y + rowH / 2f + 3f
                    canvas.drawText(truncateEllipsis(row.student.rollNumber, 8), cRoll, midY, studentMetaPaint)
                    PhotoUtils.drawStudentAvatarOnCanvas(
                        canvas = canvas,
                        student = row.student,
                        cx = cName + 9f,
                        cy = y + (rowH / 2f),
                        radius = 8.5f,
                        borderColor = if (row.achievementTier != null) COLOR_GOLD else COLOR_INDIGO,
                        borderWidth = 1.0f,
                        decodedCache = photoCache
                    )
                    canvas.save()
                    canvas.translate(cName + 24f, y + (rowH - nameLayout.height) / 2f)
                    nameLayout.draw(canvas)
                    canvas.restore()
                    canvas.drawText(truncateEllipsis(row.student.className, 20), cClass, midY, studentMetaPaint)

                    totalBoldPaint.color = COLOR_PRESENT
                    drawCenteredText(canvas, row.present.toString(), cPres, midY, totalBoldPaint)
                    totalBoldPaint.color = COLOR_ABSENT
                    drawCenteredText(canvas, row.absent.toString(), cAbs, midY, totalBoldPaint)
                    totalBoldPaint.color = COLOR_LATE
                    drawCenteredText(canvas, row.late.toString(), cLate, midY, totalBoldPaint)
                    totalBoldPaint.color = COLOR_TEXT_BODY
                    drawCenteredText(canvas, "${row.total}/${report.workingDaysInPeriod}", cWork, midY, totalBoldPaint)
                    totalBoldPaint.color = when {
                        row.total == 0 -> COLOR_TEXT_MUTED
                        row.percentage >= 80 -> COLOR_PRESENT
                        row.percentage >= 60 -> COLOR_LATE
                        else -> COLOR_ABSENT
                    }
                    drawCenteredText(canvas, if (row.total == 0) "—" else "${row.percentage}%", cPct, midY, totalBoldPaint)

                    canvas.drawLine(MARGIN, y + rowH, pageW - MARGIN, y + rowH, dividerPaint)
                    y += rowH
                    idx++
                }

                drawLandscapeFooter(canvas, "Overall Totals — ${report.periodLabel}", pageNum)
                document.finishPage(page)
            }
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private fun makeTextPaint(sizePt: Float, colorInt: Int, bold: Boolean): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = sizePt
            isSubpixelText = true
            isLinearText = true
            letterSpacing = 0.01f
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun createWrappedLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
        val safeW = widthPx.coerceAtLeast(24)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1.5f, 1.0f)
            .setIncludePad(false)
            .setMaxLines(3)
            .build()
    }

    private fun drawCenteredText(canvas: Canvas, text: String, centerX: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, centerX - (w / 2f), baselineY, paint)
    }

    private fun truncateEllipsis(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }

    private data class Quad(
        val value: String,
        val label: String,
        val subLabel: String,
        val accentColor: Int
    )

    private data class RegisterSection(
        val title: String,
        val subtitle: String,
        val dates: List<String>,
        val activeDates: Set<String>,
        val workingDays: Int,
        val showWeekday: Boolean,
        val studentReports: List<StudentPeriodReport>,
        val topAchievements: List<StudentAchievement> = emptyList()
    )
}
