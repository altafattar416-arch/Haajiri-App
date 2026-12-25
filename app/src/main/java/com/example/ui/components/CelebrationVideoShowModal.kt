package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.InstituteProfile
import com.example.ui.i18n.tr
import com.example.util.CelebrationVideoExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ReelParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val size: Float,
    val swayAmp: Float,
    val color: Color,
    val phase: Float
)

/**
 * Full-screen responsive cartoon-style animated celebration & encouragement video show theater.
 * - Fits cleanly above Android navigation bar on EVERY phone size (decorFitsSystemWindows = true + adaptive scaling).
 * - Export includes REAL AAC musical soundtrack so WhatsApp shares ALWAYS have joyful sound!
 * - Multi-student shows offer BOTH "Share This (1)" AND "Share ALL (X) Video" (with Intro + Finale Collage!).
 * - All text inside the animated video stage stays pure cheerful English (LTR); Ustad controls obey Urdu/English.
 */
@Composable
fun CelebrationVideoShowModal(
    items: List<CelebrationSlideItem>,
    initialIndex: Int = 0,
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, items.lastIndex)) }
    var sceneIndex by remember { mutableIntStateOf(0) } // 0, 1, 2
    var sceneProgress by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var soundEnabled by remember { mutableStateOf(true) }
    var isExportingVideo by remember { mutableStateOf(false) }
    var exportingAllMode by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    val currentItem = items[currentIndex]
    val isStar = currentItem.mode == CelebrationShowMode.STAR
    val isMulti = items.size > 1

    val starPalette = remember {
        listOf(
            Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF3B82F6),
            Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFFF97316)
        )
    }
    val missPalette = remember {
        listOf(
            Color(0xFFFB7185), Color(0xFFF472B6), Color(0xFF60A5FA),
            Color(0xFFFBBF24), Color(0xFFA78BFA), Color(0xFF38BDF8)
        )
    }
    val particles = remember(isStar) {
        val pal = if (isStar) starPalette else missPalette
        List(32) { idx ->
            ReelParticle(
                xFrac = ((idx * 37 + 11) % 100) / 100f,
                yOffset = ((idx * 53 + 7) % 100) / 100f,
                speed = 0.14f + (idx % 5) * 0.045f,
                size = 7f + (idx % 4) * 3.5f,
                swayAmp = 14f + (idx % 3) * 10f,
                color = pal[idx % pal.size],
                phase = idx * 0.65f
            )
        }
    }

    LaunchedEffect(currentIndex, sceneIndex, soundEnabled, isPlaying) {
        if (soundEnabled && isPlaying) {
            CelebrationSoundPlayer.playChime(currentItem.mode, sceneIndex)
        }
    }

    LaunchedEffect(currentIndex, sceneIndex, isPlaying, isExportingVideo) {
        if (!isPlaying || isExportingVideo) return@LaunchedEffect
        val durationMs = 2600L
        val tickMs = 40L
        val step = tickMs.toFloat() / durationMs.toFloat()
        var progress = sceneProgress
        while (progress < 1f && isPlaying && !isExportingVideo) {
            delay(tickMs)
            progress = (progress + step).coerceAtMost(1f)
            sceneProgress = progress
        }
        if (progress >= 1f && isPlaying && !isExportingVideo) {
            if (sceneIndex < 2) {
                sceneIndex += 1
                sceneProgress = 0f
            } else if (currentIndex < items.lastIndex) {
                currentIndex += 1
                sceneIndex = 0
                sceneProgress = 0f
            } else {
                isPlaying = false
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "show_loop")
    val rayAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "ray_angle"
    )
    val particleClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing)),
        label = "particle_clock"
    )
    val bobPhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob_phase"
    )
    val mascotTilt by infiniteTransition.animateFloat(
        initialValue = if (isStar) -8f else -6f,
        targetValue = if (isStar) 8f else 6f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mascot_tilt"
    )

    val bgGradient = if (isStar) {
        Brush.verticalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFD1FAE5)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFDBEAFE), Color(0xFFEFF6FF), Color(0xFFFFE4E6)))
    }
    val accentColor = if (isStar) Color(0xFFD97706) else Color(0xFF2563EB)
    val secondaryAccent = if (isStar) Color(0xFF059669) else Color(0xFFE11D48)

    fun startExport(targetItems: List<CelebrationSlideItem>, allFlag: Boolean) {
        if (isExportingVideo) return
        isPlaying = false
        exportingAllMode = allFlag
        isExportingVideo = true
        exportProgress = 0f
        scope.launch {
            val res = CelebrationVideoExporter.exportVideoReelFile(
                context = context,
                items = targetItems,
                instituteProfile = instituteProfile,
                onProgress = { p -> exportProgress = p }
            )
            isExportingVideo = false
            res.onSuccess { file ->
                CelebrationVideoExporter.shareVideoToParent(
                    context = context,
                    videoFile = file,
                    items = targetItems,
                    instituteProfile = instituteProfile
                )
            }.onFailure { err ->
                onEmitMessage("Could not export video: ${err.message ?: "Error"}")
            }
        }
    }

    fun goPrev() {
        if (sceneIndex > 0) {
            sceneIndex -= 1
            sceneProgress = 0f
        } else if (currentIndex > 0) {
            currentIndex -= 1
            sceneIndex = 0
            sceneProgress = 0f
        } else {
            sceneProgress = 0f
        }
    }

    fun goNext() {
        if (sceneIndex < 2) {
            sceneIndex += 1
            sceneProgress = 0f
        } else if (currentIndex < items.lastIndex) {
            currentIndex += 1
            sceneIndex = 0
            sceneProgress = 0f
        } else {
            sceneIndex = 0
            sceneProgress = 0f
            isPlaying = true
        }
    }

    fun replayCurrent() {
        sceneIndex = 0
        sceneProgress = 0f
        isPlaying = true
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgGradient)
        ) {
            // Premium Cartoon Scenery Background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rayOrigin = Offset(size.width / 2f, size.height * 0.34f)
                val rayLen = size.height * 0.65f
                rotate(degrees = rayAngle, pivot = rayOrigin) {
                    val count = 12
                    val path = Path()
                    for (i in 0 until count) {
                        val a1 = (i * (360f / count)) * PI.toFloat() / 180f
                        val a2 = (i * (360f / count) + 12f) * PI.toFloat() / 180f
                        path.reset()
                        path.moveTo(rayOrigin.x, rayOrigin.y)
                        path.lineTo(rayOrigin.x + cos(a1) * rayLen, rayOrigin.y + sin(a1) * rayLen)
                        path.lineTo(rayOrigin.x + cos(a2) * rayLen, rayOrigin.y + sin(a2) * rayLen)
                        path.close()
                        drawPath(path, Color.White.copy(alpha = if (isStar) 0.25f else 0.28f))
                    }
                }

                // Soft pastel rolling hills at the bottom
                drawOval(
                    color = if (isStar) Color(0xFF10B981).copy(alpha = 0.22f) else Color(0xFF60A5FA).copy(alpha = 0.22f),
                    topLeft = Offset(-size.width * 0.2f, size.height * 0.80f),
                    size = Size(size.width * 0.92f, size.height * 0.35f)
                )
                drawOval(
                    color = if (isStar) Color(0xFF34D399).copy(alpha = 0.28f) else Color(0xFFFB7185).copy(alpha = 0.22f),
                    topLeft = Offset(size.width * 0.28f, size.height * 0.82f),
                    size = Size(size.width * 0.92f, size.height * 0.35f)
                )

                // Party bunting flags at the very top in Star Show
                if (isStar) {
                    val flagColors = listOf(
                        Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEC4899),
                        Color(0xFF3B82F6), Color(0xFF8B5CF6)
                    )
                    val flagW = size.width / 8f
                    val fPath = Path()
                    for (i in 0 until 8) {
                        val x1 = i * flagW
                        val y1 = 0f
                        val x2 = x1 + flagW * 0.92f
                        val xm = (x1 + x2) / 2f
                        val ym = 28f + sin(i + particleClock * 2f * PI.toFloat()) * 4f
                        fPath.reset()
                        fPath.moveTo(x1, y1)
                        fPath.lineTo(x2, y1)
                        fPath.lineTo(xm, ym)
                        fPath.close()
                        drawPath(fPath, flagColors[i % flagColors.size].copy(alpha = 0.82f))
                    }
                }

                // Soft fluffy clouds
                val cloudX1 = ((particleClock * (size.width + 260f)) - 130f)
                val cloudY1 = size.height * 0.14f
                val cloudColor = Color.White.copy(alpha = 0.72f)
                drawCircle(cloudColor, 30f, Offset(cloudX1, cloudY1))
                drawCircle(cloudColor, 38f, Offset(cloudX1 + 32f, cloudY1 - 10f))
                drawCircle(cloudColor, 26f, Offset(cloudX1 + 66f, cloudY1))

                val cloudX2 = size.width - (((particleClock * (size.width + 260f) + 200f) % (size.width + 260f)) - 130f)
                val cloudY2 = size.height * 0.22f
                drawCircle(cloudColor, 24f, Offset(cloudX2, cloudY2))
                drawCircle(cloudColor, 31f, Offset(cloudX2 + 26f, cloudY2 - 9f))
                drawCircle(cloudColor, 22f, Offset(cloudX2 + 52f, cloudY2))

                // Confetti (Star) or Hearts (Miss You)
                particles.forEach { p ->
                    val cycle = (p.yOffset + particleClock * (1f + p.speed * 4f)) % 1.1f
                    val y = cycle * size.height - 40f
                    val x = p.xFrac * size.width + sin(particleClock * 2f * PI.toFloat() * 2f + p.phase) * p.swayAmp
                    if (isStar) {
                        rotate(degrees = particleClock * 360f + p.phase * 50f, pivot = Offset(x, y)) {
                            drawRoundRect(
                                color = p.color.copy(alpha = 0.85f),
                                topLeft = Offset(x - p.size, y - p.size * 0.55f),
                                size = Size(p.size * 2f, p.size * 1.1f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    } else {
                        val s = p.size * 1.1f
                        val hPath = Path().apply {
                            moveTo(x, y + s * 0.65f)
                            cubicTo(x - s * 1.1f, y - s * 0.1f, x - s * 0.9f, y - s * 1.0f, x, y - s * 0.35f)
                            cubicTo(x + s * 0.9f, y - s * 1.0f, x + s * 1.1f, y - s * 0.1f, x, y + s * 0.65f)
                            close()
                        }
                        drawPath(hPath, p.color.copy(alpha = 0.78f))
                    }
                }
            }

            // Responsive Layout GUARANTEED to fit inside status bar + navigation bar on EVERY phone!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // TOP BAR: Story Progress Bars + Ustad Controls
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (s in 0..2) {
                            val barFill = when {
                                s < sceneIndex -> 1f
                                s == sceneIndex -> sceneProgress
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.15f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(barFill)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(accentColor)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.9f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isMulti) {
                                        "${currentIndex + 1} / ${items.size} • ${
                                            if (isStar) tr("Star Show", "اسٹار شو")
                                            else tr("Miss-You Show", "حوصلہ شو")
                                        }"
                                    } else {
                                        if (isStar) tr("Star Show", "اسٹار شو")
                                        else tr("Miss-You Show", "حوصلہ شو")
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accentColor
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f)) {
                                IconButton(
                                    onClick = { soundEnabled = !soundEnabled },
                                    modifier = Modifier.testTag("show_sound_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        contentDescription = tr("Toggle Sound", "آواز بند/چالو"),
                                        tint = accentColor
                                    )
                                }
                            }
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f)) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("show_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = tr("Close Show", "بند کریں"),
                                        tint = Color(0xFF334155)
                                    )
                                }
                            }
                        }
                    }
                }

                // CENTER STAGE: Adaptive sizing via BoxWithConstraints + pure English LTR
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val compact = maxHeight < 460.dp
                    val avatarSize = if (compact) 114.dp else 142.dp
                    val mascotSize = if (compact) 74.dp else 94.dp
                    val stageHeight = if (compact) 160.dp else 198.dp

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Institute & Optional Rank Pill
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.9f),
                                    shadowElevation = 2.dp
                                ) {
                                    Text(
                                        text = instituteProfile.instituteName.ifBlank { "Haajiri Maktab" },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                                    )
                                }
                                if (isMulti) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accentColor
                                    ) {
                                        Text(
                                            text = if (isStar) "STAR #${currentIndex + 1}" else "#${currentIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (compact) 8.dp else 14.dp))

                            // Photo + Crown + Cute Cartoon Star Mascot
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(stageHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                // Glowing halo
                                Box(
                                    modifier = Modifier
                                        .size((avatarSize.value + 28 + bobPhase * 6).dp)
                                        .clip(CircleShape)
                                        .background(
                                            (if (isStar) Color(0xFFF59E0B) else Color(0xFFFB7185))
                                                .copy(alpha = 0.25f)
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(avatarSize + 12.dp)
                                        .scale(1f + bobPhase * 0.025f)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(
                                            width = 5.dp,
                                            color = if (isStar) Color(0xFFF59E0B) else Color(0xFF60A5FA),
                                            shape = CircleShape
                                        )
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StudentAvatar(
                                        name = currentItem.student.name,
                                        colorIndex = currentItem.student.avatarColorIndex,
                                        size = avatarSize,
                                        photoThumb = currentItem.student.photoThumb
                                    )
                                }

                                // Tiny Cute Golden Crown on Star Students
                                if (isStar) {
                                    Canvas(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = (if (compact) 0 else 4).dp)
                                            .size(if (compact) 34.dp else 42.dp)
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val crown = Path().apply {
                                            moveTo(w * 0.1f, h * 0.85f)
                                            lineTo(w * 0.04f, h * 0.28f)
                                            lineTo(w * 0.34f, h * 0.56f)
                                            lineTo(w * 0.5f, h * 0.12f)
                                            lineTo(w * 0.66f, h * 0.56f)
                                            lineTo(w * 0.96f, h * 0.28f)
                                            lineTo(w * 0.9f, h * 0.85f)
                                            close()
                                        }
                                        drawPath(crown, Color(0xFFFBBF24))
                                        drawPath(crown, Color(0xFFB45309), style = Stroke(width = 3f))
                                    }
                                }

                                // Cute Generated Cartoon Star Mascot
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(start = avatarSize + 8.dp, bottom = (4 + bobPhase * 5).coerceAtLeast(0f).dp)
                                        .rotate(mascotTilt)
                                        .size(mascotSize)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(
                                            width = 3.5.dp,
                                            color = if (isStar) Color(0xFFF59E0B) else Color(0xFF60A5FA),
                                            shape = CircleShape
                                        )
                                        .padding(3.dp)
                                ) {
                                    Image(
                                        painter = painterResource(
                                            id = if (isStar) R.drawable.img_mascot_star_happy
                                            else R.drawable.img_mascot_star_miss_you
                                        ),
                                        contentDescription = if (isStar) "Happy Star Mascot" else "Friendly Star Mascot",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(if (compact) 8.dp else 12.dp))

                            // Story Message Card (Pure English!)
                            AnimatedContent(
                                targetState = Pair(currentIndex, sceneIndex),
                                transitionSpec = {
                                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(300)))
                                        .togetherWith(fadeOut(tween(170)))
                                },
                                label = "story_card"
                            ) { (_, activeScene) ->
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = Color.White.copy(alpha = 0.96f),
                                    border = BorderStroke(2.5.dp, accentColor.copy(alpha = 0.65f)),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = if (compact) 14.dp else 20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
                                    ) {
                                        if (isStar) {
                                            StarSceneContent(currentItem, activeScene, accentColor, secondaryAccent, compact)
                                        } else {
                                            MissYouSceneContent(currentItem, activeScene, accentColor, secondaryAccent, compact)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // BOTTOM CONTROLS: Always clearly visible above system navigation bar!
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Compact Playback Bar
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { goPrev() },
                                modifier = Modifier.testTag("show_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                                    contentDescription = tr("Previous", "پچھلا"),
                                    tint = Color(0xFF334155)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = accentColor,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (!isPlaying && sceneIndex == 2 && sceneProgress >= 1f) {
                                            replayCurrent()
                                        } else {
                                            isPlaying = !isPlaying
                                        }
                                    }
                                    .testTag("show_play_pause_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) tr("Pause", "روکیں") else tr("Play", "چلائیں"),
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { goNext() },
                                modifier = Modifier.testTag("show_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                    contentDescription = tr("Next", "اگلا"),
                                    tint = Color(0xFF334155)
                                )
                            }
                            IconButton(
                                onClick = { replayCurrent() },
                                modifier = Modifier.testTag("show_replay_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = tr("Replay", "دوبارہ چلائیں"),
                                    tint = accentColor
                                )
                            }
                        }
                    }

                    // Export & Share Real MP4 Video WITH Built-in Music/Audio!
                    if (isExportingVideo) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF059669),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (exportingAllMode) {
                                        tr(
                                            "Making ALL (${items.size}) Video + Audio... ${(exportProgress * 100).toInt()}%",
                                            "سب (${items.size}) بچوں کی ویڈیو اور آواز بن رہی ہے... ${(exportProgress * 100).toInt()}%"
                                        )
                                    } else {
                                        tr(
                                            "Making Video + Audio... ${(exportProgress * 100).toInt()}%",
                                            "ویڈیو اور آواز بن رہی ہے... ${(exportProgress * 100).toInt()}%"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (isMulti) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { startExport(listOf(currentItem), allFlag = false) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, Color(0xFF059669)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.94f),
                                    contentColor = Color(0xFF047857)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(50.dp)
                                    .testTag("show_share_single_mp4_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = tr("This (1)", "صرف یہ (1)"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { startExport(items, allFlag = true) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(50.dp)
                                    .testTag("show_share_all_mp4_button")
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tr("Share ALL (${items.size})", "سب (${items.size}) ویڈیو شیئر"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { startExport(listOf(currentItem), allFlag = false) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("show_share_mp4_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Share Video + Sound (MP4)", "ویڈیو مع آواز (MP4) واٹس ایپ پر شیئر کریں"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarSceneContent(
    item: CelebrationSlideItem,
    scene: Int,
    accent: Color,
    secondary: Color,
    compact: Boolean
) {
    when (scene) {
        0 -> {
            ShowTagPill("STAR CELEBRATION", Color(0xFFFEF3C7), Color(0xFFB45309))
            Text(
                text = "Mashallah!",
                fontSize = if (compact) 30.sp else 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF78350F),
                textAlign = TextAlign.Center
            )
            Text(
                text = item.student.name,
                fontSize = if (compact) 20.sp else 23.sp,
                fontWeight = FontWeight.Bold,
                color = secondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Class ${item.student.className} • Roll #${item.student.rollNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center
            )
            ShowStarsRow(filled = 5, tint = Color(0xFFF59E0B), compact = compact)
        }
        1 -> {
            ShowTagPill(item.badgeLabel.uppercase(), Color(0xFFD1FAE5), Color(0xFF065F46))
            Text(
                text = "${item.percentage}%",
                fontSize = if (compact) 36.sp else 44.sp,
                fontWeight = FontWeight.ExtraBold,
                color = secondary
            )
            val streakPart = if (item.streakDays >= 2) " • ${item.streakDays}-Day Streak!" else ""
            Text(
                text = "${item.presentDays}/${item.totalDays} Days Present$streakPart",
                fontSize = if (compact) 15.sp else 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF92400E),
                textAlign = TextAlign.Center
            )
            Text(
                text = "You are coming so regularly!",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center
            )
            ShowStarsRow(filled = 5, tint = Color(0xFFF59E0B), compact = compact)
        }
        else -> {
            ShowTagPill("KEEP SHINING", Color(0xFFFEF3C7), Color(0xFFB45309))
            Text(
                text = "Keep Coming\nEvery Day!",
                fontSize = if (compact) 25.sp else 29.sp,
                lineHeight = if (compact) 30.sp else 35.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = "We are so proud of you, ${item.student.name}!\nSee you tomorrow, Star!",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = secondary,
                textAlign = TextAlign.Center
            )
            ShowStarsRow(filled = 5, tint = Color(0xFFF59E0B), compact = compact)
        }
    }
}

@Composable
private fun MissYouSceneContent(
    item: CelebrationSlideItem,
    scene: Int,
    accent: Color,
    secondary: Color,
    compact: Boolean
) {
    when (scene) {
        0 -> {
            ShowTagPill("FRIENDLY REMINDER", Color(0xFFFFE4E6), Color(0xFFBE123C))
            Text(
                text = "We Missed You!",
                fontSize = if (compact) 26.sp else 31.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = item.student.name,
                fontSize = if (compact) 20.sp else 23.sp,
                fontWeight = FontWeight.Bold,
                color = secondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Class feels empty without your smile!",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFFB7185),
                        modifier = Modifier.size(if (compact) 22.dp else 26.dp)
                    )
                }
            }
        }
        1 -> {
            ShowTagPill(item.badgeLabel.uppercase(), Color(0xFFDBEAFE), Color(0xFF1E40AF))
            Text(
                text = "Your Star is Waiting\nto Shine Bright!",
                fontSize = if (compact) 22.sp else 25.sp,
                lineHeight = if (compact) 27.sp else 31.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1E3A8A),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Come regularly and light up all 5 stars!",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center
            )
            ShowStarsRow(filled = 2, tint = Color(0xFFF59E0B), compact = compact)
        }
        else -> {
            ShowTagPill("SEE YOU SOON", Color(0xFFD1FAE5), Color(0xFF065F46))
            Text(
                text = "Come Back\nTomorrow!",
                fontSize = if (compact) 25.sp else 29.sp,
                lineHeight = if (compact) 30.sp else 35.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF047857),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Your teacher & friends are waiting for you, ${item.student.name}!",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                textAlign = TextAlign.Center
            )
            ShowStarsRow(filled = 5, tint = Color(0xFFF59E0B), compact = compact)
        }
    }
}

@Composable
private fun ShowTagPill(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
            color = fg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ShowStarsRow(filled: Int, tint: Color, compact: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 5) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (i < filled) tint else Color(0xFFE2E8F0),
                modifier = Modifier.size(if (compact) 24.dp else 28.dp)
            )
        }
    }
}
