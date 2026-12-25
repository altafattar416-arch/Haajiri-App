package com.example.data.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class AttendanceStatus(val code: String, val label: String) {
    PRESENT("PRESENT", "Present"),
    ABSENT("ABSENT", "Absent"),
    LATE("LATE", "Late"),
    LEAVE("LEAVE", "Leave");

    companion object {
        fun fromCode(code: String?): AttendanceStatus? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class AppLanguage(val code: String, val label: String, val nativeLabel: String) {
    ENGLISH("EN", "English", "English"),
    URDU("UR", "Urdu", "اردو");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class LessonStatus(val code: String, val label: String) {
    IN_PROGRESS("IN_PROGRESS", "In Progress"),
    COMPLETED("COMPLETED", "Completed"),
    REVISION("REVISION", "Revision");

    companion object {
        fun fromCode(code: String?): LessonStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IN_PROGRESS
    }
}

/**
 * Supports multiple daily sessions (Morning / Main, Evening, Extra Class) while keeping
 * FULL_DAY/MAIN 100% backward-compatible with existing `${dateIso}_${studentId}` records.
 */
enum class AttendanceSession(val code: String, val label: String, val shortLabel: String) {
    MORNING("MORNING", "Morning / Main", "Morning"),
    EVENING("EVENING", "Evening Session", "Evening"),
    EXTRA("EXTRA", "Extra / Subject", "Extra");

    fun recordId(dateIso: String, studentId: String): String {
        return if (this == MORNING) "${dateIso}_${studentId}" else "${dateIso}_${code}_${studentId}"
    }

    companion object {
        fun fromCode(code: String?): AttendanceSession {
            if (code.isNullOrBlank()) return MORNING
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MORNING
        }
    }
}

enum class FeeStatus(val code: String, val label: String) {
    PAID("PAID", "Paid"),
    PARTIAL("PARTIAL", "Partial"),
    PENDING("PENDING", "Pending");

    companion object {
        fun fromCode(code: String?): FeeStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PENDING
    }
}

enum class RemarkCategory(val code: String, val label: String) {
    REMARK("REMARK", "Teacher Remark"),
    TEST("TEST", "Test Marks"),
    BEHAVIOUR("BEHAVIOUR", "Behaviour");

    companion object {
        fun fromCode(code: String?): RemarkCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: REMARK
    }
}

enum class NoticeCategory(val code: String, val label: String) {
    HOMEWORK("HOMEWORK", "Homework"),
    HOLIDAY("HOLIDAY", "Holiday Notice"),
    EXAM("EXAM", "Exam Update"),
    GENERAL("GENERAL", "General Notice");

    companion object {
        fun fromCode(code: String?): NoticeCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HOMEWORK
    }
}

enum class AwardType(val code: String, val labelEn: String, val labelUr: String) {
    WEEKLY_CHAMPION("WEEKLY_CHAMPION", "Weekly Champion", "ہفتے کا چیمپئن"),
    MONTHLY_STAR("MONTHLY_STAR", "Monthly Star", "مہینے کا ستارہ"),
    YEARLY_LEGEND("YEARLY_LEGEND", "Yearly Legend", "سال کا چیمپئن"),
    RISING_STAR("RISING_STAR", "Rising Star", "ابھرتا ہوا ستارہ"),
    MOST_IMPROVED("MOST_IMPROVED", "Most Improved", "بہترین بہتری"),
    MANUAL("MANUAL", "Special Award", "خصوصی انعام");

    companion object {
        fun fromCode(code: String?): AwardType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MANUAL
    }
}

enum class LeaveRequestStatus(val code: String, val labelEn: String, val labelUr: String) {
    APPROVED("APPROVED", "Approved", "منظور شدہ"),
    PENDING("PENDING", "Pending", "زیر التواء"),
    CANCELLED("CANCELLED", "Cancelled", "منسوخ");

    companion object {
        fun fromCode(code: String?): LeaveRequestStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: APPROVED
    }
}

@Immutable
data class InstituteProfile(
    val instituteName: String = "Haajiri Academy",
    val teacherName: String = "",
    val contactPhone: String = "",
    val address: String = "",
    val academicYear: String = "2026-2027",
    val cardSubtitle: String = "Student Identity Card",
    val defaultMonthlyFee: Int = 500,
    val logoThumb: String = "",
    val signatureThumb: String = "",
    val classTeachersJson: String = ""
) {
    /**
     * Parses saved per-class assistant/Ustad mapping stored safely as simple "ClassName=UstadName"
     * newline-separated entries so zero extra migration or JSON crash risk exists.
     */
    fun parseClassTeachers(): Map<String, String> {
        if (classTeachersJson.isBlank()) return emptyMap()
        return classTeachersJson
            .lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null
                else {
                    val cls = line.substring(0, idx).trim()
                    val teacher = line.substring(idx + 1).trim()
                    if (cls.isNotEmpty() && teacher.isNotEmpty()) cls to teacher else null
                }
            }
            .toMap()
    }

    fun teacherForClass(className: String): String {
        val mapped = parseClassTeachers().entries
            .firstOrNull { it.key.equals(className.trim(), ignoreCase = true) }
            ?.value
        return if (!mapped.isNullOrBlank()) mapped else teacherName
    }

    companion object {
        fun encodeClassTeachers(map: Map<String, String>): String {
            return map.entries
                .map { it.key.trim().replace("=", " ") to it.value.trim().replace("\n", " ") }
                .filter { it.first.isNotEmpty() && it.second.isNotEmpty() }
                .sortedBy { it.first.lowercase() }
                .joinToString("\n") { "${it.first}=${it.second}" }
        }
    }
}

enum class ReportTimeframe(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom")
}

enum class ReportViewMode(val label: String) {
    CARDS("Cards"),
    REGISTER_SHEET("Register Sheet")
}

enum class AlarmSoundStyle(val code: String, val label: String, val description: String) {
    AZAAN_MELODY("AZAAN_MELODY", "Azaan Call Chime", "Peaceful spiritual Hijaz-maqam Azaan melody"),
    CUSTOM_AUDIO("CUSTOM_AUDIO", "Custom Audio / Azaan MP3", "Pick any Azaan or ringtone audio file from your phone"),
    SCHOOL_BELL("SCHOOL_BELL", "School Bell", "Bright classic classroom brass bell"),
    POWER_BELL("POWER_BELL", "Power Alarm", "Loud high-energy urgent tri-tone"),
    MORNING_CHIME("MORNING_CHIME", "Morning Chime", "Warm musical classroom melody"),
    SYSTEM_ALARM("SYSTEM_ALARM", "Device Alarm", "Your phone's built-in alarm ringtone");

    companion object {
        fun fromCode(code: String?): AlarmSoundStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SCHOOL_BELL
    }
}

enum class AppThemeMode(val code: String, val label: String) {
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 30,
    val soundStyle: AlarmSoundStyle = AlarmSoundStyle.SCHOOL_BELL,
    val vibrate: Boolean = true,
    val customAudioName: String = ""
)

data class AppPreferences(
    val reminder: ReminderSettings = ReminderSettings(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val lastBackupTimestamp: Long = 0L,
    val sampleInitialized: Boolean = false,
    val lastMarkedDateIso: String = "",
    val lastHolidayDateIso: String = "",
    val appLockEnabled: Boolean = false,
    val instituteProfile: InstituteProfile = InstituteProfile()
)

// Backup JSON Schema (Moshi) — supports String IDs, student photoThumb, manual holidays, and sessions
@JsonClass(generateAdapter = true)
data class HaajiriBackupPayload(
    val app: String = "Haajiri",
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val classes: List<String> = emptyList(),
    val students: List<BackupStudent> = emptyList(),
    val attendance: List<BackupAttendanceRecord> = emptyList(),
    val holidays: List<BackupHoliday> = emptyList(),
    val reminder: BackupReminder? = null
)

@JsonClass(generateAdapter = true)
data class BackupStudent(
    val id: String,
    val name: String,
    val rollNumber: String,
    val className: String,
    val parentContact: String = "",
    val avatarColorIndex: Int = 0,
    val photoThumb: String = ""
)

@JsonClass(generateAdapter = true)
data class BackupAttendanceRecord(
    val studentId: String,
    val dateIso: String,
    val status: String,
    val note: String = "",
    val session: String = ""
)

@JsonClass(generateAdapter = true)
data class BackupHoliday(
    val dateIso: String,
    val reason: String = "Holiday"
)

@JsonClass(generateAdapter = true)
data class BackupReminder(
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val soundStyle: String? = null,
    val vibrate: Boolean? = null
)

enum class RestoreMode {
    REPLACE,
    MERGE
}

data class PendingRestorePreview(
    val payload: HaajiriBackupPayload,
    val studentCount: Int,
    val classCount: Int,
    val recordCount: Int,
    val holidayCount: Int = 0,
    val exportedAt: Long
)
