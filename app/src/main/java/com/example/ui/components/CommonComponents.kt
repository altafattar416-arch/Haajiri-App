package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AttendanceStatus
import com.example.data.model.PendingRestorePreview
import com.example.data.model.RestoreMode
import com.example.reminder.AlarmPopupEvent
import com.example.ui.AchievementTier
import com.example.ui.StudentAchievement
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedPillCode
import com.example.ui.i18n.localizedReason
import com.example.ui.i18n.localizedTitle
import com.example.ui.i18n.tr
import com.example.ui.theme.AvatarPaletteLight
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.PhotoUtils

@Composable
fun StudentAvatar(
    name: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    photoThumb: String = ""
) {
    val accent = AvatarPaletteLight[colorIndex.mod(AvatarPaletteLight.size)]
    val decodedPhoto = remember(photoThumb) { PhotoUtils.decodeThumbnailCached(photoThumb) }

    if (decodedPhoto != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, accent.copy(alpha = 0.55f), CircleShape)
        ) {
            Image(
                bitmap = decodedPhoto,
                contentDescription = "Photo of $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val initials = remember(name) {
            name.trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifEmpty { "?" }
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            )
        }
    }
}

@Composable
fun AttendancePillButton(
    status: AttendanceStatus,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val leaveBlue = Color(0xFF0284C7)
    val leaveContainer = Color(0xFFE0F2FE)
    val onLeaveContainer = Color(0xFF0369A1)

    val activeBg = when (status) {
        AttendanceStatus.PRESENT -> ext.present
        AttendanceStatus.ABSENT -> ext.absent
        AttendanceStatus.LATE -> ext.late
        AttendanceStatus.LEAVE -> leaveBlue
    }
    val inactiveBg = when (status) {
        AttendanceStatus.PRESENT -> ext.presentContainer.copy(alpha = 0.45f)
        AttendanceStatus.ABSENT -> ext.absentContainer.copy(alpha = 0.45f)
        AttendanceStatus.LATE -> ext.lateContainer.copy(alpha = 0.45f)
        AttendanceStatus.LEAVE -> leaveContainer.copy(alpha = 0.6f)
    }
    val inactiveContent = when (status) {
        AttendanceStatus.PRESENT -> ext.onPresentContainer
        AttendanceStatus.ABSENT -> ext.onAbsentContainer
        AttendanceStatus.LATE -> ext.onLateContainer
        AttendanceStatus.LEAVE -> onLeaveContainer
    }

    val containerColor by animateColorAsState(
        targetValue = if (selected) activeBg else inactiveBg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else inactiveContent,
        label = "pillText"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pillScale"
    )

    val shortLetter = status.localizedPillCode(lang)
    val statusDesc = status.localizedLabel(lang)

    Surface(
        modifier = modifier
            .scale(scale)
            .size(width = 42.dp, height = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .semantics {
                contentDescription = "Mark $statusDesc"
            },
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = if (selected) null else BorderStroke(1.dp, activeBg.copy(alpha = 0.28f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = shortLetter,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            )
        }
    }
}

@Composable
fun EmptyHaajiriState(
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, HaajiriTheme.extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_attendance),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(primaryActionLabel)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UstadHolidayDialog(
    dateIso: String,
    initialReason: String,
    isEditingExisting: Boolean,
    onDismiss: () -> Unit,
    onConfirmHoliday: (String) -> Unit,
    onRemoveHoliday: (() -> Unit)? = null
) {
    var reason by remember(dateIso, initialReason) { mutableStateOf(initialReason) }
    val presets = listOf(
        tr("Teacher on leave", "استاد رخصت پر ہیں"),
        tr("Personal work", "ذاتی مصروفیت"),
        tr("Public Holiday", "سرکاری تعطیل"),
        tr("Health leave", "طبی رخصت")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EventBusy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isEditingExisting) tr("Update Holiday", "تعطیل تبدیل کریں") else tr("Mark Holiday", "تعطیل مقرر کریں"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = tr(
                        "${DateUtils.formatFullDate(dateIso)} will be marked as a Holiday and won't count as absent for any student.",
                        "${DateUtils.formatFullDate(dateIso)} کو تعطیل شمار کیا جائے گا اور کسی طالب علم کی غیر حاضری نہیں لگے گی۔"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 120) reason = it },
                    label = { Text(tr("Reason (Optional)", "وجہ (اختیاری)")) },
                    placeholder = { Text(tr("e.g., Public Holiday or Festival", "مثلاً: عید یا سرکاری تعطیل")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_reason_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = reason.equals(preset, ignoreCase = true),
                            onClick = { reason = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmHoliday(reason.trim().ifEmpty { "Holiday" }) },
                modifier = Modifier.testTag("confirm_holiday_button")
            ) {
                Text(if (isEditingExisting) tr("Save Holiday", "محفوظ کریں") else tr("Mark Holiday", "تعطیل لگائیں"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isEditingExisting && onRemoveHoliday != null) {
                    TextButton(
                        onClick = onRemoveHoliday,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = HaajiriTheme.extendedColors.absent
                        ),
                        modifier = Modifier.testTag("remove_holiday_dialog_button")
                    ) {
                        Text(tr("Remove", "ہٹائیں"))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = tr("Set Daily Reminder Time", "روزانہ یاددہانی کا وقت مقرر کریں"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour, state.minute) },
                modifier = Modifier.testTag("confirm_reminder_time_button")
            ) {
                Text(tr("Save Time", "وقت محفوظ کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "منسوخ"))
            }
        }
    )
}

@Composable
fun RestoreBackupConfirmDialog(
    preview: PendingRestorePreview,
    onDismiss: () -> Unit,
    onRestore: (RestoreMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Backup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = tr("Restore Backup Preview", "بیک اپ بحالی کا جائزہ"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "Backup file verified successfully. Choose how you want to restore this data:",
                        "بیک اپ فائل کی تصدیق ہو گئی۔ بحال کرنے کا طریقہ منتخب کریں:"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${preview.studentCount} ${tr("Students", "طلبہ")} • ${preview.classCount} ${tr("Classes", "کلاسیں")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val holidayText = if (preview.holidayCount > 0) " • ${preview.holidayCount} ${tr("Holidays", "تعطیلات")}" else ""
                        Text(
                            text = "${preview.recordCount} ${tr("Attendance Records", "حاضری ریکارڈز")}$holidayText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${tr("Exported:", "ایکسپورٹ:")} ${DateUtils.formatTimestamp(preview.exportedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = tr(
                        "• Merge keeps your existing records and adds missing students/records.\n• Replace clears current cloud data and restores this backup cleanly.",
                        "• ضم کریں: موجودہ ریکارڈ محفوظ رکھ کر نیا ڈیٹا شامل کرے گا۔\n• تبدیل کریں: موجودہ ڈیٹا صاف کر کے یہ بیک اپ بحال کرے گا۔"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onRestore(RestoreMode.MERGE) },
                    modifier = Modifier.testTag("restore_merge_button")
                ) {
                    Text(tr("Merge", "ضم کریں"))
                }
                Button(
                    onClick = { onRestore(RestoreMode.REPLACE) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("restore_replace_button")
                ) {
                    Text(tr("Replace All", "سب تبدیل کریں"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "منسوخ"))
            }
        }
    )
}

@Composable
fun StatusCountChip(
    label: String,
    count: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor
            )
        }
    }
}

@Composable
fun AlarmTonePickerDialog(
    selectedStyle: AlarmSoundStyle,
    vibrateEnabled: Boolean,
    isRinging: Boolean,
    customAudioName: String = "",
    onSelectStyle: (AlarmSoundStyle) -> Unit,
    onPickCustomAudio: (() -> Unit)? = null,
    onToggleVibrate: (Boolean) -> Unit,
    onStopRing: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            onStopRing()
            onDismiss()
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = tr("Azaan & Alarm Ringtone", "اذان اور الارم کی گھنٹی"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            val lang = LocalAppLanguage.current
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = tr("Tap any tone to preview its sound:", "آواز سننے کے لیے کسی بھی دھن پر ٹیپ کریں:"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AlarmSoundStyle.entries.forEach { style ->
                    val isSelected = style == selectedStyle
                    val isCustom = style == AlarmSoundStyle.CUSTOM_AUDIO
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (isCustom && customAudioName.isBlank() && onPickCustomAudio != null) {
                                    onPickCustomAudio()
                                } else {
                                    onSelectStyle(style)
                                }
                            }
                            .testTag("alarm_tone_${style.code.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.localizedLabel(lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = if (isCustom && customAudioName.isNotBlank()) {
                                        tr("Selected: $customAudioName", "منتخب فائل: $customAudioName")
                                    } else {
                                        style.localizedDescription(lang)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCustom && customAudioName.isNotBlank()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (onPickCustomAudio != null) {
                    FilledTonalButton(
                        onClick = onPickCustomAudio,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("dialog_pick_custom_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (customAudioName.isBlank()) {
                                tr("Choose Azaan / Custom MP3", "فون سے اذان / MP3 چنیں")
                            } else {
                                tr("Change Azaan / Custom MP3", "اذان / MP3 فائل بدلیں")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Strong Vibration", "تیز وائبریشن"),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = tr("Pulse vibration with alarm ring", "الارم کے ساتھ وائبریشن"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = vibrateEnabled,
                        onCheckedChange = onToggleVibrate
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isRinging) {
                    OutlinedButton(onClick = onStopRing) {
                        Text(tr("Stop Ring", "آواز بند کریں"))
                    }
                }
                Button(
                    onClick = {
                        onStopRing()
                        onDismiss()
                    }
                ) {
                    Text(tr("Done", "مکمل"))
                }
            }
        }
    )
}

@Composable
fun InAppAlarmPopupDialog(
    event: AlarmPopupEvent,
    soundLabel: String,
    onMarkNow: () -> Unit,
    onSnooze5Min: () -> Unit,
    onStop: () -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    val pulseTransition = rememberInfiniteTransition(label = "alarmPopupPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarmPulseScale"
    )

    Dialog(
        onDismissRequest = onStop,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("in_app_alarm_popup_dialog")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF095D46), Color(0xFF0F766E))
                            )
                        )
                        .padding(vertical = 22.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = soundLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFDE68A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B).copy(alpha = 0.24f))
                                .border(2.dp, Color(0xFFFDE68A), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Attendance reminder alarm",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        Text(
                            text = if (event.alreadyMarkedToday) {
                                tr("Attendance Reminder", "حاضری کی یاددہانی")
                            } else {
                                tr("Time for Attendance!", "حاضری لگانے کا وقت ہو گیا!")
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (event.alreadyMarkedToday) {
                            tr(
                                "Today's attendance is already recorded. Tap below to review or update.",
                                "آج کی حاضری درج ہو چکی ہے۔ جائزہ لینے یا تبدیلی کے لیے نیچے ٹیپ کریں۔"
                            )
                        } else {
                            tr(
                                "Your scheduled Haajiri reminder is ringing. Mark today's class attendance now.",
                                "آپ کی مقررہ حاضری یاددہانی بج رہی ہے۔ ابھی آج کی کلاس کی حاضری لگائیں۔"
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = onMarkNow,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ext.present),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("alarm_popup_mark_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FactCheck,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Mark Attendance Now", "ابھی حاضری لگائیں"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSnooze5Min,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("alarm_popup_snooze_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Snooze 5m", "5 منٹ بعد"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = onStop,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.absent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("alarm_popup_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlarmOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Stop Alarm", "الارم بند"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementCelebrationDialog(
    achievement: StudentAchievement,
    onDismiss: () -> Unit,
    onCongratulateParent: ((StudentAchievement) -> Unit)? = null,
    onGenerateCertificate: ((StudentAchievement) -> Unit)? = null,
    onPlayVideoShow: ((StudentAchievement) -> Unit)? = null
) {
    val ext = HaajiriTheme.extendedColors
    val tierAccent = when (achievement.tier) {
        AchievementTier.PERFECT_STAR -> Color(0xFFD97706)
        AchievementTier.TOP_ACTIVE -> ext.present
        AchievementTier.REGULAR_STAR -> MaterialTheme.colorScheme.primary
    }
    val gradientColors = when (achievement.tier) {
        AchievementTier.PERFECT_STAR -> listOf(Color(0xFFF59E0B), Color(0xFFD97706))
        AchievementTier.TOP_ACTIVE -> listOf(ext.present, Color(0xFF047857))
        AchievementTier.REGULAR_STAR -> listOf(ext.heroStart, ext.heroEnd)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, tierAccent.copy(alpha = 0.45f)),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("achievement_celebration_dialog")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Celebratory Gradient Header with Trophy Emblem
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(gradientColors))
                        .padding(vertical = 22.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = achievement.periodLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Achievement trophy",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        val lang = LocalAppLanguage.current
                        Text(
                            text = achievement.tier.localizedTitle(lang),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Body with Student Avatar, Details & Metrics
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudentAvatar(
                        name = achievement.student.name,
                        colorIndex = achievement.student.avatarColorIndex,
                        size = 58.dp,
                        photoThumb = achievement.student.photoThumb
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = achievement.student.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${tr("Roll #", "رول نمبر ")}${achievement.student.rollNumber} • ${achievement.student.className}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tierAccent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val lang = LocalAppLanguage.current
                        Text(
                            text = achievement.localizedReason(lang),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tierAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AchievementMetricTile(
                            label = tr("Attendance", "حاضری"),
                            value = "${achievement.percentage}%",
                            accent = ext.present,
                            bg = ext.presentContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                        AchievementMetricTile(
                            label = tr("Present", "حاضر"),
                            value = "${achievement.presentDays}/${achievement.totalMarkedDays}",
                            accent = MaterialTheme.colorScheme.primary,
                            bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                        AchievementMetricTile(
                            label = tr("Streak", "تسلسل"),
                            value = tr("${achievement.currentStreak}d", "${achievement.currentStreak} دن"),
                            accent = Color(0xFFD97706),
                            bg = ext.lateContainer.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (onPlayVideoShow != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                onPlayVideoShow(achievement)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("play_video_from_achievement_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = tr("Play Cartoon Video Show", "کارٹون ویڈیو شو چلائیں"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (onGenerateCertificate != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onGenerateCertificate(achievement)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, Color(0xFFD97706).copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB45309)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("certificate_from_achievement_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = tr("Generate Certificate PDF", "سرٹیفکیٹ PDF بنائیں"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (onCongratulateParent != null) {
                        OutlinedButton(
                            onClick = { onCongratulateParent(achievement) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ext.present.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.present),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("congratulate_parent_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = tr("Congratulate Parent (WhatsApp)", "والدین کو مبارکباد (WhatsApp)"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tierAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dismiss_achievement_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = tr("Awesome! Keep It Up", "شاباش! جاری رکھیں"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementMetricTile(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
