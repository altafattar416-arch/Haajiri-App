package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.rewards.DAILY_SPIN_REWARDS
import com.example.data.rewards.RewardsGardenSnapshot
import com.example.data.rewards.SpinRewardOption
import com.example.data.rewards.StudentGardenProfile
import com.example.ui.i18n.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

// Harmonious Islamic Emerald + Antique Gold palette (serene, prestigious, kid & parent friendly)
object ShabashPalette {
    val EmeraldDeep = Color(0xFF064E3B)
    val EmeraldMid = Color(0xFF047857)
    val EmeraldBright = Color(0xFF059669)
    val EmeraldSoft = Color(0xFFECFDF5)
    val EmeraldBorder = Color(0xFFA7F3D0)

    val GoldDeep = Color(0xFF92400E)
    val GoldMid = Color(0xFFB45309)
    val GoldBright = Color(0xFFD97706)
    val GoldGlow = Color(0xFFF59E0B)
    val GoldLight = Color(0xFFFDE68A)
    val GoldSoft = Color(0xFFFFFBEB)
    val GoldBorder = Color(0xFFFCD34D)

    val SilverAccent = Color(0xFF475569)
    val SilverSoft = Color(0xFFF1F5F9)
    val BronzeAccent = Color(0xFF9A3412)
    val BronzeSoft = Color(0xFFFFF7ED)
    val WhatsAppGreen = Color(0xFF059669)
}

/**
 * Simple, proud, parent-friendly honor title (no confusing gaming jargon).
 */
fun shabashHonorTitle(combinedStars: Int, streakDays: Int): String = when {
    combinedStars >= 150 || streakDays >= 20 -> "Jannat Star"
    combinedStars >= 80 || streakDays >= 12 -> "Golden Star"
    combinedStars >= 35 || streakDays >= 5 -> "Chamakta Sitara"
    else -> "Rising Star"
}

/**
 * Serene, regal Emerald & Gold hero banner showcasing today's class attendance,
 * simple weekly goal bar, and 1-tap Lucky Star button.
 */
@Composable
fun ShabashHeroBanner(
    snapshot: RewardsGardenSnapshot,
    onOpenLuckySpin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "shabash_hero_twinkle")
    val twinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "star_glow"
    )

    val target = snapshot.weeklyMissionTargetPercent.coerceAtLeast(1)
    val weeklyPct = snapshot.weeklyAttendancePercent
    val progress = (weeklyPct.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val goalReached = snapshot.missionCompleted

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ShabashPalette.EmeraldDeep,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Elegant Islamic crescent, arch lines, and gentle twinkling stars
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val w = size.width
                val h = size.height

                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF064E3B),
                            Color(0xFF065F46),
                            Color(0xFF047857)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )

                // Soft decorative arch curve
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.08f),
                    radius = h * 0.92f,
                    center = Offset(w * 0.92f, h * 0.10f)
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.12f),
                    radius = h * 0.60f,
                    center = Offset(w * 0.90f, h * 0.14f),
                    style = Stroke(width = 2f)
                )

                // Graceful golden crescent moon (top right)
                val moonCenter = Offset(w * 0.87f, h * 0.23f)
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.92f),
                    radius = 22f,
                    center = moonCenter
                )
                drawCircle(
                    color = Color(0xFF05664D),
                    radius = 19f,
                    center = Offset(moonCenter.x - 8f, moonCenter.y - 5f)
                )

                // Gentle twinkling stars
                val stars = listOf(
                    Triple(0.73f, 0.18f, 4.5f),
                    Triple(0.66f, 0.30f, 3.0f),
                    Triple(0.79f, 0.38f, 3.2f),
                    Triple(0.94f, 0.42f, 3.5f),
                    Triple(0.55f, 0.14f, 2.8f)
                )
                stars.forEachIndexed { idx, (fx, fy, r) ->
                    val alpha = if (idx % 2 == 0) twinkle else 1.25f - twinkle
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = alpha.coerceIn(0.25f, 0.95f)),
                        radius = r,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top heading
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFDE68A).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tr("Maktab Hall of Honour", "مکتب اعزاز ہال"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Aaj ke Chamakte Sitare", "آج کے چمکتے ستارے"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = tr(
                            "Rozana aane wale bacchon ka samman aur inam",
                            "روزانہ آنے والے بچوں کا اعزاز اور انعام"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5)
                    )
                }

                // 2 crystal-clear big numbers parents love
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroStatBox(
                        label = tr("Aaj Haazir", "آج حاضر"),
                        value = "${snapshot.todayPresentCount} / ${snapshot.totalStudents}",
                        icon = Icons.Rounded.EmojiEvents,
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatBox(
                        label = tr("Kul Sitare", "کل ستارے"),
                        value = "${snapshot.totalGardenStars} ★",
                        icon = Icons.Rounded.Star,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Clean simple weekly class goal bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (goalReached) {
                                tr("MashaAllah! Hafte ka goal poora hua", "ماشاءاللہ! ہفتے کا ہدف مکمل")
                            } else {
                                tr("Is hafte ka class goal ($target%)", "اس ہفتے کا کلاس ہدف ($target%)")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (goalReached) Color(0xFFFDE68A) else Color(0xFFD1FAE5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$weeklyPct%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFDE68A)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = Color(0xFFFBBF24),
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }

                // Prominent warm Gold Lucky Star button
                Button(
                    onClick = onOpenLuckySpin,
                    enabled = snapshot.profiles.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF59E0B),
                        contentColor = Color(0xFF451A03)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_daily_mystery_spin_btn")
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("Aaj ka Lucky Inam Chunein", "آج کا لکی انعام چنیں"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(22.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD1FAE5),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Proud Royal Top-3 Champions Podium with big clear avatars, streak in plain Hinglish,
 * and 1-tap WhatsApp praise button for parents of the #1 star.
 */
@Composable
fun RoyalChampionsPodium(
    topProfiles: List<StudentGardenProfile>,
    onPraiseTopParent: (StudentGardenProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    if (topProfiles.isEmpty()) return
    val first = topProfiles.getOrNull(0)
    val second = topProfiles.getOrNull(1)
    val third = topProfiles.getOrNull(2)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ShabashPalette.GoldBorder.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ShabashPalette.GoldBright, modifier = Modifier.size(22.dp))
                    Text(
                        text = tr("Class ke Top 3 Sitare", "کلاس کے ٹاپ ۳ ستارے"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (second != null) {
                    RoyalPodiumSlot(
                        profile = second,
                        rank = 2,
                        pedestalHeight = 68,
                        accent = ShabashPalette.SilverAccent,
                        bg = ShabashPalette.SilverSoft,
                        borderColor = Color(0xFFCBD5E1),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (first != null) {
                    RoyalPodiumSlot(
                        profile = first,
                        rank = 1,
                        pedestalHeight = 96,
                        accent = ShabashPalette.GoldBright,
                        bg = ShabashPalette.GoldSoft,
                        borderColor = ShabashPalette.GoldBorder,
                        modifier = Modifier.weight(1.18f)
                    )
                }
                if (third != null) {
                    RoyalPodiumSlot(
                        profile = third,
                        rank = 3,
                        pedestalHeight = 56,
                        accent = ShabashPalette.BronzeAccent,
                        bg = ShabashPalette.BronzeSoft,
                        borderColor = Color(0xFFFDBA74),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (first != null) {
                OutlinedButton(
                    onClick = { onPraiseTopParent(first) },
                    border = BorderStroke(1.dp, ShabashPalette.WhatsAppGreen.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("praise_top_champion_whatsapp_btn")
                ) {
                    Icon(
                        Icons.Rounded.Chat,
                        contentDescription = null,
                        tint = ShabashPalette.WhatsAppGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            "${first.wallet.student.name.substringBefore(" ")} ke Maa-Baap ko Mubarak bhejein",
                            "والدین کو مبارکباد بھیجیں"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = ShabashPalette.WhatsAppGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RoyalPodiumSlot(
    profile: StudentGardenProfile,
    rank: Int,
    pedestalHeight: Int,
    accent: Color,
    bg: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (rank == 1) {
            Icon(
                Icons.Rounded.WorkspacePremium,
                contentDescription = "First place crown",
                tint = ShabashPalette.GoldGlow,
                modifier = Modifier.size(26.dp)
            )
        }
        StudentAvatar(
            name = profile.wallet.student.name,
            colorIndex = profile.wallet.student.avatarColorIndex,
            size = if (rank == 1) 56.dp else 44.dp,
            photoThumb = profile.wallet.student.photoThumb
        )
        Text(
            text = profile.wallet.student.name.substringBefore(" "),
            style = if (rank == 1) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (profile.streakDays > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFEA580C), modifier = Modifier.size(13.dp))
                Text(
                    text = "${profile.streakDays} din",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFC2410C),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
            color = bg,
            border = BorderStroke(1.5.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "#$rank",
                    fontWeight = FontWeight.Black,
                    fontSize = if (rank == 1) 22.sp else 17.sp,
                    color = accent
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                    Text(
                        text = "${profile.combinedStars}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
            }
        }
    }
}

/**
 * Regal Emerald & Gold Lucky Star Spinner with proud congratulatory card and
 * 1-tap WhatsApp parent share right after winning!
 */
@Composable
fun DailyMysterySpinDialog(
    profiles: List<StudentGardenProfile>,
    initialStudentId: String? = null,
    onRewardWon: (StudentGardenProfile, SpinRewardOption) -> Unit,
    onShareWinToParent: (StudentGardenProfile, SpinRewardOption) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var wonReward by remember { mutableStateOf<SpinRewardOption?>(null) }

    val eligible = remember(profiles) {
        val presentNotSpun = profiles.filter { it.isPresentToday && !it.spunToday }
        val presentAny = profiles.filter { it.isPresentToday }
        when {
            presentNotSpun.isNotEmpty() -> presentNotSpun
            presentAny.isNotEmpty() -> presentAny
            else -> profiles
        }
    }

    var selectedId by remember(initialStudentId, eligible) {
        mutableStateOf(
            initialStudentId?.takeIf { id -> profiles.any { it.wallet.student.id == id } }
                ?: eligible.firstOrNull()?.wallet?.student?.id
                ?: profiles.firstOrNull()?.wallet?.student?.id
        )
    }

    val selectedProfile = remember(selectedId, profiles) {
        profiles.firstOrNull { it.wallet.student.id == selectedId }
    }

    var spinSeed by remember { mutableIntStateOf(0) }

    // Harmonious alternating Emerald & Antique Gold wheel palette
    val wheelColors = remember {
        listOf(
            Color(0xFF047857),
            Color(0xFFD97706),
            Color(0xFF059669),
            Color(0xFFB45309),
            Color(0xFF065F46),
            Color(0xFFF59E0B),
            Color(0xFF0D9488),
            Color(0xFF92400E)
        )
    }

    fun triggerSpin() {
        val winner = selectedProfile ?: return
        if (isSpinning) return
        isSpinning = true
        wonReward = null
        val targetIndex = Random.nextInt(DAILY_SPIN_REWARDS.size)
        val reward = DAILY_SPIN_REWARDS[targetIndex]
        val sliceAngle = 360f / DAILY_SPIN_REWARDS.size
        val sliceCenterFromRight = targetIndex * sliceAngle + sliceAngle / 2f
        val desiredRotation = ((270f - sliceCenterFromRight) % 360f + 360f) % 360f
        val baseTurns = ((rotation.value / 360f).toInt() + 5) * 360f
        val finalAngle = baseTurns + desiredRotation

        QaidaFastChime.play(spinSeed++)
        scope.launch {
            rotation.animateTo(
                targetValue = finalAngle,
                animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing)
            )
            wonReward = reward
            isSpinning = false
            QaidaFastChime.play(if (reward.isJackpot) 5 else 4)
            onRewardWon(winner, reward)
        }
    }

    Dialog(
        onDismissRequest = { if (!isSpinning) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = ShabashPalette.GoldSoft, modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = ShabashPalette.GoldBright)
                            }
                        }
                        Column {
                            Text(
                                text = tr("Aaj ka Lucky Inam", "آج کا لکی انعام"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = tr("Bachon ka haunsla badhayein", "بچوں کا حوصلہ بڑھائیں"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, enabled = !isSpinning) {
                        Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                    }
                }

                // Pick student or Random Present Hero
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Baccha chunein", "بچہ چنیں"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = {
                            if (eligible.isNotEmpty()) {
                                selectedId = eligible.random().wallet.student.id
                                wonReward = null
                            }
                        },
                        enabled = !isSpinning && eligible.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("spin_random_student_btn")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Random Chunein", "قرعہ اندازی"), maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    profiles.forEach { prof ->
                        FilterChip(
                            selected = prof.wallet.student.id == selectedId,
                            onClick = {
                                if (!isSpinning) {
                                    selectedId = prof.wallet.student.id
                                    wonReward = null
                                }
                            },
                            label = {
                                Text(
                                    text = buildString {
                                        append(prof.wallet.student.name.substringBefore(" "))
                                        if (prof.spunToday) append(" ✓")
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                // Regal Emerald & Gold Wheel
                Box(
                    modifier = Modifier.size(228.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val diameter = size.minDimension - 18f
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val sliceAngle = 360f / DAILY_SPIN_REWARDS.size

                        // Outer Antique Gold rim
                        drawCircle(
                            color = ShabashPalette.GoldGlow,
                            radius = diameter / 2f + 8f,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFFFEF3C7),
                            radius = diameter / 2f + 3f,
                            center = center
                        )

                        rotate(degrees = rotation.value, pivot = center) {
                            DAILY_SPIN_REWARDS.forEachIndexed { i, opt ->
                                drawArc(
                                    color = wheelColors[i % wheelColors.size],
                                    startAngle = i * sliceAngle,
                                    sweepAngle = sliceAngle,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter)
                                )
                                val rad = ((i * sliceAngle + sliceAngle / 2f) * PI / 180.0)
                                val dotX = center.x + (diameter * 0.34f) * cos(rad).toFloat()
                                val dotY = center.y + (diameter * 0.34f) * sin(rad).toFloat()
                                drawCircle(
                                    color = if (opt.isJackpot) Color(0xFFFEF08A) else Color.White.copy(alpha = 0.9f),
                                    radius = if (opt.isJackpot) 10f else 6f,
                                    center = Offset(dotX, dotY)
                                )
                            }
                        }

                        // Golden center hub
                        drawCircle(color = Color.White, radius = 27f, center = center)
                        drawCircle(color = ShabashPalette.EmeraldDeep, radius = 21f, center = center)

                        // Pointer triangle
                        val pointer = Path().apply {
                            moveTo(center.x - 14f, topLeft.y - 7f)
                            lineTo(center.x + 14f, topLeft.y - 7f)
                            lineTo(center.x, topLeft.y + 22f)
                            close()
                        }
                        drawPath(pointer, color = Color(0xFF78350F))
                    }
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Proud Winner Celebration Card with instant Parent WhatsApp share!
                val reward = wonReward
                if (reward != null && selectedProfile != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ShabashPalette.GoldSoft,
                        border = BorderStroke(1.5.dp, ShabashPalette.GoldGlow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudentAvatar(
                                name = selectedProfile.wallet.student.name,
                                colorIndex = selectedProfile.wallet.student.avatarColorIndex,
                                size = 48.dp,
                                photoThumb = selectedProfile.wallet.student.photoThumb
                            )
                            Text(
                                text = "Mubarak ${selectedProfile.wallet.student.name}!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ShabashPalette.GoldDeep,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${reward.titleEn}  (+${reward.bonusStars} ★)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = ShabashPalette.EmeraldMid,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = reward.subtitleEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onShareWinToParent(selectedProfile, reward) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShabashPalette.WhatsAppGreen,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("share_spin_win_whatsapp_btn")
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = tr("Maa-Baap ko Mubarak bhejein", "والدین کو مبارکباد بھیجیں"),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { triggerSpin() },
                    enabled = !isSpinning && selectedProfile != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShabashPalette.EmeraldMid,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("spin_wheel_go_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isSpinning -> tr("Ghoom raha hai...", "گھوم رہا ہے...")
                            wonReward != null -> tr("Dobara Ghumayein", "دوبارہ گھمائیں")
                            else -> tr("Lucky Wheel Ghumayein", "لکی وہیل گھمائیں")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = tr("Inam: Golden Crown • +10 Jackpot Stars • Ustad ka Tohfa • Aaj ki Dua • Front Seat Pass", "انعامات: سنہرا تاج • ستارے • دعا • تحفہ"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
