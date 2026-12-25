package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.data.model.AttendanceStatus
import com.example.data.model.ReportTimeframe
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.Holiday
import com.example.data.remote.Student
import com.example.data.repository.CsvStudentReportRow
import com.example.util.DateUtils
import kotlin.math.roundToInt

@Immutable
data class DayOverviewSummary(
    val totalStudents: Int = 0,
    val present: Int = 0,
    val absent: Int = 0,
    val late: Int = 0,
    val leave: Int = 0,
    val pending: Int = 0
) {
    val markedCount: Int get() = present + absent + late + leave
    val isMarked: Boolean get() = markedCount > 0
    val attendanceRate: Int
        get() {
            val countable = present + absent + late
            return if (countable == 0) 0 else (((present + late).toFloat() / countable) * 100f).roundToInt()
        }
}

@Immutable
data class ChartBarPoint(
    val key: String,
    val label: String,
    val fullLabel: String,
    val present: Int,
    val absent: Int,
    val late: Int,
    val percentage: Int
) {
    val total: Int get() = present + absent + late
}

@Immutable
enum class AchievementTier(
    val title: String,
    val badgeLabel: String,
    val description: String
) {
    PERFECT_STAR(
        title = "Perfect Attendance",
        badgeLabel = "100% Perfect",
        description = "Zero absences — attended every single class!"
    ),
    TOP_ACTIVE(
        title = "Top Active Star",
        badgeLabel = "Top Active",
        description = "Outstanding 90%+ regular attendance."
    ),
    REGULAR_STAR(
        title = "Regular Achiever",
        badgeLabel = "Regular Star",
        description = "Consistent 80%+ attendance performance."
    );

    companion object {
        fun forStats(percentage: Int, totalMarkedDays: Int): AchievementTier? {
            if (totalMarkedDays < 2) return null
            return when {
                percentage >= 100 -> PERFECT_STAR
                percentage >= 90 -> TOP_ACTIVE
                percentage >= 80 -> REGULAR_STAR
                else -> null
            }
        }
    }
}

@Immutable
data class StudentAchievement(
    val student: Student,
    val tier: AchievementTier,
    val presentDays: Int,
    val totalMarkedDays: Int,
    val percentage: Int,
    val currentStreak: Int,
    val periodLabel: String,
    val highlightReason: String
)

@Immutable
data class StudentPeriodReport(
    val student: Student,
    val present: Int,
    val absent: Int,
    val late: Int,
    val leave: Int = 0,
    val currentStreak: Int = 0,
    val achievementTier: AchievementTier? = null
) {
    val total: Int get() = present + absent + late
    val percentage: Int
        get() = if (total == 0) 0 else (((present + late).toFloat() / total) * 100f).roundToInt()
}

@Immutable
data class StudentAttentionAlert(
    val student: Student,
    val consecutiveAbsences: Int,
    val attendanceRate30d: Int,
    val totalMarked30d: Int,
    val reason: String
)

@Immutable
data class ClassComparisonRow(
    val className: String,
    val studentCount: Int,
    val attendanceRate: Int,
    val presentCount: Int,
    val totalMarked: Int
)

@Immutable
data class PeriodAnalyticsReport(
    val timeframe: ReportTimeframe = ReportTimeframe.WEEKLY,
    val periodLabel: String = "",
    val startIso: String = "",
    val endIso: String = "",
    val overallPercentage: Int = 0,
    val totalPeriodDays: Int = 0,
    val workingDaysInPeriod: Int = 0,
    val workingDaysRecorded: Int = 0,
    val holidayCount: Int = 0,
    val averagePresent: Double = 0.0,
    val averageAbsent: Double = 0.0,
    val totalPresent: Int = 0,
    val totalAbsent: Int = 0,
    val totalLate: Int = 0,
    val chartPoints: List<ChartBarPoint> = emptyList(),
    val studentReports: List<StudentPeriodReport> = emptyList(),
    val topAchievements: List<StudentAchievement> = emptyList(),
    val classComparisons: List<ClassComparisonRow> = emptyList(),
    val registerDates: List<String> = emptyList(),
    val holidayDateMap: Map<String, Holiday> = emptyMap(),
    val registerStatusGrid: Map<String, Map<String, AttendanceStatus>> = emptyMap()
) {
    fun toCsvRows(): List<CsvStudentReportRow> = studentReports.map { r ->
        CsvStudentReportRow(
            rollNumber = r.student.rollNumber,
            studentName = r.student.name,
            className = r.student.className,
            present = r.present,
            absent = r.absent,
            late = r.late,
            total = r.total,
            percentage = r.percentage,
            achievement = r.achievementTier?.badgeLabel.orEmpty(),
            currentStreak = r.currentStreak
        )
    }
}

@Immutable
data class MonthlyReportBucket(
    val yearMonthKey: String,
    val monthLabel: String,
    val dates: List<String>,
    val totalDays: Int,
    val holidayCount: Int,
    val workingDays: Int,
    val markedDays: Int,
    val totalPresent: Int,
    val totalAbsent: Int,
    val totalLate: Int,
    val overallPercentage: Int,
    val studentReports: List<StudentPeriodReport>,
    val topAchievements: List<StudentAchievement> = emptyList()
)

object HaajiriAnalytics {

    fun computeDayOverview(
        students: List<Student>,
        allRecords: List<AttendanceRecord>,
        dateIso: String
    ): DayOverviewSummary {
        if (students.isEmpty()) return DayOverviewSummary()
        val studentIds = students.map { it.id }.toHashSet()
        var p = 0
        var a = 0
        var l = 0
        var lv = 0
        allRecords.forEach { rec ->
            if (rec.dateIso == dateIso && rec.studentId in studentIds) {
                when (AttendanceStatus.fromCode(rec.status)) {
                    AttendanceStatus.PRESENT -> p++
                    AttendanceStatus.ABSENT -> a++
                    AttendanceStatus.LATE -> l++
                    AttendanceStatus.LEAVE -> lv++
                    null -> Unit
                }
            }
        }
        val marked = p + a + l + lv
        return DayOverviewSummary(
            totalStudents = students.size,
            present = p,
            absent = a,
            late = l,
            leave = lv,
            pending = (students.size - marked).coerceAtLeast(0)
        )
    }

    fun computeRecentWeeklyRate(
        students: List<Student>,
        allRecords: List<AttendanceRecord>,
        holidayDates: Set<String>
    ): Int {
        if (students.isEmpty()) return 0
        val today = DateUtils.todayIso()
        val sevenDaysAgo = DateUtils.addDays(today, -6)
        val studentIds = students.map { it.id }.toHashSet()
        val recent = allRecords.filter {
            it.studentId in studentIds &&
                it.dateIso >= sevenDaysAgo &&
                it.dateIso <= today &&
                it.dateIso !in holidayDates &&
                it.status != AttendanceStatus.LEAVE.code
        }
        if (recent.isEmpty()) return 0
        val attended = recent.count {
            val st = AttendanceStatus.fromCode(it.status)
            st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE
        }
        return ((attended.toFloat() / recent.size) * 100f).roundToInt()
    }

    fun computeStudentInsights(
        students: List<Student>,
        allRecords: List<AttendanceRecord>,
        holidayDates: Set<String>
    ): Pair<List<StudentPeriodReport>, List<StudentPeriodReport>> {
        if (students.isEmpty()) return emptyList<StudentPeriodReport>() to emptyList()
        val today = DateUtils.todayIso()
        val thirtyDaysAgo = DateUtils.addDays(today, -30)
        val recentRecords = allRecords.filter {
            it.dateIso >= thirtyDaysAgo && it.dateIso <= today && it.dateIso !in holidayDates
        }
        val byStudent = recentRecords.groupBy { it.studentId }

        val reports = students.map { student ->
            val recs = byStudent[student.id].orEmpty()
            StudentPeriodReport(
                student = student,
                present = recs.count { it.status == AttendanceStatus.PRESENT.code },
                absent = recs.count { it.status == AttendanceStatus.ABSENT.code },
                late = recs.count { it.status == AttendanceStatus.LATE.code }
            )
        }.filter { it.total > 0 }

        val topAttendees = reports
            .sortedWith(compareByDescending<StudentPeriodReport> { it.percentage }.thenByDescending { it.present })
            .take(3)

        val frequentAbsentees = reports
            .filter { it.absent > 0 }
            .sortedWith(compareByDescending<StudentPeriodReport> { it.absent }.thenBy { it.percentage })
            .take(3)

        return topAttendees to frequentAbsentees
    }

    /**
     * Computes consecutive attended (Present or Late) class days for each student up to their most recent marked day,
     * ignoring holiday dates.
     */
    fun computeCurrentStreaks(
        allRecords: List<AttendanceRecord>,
        holidayDates: Set<String>
    ): Map<String, Int> {
        if (allRecords.isEmpty()) return emptyMap()
        val byStudent = allRecords
            .filter { it.dateIso !in holidayDates }
            .groupBy { it.studentId }

        val streaks = HashMap<String, Int>(byStudent.size)
        byStudent.forEach { (studentId, recs) ->
            val sortedDesc = recs.sortedByDescending { it.dateIso }
            var streak = 0
            for (rec in sortedDesc) {
                val status = AttendanceStatus.fromCode(rec.status)
                if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) {
                    streak++
                } else if (status == AttendanceStatus.ABSENT) {
                    break
                }
            }
            streaks[studentId] = streak
        }
        return streaks
    }

    /**
     * Computes consecutive recent absences (ignoring manual holidays) for each student.
     */
    fun computeConsecutiveAbsences(
        allRecords: List<AttendanceRecord>,
        holidayDates: Set<String>
    ): Map<String, Int> {
        if (allRecords.isEmpty()) return emptyMap()
        val byStudent = allRecords
            .filter { it.dateIso !in holidayDates }
            .groupBy { it.studentId }

        val result = HashMap<String, Int>(byStudent.size)
        byStudent.forEach { (studentId, recs) ->
            val sortedDesc = recs.sortedByDescending { it.dateIso }
            var absStreak = 0
            for (rec in sortedDesc) {
                val status = AttendanceStatus.fromCode(rec.status)
                if (status == AttendanceStatus.ABSENT) {
                    absStreak++
                } else if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) {
                    break
                }
            }
            if (absStreak > 0) result[studentId] = absStreak
        }
        return result
    }

    /**
     * Finds students who need parent follow-up:
     * either absent 3+ consecutive classes, or below 75% attendance over the last 30 days (min 3 marked days).
     */
    fun computeNeedsAttentionAlerts(
        students: List<Student>,
        allRecords: List<AttendanceRecord>,
        holidayDates: Set<String>
    ): List<StudentAttentionAlert> {
        if (students.isEmpty() || allRecords.isEmpty()) return emptyList()
        val consecutiveAbsMap = computeConsecutiveAbsences(allRecords, holidayDates)
        val thirtyDaysAgo = DateUtils.addDays(DateUtils.todayIso(), -29)
        val recentByStudent = allRecords
            .filter {
                it.dateIso >= thirtyDaysAgo &&
                    it.dateIso !in holidayDates &&
                    it.status != AttendanceStatus.LEAVE.code
            }
            .groupBy { it.studentId }

        return students.mapNotNull { student ->
            val consec = consecutiveAbsMap[student.id] ?: 0
            val recs = recentByStudent[student.id].orEmpty()
            val total = recs.size
            val attended = recs.count {
                it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code
            }
            val rate = if (total == 0) 100 else ((attended.toFloat() / total) * 100f).roundToInt()

            val lowAttendance = total >= 3 && rate < 75
            val longAbsence = consec >= 3
            if (!lowAttendance && !longAbsence) return@mapNotNull null

            val reason = when {
                longAbsence && lowAttendance -> "Absent $consec days in a row • $rate% (30d)"
                longAbsence -> "Absent $consec consecutive class days"
                else -> "Low attendance: $rate% over last $total days"
            }
            StudentAttentionAlert(
                student = student,
                consecutiveAbsences = consec,
                attendanceRate30d = rate,
                totalMarked30d = total,
                reason = reason
            )
        }.sortedWith(
            compareByDescending<StudentAttentionAlert> { it.consecutiveAbsences >= 3 }
                .thenByDescending { it.consecutiveAbsences }
                .thenBy { it.attendanceRate30d }
                .thenBy { it.student.name }
        )
    }

    /**
     * Returns ranked active star achievers for a given date range (e.g., This Week or This Month).
     */
    fun computeSpotlightAchievements(
        students: List<Student>,
        allRecords: List<AttendanceRecord>,
        holidays: List<Holiday>,
        startIso: String,
        endIso: String,
        periodLabel: String,
        limit: Int = 5
    ): List<StudentAchievement> {
        if (students.isEmpty()) return emptyList()
        val allHolidayDates = holidays.map { it.dateIso }.toHashSet()
        val streaks = computeCurrentStreaks(allRecords, allHolidayDates)
        val studentIds = students.map { it.id }.toHashSet()
        val periodRecords = allRecords.filter {
            it.studentId in studentIds &&
                it.dateIso >= startIso &&
                it.dateIso <= endIso &&
                it.dateIso !in allHolidayDates
        }
        val byStudent = periodRecords.groupBy { it.studentId }

        return students.mapNotNull { student ->
            val recs = byStudent[student.id].orEmpty()
            val p = recs.count { it.status == AttendanceStatus.PRESENT.code }
            val l = recs.count { it.status == AttendanceStatus.LATE.code }
            val a = recs.count { it.status == AttendanceStatus.ABSENT.code }
            val total = p + l + a
            if (total == 0) return@mapNotNull null
            val pct = (((p + l).toFloat() / total) * 100f).roundToInt()
            val tier = AchievementTier.forStats(pct, total) ?: return@mapNotNull null
            val streak = streaks[student.id] ?: 0
            val reason = when {
                tier == AchievementTier.PERFECT_STAR && streak >= 3 ->
                    "$p/$total days present • $streak-day active streak!"
                streak >= 3 ->
                    "$pct% attendance • $streak consecutive days active"
                else ->
                    "Present $p of $total marked days ($pct%)"
            }
            StudentAchievement(
                student = student,
                tier = tier,
                presentDays = p + l,
                totalMarkedDays = total,
                percentage = pct,
                currentStreak = streak,
                periodLabel = periodLabel,
                highlightReason = reason
            )
        }.sortedWith(
            compareByDescending<StudentAchievement> { it.percentage }
                .thenByDescending { it.presentDays }
                .thenByDescending { it.currentStreak }
                .thenBy { it.student.rollNumber }
        ).take(limit)
    }

    /**
     * Checks whether marking a student Present just unlocked an attendance streak milestone.
     */
    fun evaluateStreakMilestone(
        student: Student,
        allRecords: List<AttendanceRecord>,
        dateIso: String,
        holidayDates: Set<String>
    ): StudentAchievement? {
        // Simulate including today's PRESENT mark so the popup triggers immediately without waiting for server echo
        val existingFiltered = allRecords.filterNot { it.studentId == student.id && it.dateIso == dateIso }
        val simulated = existingFiltered + AttendanceRecord(
            id = "${dateIso}_${student.id}",
            studentId = student.id,
            dateIso = dateIso,
            status = AttendanceStatus.PRESENT.code
        )
        val streak = computeCurrentStreaks(simulated, holidayDates)[student.id] ?: 0
        val milestones = setOf(3, 5, 7, 10, 15, 20, 25, 30, 50)
        if (streak !in milestones) return null

        val thirtyDaysAgo = DateUtils.addDays(DateUtils.todayIso(), -29)
        val recent = simulated.filter {
            it.studentId == student.id && it.dateIso >= thirtyDaysAgo && it.dateIso !in holidayDates
        }
        val attended = recent.count {
            it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code
        }
        val total = recent.size.coerceAtLeast(1)
        val pct = ((attended.toFloat() / total) * 100f).roundToInt()
        val tier = AchievementTier.forStats(pct, total) ?: AchievementTier.REGULAR_STAR
        return StudentAchievement(
            student = student,
            tier = tier,
            presentDays = attended,
            totalMarkedDays = total,
            percentage = pct,
            currentStreak = streak,
            periodLabel = "$streak-Day Active Streak",
            highlightReason = "${student.name} has attended $streak consecutive classes!"
        )
    }

    fun computePeriodReport(
        timeframe: ReportTimeframe,
        periodOffset: Int,
        students: List<Student>,
        allRecords: List<AttendanceRecord>,
        holidays: List<Holiday>,
        classFilter: String?,
        customStartIso: String = DateUtils.addDays(DateUtils.todayIso(), -13),
        customEndIso: String = DateUtils.todayIso()
    ): PeriodAnalyticsReport {
        val filteredStudents = if (classFilter.isNullOrBlank()) {
            students
        } else {
            students.filter { it.className == classFilter }
        }
        val studentIds = filteredStudents.map { it.id }.toHashSet()

        val (startIso, endIso, periodLabel) = when (timeframe) {
            ReportTimeframe.WEEKLY -> {
                val (s, e) = DateUtils.weekRange(periodOffset)
                val label = if (periodOffset == 0) {
                    "This Week (${DateUtils.formatShortDayMonth(s)} – ${DateUtils.formatShortDayMonth(e)})"
                } else {
                    "${DateUtils.formatShortDayMonth(s)} – ${DateUtils.formatShortDayMonth(e)}"
                }
                Triple(s, e, label)
            }
            ReportTimeframe.MONTHLY -> {
                val (s, e) = DateUtils.monthRange(periodOffset)
                Triple(s, e, DateUtils.monthLabel(periodOffset))
            }
            ReportTimeframe.YEARLY -> {
                val (s, e) = DateUtils.yearRange(periodOffset)
                Triple(s, e, DateUtils.yearNumber(periodOffset).toString())
            }
            ReportTimeframe.CUSTOM -> {
                val (s, e) = if (customStartIso <= customEndIso) {
                    customStartIso to customEndIso
                } else {
                    customEndIso to customStartIso
                }
                val label = "${DateUtils.formatMediumDate(s)} – ${DateUtils.formatMediumDate(e)}"
                Triple(s, e, label)
            }
        }

        val periodHolidays = holidays
            .filter { it.dateIso >= startIso && it.dateIso <= endIso }
            .associateBy { it.dateIso }
        val holidayDates = periodHolidays.keys

        // Exclude manual Ustad holidays from attendance penalty/working days
        val periodRecords = allRecords.filter {
            it.studentId in studentIds &&
                it.dateIso >= startIso &&
                it.dateIso <= endIso &&
                it.dateIso !in holidayDates
        }

        val totalPresent = periodRecords.count { it.status == AttendanceStatus.PRESENT.code }
        val totalAbsent = periodRecords.count { it.status == AttendanceStatus.ABSENT.code }
        val totalLate = periodRecords.count { it.status == AttendanceStatus.LATE.code }
        val totalMarked = totalPresent + totalAbsent + totalLate

        val overallPct = if (totalMarked == 0) 0 else {
            (((totalPresent + totalLate).toFloat() / totalMarked) * 100f).roundToInt()
        }

        val recordsByDate = periodRecords.groupBy { it.dateIso }
        val workingDays = recordsByDate.size
        val avgPresent = if (workingDays == 0) 0.0 else totalPresent.toDouble() / workingDays
        val avgAbsent = if (workingDays == 0) 0.0 else totalAbsent.toDouble() / workingDays

        val chartPoints = when (timeframe) {
            ReportTimeframe.WEEKLY -> {
                DateUtils.datesInWeek(periodOffset).map { dateIso ->
                    val recs = recordsByDate[dateIso].orEmpty()
                    buildBarPoint(
                        key = dateIso,
                        label = DateUtils.formatWeekdayShort(dateIso),
                        fullLabel = DateUtils.formatMediumDate(dateIso),
                        records = recs
                    )
                }
            }
            ReportTimeframe.MONTHLY -> {
                val (year, monthZero) = DateUtils.monthYearPair(periodOffset)
                val allDays = DateUtils.daysInMonth(year, monthZero)
                allDays.chunked(7).mapIndexed { index, chunk ->
                    val chunkSet = chunk.toHashSet()
                    val recs = periodRecords.filter { it.dateIso in chunkSet }
                    val firstDay = chunk.first().takeLast(2).toIntOrNull() ?: 1
                    val lastDay = chunk.last().takeLast(2).toIntOrNull() ?: firstDay
                    buildBarPoint(
                        key = "W${index + 1}",
                        label = "W${index + 1}",
                        fullLabel = "Week ${index + 1} ($firstDay–$lastDay)",
                        records = recs
                    )
                }
            }
            ReportTimeframe.YEARLY -> {
                val targetYear = DateUtils.yearNumber(periodOffset)
                val monthNames = DateUtils.shortMonthNames()
                monthNames.mapIndexed { mIndex, mLabel ->
                    val prefix = String.format("%04d-%02d-", targetYear, mIndex + 1)
                    val recs = periodRecords.filter { it.dateIso.startsWith(prefix) }
                    buildBarPoint(
                        key = prefix,
                        label = mLabel,
                        fullLabel = "$mLabel $targetYear",
                        records = recs
                    )
                }
            }
            ReportTimeframe.CUSTOM -> {
                val allDays = DateUtils.datesBetween(startIso, endIso)
                when {
                    allDays.size <= 10 -> {
                        allDays.map { dateIso ->
                            val recs = recordsByDate[dateIso].orEmpty()
                            buildBarPoint(
                                key = dateIso,
                                label = DateUtils.formatShortDayMonth(dateIso),
                                fullLabel = DateUtils.formatMediumDate(dateIso),
                                records = recs
                            )
                        }
                    }
                    allDays.size <= 65 -> {
                        allDays.chunked(7).mapIndexed { index, chunk ->
                            val chunkSet = chunk.toHashSet()
                            val recs = periodRecords.filter { it.dateIso in chunkSet }
                            buildBarPoint(
                                key = "CW${index + 1}",
                                label = "W${index + 1}",
                                fullLabel = "${DateUtils.formatShortDayMonth(chunk.first())} – ${DateUtils.formatShortDayMonth(chunk.last())}",
                                records = recs
                            )
                        }
                    }
                    else -> {
                        allDays.groupBy { it.substring(0, 7) }.entries.map { (ym, monthDays) ->
                            val daySet = monthDays.toHashSet()
                            val recs = periodRecords.filter { it.dateIso in daySet }
                            val label = DateUtils.formatMonthShortYear(monthDays.first())
                            buildBarPoint(
                                key = ym,
                                label = label,
                                fullLabel = label,
                                records = recs
                            )
                        }
                    }
                }
            }
        }

        // Compute compact, fast Register Sheet dates for the selected period
        val registerDates = when (timeframe) {
            ReportTimeframe.WEEKLY -> DateUtils.datesInWeek(periodOffset)
            ReportTimeframe.MONTHLY -> {
                val (year, monthZero) = DateUtils.monthYearPair(periodOffset)
                DateUtils.daysInMonth(year, monthZero)
            }
            ReportTimeframe.CUSTOM -> {
                val span = DateUtils.datesBetween(startIso, endIso)
                if (span.size <= 45) span else (recordsByDate.keys + holidayDates).sorted()
            }
            ReportTimeframe.YEARLY -> {
                (recordsByDate.keys + holidayDates).sorted()
            }
        }

        val allHolidayDates = holidays.map { it.dateIso }.toHashSet()
        val streaksByStudent = computeCurrentStreaks(allRecords, allHolidayDates)

        val recordsByStudent = periodRecords.groupBy { it.studentId }
        val statusGrid = HashMap<String, Map<String, AttendanceStatus>>(filteredStudents.size)
        val studentReports = filteredStudents.map { student ->
            val recs = recordsByStudent[student.id].orEmpty()
            val perDate = HashMap<String, AttendanceStatus>(recs.size)
            var p = 0
            var a = 0
            var l = 0
            var lv = 0
            recs.forEach { rec ->
                val st = AttendanceStatus.fromCode(rec.status) ?: return@forEach
                perDate[rec.dateIso] = st
                when (st) {
                    AttendanceStatus.PRESENT -> p++
                    AttendanceStatus.ABSENT -> a++
                    AttendanceStatus.LATE -> l++
                    AttendanceStatus.LEAVE -> lv++
                }
            }
            statusGrid[student.id] = perDate
            val total = p + a + l
            val pct = if (total == 0) 0 else (((p + l).toFloat() / total) * 100f).roundToInt()
            val streak = streaksByStudent[student.id] ?: 0
            StudentPeriodReport(
                student = student,
                present = p,
                absent = a,
                late = l,
                leave = lv,
                currentStreak = streak,
                achievementTier = AchievementTier.forStats(pct, total)
            )
        }.sortedWith(
            compareByDescending<StudentPeriodReport> { it.total > 0 }
                .thenByDescending { it.percentage }
                .thenByDescending { it.present }
                .thenBy { it.student.rollNumber }
        )

        val topAchievements = studentReports
            .mapNotNull { r ->
                val tier = r.achievementTier ?: return@mapNotNull null
                val reason = when {
                    tier == AchievementTier.PERFECT_STAR && r.currentStreak >= 3 ->
                        "${r.present + r.late}/${r.total} days present • ${r.currentStreak}-day streak"
                    r.currentStreak >= 3 ->
                        "${r.percentage}% regular • ${r.currentStreak}-day streak"
                    else ->
                        "Present ${r.present + r.late} of ${r.total} marked days (${r.percentage}%)"
                }
                StudentAchievement(
                    student = r.student,
                    tier = tier,
                    presentDays = r.present + r.late,
                    totalMarkedDays = r.total,
                    percentage = r.percentage,
                    currentStreak = r.currentStreak,
                    periodLabel = periodLabel,
                    highlightReason = reason
                )
            }
            .sortedWith(
                compareByDescending<StudentAchievement> { it.percentage }
                    .thenByDescending { it.presentDays }
                    .thenByDescending { it.currentStreak }
            )
            .take(5)

        // Class-wise performance comparison across all classes for this period
        val allPeriodRecords = allRecords.filter {
            it.dateIso >= startIso && it.dateIso <= endIso && it.dateIso !in periodHolidays
        }
        val recordsByStudentAll = allPeriodRecords.groupBy { it.studentId }
        val classComparisons = students
            .groupBy { it.className.ifBlank { "General" } }
            .map { (clsName, clsStudents) ->
                var clsPresent = 0
                var clsTotal = 0
                clsStudents.forEach { st ->
                    recordsByStudentAll[st.id].orEmpty().forEach { rec ->
                        val stStatus = AttendanceStatus.fromCode(rec.status) ?: return@forEach
                        if (stStatus == AttendanceStatus.LEAVE) return@forEach
                        clsTotal++
                        if (stStatus == AttendanceStatus.PRESENT || stStatus == AttendanceStatus.LATE) {
                            clsPresent++
                        }
                    }
                }
                val clsRate = if (clsTotal == 0) 0 else ((clsPresent.toFloat() / clsTotal) * 100f).roundToInt()
                ClassComparisonRow(
                    className = clsName,
                    studentCount = clsStudents.size,
                    attendanceRate = clsRate,
                    presentCount = clsPresent,
                    totalMarked = clsTotal
                )
            }
            .sortedWith(
                compareByDescending<ClassComparisonRow> { it.totalMarked > 0 }
                    .thenByDescending { it.attendanceRate }
                    .thenByDescending { it.studentCount }
                    .thenBy { it.className.lowercase() }
            )

        val totalPeriodDays = DateUtils.datesBetween(startIso, endIso, maxDays = 735).size
        val workingDaysInPeriod = (totalPeriodDays - periodHolidays.size).coerceAtLeast(0)

        return PeriodAnalyticsReport(
            timeframe = timeframe,
            periodLabel = periodLabel,
            startIso = startIso,
            endIso = endIso,
            overallPercentage = overallPct,
            totalPeriodDays = totalPeriodDays,
            workingDaysInPeriod = workingDaysInPeriod,
            workingDaysRecorded = workingDays,
            holidayCount = periodHolidays.size,
            averagePresent = avgPresent,
            averageAbsent = avgAbsent,
            totalPresent = totalPresent,
            totalAbsent = totalAbsent,
            totalLate = totalLate,
            chartPoints = chartPoints,
            studentReports = studentReports,
            topAchievements = topAchievements,
            classComparisons = classComparisons,
            registerDates = registerDates,
            holidayDateMap = periodHolidays,
            registerStatusGrid = statusGrid
        )
    }

    /**
     * Splits any report period (Weekly, Monthly, 3-Month Custom, or full Yearly) into ordered
     * calendar-month buckets with exact full-month working days and per-student stats.
     */
    fun buildMonthlyBuckets(report: PeriodAnalyticsReport): List<MonthlyReportBucket> {
        if (report.startIso.isBlank() || report.endIso.isBlank()) return emptyList()
        val allDates = DateUtils.datesBetween(report.startIso, report.endIso, maxDays = 735)
        if (allDates.isEmpty()) return emptyList()

        val grouped = allDates.groupBy { it.take(7) }
        val students = report.studentReports.map { it.student }
        val streakByStudent = report.studentReports.associate { it.student.id to it.currentStreak }

        return grouped.entries.map { (ym, dates) ->
            val holidayCount = dates.count { it in report.holidayDateMap }
            val workingDays = (dates.size - holidayCount).coerceAtLeast(0)
            val markedDateSet = HashSet<String>()
            var monthP = 0
            var monthA = 0
            var monthL = 0

            val perStudent = students.map { st ->
                val stGrid = report.registerStatusGrid[st.id].orEmpty()
                var p = 0
                var a = 0
                var l = 0
                var lv = 0
                dates.forEach { d ->
                    if (d !in report.holidayDateMap) {
                        when (stGrid[d]) {
                            AttendanceStatus.PRESENT -> {
                                p++; monthP++; markedDateSet.add(d)
                            }
                            AttendanceStatus.ABSENT -> {
                                a++; monthA++; markedDateSet.add(d)
                            }
                            AttendanceStatus.LATE -> {
                                l++; monthL++; markedDateSet.add(d)
                            }
                            AttendanceStatus.LEAVE -> {
                                lv++; markedDateSet.add(d)
                            }
                            null -> Unit
                        }
                    }
                }
                val sTotal = p + a + l
                val sPct = if (sTotal == 0) 0 else (((p + l).toFloat() / sTotal) * 100f).roundToInt()
                StudentPeriodReport(
                    student = st,
                    present = p,
                    absent = a,
                    late = l,
                    leave = lv,
                    currentStreak = streakByStudent[st.id] ?: 0,
                    achievementTier = AchievementTier.forStats(sPct, sTotal)
                )
            }

            val totalMarked = monthP + monthA + monthL
            val pct = if (totalMarked == 0) 0 else (((monthP + monthL).toFloat() / totalMarked) * 100f).roundToInt()

            val firstParts = ym.split("-")
            val y = firstParts.getOrNull(0)?.toIntOrNull() ?: 2026
            val mIdx = (firstParts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
            val fullMonthName = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            ).getOrElse(mIdx) { ym }
            val monthLabel = "$fullMonthName $y"

            val monthTopAchievements = perStudent
                .mapNotNull { r ->
                    val tier = r.achievementTier ?: return@mapNotNull null
                    val reason = if (r.currentStreak >= 3) {
                        "${r.present + r.late}/${r.total} days present • ${r.currentStreak}-day streak"
                    } else {
                        "Present ${r.present + r.late} of ${r.total} marked days (${r.percentage}%)"
                    }
                    StudentAchievement(
                        student = r.student,
                        tier = tier,
                        presentDays = r.present + r.late,
                        totalMarkedDays = r.total,
                        percentage = r.percentage,
                        currentStreak = r.currentStreak,
                        periodLabel = monthLabel,
                        highlightReason = reason
                    )
                }
                .sortedWith(
                    compareByDescending<StudentAchievement> { it.percentage }
                        .thenByDescending { it.presentDays }
                        .thenByDescending { it.currentStreak }
                )
                .take(5)

            MonthlyReportBucket(
                yearMonthKey = ym,
                monthLabel = monthLabel,
                dates = dates,
                totalDays = dates.size,
                holidayCount = holidayCount,
                workingDays = workingDays,
                markedDays = markedDateSet.size,
                totalPresent = monthP,
                totalAbsent = monthA,
                totalLate = monthL,
                overallPercentage = pct,
                studentReports = perStudent,
                topAchievements = monthTopAchievements
            )
        }
    }

    private fun buildBarPoint(
        key: String,
        label: String,
        fullLabel: String,
        records: List<AttendanceRecord>
    ): ChartBarPoint {
        val p = records.count { it.status == AttendanceStatus.PRESENT.code }
        val a = records.count { it.status == AttendanceStatus.ABSENT.code }
        val l = records.count { it.status == AttendanceStatus.LATE.code }
        val total = p + a + l
        val pct = if (total == 0) 0 else (((p + l).toFloat() / total) * 100f).roundToInt()
        return ChartBarPoint(
            key = key,
            label = label,
            fullLabel = fullLabel,
            present = p,
            absent = a,
            late = l,
            percentage = pct
        )
    }
}
