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
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.InstituteProfile
import com.example.data.model.RemarkCategory
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.Holiday
import com.example.data.remote.Student
import com.example.data.remote.StudentRemark
import com.example.ui.AchievementTier
import com.example.ui.HaajiriAnalytics
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * Generates a parent-ready A4 Portrait Individual Student Report Card PDF featuring:
 * - Student circular photo (or initials badge), Roll #, Class, and Parent Contact
 * - Achievement tier & active streak spotlight banner
 * - Overall attendance KPIs (Rate, Present, Absent, Late)
 * - Monthly visual attendance calendar grid (P/A/L/H)
 * - Recent attendance log with daily notes
 */
object StudentReportCardPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 32f

    private val COLOR_INDIGO = Color.parseColor("#4F46E5")
    private val COLOR_INDIGO_LIGHT = Color.parseColor("#EEF2FF")
    private val COLOR_INDIGO_SUB = Color.parseColor("#E0E7FF")
    private val COLOR_CARD_BG = Color.parseColor("#F8FAFC")
    private val COLOR_CARD_BORDER = Color.parseColor("#CBD5E1")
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
    private val COLOR_GOLD_BG = Color.parseColor("#FFFBEB")
    private val COLOR_GOLD_BORDER = Color.parseColor("#FCD34D")
    private val COLOR_GOLD_TEXT = Color.parseColor("#B45309")

    fun writeStudentReportCardPdf(
        outputStream: OutputStream,
        student: Student,
        allAttendance: List<AttendanceRecord>,
        holidayByDate: Map<String, Holiday>,
        monthOffset: Int = 0,
        remarks: List<StudentRemark> = emptyList(),
        instituteProfile: InstituteProfile = InstituteProfile()
    ) {
        val document = PdfDocument()
        try {
            buildReportCard(
                document = document,
                student = student,
                allAttendance = allAttendance,
                holidayByDate = holidayByDate,
                monthOffset = monthOffset,
                remarks = remarks,
                instituteProfile = instituteProfile
            )
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun buildReportCard(
        document: PdfDocument,
        student: Student,
        allAttendance: List<AttendanceRecord>,
        holidayByDate: Map<String, Holiday>,
        monthOffset: Int,
        remarks: List<StudentRemark>,
        instituteProfile: InstituteProfile
    ) {
        val contentW = PAGE_W - MARGIN * 2
        val studentRecords = allAttendance
            .filter { it.studentId == student.id && it.dateIso !in holidayByDate }
            .sortedByDescending { it.dateIso }
        val recordByDate = studentRecords.associate { it.dateIso to AttendanceStatus.fromCode(it.status) }

        val presentCount = studentRecords.count { it.status == AttendanceStatus.PRESENT.code }
        val absentCount = studentRecords.count { it.status == AttendanceStatus.ABSENT.code }
        val lateCount = studentRecords.count { it.status == AttendanceStatus.LATE.code }
        val totalDays = presentCount + absentCount + lateCount
        val ratePct = if (totalDays == 0) 0 else (((presentCount + lateCount).toFloat() / totalDays) * 100f).roundToInt()

        val streak = HaajiriAnalytics.computeCurrentStreaks(allAttendance, holidayByDate.keys)[student.id] ?: 0
        val tier = AchievementTier.forStats(ratePct, totalDays)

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

        val bannerTitlePaint = makeTextPaint(18f, Color.WHITE, bold = true)
        val bannerSubPaint = makeTextPaint(10.5f, COLOR_INDIGO_SUB, bold = false)
        val sectionPaint = makeTextPaint(12f, COLOR_TEXT_DARK, bold = true)
        val kpiValuePaint = makeTextPaint(18f, COLOR_TEXT_DARK, bold = true)
        val kpiLabelPaint = makeTextPaint(9f, COLOR_TEXT_MUTED, bold = false)
        val bodyPaint = makeTextPaint(9.4f, COLOR_TEXT_BODY, bold = false)
        val bodyBoldPaint = makeTextPaint(9.6f, COLOR_TEXT_DARK, bold = true)
        val smallMutedPaint = makeTextPaint(8.4f, COLOR_TEXT_MUTED, bold = false)
        val calDayPaint = makeTextPaint(8.8f, COLOR_TEXT_DARK, bold = true)
        val footerPaint = makeTextPaint(8.2f, COLOR_TEXT_MUTED, bold = false)

        val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        val canvas = page.canvas

        // 1. Header Banner with Circular Photo / Initials
        val bannerRect = RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 96f)
        fillPaint.color = COLOR_INDIGO
        canvas.drawRoundRect(bannerRect, 14f, 14f, fillPaint)

        val avatarRadius = 29f
        val avatarCx = MARGIN + 18f + avatarRadius
        val avatarCy = MARGIN + 48f
        drawCircularPhotoOrInitials(canvas, student, avatarCx, avatarCy, avatarRadius)

        val textStartX = avatarCx + avatarRadius + 16f
        canvas.drawText(truncate(student.name.ifBlank { "Student" }, 34), textStartX, MARGIN + 34f, bannerTitlePaint)
        canvas.drawText(
            "Roll #${student.rollNumber}  •  Class: ${student.className}",
            textStartX,
            MARGIN + 54f,
            bannerSubPaint
        )
        val instName = instituteProfile.instituteName.trim().ifBlank { "Haajiri" }
        val teacherTag = if (instituteProfile.teacherName.isNotBlank()) "  •  Teacher: ${instituteProfile.teacherName.trim()}" else ""
        val contactLine = if (student.parentContact.isNotBlank()) {
            "Parent: ${student.parentContact}  •  $instName"
        } else {
            "$instName — Individual Report Card$teacherTag"
        }
        canvas.drawText(truncate(contactLine, 68), textStartX, MARGIN + 72f, bannerSubPaint)
        canvas.drawText(
            truncate("Generated on ${DateUtils.formatTimestamp(System.currentTimeMillis())}$teacherTag", 72),
            textStartX,
            MARGIN + 86f,
            makeTextPaint(8.2f, COLOR_INDIGO_SUB, bold = false)
        )

        // Optional School/Maktab Logo Crest in top-right of banner
        if (instituteProfile.logoThumb.isNotBlank()) {
            val logoBmp = runCatching {
                val pure = instituteProfile.logoThumb.substringAfter(",", instituteProfile.logoThumb)
                val bytes = Base64.decode(pure, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
            if (logoBmp != null) {
                val lr = 24f
                val lcx = PAGE_W - MARGIN - 16f - lr
                val lcy = MARGIN + 48f
                fillPaint.color = Color.WHITE
                canvas.drawCircle(lcx, lcy, lr + 2f, fillPaint)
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
            }
        }

        var y = MARGIN + 108f

        // 2. Active Star Performer & Achievement Status Card (always shown on every child's report card!)
        val (weekStart, weekEnd) = DateUtils.weekRange(0)
        val weekRecs = studentRecords.filter { it.dateIso >= weekStart && it.dateIso <= weekEnd }
        val weekAttended = weekRecs.count { it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code }
        val weekRate = if (weekRecs.isEmpty()) 0 else ((weekAttended.toFloat() / weekRecs.size) * 100f).roundToInt()

        val (selY, selMZero) = DateUtils.monthYearPair(monthOffset)
        val selPrefix = String.format("%04d-%02d-", selY, selMZero + 1)
        val monthRecs = studentRecords.filter { it.dateIso.startsWith(selPrefix) }
        val monthAttended = monthRecs.count { it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code }
        val monthRate = if (monthRecs.isEmpty()) 0 else ((monthAttended.toFloat() / monthRecs.size) * 100f).roundToInt()

        val hasStarAchievement = tier != null || streak >= 3
        val badgeBoxH = 52f
        val badgeRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + badgeBoxH)
        fillPaint.color = if (hasStarAchievement) COLOR_GOLD_BG else COLOR_INDIGO_LIGHT
        canvas.drawRoundRect(badgeRect, 10f, 10f, fillPaint)
        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = if (hasStarAchievement) COLOR_GOLD_BORDER else COLOR_CARD_BORDER
        }
        canvas.drawRoundRect(badgeRect, 10f, 10f, badgeStroke)

        val badgeHeaderPaint = makeTextPaint(10.2f, if (hasStarAchievement) COLOR_GOLD_TEXT else COLOR_HOLIDAY, bold = true)
        val badgeSubPaint = makeTextPaint(8.6f, COLOR_TEXT_BODY, bold = false)
        val leftTitle = when {
            tier != null -> "★ Active Star Performer: ${tier.title} (${tier.badgeLabel})"
            streak >= 3 -> "★ Active Star Performer: $streak-Day Attendance Streak!"
            else -> "Active Star Performer & Achievement Progress"
        }
        val rightStatus = if (streak >= 2) "$streak-Day Active Streak" else "$ratePct% Overall"
        canvas.drawText(leftTitle, MARGIN + 12f, y + 19f, badgeHeaderPaint)
        val rw = badgeHeaderPaint.measureText(rightStatus)
        canvas.drawText(rightStatus, PAGE_W - MARGIN - 12f - rw, y + 19f, badgeHeaderPaint)

        val activityLine = buildString {
            append("This Week: ")
            append(if (weekRecs.isEmpty()) "No records" else "$weekRate% ($weekAttended/${weekRecs.size}d)")
            append("   •   ${DateUtils.monthLabel(monthOffset)}: ")
            append(if (monthRecs.isEmpty()) "No records" else "$monthRate% ($monthAttended/${monthRecs.size}d)")
            if (tier == null) {
                append("   •   Goal: 80%+ for Regular Star")
            } else {
                append("   •   ${tier.description}")
            }
        }
        canvas.drawText(truncate(activityLine, 92), MARGIN + 12f, y + 39f, badgeSubPaint)
        y += badgeBoxH + 12f

        // 3. 4 KPI Cards
        val gap = 10f
        val cardW = (contentW - gap * 3) / 4f
        val cardH = 58f
        val kpis = listOf(
            Triple("$ratePct%", "Attendance Rate", if (ratePct >= 80) COLOR_PRESENT else if (ratePct >= 60) COLOR_LATE else COLOR_ABSENT),
            Triple("$presentCount", "Present Days", COLOR_PRESENT),
            Triple("$absentCount", "Absent Days", COLOR_ABSENT),
            Triple("$lateCount", "Late Arrivals", COLOR_LATE)
        )
        kpis.forEachIndexed { idx, (value, label, accent) ->
            val left = MARGIN + idx * (cardW + gap)
            val rect = RectF(left, y, left + cardW, y + cardH)
            fillPaint.color = COLOR_CARD_BG
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
            kpiValuePaint.color = accent
            canvas.drawText(value, left + 12f, y + 27f, kpiValuePaint)
            canvas.drawText(label, left + 12f, y + 44f, kpiLabelPaint)
        }
        y += cardH + 18f

        // 4. Monthly Visual Attendance Calendar Grid
        val (year, monthZero) = DateUtils.monthYearPair(monthOffset)
        val monthDays = DateUtils.daysInMonth(year, monthZero)
        val startOffset = DateUtils.firstDayMondayOffset(year, monthZero)
        val monthLabel = DateUtils.monthLabel(monthOffset)

        canvas.drawText("Monthly Calendar — $monthLabel", MARGIN, y, sectionPaint)
        y += 10f

        val calBoxPadding = 12f
        val totalCells = startOffset + monthDays.size
        val calRows = (totalCells + 6) / 7
        val cellGap = 6f
        val cellW = (contentW - calBoxPadding * 2 - cellGap * 6) / 7f
        val cellH = 26f
        val calBoxH = calBoxPadding * 2 + 18f + calRows * (cellH + cellGap) + 18f

        val calRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + calBoxH)
        fillPaint.color = COLOR_CARD_BG
        canvas.drawRoundRect(calRect, 12f, 12f, fillPaint)
        canvas.drawRoundRect(calRect, 12f, 12f, strokePaint)

        var cy = y + calBoxPadding + 11f
        val dayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        dayHeaders.forEachIndexed { col, label ->
            val cx = MARGIN + calBoxPadding + col * (cellW + cellGap) + cellW / 2f
            drawCenteredText(canvas, label, cx, cy, smallMutedPaint)
        }
        cy += 10f

        for (r in 0 until calRows) {
            for (c in 0 until 7) {
                val idx = r * 7 + c
                val dayIdx = idx - startOffset
                if (dayIdx in monthDays.indices) {
                    val iso = monthDays[dayIdx]
                    val isHol = iso in holidayByDate
                    val st = recordByDate[iso]
                    val (bg, fg, tag) = when {
                        isHol -> Triple(COLOR_HOLIDAY_BG, COLOR_HOLIDAY, "H")
                        st == AttendanceStatus.PRESENT -> Triple(COLOR_PRESENT_BG, COLOR_PRESENT, "P")
                        st == AttendanceStatus.ABSENT -> Triple(COLOR_ABSENT_BG, COLOR_ABSENT, "A")
                        st == AttendanceStatus.LATE -> Triple(COLOR_LATE_BG, COLOR_LATE, "L")
                        st == AttendanceStatus.LEAVE -> Triple(COLOR_LEAVE_BG, COLOR_LEAVE, "LV")
                        else -> Triple(Color.WHITE, COLOR_TEXT_MUTED, "")
                    }
                    val left = MARGIN + calBoxPadding + c * (cellW + cellGap)
                    val top = cy + r * (cellH + cellGap)
                    val cellRect = RectF(left, top, left + cellW, top + cellH)
                    fillPaint.color = bg
                    canvas.drawRoundRect(cellRect, 6f, 6f, fillPaint)
                    if (bg == Color.WHITE) {
                        canvas.drawRoundRect(cellRect, 6f, 6f, strokePaint)
                    }
                    calDayPaint.color = fg
                    val label = if (tag.isNotEmpty()) "${dayIdx + 1} $tag" else "${dayIdx + 1}"
                    drawCenteredText(canvas, label, left + cellW / 2f, top + cellH / 2f + 3f, calDayPaint)
                }
            }
        }

        val legendY = y + calBoxH - 10f
        canvas.drawText(
            "Legend:  P = Present  •  A = Absent  •  L = Late  •  LV = Leave  •  H = Holiday",
            MARGIN + calBoxPadding,
            legendY,
            smallMutedPaint
        )
        y += calBoxH + 18f

        // 5. Teacher Remarks, Behaviour & Test Marks (if any)
        val studentRemarks = remarks
            .filter { it.studentId == student.id }
            .sortedByDescending { it.dateIso }
        val maxFooterY = PAGE_H - 44f

        if (studentRemarks.isNotEmpty() && y + 70f < maxFooterY) {
            canvas.drawText("Teacher Remarks & Test Marks", MARGIN, y, sectionPaint)
            y += 10f

            val shownRemarks = studentRemarks.take(3)
            val rRowH = 24f
            val boxH = 12f + shownRemarks.size * rRowH
            val boxRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + boxH)
            fillPaint.color = COLOR_CARD_BG
            canvas.drawRoundRect(boxRect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(boxRect, 10f, 10f, strokePaint)

            var ry = y + 18f
            shownRemarks.forEachIndexed { idx, r ->
                val cat = RemarkCategory.fromCode(r.category).label
                val scorePart = if (r.scoreText.isNotBlank()) " [${r.scoreText}]" else ""
                val commentPart = if (r.comment.isNotBlank()) " — ${r.comment}" else ""
                val line = "$cat: ${r.title}$scorePart$commentPart"
                canvas.drawText(truncate(line, 76), MARGIN + 10f, ry, bodyBoldPaint)
                val dStr = DateUtils.formatMediumDate(r.dateIso)
                canvas.drawText(dStr, PAGE_W - MARGIN - 10f - smallMutedPaint.measureText(dStr), ry, smallMutedPaint)
                if (idx < shownRemarks.lastIndex) {
                    canvas.drawLine(MARGIN + 10f, ry + 7f, PAGE_W - MARGIN - 10f, ry + 7f, dividerPaint)
                }
                ry += rRowH
            }
            y += boxH + 16f
        }

        // 6. Recent Attendance Log (with Daily Notes)
        if (y + 52f < maxFooterY) {
            canvas.drawText("Recent Attendance Log & Notes", MARGIN, y, sectionPaint)
            y += 10f

            val colDateX = MARGIN + 10f
            val colStatusX = MARGIN + 168f
            val colNoteX = MARGIN + 245f

            fillPaint.color = COLOR_INDIGO_LIGHT
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 24f), 6f, 6f, fillPaint)
            val hdrPaint = makeTextPaint(9.2f, COLOR_HOLIDAY, bold = true)
            canvas.drawText("Date", colDateX, y + 15.5f, hdrPaint)
            canvas.drawText("Status", colStatusX, y + 15.5f, hdrPaint)
            canvas.drawText("Teacher Note", colNoteX, y + 15.5f, hdrPaint)
            y += 26f

            if (studentRecords.isEmpty()) {
                canvas.drawText("No attendance records logged yet.", colDateX, y + 18f, bodyPaint)
            } else {
                val rowH = 22f
                for (rec in studentRecords) {
                    if (y + rowH > maxFooterY) break
                    val st = AttendanceStatus.fromCode(rec.status) ?: AttendanceStatus.PRESENT
                    val session = AttendanceSession.fromCode(rec.session)
                    val dateLabel = if (session == AttendanceSession.MORNING) {
                        DateUtils.formatFullDate(rec.dateIso)
                    } else {
                        "${DateUtils.formatFullDate(rec.dateIso)} (${session.shortLabel})"
                    }
                    val ty = y + 14.5f
                    canvas.drawText(truncate(dateLabel, 28), colDateX, ty, bodyPaint)
                    bodyBoldPaint.color = when (st) {
                        AttendanceStatus.PRESENT -> COLOR_PRESENT
                        AttendanceStatus.ABSENT -> COLOR_ABSENT
                        AttendanceStatus.LATE -> COLOR_LATE
                        AttendanceStatus.LEAVE -> COLOR_LEAVE
                    }
                    canvas.drawText(st.label, colStatusX, ty, bodyBoldPaint)
                    bodyBoldPaint.color = COLOR_TEXT_DARK
                    val noteDisplay = rec.note.ifBlank { "—" }
                    canvas.drawText(truncate(noteDisplay, 48), colNoteX, ty, bodyPaint)
                    canvas.drawLine(MARGIN, y + rowH, PAGE_W - MARGIN, y + rowH, dividerPaint)
                    y += rowH
                }
            }
        }

        // Optional Ustad Digital Signature stamp above footer
        val sigBmp = runCatching {
            val raw = instituteProfile.signatureThumb.trim()
            if (raw.isBlank()) null
            else {
                val bytes = android.util.Base64.decode(raw.substringAfter(",", raw), android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
        val assignedTeacher = instituteProfile.teacherForClass(student.className).trim()
        if (sigBmp != null || assignedTeacher.isNotBlank()) {
            val sigLineY = PAGE_H - 42f
            val sigRight = PAGE_W - MARGIN
            val sigLeft = sigRight - 135f
            if (sigBmp != null) {
                val ratio = minOf(105f / sigBmp.width.coerceAtLeast(1), 28f / sigBmp.height.coerceAtLeast(1))
                val dw = sigBmp.width * ratio
                val dh = sigBmp.height * ratio
                val cx = (sigLeft + sigRight) / 2f
                canvas.drawBitmap(sigBmp, null, RectF(cx - dw / 2f, sigLineY - dh - 3f, cx + dw / 2f, sigLineY - 3f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                sigBmp.recycle()
            }
            canvas.drawLine(sigLeft, sigLineY, sigRight, sigLineY, dividerPaint)
            if (assignedTeacher.isNotBlank()) {
                val sLbl = "${truncate(assignedTeacher, 20)} (Sign)"
                canvas.drawText(sLbl, sigLeft - footerPaint.measureText(sLbl) - 8f, sigLineY - 2f, footerPaint)
            }
        }

        // Footer
        canvas.drawLine(MARGIN, PAGE_H - 34f, PAGE_W - MARGIN, PAGE_H - 34f, dividerPaint)
        canvas.drawText(
            truncate("$instName Report Card  •  ${student.name} (Roll #${student.rollNumber})", 84),
            MARGIN,
            PAGE_H - 20f,
            footerPaint
        )
        val pageLabel = "Page 1"
        canvas.drawText(pageLabel, PAGE_W - MARGIN - footerPaint.measureText(pageLabel), PAGE_H - 20f, footerPaint)

        document.finishPage(page)
    }

    private fun drawCircularPhotoOrInitials(
        canvas: Canvas,
        student: Student,
        cx: Float,
        cy: Float,
        radius: Float
    ) {
        PhotoUtils.drawStudentAvatarOnCanvas(
            canvas = canvas,
            student = student,
            cx = cx,
            cy = cy,
            radius = radius,
            borderColor = Color.WHITE,
            borderWidth = 2.2f
        )
    }

    private fun makeTextPaint(sizePt: Float, colorInt: Int, bold: Boolean): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = sizePt
            isSubpixelText = true
            isLinearText = true
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun drawCenteredText(canvas: Canvas, text: String, centerX: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, centerX - w / 2f, baselineY, paint)
    }

    private fun truncate(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }
}
