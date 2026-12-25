package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.FeeStatus
import com.example.data.model.LessonStatus
import com.example.data.model.NoticeCategory
import com.example.data.model.RemarkCategory
import com.example.data.model.ReportTimeframe
import com.example.data.model.ReportViewMode
import com.example.ui.AchievementTier
import com.example.ui.StudentAchievement
import com.example.ui.StudentAttentionAlert
import com.example.util.PdfReportFormat
import java.util.Calendar

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

/**
 * Instant, zero-restart English / Urdu UI string selector inside Compose.
 * Automatically updates every screen, sheet, dialog, and label when the user toggles language.
 */
@Composable
@ReadOnlyComposable
fun tr(en: String, ur: String): String =
    if (LocalAppLanguage.current == AppLanguage.URDU) ur else en

fun tr(language: AppLanguage, en: String, ur: String): String =
    if (language == AppLanguage.URDU) ur else en

fun localizedGreeting(language: AppLanguage): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> tr(language, "Good morning", "صبح بخیر")
        hour < 17 -> tr(language, "Good afternoon", "سہ پہر بخیر")
        else -> tr(language, "Good evening", "شام بخیر")
    }
}

fun AttendanceStatus.localizedLabel(language: AppLanguage): String = when (this) {
    AttendanceStatus.PRESENT -> tr(language, "Present", "حاضر")
    AttendanceStatus.ABSENT -> tr(language, "Absent", "غیر حاضر")
    AttendanceStatus.LATE -> tr(language, "Late", "تاخیر")
    AttendanceStatus.LEAVE -> tr(language, "Leave", "رخصت")
}

fun AttendanceStatus.localizedPillCode(language: AppLanguage): String = when (this) {
    AttendanceStatus.PRESENT -> tr(language, "P", "ح")
    AttendanceStatus.ABSENT -> tr(language, "A", "غ")
    AttendanceStatus.LATE -> tr(language, "L", "ت")
    AttendanceStatus.LEAVE -> tr(language, "LV", "ر")
}

fun AttendanceSession.localizedShortLabel(language: AppLanguage): String = when (this) {
    AttendanceSession.MORNING -> tr(language, "Morning", "صبح")
    AttendanceSession.EVENING -> tr(language, "Evening", "شام")
    AttendanceSession.EXTRA -> tr(language, "Extra", "اضافی")
}

fun AttendanceSession.localizedFullLabel(language: AppLanguage): String = when (this) {
    AttendanceSession.MORNING -> tr(language, "Morning / Main", "صبح / مرکزی")
    AttendanceSession.EVENING -> tr(language, "Evening Session", "شام کی نشست")
    AttendanceSession.EXTRA -> tr(language, "Extra / Subject", "اضافی / مضمون")
}

fun ReportTimeframe.localizedLabel(language: AppLanguage): String = when (this) {
    ReportTimeframe.WEEKLY -> tr(language, "Weekly", "ہفتہ وار")
    ReportTimeframe.MONTHLY -> tr(language, "Monthly", "ماہانہ")
    ReportTimeframe.YEARLY -> tr(language, "Yearly", "سالانہ")
    ReportTimeframe.CUSTOM -> tr(language, "Custom", "مخصوص")
}

fun ReportViewMode.localizedLabel(language: AppLanguage): String = when (this) {
    ReportViewMode.CARDS -> tr(language, "Cards", "کارڈز")
    ReportViewMode.REGISTER_SHEET -> tr(language, "Register Sheet", "رجسٹر شیٹ")
}

fun PdfReportFormat.localizedLabel(language: AppLanguage): String = when (this) {
    PdfReportFormat.NORMAL -> tr(language, "Normal", "سادہ")
    PdfReportFormat.REGISTER_SHEET -> tr(language, "Register Sheet", "رجسٹر شیٹ")
}

fun PdfReportFormat.localizedDescription(language: AppLanguage): String = when (this) {
    PdfReportFormat.NORMAL -> tr(language, "Summary cards & student list", "خلاصہ اور طلبہ کی فہرست")
    PdfReportFormat.REGISTER_SHEET -> tr(language, "Day-by-day grid register table", "تاریخ وار حاضری رجسٹر ٹیبل")
}

fun AchievementTier.localizedTitle(language: AppLanguage): String = when (this) {
    AchievementTier.PERFECT_STAR -> tr(language, "Perfect Attendance", "مکمل حاضری")
    AchievementTier.TOP_ACTIVE -> tr(language, "Top Active Star", "بہترین فعال طالب علم")
    AchievementTier.REGULAR_STAR -> tr(language, "Regular Achiever", "باقاعدہ کامیاب طالب علم")
}

fun AchievementTier.localizedBadgeLabel(language: AppLanguage): String = when (this) {
    AchievementTier.PERFECT_STAR -> tr(language, "100% Perfect", "100% مکمل")
    AchievementTier.TOP_ACTIVE -> tr(language, "Top Active", "بہترین فعال")
    AchievementTier.REGULAR_STAR -> tr(language, "Regular Star", "باقاعدہ اسٹار")
}

fun AchievementTier.localizedDescription(language: AppLanguage): String = when (this) {
    AchievementTier.PERFECT_STAR -> tr(language, "Zero absences — attended every single class!", "کوئی غیر حاضری نہیں — ہر کلاس میں حاضر!")
    AchievementTier.TOP_ACTIVE -> tr(language, "Outstanding 90%+ regular attendance.", "شاندار 90% یا اس سے زیادہ باقاعدہ حاضری۔")
    AchievementTier.REGULAR_STAR -> tr(language, "Consistent 80%+ attendance performance.", "مسلسل 80% یا اس سے زیادہ اچھی حاضری۔")
}

fun StudentAchievement.localizedReason(language: AppLanguage): String {
    val streak = if (currentStreak >= 2) {
        tr(language, " • ${currentStreak}d streak", " • مسلسل $currentStreak دن")
    } else ""
    return tr(
        language,
        "$presentDays/$totalMarkedDays days present ($percentage%)$streak",
        "$presentDays/$totalMarkedDays دن حاضر ($percentage%)$streak"
    )
}

fun StudentAttentionAlert.localizedReason(language: AppLanguage): String = when {
    consecutiveAbsences >= 3 && attendanceRate30d < 75 && totalMarked30d >= 3 -> tr(
        language,
        "Absent $consecutiveAbsences days in a row • $attendanceRate30d% in 30 days",
        "مسلسل $consecutiveAbsences دن غیر حاضر • 30 دن میں $attendanceRate30d%"
    )
    consecutiveAbsences >= 3 -> tr(
        language,
        "Absent $consecutiveAbsences days in a row",
        "مسلسل $consecutiveAbsences دن غیر حاضر"
    )
    else -> tr(
        language,
        "Low attendance: $attendanceRate30d% in 30 days",
        "کم حاضری: 30 دن میں $attendanceRate30d%"
    )
}

fun AppThemeMode.localizedLabel(language: AppLanguage): String = when (this) {
    AppThemeMode.LIGHT -> tr(language, "Light", "روشن")
    AppThemeMode.DARK -> tr(language, "Dark", "تاریک")
    AppThemeMode.SYSTEM -> tr(language, "System", "سسٹم")
}

fun AlarmSoundStyle.localizedLabel(language: AppLanguage): String = when (this) {
    AlarmSoundStyle.AZAAN_MELODY -> tr(language, "Azaan Call Chime", "اذان کی پُرسکون دھن")
    AlarmSoundStyle.CUSTOM_AUDIO -> tr(language, "Custom Audio / Azaan MP3", "اپنی اذان / آڈیو فائل")
    AlarmSoundStyle.SCHOOL_BELL -> tr(language, "School Bell", "اسکول گھنٹی")
    AlarmSoundStyle.POWER_BELL -> tr(language, "Power Alarm", "تیز الارم")
    AlarmSoundStyle.MORNING_CHIME -> tr(language, "Morning Chime", "صبح کی دھن")
    AlarmSoundStyle.SYSTEM_ALARM -> tr(language, "Device Alarm", "فون الارم")
}

fun AlarmSoundStyle.localizedDescription(language: AppLanguage): String = when (this) {
    AlarmSoundStyle.AZAAN_MELODY -> tr(language, "Peaceful spiritual Hijaz-maqam Azaan melody", "حجاز مقام پر پُرسکون روحانی اذان کی دھن")
    AlarmSoundStyle.CUSTOM_AUDIO -> tr(language, "Play your own Azaan or ringtone MP3 from phone", "اپنے فون سے کوئی بھی اذان یا آڈیو MP3 منتخب کریں")
    AlarmSoundStyle.SCHOOL_BELL -> tr(language, "Bright classic classroom brass bell", "کلاس روم کی کلاسک گھنٹی")
    AlarmSoundStyle.POWER_BELL -> tr(language, "Loud high-energy urgent tri-tone", "بلند اور واضح تیز الارم")
    AlarmSoundStyle.MORNING_CHIME -> tr(language, "Warm musical classroom melody", "صبح کی خوشگوار دھن")
    AlarmSoundStyle.SYSTEM_ALARM -> tr(language, "Your phone's built-in alarm ringtone", "آپ کے فون کی اپنی الارم گھنٹی")
}

fun localizedWeekdayShort(dayOfWeek: Int, language: AppLanguage): String = when (dayOfWeek) {
    1 -> tr(language, "Mon", "پیر")
    2 -> tr(language, "Tue", "منگل")
    3 -> tr(language, "Wed", "بدھ")
    4 -> tr(language, "Thu", "جمعرات")
    5 -> tr(language, "Fri", "جمعہ")
    6 -> tr(language, "Sat", "ہفتہ")
    7 -> tr(language, "Sun", "اتوار")
    else -> tr(language, "Mon", "پیر")
}

fun localizedWeekdayFull(dayOfWeek: Int, language: AppLanguage): String = when (dayOfWeek) {
    1 -> tr(language, "Monday", "پیر")
    2 -> tr(language, "Tuesday", "منگل")
    3 -> tr(language, "Wednesday", "بدھ")
    4 -> tr(language, "Thursday", "جمعرات")
    5 -> tr(language, "Friday", "جمعہ")
    6 -> tr(language, "Saturday", "ہفتہ")
    7 -> tr(language, "Sunday", "اتوار")
    else -> tr(language, "Monday", "پیر")
}

fun FeeStatus.localizedLabel(language: AppLanguage): String = when (this) {
    FeeStatus.PAID -> tr(language, "Paid", "ادا شدہ")
    FeeStatus.PARTIAL -> tr(language, "Partial", "جزوی")
    FeeStatus.PENDING -> tr(language, "Pending", "بقایا")
}

fun RemarkCategory.localizedLabel(language: AppLanguage): String = when (this) {
    RemarkCategory.REMARK -> tr(language, "Teacher Remark", "استاد کی رائے")
    RemarkCategory.TEST -> tr(language, "Test Marks", "ٹیسٹ نمبر")
    RemarkCategory.BEHAVIOUR -> tr(language, "Behaviour", "اخلاق و رویہ")
}

fun NoticeCategory.localizedLabel(language: AppLanguage): String = when (this) {
    NoticeCategory.HOMEWORK -> tr(language, "Homework", "ہوم ورک")
    NoticeCategory.HOLIDAY -> tr(language, "Holiday Notice", "تعطیل کا اعلان")
    NoticeCategory.EXAM -> tr(language, "Exam Update", "امتحان کی اطلاع")
    NoticeCategory.GENERAL -> tr(language, "General Notice", "عام اطلاع")
}

fun LessonStatus.localizedLabel(language: AppLanguage): String = when (this) {
    LessonStatus.IN_PROGRESS -> tr(language, "In Progress", "جاری ہے")
    LessonStatus.COMPLETED -> tr(language, "Completed", "مکمل")
    LessonStatus.REVISION -> tr(language, "Revision", "دہرائی")
}

fun navTabLabel(route: String, language: AppLanguage): String = when (route) {
    "home" -> tr(language, "Home", "ہوم")
    "attendance" -> tr(language, "Haajiri", "حاضری")
    "qaida" -> tr(language, "Qaida", "قاعدہ")
    "reports" -> tr(language, "Reports", "رپورٹس")
    "settings" -> tr(language, "Settings", "سیٹنگز")
    else -> route
}
