package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceStatus
import com.example.ui.PeriodAnalyticsReport
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedPillCode
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils

/**
 * Classic classroom Attendance Register Sheet with a sticky Student column on the left
 * and a single synchronized horizontally scrollable grid of Date columns + Summary (P/A/%).
 */
@Composable
fun RegisterSheetCard(
    report: PeriodAnalyticsReport,
    onOpenStudentDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val horizontalScroll = rememberScrollState()
    val dates = report.registerDates
    val nameColWidth = 148.dp
    val dayColWidth = 38.dp
    val rowHeight = 50.dp

    val dateHeaders = remember(dates) {
        dates.map { iso ->
            val dayNum = iso.takeLast(2).trimStart('0').ifEmpty { iso.takeLast(2) }
            val weekday = DateUtils.formatWeekdayShort(iso).take(2)
            Triple(iso, dayNum, weekday)
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("register_sheet_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Legend Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tr("Register Sheet", "رجسٹر شیٹ")} (${dates.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RegisterLegendPill(AttendanceStatus.PRESENT.localizedPillCode(lang), ext.presentContainer, ext.onPresentContainer)
                    RegisterLegendPill(AttendanceStatus.ABSENT.localizedPillCode(lang), ext.absentContainer, ext.onAbsentContainer)
                    RegisterLegendPill(AttendanceStatus.LATE.localizedPillCode(lang), ext.lateContainer, ext.onLateContainer)
                    RegisterLegendPill(AttendanceStatus.LEAVE.localizedPillCode(lang), Color(0xFFE0F2FE), Color(0xFF0369A1))
                    RegisterLegendPill("H", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                }
            }

            // Active Star Performers & Achievements Strip inside Register Sheet
            if (report.topAchievements.isNotEmpty()) {
                val topLine = report.topAchievements.take(3).mapIndexed { i, item ->
                    "#${i + 1} ${item.student.name} (${item.tier.badgeLabel} ${item.percentage}%)"
                }.joinToString(" • ")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFFBEB))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "★ Active Stars:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFB45309)
                    )
                    Text(
                        text = topLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF92400E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = Color(0xFFFCD34D).copy(alpha = 0.6f))
            }

            if (report.studentReports.isEmpty()) {
                Text(
                    text = tr("No students to display in Register Sheet.", "رجسٹر شیٹ میں دکھانے کے لیے کوئی طالب علم نہیں۔"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            } else {
                // Two-pane sticky-left + synchronized-scroll right table
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Sticky Left Student Column
                    Column(modifier = Modifier.width(nameColWidth)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = tr("Student", "طالب علم"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider(color = ext.cardBorder)

                        report.studentReports.forEachIndexed { idx, row ->
                            val rowBg = if (idx % 2 == 1) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                            } else {
                                Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight)
                                    .background(rowBg)
                                    .clickable { onOpenStudentDetail(row.student.id) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudentAvatar(
                                    name = row.student.name,
                                    colorIndex = row.student.avatarColorIndex,
                                    size = 30.dp,
                                    photoThumb = row.student.photoThumb
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (row.achievementTier != null) "★ ${row.student.name}" else row.student.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subLine = row.achievementTier?.badgeLabel
                                        ?: if (row.currentStreak >= 3) "${row.currentStreak}d streak" else "#${row.student.rollNumber}"
                                    Text(
                                        text = subLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (row.achievementTier != null) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (idx < report.studentReports.lastIndex) {
                                HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.55f))
                            }
                        }
                    }

                    // Vertical separator between sticky column and scrollable date cells
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(46.dp + rowHeight * report.studentReports.size)
                            .background(ext.cardBorder)
                    )

                    // Scrollable Date Columns + Summary Columns
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScroll)
                    ) {
                        // Header row
                        Row(
                            modifier = Modifier
                                .height(46.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dateHeaders.forEach { (iso, dayNum, weekday) ->
                                val isHoliday = iso in report.holidayDateMap
                                Column(
                                    modifier = Modifier
                                        .width(dayColWidth)
                                        .background(
                                            if (isHoliday) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isHoliday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isHoliday) "HOL" else weekday,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHoliday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Summary header columns
                            RegisterSummaryHeaderCell("P", ext.present, 36.dp)
                            RegisterSummaryHeaderCell("A", ext.absent, 36.dp)
                            RegisterSummaryHeaderCell("Rate", MaterialTheme.colorScheme.primary, 52.dp)
                            RegisterSummaryHeaderCell("Badge", Color(0xFFB45309), 86.dp)
                        }
                        HorizontalDivider(color = ext.cardBorder)

                        // Data rows
                        report.studentReports.forEachIndexed { idx, row ->
                            val rowBg = if (idx % 2 == 1) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                            } else {
                                Color.Transparent
                            }
                            val perDateMap = report.registerStatusGrid[row.student.id].orEmpty()
                            Row(
                                modifier = Modifier
                                    .height(rowHeight)
                                    .background(rowBg),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dateHeaders.forEach { (iso, _, _) ->
                                    val isHoliday = iso in report.holidayDateMap
                                    val status = perDateMap[iso]
                                    Box(
                                        modifier = Modifier
                                            .width(dayColWidth)
                                            .height(rowHeight)
                                            .background(
                                                if (isHoliday) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                                                else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isHoliday -> {
                                                RegisterCellBadge(
                                                    letter = "H",
                                                    bg = MaterialTheme.colorScheme.primaryContainer,
                                                    fg = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            status == AttendanceStatus.PRESENT -> {
                                                RegisterCellBadge(AttendanceStatus.PRESENT.localizedPillCode(lang), ext.presentContainer, ext.onPresentContainer)
                                            }
                                            status == AttendanceStatus.ABSENT -> {
                                                RegisterCellBadge(AttendanceStatus.ABSENT.localizedPillCode(lang), ext.absentContainer, ext.onAbsentContainer)
                                            }
                                            status == AttendanceStatus.LATE -> {
                                                RegisterCellBadge(AttendanceStatus.LATE.localizedPillCode(lang), ext.lateContainer, ext.onLateContainer)
                                            }
                                            status == AttendanceStatus.LEAVE -> {
                                                RegisterCellBadge(AttendanceStatus.LEAVE.localizedPillCode(lang), Color(0xFFE0F2FE), Color(0xFF0369A1))
                                            }
                                            else -> {
                                                Text(
                                                    text = "·",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Summary values
                                Text(
                                    text = row.present.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ext.present,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(36.dp)
                                )
                                Text(
                                    text = row.absent.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ext.absent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(36.dp)
                                )
                                val pctColor = when {
                                    row.total == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                    row.percentage >= 80 -> ext.present
                                    row.percentage >= 60 -> ext.late
                                    else -> ext.absent
                                }
                                Text(
                                    text = if (row.total == 0) "—" else "${row.percentage}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = pctColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(52.dp)
                                )
                                Text(
                                    text = row.achievementTier?.badgeLabel
                                        ?: if (row.currentStreak >= 3) "${row.currentStreak}d Streak" else "—",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (row.achievementTier != null) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (row.achievementTier != null) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .width(86.dp)
                                        .padding(horizontal = 4.dp)
                                )
                            }
                            if (idx < report.studentReports.lastIndex) {
                                HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.55f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterCellBadge(letter: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

@Composable
private fun RegisterLegendPill(letter: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

@Composable
private fun RegisterSummaryHeaderCell(label: String, color: Color, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(width)
    )
}
