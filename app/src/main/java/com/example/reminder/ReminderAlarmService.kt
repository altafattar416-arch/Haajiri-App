package com.example.reminder

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.example.data.model.AlarmSoundStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground mediaPlayback service that plays the daily attendance alarm reliably even when
 * the phone screen is locked, the app is swiped away, or the device has no internet connection.
 * Automatically stops after ringing or immediately when the user taps Stop Ring / Mark Now.
 */
class ReminderAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ReminderScheduler.ACTION_STOP_ALARM) {
            stopEverything()
            return START_NOT_STICKY
        }

        val soundCode = intent?.getStringExtra(EXTRA_SOUND_STYLE)
        val style = AlarmSoundStyle.fromCode(soundCode)
        val vibrate = intent?.getBooleanExtra(EXTRA_VIBRATE, true) ?: true
        val alreadyMarkedToday = intent?.getBooleanExtra(EXTRA_ALREADY_MARKED, false) ?: false

        val notification = ReminderScheduler.buildActiveAlarmNotification(
            context = this,
            alreadyMarkedToday = alreadyMarkedToday
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

        val startedFg = runCatching {
            ServiceCompat.startForeground(
                this,
                ReminderScheduler.NOTIFICATION_ID,
                notification,
                fgsType
            )
            true
        }.getOrDefault(false)

        if (!startedFg) {
            ReminderScheduler.showReminderNotification(this, alreadyMarkedToday)
        }

        activeJob?.cancel()
        activeJob = serviceScope.launch {
            var completedNaturally = false
            try {
                ReminderAlarmPlayer.startRingingAndWait(
                    context = applicationContext,
                    style = style,
                    vibrate = vibrate,
                    durationMillis = 28_000L,
                    showPopup = true,
                    alreadyMarkedToday = alreadyMarkedToday
                )
                completedNaturally = true
            } finally {
                runCatching {
                    ServiceCompat.stopForeground(
                        this@ReminderAlarmService,
                        ServiceCompat.STOP_FOREGROUND_REMOVE
                    )
                }
                // Keep a clean dismissible reminder notification in tray if user hasn't opened/stopped yet
                if (completedNaturally) {
                    ReminderScheduler.showReminderNotification(
                        context = applicationContext,
                        alreadyMarkedToday = alreadyMarkedToday,
                        silent = true
                    )
                }
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    private fun stopEverything() {
        activeJob?.cancel()
        activeJob = null
        ReminderAlarmPlayer.stopRinging(applicationContext)
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        ReminderScheduler.cancelReminderNotification(applicationContext)
        stopSelf()
    }

    override fun onDestroy() {
        activeJob?.cancel()
        ReminderAlarmPlayer.stopRinging(applicationContext)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SOUND_STYLE = "extra_sound_style"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_ALREADY_MARKED = "extra_already_marked"
    }
}
