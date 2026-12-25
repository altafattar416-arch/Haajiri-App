package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Calendar-based date utility compatible with Android API 24+ (no java.time desugaring required).
 * All ISO dates follow "yyyy-MM-dd".
 */
object DateUtils {
    private val isoFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }

    fun todayIso(): String = calendarToIso(Calendar.getInstance())

    fun calendarToIso(cal: Calendar): String = isoFormat.get()!!.format(cal.time)

    fun isoToCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormat.get()!!.parse(iso) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun utcMillisToIso(utcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun isoToUtcMillis(iso: String): Long {
        val parts = iso.split("-")
        if (parts.size != 3) return System.currentTimeMillis()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: 2026)
        cal.set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
        cal.set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: 1)
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun addDays(iso: String, days: Int): String {
        val cal = isoToCalendar(iso)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return calendarToIso(cal)
    }

    fun formatFullDate(iso: String): String {
        val cal = isoToCalendar(iso)
        return SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatMediumDate(iso: String): String {
        val cal = isoToCalendar(iso)
        return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatShortDayMonth(iso: String): String {
        val cal = isoToCalendar(iso)
        return SimpleDateFormat("d MMM", Locale.getDefault()).format(cal.time)
    }

    fun formatWeekdayShort(iso: String): String {
        val cal = isoToCalendar(iso)
        return SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
    }

    fun formatTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Never"
        return SimpleDateFormat("d MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(epochMillis))
    }

    fun formatTime12Hour(hour24: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(cal.time)
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    fun hasReachedReminderTime(hour24: Int, minute: Int): Boolean {
        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val reminderMinutes = hour24 * 60 + minute
        return currentMinutes >= reminderMinutes
    }

    /**
     * Returns Monday..Sunday date range for week offset relative to current week (0 = this week, -1 = last week).
     */
    fun weekRange(offsetWeeks: Int): Pair<String, String> {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diffFromMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_YEAR, diffFromMonday + (offsetWeeks * 7))
        val start = calendarToIso(cal)
        cal.add(Calendar.DAY_OF_YEAR, 6)
        val end = calendarToIso(cal)
        return start to end
    }

    fun datesInWeek(offsetWeeks: Int): List<String> {
        val (start, _) = weekRange(offsetWeeks)
        return (0..6).map { addDays(start, it) }
    }

    fun monthRange(offsetMonths: Int): Pair<String, String> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, offsetMonths)
        val start = calendarToIso(cal)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = calendarToIso(cal)
        return start to end
    }

    fun monthLabel(offsetMonths: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, offsetMonths)
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun monthYearPair(offsetMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, offsetMonths)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH) // month 0-based
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): List<String> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..maxDay).map { day ->
            String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
        }
    }

    /**
     * Returns Monday=0..Sunday=6 offset for the 1st day of the given year/month.
     */
    fun firstDayMondayOffset(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    }

    fun yearRange(offsetYears: Int): Pair<String, String> {
        val cal = Calendar.getInstance()
        val targetYear = cal.get(Calendar.YEAR) + offsetYears
        return String.format(Locale.US, "%04d-01-01", targetYear) to
            String.format(Locale.US, "%04d-12-31", targetYear)
    }

    fun yearNumber(offsetYears: Int): Int {
        return Calendar.getInstance().get(Calendar.YEAR) + offsetYears
    }

    fun shortMonthNames(): List<String> = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun datesBetween(startIso: String, endIso: String, maxDays: Int = 730): List<String> {
        val (s, e) = if (startIso <= endIso) startIso to endIso else endIso to startIso
        val result = mutableListOf<String>()
        var current = s
        var count = 0
        while (current <= e && count < maxDays) {
            result.add(current)
            current = addDays(current, 1)
            count++
        }
        return result
    }

    fun formatMonthShortYear(iso: String): String {
        val cal = isoToCalendar(iso)
        return SimpleDateFormat("MMM yy", Locale.getDefault()).format(cal.time)
    }
}
