package com.example.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AlarmSoundStyle
import java.util.Calendar
import java.util.Locale

data class AlarmMirrorSnapshot(
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val soundStyle: AlarmSoundStyle,
    val vibrate: Boolean,
    val lastMarkedDateIso: String,
    val lastHolidayDateIso: String,
    val customAudioName: String = ""
)

/**
 * Schedules exact, Doze-resistant, offline-capable daily attendance alarms and snooze reminders.
 * Uses a high-importance heads-up channel + dedicated lock-screen ReminderAlarmActivity so the
 * reminder popup is guaranteed to appear both on lock-screen and as a heads-up banner!
 */
object ReminderScheduler {
    const val CHANNEL_ID = "haajiri_daily_alarm_v5"
    const val CHANNEL_ID_RINGING = "haajiri_alarm_ringing_v5"
    const val NOTIFICATION_ID = 1001
    private const val REQUEST_CODE_ALARM = 2001
    private const val REQUEST_CODE_SHOW_APP = 2002
    private const val REQUEST_CODE_STOP_ALARM = 2003
    private const val REQUEST_CODE_FULLSCREEN = 2004
    private const val REQUEST_CODE_SNOOZE_ACTION = 2005
    private const val REQUEST_CODE_SNOOZE_ALARM = 2006

    const val EXTRA_OPEN_ATTENDANCE = "extra_open_attendance"
    const val EXTRA_ALREADY_MARKED = "extra_already_marked"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val ACTION_ALARM_TRIGGER = "com.example.haajiri.ACTION_ALARM_TRIGGER"
    const val ACTION_STOP_ALARM = "com.example.haajiri.ACTION_STOP_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.haajiri.ACTION_SNOOZE_ALARM"

    private const val PREFS_MIRROR_NAME = "haajiri_alarm_mirror"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val KEY_SOUND_STYLE = "sound_style"
    private const val KEY_VIBRATE = "vibrate"
    private const val KEY_LAST_MARKED_ISO = "last_marked_iso"
    private const val KEY_LAST_HOLIDAY_ISO = "last_holiday_iso"
    private const val KEY_LAST_TRIGGERED_MINUTE = "last_triggered_minute"
    private const val KEY_CUSTOM_AUDIO_NAME = "custom_audio_name"

    private val ALARM_VIBRATION_PATTERN = longArrayOf(0, 400, 180, 400)
    private val HEADSUP_PULSE_PATTERN = longArrayOf(0, 180)

    fun syncAlarmMirror(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        soundStyle: AlarmSoundStyle,
        vibrate: Boolean,
        lastMarkedDateIso: String,
        lastHolidayDateIso: String,
        customAudioName: String = ""
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_MIRROR_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .putString(KEY_SOUND_STYLE, soundStyle.code)
            .putBoolean(KEY_VIBRATE, vibrate)
            .putString(KEY_LAST_MARKED_ISO, lastMarkedDateIso)
            .putString(KEY_LAST_HOLIDAY_ISO, lastHolidayDateIso)
            .putString(KEY_CUSTOM_AUDIO_NAME, customAudioName)
            .apply()
    }

    fun readAlarmMirror(context: Context): AlarmMirrorSnapshot {
        val sp = context.applicationContext
            .getSharedPreferences(PREFS_MIRROR_NAME, Context.MODE_PRIVATE)
        return AlarmMirrorSnapshot(
            enabled = sp.getBoolean(KEY_ENABLED, true),
            hour = sp.getInt(KEY_HOUR, 9),
            minute = sp.getInt(KEY_MINUTE, 30),
            soundStyle = AlarmSoundStyle.fromCode(sp.getString(KEY_SOUND_STYLE, null)),
            vibrate = sp.getBoolean(KEY_VIBRATE, true),
            lastMarkedDateIso = sp.getString(KEY_LAST_MARKED_ISO, "") ?: "",
            lastHolidayDateIso = sp.getString(KEY_LAST_HOLIDAY_ISO, "") ?: "",
            customAudioName = sp.getString(KEY_CUSTOM_AUDIO_NAME, "") ?: ""
        )
    }

    @Synchronized
    fun markMinuteTriggeredIfFresh(context: Context, dateIso: String, hour: Int, minute: Int): Boolean {
        val key = String.format(Locale.US, "%s_%02d:%02d", dateIso, hour, minute)
        val sp = context.applicationContext
            .getSharedPreferences(PREFS_MIRROR_NAME, Context.MODE_PRIVATE)
        if (sp.getString(KEY_LAST_TRIGGERED_MINUTE, "") == key) {
            return false
        }
        sp.edit().putString(KEY_LAST_TRIGGERED_MINUTE, key).commit()
        return true
    }

    fun clearLastTriggeredMinute(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_MIRROR_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_TRIGGERED_MINUTE)
            .apply()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.canUseFullScreenIntent() ?: true
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            // Channel 1: Active Alarm Popup channel — IMPORTANCE_HIGH + vibration pulse ensures
            // Android SystemUI ALWAYS shows a Heads-Up Popup banner when unlocked and Full-Screen
            // Alarm Activity when locked, while ReminderAlarmPlayer plays our custom Azaan / Bell audio!
            val ringingChannel = NotificationChannel(
                CHANNEL_ID_RINGING,
                "Daily Attendance Alarm Popup",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Lock-screen & heads-up popup daily attendance alarm"
                enableVibration(true)
                vibrationPattern = HEADSUP_PULSE_PATTERN
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(ringingChannel)

            // Channel 2: Standard fallback / tray reminder channel with system alarm sound
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val fallbackChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
                enableVibration(true)
                vibrationPattern = ALARM_VIBRATION_PATTERN
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                setSound(alarmUri, audioAttrs)
            }
            manager.createNotificationChannel(fallbackChannel)
        }
    }

    fun scheduleDailyReminder(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        forceNextDay: Boolean = false
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        if (!enabled) return

        val nowMs = System.currentTimeMillis()
        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= nowMs + 1_500L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        armExactAlarm(context, alarmManager, triggerCal.timeInMillis, pendingIntent)
    }

    fun scheduleSnoozeReminder(context: Context, minutes: Int = 5) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val snoozeIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SNOOZE_ALARM,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + minutes.coerceIn(1, 30) * 60_000L
        armExactAlarm(context, alarmManager, triggerAt, pendingIntent)
    }

    private fun armExactAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val showAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ATTENDANCE, true)
        }
        val showAppPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW_APP,
            showAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = canScheduleExactAlarms(context)
        runCatching {
            if (canExact) {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showAppPendingIntent)
                alarmManager.setAlarmClock(clockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    fun startAlarmService(
        context: Context,
        style: AlarmSoundStyle,
        vibrate: Boolean,
        alreadyMarkedToday: Boolean = false
    ): Boolean {
        ensureChannel(context)
        val serviceIntent = Intent(context.applicationContext, ReminderAlarmService::class.java).apply {
            putExtra(ReminderAlarmService.EXTRA_SOUND_STYLE, style.code)
            putExtra(ReminderAlarmService.EXTRA_VIBRATE, vibrate)
            putExtra(ReminderAlarmService.EXTRA_ALREADY_MARKED, alreadyMarkedToday)
        }
        return runCatching {
            ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
            true
        }.getOrDefault(false)
    }

    fun stopAlarmService(context: Context) {
        runCatching {
            val stopIntent = Intent(context.applicationContext, ReminderAlarmService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            context.applicationContext.stopService(stopIntent)
        }
    }

    fun cancelReminderNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    fun buildActiveAlarmNotification(
        context: Context,
        alreadyMarkedToday: Boolean = false
    ): Notification {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ATTENDANCE, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_ALARM + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dedicated full-screen Lock-Screen Alarm Popup Activity
        val fullScreenIntent = Intent(context, ReminderAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALREADY_MARKED, alreadyMarkedToday)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_FULLSCREEN,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_STOP_ALARM,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_ALARM
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SNOOZE_ACTION,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (alreadyMarkedToday) {
            "Daily Attendance Alarm"
        } else {
            context.getString(R.string.reminder_banner_title)
        }
        val text = if (alreadyMarkedToday) {
            "Scheduled reminder time! Tap to review or mark remaining students."
        } else {
            context.getString(R.string.reminder_banner_subtitle)
        }

        return NotificationCompat.Builder(context, CHANNEL_ID_RINGING)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, context.getString(R.string.action_mark_now), contentPendingIntent)
            .addAction(0, "Snooze 5m", snoozePendingIntent)
            .addAction(0, "Stop", stopPendingIntent)
            .build()
    }

    fun showReminderNotification(
        context: Context,
        alreadyMarkedToday: Boolean = false,
        silent: Boolean = false
    ): Boolean {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ATTENDANCE, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_ALARM + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullScreenIntent = Intent(context, ReminderAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALREADY_MARKED, alreadyMarkedToday)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_FULLSCREEN,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_STOP_ALARM,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (alreadyMarkedToday) {
            "Daily Attendance Alarm"
        } else {
            context.getString(R.string.reminder_banner_title)
        }
        val text = if (alreadyMarkedToday) {
            "Scheduled reminder time! Tap to review or mark remaining students."
        } else {
            context.getString(R.string.reminder_banner_subtitle)
        }

        val channelId = if (silent) CHANNEL_ID_RINGING else CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, context.getString(R.string.action_mark_now), contentPendingIntent)
            .addAction(0, "Stop Ring", stopPendingIntent)

        if (!silent) {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(alarmUri)
                .setVibrate(ALARM_VIBRATION_PATTERN)
                .setFullScreenIntent(fullScreenPendingIntent, true)
        } else {
            builder.setSilent(true)
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            true
        }.getOrDefault(false)
    }
}
