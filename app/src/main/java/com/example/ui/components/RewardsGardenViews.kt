package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.rewards.DAILY_SPIN_REWARDS
import com.example.data.rewards.RewardLeague
import com.example.data.rewards.RewardsGardenSnapshot
import com.example.data.rewards.SpinRewardOption
import com.example.data.rewards.StudentGardenProfile
import com.example.data.rewards.TreeStage
import com.example.ui.i18n.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

fun treeStageColor(stage: TreeStage): Color = when (stage) {
    TreeStage.SEED -> Color(0xFF92400E)
    TreeStage.SPROUT -> Color(0xFF65A30D)
    TreeStage.BUD -> Color(0xFF16A34A)
    TreeStage.FLOWER -> Color(0xFFDB2777)
    TreeStage.LUSH_TREE -> Color(0xFF047857)
    TreeStage.GOLDEN_TREE -> Color(0xFFD97706)
}

fun treeStageBg(stage: TreeStage): Color = when (stage) {
    TreeStage.SEED -> Color(0xFFFEF3C7)
    TreeStage.SPROUT -> Color(0xFFECFCCB)
    TreeStage.BUD -> Color(0xFFDCFCE7)
    TreeStage.FLOWER -> Color(0xFFFCE7F3)
    TreeStage.LUSH_TREE -> Color(0xFFD1FAE5)
    TreeStage.GOLDEN_TREE -> Color(0xFFFEF3C7)
}

fun treeStageIcon(stage: TreeStage): ImageVector = when (stage) {
    TreeStage.SEED -> Icons.Rounded.Spa
    TreeStage.SPROUT -> Icons.Rounded.Eco
    TreeStage.BUD -> Icons.Rounded.LocalFlorist
    TreeStage.FLOWER -> Icons.Rounded.LocalFlorist
    TreeStage.LUSH_TREE -> Icons.Rounded.Park
    TreeStage.GOLDEN_TREE -> Icons.Rounded.WorkspacePremium
}

fun leagueAccent(league: RewardLeague): Color = when (league) {
    RewardLeague.BRONZE -> Color(0xFFB45309)
    RewardLeague.SILVER -> Color(0xFF475569)
    RewardLeague.GOLD -> Color(0xFFD97706)
    RewardLeague.DIAMOND -> Color(0xFF0284C7)
}

fun leagueContainer(league: RewardLeague): Color = when (league) {
    RewardLeague.BRONZE -> Color(0xFFFFEDD5)
    RewardLeague.SILVER -> Color(0xFFE2E8F0)
    RewardLeague.GOLD -> Color(0xFFFEF3C7)
    RewardLeague.DIAMOND -> Color(0xFFE0F2FE)
}

/**
 * Animated ClassDojo / Finch-style Jannat Garden hero banner whose lushness grows live
 * from class attendance percentage and total stars earned.
 */
@Composable
fun ClassGardenHeroCard(
    snapshot: RewardsGardenSnapshot,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "jannat_garden_anim")
    val breeze by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breeze"
    )
    val cloudShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "clouds"
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "twinkle"
    )

    val health = snapshot.gardenHealthScore.coerceIn(0, 100)
    val gardenMoodTitle = when {
        health >= 85 -> tr("Blooming Jannat Garden!", "لہلہاتا جنت باغ!")
        health >= 65 -> tr("Growing Happily!", "تیزی سے بڑھ رہا ہے!")
        health >= 40 -> tr("Keep Watering Daily!", "روزانہ حاضری سے بڑھائیں!")
        else -> tr("Plant Today's Seeds!", "آج کے پودے لگائیں!")
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Warm luminous morning sky
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = if (health >= 70) {
                            listOf(Color(0xFF0EA5E9), Color(0xFF7DD3FC), Color(0xFFD9F99D))
                        } else {
                            listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFFECFCCB))
                        }
                    )
                )

                // Radiant sun with gentle breathing glow
                val sunCenter = Offset(w * 0.84f, h * 0.24f)
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.35f + twinkle * 0.2f),
                    radius = h * 0.23f,
                    center = sunCenter
                )
                drawCircle(
                    color = Color(0xFFFBBF24),
                    radius = h * 0.115f,
                    center = sunCenter
                )

                // Drifting clouds
                val cloud1X = ((w * 0.18f + cloudShift * w * 1.15f) % (w + 140f)) - 70f
                val cloud2X = ((w * 0.56f + cloudShift * w * 0.85f) % (w + 140f)) - 70f
                drawCloud(Offset(cloud1X, h * 0.22f), 26f)
                drawCloud(Offset(cloud2X, h * 0.32f), 20f)

                // Back hill
                val backHill = Path().apply {
                    moveTo(0f, h * 0.70f)
                    quadraticTo(w * 0.28f, h * 0.48f, w * 0.58f, h * 0.67f)
                    quadraticTo(w * 0.82f, h * 0.52f, w, h * 0.66f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(backHill, color = Color(0xFF34D399))

                // Front hill
                val frontHill = Path().apply {
                    moveTo(0f, h * 0.76f)
                    quadraticTo(w * 0.35f, h * 0.60f, w * 0.72f, h * 0.74f)
                    quadraticTo(w * 0.90f, h * 0.68f, w, h * 0.75f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(frontHill, color = Color(0xFF059669))

                // Live Trees scaling with attendance health
                val treeCount = when {
                    health >= 85 -> 5
                    health >= 65 -> 4
                    health >= 40 -> 3
                    health >= 15 -> 2
                    else -> 1
                }
                val treePositions = listOf(0.11f, 0.28f, 0.50f, 0.72f, 0.89f)
                for (i in 0 until treeCount) {
                    val tx = w * treePositions[i]
                    val baseY = h * if (i % 2 == 0) 0.74f else 0.79f
                    val isGolden = health >= 85 && i == 2
                    val sway = breeze * (if (i % 2 == 0) 4.5f else -3.5f)
                    drawGardenTree(
                        base = Offset(tx, baseY),
                        scale = if (isGolden) 1.18f else 0.85f + (i % 2) * 0.14f,
                        swayX = sway,
                        isGolden = isGolden
                    )
                }

                // Blooming flowers along foreground proportional to today's attendance
                val flowerCount = ((health / 100f) * 9f).toInt().coerceIn(2, 9)
                val flowerColors = listOf(
                    Color(0xFFF472B6),
                    Color(0xFFFBBF24),
                    Color(0xFFFB7185),
                    Color(0xFFFFFFFF),
                    Color(0xFFA78BFA)
                )
                for (i in 0 until flowerCount) {
                    val fx = w * (0.07f + i * 0.108f)
                    val fy = h * (0.85f + (i % 3) * 0.032f)
                    drawGardenFlower(
                        stemBottom = Offset(fx, h * 0.99f),
                        head = Offset(fx + breeze * 3f, fy),
                        petalColor = flowerColors[i % flowerColors.size]
                    )
                }

                // Golden sparkles when garden thrives
                if (health >= 70) {
                    val sparklePts = listOf(
                        Offset(w * 0.20f, h * 0.44f),
                        Offset(w * 0.50f, h * 0.34f),
                        Offset(w * 0.66f, h * 0.46f),
                        Offset(w * 0.39f, h * 0.50f)
                    )
                    sparklePts.forEachIndexed { idx, pt ->
                        val alpha = if (idx % 2 == 0) twinkle else 1.2f - twinkle
                        drawCircle(
                            color = Color(0xFFFEF08A).copy(alpha = alpha.coerceIn(0.25f, 1f)),
                            radius = if (idx == 1) 6f else 4.2f,
                            center = pt
                        )
                    }
                }
            }

            // Glassy overlay badges with clear contrast
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF064E3B).copy(alpha = 0.78f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = gardenMoodTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr(
                                    "${snapshot.todayPresentCount}/${snapshot.totalStudents} present today • $health% bloom",
                                    "آج ${snapshot.todayPresentCount}/${snapshot.totalStudents} حاضر • $health%"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEF3C7).copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
                            Text(
                                text = "${snapshot.totalGardenStars}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF92400E)
                            )
                        }
                    }
                }

                // Bottom quick stats pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GardenStatPill(
                        icon = Icons.Rounded.Shield,
                        tint = Color(0xFF0284C7),
                        text = "${snapshot.activeShieldsCount} " + tr("Shields", "شیلڈ")
                    )
                    if (snapshot.comebackCountToday > 0) {
                        GardenStatPill(
                            icon = Icons.Rounded.AutoAwesome,
                            tint = Color(0xFFD97706),
                            text = "${snapshot.comebackCountToday} " + tr("Comeback!", "واپسی!")
                        )
                    }
                    GardenStatPill(
                        icon = Icons.Rounded.CardGiftcard,
                        tint = Color(0xFFDB2777),
                        text = "${snapshot.weekSpinsCount} " + tr("Spins", "اسپن")
                    )
                }
            }
        }
    }
}

@Composable
private fun GardenStatPill(icon: ImageVector, tint: Color, text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.92f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                maxLines = 1
            )
        }
    }
}

private fun DrawScope.drawCloud(center: Offset, r: Float) {
    val c = Color.White.copy(alpha = 0.85f)
    drawCircle(c, radius = r, center = center)
    drawCircle(c, radius = r * 0.78f, center = Offset(center.x - r * 0.85f, center.y + r * 0.18f))
    drawCircle(c, radius = r * 0.72f, center = Offset(center.x + r * 0.9f, center.y + r * 0.22f))
}

private fun DrawScope.drawGardenTree(base: Offset, scale: Float, swayX: Float, isGolden: Boolean) {
    val trunkH = 34f * scale
    drawLine(
        color = Color(0xFF78350F),
        start = base,
        end = Offset(base.x + swayX * 0.4f, base.y - trunkH),
        strokeWidth = 9f * scale,
        cap = StrokeCap.Round
    )
    val crown = Offset(base.x + swayX, base.y - trunkH - 12f * scale)
    val mainLeaf = if (isGolden) Color(0xFFF59E0B) else Color(0xFF15803D)
    val hiLeaf = if (isGolden) Color(0xFFFDE68A) else Color(0xFF22C55E)
    drawCircle(mainLeaf, radius = 23f * scale, center = crown)
    drawCircle(mainLeaf, radius = 16f * scale, center = Offset(crown.x - 16f * scale, crown.y + 8f * scale))
    drawCircle(mainLeaf, radius = 16f * scale, center = Offset(crown.x + 16f * scale, crown.y + 8f * scale))
    drawCircle(hiLeaf, radius = 12f * scale, center = Offset(crown.x - 5f * scale, crown.y - 7f * scale))
    if (isGolden) {
        drawCircle(Color(0xFFFEF08A), radius = 4f * scale, center = Offset(crown.x + 9f * scale, crown.y - 4f * scale))
        drawCircle(Color(0xFFFEF08A), radius = 3.5f * scale, center = Offset(crown.x - 10f * scale, crown.y + 6f * scale))
    }
}

private fun DrawScope.drawGardenFlower(stemBottom: Offset, head: Offset, petalColor: Color) {
    drawLine(color = Color(0xFF065F46), start = stemBottom, end = head, strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawCircle(petalColor, radius = 5.5f, center = Offset(head.x - 4.5f, head.y))
    drawCircle(petalColor, radius = 5.5f, center = Offset(head.x + 4.5f, head.y))
    drawCircle(petalColor, radius = 5.5f, center = Offset(head.x, head.y - 4.5f))
    drawCircle(petalColor, radius = 5.5f, center = Offset(head.x, head.y + 4.5f))
    drawCircle(Color(0xFFFACC15), radius = 3.6f, center = head)
}

/**
 * Clash of Clans-style whole-class weekly attendance mission bar.
 */
@Composable
fun WeeklyMissionBarCard(
    snapshot: RewardsGardenSnapshot,
    modifier: Modifier = Modifier
) {
    val target = snapshot.weeklyMissionTargetPercent.coerceAtLeast(1)
    val pct = snapshot.weeklyAttendancePercent
    val progress = (pct.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val done = snapshot.missionCompleted

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (done) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (done) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Surface(
                        shape = CircleShape,
                        color = if (done) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (done) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (done) {
                                tr("Weekly Mission Completed!", "ہفتہ وار مشن مکمل!")
                            } else {
                                tr("Class Weekly Mission: $target%", "کلاس ہفتہ وار مشن: $target%")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (done) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (done) {
                                tr("Whole class unlocked Jannat Bonus celebration!", "پوری کلاس نے جنت جشن جیت لیا!")
                            } else {
                                tr(
                                    "Reach $target% together for bonus class spin",
                                    "مل کر $target% تک پہنچیں"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (done) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (done) Color(0xFFD97706) else Color(0xFF10B981),
                trackColor = if (done) Color(0xFFFDE68A) else MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

/**
 * Compact crisp Tree Stage indicator pill.
 */
@Composable
fun TreeStageChip(stage: TreeStage) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = treeStageBg(stage)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                treeStageIcon(stage),
                contentDescription = stage.labelEn,
                tint = treeStageColor(stage),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = stage.shortBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = treeStageColor(stage),
                maxLines = 1
            )
        }
    }
}

/**
 * Duolingo-style Top 3 League Podium.
 */
@Composable
fun TopThreeLeaguePodium(
    topProfiles: List<StudentGardenProfile>,
    modifier: Modifier = Modifier
) {
    if (topProfiles.isEmpty()) return
    val first = topProfiles.getOrNull(0)
    val second = topProfiles.getOrNull(1)
    val third = topProfiles.getOrNull(2)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = tr("Top Champions Podium", "ٹاپ چیمپئنز پوڈیم"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (second != null) {
                    PodiumColumn(
                        profile = second,
                        rank = 2,
                        barHeight = 62,
                        accent = Color(0xFF64748B),
                        bg = Color(0xFFE2E8F0),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (first != null) {
                    PodiumColumn(
                        profile = first,
                        rank = 1,
                        barHeight = 84,
                        accent = Color(0xFFD97706),
                        bg = Color(0xFFFEF3C7),
                        modifier = Modifier.weight(1.12f)
                    )
                }
                if (third != null) {
                    PodiumColumn(
                        profile = third,
                        rank = 3,
                        barHeight = 50,
                        accent = Color(0xFFB45309),
                        bg = Color(0xFFFFEDD5),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    profile: StudentGardenProfile,
    rank: Int,
    barHeight: Int,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StudentAvatar(
            name = profile.wallet.student.name,
            colorIndex = profile.wallet.student.avatarColorIndex,
            size = if (rank == 1) 46.dp else 38.dp,
            photoThumb = profile.wallet.student.photoThumb
        )
        Text(
            text = profile.wallet.student.name.substringBefore(" "),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (profile.streakDays > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFEA580C), modifier = Modifier.size(12.dp))
                Text(
                    "${profile.streakDays}d",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEA580C),
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
            color = bg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(4.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("#$rank", fontWeight = FontWeight.ExtraBold, fontSize = if (rank == 1) 18.sp else 15.sp, color = accent)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                    Text("${profile.combinedStars}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
                }
            }
        }
    }
}

/**
 * Interactive Free Fire / Brawl Stars-style Daily Lucky Spin Wheel & Mystery Reward dialog.
 */
@Composable
fun DailyMysterySpinDialog(
    profiles: List<StudentGardenProfile>,
    initialStudentId: String? = null,
    onRewardWon: (StudentGardenProfile, SpinRewardOption) -> Unit,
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

    var spinCountSeed by remember { mutableIntStateOf(0) }

    val wheelColors = remember {
        listOf(
            Color(0xFF10B981),
            Color(0xFFF59E0B),
            Color(0xFF0EA5E9),
            Color(0xFFEC4899),
            Color(0xFF8B5CF6),
            Color(0xFFEF4444),
            Color(0xFFD97706),
            Color(0xFF14B8A6)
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
        // Pointer is at top (-90°). Center of slice `i` starts at i * sliceAngle + sliceAngle / 2.
        val sliceCenterFromRight = targetIndex * sliceAngle + sliceAngle / 2f
        val desiredRotation = ((270f - sliceCenterFromRight) % 360f + 360f) % 360f
        val baseTurns = ((rotation.value / 360f).toInt() + 5) * 360f
        val finalAngle = baseTurns + desiredRotation

        QaidaFastChime.play(spinCountSeed++)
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
            shape = RoundedCornerShape(24.dp),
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
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = CircleShape, color = Color(0xFFFCE7F3), modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = Color(0xFFDB2777))
                            }
                        }
                        Column {
                            Text(
                                text = tr("Daily Mystery Spin!", "آج کا لکی اسپن!"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = tr("Reward today's present hero", "آج کے حاضر بچے کو انعام دیں"),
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
                        text = tr("Select Student", "بچہ چنیں"),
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
                        modifier = Modifier.testTag("spin_random_student_btn")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Random Pick", "قرعہ اندازی"), maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    profiles.forEach { prof ->
                        val isSelected = prof.wallet.student.id == selectedId
                        FilterChip(
                            selected = isSelected,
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

                // Animated Prize Wheel
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val diameter = size.minDimension - 16f
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val sliceAngle = 360f / DAILY_SPIN_REWARDS.size

                        // Outer golden rim
                        drawCircle(
                            color = Color(0xFFF59E0B),
                            radius = diameter / 2f + 7f,
                            center = center
                        )

                        rotate(degrees = rotation.value, pivot = center) {
                            DAILY_SPIN_REWARDS.forEachIndexed { i, _ ->
                                drawArc(
                                    color = wheelColors[i % wheelColors.size],
                                    startAngle = i * sliceAngle,
                                    sweepAngle = sliceAngle,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter)
                                )
                                drawArc(
                                    color = Color.White,
                                    startAngle = i * sliceAngle,
                                    sweepAngle = sliceAngle,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter),
                                    alpha = 0.0f
                                )
                                // Radial marker dot per slice
                                val rad = ((i * sliceAngle + sliceAngle / 2f) * PI / 180.0)
                                val dotX = center.x + (diameter * 0.34f) * cos(rad).toFloat()
                                val dotY = center.y + (diameter * 0.34f) * sin(rad).toFloat()
                                drawCircle(
                                    color = if (DAILY_SPIN_REWARDS[i].isJackpot) Color(0xFFFEF08A) else Color.White,
                                    radius = if (DAILY_SPIN_REWARDS[i].isJackpot) 9f else 6f,
                                    center = Offset(dotX, dotY)
                                )
                            }
                        }

                        // Center hub
                        drawCircle(color = Color.White, radius = 26f, center = center)
                        drawCircle(color = Color(0xFFD97706), radius = 19f, center = center)

                        // Top pointer triangle
                        val pointer = Path().apply {
                            moveTo(center.x - 14f, topLeft.y - 6f)
                            lineTo(center.x + 14f, topLeft.y - 6f)
                            lineTo(center.x, topLeft.y + 22f)
                            close()
                        }
                        drawPath(pointer, color = Color(0xFF0F172A))
                    }
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Reward Reveal Banner
                val reward = wonReward
                if (reward != null && selectedProfile != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (reward.isJackpot) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                        border = BorderStroke(1.5.dp, if (reward.isJackpot) Color(0xFFF59E0B) else Color(0xFF10B981)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tr("Mubarak ${selectedProfile.wallet.student.name}!", "مبارک ہو!"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (reward.isJackpot) Color(0xFF92400E) else Color(0xFF065F46),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${reward.titleEn}  (+${reward.bonusStars} ★)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = if (reward.isJackpot) Color(0xFFD97706) else Color(0xFF059669),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = reward.subtitleEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Button(
                    onClick = { triggerSpin() },
                    enabled = !isSpinning && selectedProfile != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDB2777),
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
                            isSpinning -> tr("Spinning...", "گھوم رہا ہے...")
                            wonReward != null -> tr("Spin Again!", "دوبارہ گھمائیں!")
                            else -> tr("SPIN NOW!", "ابھی گھمائیں!")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Quick preview legend of possible prizes
                Text(
                    text = tr("Prizes: +3 • +5 • +10 Jackpot • Golden Crown • Front Seat • Dua • Ustad Gift", "انعامات: ستارے • سنہرا تاج • دعا • تحفہ"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
