package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ReportTimeframe
import com.example.data.model.ReportViewMode
import com.example.data.remote.Student
import com.example.ui.AchievementTier
import com.example.ui.HaajiriUiState
import com.example.ui.ReportExportSpec
import com.example.ui.StudentAchievement
import com.example.ui.StudentAttentionAlert
import com.example.ui.StudentPeriodReport
import com.example.ui.components.AttendanceProgressRing
import com.example.ui.components.ClassComparisonCard
import com.example.ui.components.EmptyHaajiriState
import com.example.ui.components.InteractiveAttendanceBarChart
import com.example.ui.components.NeedsAttentionAlertCard
import com.example.ui.components.RegisterSheetCard
import com.example.ui.components.StudentAvatar
import com.example.ui.components.TopPerformersPodiumCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedBadgeLabel
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedReason
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.PdfReportFormat
import java.util.Locale

private enum class PendingExportFormat { PDF, CSV }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    uiState: HaajiriUiState,
    onSelectTimeframe: (ReportTimeframe) -> Unit,
    onSelectViewMode: (ReportViewMode) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onSelectCustomStart: (String) -> Unit,
    onSelectCustomEnd: (String) -> Unit,
    onApplyCustomPreset: (Int) -> Unit,
    onSelectClassFilter: (String?) -> Unit,
    onOpenStudentDetail: (String) -> Unit,
    onShareStudentReportCard: (Student) -> Unit,
    onCelebrateAchievement: (StudentAchievement) -> Unit,
    onNotifyAttentionParent: (StudentAttentionAlert) -> Unit,
    onExportPdf: (ReportExportSpec) -> Unit,
    onExportCsv: (ReportExportSpec) -> Unit,
    onCongratulateParent: (StudentAchievement) -> Unit = {},
    autoAwardsBundle: com.example.ui.AutoAwardsBundle = com.example.ui.AutoAwardsBundle(),
    onOpenAutoAwards: () -> Unit = {},
    onOpenStarBoard: () -> Unit = {},
    onOpenLeaveRegister: () -> Unit = {},
    onPlayStarShow: (List<StudentAchievement>) -> Unit = {},
    onPlayMissYouShow: (List<StudentAttentionAlert>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val report = uiState.periodReport
    val availableClasses = uiState.availableClasses

    var pickingCustomStart by remember { mutableStateOf(false) }
    var pickingCustomEnd by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf<PendingExportFormat?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hall of Fame & Auto Awards Center Banner
        if (uiState.students.isNotEmpty()) {
            item(key = "hall_of_fame_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = androidx.compose.ui.graphics.Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFFCD34D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Hall of Fame & Auto Awards", "ہال آف فیم اور خودکار انعامات"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color(0xFF92400E)
                                )
                                Text(
                                    text = tr(
                                        "W: ${autoAwardsBundle.weeklyChampions.size} • M: ${autoAwardsBundle.monthlyStars.size} • Y: ${autoAwardsBundle.yearlyLegends.size} • Rising: ${autoAwardsBundle.risingStars.size + autoAwardsBundle.mostImproved.size}",
                                        "ہفتہ: ${autoAwardsBundle.weeklyChampions.size} • ماہ: ${autoAwardsBundle.monthlyStars.size} • سال: ${autoAwardsBundle.yearlyLegends.size} • نئے: ${autoAwardsBundle.risingStars.size + autoAwardsBundle.mostImproved.size}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = androidx.compose.ui.graphics.Color(0xFFB45309)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenAutoAwards,
                                shape = RoundedCornerShape(12.dp),
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = androidx.compose.ui.graphics.Color(0xFFD97706)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("reports_open_auto_awards_btn")
                            ) {
                                Text(tr("Bulk Certificates", "ایک ساتھ سرٹیفکیٹ"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenStarBoard,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("reports_open_star_board_btn")
                            ) {
                                Text(tr("Star Board", "اسٹار بورڈ"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenLeaveRegister,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .testTag("reports_open_leave_register_btn")
                            ) {
                                Text(tr("Leaves", "چھٹیاں"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Header + Export PDF & CSV Buttons
        item(key = "reports_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = tr("Reports", "رپورٹس"),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = tr("Weekly, monthly, yearly & custom analytics", "ہفتہ وار، ماہانہ، سالانہ اور مخصوص تجزیات"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { pendingExportFormat = PendingExportFormat.PDF },
                        enabled = uiState.students.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Download PDF", "پی ڈی ایف ڈاؤن لوڈ"))
                    }

                    FilledTonalButton(
                        onClick = { pendingExportFormat = PendingExportFormat.CSV },
                        enabled = uiState.students.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("CSV", "سی ایس وی"))
                    }
                }
            }
        }

        // Segmented Timeframe Switcher (Weekly | Monthly | Yearly | Custom)
        item(key = "reports_timeframes") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReportTimeframe.entries.forEach { tf ->
                        val selected = uiState.reportTimeframe == tf
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTimeframe(tf) }
                                .testTag("report_tab_${tf.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tf.localizedLabel(lang),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Period Navigator OR Custom Date Range Picker + Optional Class Chips
        item(key = "reports_period_nav") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (uiState.reportTimeframe == ReportTimeframe.CUSTOM) {
                    CustomDateRangeCard(
                        startIso = uiState.customReportStartIso,
                        endIso = uiState.customReportEndIso,
                        onPickStart = { pickingCustomStart = true },
                        onPickEnd = { pickingCustomEnd = true },
                        onApplyPreset = onApplyCustomPreset
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onShiftPeriod(-1) },
                                modifier = Modifier.testTag("report_prev_period_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = tr("Previous period", "پچھلی مدت")
                                )
                            }
                            Text(
                                text = report.periodLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { onShiftPeriod(1) },
                                enabled = uiState.reportPeriodOffset < 0,
                                modifier = Modifier.testTag("report_next_period_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = tr("Next period", "اگلی مدت")
                                )
                            }
                        }
                    }
                }

                if (availableClasses.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.reportClassFilter == null,
                            onClick = { onSelectClassFilter(null) },
                            label = { Text(tr("All Classes", "تمام کلاسز")) }
                        )
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = uiState.reportClassFilter == cls,
                                onClick = {
                                    onSelectClassFilter(if (uiState.reportClassFilter == cls) null else cls)
                                },
                                label = { Text(cls) }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.students.isEmpty()) {
            item(key = "reports_empty") {
                EmptyHaajiriState(
                    title = tr("No Analytics Yet", "ابھی کوئی رپورٹ نہیں"),
                    subtitle = tr(
                        "Add students and record attendance to view Weekly, Monthly, Yearly, and Custom trends.",
                        "ہفتہ وار، ماہانہ اور سالانہ رپورٹس دیکھنے کے لیے طلبہ شامل کریں اور حاضری لگائیں۔"
                    )
                )
            }
        } else {
            // Summary Metrics Card (Circular Ring + Working Days + Holidays + Avg Present / Avg Absent)
            item(key = "reports_summary") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            AttendanceProgressRing(
                                percentage = report.overallPercentage,
                                size = 90.dp,
                                strokeWidth = 10.dp,
                                activeColor = when {
                                    report.overallPercentage >= 80 -> ext.present
                                    report.overallPercentage >= 60 -> ext.late
                                    else -> ext.absent
                                }
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr("Overall Attendance", "مجموعی حاضری"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventAvailable,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    val holidayPart = if (report.holidayCount > 0) {
                                        tr(
                                            " • ${report.holidayCount} ${if (report.holidayCount == 1) "Holiday" else "Holidays"}",
                                            " • ${report.holidayCount} تعطیلات"
                                        )
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = tr(
                                            "${report.workingDaysInPeriod} working days (${report.workingDaysRecorded} marked$holidayPart)",
                                            "${report.workingDaysInPeriod} تعلیمی دن (${report.workingDaysRecorded} درج$holidayPart)"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = tr(
                                        "P: ${report.totalPresent}  •  A: ${report.totalAbsent}  •  L: ${report.totalLate}",
                                        "حاضر: ${report.totalPresent}  •  غیر حاضر: ${report.totalAbsent}  •  تاخیر: ${report.totalLate}"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricMiniCard(
                                label = tr("Avg Present / Day", "اوسط حاضر / دن"),
                                value = String.format(Locale.getDefault(), "%.1f", report.averagePresent),
                                accent = ext.present,
                                bg = ext.presentContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            )
                            MetricMiniCard(
                                label = tr("Avg Absent / Day", "اوسط غیر حاضر / دن"),
                                value = String.format(Locale.getDefault(), "%.1f", report.averageAbsent),
                                accent = ext.absent,
                                bg = ext.absentContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Interactive Bar Chart Card
            item(key = "reports_bar_chart") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (report.timeframe) {
                                    ReportTimeframe.WEEKLY -> tr("Daily Attendance Trend", "روزانہ حاضری کا گراف")
                                    ReportTimeframe.MONTHLY -> tr("Weekly Breakdown", "ہفتہ وار تفصیل")
                                    ReportTimeframe.YEARLY -> tr("12-Month Overview", "12 ماہ کا جائزہ")
                                    ReportTimeframe.CUSTOM -> tr("Custom Period Trend", "مخصوص مدت کا گراف")
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = tr("Tap bar for details", "تفصیل کے لیے ٹیپ کریں"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        InteractiveAttendanceBarChart(points = report.chartPoints)
                    }
                }
            }

            // Top 3 Star Performers Podium
            if (report.topAchievements.isNotEmpty()) {
                item(key = "reports_top_podium") {
                    TopPerformersPodiumCard(
                        achievements = report.topAchievements,
                        periodLabel = report.periodLabel,
                        onCelebrateAchievement = onCelebrateAchievement,
                        onPlayShow = onPlayStarShow
                    )
                }
            }

            // Class-Wise Comparison Card (when 2+ classes exist)
            if (report.classComparisons.size >= 2) {
                item(key = "reports_class_comparison") {
                    ClassComparisonCard(
                        comparisons = report.classComparisons,
                        periodLabel = report.periodLabel,
                        selectedClassFilter = uiState.reportClassFilter,
                        onSelectClass = onSelectClassFilter
                    )
                }
            }

            // Needs Attention Alert Card (filtered by selected class if active)
            val filteredAttentionAlerts = if (uiState.reportClassFilter == null) {
                uiState.needsAttentionAlerts
            } else {
                uiState.needsAttentionAlerts.filter { it.student.className == uiState.reportClassFilter }
            }
            if (filteredAttentionAlerts.isNotEmpty()) {
                item(key = "reports_needs_attention") {
                    NeedsAttentionAlertCard(
                        alerts = filteredAttentionAlerts,
                        onOpenStudentDetail = onOpenStudentDetail,
                        onNotifyParent = onNotifyAttentionParent,
                        maxVisible = 5,
                        onPlayMissYouShow = onPlayMissYouShow
                    )
                }
            }

            // Active Star Performers & Achievements Card for the Selected Period
            if (report.topAchievements.isNotEmpty()) {
                item(key = "reports_top_achievements") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reports_achievements_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Top active achievers",
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Top Active Students & Achievements", "بہترین طلبہ اور کامیابیاں"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = tr(
                                            "Most regular attendees in ${report.periodLabel} • Tap to celebrate",
                                            "${report.periodLabel} میں سب سے زیادہ باقاعدہ طلبہ • مبارکباد کے لیے ٹیپ کریں"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            report.topAchievements.take(4).forEachIndexed { idx, ach ->
                                val accent = when (ach.tier) {
                                    AchievementTier.PERFECT_STAR -> Color(0xFFD97706)
                                    AchievementTier.TOP_ACTIVE -> ext.present
                                    AchievementTier.REGULAR_STAR -> MaterialTheme.colorScheme.primary
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accent.copy(alpha = 0.08f))
                                        .clickable { onCelebrateAchievement(ach) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("report_achievement_row_$idx"),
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
                                        Text(
                                            text = ach.localizedReason(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = ach.tier.localizedBadgeLabel(lang),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = accent
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ext.presentContainer)
                                            .clickable { onCongratulateParent(ach) }
                                            .testTag("report_achievement_whatsapp_$idx"),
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

            // Attendance Rate + [Cards | Register Sheet] View Toggle
            item(key = "reports_view_mode_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Attendance Rate", "حاضری کی شرح"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewModePill(
                                label = tr("Cards", "کارڈز"),
                                icon = Icons.Rounded.ViewAgenda,
                                selected = uiState.reportViewMode == ReportViewMode.CARDS,
                                activeColor = ext.present,
                                onClick = { onSelectViewMode(ReportViewMode.CARDS) },
                                testTag = "report_mode_cards"
                            )
                            ViewModePill(
                                label = tr("Register Sheet", "رجسٹر شیٹ"),
                                icon = Icons.Rounded.GridOn,
                                selected = uiState.reportViewMode == ReportViewMode.REGISTER_SHEET,
                                activeColor = ext.present,
                                onClick = { onSelectViewMode(ReportViewMode.REGISTER_SHEET) },
                                testTag = "report_mode_register_sheet"
                            )
                        }
                    }
                }
            }

            if (uiState.reportViewMode == ReportViewMode.REGISTER_SHEET) {
                item(key = "reports_register_sheet") {
                    RegisterSheetCard(
                        report = report,
                        onOpenStudentDetail = onOpenStudentDetail
                    )
                }
            } else {
                items(items = report.studentReports, key = { it.student.id }) { itemReport ->
                    StudentReportRowCard(
                        report = itemReport,
                        workingDaysInPeriod = report.workingDaysInPeriod,
                        onClick = { onOpenStudentDetail(itemReport.student.id) },
                        onShareReportCard = { onShareStudentReportCard(itemReport.student) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (pickingCustomStart || pickingCustomEnd) {
        val isStart = pickingCustomStart
        val initialIso = if (isStart) uiState.customReportStartIso else uiState.customReportEndIso
        val todayUtc = remember { DateUtils.isoToUtcMillis(DateUtils.todayIso()) }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoToUtcMillis(initialIso),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtc + 86_400_000L
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = {
                pickingCustomStart = false
                pickingCustomEnd = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val pickedIso = DateUtils.utcMillisToIso(millis)
                            if (isStart) onSelectCustomStart(pickedIso) else onSelectCustomEnd(pickedIso)
                        }
                        pickingCustomStart = false
                        pickingCustomEnd = false
                    }
                ) {
                    Text(tr("Apply", "لاگو کریں"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pickingCustomStart = false
                        pickingCustomEnd = false
                    }
                ) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Text(
                        text = if (isStart) tr("Select Start Date", "شروع کی تاریخ چنیں") else tr("Select End Date", "آخری تاریخ چنیں"),
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                }
            )
        }
    }

    val exportFormat = pendingExportFormat
    if (exportFormat != null) {
        ReportExportOptionsDialog(
            format = exportFormat,
            initialTimeframe = uiState.reportTimeframe,
            initialPeriodOffset = uiState.reportPeriodOffset,
            initialCustomStartIso = uiState.customReportStartIso,
            initialCustomEndIso = uiState.customReportEndIso,
            initialClassFilter = uiState.reportClassFilter,
            initialPdfFormat = if (uiState.reportViewMode == ReportViewMode.REGISTER_SHEET) {
                PdfReportFormat.REGISTER_SHEET
            } else {
                PdfReportFormat.NORMAL
            },
            availableClasses = availableClasses,
            onDismiss = { pendingExportFormat = null },
            onConfirmExport = { spec ->
                pendingExportFormat = null
                if (exportFormat == PendingExportFormat.PDF) {
                    onExportPdf(spec)
                } else {
                    onExportCsv(spec)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportExportOptionsDialog(
    format: PendingExportFormat,
    initialTimeframe: ReportTimeframe,
    initialPeriodOffset: Int,
    initialCustomStartIso: String,
    initialCustomEndIso: String,
    initialClassFilter: String?,
    initialPdfFormat: PdfReportFormat,
    availableClasses: List<String>,
    onDismiss: () -> Unit,
    onConfirmExport: (ReportExportSpec) -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    var selectedTimeframe by remember { mutableStateOf(initialTimeframe) }
    var periodOffset by remember { mutableIntStateOf(initialPeriodOffset) }
    var customStartIso by remember { mutableStateOf(initialCustomStartIso) }
    var customEndIso by remember { mutableStateOf(initialCustomEndIso) }
    var selectedClass by remember { mutableStateOf(initialClassFilter) }
    var selectedPdfFormat by remember { mutableStateOf(initialPdfFormat) }
    var pickingDialogStart by remember { mutableStateOf(false) }
    var pickingDialogEnd by remember { mutableStateOf(false) }

    val periodPreviewLabel = remember(selectedTimeframe, periodOffset, customStartIso, customEndIso) {
        when (selectedTimeframe) {
            ReportTimeframe.WEEKLY -> {
                val (s, e) = DateUtils.weekRange(periodOffset)
                if (periodOffset == 0) "This Week (${DateUtils.formatShortDayMonth(s)} – ${DateUtils.formatShortDayMonth(e)})"
                else "${DateUtils.formatShortDayMonth(s)} – ${DateUtils.formatShortDayMonth(e)}"
            }
            ReportTimeframe.MONTHLY -> DateUtils.monthLabel(periodOffset)
            ReportTimeframe.YEARLY -> DateUtils.yearNumber(periodOffset).toString()
            ReportTimeframe.CUSTOM -> {
                val (s, e) = if (customStartIso <= customEndIso) customStartIso to customEndIso else customEndIso to customStartIso
                "${DateUtils.formatMediumDate(s)} – ${DateUtils.formatMediumDate(e)}"
            }
        }
    }

    val isPdf = format == PendingExportFormat.PDF

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.TableChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isPdf) tr("Download PDF Report", "پی ڈی ایف رپورٹ ڈاؤن لوڈ") else tr("Download CSV Report", "سی ایس وی رپورٹ ڈاؤن لوڈ"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            val dialogLang = LocalAppLanguage.current
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isPdf) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Report Format (Easy for Parents)", "رپورٹ فارمیٹ (والدین کے لیے آسان)"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PdfReportFormat.entries.forEach { pdfFmt ->
                                val selected = selectedPdfFormat == pdfFmt
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else ext.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedPdfFormat = pdfFmt }
                                        .testTag("export_pdf_format_${pdfFmt.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (pdfFmt == PdfReportFormat.NORMAL) {
                                                    Icons.Rounded.ViewAgenda
                                                } else {
                                                    Icons.Rounded.GridOn
                                                },
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = pdfFmt.localizedLabel(dialogLang),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = pdfFmt.localizedDescription(dialogLang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = tr("Choose report period:", "رپورٹ کی مدت منتخب کریں:"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // 4 Period Selector Pills (Weekly / Monthly / Yearly / Custom)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        ReportTimeframe.entries.forEach { tf ->
                            val selected = selectedTimeframe == tf
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        if (selectedTimeframe != tf) {
                                            selectedTimeframe = tf
                                            periodOffset = 0
                                        }
                                    }
                                    .testTag("export_dialog_tf_${tf.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tf.localizedLabel(dialogLang),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Period Navigator OR Custom Date Pickers
                if (selectedTimeframe == ReportTimeframe.CUSTOM) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { pickingDialogStart = true }
                                    .testTag("export_dialog_custom_start")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = tr("From", "سے"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = DateUtils.formatMediumDate(customStartIso),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { pickingDialogEnd = true }
                                    .testTag("export_dialog_custom_end")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = tr("To", "تک"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = DateUtils.formatMediumDate(customEndIso),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7 to "7 Days", 30 to "30 Days", 90 to "3 Months", 180 to "6 Months").forEach { (days, label) ->
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable {
                                            val today = DateUtils.todayIso()
                                            customStartIso = DateUtils.addDays(today, -(days - 1))
                                            customEndIso = today
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { periodOffset -= 1 },
                                modifier = Modifier.testTag("export_dialog_prev_period")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous period"
                                )
                            }
                            Text(
                                text = periodPreviewLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { if (periodOffset < 0) periodOffset += 1 },
                                enabled = periodOffset < 0,
                                modifier = Modifier.testTag("export_dialog_next_period")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next period"
                                )
                            }
                        }
                    }
                }

                // Class Filter Selector
                if (availableClasses.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("Class / Batch", "کلاس / بیچ"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedClass == null,
                                onClick = { selectedClass = null },
                                label = { Text(tr("All Classes", "تمام کلاسز"), style = MaterialTheme.typography.labelSmall) }
                            )
                            availableClasses.forEach { cls ->
                                FilterChip(
                                    selected = selectedClass == cls,
                                    onClick = { selectedClass = if (selectedClass == cls) null else cls },
                                    label = { Text(cls, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                // Clear Summary Preview Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val fmtLabel = if (isPdf) "${selectedPdfFormat.localizedLabel(dialogLang)} PDF" else "CSV"
                    Text(
                        text = "${selectedTimeframe.localizedLabel(dialogLang)} $fmtLabel • $periodPreviewLabel • ${selectedClass ?: tr("All Classes", "تمام کلاسز")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmExport(
                        ReportExportSpec(
                            timeframe = selectedTimeframe,
                            periodOffset = periodOffset,
                            customStartIso = customStartIso,
                            customEndIso = customEndIso,
                            classFilter = selectedClass,
                            pdfFormat = if (isPdf) selectedPdfFormat else PdfReportFormat.NORMAL
                        )
                    )
                },
                modifier = Modifier.testTag("confirm_download_report_button")
            ) {
                Text(if (isPdf) tr("Save PDF", "پی ڈی ایف محفوظ کریں") else tr("Save CSV", "سی ایس وی محفوظ کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "منسوخ"))
            }
        }
    )

    if (pickingDialogStart || pickingDialogEnd) {
        val isStart = pickingDialogStart
        val initialIso = if (isStart) customStartIso else customEndIso
        val todayUtc = remember { DateUtils.isoToUtcMillis(DateUtils.todayIso()) }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoToUtcMillis(initialIso),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtc + 86_400_000L
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = {
                pickingDialogStart = false
                pickingDialogEnd = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = DateUtils.utcMillisToIso(millis)
                            if (isStart) {
                                customStartIso = picked
                                if (picked > customEndIso) customEndIso = picked
                            } else {
                                customEndIso = picked
                                if (picked < customStartIso) customStartIso = picked
                            }
                        }
                        pickingDialogStart = false
                        pickingDialogEnd = false
                    }
                ) {
                    Text(tr("Apply", "لاگو کریں"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pickingDialogStart = false
                        pickingDialogEnd = false
                    }
                ) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Text(
                        text = if (isStart) tr("Select Start Date", "شروع کی تاریخ چنیں") else tr("Select End Date", "آخری تاریخ چنیں"),
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun ViewModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CustomDateRangeCard(
    startIso: String,
    endIso: String,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onApplyPreset: (Int) -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickStart)
                        .testTag("custom_start_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Start date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = tr("From", "سے"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateUtils.formatMediumDate(startIso),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickEnd)
                        .testTag("custom_end_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = tr("End date", "آخری تاریخ"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = tr("To", "تک"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateUtils.formatMediumDate(endIso),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(7 to "7 Days", 30 to "30 Days", 90 to "3 Months", 180 to "6 Months").forEach { (days, label) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onApplyPreset(days) }
                            .testTag("custom_preset_$days")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StudentReportRowCard(
    report: StudentPeriodReport,
    workingDaysInPeriod: Int,
    onClick: () -> Unit,
    onShareReportCard: () -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    val barColor = when {
        report.total == 0 -> MaterialTheme.colorScheme.outline
        report.percentage >= 80 -> ext.present
        report.percentage >= 60 -> ext.late
        else -> ext.absent
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("report_student_${report.student.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentAvatar(
                    name = report.student.name,
                    colorIndex = report.student.avatarColorIndex,
                    size = 42.dp,
                    photoThumb = report.student.photoThumb
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.student.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tr("Roll", "رول")} #${report.student.rollNumber} • ${report.student.className}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (report.total == 0) "—" else "${report.percentage}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = barColor
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShareReportCard)
                        .testTag("report_student_pdf_${report.student.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = tr("Share report card PDF", "رپورٹ کارڈ پی ڈی ایف شیئر کریں"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "PDF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (report.achievementTier != null || report.currentStreak >= 3) {
                val rowLang = LocalAppLanguage.current
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    report.achievementTier?.let { tier ->
                        val tierColor = when (tier) {
                            AchievementTier.PERFECT_STAR -> Color(0xFFD97706)
                            AchievementTier.TOP_ACTIVE -> ext.present
                            AchievementTier.REGULAR_STAR -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tierColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = tierColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = tier.localizedBadgeLabel(rowLang),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tierColor
                                )
                            }
                        }
                    }
                    if (report.currentStreak >= 3) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.lateContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = tr("${report.currentStreak}d active streak", "مسلسل ${report.currentStreak} دن حاضر"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { if (report.total == 0) 0f else report.percentage / 100f },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${tr("P", "حاضر")}: ${report.present}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.present
                )
                Text(
                    text = "${tr("A", "غیر حاضر")}: ${report.absent}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.absent
                )
                Text(
                    text = "${tr("L", "تاخیر")}: ${report.late}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.late
                )
                if (report.leave > 0) {
                    Text(
                        text = "${tr("LV", "رخصت")}: ${report.leave}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF0284C7)
                    )
                }
                Text(
                    text = if (workingDaysInPeriod > 0) {
                        tr("${report.total}/$workingDaysInPeriod days", "${report.total}/$workingDaysInPeriod دن")
                    } else {
                        tr("${report.total} days", "${report.total} دن")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
