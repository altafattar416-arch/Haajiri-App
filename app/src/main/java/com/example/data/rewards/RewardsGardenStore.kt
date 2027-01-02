package com.example.data.rewards

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.Holiday
import com.example.ui.StudentStarWallet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * ClassDojo / Finch-style growing plant/tree stage derived from live attendance & stars.
 */
enum class TreeStage(
    val level: Int,
    val labelEn: String,
    val labelUr: String,
    val shortBadge: String,
    val minScore: Int
) {
    SEED(1, "Beej (Seed)", "بیج", "Seed", 0),
    SPROUT(2, "Paudha (Sprout)", "پودا", "Sprout", 3),
    BUD(3, "Kali (Bud)", "کلی", "Bud", 8),
    FLOWER(4, "Phool (Flower)", "پھول", "Flower", 16),
    LUSH_TREE(5, "Hara Ped (Tree)", "ہرا درخت", "Tree", 28),
    GOLDEN_TREE(6, "Jannat Tree", "سنہرا درخت", "Jannat", 45);

    companion object {
        fun forProgress(presentDays: Int, streakDays: Int): TreeStage {
            val score = presentDays + (streakDays * 2)
            return entries.lastOrNull { score >= it.minScore } ?: SEED
        }
    }
}

/**
 * Duolingo-style competitive league tiers based on total combined stars (base + mystery bonuses).
 */
enum class RewardLeague(
    val labelEn: String,
    val labelUr: String,
    val minStars: Int
) {
    BRONZE("Bronze League", "کانسی لیگ", 0),
    SILVER("Silver League", "چاندی لیگ", 40),
    GOLD("Gold League", "سونا لیگ", 100),
    DIAMOND("Diamond League", "ہیرا لیگ", 200);

    companion object {
        fun forStars(totalStars: Int): RewardLeague =
            entries.lastOrNull { totalStars >= it.minStars } ?: BRONZE
    }
}

/**
 * Free Fire / Brawl Stars style daily Lucky Spin & Mystery Box rewards.
 */
@Immutable
data class SpinRewardOption(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val subtitleEn: String,
    val bonusStars: Int,
    val isJackpot: Boolean = false
)

val DAILY_SPIN_REWARDS: List<SpinRewardOption> = listOf(
    SpinRewardOption("star_3", "+3 Stars", "۳ ستارے", "Shabash bonus!", 3),
    SpinRewardOption("front_seat", "Front Seat Pass", "آگے بیٹھنے کا پاس", "Special seat +2 stars", 2),
    SpinRewardOption("star_5", "+5 Stars", "۵ ستارے", "Super attendance!", 5),
    SpinRewardOption("dua_special", "Dua of the Day", "آج کی خاص دعا", "Special Dua +2 stars", 2),
    SpinRewardOption("crown", "Golden Crown", "سنہرا تاج", "Star crown +7 stars", 7, isJackpot = true),
    SpinRewardOption("ustad_gift", "Ustad Gift", "استاد کا تحفہ", "Surprise treat +4 stars", 4),
    SpinRewardOption("star_10", "+10 Jackpot!", "۱۰ جیک پاٹ!", "Mega lucky stars!", 10, isJackpot = true),
    SpinRewardOption("clap_honor", "Class Salaam", "کلاس کی شاباشی", "Big round of applause +3", 3)
)

@Immutable
data class SpinHistoryEntry(
    val studentId: String,
    val studentName: String,
    val dateIso: String,
    val rewardTitle: String,
    val bonusStars: Int
)

@Immutable
data class StudentGardenProfile(
    val wallet: StudentStarWallet,
    val baseStars: Int,
    val bonusStars: Int,
    val comebackBonusStars: Int,
    val combinedStars: Int,
    val presentDaysTotal: Int,
    val presentDaysThisWeek: Int,
    val streakDays: Int,
    val shieldCount: Int,
    val shieldSavedStreak: Boolean,
    val isPresentToday: Boolean,
    val isComebackToday: Boolean,
    val spunToday: Boolean,
    val lastRewardTitle: String,
    val treeStage: TreeStage,
    val league: RewardLeague
)

@Immutable
data class RewardsGardenSnapshot(
    val profiles: List<StudentGardenProfile> = emptyList(),
    val todayPresentCount: Int = 0,
    val totalStudents: Int = 0,
    val todayAttendancePercent: Int = 0,
    val weeklyPresentCount: Int = 0,
    val weeklyPossibleCount: Int = 0,
    val weeklyAttendancePercent: Int = 0,
    val weeklyMissionTargetPercent: Int = 85,
    val missionCompleted: Boolean = false,
    val totalGardenStars: Int = 0,
    val activeShieldsCount: Int = 0,
    val comebackCountToday: Int = 0,
    val gardenHealthScore: Int = 0,
    val spinHistory: List<SpinHistoryEntry> = emptyList(),
    val weekSpinsCount: Int = 0
)

/**
 * Isolated local SharedPreferences store for Mystery Box / Lucky Spin bonuses.
 * Keeps Firestore schemas and existing student/attendance/fee data 100% untouched.
 */
object RewardsGardenStore {
    private const val PREFS_NAME = "haajiri_rewards_garden_v1"
    private const val KEY_BONUS_PREFIX = "bonus_"
    private const val KEY_LAST_SPIN_PREFIX = "last_spin_date_"
    private const val KEY_LAST_REWARD_PREFIX = "last_reward_"
    private const val KEY_RECENT_HISTORY = "recent_spin_history_v1"
    private const val MAX_HISTORY = 12

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBonusStars(context: Context, studentId: String): Int =
        prefs(context).getInt("$KEY_BONUS_PREFIX$studentId", 0).coerceAtLeast(0)

    fun getLastSpinDate(context: Context, studentId: String): String =
        prefs(context).getString("$KEY_LAST_SPIN_PREFIX$studentId", "") ?: ""

    fun getLastRewardTitle(context: Context, studentId: String): String =
        prefs(context).getString("$KEY_LAST_REWARD_PREFIX$studentId", "") ?: ""

    fun hasSpunOnDate(context: Context, studentId: String, dateIso: String): Boolean =
        getLastSpinDate(context, studentId) == dateIso

    fun recordSpinReward(
        context: Context,
        studentId: String,
        studentName: String,
        dateIso: String,
        reward: SpinRewardOption
    ) {
        val sp = prefs(context)
        val currentBonus = sp.getInt("$KEY_BONUS_PREFIX$studentId", 0).coerceAtLeast(0)
        val safeName = studentName.replace("|", " ").replace("\n", " ").trim()
        val safeTitle = reward.titleEn.replace("|", " ").replace("\n", " ").trim()
        val entryLine = "$studentId|$safeName|$dateIso|$safeTitle|${reward.bonusStars}"
        val existing = getRawHistory(sp)
        val updated = (listOf(entryLine) + existing).take(MAX_HISTORY)

        sp.edit()
            .putInt("$KEY_BONUS_PREFIX$studentId", currentBonus + reward.bonusStars)
            .putString("$KEY_LAST_SPIN_PREFIX$studentId", dateIso)
            .putString("$KEY_LAST_REWARD_PREFIX$studentId", reward.titleEn)
            .putString(KEY_RECENT_HISTORY, updated.joinToString("\n"))
            .apply()
    }

    fun getRecentHistory(context: Context): List<SpinHistoryEntry> {
        return getRawHistory(prefs(context)).mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 5) null
            else SpinHistoryEntry(
                studentId = parts[0],
                studentName = parts[1],
                dateIso = parts[2],
                rewardTitle = parts[3],
                bonusStars = parts[4].toIntOrNull() ?: 0
            )
        }
    }

    fun getVersionToken(context: Context): String {
        val sp = prefs(context)
        return sp.getString(KEY_RECENT_HISTORY, "") ?: ""
    }

    private fun getRawHistory(sp: SharedPreferences): List<String> {
        val raw = sp.getString(KEY_RECENT_HISTORY, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().filter { it.isNotBlank() }.toList()
    }
}

object RewardsGardenCalculator {

    private const val COMEBACK_BONUS_STARS = 5
    private const val WEEKLY_TARGET_PERCENT = 85

    /**
     * Pure calculator combining existing Star Wallets, live Attendance Records, Holidays,
     * and isolated Lucky Spin bonus stars into a full Class Garden & Leagues snapshot.
     */
    fun computeSnapshot(
        context: Context,
        wallets: List<StudentStarWallet>,
        attendanceRecords: List<AttendanceRecord>,
        holidays: List<Holiday>,
        todayIso: String
    ): RewardsGardenSnapshot {
        if (wallets.isEmpty()) return RewardsGardenSnapshot()

        val refDate = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        val weekStart = refDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val holidayDates = holidays.map { it.dateIso }.toSet()

        // Collapse records to best primary status per (studentId, dateIso), prioritizing MORNING.
        val statusByStudentDate = HashMap<String, HashMap<String, AttendanceStatus>>()
        val recordedActiveDates = HashSet<String>()

        for (rec in attendanceRecords) {
            if (rec.dateIso.isBlank() || rec.studentId.isBlank()) continue
            if (rec.dateIso in holidayDates) continue
            val status = AttendanceStatus.fromCode(rec.status) ?: continue
            val session = AttendanceSession.fromCode(rec.session)
            val perDate = statusByStudentDate.getOrPut(rec.studentId) { HashMap() }
            val existing = perDate[rec.dateIso]
            if (existing == null || session == AttendanceSession.MORNING || isBetterStatus(status, existing)) {
                perDate[rec.dateIso] = status
            }
            recordedActiveDates.add(rec.dateIso)
        }

        val sortedClassDatesDesc = recordedActiveDates
            .filter { dateIso ->
                val d = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                d != null && !d.isAfter(refDate)
            }
            .sortedDescending()

        val weekDates = sortedClassDatesDesc.filter { dateIso ->
            val d = runCatching { LocalDate.parse(dateIso) }.getOrNull()
            d != null && !d.isBefore(weekStart) && !d.isAfter(refDate)
        }

        var todayPresentCount = 0
        var weeklyPresentCount = 0
        var weeklyPossibleCount = 0
        var activeShieldsCount = 0
        var comebackCountToday = 0

        val profiles = wallets.map { wallet ->
            val sid = wallet.student.id
            val perDate = statusByStudentDate[sid].orEmpty()

            val presentDaysTotal = perDate.values.count {
                it == AttendanceStatus.PRESENT || it == AttendanceStatus.LATE
            }
            val presentDaysThisWeek = weekDates.count { dateIso ->
                val st = perDate[dateIso]
                st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE
            }
            val markedDaysThisWeek = weekDates.count { perDate.containsKey(it) }
            weeklyPresentCount += presentDaysThisWeek
            weeklyPossibleCount += markedDaysThisWeek

            val todayStatus = perDate[todayIso]
            val isPresentToday = todayStatus == AttendanceStatus.PRESENT || todayStatus == AttendanceStatus.LATE
            if (isPresentToday) todayPresentCount++

            // Calculate streak with automatic 1-day Streak Freeze Shield earned per 7 present days.
            val streakResult = computeStreakWithShield(
                sortedClassDatesDesc = sortedClassDatesDesc,
                perDate = perDate,
                totalPresent = presentDaysTotal,
                todayIso = todayIso
            )
            if (streakResult.shieldAvailable > 0) activeShieldsCount++

            // Comeback bonus: student is present today after missing the prior 2+ class days.
            val isComebackToday = isPresentToday && isReturningAfterGap(
                sortedClassDatesDesc = sortedClassDatesDesc,
                perDate = perDate,
                todayIso = todayIso
            )
            if (isComebackToday) comebackCountToday++
            val comebackBonus = if (isComebackToday) COMEBACK_BONUS_STARS else 0

            val bonusStars = RewardsGardenStore.getBonusStars(context, sid)
            val spunToday = RewardsGardenStore.hasSpunOnDate(context, sid, todayIso)
            val lastReward = RewardsGardenStore.getLastRewardTitle(context, sid)
            val combinedStars = wallet.totalStars + bonusStars + comebackBonus

            val treeStage = TreeStage.forProgress(presentDaysTotal, streakResult.streak)
            val league = RewardLeague.forStars(combinedStars)

            StudentGardenProfile(
                wallet = wallet,
                baseStars = wallet.totalStars,
                bonusStars = bonusStars,
                comebackBonusStars = comebackBonus,
                combinedStars = combinedStars,
                presentDaysTotal = presentDaysTotal,
                presentDaysThisWeek = presentDaysThisWeek,
                streakDays = streakResult.streak,
                shieldCount = streakResult.shieldAvailable,
                shieldSavedStreak = streakResult.shieldUsed,
                isPresentToday = isPresentToday,
                isComebackToday = isComebackToday,
                spunToday = spunToday,
                lastRewardTitle = lastReward,
                treeStage = treeStage,
                league = league
            )
        }.sortedWith(
            compareByDescending<StudentGardenProfile> { it.combinedStars }
                .thenByDescending { it.streakDays }
                .thenBy { it.wallet.student.name.lowercase() }
        )

        val totalStudents = profiles.size
        val todayPercent = if (totalStudents > 0) {
            ((todayPresentCount * 100f) / totalStudents).roundToInt().coerceIn(0, 100)
        } else 0

        val weeklyPercent = if (weeklyPossibleCount > 0) {
            ((weeklyPresentCount * 100f) / weeklyPossibleCount).roundToInt().coerceIn(0, 100)
        } else todayPercent

        val totalGardenStars = profiles.sumOf { it.combinedStars }
        val healthScore = if (weeklyPossibleCount > 0) {
            ((weeklyPercent * 0.65f) + (todayPercent * 0.35f)).roundToInt().coerceIn(0, 100)
        } else todayPercent

        val history = RewardsGardenStore.getRecentHistory(context)
        val weekSpins = history.count { entry ->
            val d = runCatching { LocalDate.parse(entry.dateIso) }.getOrNull()
            d != null && !d.isBefore(weekStart) && !d.isAfter(refDate)
        }

        return RewardsGardenSnapshot(
            profiles = profiles,
            todayPresentCount = todayPresentCount,
            totalStudents = totalStudents,
            todayAttendancePercent = todayPercent,
            weeklyPresentCount = weeklyPresentCount,
            weeklyPossibleCount = weeklyPossibleCount,
            weeklyAttendancePercent = weeklyPercent,
            weeklyMissionTargetPercent = WEEKLY_TARGET_PERCENT,
            missionCompleted = weeklyPossibleCount > 0 && weeklyPercent >= WEEKLY_TARGET_PERCENT,
            totalGardenStars = totalGardenStars,
            activeShieldsCount = activeShieldsCount,
            comebackCountToday = comebackCountToday,
            gardenHealthScore = healthScore,
            spinHistory = history,
            weekSpinsCount = weekSpins
        )
    }

    private data class StreakCalc(
        val streak: Int,
        val shieldAvailable: Int,
        val shieldUsed: Boolean
    )

    private fun computeStreakWithShield(
        sortedClassDatesDesc: List<String>,
        perDate: Map<String, AttendanceStatus>,
        totalPresent: Int,
        todayIso: String
    ): StreakCalc {
        val earnedShields = (totalPresent / 7).coerceIn(0, 2)
        var streak = 0
        var shieldsLeft = earnedShields
        var usedShield = false

        for (dateIso in sortedClassDatesDesc) {
            val status = perDate[dateIso]
            if (status == null) {
                // If today isn't marked yet for this student, don't break streak.
                if (dateIso == todayIso) continue else continue
            }
            if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) {
                streak++
            } else if (status == AttendanceStatus.LEAVE) {
                // Approved leave pauses streak gently without breaking it.
                continue
            } else {
                // ABSENT: spend 1 earned Streak Freeze Shield if already building momentum.
                if (shieldsLeft > 0 && streak >= 1) {
                    shieldsLeft--
                    usedShield = true
                    continue
                } else {
                    break
                }
            }
        }
        return StreakCalc(
            streak = streak,
            shieldAvailable = shieldsLeft,
            shieldUsed = usedShield
        )
    }

    private fun isReturningAfterGap(
        sortedClassDatesDesc: List<String>,
        perDate: Map<String, AttendanceStatus>,
        todayIso: String
    ): Boolean {
        val priorDates = sortedClassDatesDesc.filter { it < todayIso }.take(4)
        var consecutiveAbsences = 0
        for (dateIso in priorDates) {
            val status = perDate[dateIso] ?: continue
            if (status == AttendanceStatus.ABSENT) {
                consecutiveAbsences++
                if (consecutiveAbsences >= 2) return true
            } else if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) {
                return false
            }
        }
        return false
    }

    private fun isBetterStatus(candidate: AttendanceStatus, current: AttendanceStatus): Boolean {
        fun rank(s: AttendanceStatus) = when (s) {
            AttendanceStatus.PRESENT -> 4
            AttendanceStatus.LATE -> 3
            AttendanceStatus.LEAVE -> 2
            AttendanceStatus.ABSENT -> 1
        }
        return rank(candidate) > rank(current)
    }
}
