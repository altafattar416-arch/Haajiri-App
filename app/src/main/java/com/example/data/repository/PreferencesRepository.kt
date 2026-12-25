package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.InstituteProfile
import com.example.data.model.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.haajiriDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "haajiri_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMINDER_SOUND_STYLE = stringPreferencesKey("reminder_sound_style")
        val REMINDER_VIBRATE = booleanPreferencesKey("reminder_vibrate")
        val REMINDER_CUSTOM_AUDIO_NAME = stringPreferencesKey("reminder_custom_audio_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_BACKUP_TS = longPreferencesKey("last_backup_ts")
        val SAMPLE_INITIALIZED = booleanPreferencesKey("sample_initialized")
        val LAST_MARKED_DATE_ISO = stringPreferencesKey("last_marked_date_iso")
        val LAST_HOLIDAY_DATE_ISO = stringPreferencesKey("last_holiday_date_iso")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        // School / Maktab & Teacher ID Card Profile
        val INSTITUTE_NAME = stringPreferencesKey("institute_name")
        val TEACHER_NAME = stringPreferencesKey("teacher_name")
        val INSTITUTE_PHONE = stringPreferencesKey("institute_phone")
        val INSTITUTE_ADDRESS = stringPreferencesKey("institute_address")
        val ACADEMIC_YEAR = stringPreferencesKey("academic_year")
        val CARD_SUBTITLE = stringPreferencesKey("card_subtitle")
        val DEFAULT_MONTHLY_FEE = intPreferencesKey("default_monthly_fee")
        val INSTITUTE_LOGO_THUMB = stringPreferencesKey("institute_logo_thumb")
        val INSTITUTE_SIGNATURE_THUMB = stringPreferencesKey("institute_signature_thumb")
        val CLASS_TEACHERS_JSON = stringPreferencesKey("class_teachers_map")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val preferencesFlow: Flow<AppPreferences> = context.haajiriDataStore.data.map { prefs ->
        AppPreferences(
            reminder = ReminderSettings(
                enabled = prefs[Keys.REMINDER_ENABLED] ?: true,
                hour = prefs[Keys.REMINDER_HOUR] ?: 9,
                minute = prefs[Keys.REMINDER_MINUTE] ?: 30,
                soundStyle = AlarmSoundStyle.fromCode(prefs[Keys.REMINDER_SOUND_STYLE]),
                vibrate = prefs[Keys.REMINDER_VIBRATE] ?: true,
                customAudioName = prefs[Keys.REMINDER_CUSTOM_AUDIO_NAME] ?: ""
            ),
            themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TS] ?: 0L,
            sampleInitialized = prefs[Keys.SAMPLE_INITIALIZED] ?: false,
            lastMarkedDateIso = prefs[Keys.LAST_MARKED_DATE_ISO] ?: "",
            lastHolidayDateIso = prefs[Keys.LAST_HOLIDAY_DATE_ISO] ?: "",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            instituteProfile = InstituteProfile(
                instituteName = prefs[Keys.INSTITUTE_NAME]?.ifBlank { "Haajiri Academy" } ?: "Haajiri Academy",
                teacherName = prefs[Keys.TEACHER_NAME] ?: "",
                contactPhone = prefs[Keys.INSTITUTE_PHONE] ?: "",
                address = prefs[Keys.INSTITUTE_ADDRESS] ?: "",
                academicYear = prefs[Keys.ACADEMIC_YEAR]?.ifBlank { "2026-2027" } ?: "2026-2027",
                cardSubtitle = prefs[Keys.CARD_SUBTITLE]?.ifBlank { "Student Identity Card" } ?: "Student Identity Card",
                defaultMonthlyFee = (prefs[Keys.DEFAULT_MONTHLY_FEE] ?: 500).coerceIn(0, 1_000_000),
                logoThumb = prefs[Keys.INSTITUTE_LOGO_THUMB] ?: "",
                signatureThumb = prefs[Keys.INSTITUTE_SIGNATURE_THUMB] ?: "",
                classTeachersJson = prefs[Keys.CLASS_TEACHERS_JSON] ?: ""
            )
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.haajiriDataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.haajiriDataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setReminderSoundStyle(style: AlarmSoundStyle) {
        context.haajiriDataStore.edit { it[Keys.REMINDER_SOUND_STYLE] = style.code }
    }

    suspend fun setReminderVibrate(vibrate: Boolean) {
        context.haajiriDataStore.edit { it[Keys.REMINDER_VIBRATE] = vibrate }
    }

    suspend fun setReminderCustomAudioName(name: String) {
        context.haajiriDataStore.edit { it[Keys.REMINDER_CUSTOM_AUDIO_NAME] = name.trim().take(120) }
    }

    suspend fun setReminderSettings(settings: ReminderSettings) {
        context.haajiriDataStore.edit {
            it[Keys.REMINDER_ENABLED] = settings.enabled
            it[Keys.REMINDER_HOUR] = settings.hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = settings.minute.coerceIn(0, 59)
            it[Keys.REMINDER_SOUND_STYLE] = settings.soundStyle.code
            it[Keys.REMINDER_VIBRATE] = settings.vibrate
            it[Keys.REMINDER_CUSTOM_AUDIO_NAME] = settings.customAudioName.trim().take(120)
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.haajiriDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.haajiriDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setLastBackupTimestamp(epochMillis: Long) {
        context.haajiriDataStore.edit { it[Keys.LAST_BACKUP_TS] = epochMillis }
    }

    suspend fun setSampleInitialized(initialized: Boolean) {
        context.haajiriDataStore.edit { it[Keys.SAMPLE_INITIALIZED] = initialized }
    }

    suspend fun setTodayReminderStatus(markedDateIso: String, holidayDateIso: String) {
        context.haajiriDataStore.edit {
            it[Keys.LAST_MARKED_DATE_ISO] = markedDateIso
            it[Keys.LAST_HOLIDAY_DATE_ISO] = holidayDateIso
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.haajiriDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun updateInstituteProfile(profile: InstituteProfile) {
        context.haajiriDataStore.edit {
            it[Keys.INSTITUTE_NAME] = profile.instituteName.trim().ifBlank { "Haajiri Academy" }.take(80)
            it[Keys.TEACHER_NAME] = profile.teacherName.trim().take(60)
            it[Keys.INSTITUTE_PHONE] = profile.contactPhone.trim().take(30)
            it[Keys.INSTITUTE_ADDRESS] = profile.address.trim().take(120)
            it[Keys.ACADEMIC_YEAR] = profile.academicYear.trim().ifBlank { "2026-2027" }.take(30)
            it[Keys.CARD_SUBTITLE] = profile.cardSubtitle.trim().ifBlank { "Student Identity Card" }.take(50)
            it[Keys.DEFAULT_MONTHLY_FEE] = profile.defaultMonthlyFee.coerceIn(0, 1_000_000)
            it[Keys.INSTITUTE_LOGO_THUMB] = profile.logoThumb.trim().take(65_000)
            it[Keys.INSTITUTE_SIGNATURE_THUMB] = profile.signatureThumb.trim().take(65_000)
            it[Keys.CLASS_TEACHERS_JSON] = profile.classTeachersJson.trim().take(8_000)
        }
    }

    suspend fun setSignatureThumb(signatureBase64: String) {
        context.haajiriDataStore.edit {
            it[Keys.INSTITUTE_SIGNATURE_THUMB] = signatureBase64.trim().take(65_000)
        }
    }

    suspend fun setClassTeachers(map: Map<String, String>) {
        context.haajiriDataStore.edit {
            it[Keys.CLASS_TEACHERS_JSON] = InstituteProfile.encodeClassTeachers(map).take(8_000)
        }
    }

    suspend fun setDefaultMonthlyFee(amount: Int) {
        context.haajiriDataStore.edit {
            it[Keys.DEFAULT_MONTHLY_FEE] = amount.coerceIn(0, 1_000_000)
        }
    }
}
