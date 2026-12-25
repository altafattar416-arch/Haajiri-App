package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppLanguage
import com.example.reminder.ReminderScheduler
import com.example.util.DateUtils

/**
 * Lightweight, instant-rendering Android Home Screen Widget showing today's Present/Absent/Late
 * counts and a 1-tap "Mark Attendance Now" launch button directly into Haajiri Attendance.
 */
class HaajiriWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        private const val PREFS_NAME = "haajiri_widget_snapshot"
        private const val KEY_DATE_ISO = "date_iso"
        private const val KEY_INSTITUTE = "institute"
        private const val KEY_PRESENT = "present"
        private const val KEY_ABSENT = "absent"
        private const val KEY_LATE_LEAVE = "late_leave"
        private const val KEY_TOTAL = "total"
        private const val KEY_RATE = "rate"
        private const val KEY_HOLIDAY_REASON = "holiday_reason"
        private const val KEY_IS_URDU = "is_urdu"

        fun syncSnapshotAndRefresh(
            context: Context,
            dateIso: String,
            instituteName: String,
            present: Int,
            absent: Int,
            lateAndLeave: Int,
            totalStudents: Int,
            attendanceRate: Int,
            holidayReason: String?,
            language: AppLanguage
        ) {
            val appContext = context.applicationContext
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DATE_ISO, dateIso)
                .putString(KEY_INSTITUTE, instituteName.ifBlank { "Haajiri" })
                .putInt(KEY_PRESENT, present)
                .putInt(KEY_ABSENT, absent)
                .putInt(KEY_LATE_LEAVE, lateAndLeave)
                .putInt(KEY_TOTAL, totalStudents)
                .putInt(KEY_RATE, attendanceRate)
                .putString(KEY_HOLIDAY_REASON, holidayReason ?: "")
                .putBoolean(KEY_IS_URDU, language == AppLanguage.URDU)
                .apply()

            runCatching {
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, HaajiriWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                for (id in ids) {
                    updateWidget(appContext, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedDate = sp.getString(KEY_DATE_ISO, "") ?: ""
            val today = DateUtils.todayIso()
            val isSameDay = savedDate == today

            val institute = sp.getString(KEY_INSTITUTE, "Haajiri")?.ifBlank { "Haajiri" } ?: "Haajiri"
            val present = if (isSameDay) sp.getInt(KEY_PRESENT, 0) else 0
            val absent = if (isSameDay) sp.getInt(KEY_ABSENT, 0) else 0
            val lateLeave = if (isSameDay) sp.getInt(KEY_LATE_LEAVE, 0) else 0
            val rate = if (isSameDay) sp.getInt(KEY_RATE, 0) else 0
            val holidayReason = if (isSameDay) sp.getString(KEY_HOLIDAY_REASON, "") ?: "" else ""
            val isUrdu = sp.getBoolean(KEY_IS_URDU, false)

            val views = RemoteViews(context.packageName, R.layout.widget_haajiri)
            views.setTextViewText(R.id.widget_title, institute)
            views.setTextViewText(R.id.widget_date, DateUtils.formatMediumDate(today))
            views.setTextViewText(
                R.id.widget_rate_badge,
                if (holidayReason.isNotBlank()) {
                    if (isUrdu) "تعطیل" else "Holiday"
                } else {
                    "$rate%"
                }
            )
            views.setTextViewText(R.id.widget_present_count, present.toString())
            views.setTextViewText(R.id.widget_absent_count, absent.toString())
            views.setTextViewText(R.id.widget_late_count, lateLeave.toString())
            views.setTextViewText(R.id.widget_present_label, if (isUrdu) "حاضر" else "Present")
            views.setTextViewText(R.id.widget_absent_label, if (isUrdu) "غیر حاضر" else "Absent")
            views.setTextViewText(R.id.widget_late_label, if (isUrdu) "تاخیر/رخصت" else "Late/LV")
            views.setTextViewText(
                R.id.widget_mark_button,
                if (isUrdu) "آج کی حاضری لگائیں" else "Mark Attendance Now"
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_ATTENDANCE, true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                3001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_mark_button, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
