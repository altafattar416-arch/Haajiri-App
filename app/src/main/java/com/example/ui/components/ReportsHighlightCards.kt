package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.ClassComparisonRow
import com.example.ui.StudentAchievement
import com.example.ui.StudentAttentionAlert
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedReason
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme

/**
 * Smart Low-Attendance / Consecutive Absent Alert card ("Needs Attention")
 * with 1-tap Parent Follow-Up Share button.
 */
@Composable
fun NeedsAttentionAlertCard(
    alerts: List<StudentAttentionAlert>,
    onOpenStudentDetail: (String) -> Unit,
    onNotifyParent: (StudentAttentionAlert) -> Unit,
    modifier: Modifier = Modifier,
    maxVisible: Int = 4,
    onPlayMissYouShow: ((List<StudentAttentionAlert>) -> Unit)? = null
) {
    if (alerts.isEmpty()) return
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.absent.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("needs_attention_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ext.absentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Needs attention alert",
                            tint = ext.absent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = tr("Needs Attention", "توجہ کے مستحق طلبہ"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr("3+ consecutive absences or below 75% rate", "مسلسل 3 غیر حاضریاں یا 75% سے کم حاضری"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onPlayMissYouShow != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFDBEAFE),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onPlayMissYouShow(alerts) }
                                .testTag("needs_attention_play_show_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = tr("Play Miss-You Show", "حوصلہ شو چلائیں"),
                                    tint = Color(0xFF1D4ED8),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr("Miss-You Show", "حوصلہ شو"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1D4ED8)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.absentContainer
                    ) {
                        Text(
                            text = "${alerts.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ext.onAbsentContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            alerts.take(maxVisible).forEachIndexed { idx, alert ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.absentContainer.copy(alpha = 0.28f))
                        .clickable { onOpenStudentDetail(alert.student.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("needs_attention_row_$idx"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudentAvatar(
                        name = alert.student.name,
                        colorIndex = alert.student.avatarColorIndex,
                        size = 38.dp,
                        photoThumb = alert.student.photoThumb
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.student.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = alert.localizedReason(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.absent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { onNotifyParent(alert) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("needs_attention_notify_$idx")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Notify parent",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Notify", "اطلاع دیں"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

/**
 * Top 3 Star Performers Podium Card (2nd Silver left, 1st Gold elevated center, 3rd Bronze right).
 */
@Composable
fun TopPerformersPodiumCard(
    achievements: List<StudentAchievement>,
    periodLabel: String,
    onCelebrateAchievement: (StudentAchievement) -> Unit,
    modifier: Modifier = Modifier,
    onPlayShow: ((List<StudentAchievement>) -> Unit)? = null
) {
    if (achievements.isEmpty()) return
    val top3 = achievements.take(3)
    val first = top3.getOrNull(0)
    val second = top3.getOrNull(1)
    val third = top3.getOrNull(2)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("reports_podium_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            contentDescription = "Top 3 Podium",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = tr("Top 3 Star Performers Podium", "ٹاپ 3 بہترین طلبہ کا پوڈیم"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "$periodLabel • ${tr("Tap any winner to celebrate", "مبارکباد دینے کے لیے ٹیپ کریں")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onPlayShow != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFF59E0B),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onPlayShow(top3) }
                            .testTag("podium_play_show_button")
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
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = tr("Play Show", "شو چلائیں"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (second != null) {
                    PodiumColumn(
                        rank = 2,
                        achievement = second,
                        pedestalHeight = 56.dp,
                        accentColor = Color(0xFF64748B),
                        pedestalGradient = listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1)),
                        onClick = { onCelebrateAchievement(second) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (first != null) {
                    PodiumColumn(
                        rank = 1,
                        achievement = first,
                        pedestalHeight = 76.dp,
                        accentColor = Color(0xFFD97706),
                        pedestalGradient = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B)),
                        onClick = { onCelebrateAchievement(first) },
                        modifier = Modifier.weight(1.15f)
                    )
                }

                if (third != null) {
                    PodiumColumn(
                        rank = 3,
                        achievement = third,
                        pedestalHeight = 44.dp,
                        accentColor = Color(0xFFB45309),
                        pedestalGradient = listOf(Color(0xFFFED7AA), Color(0xFFFB923C)),
                        onClick = { onCelebrateAchievement(third) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    rank: Int,
    achievement: StudentAchievement,
    pedestalHeight: Dp,
    accentColor: Color,
    pedestalGradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(top = 4.dp)
            .testTag("podium_rank_$rank"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            StudentAvatar(
                name = achievement.student.name,
                colorIndex = achievement.student.avatarColorIndex,
                size = if (rank == 1) 52.dp else 42.dp,
                photoThumb = achievement.student.photoThumb
            )
            Surface(
                shape = CircleShape,
                color = accentColor,
                modifier = Modifier.size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
            }
        }

        Text(
            text = achievement.student.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        if (achievement.currentStreak >= 2) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = tr("${achievement.currentStreak}d", "${achievement.currentStreak} دن"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD97706)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(Brush.verticalGradient(pedestalGradient)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${achievement.percentage}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (rank == 1) Color(0xFF78350F) else Color(0xFF1E293B)
                )
                Text(
                    text = tr("${achievement.presentDays}/${achievement.totalMarkedDays}d", "${achievement.presentDays}/${achievement.totalMarkedDays} دن"),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rank == 1) Color(0xFF78350F).copy(alpha = 0.85f) else Color(0xFF334155)
                )
            }
        }
    }
}

/**
 * Class-Wise Performance Comparison card showing ranked attendance progress bars per class.
 */
@Composable
fun ClassComparisonCard(
    comparisons: List<ClassComparisonRow>,
    periodLabel: String,
    selectedClassFilter: String?,
    onSelectClass: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (comparisons.size < 2) return
    val ext = HaajiriTheme.extendedColors

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("class_comparison_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Class comparison",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = tr("Class-Wise Comparison", "کلاس وار حاضری کا موازنہ"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${tr("Attendance ranking for", "حاضری درجہ بندی")} $periodLabel • ${tr("Tap to filter", "فلٹر کے لیے ٹیپ کریں")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            comparisons.forEachIndexed { idx, row ->
                val isSelected = selectedClassFilter == row.className
                val barColor = when {
                    row.totalMarked == 0 -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    row.attendanceRate >= 85 -> ext.present
                    row.attendanceRate >= 70 -> ext.late
                    else -> ext.absent
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .clickable {
                            onSelectClass(if (isSelected) null else row.className)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("class_comparison_row_$idx"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (idx == 0 && row.totalMarked > 0) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = row.className,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "(${row.studentCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (idx == 0 && row.totalMarked > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFFEF3C7)
                                ) {
                                    Text(
                                        text = tr("Top Class", "بہترین کلاس"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (row.totalMarked == 0) "—" else "${row.attendanceRate}%",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = barColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (row.totalMarked == 0) 0f else (row.attendanceRate / 100f).coerceIn(0f, 1f) },
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
