package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.reminder.ReminderScheduler
import com.example.ui.HaajiriUiState
import com.example.ui.components.ReminderTimePickerDialog
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.AppLockManager
import com.example.util.DateUtils

@Composable
fun SettingsScreen(
    uiState: HaajiriUiState,
    userDisplayName: String,
    userEmail: String,
    isRestoringBackup: Boolean,
    isClearingData: Boolean,
    onSignOut: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearAllData: () -> Unit,
    onAddClass: (String) -> Unit,
    onDeleteClass: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onUpdateReminderTime: (Int, Int) -> Unit,
    onSelectAlarmTone: (AlarmSoundStyle) -> Unit,
    onToggleAlarmVibrate: (Boolean) -> Unit,
    onTestReminder: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onLockAppNow: () -> Unit,
    onOpenIdCardStudio: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onOpenCsvImport: () -> Unit = {},
    onOpenPromotionArchive: () -> Unit = {},
    onPickCustomAlarmAudio: () -> Unit = {},
    onOpenSignaturePad: () -> Unit = {},
    onOpenClassTeachers: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = uiState.preferences
    val reminder = prefs.reminder
    var newClassName by remember { mutableStateOf("") }
    var showTimePicker by remember { mutableStateOf(false) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var appLockWarning by remember { mutableStateOf<String?>(null) }
    var canScheduleExactAlarms by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context)) }
    var canUseFullScreenIntent by remember { mutableStateOf(ReminderScheduler.canUseFullScreenIntent(context)) }

    val legacyLockEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (AppLockManager.isLegacyUnlockOk(result.resultCode)) {
            appLockWarning = null
            onToggleAppLock(true)
        } else {
            appLockWarning = if (lang == AppLanguage.URDU) "تصدیق منسوخ ہوگئی۔ ایپ لاک فعال نہیں کیا گیا۔" else "Verification cancelled. App Lock was not enabled."
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExactAlarms = ReminderScheduler.canScheduleExactAlarms(context)
                canUseFullScreenIntent = ReminderScheduler.canUseFullScreenIntent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val studentCountByClass = remember(uiState.students) {
        uiState.students.groupingBy { it.className }.eachCount()
    }
    val allClassNames = uiState.availableClasses

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tr("Settings", "سیٹنگز"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = tr("Language, cloud sync, JSON backup, roster tools & alarm", "زبان، کلاؤڈ سنک، بیک اپ، کلاس پروموشن اور الارم"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 0.0 App Language Switcher (English | اردو)
        item(key = "settings_language") {
            SettingsSectionCard(
                title = tr("App Language / زبان", "ایپ کی زبان / Language"),
                subtitle = tr(
                    "Instantly switch the entire app between English and Urdu (with RTL layout)",
                    "پوری ایپ کو فوری طور پر انگریزی اور اردو (دائیں سے بائیں لے آؤٹ) میں تبدیل کریں"
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLanguage.entries.forEach { option ->
                        val selected = prefs.language == option
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectLanguage(option) }
                                .testTag("settings_lang_${option.code.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = if (selected) null else BorderStroke(1.dp, ext.cardBorder)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = option.nativeLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 0.25 Academic & Roster Tools (Bulk CSV Import + Class Promotion & Archive)
        item(key = "settings_academic_tools") {
            SettingsSectionCard(
                title = tr("Roster & Academic Year Tools", "طلبہ امپورٹ اور تعلیمی سال کے ٹولز"),
                subtitle = tr(
                    "Import students in bulk from CSV/Excel, promote classes, or archive pass-out students",
                    "سی ایس وی فائل سے تمام طلبہ ایک ساتھ شامل کریں، کلاس پروموٹ کریں یا پاس آؤٹ طلبہ آرکائیو کریں"
                )
            ) {
                FilledTonalButton(
                    onClick = onOpenCsvImport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_csv_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Bulk Import Students (CSV / Text)", "طلبہ ایک ساتھ شامل کریں (CSV)"))
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenPromotionArchive,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_promotion_archive_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val archivedCount = uiState.archivedStudents.size
                    Text(
                        text = if (archivedCount > 0) {
                            tr("Class Promotion & Archive ($archivedCount archived)", "کلاس پروموشن اور آرکائیو ($archivedCount محفوظ)")
                        } else {
                            tr("Class Promotion & Archive", "کلاس پروموشن اور آرکائیو")
                        }
                    )
                }
            }
        }

        // 0. Firebase Cloud Sync & Google Account Card
        item(key = "settings_cloud_account") {
            SettingsSectionCard(
                title = tr("Cloud Sync & Account", "کلاؤڈ سنک اور اکاؤنٹ"),
                subtitle = tr(
                    "All students, photos, holidays & attendance auto-save safely to Firebase Cloud",
                    "تمام طلبہ، تصاویر، تعطیلات اور حاضری محفوظ طریقے سے کلاؤڈ پر محفوظ ہوتی ہیں"
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ext.presentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = "Cloud sync active",
                            tint = ext.present,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName.ifBlank { tr("Google Account", "گوگل اکاؤنٹ") },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.presentContainer,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = tr("Live Auto-Sync Active", "لائیو آٹو سنک فعال"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.onPresentContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Sign Out", "سائن آؤٹ"))
                }
            }
        }

        // 0.5 School / Maktab & Student ID Card Profile
        item(key = "settings_institute_profile") {
            val inst = prefs.instituteProfile
            SettingsSectionCard(
                title = tr("School / Maktab & ID Card Profile", "اسکول / مکتب اور آئی ڈی کارڈ پروفائل"),
                subtitle = tr(
                    "Appears on printable QR Student ID Cards, PDF Report Cards, Certificates & WhatsApp",
                    "یہ نام اور لوگو آئی ڈی کارڈز، رپورٹ کارڈز، اسناد اور واٹس ایپ پیغامات پر نظر آتا ہے"
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = inst.instituteName.ifBlank { tr("My School / Maktab", "میرا اسکول / مکتب") },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val metaLine = buildList {
                            if (inst.teacherName.isNotBlank()) add("${tr("Teacher", "استاد")}: ${inst.teacherName}")
                            if (inst.academicYear.isNotBlank()) add("${tr("Session", "سیشن")}: ${inst.academicYear}")
                            if (inst.contactPhone.isNotBlank()) add(inst.contactPhone)
                            if (inst.logoThumb.isNotBlank()) add(tr("Logo set", "لوگو محفوظ"))
                        }.joinToString(" • ")
                        Text(
                            text = metaLine.ifBlank {
                                tr(
                                    "Tap below to add your School/Maktab logo, name, Teacher name & print QR ID cards",
                                    "اپنے اسکول/مکتب کا لوگو، نام، استاد کا نام شامل کرنے اور کیو آر کارڈ پرنٹ کرنے کے لیے ٹیپ کریں"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FilledTonalButton(
                    onClick = onOpenIdCardStudio,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_id_card_studio_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Edit School Logo, Profile & ID Cards", "اسکول لوگو، پروفائل اور آئی ڈی کارڈز"))
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenSignaturePad,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_open_signature_button")
                    ) {
                        Text(
                            if (inst.signatureThumb.isNotBlank())
                                tr("Signature ✓", "دستخط ✓")
                            else
                                tr("Ustad Sign", "استاد دستخط"),
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenClassTeachers,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_open_class_teachers_button")
                    ) {
                        Text(tr("Class Ustads", "کلاس اساتذہ"), maxLines = 1)
                    }
                }
            }
        }

        // 1. Local JSON Backup & Restore
        item(key = "settings_backup") {
            SettingsSectionCard(
                title = tr("Local JSON Backup & Restore", "مقامی JSON بیک اپ اور بحالی"),
                subtitle = tr(
                    "Keep an extra offline JSON copy of all students, photos, holidays & logs",
                    "تمام طلبہ، تصاویر، تعطیلات اور ریکارڈز کی آف لائن بیک اپ کاپی محفوظ رکھیں"
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr("Last Local Export", "آخری بیک اپ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateUtils.formatTimestamp(prefs.lastBackupTimestamp),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = tr(
                                    "${uiState.students.size} students • ${uiState.holidays.size} holidays",
                                    "${uiState.students.size} طلبہ • ${uiState.holidays.size} تعطیلات"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onExportBackup,
                    enabled = !isRestoringBackup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_backup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Export JSON Backup", "JSON بیک اپ محفوظ کریں"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onRestoreBackup,
                    enabled = !isRestoringBackup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("restore_backup_button")
                ) {
                    if (isRestoringBackup) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tr("Restoring Backup to Cloud...", "بیک اپ بحال ہو رہا ہے..."),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Restore from Backup", "بیک اپ بحال کریں"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (isRestoringBackup) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // 2. Daily Reminder Settings
        item(key = "settings_reminder") {
            SettingsSectionCard(
                title = tr("Daily Attendance Reminder", "روزانہ حاضری کا الارم"),
                subtitle = tr(
                    "Alerts you when today's attendance hasn't been recorded (skipped on holidays)",
                    "جب آج کی حاضری درج نہ ہوئی ہو تو آپ کو یاد دلاتا ہے (تعطیلات پر خاموش)"
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = tr("Enable Daily Reminder", "روزانہ یاددہانی فعال کریں"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (reminder.enabled) {
                                    tr(
                                        "Scheduled at ${DateUtils.formatTime12Hour(reminder.hour, reminder.minute)}",
                                        "وقت: ${DateUtils.formatTime12Hour(reminder.hour, reminder.minute)}"
                                    )
                                } else {
                                    tr("Currently paused", "فی الحال بند ہے")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = reminder.enabled,
                        onCheckedChange = onToggleReminder,
                        modifier = Modifier.testTag("settings_reminder_switch")
                    )
                }

                if (reminder.enabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!canScheduleExactAlarms) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.lateContainer,
                            border = BorderStroke(1.dp, ext.late.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { ReminderScheduler.openExactAlarmSettings(context) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("settings_enable_exact_alarm_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Exact alarm needed",
                                    tint = ext.late,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Enable Lock-Screen Exact Alarm", "لاک اسکرین درست الارم فعال کریں"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ext.onLateContainer
                                    )
                                    Text(
                                        text = tr(
                                            "Tap to allow alarms to ring even when phone is locked or offline.",
                                            "فون لاک یا آف لائن ہونے پر بھی الارم بجنے کی اجازت دینے کے لیے ٹیپ کریں۔"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.onLateContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    } else if (!canUseFullScreenIntent) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.lateContainer,
                            border = BorderStroke(1.dp, ext.late.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { ReminderScheduler.openFullScreenIntentSettings(context) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("settings_enable_fullscreen_popup_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Full screen popup needed",
                                    tint = ext.late,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Enable Lock-Screen Alarm Popup", "لاک اسکرین الارم پاپ اپ فعال کریں"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ext.onLateContainer
                                    )
                                    Text(
                                        text = tr(
                                            "Tap to allow the reminder alarm popup to appear over your lock screen.",
                                            "لاک اسکرین پر الارم پاپ اپ دکھانے کی اجازت دینے کے لیے ٹیپ کریں۔"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.onLateContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.presentContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = ext.present,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr("Offline & Lock-Screen Alarm Popup Ready", "آف لائن اور لاک اسکرین الارم پاپ اپ تیار ہے"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.onPresentContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_reminder_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(DateUtils.formatTime12Hour(reminder.hour, reminder.minute))
                    }
                    OutlinedButton(
                        onClick = onTestReminder,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_test_reminder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.isAlarmRinging) tr("Stop Ring", "الارم بند") else tr("Test Ring", "ٹیسٹ الارم"))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = tr("Power Alarm Tone (Tap to preview)", "الارم کی گھنٹی (سننے کے لیے ٹیپ کریں)"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlarmSoundStyle.entries.forEach { style ->
                        val selected = reminder.soundStyle == style
                        val isCustom = style == AlarmSoundStyle.CUSTOM_AUDIO
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = if (selected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (isCustom && reminder.customAudioName.isBlank()) {
                                        onPickCustomAlarmAudio()
                                    } else {
                                        onSelectAlarmTone(style)
                                    }
                                }
                                .testTag("settings_alarm_tone_${style.code.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.localizedLabel(lang),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = if (isCustom && reminder.customAudioName.isNotBlank()) {
                                            tr("File: ${reminder.customAudioName}", "فائل: ${reminder.customAudioName}")
                                        } else {
                                            style.localizedDescription(lang)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCustom && reminder.customAudioName.isNotBlank()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = tr("Active", "فعال"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = onPickCustomAlarmAudio,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_pick_custom_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (reminder.customAudioName.isBlank()) {
                                tr("Choose Azaan / Custom MP3 File", "فون سے اذان / MP3 فائل چنیں")
                            } else {
                                tr("Change Azaan / Custom MP3 (${reminder.customAudioName})", "اذان / MP3 بدلیں (${reminder.customAudioName})")
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr("Strong Alarm Vibration", "مضبوط الارم وائبریشن"),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = tr("Vibrate rhythmically along with the alarm ring", "الارم کے ساتھ فون وائبریٹ ہوگا"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = reminder.vibrate,
                        onCheckedChange = onToggleAlarmVibrate,
                        modifier = Modifier.testTag("settings_alarm_vibrate_switch")
                    )
                }
            }
        }

        // 3. Manage Classes / Batches
        item(key = "settings_classes") {
            SettingsSectionCard(
                title = tr("Classes & Batches", "کلاسز اور بیچز"),
                subtitle = tr("Organize students into classes or coaching batches", "طلبہ کو مختلف کلاسز یا بیچز میں ترتیب دیں")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newClassName,
                        onValueChange = { if (it.length <= 80) newClassName = it },
                        placeholder = { Text(tr("e.g., Class 11-A", "مثلاً: درجہ اول، کلاس 5")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_class_input")
                    )
                    Button(
                        onClick = {
                            if (newClassName.isNotBlank()) {
                                onAddClass(newClassName.trim())
                                newClassName = ""
                            }
                        },
                        enabled = newClassName.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("add_class_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add class")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (allClassNames.isEmpty()) {
                    Text(
                        text = tr("No classes created yet.", "ابھی کوئی کلاس نہیں بنائی گئی۔"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allClassNames.forEachIndexed { idx, clsName ->
                            val count = studentCountByClass[clsName] ?: 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = clsName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = tr(
                                                "$count ${if (count == 1) "student" else "students"}",
                                                "$count طلبہ"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteClass(clsName) },
                                    modifier = Modifier.testTag("delete_class_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove $clsName",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < allClassNames.lastIndex) {
                                HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // 4. Appearance (Light / Dark / System)
        item(key = "settings_theme") {
            SettingsSectionCard(
                title = tr("Appearance", "ظاہری شکل (تھیم)"),
                subtitle = tr("Choose your preferred visual theme", "اپنی پسند کی تھیم منتخب کریں")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = prefs.themeMode == mode
                        val icon = when (mode) {
                            AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                            AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            AppThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectThemeMode(mode) }
                                .testTag("theme_mode_${mode.code.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.localizedLabel(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4.5 Privacy & App Lock
        item(key = "settings_app_lock") {
            SettingsSectionCard(
                title = tr("Privacy & App Lock", "پرائیویسی اور ایپ لاک"),
                subtitle = tr(
                    "Protect student records with your phone's Fingerprint, Face, PIN, or Pattern",
                    "فون کے فنگر پرنٹ، چہرے یا پن سے طلبہ کا ڈیٹا محفوظ رکھیں"
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Biometric and screen lock",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = tr("Biometric / Screen Lock", "فنگر پرنٹ / اسکرین لاک"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (prefs.appLockEnabled) {
                                    tr("Locked on app launch & after leaving app", "ایپ کھولتے وقت لاک ہوگا")
                                } else {
                                    tr("Off — anyone with your phone can open Haajiri", "بند — کوئی بھی ایپ کھول سکتا ہے")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.appLockEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                appLockWarning = null
                                onToggleAppLock(false)
                            } else if (!AppLockManager.isDeviceLockAvailable(context)) {
                                appLockWarning = if (lang == AppLanguage.URDU) {
                                    "پہلے فون کی سیٹنگز میں فنگر پرنٹ، چہرہ، پن یا پیٹرن لاک لگائیں۔"
                                } else {
                                    "Set up a Fingerprint, Face, PIN, or Pattern in your phone Settings first."
                                }
                            } else {
                                appLockWarning = null
                                AppLockManager.authenticate(
                                    context = context,
                                    title = if (lang == AppLanguage.URDU) "حاضری ایپ لاک فعال کریں" else "Enable Haajiri App Lock",
                                    subtitle = if (lang == AppLanguage.URDU) "ریکارڈ محفوظ رکھنے کے لیے فون لاک کی تصدیق کریں" else "Confirm your device lock to protect attendance records",
                                    onSuccess = {
                                        appLockWarning = null
                                        onToggleAppLock(true)
                                    },
                                    onError = { msg -> appLockWarning = msg },
                                    onLegacyConfirmIntent = { intent -> legacyLockEnableLauncher.launch(intent) }
                                )
                            }
                        },
                        modifier = Modifier.testTag("settings_app_lock_switch")
                    )
                }

                if (appLockWarning != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.lateContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = appLockWarning!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.onLateContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (prefs.appLockEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onLockAppNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_lock_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Lock App Now", "ایپ ابھی لاک کریں"))
                    }
                }
            }
        }

        // 5. App Data & Reset
        item(key = "settings_data_reset") {
            SettingsSectionCard(
                title = tr("App Data & Reset", "ڈیٹا اور ری سیٹ"),
                subtitle = tr(
                    "Permanently clear all students, classes, holidays, and attendance records from your cloud account",
                    "اپنے کلاؤڈ اکاؤنٹ سے تمام طلبہ، کلاسز، تعطیلات اور حاضری کا ڈیٹا مستقل طور پر حذف کریں"
                )
            ) {
                Button(
                    onClick = { showClearDataConfirm = true },
                    enabled = !isClearingData && (
                        uiState.students.isNotEmpty() ||
                            uiState.archivedStudents.isNotEmpty() ||
                            uiState.classes.isNotEmpty() ||
                            uiState.allAttendance.isNotEmpty() ||
                            uiState.holidays.isNotEmpty()
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("clear_all_data_button")
                ) {
                    if (isClearingData) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(tr("Clearing All Data...", "تمام ڈیٹا حذف ہو رہا ہے..."))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Clear All Data", "تمام ڈیٹا حذف کریں"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialHour = reminder.hour,
            initialMinute = reminder.minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                showTimePicker = false
                onUpdateReminderTime(h, m)
            }
        )
    }

    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = tr("Clear All Cloud Data?", "تمام کلاؤڈ ڈیٹا حذف کریں؟"),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = tr(
                        "This will permanently delete all ${uiState.students.size} students, ${uiState.classes.size} classes, ${uiState.allAttendance.size} attendance records, and ${uiState.holidays.size} holidays. Consider exporting a JSON backup first.",
                        "یہ تمام ${uiState.students.size} طلبہ، ${uiState.classes.size} کلاسز، ${uiState.allAttendance.size} حاضری ریکارڈز اور ${uiState.holidays.size} تعطیلات مستقل طور پر حذف کر دے گا۔ پہلے JSON بیک اپ لینے کا مشورہ دیا جاتا ہے۔"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_all_data_button")
                ) {
                    Text(tr("Delete Everything", "سب کچھ حذف کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, HaajiriTheme.extendedColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
