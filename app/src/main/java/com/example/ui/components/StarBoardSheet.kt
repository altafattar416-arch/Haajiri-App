package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.Holiday
import com.example.data.rewards.RewardLeague
import com.example.data.rewards.RewardsGardenCalculator
import com.example.data.rewards.RewardsGardenStore
import com.example.data.rewards.StudentGardenProfile
import com.example.ui.StudentStarWallet
import com.example.ui.i18n.tr
import com.example.util.DateUtils
import com.example.util.ParentShareHelper

/**
 * Jannat Garden & Rewards Hub (upgraded Live Class Star Board):
 * Combines 5 proven viral motivation mechanics derived live from attendance & stars:
 * 1. Animated Class Garden & Student Tree Stages (ClassDojo / Finch)
 * 2. Whole-Class Weekly Mission Bar (Clash of Clans)
 * 3. Duolingo-style Leagues + Streak Freeze Shield + Flame Chain
 * 4. Daily Mystery Spin Wheel (Free Fire / Brawl Stars) stored safely in isolated prefs
 * 5. Comeback Bonus (+5 Stars) when returning after 2+ missed days
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarBoardSheet(
    wallets: List<StudentStarWallet>,
    classes: List<String>,
    instituteProfile: InstituteProfile,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    attendanceRecords: List<AttendanceRecord> = emptyList(),
    holidays: List<Holiday> = emptyList(),
    todayIso: String = DateUtils.todayIso()
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Garden & Spin, 1 = Leagues
    var selectedClass by remember { mutableStateOf("ALL") }
    var selectedLeague by remember { mutableStateOf<RewardLeague?>(null) }
    var showSpinDialog by remember { mutableStateOf(false) }
    var spinTargetStudentId by remember { mutableStateOf<String?>(null) }
    var bonusRefreshTick by remember { mutableIntStateOf(0) }

    // Hoisted localized labels for callbacks
    val closeDesc = tr("Close", "بند کریں")
    val whatsappDesc = tr("Message Parent WhatsApp", "والدین کو واٹس ایپ میسج")
    val spinDesc = tr("Daily Lucky Spin", "لکی اسپن")
    val rewardWonSuffix = tr("won", "کو ملا")

    val classFilteredWallets = remember(wallets, selectedClass) {
        if (selectedClass == "ALL") wallets
        else wallets.filter { it.student.className.equals(selectedClass, ignoreCase = true) }
    }

    val snapshot = remember(classFilteredWallets, attendanceRecords, holidays, todayIso, bonusRefreshTick) {
        RewardsGardenCalculator.computeSnapshot(
            context = context,
            wallets = classFilteredWallets,
            attendanceRecords = attendanceRecords,
            holidays = holidays,
            todayIso = todayIso
        )
    }

    val leagueFilteredProfiles = remember(snapshot.profiles, selectedLeague) {
        val filter = selectedLeague
        if (filter == null) snapshot.profiles else snapshot.profiles.filter { it.league == filter }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = CircleShape, color = Color(0xFFD1FAE5), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Park, contentDescription = null, tint = Color(0xFF047857))
                        }
                    }
                    Column {
                        Text(
                            text = tr("Jannat Garden & Rewards", "جنت باغ اور انعامات"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr("Daily Tree • Lucky Spin • Leagues • Shields", "پودا • لکی اسپن • لیگ • شیلڈ"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("star_board_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            // Class filter row
            if (classes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedClass == "ALL",
                        onClick = { selectedClass = "ALL" },
                        label = { Text(tr("All Classes", "تمام کلاسز"), maxLines = 1) }
                    )
                    classes.forEach { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text(cls, maxLines = 1) }
                        )
                    }
                }
            }

            // 2 clean tabs
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(tr("Garden & Spin", "باغ اور اسپن"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("star_board_tab_garden")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(tr("Leagues (${snapshot.profiles.size})", "لیگ (${snapshot.profiles.size})"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("star_board_tab_leagues")
                )
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Live Animated Class Garden
                    ClassGardenHeroCard(snapshot = snapshot)

                    // 2. Clash of Clans style Whole-Class Weekly Mission Bar
                    WeeklyMissionBarCard(snapshot = snapshot)

                    // 3. Free Fire / Brawl Stars style Daily Mystery Spin CTA
                    Button(
                        onClick = {
                            spinTargetStudentId = null
                            showSpinDialog = true
                        },
                        enabled = snapshot.profiles.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDB2777),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("open_daily_mystery_spin_btn")
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("Aaj ka Mystery Spin!", "آج کا لکی اسپن!"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // 4. Duolingo-style Top 3 Champions Podium
                    if (snapshot.profiles.isNotEmpty()) {
                        TopThreeLeaguePodium(topProfiles = snapshot.profiles.take(3))
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr("Add students and mark attendance to grow your Jannat Garden!", "پودے اگانے کے لیے طلباء شامل کریں اور حاضری لگائیں۔"),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    // 5. Recent Mystery Spin Winners Feed
                    if (snapshot.spinHistory.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFDF2F8),
                            border = BorderStroke(1.dp, Color(0xFFFBCFE8)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFDB2777), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = tr("Recent Lucky Winners", "حالیہ لکی فاتحین"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF9D174D)
                                    )
                                }
                                snapshot.spinHistory.take(4).forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${entry.studentName} • ${entry.rewardTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF831843),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "+${entry.bonusStars} ★",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFDB2777)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 2: Leagues Leaderboard with Tree Stages, Streaks, Shields & Comeback Bonus
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedLeague == null,
                        onClick = { selectedLeague = null },
                        label = { Text(tr("All Leagues", "تمام لیگ"), maxLines = 1) }
                    )
                    RewardLeague.entries.reversed().forEach { league ->
                        val count = snapshot.profiles.count { it.league == league }
                        FilterChip(
                            selected = selectedLeague == league,
                            onClick = { selectedLeague = league },
                            label = {
                                Text(
                                    "${league.labelEn.substringBefore(" ")} ($count)",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(leagueFilteredProfiles, key = { _, p -> p.wallet.student.id }) { index, prof ->
                        GardenStudentLeagueRow(
                            rank = index + 1,
                            profile = prof,
                            spinDesc = spinDesc,
                            whatsappDesc = whatsappDesc,
                            onSpinClick = {
                                spinTargetStudentId = prof.wallet.student.id
                                showSpinDialog = true
                            },
                            onWhatsAppClick = {
                                val bonusText = if (prof.bonusStars > 0) " (incl. +${prof.bonusStars} Mystery Bonus!)" else ""
                                val comebackText = if (prof.isComebackToday) "\nWelcome Back Bonus: +5 Stars!" else ""
                                val streakText = if (prof.streakDays > 0) " | ${prof.streakDays}-day streak" else ""
                                ParentShareHelper.openDirectWhatsAppOrShare(
                                    context = context,
                                    rawPhone = prof.wallet.student.parentContact,
                                    message = "Mubarak! \u2B50\n${prof.wallet.student.name} is in ${prof.league.labelEn} (Rank #${index + 1}) with ${prof.combinedStars} Stars$bonusText!\nTree Stage: ${prof.treeStage.labelEn}$streakText$comebackText\nAt ${instituteProfile.instituteName} — keep growing every day!",
                                    chooserTitle = "Share Garden Progress"
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSpinDialog && snapshot.profiles.isNotEmpty()) {
        DailyMysterySpinDialog(
            profiles = snapshot.profiles,
            initialStudentId = spinTargetStudentId,
            onRewardWon = { winner, reward ->
                RewardsGardenStore.recordSpinReward(
                    context = context,
                    studentId = winner.wallet.student.id,
                    studentName = winner.wallet.student.name,
                    dateIso = todayIso,
                    reward = reward
                )
                bonusRefreshTick++
                onShowMessage("${winner.wallet.student.name} $rewardWonSuffix: ${reward.titleEn} (+${reward.bonusStars}★)")
            },
            onDismiss = { showSpinDialog = false }
        )
    }
}

@Composable
private fun GardenStudentLeagueRow(
    rank: Int,
    profile: StudentGardenProfile,
    spinDesc: String,
    whatsappDesc: String,
    onSpinClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val rankColor = when (rank) {
        1 -> Color(0xFFD97706)
        2 -> Color(0xFF64748B)
        3 -> Color(0xFFB45309)
        else -> MaterialTheme.colorScheme.primary
    }
    val rankBg = when (rank) {
        1 -> Color(0xFFFEF3C7)
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFFFEDD5)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedCornerShape(15.dp),
        color = if (rank <= 3) rankBg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (rank <= 3) rankColor.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = rankBg, modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "#$rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = rankColor
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                StudentAvatar(
                    name = profile.wallet.student.name,
                    colorIndex = profile.wallet.student.avatarColorIndex,
                    size = 40.dp,
                    photoThumb = profile.wallet.student.photoThumb
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = profile.wallet.student.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Class ${profile.wallet.student.className} • ${profile.wallet.attendanceRate}% • ${profile.league.labelEn.substringBefore(" ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Combined Stars pill
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFEF3C7)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(15.dp))
                        Text(
                            text = "${profile.combinedStars}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF92400E)
                        )
                    }
                }
            }

            // Rich badges + 48.dp touch-target actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TreeStageChip(stage = profile.treeStage)
                    if (profile.streakDays > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFEDD5)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFEA580C), modifier = Modifier.size(12.dp))
                                Text("${profile.streakDays}d", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC2410C))
                            }
                        }
                    }
                    if (profile.shieldCount > 0 || profile.shieldSavedStreak) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFE0F2FE)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(12.dp))
                                Text(
                                    if (profile.shieldSavedStreak) "Saved!" else "${profile.shieldCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1)
                                )
                            }
                        }
                    }
                    if (profile.isComebackToday) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFECFDF5)) {
                            Text(
                                text = "Comeback +5",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (profile.bonusStars > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFCE7F3)) {
                            Text(
                                text = "+${profile.bonusStars} Spin",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBE185D),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSpinClick) {
                        Icon(
                            Icons.Rounded.CardGiftcard,
                            contentDescription = spinDesc,
                            tint = Color(0xFFDB2777),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onWhatsAppClick) {
                        Icon(
                            Icons.Rounded.Chat,
                            contentDescription = whatsappDesc,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
