package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Re-arms the daily attendance reminder automatically after device reboot, app update,
 * time/timezone change, or exact-alarm permission grant — works 100% offline.
 */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val allowed = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        if (!allowed) return

        val appContext = context.applicationContext
        // Arm immediately from synchronous mirror
        val mirror = ReminderScheduler.readAlarmMirror(appContext)
        ReminderScheduler.scheduleDailyReminder(
            context = appContext,
            enabled = mirror.enabled,
            hour = mirror.hour,
            minute = mirror.minute
        )

        // Also sync with DataStore in case mirror hasn't been written yet
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(appContext).getSnapshot()
                ReminderScheduler.syncAlarmMirror(
                    context = appContext,
                    enabled = prefs.reminder.enabled,
                    hour = prefs.reminder.hour,
                    minute = prefs.reminder.minute,
                    soundStyle = prefs.reminder.soundStyle,
                    vibrate = prefs.reminder.vibrate,
                    lastMarkedDateIso = prefs.lastMarkedDateIso,
                    lastHolidayDateIso = prefs.lastHolidayDateIso
                )
                ReminderScheduler.scheduleDailyReminder(
                    context = appContext,
                    enabled = prefs.reminder.enabled,
                    hour = prefs.reminder.hour,
                    minute = prefs.reminder.minute
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
