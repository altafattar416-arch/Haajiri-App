package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.InstituteProfile
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.Holiday
import com.example.data.rewards.RewardsGardenCalculator
import com.example.data.rewards.RewardsGardenStore
import com.example.data.rewards.StudentGardenProfile
import com.example.ui.StudentStarWallet
import com.example.ui.i18n.tr
import com.example.util.DateUtils
import com.example.util.ParentShareHelper

/**
 * Full-Screen "Shabash Stars & Leaderboard" Trophy Hall (replaces cramped bottom sheet):
 * Clean, calm, emotional Emerald & Antique Gold design that both kids and parents
 * instantly understand and feel proud to share on WhatsApp.
 */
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
    var selectedClass by remember { mutableStateOf("ALL") }
    var showSpinDialog by remember { mutableStateOf(false) }
    var spinTargetStudentId by remember { mutableStateOf<String?>(null) }
    var bonusRefreshTick by remember { mutableIntStateOf(0) }

    // Hoisted localized labels for callbacks
    val backDesc = tr("Back", "واپس")
    val whatsappDesc = tr("Send Mubarak on WhatsApp", "والدین کو واٹس ایپ مبارکباد")
    val giftDesc = tr("Give Lucky Gift", "لکی انعام دیں")
    val rewardWonSuffix = tr("ko mila", "کو ملا")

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

    fun sendProudParentMessage(rank: Int, prof: StudentGardenProfile) {
        val title = shabashHonorTitle(prof.combinedStars, prof.streakDays)
        val streakLine = if (prof.streakDays > 0) "\nLagatar Haajiri: ${prof.streakDays} din" else ""
        val comebackLine = if (prof.isComebackToday) "\nKhush-aamdeed! Wapas aane par +5 Bonus Sitare mile!" else ""
        ParentShareHelper.openDirectWhatsAppOrShare(
            context = context,
            rawPhone = prof.wallet.student.parentContact,
            message = "Assalamu Alaikum! MashaAllah \u2B50\n${prof.wallet.student.name} ${instituteProfile.instituteName} mein Rank #$rank par hain!\n\nTitle: $title\nKul Sitare: ${prof.combinedStars} Stars$streakLine$comebackLine\n\nAapke bacche ki mehnat par humein fakhr hai. Allah khoob tarakki de!",
            chooserTitle = "Maa-Baap ko Mubarak bhejein"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Spacious clean top bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("star_board_close_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = backDesc)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Shabash Stars", "شاباش ستارے"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("Bachon ki Mehnat, Samman aur Inam", "بچوں کی محنت، عزت اور انعام"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                spinTargetStudentId = null
                                showSpinDialog = true
                            },
                            enabled = snapshot.profiles.isNotEmpty(),
                            modifier = Modifier.testTag("star_board_topbar_gift_btn")
                        ) {
                            Icon(
                                Icons.Rounded.CardGiftcard,
                                contentDescription = giftDesc,
                                tint = ShabashPalette.GoldBright
                            )
                        }
                    }
                }

                // Class filter row
                if (classes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedClass == "ALL",
                            onClick = { selectedClass = "ALL" },
                            label = { Text(tr("Sabhi Classes", "تمام کلاسز"), maxLines = 1) }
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

                // Smooth full-screen scrollable leaderboard
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Regal Emerald & Gold Hero Card
                    item(key = "hero") {
                        ShabashHeroBanner(
                            snapshot = snapshot,
                            onOpenLuckySpin = {
                                spinTargetStudentId = null
                                showSpinDialog = true
                            }
                        )
                    }

                    // 2. Royal Top 3 Podium (or calm empty state)
                    if (snapshot.profiles.isNotEmpty()) {
                        item(key = "podium") {
                            RoyalChampionsPodium(
                                topProfiles = snapshot.profiles.take(3),
                                onPraiseTopParent = { top -> sendProudParentMessage(1, top) }
                            )
                        }
                    } else {
                        item(key = "empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ShabashPalette.EmeraldSoft,
                                border = BorderStroke(1.dp, ShabashPalette.EmeraldBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ShabashPalette.EmeraldMid, modifier = Modifier.size(36.dp))
                                    Text(
                                        text = tr(
                                            "Bacche jodein aur rozana haajiri lagayein — unke sitare yahaan chamkenge!",
                                            "طلباء شامل کریں اور روزانہ حاضری لگائیں — ان کے ستارے یہاں چمکیں گے!"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ShabashPalette.EmeraldDeep
                                    )
                                }
                            }
                        }
                    }

                    // 3. Recent Lucky Winners (compact & proud)
                    if (snapshot.spinHistory.isNotEmpty()) {
                        item(key = "recent_winners") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ShabashPalette.GoldSoft,
                                border = BorderStroke(1.dp, ShabashPalette.GoldBorder.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ShabashPalette.GoldBright, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = tr("Haal hi ke Lucky Vijeta", "حالیہ لکی فاتحین"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ShabashPalette.GoldDeep
                                        )
                                    }
                                    snapshot.spinHistory.take(3).forEach { entry ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${entry.studentName} — ${entry.rewardTitle}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color(0xFF78350F),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "+${entry.bonusStars} ★",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ShabashPalette.EmeraldMid
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Clean Section Heading
                    if (snapshot.profiles.isNotEmpty()) {
                        item(key = "ranking_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Sabhi Bacchon ki Ranking", "تمام بچوں کی رینکنگ"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${snapshot.profiles.size} " + tr("bacche", "طلباء"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 5. Spacious, calm, crystal-clear student ranking cards
                        itemsIndexed(snapshot.profiles, key = { _, p -> p.wallet.student.id }) { index, prof ->
                            CleanShabashStudentRow(
                                rank = index + 1,
                                profile = prof,
                                giftDesc = giftDesc,
                                whatsappDesc = whatsappDesc,
                                onGiftClick = {
                                    spinTargetStudentId = prof.wallet.student.id
                                    showSpinDialog = true
                                },
                                onWhatsAppClick = { sendProudParentMessage(index + 1, prof) }
                            )
                        }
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
                onShowMessage("Mubarak! ${winner.wallet.student.name} $rewardWonSuffix: ${reward.titleEn} (+${reward.bonusStars}★)")
            },
            onShareWinToParent = { winner, reward ->
                ParentShareHelper.openDirectWhatsAppOrShare(
                    context = context,
                    rawPhone = winner.wallet.student.parentContact,
                    message = "Assalamu Alaikum! Mubarak ho! \u2B50\nAaj ${instituteProfile.instituteName} mein ${winner.wallet.student.name} ne Lucky Inam jeeta hai:\n\n${reward.titleEn} (+${reward.bonusStars} Bonus Sitare!)\n\nBacche ki lagataar mehnat aur haajiri ke liye dil se shabashi!",
                    chooserTitle = "Maa-Baap ko Mubarak bhejein"
                )
            },
            onDismiss = { showSpinDialog = false }
        )
    }
}

@Composable
private fun CleanShabashStudentRow(
    rank: Int,
    profile: StudentGardenProfile,
    giftDesc: String,
    whatsappDesc: String,
    onGiftClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val (rankColor, rankBg, cardBorder) = when (rank) {
        1 -> Triple(ShabashPalette.GoldDeep, Color(0xFFFEF3C7), ShabashPalette.GoldBorder)
        2 -> Triple(ShabashPalette.SilverAccent, Color(0xFFE2E8F0), Color(0xFFCBD5E1))
        3 -> Triple(ShabashPalette.BronzeAccent, Color(0xFFFFEDD5), Color(0xFFFDBA74))
        else -> Triple(ShabashPalette.EmeraldDeep, ShabashPalette.EmeraldSoft, MaterialTheme.colorScheme.outlineVariant)
    }

    val honor = shabashHonorTitle(profile.combinedStars, profile.streakDays)
    val subtitleText = buildString {
        append("Class ${profile.wallet.student.className} • $honor")
        if (profile.streakDays > 0) append(" • ${profile.streakDays} din")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (rank == 1) ShabashPalette.GoldSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, cardBorder),
        tonalElevation = if (rank <= 3) 2.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = rankBg, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = rankColor
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                StudentAvatar(
                    name = profile.wallet.student.name,
                    colorIndex = profile.wallet.student.avatarColorIndex,
                    size = 44.dp,
                    photoThumb = profile.wallet.student.photoThumb
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profile.wallet.student.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, ShabashPalette.GoldBorder.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = ShabashPalette.GoldBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${profile.combinedStars}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ShabashPalette.GoldDeep
                        )
                    }
                }
            }

            // Simple bottom bar: attendance status hint + 2 clean 48.dp actions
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
                    if (profile.streakDays >= 3) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFEA580C),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = when {
                            profile.isComebackToday -> tr("Wapas aaye! +5 Bonus", "واپسی پر +5 بونس")
                            profile.isPresentToday -> tr("Aaj Haazir • ${profile.wallet.attendanceRate}%", "آج حاضر • ${profile.wallet.attendanceRate}%")
                            else -> tr("Haajiri: ${profile.wallet.attendanceRate}%", "حاضری: ${profile.wallet.attendanceRate}%")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (profile.isPresentToday || profile.isComebackToday) ShabashPalette.EmeraldMid else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (profile.isComebackToday) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onGiftClick) {
                        Icon(
                            Icons.Rounded.CardGiftcard,
                            contentDescription = giftDesc,
                            tint = ShabashPalette.GoldBright,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onWhatsAppClick) {
                        Icon(
                            Icons.Rounded.Chat,
                            contentDescription = whatsappDesc,
                            tint = ShabashPalette.WhatsAppGreen,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
