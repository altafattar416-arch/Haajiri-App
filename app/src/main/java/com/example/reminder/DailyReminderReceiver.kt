package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles daily attendance alarm triggers, 5-minute snooze, and notification "Stop" actions.
 */
class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        when (intent?.action) {
            ReminderScheduler.ACTION_STOP_ALARM -> {
                ReminderScheduler.stopAlarmService(appContext)
                ReminderAlarmPlayer.stopRinging(appContext)
                ReminderScheduler.cancelReminderNotification(appContext)
                return
            }
            ReminderScheduler.ACTION_SNOOZE_ALARM -> {
                ReminderScheduler.stopAlarmService(appContext)
                ReminderAlarmPlayer.stopRinging(appContext)
                ReminderScheduler.cancelReminderNotification(appContext)
                ReminderScheduler.scheduleSnoozeReminder(appContext, minutes = 5)
                return
            }
        }

        val isSnooze = intent?.getBooleanExtra(ReminderScheduler.EXTRA_IS_SNOOZE, false) ?: false
        val mirror = ReminderScheduler.readAlarmMirror(appContext)

        if (!isSnooze) {
            if (mirror.enabled) {
                ReminderScheduler.scheduleDailyReminder(
                    context = appContext,
                    enabled = true,
                    hour = mirror.hour,
                    minute = mirror.minute,
                    forceNextDay = true
                )
            } else {
                return
            }
        }

        val today = DateUtils.todayIso()
        val isHolidayToday = mirror.lastHolidayDateIso == today
        if (isHolidayToday && !isSnooze) return

        if (!isSnooze) {
            val isFresh = ReminderScheduler.markMinuteTriggeredIfFresh(
                context = appContext,
                dateIso = today,
                hour = mirror.hour,
                minute = mirror.minute
            )
            if (!isFresh) return
        }

        val alreadyMarkedToday = mirror.lastMarkedDateIso == today

        val startedService = ReminderScheduler.startAlarmService(
            context = appContext,
            style = mirror.soundStyle,
            vibrate = mirror.vibrate,
            alreadyMarkedToday = alreadyMarkedToday
        )

        if (!startedService) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    ReminderScheduler.showReminderNotification(appContext, alreadyMarkedToday)
                    ReminderAlarmPlayer.startRingingAndWait(
                        context = appContext,
                        style = mirror.soundStyle,
                        vibrate = mirror.vibrate,
                        durationMillis = 12_000L,
                        showPopup = true,
                        alreadyMarkedToday = alreadyMarkedToday
                    )
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
