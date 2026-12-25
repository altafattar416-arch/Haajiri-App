package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.AwardType
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.AwardRecord
import com.example.data.remote.Holiday
import com.example.data.remote.LessonProgress
import com.example.data.remote.Student
import com.example.util.DateUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Immutable
data class AutoAwardCandidate(
    val student: Student,
    val awardType: AwardType,
    val awardTitle: String,
    val periodLabel: String,
    val citation: String,
    val percentage: Int,
    val presentDays: Int,
    val totalDays: Int,
    val streakDays: Int,
    val deltaImprovement: Int = 0,
    val serialNumber: String,
    val deterministicAwardId: String
)

@Immutable
data class StudentStarWallet(
    val student: Student,
    val totalStars: Int,
    val presentStars: Int,
    val onTimeBonusStars: Int,
    val weeklyBonusStars: Int,
    val sabaqStars: Int,
    val certificateStars: Int,
    val attendanceRate: Int,
    val certificatesCount: Int
)

@Immutable
data class AutoAwardsBundle(
    val weeklyChampions: List<AutoAwardCandidate> = emptyList(),
    val monthlyStars: List<AutoAwardCandidate> = emptyList(),
    val yearlyLegends: List<AutoAwardCandidate> = emptyList(),
    val risingStars: List<AutoAwardCandidate> = emptyList(),
    val mostImproved: List<AutoAwardCandidate> = emptyList(),
    val newStudents: List<Student> = emptyList(),
    val starWallets: List<StudentStarWallet> = emptyList(),
    val weekLabel: String = "",
    val monthLabel: String = "",
    val yearLabel: String = ""
)

object AwardsAnalytics {

    private val shortFmt = DateTimeFormatter.ofPattern("MMM d")
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy")

    fun computeBundle(
        students: List<Student>,
        records: List<AttendanceRecord>,
        holidays: List<Holiday>,
        lessons: List<LessonProgress>,
        awards: List<AwardRecord>,
        referenceDateIso: String = DateUtils.todayIso()
    ): AutoAwardsBundle {
        val activeStudents = students.filter { !it.archived }
        if (activeStudents.isEmpty()) return AutoAwardsBundle()

        val refDate = runCatching { LocalDate.parse(referenceDateIso) }.getOrElse { LocalDate.now() }
        val yearStr = refDate.year.toString()
        val holidayDates = holidays.map { it.dateIso }.toSet()

        // Collapse to MORNING (or best primary status per student per date)
        val primaryRecords = records
            .filter {
                val sess = AttendanceSession.fromCode(it.session)
                sess == AttendanceSession.MORNING
            }
            .groupBy { it.studentId }

        val weekStart = refDate.minusDays(6)
        val weekLabel = "${weekStart.format(shortFmt)} – ${refDate.format(shortFmt)}, ${refDate.year}"
        val weekKey = "${refDate.year}_W${refDate.dayOfYear / 7}"

        val monthStart = refDate.withDayOfMonth(1)
        val monthLabel = refDate.format(monthYearFmt)
        val monthKey = "${refDate.year}_M${refDate.monthValue}"

        val yearStart = LocalDate.of(refDate.year, 1, 1)
        val yearLabel = "Year ${refDate.year}"

        val prev14Start = refDate.minusDays(27)
        val prev14End = refDate.minusDays(14)
        val last14Start = refDate.minusDays(13)

        val weeklyList = mutableListOf<AutoAwardCandidate>()
        val monthlyList = mutableListOf<AutoAwardCandidate>()
        val yearlyList = mutableListOf<AutoAwardCandidate>()
        val risingList = mutableListOf<AutoAwardCandidate>()
        val improvedList = mutableListOf<AutoAwardCandidate>()
        val newStudentsList = mutableListOf<Student>()

        val lessonsByStudent = lessons.groupBy { it.studentId }
        val awardsByStudent = awards.groupBy { it.studentId }
        val wallets = mutableListOf<StudentStarWallet>()

        for (student in activeStudents) {
            val sRecords = (primaryRecords[student.id] ?: emptyList())
                .filter { it.dateIso !in holidayDates }
                .sortedBy { it.dateIso }

            val dateMap = sRecords.associateBy { it.dateIso }

            // Helper to compute rate in inclusive LocalDate window
            fun statsIn(start: LocalDate, end: LocalDate): Triple<Int, Int, Int> {
                val sIso = start.toString()
                val eIso = end.toString()
                var p = 0
                var l = 0
                var a = 0
                for (r in sRecords) {
                    if (r.dateIso in sIso..eIso) {
                        when (AttendanceStatus.fromCode(r.status)) {
                            AttendanceStatus.PRESENT -> p++
                            AttendanceStatus.LATE -> l++
                            AttendanceStatus.ABSENT -> a++
                            else -> Unit
                        }
                    }
                }
                val total = p + l + a
                val pct = if (total == 0) 0 else (((p + l).toFloat() / total) * 100f).roundToInt()
                return Triple(p + l, total, pct)
            }

            // Current attendance streak
            var streak = 0
            for (r in sRecords.sortedByDescending { it.dateIso }) {
                val st = AttendanceStatus.fromCode(r.status)
                if (st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE) {
                    streak++
                } else if (st == AttendanceStatus.ABSENT) {
                    break
                }
            }

            val cleanRoll = student.rollNumber.filter { it.isLetterOrDigit() }.ifBlank { "S" }.take(6)

            // 1. Weekly Champion (100% / 0 absent in last 7 days, min 2 marked days)
            val (wP, wT, wPct) = statsIn(weekStart, refDate)
            if (wT >= 2 && wPct == 100) {
                weeklyList += AutoAwardCandidate(
                    student = student,
                    awardType = AwardType.WEEKLY_CHAMPION,
                    awardTitle = "Weekly Champion Award",
                    periodLabel = "Weekly 100% • $weekLabel",
                    citation = "For achieving 100% perfect attendance ($wP/$wT days) with zero absences this week. Keep shining!",
                    percentage = wPct,
                    presentDays = wP,
                    totalDays = wT,
                    streakDays = streak,
                    serialNumber = "HJ-WK-$yearStr-$cleanRoll",
                    deterministicAwardId = "wk_${weekKey}_${student.id}"
                )
            }

            // 2. Monthly Star (90%+ this month, min 4 marked days)
            val (mP, mT, mPct) = statsIn(monthStart, refDate)
            if (mT >= 4 && mPct >= 90) {
                val label = if (mPct == 100) "Gold Monthly Star" else "Monthly Star Achiever"
                monthlyList += AutoAwardCandidate(
                    student = student,
                    awardType = AwardType.MONTHLY_STAR,
                    awardTitle = label,
                    periodLabel = "$monthLabel • $mPct%",
                    citation = "For outstanding regularity and $mPct% attendance ($mP/$mT days) throughout $monthLabel.",
                    percentage = mPct,
                    presentDays = mP,
                    totalDays = mT,
                    streakDays = streak,
                    serialNumber = "HJ-MO-${refDate.year}${refDate.monthValue.toString().padStart(2, '0')}-$cleanRoll",
                    deterministicAwardId = "mo_${monthKey}_${student.id}"
                )
            }

            // 3. Yearly Legend (90%+ this year, min 10 marked days)
            val (yP, yT, yPct) = statsIn(yearStart, refDate)
            if (yT >= 10 && yPct >= 90) {
                val title = if (yPct == 100) "Annual Perfect Legend" else "Annual Best Attendance"
                yearlyList += AutoAwardCandidate(
                    student = student,
                    awardType = AwardType.YEARLY_LEGEND,
                    awardTitle = title,
                    periodLabel = "$yearLabel • $yPct%",
                    citation = "In recognition of exemplary year-round dedication with $yPct% attendance ($yP/$yT days) during $yearLabel.",
                    percentage = yPct,
                    presentDays = yP,
                    totalDays = yT,
                    streakDays = streak,
                    serialNumber = "HJ-YR-$yearStr-$cleanRoll",
                    deterministicAwardId = "yr_${yearStr}_${student.id}"
                )
            }

            // 4. New Students & Rising Star (first record within 21 days OR 0 records yet)
            val firstIso = sRecords.firstOrNull()?.dateIso
            val isNewByHistory = firstIso == null || runCatching {
                LocalDate.parse(firstIso) >= refDate.minusDays(21)
            }.getOrDefault(false)
            if (isNewByHistory) {
                newStudentsList += student
                if (wT >= 2 && wPct >= 80) {
                    risingList += AutoAwardCandidate(
                        student = student,
                        awardType = AwardType.RISING_STAR,
                        awardTitle = "Rising Star Award",
                        periodLabel = "Great Beginning • $wPct%",
                        citation = "For a wonderful and disciplined start in class with $wPct% attendance in the first weeks!",
                        percentage = wPct,
                        presentDays = wP,
                        totalDays = wT,
                        streakDays = streak,
                        serialNumber = "HJ-RS-$yearStr-$cleanRoll",
                        deterministicAwardId = "rs_${monthKey}_${student.id}"
                    )
                }
            }

            // 5. Most Improved / Comeback Star (+12% jump over prior 14 days)
            val (_, pT, pPct) = statsIn(prev14Start, prev14End)
            val (lP, lT, lPct) = statsIn(last14Start, refDate)
            val delta = lPct - pPct
            if (pT >= 3 && lT >= 3 && delta >= 12) {
                improvedList += AutoAwardCandidate(
                    student = student,
                    awardType = AwardType.MOST_IMPROVED,
                    awardTitle = "Most Improved Star",
                    periodLabel = "+$delta% Comeback",
                    citation = "For remarkable improvement in attendance, rising from $pPct% to $lPct% (+$delta%) through sincere effort!",
                    percentage = lPct,
                    presentDays = lP,
                    totalDays = lT,
                    streakDays = streak,
                    deltaImprovement = delta,
                    serialNumber = "HJ-IM-$yearStr-$cleanRoll",
                    deterministicAwardId = "im_${monthKey}_${student.id}"
                )
            }

            // 6. Star Points / Reward Wallet calculation
            val allPresent = sRecords.count { AttendanceStatus.fromCode(it.status) == AttendanceStatus.PRESENT }
            val allLate = sRecords.count { AttendanceStatus.fromCode(it.status) == AttendanceStatus.LATE }
            val allAbsent = sRecords.count { AttendanceStatus.fromCode(it.status) == AttendanceStatus.ABSENT }
            val allTotal = allPresent + allLate + allAbsent
            val overallRate = if (allTotal == 0) 0 else (((allPresent + allLate).toFloat() / allTotal) * 100f).roundToInt()

            val presentStars = allPresent * 2 + allLate * 1
            val onTimeBonusStars = allPresent * 1
            val perfectWeekCount = dateMap.values
                .groupBy { runCatching { LocalDate.parse(it.dateIso).let { d -> d.year * 100 + (d.dayOfYear / 7) } }.getOrDefault(0) }
                .count { (_, weekRecs) ->
                    val countable = weekRecs.filter { AttendanceStatus.fromCode(it.status) != AttendanceStatus.LEAVE }
                    countable.size >= 4 && countable.none { AttendanceStatus.fromCode(it.status) == AttendanceStatus.ABSENT }
                }
            val weeklyBonusStars = perfectWeekCount * 10
            val sabaqStars = (lessonsByStudent[student.id]?.size ?: 0) * 5
            val certsCount = awardsByStudent[student.id]?.size ?: 0
            val certStars = certsCount * 10

            wallets += StudentStarWallet(
                student = student,
                totalStars = presentStars + onTimeBonusStars + weeklyBonusStars + sabaqStars + certStars,
                presentStars = presentStars,
                onTimeBonusStars = onTimeBonusStars,
                weeklyBonusStars = weeklyBonusStars,
                sabaqStars = sabaqStars,
                certificateStars = certStars,
                attendanceRate = overallRate,
                certificatesCount = certsCount
            )
        }

        return AutoAwardsBundle(
            weeklyChampions = weeklyList.sortedWith(compareByDescending<AutoAwardCandidate> { it.streakDays }.thenBy { it.student.name }),
            monthlyStars = monthlyList.sortedWith(compareByDescending<AutoAwardCandidate> { it.percentage }.thenByDescending { it.presentDays }),
            yearlyLegends = yearlyList.sortedWith(compareByDescending<AutoAwardCandidate> { it.percentage }.thenByDescending { it.presentDays }),
            risingStars = risingList.sortedByDescending { it.percentage },
            mostImproved = improvedList.sortedByDescending { it.deltaImprovement },
            newStudents = newStudentsList.sortedBy { it.name.lowercase() },
            starWallets = wallets.sortedWith(compareByDescending<StudentStarWallet> { it.totalStars }.thenByDescending { it.attendanceRate }),
            weekLabel = weekLabel,
            monthLabel = monthLabel,
            yearLabel = yearLabel
        )
    }
}
