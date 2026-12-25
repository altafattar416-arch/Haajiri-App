package com.example.reminder

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import com.example.data.model.AlarmSoundStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class AlarmPopupEvent(
    val triggeredAtMs: Long = System.currentTimeMillis(),
    val style: AlarmSoundStyle = AlarmSoundStyle.SCHOOL_BELL,
    val alreadyMarkedToday: Boolean = false,
    val isPreview: Boolean = false
)

/**
 * Plays high-clarity, full-volume alarm tones on the Android ALARM audio stream (USAGE_ALARM):
 * - AZAAN_MELODY: Warm soulful Hijaz-maqam spiritual melody (offline, synthesized)
 * - CUSTOM_AUDIO: User-picked Azaan or ringtone MP3/WAV/M4A/OGG stored safely in app-private storage
 * - SCHOOL_BELL, POWER_BELL, MORNING_CHIME, SYSTEM_ALARM
 * Also exposes [activeAlarmPopup] so the foreground app ALWAYS shows a rich Alarm Popup Dialog.
 */
object ReminderAlarmPlayer {
    private const val SAMPLE_RATE = 44100
    private const val CUSTOM_AUDIO_FILENAME = "haajiri_custom_alarm_audio"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var ringJob: Job? = null
    private var activeRingtone: Ringtone? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeWakeLock: PowerManager.WakeLock? = null
    private var activeAudioFocusRequest: AudioFocusRequest? = null

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    private val _activeAlarmPopup = MutableStateFlow<AlarmPopupEvent?>(null)
    val activeAlarmPopup: StateFlow<AlarmPopupEvent?> = _activeAlarmPopup.asStateFlow()

    fun customAudioFile(context: Context): File =
        File(context.applicationContext.filesDir, CUSTOM_AUDIO_FILENAME)

    fun hasCustomAudioFile(context: Context): Boolean {
        val f = customAudioFile(context)
        return f.exists() && f.length() > 1024L
    }

    /**
     * Copies a SAF-selected audio file (MP3/M4A/WAV/OGG) into private storage so it plays 100%
     * offline even after device reboot, with zero Android storage permissions required.
     */
    fun saveCustomAudioFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        val appContext = context.applicationContext
        val displayName = resolveDisplayName(appContext, uri)
            ?.take(80)
            ?.ifBlank { "Custom Azaan / Alarm Audio" }
            ?: "Custom Azaan / Alarm Audio"

        val dest = customAudioFile(appContext)
        val temp = File(appContext.filesDir, "${CUSTOM_AUDIO_FILENAME}.tmp")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output ->
                val buf = ByteArray(16 * 1024)
                var total = 0L
                val maxBytes = 15L * 1024L * 1024L // 15 MB cap
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        temp.delete()
                        error("Audio file is larger than 15 MB. Please choose a shorter Azaan or alarm clip.")
                    }
                    output.write(buf, 0, read)
                }
                require(total > 512L) { "Selected audio file appears empty." }
            }
        } ?: error("Could not read selected audio file.")

        if (dest.exists()) dest.delete()
        if (!temp.renameTo(dest)) {
            temp.copyTo(dest, overwrite = true)
            temp.delete()
        }
        displayName
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    fun dismissPopupOnly() {
        _activeAlarmPopup.value = null
    }

    fun startRinging(
        context: Context,
        style: AlarmSoundStyle,
        vibrate: Boolean,
        durationMillis: Long = 10_000L,
        showPopup: Boolean = false,
        alreadyMarkedToday: Boolean = false,
        isPreview: Boolean = false
    ): Job {
        stopRinging(context)
        val appContext = context.applicationContext
        _isRinging.value = true
        if (showPopup) {
            _activeAlarmPopup.value = AlarmPopupEvent(
                triggeredAtMs = System.currentTimeMillis(),
                style = style,
                alreadyMarkedToday = alreadyMarkedToday,
                isPreview = isPreview
            )
        }
        acquireWakeLock(appContext, durationMillis + 5_000L)
        requestAlarmAudioFocus(appContext)

        if (vibrate) {
            startVibration(appContext)
        }

        val job = scope.launch {
            try {
                when (style) {
                    AlarmSoundStyle.SYSTEM_ALARM -> {
                        playSystemAlarmRingtone(appContext, durationMillis)
                    }
                    AlarmSoundStyle.CUSTOM_AUDIO -> {
                        val playedCustom = playCustomAudioFile(appContext, durationMillis)
                        if (!playedCustom && isActive) {
                            // Graceful fallback to soulful Azaan Call Chime if custom audio not set yet
                            playSynthesizedAlarm(AlarmSoundStyle.AZAAN_MELODY, durationMillis)
                        }
                    }
                    else -> {
                        val played = playSynthesizedAlarm(style, durationMillis)
                        if (!played && isActive) {
                            playSystemAlarmRingtone(appContext, durationMillis)
                        }
                    }
                }
            } finally {
                stopVibration(appContext)
                stopMediaPlayer()
                stopSystemRingtone()
                releaseAudioTrack()
                abandonAlarmAudioFocus(appContext)
                releaseWakeLock()
                _isRinging.value = false
            }
        }
        ringJob = job
        return job
    }

    suspend fun startRingingAndWait(
        context: Context,
        style: AlarmSoundStyle,
        vibrate: Boolean,
        durationMillis: Long = 8_500L,
        showPopup: Boolean = true,
        alreadyMarkedToday: Boolean = false,
        isPreview: Boolean = false
    ) {
        val job = startRinging(
            context = context,
            style = style,
            vibrate = vibrate,
            durationMillis = durationMillis,
            showPopup = showPopup,
            alreadyMarkedToday = alreadyMarkedToday,
            isPreview = isPreview
        )
        runCatching { job.join() }
    }

    fun stopRinging(context: Context? = null) {
        ringJob?.cancel()
        ringJob = null
        stopMediaPlayer()
        stopSystemRingtone()
        releaseAudioTrack()
        context?.let {
            stopVibration(it.applicationContext)
            abandonAlarmAudioFocus(it.applicationContext)
        }
        releaseWakeLock()
        _isRinging.value = false
        _activeAlarmPopup.value = null
    }

    private suspend fun playCustomAudioFile(context: Context, durationMillis: Long): Boolean {
        val file = customAudioFile(context)
        if (!file.exists() || file.length() < 512L) return false

        val mp = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = true
                setVolume(1.0f, 1.0f)
                prepare()
                start()
            }
        }.getOrNull() ?: return false

        activeMediaPlayer = mp
        val endTime = System.currentTimeMillis() + durationMillis
        while (ringJob?.isActive == true && System.currentTimeMillis() < endTime) {
            delay(200L)
        }
        return true
    }

    private fun stopMediaPlayer() {
        runCatching {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        activeMediaPlayer = null
    }

    private fun requestAlarmAudioFocus(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                activeAudioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        }
    }

    private fun abandonAlarmAudioFocus(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeAudioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                activeAudioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun acquireWakeLock(context: Context, timeoutMs: Long) {
        runCatching {
            releaseWakeLock()
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Haajiri::DailyReminderAlarm")
            wl.setReferenceCounted(false)
            wl.acquire(timeoutMs.coerceIn(5_000L, 45_000L))
            activeWakeLock = wl
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            activeWakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
        }
        activeWakeLock = null
    }

    private suspend fun playSystemAlarmRingtone(context: Context, durationMillis: Long) {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val ringtone = runCatching { RingtoneManager.getRingtone(context, uri) }.getOrNull()
        if (ringtone == null) {
            playSynthesizedAlarm(AlarmSoundStyle.POWER_BELL, durationMillis)
            return
        }

        activeRingtone = ringtone
        runCatching {
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.isLooping = true
                ringtone.volume = 1.0f
            }
            ringtone.play()
        }

        val endTime = System.currentTimeMillis() + durationMillis
        while (ringJob?.isActive == true && System.currentTimeMillis() < endTime) {
            delay(250L)
        }
    }

    private suspend fun playSynthesizedAlarm(style: AlarmSoundStyle, durationMillis: Long): Boolean {
        val pcmPattern = when (style) {
            AlarmSoundStyle.AZAAN_MELODY, AlarmSoundStyle.CUSTOM_AUDIO -> buildAzaanMelodyPcm()
            AlarmSoundStyle.SCHOOL_BELL -> buildSchoolBellPcm()
            AlarmSoundStyle.POWER_BELL -> buildPowerAlarmPcm()
            AlarmSoundStyle.MORNING_CHIME -> buildMorningChimePcm()
            AlarmSoundStyle.SYSTEM_ALARM -> buildPowerAlarmPcm()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE / 4)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return false

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            return false
        }

        activeAudioTrack = track
        val started = runCatching {
            track.setVolume(AudioTrack.getMaxVolume())
            track.play()
            true
        }.getOrDefault(false)
        if (!started) return false

        val endTime = System.currentTimeMillis() + durationMillis
        val chunkSize = 2048
        var wroteAny = false
        while (scope.isActive && ringJob?.isActive == true && System.currentTimeMillis() < endTime) {
            var offset = 0
            while (offset < pcmPattern.size && ringJob?.isActive == true && System.currentTimeMillis() < endTime) {
                val count = minOf(chunkSize, pcmPattern.size - offset)
                val written = runCatching { track.write(pcmPattern, offset, count) }.getOrDefault(-1)
                if (written <= 0) break
                wroteAny = true
                offset += written
            }
            if (!wroteAny) return false
        }
        return wroteAny
    }

    /**
     * Peaceful spiritual Azaan-inspired Hijaz-maqam melody (5.6s loop) played with warm ney/vocal
     * harmonics and gentle expressive vibrato.
     */
    private fun buildAzaanMelodyPcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 5.6).toInt()
        val buffer = DoubleArray(totalSamples)

        // Hijaz Maqam phrase: D4 - F#4 - G4 - A4 - Bb4 - A4 - G4 - F#4 - Eb4 - D4
        val notes = listOf(
            Triple(0.00, 0.52, 293.66), // D4
            Triple(0.46, 0.48, 369.99), // F#4
            Triple(0.90, 0.56, 392.00), // G4
            Triple(1.42, 0.85, 440.00), // A4 (sustained call)
            Triple(2.22, 0.48, 466.16), // Bb4
            Triple(2.66, 0.62, 440.00), // A4
            Triple(3.24, 0.45, 392.00), // G4
            Triple(3.66, 0.48, 369.99), // F#4
            Triple(4.10, 0.42, 311.13), // Eb4
            Triple(4.48, 0.95, 293.66)  // D4 (peaceful resolution)
        )

        for ((startSec, durSec, freq) in notes) {
            val start = (startSec * SAMPLE_RATE).toInt()
            val len = (durSec * SAMPLE_RATE).toInt()
            for (i in 0 until len) {
                val idx = start + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.055).coerceAtMost(1.0)
                val release = ((durSec - t) / 0.14).coerceIn(0.0, 1.0)
                val env = attack * release * exp(-0.45 * t)
                // Subtle warm vibrato (5.2 Hz) like a resonant reed / vocal call
                val vib = 1.0 + 0.007 * sin(2.0 * PI * 5.2 * t)
                val f = freq * vib
                val wave = 0.56 * sin(2.0 * PI * f * t) +
                    0.26 * sin(2.0 * PI * f * 2.0 * t) +
                    0.12 * sin(2.0 * PI * f * 3.0 * t) +
                    0.06 * sin(2.0 * PI * f * 4.0 * t)
                buffer[idx] += wave * env
            }
        }
        return normalizeToPcm16(buffer, gain = 0.94)
    }

    private fun buildSchoolBellPcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 2.4).toInt()
        val buffer = DoubleArray(totalSamples)
        val strikes = listOf(0.0, 0.22, 0.44, 0.72, 1.32, 1.54)
        for (strikeSec in strikes) {
            val start = (strikeSec * SAMPLE_RATE).toInt()
            val ringLen = (SAMPLE_RATE * 0.75).toInt()
            for (i in 0 until ringLen) {
                val idx = start + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.004).coerceAtMost(1.0)
                val env = attack * exp(-4.8 * t)
                val wave = 0.52 * sin(2.0 * PI * 987.77 * t) +
                    0.34 * sin(2.0 * PI * 1975.53 * t) +
                    0.22 * sin(2.0 * PI * 2793.83 * t) +
                    0.14 * sin(2.0 * PI * 3951.07 * t)
                buffer[idx] += wave * env
            }
        }
        return normalizeToPcm16(buffer, gain = 0.96)
    }

    private fun buildPowerAlarmPcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 1.8).toInt()
        val buffer = DoubleArray(totalSamples)
        val pulses = listOf(
            Triple(0.00, 0.16, 1046.50),
            Triple(0.19, 0.16, 1318.51),
            Triple(0.38, 0.24, 1567.98),
            Triple(0.76, 0.14, 1567.98),
            Triple(0.94, 0.14, 1760.00),
            Triple(1.12, 0.26, 2093.00)
        )
        for ((startSec, durSec, freq) in pulses) {
            val start = (startSec * SAMPLE_RATE).toInt()
            val len = (durSec * SAMPLE_RATE).toInt()
            for (i in 0 until len) {
                val idx = start + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val fadeIn = (t / 0.006).coerceAtMost(1.0)
                val fadeOut = ((durSec - t) / 0.025).coerceIn(0.0, 1.0)
                val env = fadeIn * fadeOut
                val wave = 0.60 * sin(2.0 * PI * freq * t) +
                    0.28 * sin(2.0 * PI * freq * 2.0 * t) +
                    0.15 * sin(2.0 * PI * freq * 3.0 * t)
                buffer[idx] += wave * env
            }
        }
        return normalizeToPcm16(buffer, gain = 0.98)
    }

    private fun buildMorningChimePcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 2.2).toInt()
        val buffer = DoubleArray(totalSamples)
        val notes = listOf(
            0.00 to 523.25,
            0.20 to 659.25,
            0.40 to 783.99,
            0.62 to 1046.50,
            0.96 to 783.99,
            1.16 to 1046.50,
            1.40 to 1318.51
        )
        for ((startSec, freq) in notes) {
            val start = (startSec * SAMPLE_RATE).toInt()
            val len = (SAMPLE_RATE * 0.65).toInt()
            for (i in 0 until len) {
                val idx = start + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.008).coerceAtMost(1.0)
                val env = attack * exp(-4.2 * t)
                val wave = 0.65 * sin(2.0 * PI * freq * t) +
                    0.25 * sin(2.0 * PI * freq * 2.0 * t) +
                    0.10 * sin(2.0 * PI * freq * 3.0 * t)
                buffer[idx] += wave * env
            }
        }
        return normalizeToPcm16(buffer, gain = 0.95)
    }

    private fun normalizeToPcm16(buffer: DoubleArray, gain: Double): ShortArray {
        var maxAbs = 0.0001
        for (v in buffer) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = (Short.MAX_VALUE * gain) / maxAbs
        return ShortArray(buffer.size) { i ->
            (buffer[i] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun startVibration(context: Context) {
        runCatching {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val timings = longArrayOf(0, 350, 180, 350, 180, 500, 450)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amps = intArrayOf(0, 255, 0, 255, 0, 255, 0)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, 0)
            }
        }
    }

    private fun stopVibration(context: Context) {
        runCatching { getVibrator(context)?.cancel() }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun stopSystemRingtone() {
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
    }

    private fun releaseAudioTrack() {
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.stop()
            activeAudioTrack?.release()
        }
        activeAudioTrack = null
    }
}
