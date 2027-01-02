package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.FeeStatus
import com.example.reminder.ReminderScheduler
import com.example.ui.AchievementTier
import com.example.ui.HaajiriUiState
import com.example.ui.StudentAchievement
import com.example.ui.StudentAttentionAlert
import com.example.ui.StudentPeriodReport
import com.example.ui.components.AlarmTonePickerDialog
import com.example.ui.components.AttendanceProgressRing
import com.example.ui.components.EmptyHaajiriState
import com.example.ui.components.NeedsAttentionAlertCard
import com.example.ui.components.ReminderTimePickerDialog
import com.example.ui.components.StudentAvatar
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedBadgeLabel
import com.example.ui.i18n.localizedGreeting
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils

@Composable
fun HomeScreen(
    uiState: HaajiriUiState,
    onTakeTodayAttendance: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAddStudent: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onUpdateReminderTime: (Int, Int) -> Unit,
    onSelectAlarmTone: (AlarmSoundStyle) -> Unit,
    onToggleAlarmVibrate: (Boolean) -> Unit,
    onDismissReminderBanner: () -> Unit,
    onTestReminder: () -> Unit,
    onStopAlarmRing: () -> Unit,
    onOpenStudentDetail: (String) -> Unit,
    onCelebrateAchievement: (StudentAchievement) -> Unit,
    onNotifyAttentionParent: (StudentAttentionAlert) -> Unit,
    onOpenQrScanner: () -> Unit = {},
    onOpenIdCardStudio: () -> Unit = {},
    onOpenFeesTracker: () -> Unit = {},
    onOpenNoticeBroadcast: () -> Unit = {},
    onOpenCertificateStudio: () -> Unit = {},
    onOpenExamResults: () -> Unit = {},
    onOpenSabaqTracker: () -> Unit = {},
    onOpenTimetable: () -> Unit = {},
    onOpenTeacherDiary: () -> Unit = {},
    onOpenAutoAwards: () -> Unit = {},
    onOpenStarBoard: () -> Unit = {},
    onOpenLeaveRegister: () -> Unit = {},
    onOpenQaidaKids: () -> Unit = {},
    onPickCustomAlarmAudio: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onCongratulateParent: (StudentAchievement) -> Unit = {},
    onPlayStarShow: (List<StudentAchievement>) -> Unit = {},
    onPlayMissYouShow: (List<StudentAttentionAlert>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val todayOverview = uiState.todayOverview
    val todayHoliday = uiState.todayHoliday
    val reminder = uiState.preferences.reminder
    val topAttendees = uiState.topAttendees
    val frequentAbsentees = uiState.frequentAbsentees

    var showTimePicker by remember { mutableStateOf(false) }
    var showTonePicker by remember { mutableStateOf(false) }
    var showMonthlyStars by remember { mutableStateOf(false) }
    var canScheduleExactAlarms by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context)) }
    var canUseFullScreenIntent by remember { mutableStateOf(ReminderScheduler.canUseFullScreenIntent(context)) }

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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Greeting & Today's Date Header
        item(key = "home_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = localizedGreeting(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Cloud synced",
                                tint = ext.present,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = tr("Haajiri", "حاضری"),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleLanguage)
                                .testTag("home_language_toggle_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = tr("Switch to Urdu", "Switch to English"),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (lang == AppLanguage.URDU) "EN" else "اردو",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "Today's date",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = DateUtils.formatMediumDate(uiState.todayIso),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (uiState.isLoadingCloud) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                if (uiState.cloudError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.absentContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.cloudError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.onAbsentContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 2. Prominent In-App Reminder Alert Banner (hidden automatically when today is a holiday)
        item(key = "home_reminder_banner") {
            AnimatedVisibility(
                visible = uiState.showInAppReminderBanner,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.lateContainer,
                    border = BorderStroke(1.dp, ext.late.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("in_app_reminder_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ext.late),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Attendance reminder alert",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Attendance Pending Today", "آج کی حاضری باقی ہے"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.onLateContainer
                            )
                            Text(
                                text = tr("You haven't recorded today's class attendance yet.", "آپ نے ابھی تک آج کی کلاس کی حاضری نہیں لگائی۔"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.onLateContainer.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onTakeTodayAttendance,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.late,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("banner_mark_now_button")
                                ) {
                                    Text(
                                        text = tr("Mark Now", "ابھی لگائیں"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                if (uiState.isAlarmRinging) {
                                    Button(
                                        onClick = onStopAlarmRing,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ext.absent,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("banner_stop_alarm_button")
                                    ) {
                                        Text(
                                            text = tr("Stop Ring", "الارم بند"),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = onDismissReminderBanner,
                            modifier = Modifier.align(Alignment.Top)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss reminder",
                                tint = ext.onLateContainer
                            )
                        }
                    }
                }
            }
        }

        // 3. Compact Daily Attendance Reminder Control Card
        item(key = "home_reminder_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                contentDescription = "Daily reminder",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Attendance Reminder", "حاضری کی یاددہانی"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showTimePicker = true }
                                        .testTag("home_reminder_time_button")
                                ) {
                                    Text(
                                        text = DateUtils.formatTime12Hour(reminder.hour, reminder.minute),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showTonePicker = true }
                                        .testTag("home_alarm_tone_button")
                                ) {
                                    Text(
                                        text = reminder.soundStyle.localizedLabel(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = if (uiState.isAlarmRinging) tr("Stop", "بند") else tr("Ring", "ٹیسٹ"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.isAlarmRinging) ext.absent else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onTestReminder)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("home_test_reminder_button")
                                )
                            }
                        }

                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = onToggleReminder,
                            modifier = Modifier.testTag("home_reminder_switch")
                        )
                    }

                    if (reminder.enabled && !canScheduleExactAlarms) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.lateContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ReminderScheduler.openExactAlarmSettings(context) }
                                .testTag("home_enable_exact_alarm_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = ext.late,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr("Tap to allow Lock-Screen & Offline Exact Alarm", "لاک اسکرین اور آف لائن الارم کی اجازت کے لیے ٹیپ کریں"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.onLateContainer
                                )
                            }
                        }
                    } else if (reminder.enabled && !canUseFullScreenIntent) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.lateContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ReminderScheduler.openFullScreenIntentSettings(context) }
                                .testTag("home_enable_fullscreen_popup_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = ext.late,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr("Tap to allow Lock-Screen Alarm Popup", "لاک اسکرین الارم پاپ اپ کی اجازت کے لیے ٹیپ کریں"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.onLateContainer
                                )
                            }
                        }
                    } else if (reminder.enabled) {
                        Text(
                            text = tr("Offline & lock-screen alarm popup active", "آف لائن اور لاک اسکرین الارم پاپ اپ فعال ہے"),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.present
                        )
                    }
                }
            }
        }

        // 4. Today's Overview Hero Card (or Empty State if no students)
        if (!uiState.isLoadingCloud && uiState.students.isEmpty()) {
            item(key = "home_empty_state") {
                EmptyHaajiriState(
                    title = tr("Welcome to Haajiri Cloud", "حاضری کلاؤڈ میں خوش آمدید"),
                    subtitle = tr(
                        "Add your first student (with Camera or Gallery photo!) to start taking daily attendance, Register Sheet, and PDF reports.",
                        "روزانہ حاضری، رجسٹر شیٹ اور پی ڈی ایف رپورٹس شروع کرنے کے لیے پہلا طالب علم شامل کریں۔"
                    ),
                    primaryActionLabel = tr("+ Add New Student", "+ نیا طالب علم شامل کریں"),
                    onPrimaryAction = onOpenAddStudent
                )
            }
        } else {
            item(key = "home_hero_card") {
                val heroGradient = Brush.linearGradient(
                    colors = listOf(ext.heroStart, ext.heroEnd)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(heroGradient)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = when {
                                            todayHoliday != null -> tr("Holiday Today", "آج تعطیل ہے")
                                            todayOverview.isMarked -> tr("Today Recorded", "آج درج ہو گئی")
                                            else -> tr("Pending Today", "آج باقی ہے")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (todayHoliday != null) tr("Holiday Declared", "تعطیل کا اعلان") else tr("Today's Overview", "آج کا خلاصہ"),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = when {
                                        todayHoliday != null -> todayHoliday.reason.ifBlank { tr("Holiday — No class today", "تعطیل — آج کلاس نہیں") }
                                        todayOverview.pending == 0 && todayOverview.totalStudents > 0 ->
                                            tr("All ${todayOverview.totalStudents} students accounted for", "تمام ${todayOverview.totalStudents} طلبہ کی حاضری مکمل")
                                        else -> tr("${todayOverview.pending} of ${todayOverview.totalStudents} pending", "${todayOverview.totalStudents} میں سے ${todayOverview.pending} باقی")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }

                            if (todayHoliday != null) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventBusy,
                                        contentDescription = "Holiday today",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            } else {
                                AttendanceProgressRing(
                                    percentage = todayOverview.attendanceRate,
                                    size = 76.dp,
                                    strokeWidth = 8.dp,
                                    activeColor = ext.present,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    centerTextColor = Color.White
                                )
                            }
                        }

                        // Mini 4-stat strip
                        if (todayHoliday == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HeroStatPill(tr("Total", "کل"), todayOverview.totalStudents, Color.White.copy(alpha = 0.16f), Modifier.weight(1f))
                                HeroStatPill(tr("Present", "حاضر"), todayOverview.present, ext.present.copy(alpha = 0.28f), Modifier.weight(1f))
                                HeroStatPill(tr("Absent", "غیر حاضر"), todayOverview.absent, ext.absent.copy(alpha = 0.28f), Modifier.weight(1f))
                                HeroStatPill(tr("Pending", "باقی"), todayOverview.pending, ext.late.copy(alpha = 0.28f), Modifier.weight(1f))
                            }
                        }

                        // Primary CTA button
                        Button(
                            onClick = onTakeTodayAttendance,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = ext.heroStart
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("hero_take_attendance_button")
                        ) {
                            Text(
                                text = when {
                                    todayHoliday != null -> tr("Manage Today's Holiday", "آج کی تعطیل منظم کریں")
                                    todayOverview.isMarked -> tr("Update Attendance", "حاضری اپڈیٹ کریں")
                                    else -> tr("Take Today's Attendance", "آج کی حاضری لگائیں")
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 5. Quick Shortcuts Row (Weekly Summary + Add New Student)
            item(key = "home_shortcuts") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenReports)
                            .testTag("home_weekly_summary_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(ext.presentContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = "Weekly insights",
                                    tint = ext.present,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "${uiState.weeklyAttendanceRate}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr("7-Day Attendance", "7 دن کی حاضری"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenAddStudent)
                            .testTag("home_add_student_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = "Add new student",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = tr("+ Add", "+ شامل کریں"),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tr("New Student (${uiState.students.size} total)", "نیا طالب علم (کل ${uiState.students.size})"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 5.25 Weekly & Monthly Active Star Performers (shown RIGHT below the % summary!)
            if (uiState.weeklyAchievements.isNotEmpty() || uiState.monthlyAchievements.isNotEmpty()) {
                item(key = "home_achievements_spotlight") {
                    val activeList = if (showMonthlyStars) {
                        uiState.monthlyAchievements.ifEmpty { uiState.weeklyAchievements }
                    } else {
                        uiState.weeklyAchievements.ifEmpty { uiState.monthlyAchievements }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_achievements_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFEF3C7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = tr("Active star achievers", "بہترین فعال طلبہ"),
                                            tint = Color(0xFFD97706),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = tr("Active Star Performers", "بہترین اور فعال طلبہ"),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = tr("Tap a student to celebrate their achievement", "کامیابی کی مبارکباد کے لیے طالب علم پر ٹیپ کریں"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF59E0B),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onPlayStarShow(activeList) }
                                        .testTag("home_play_star_show_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = tr("Play Star Show", "اسٹار شو چلائیں"),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = tr("Play Show", "شو چلائیں"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Weekly / Monthly Toggle Pills
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        false to tr("This Week", "اس ہفتے"),
                                        true to tr("This Month", "اس ماہ")
                                    ).forEach { (isMonthly, label) ->
                                        val selected = showMonthlyStars == isMonthly
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable { showMonthlyStars = isMonthly }
                                                .testTag(if (isMonthly) "home_stars_monthly" else "home_stars_weekly")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            activeList.take(3).forEachIndexed { idx, ach ->
                                val badgeColor = when (ach.tier) {
                                    AchievementTier.PERFECT_STAR -> Color(0xFFD97706)
                                    AchievementTier.TOP_ACTIVE -> ext.present
                                    AchievementTier.REGULAR_STAR -> MaterialTheme.colorScheme.primary
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(badgeColor.copy(alpha = 0.08f))
                                        .clickable { onCelebrateAchievement(ach) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("home_star_item_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudentAvatar(
                                        name = ach.student.name,
                                        colorIndex = ach.student.avatarColorIndex,
                                        size = 38.dp,
                                        photoThumb = ach.student.photoThumb
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ach.student.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = ach.tier.localizedBadgeLabel(lang),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = badgeColor
                                            )
                                            if (ach.currentStreak >= 2) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                                        contentDescription = null,
                                                        tint = Color(0xFFD97706),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = tr("${ach.currentStreak}d streak", "مسلسل ${ach.currentStreak} دن"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFFD97706)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${ach.percentage}%",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ext.presentContainer)
                                            .clickable { onCongratulateParent(ach) }
                                            .testTag("home_star_whatsapp_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Send,
                                            contentDescription = tr("Congratulate parent on WhatsApp", "والدین کو واٹس ایپ مبارکباد"),
                                            tint = ext.present,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5.5 Top Attendees & Frequent Absentees Preview Card (also above Classroom Tools)
            if (topAttendees.isNotEmpty() || frequentAbsentees.isNotEmpty()) {
                item(key = "home_insights") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("30-Day Quick Insights", "30 دن کا فوری جائزہ"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(onClick = onOpenReports) {
                                    Text(tr("Full Report", "مکمل رپورٹ"))
                                }
                            }

                            if (topAttendees.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = ext.present,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr("Top Attendees", "سب سے زیادہ حاضر طلبہ"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.present
                                    )
                                }
                                topAttendees.forEach { report ->
                                    InsightStudentRow(
                                        report = report,
                                        badgeText = "${report.percentage}%",
                                        badgeBg = ext.presentContainer,
                                        badgeFg = ext.onPresentContainer,
                                        onClick = { onOpenStudentDetail(report.student.id) }
                                    )
                                }
                            }

                            if (frequentAbsentees.isNotEmpty()) {
                                HorizontalDivider(color = ext.cardBorder)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = ext.absent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr("Frequent Absentees", "زیادہ غیر حاضر طلبہ"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.absent
                                    )
                                }
                                frequentAbsentees.forEach { report ->
                                    InsightStudentRow(
                                        report = report,
                                        badgeText = tr("${report.absent} absent", "${report.absent} غیر حاضر"),
                                        badgeBg = ext.absentContainer,
                                        badgeFg = ext.onAbsentContainer,
                                        onClick = { onOpenStudentDetail(report.student.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5.75 Smart Low-Attendance / Consecutive Absent Alert ("Needs Attention")
            if (uiState.needsAttentionAlerts.isNotEmpty()) {
                item(key = "home_needs_attention") {
                    NeedsAttentionAlertCard(
                        alerts = uiState.needsAttentionAlerts,
                        onOpenStudentDetail = onOpenStudentDetail,
                        onNotifyParent = onNotifyAttentionParent,
                        onPlayMissYouShow = onPlayMissYouShow
                    )
                }
            }

            // 6. Classroom Tools Quick Grid (placed cleanly BELOW Top Achievers & Insights)
            item(key = "home_classroom_tools") {
                val (curY, curMZero) = DateUtils.monthYearPair(0)
                val currentMonthKey = String.format("%04d-%02d", curY, curMZero + 1)
                val paidThisMonthIds = remember(uiState.fees, currentMonthKey) {
                    uiState.fees
                        .filter { it.monthKey == currentMonthKey && FeeStatus.fromCode(it.status) == FeeStatus.PAID }
                        .map { it.studentId }
                        .toHashSet()
                }
                val pendingFeesCount = (uiState.students.size - paidThisMonthIds.size).coerceAtLeast(0)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Quick 3-step guide for brand-new teachers/users
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr("Quick Guide (Asaan Shuruat)", "آسان شروعات — رہنمائی"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr("1. Haajiri: Rozana attend", "۱۔ حاضری: روزانہ لگائیں"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr("2. Qaida: 28 Takhtis & Game", "۲۔ قاعدہ: ۲۸ تختیاں و گیم"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr("3. Reports: PDF & Share", "۳۔ رپورٹس: پی ڈی ایف"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = tr("Classroom Tools", "کلاس روم ٹولز"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ClassroomToolTile(
                        title = tr("Noorani Qaida Kids (Mau UP)", "نورانی قاعدہ بچوں کے لیے"),
                        subtitle = tr("28 Takhtis + Azaan • Puzzle • Notebook • MP4", "۲۸ تختیاں • اذان • پزل • نوٹ بک • ویڈیو"),
                        icon = Icons.Rounded.AutoStories,
                        accent = Color(0xFF059669),
                        containerColor = Color(0xFFECFDF5),
                        onClick = onOpenQaidaKids,
                        testTag = "home_tool_qaida_kids",
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClassroomToolTile(
                        title = tr("Jannat Garden & Lucky Spin", "جنت باغ اور لکی اسپن"),
                        subtitle = tr("Growing Tree • Leagues • Shield • Mystery Wheel", "پودا • لیگ • شیلڈ • لکی اسپن وہیل"),
                        icon = Icons.Rounded.Park,
                        accent = Color(0xFFDB2777),
                        containerColor = Color(0xFFFDF2F8),
                        onClick = onOpenStarBoard,
                        testTag = "home_tool_jannat_garden",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClassroomToolTile(
                            title = tr("Auto Awards", "خودکار انعامات"),
                            subtitle = tr("Bulk PDF & Trophy Shelf", "ایک ساتھ اسناد پی ڈی ایف"),
                            icon = Icons.Rounded.EmojiEvents,
                            accent = Color(0xFFD97706),
                            containerColor = Color(0xFFFEF3C7),
                            onClick = onOpenAutoAwards,
                            testTag = "home_tool_auto_awards",
                            modifier = Modifier.weight(1f)
                        )
                        ClassroomToolTile(
                            title = tr("Leave Register", "چھٹی رجسٹر"),
                            subtitle = tr("Approved leaves log", "منظور شدہ چھٹیاں"),
                            icon = Icons.Rounded.EventBusy,
                            accent = Color(0xFF0284C7),
                            containerColor = Color(0xFFE0F2FE),
                            onClick = onOpenLeaveRegister,
                            testTag = "home_tool_leave_register",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClassroomToolTile(
                            title = tr("QR Scan", "کیو آر اسکین"),
                            subtitle = tr("Instant camera roll call", "فوری کیمرہ حاضری"),
                            icon = Icons.Rounded.QrCodeScanner,
                            accent = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenQrScanner,
                            testTag = "home_tool_qr_scan",
                            modifier = Modifier.weight(1f)
                        )
                        ClassroomToolTile(
                            title = tr("ID Cards", "آئی ڈی کارڈز"),
                            subtitle = tr("School logo & PDF", "ادارے کا لوگو اور کارڈز"),
                            icon = Icons.Rounded.Badge,
                            accent = Color(0xFF0284C7),
                            containerColor = Color(0xFFE0F2FE),
                            onClick = onOpenIdCardStudio,
                            testTag = "home_tool_id_cards",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClassroomToolTile(
                            title = tr("Monthly Fees", "ماہانہ فیس"),
                            subtitle = if (pendingFeesCount > 0) {
                                tr("$pendingFeesCount pending", "$pendingFeesCount بقایا")
                            } else {
                                tr("All settled", "سب ادا شدہ")
                            },
                            icon = Icons.Rounded.Payments,
                            accent = ext.present,
                            containerColor = ext.presentContainer,
                            onClick = onOpenFeesTracker,
                            testTag = "home_tool_fees",
                            modifier = Modifier.weight(1f)
                        )
                        ClassroomToolTile(
                            title = tr("Notice / HW", "نوٹس / ہوم ورک"),
                            subtitle = tr("${uiState.notices.size} saved • WhatsApp", "${uiState.notices.size} محفوظ • واٹس ایپ"),
                            icon = Icons.Rounded.Campaign,
                            accent = Color(0xFFD97706),
                            containerColor = ext.lateContainer,
                            onClick = onOpenNoticeBroadcast,
                            testTag = "home_tool_notices",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClassroomToolTile(
                            title = tr("Certificates", "اسناد / سرٹیفکیٹ"),
                            subtitle = tr("Bulk studio & preview", "ایک ساتھ سند اور پری ویو"),
                            icon = Icons.Rounded.WorkspacePremium,
                            accent = Color(0xFFB45309),
                            containerColor = Color(0xFFFEF3C7),
                            onClick = onOpenCertificateStudio,
                            testTag = "home_tool_certificates",
                            modifier = Modifier.weight(1f)
                        )
                        ClassroomToolTile(
                            title = tr("Exams & Ranks", "امتحانات اور نتائج"),
                            subtitle = tr("${uiState.exams.size} exams • PDF", "${uiState.exams.size} امتحانات • پی ڈی ایف"),
                            icon = Icons.Rounded.Grading,
                            accent = Color(0xFF7C3AED),
                            containerColor = Color(0xFFEDE9FE),
                            onClick = onOpenExamResults,
                            testTag = "home_tool_exams",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val todayDow = remember(uiState.todayIso) {
                            when (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)) {
                                java.util.Calendar.MONDAY -> 1
                                java.util.Calendar.TUESDAY -> 2
                                java.util.Calendar.WEDNESDAY -> 3
                                java.util.Calendar.THURSDAY -> 4
                                java.util.Calendar.FRIDAY -> 5
                                java.util.Calendar.SATURDAY -> 6
                                else -> 7
                            }
                        }
                        val todayPeriodsCount = remember(uiState.timetable, todayDow) {
                            uiState.timetable.count { it.dayOfWeek == todayDow }
                        }
                        val todayDiaryCount = remember(uiState.diaryEntries, uiState.todayIso) {
                            uiState.diaryEntries.count { it.dateIso == uiState.todayIso }
                        }
                        ClassroomToolTile(
                            title = tr("Timetable", "ٹائم ٹیبل"),
                            subtitle = if (todayPeriodsCount > 0) {
                                tr("$todayPeriodsCount classes today", "آج $todayPeriodsCount کلاسز")
                            } else {
                                tr("Weekly schedule", "ہفتہ وار نظام الاوقات")
                            },
                            icon = Icons.Rounded.Schedule,
                            accent = Color(0xFF2563EB),
                            containerColor = Color(0xFFDBEAFE),
                            onClick = onOpenTimetable,
                            testTag = "home_tool_timetable",
                            modifier = Modifier.weight(1f)
                        )
                        ClassroomToolTile(
                            title = tr("Daily Diary", "روزانہ ڈائری"),
                            subtitle = if (todayDiaryCount > 0) {
                                tr("$todayDiaryCount logged today", "آج $todayDiaryCount اندراج")
                            } else {
                                tr("Taught & tomorrow plan", "آج اور کل کا سبق پلان")
                            },
                            icon = Icons.Rounded.MenuBook,
                            accent = Color(0xFF059669),
                            containerColor = Color(0xFFD1FAE5),
                            onClick = onOpenTeacherDiary,
                            testTag = "home_tool_diary",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ClassroomToolTile(
                        title = tr("Sabaq Tracker", "سبق / نصاب ٹریکر"),
                        subtitle = tr("${uiState.lessons.size} logged lessons", "${uiState.lessons.size} اسباق درج"),
                        icon = Icons.Rounded.AutoStories,
                        accent = Color(0xFF0D9488),
                        containerColor = Color(0xFFCCFBF1),
                        onClick = onOpenSabaqTracker,
                        testTag = "home_tool_sabaq",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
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

    if (showTonePicker) {
        AlarmTonePickerDialog(
            selectedStyle = reminder.soundStyle,
            vibrateEnabled = reminder.vibrate,
            isRinging = uiState.isAlarmRinging,
            customAudioName = reminder.customAudioName,
            onSelectStyle = onSelectAlarmTone,
            onPickCustomAudio = onPickCustomAlarmAudio,
            onToggleVibrate = onToggleAlarmVibrate,
            onStopRing = onStopAlarmRing,
            onDismiss = { showTonePicker = false }
        )
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    value: Int,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun InsightStudentRow(
    report: StudentPeriodReport,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudentAvatar(
            name = report.student.name,
            colorIndex = report.student.avatarColorIndex,
            size = 38.dp,
            photoThumb = report.student.photoThumb
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = report.student.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${tr("Roll", "رول")} #${report.student.rollNumber} • ${report.student.className}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = badgeBg
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ClassroomToolTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val ext = HaajiriTheme.extendedColors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
