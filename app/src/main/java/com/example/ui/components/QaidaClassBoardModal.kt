package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.InstituteProfile
import com.example.data.qaida.QaidaCardItem
import com.example.data.qaida.QaidaCustomStore
import com.example.data.qaida.QaidaTakhti
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.util.QaidaVideoExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BlackboardBg = Color(0xFF0F2E24)
private val BlackboardBorder = Color(0xFF92400E)
private val BlackboardChipBg = Color(0xFF184536)
private val ChalkWhite = Color(0xFFFFFFFF)
private val ChalkGold = Color(0xFFFDE68A)
private val ChalkMuted = Color(0xFFD1FAE5)

/**
 * GIANT WHOLE-CLASS TEACHING BOARD ("Sab bacchon ko ek saath dikhne wala!")
 *
 * Features:
 * - "Aada Board" (آڑا / Horizontal Landscape mode): rotates the board 90 degrees so the Arabic
 *   word fills the ENTIRE long width of the phone (~800dp wide!) even when auto-rotate is locked.
 * - Theme toggle: Crisp White Qaida Paper (pure jet-black ink) OR Classic Dark Green Blackboard
 *   (bright white chalk) for maximum back-row classroom readability.
 * - Pure unbroken Scheherazade New Bold text (zero per-diacritic SpanStyle!).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QaidaClassBoardModal(
    takhti: QaidaTakhti,
    cards: List<QaidaCardItem>,
    initialIndex: Int,
    filterLabel: String,
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    startInHorizontalBoard: Boolean = false
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var currentIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0))) }
    var replayTick by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isRotatedAada by remember { mutableStateOf(startInHorizontalBoard) }
    var useDarkBlackboard by remember { mutableStateOf(startInHorizontalBoard) }
    var hideHints by remember { mutableStateOf(QaidaCustomStore.loadHideHints(context)) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    val card = cards[currentIndex.coerceIn(0, cards.lastIndex)]
    val printWord = remember(card.arabic) { QaidaDesign.toQaidaPrintScript(card.arabic) }
    val printParts = remember(card.parts) { card.parts.map { QaidaDesign.toQaidaPrintScript(it) } }
    val hijjeSteps = remember(card.hijje) {
        QaidaDesign.toQaidaPrintScript(card.hijje)
            .split("،", "+", "=")
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    val joinProgress = remember { Animatable(0f) }
    val popScale = remember { Animatable(0.88f) }

    LaunchedEffect(currentIndex, replayTick) {
        joinProgress.snapTo(0f)
        popScale.snapTo(0.88f)
        QaidaFastChime.play(currentIndex)
        launch {
            joinProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
            )
        }
        launch {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    LaunchedEffect(isPlaying, currentIndex) {
        if (isPlaying) {
            delay(4000L)
            if (currentIndex < cards.lastIndex) {
                currentIndex += 1
            } else {
                isPlaying = false
            }
        }
    }

    val outerBg = if (useDarkBlackboard) Color(0xFF071A14) else QaidaDesign.PageWhite
    val boardBg = if (useDarkBlackboard) BlackboardBg else QaidaDesign.PageWhite
    val boardBorderColor = if (useDarkBlackboard) BlackboardBorder else QaidaDesign.FrameBlack
    val primaryInk = if (useDarkBlackboard) ChalkWhite else QaidaDesign.InkBlack
    val subInk = if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep
    val chipBg = if (useDarkBlackboard) BlackboardChipBg else QaidaDesign.PaperBg
    val chipBorder = if (useDarkBlackboard) ChalkGold.copy(alpha = 0.45f) else QaidaDesign.FrameBlack
    val ruleBg = if (useDarkBlackboard) BlackboardChipBg else Color(0xFFF3F4F6)
    val ruleTextInk = if (useDarkBlackboard) ChalkMuted else QaidaDesign.InkBlack

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(outerBg)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val nativeLandscape = maxWidth > maxHeight
            val applyManualRotate = isRotatedAada && !nativeLandscape
            val wideMode = nativeLandscape || isRotatedAada
            val isCompactH = maxHeight < 700.dp

            Box(
                modifier = if (applyManualRotate) {
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            Constraints(
                                minWidth = constraints.minHeight,
                                maxWidth = constraints.maxHeight,
                                minHeight = constraints.minWidth,
                                maxHeight = constraints.maxWidth
                            )
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeWithLayer(
                                x = (constraints.maxWidth - placeable.width) / 2,
                                y = (constraints.maxHeight - placeable.height) / 2
                            ) {
                                rotationZ = 90f
                            }
                        }
                    }
                } else {
                    Modifier.fillMaxSize()
                }
            ) {
                if (wideMode) {
                    // =========================================================================
                    // HORIZONTAL / AADA BLACKBOARD LAYOUT (huge wide text for the whole class!)
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(outerBg)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Slim top bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    val badgePrefix = when (takhti.badge) {
                                        "C" -> "Board"
                                        "IM" -> "Imtihan"
                                        "A" -> "Azaan"
                                        else -> "Takhti ${takhti.badge}"
                                    }
                                    Text(
                                        text = "$badgePrefix  •  ${currentIndex + 1}/${cards.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (useDarkBlackboard) Color(0xFF071A14) else ChalkGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!hideHints && card.soundRoman.isNotBlank()) {
                                    Text(
                                        text = card.soundRoman,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = subInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Hide/Show Hints toggle (so kids don't peek at Roman/Hijje!)
                                IconButton(
                                    onClick = {
                                        hideHints = !hideHints
                                        QaidaCustomStore.saveHideHints(context, hideHints)
                                    },
                                    modifier = Modifier.testTag("qaida_board_hide_hints_toggle")
                                ) {
                                    Icon(
                                        if (hideHints) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = tr("Hide / Show Hints", "رومن چھپائیں / دکھائیں"),
                                        tint = if (hideHints) subInk else primaryInk
                                    )
                                }
                                // Chalk / Paper toggle
                                IconButton(
                                    onClick = { useDarkBlackboard = !useDarkBlackboard },
                                    modifier = Modifier.testTag("qaida_board_theme_toggle")
                                ) {
                                    Icon(
                                        Icons.Rounded.Contrast,
                                        contentDescription = tr("Blackboard / Paper", "بلیک بورڈ / کاغذ"),
                                        tint = primaryInk
                                    )
                                }
                                // Rotate back to vertical
                                IconButton(
                                    onClick = { isRotatedAada = !isRotatedAada },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (useDarkBlackboard) BlackboardChipBg else QaidaDesign.GoldSoft)
                                        .testTag("qaida_board_rotate_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.ScreenRotation,
                                        contentDescription = tr("Vertical Board", "سیدھا بورڈ"),
                                        tint = if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep
                                    )
                                }
                                IconButton(onClick = { replayTick += 1 }) {
                                    Icon(Icons.Rounded.Replay, contentDescription = "Replay", tint = subInk)
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = primaryInk)
                                }
                            }
                        }

                        // MASSIVE FULL-WIDTH HORIZONTAL BLACKBOARD
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(boardBg, RoundedCornerShape(12.dp))
                                    .border(4.dp, boardBorderColor, RoundedCornerShape(12.dp))
                                    .clickable { replayTick += 1 }
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val len = printWord.length
                                val wideSp = when {
                                    len <= 2 -> 182.sp
                                    len <= 5 -> 150.sp
                                    len <= 10 -> 114.sp
                                    len <= 18 -> 84.sp
                                    len <= 32 -> 60.sp
                                    else -> 40.sp
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (printParts.size in 2..6 && len <= 16) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            printParts.forEachIndexed { i, piece ->
                                                val shiftPx = (1f - joinProgress.value) * (i - (printParts.size - 1) / 2f) * -28f
                                                Box(
                                                    modifier = Modifier
                                                        .graphicsLayer { translationX = shiftPx }
                                                        .background(chipBg, RoundedCornerShape(6.dp))
                                                        .border(1.dp, chipBorder, RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 12.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = piece,
                                                        style = TextStyle(
                                                            fontFamily = QaidaDesign.ArabicFont,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 30.sp,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = true),
                                                            lineHeightStyle = LineHeightStyle(
                                                                alignment = LineHeightStyle.Alignment.Center,
                                                                trim = LineHeightStyle.Trim.None
                                                            )
                                                        ),
                                                        color = primaryInk
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                    }

                                    Text(
                                        text = printWord,
                                        style = TextStyle(
                                            fontFamily = QaidaDesign.ArabicFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = wideSp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = true),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.None
                                            )
                                        ),
                                        color = primaryInk,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = popScale.value
                                            scaleY = popScale.value
                                        }
                                    )

                                    if (!hideHints && card.readAsArabic.isNotBlank()) {
                                        val readPrint = remember(card.readAsArabic) { QaidaDesign.toQaidaPrintScript(card.readAsArabic) }
                                        Text(
                                            text = "پڑھیں: $readPrint",
                                            style = TextStyle(
                                                fontFamily = QaidaDesign.ArabicFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 28.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = true),
                                                lineHeightStyle = LineHeightStyle(
                                                    alignment = LineHeightStyle.Alignment.Center,
                                                    trim = LineHeightStyle.Trim.None
                                                )
                                            ),
                                            color = subInk
                                        )
                                    }
                                }
                            }
                        }

                        // Slim bottom navigation strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isPlaying = false
                                    if (currentIndex > 0) currentIndex -= 1
                                },
                                enabled = currentIndex > 0,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, if (useDarkBlackboard) ChalkGold.copy(alpha = 0.6f) else QaidaDesign.FrameBlack),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous", tint = primaryInk)
                                Text(tr("Prev", "پچھلا"), fontWeight = FontWeight.Bold, color = primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { isPlaying = !isPlaying },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1.2f).height(48.dp)
                            ) {
                                val btnInk = if (useDarkBlackboard) Color(0xFF071A14) else Color.White
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Auto Play",
                                    tint = btnInk
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isPlaying) tr("Pause", "روکیں") else tr("Auto", "خودکار"),
                                    fontWeight = FontWeight.Bold,
                                    color = btnInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    isPlaying = false
                                    if (currentIndex < cards.lastIndex) currentIndex += 1
                                },
                                enabled = currentIndex < cards.lastIndex,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, if (useDarkBlackboard) ChalkGold.copy(alpha = 0.6f) else QaidaDesign.FrameBlack),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(tr("Next", "اگلا"), fontWeight = FontWeight.Bold, color = primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next", tint = primaryInk)
                            }
                        }
                    }
                } else {
                    // =========================================================================
                    // PORTRAIT GIANT CLASS BOARD (with Hijje, Ijra, Rotate Aada, Chalk, Share MP4)
                    // =========================================================================

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                val portraitBadgePrefix = when (takhti.badge) {
                                    "C" -> "Board"
                                    "IM" -> "Imtihan"
                                    "A" -> "Azaan"
                                    else -> "Takhti ${takhti.badge}"
                                }
                                Text(
                                    text = "$portraitBadgePrefix  •  ${currentIndex + 1} / ${cards.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (useDarkBlackboard) Color(0xFF071A14) else ChalkGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Hide/Show Hints toggle
                                IconButton(
                                    onClick = {
                                        hideHints = !hideHints
                                        QaidaCustomStore.saveHideHints(context, hideHints)
                                    },
                                    modifier = Modifier.testTag("qaida_board_hide_hints_toggle_portrait")
                                ) {
                                    Icon(
                                        if (hideHints) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = tr("Hide / Show Hints", "رومن چھپائیں / دکھائیں"),
                                        tint = if (hideHints) subInk else primaryInk
                                    )
                                }
                                // Toggle Dark Green Blackboard vs White Qaida Paper
                                IconButton(
                                    onClick = { useDarkBlackboard = !useDarkBlackboard },
                                    modifier = Modifier.testTag("qaida_board_theme_toggle")
                                ) {
                                    Icon(
                                        Icons.Rounded.Contrast,
                                        contentDescription = tr("Blackboard / Paper", "بلیک بورڈ / کاغذ"),
                                        tint = primaryInk
                                    )
                                }
                                // AADA (Horizontal 90° Blackboard) button!
                                IconButton(
                                    onClick = { isRotatedAada = true },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (useDarkBlackboard) BlackboardChipBg else QaidaDesign.GoldSoft)
                                        .testTag("qaida_board_rotate_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.ScreenRotation,
                                        contentDescription = tr("Horizontal Board (Aada)", "آڑا بورڈ"),
                                        tint = if (useDarkBlackboard) ChalkGold else QaidaDesign.GoldAccent
                                    )
                                }
                                IconButton(onClick = { replayTick += 1 }) {
                                    Icon(Icons.Rounded.Replay, contentDescription = "Replay", tint = subInk)
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = primaryInk)
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / cards.size.coerceAtLeast(1) },
                            color = if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep,
                            trackColor = if (useDarkBlackboard) BlackboardChipBg else Color(0xFFE5E7EB),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .height(6.dp)
                        )

                        // Quick Aada Hint Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (useDarkBlackboard) BlackboardChipBg else QaidaDesign.GoldSoft)
                                .border(1.dp, if (useDarkBlackboard) ChalkGold.copy(alpha = 0.4f) else QaidaDesign.GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable { isRotatedAada = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ScreenRotation,
                                contentDescription = null,
                                tint = if (useDarkBlackboard) ChalkGold else QaidaDesign.GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "Tap here for Aada (Horizontal) Blackboard",
                                    "آڑے بلیک بورڈ (بڑے حرف) کے لیے یہاں دبائیں"
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (useDarkBlackboard) ChalkGold else QaidaDesign.InkBlack
                            )
                        }

                        // MASSIVE QAIDA CLASS BOARD (tap anywhere to replay!)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .border(3.5.dp, boardBorderColor, RoundedCornerShape(10.dp))
                                    .background(boardBg, RoundedCornerShape(10.dp))
                                    .clickable { replayTick += 1 }
                                    .padding(horizontal = 16.dp, vertical = if (isCompactH) 18.dp else 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (printParts.size >= 2) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        printParts.forEachIndexed { i, piece ->
                                            val shiftPx = (1f - joinProgress.value) * (i - (printParts.size - 1) / 2f) * -32f
                                            Box(
                                                modifier = Modifier
                                                    .graphicsLayer { translationX = shiftPx }
                                                    .background(chipBg, RoundedCornerShape(6.dp))
                                                    .border(1.5.dp, chipBorder, RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = piece,
                                                    style = TextStyle(
                                                        fontFamily = QaidaDesign.ArabicFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = if (isCompactH) 36.sp else 46.sp,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = true),
                                                        lineHeightStyle = LineHeightStyle(
                                                            alignment = LineHeightStyle.Alignment.Center,
                                                            trim = LineHeightStyle.Trim.None
                                                        )
                                                    ),
                                                    color = primaryInk
                                                )
                                            }
                                        }
                                    }
                                }

                                val len = printWord.length
                                val giantSp = when {
                                    len <= 3 -> if (isCompactH) 128.sp else 160.sp
                                    len <= 8 -> if (isCompactH) 92.sp else 118.sp
                                    len <= 18 -> if (isCompactH) 62.sp else 80.sp
                                    len <= 42 -> 46.sp
                                    else -> 34.sp
                                }
                                Text(
                                    text = printWord,
                                    style = TextStyle(
                                        fontFamily = QaidaDesign.ArabicFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = giantSp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = true),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.None
                                        )
                                    ),
                                    color = primaryInk,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = popScale.value
                                        scaleY = popScale.value
                                    }
                                )

                                if (!hideHints && card.readAsArabic.isNotBlank()) {
                                    val readPrint = remember(card.readAsArabic) { QaidaDesign.toQaidaPrintScript(card.readAsArabic) }
                                    Box(
                                        modifier = Modifier
                                            .background(if (useDarkBlackboard) BlackboardChipBg else QaidaDesign.GoldSoft)
                                            .border(2.dp, if (useDarkBlackboard) ChalkGold else QaidaDesign.GoldAccent)
                                            .padding(horizontal = 18.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "پڑھیں:  $readPrint",
                                            style = TextStyle(
                                                fontFamily = QaidaDesign.ArabicFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 38.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = true),
                                                lineHeightStyle = LineHeightStyle(
                                                    alignment = LineHeightStyle.Alignment.Center,
                                                    trim = LineHeightStyle.Trim.None
                                                )
                                            ),
                                            color = primaryInk
                                        )
                                    }
                                }

                                if (!hideHints) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = card.soundRoman,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = subInk,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    if (hijjeSteps.isNotEmpty() && card.hijje != card.arabic) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            hijjeSteps.forEach { step ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(chipBg, RoundedCornerShape(6.dp))
                                                        .border(1.dp, chipBorder, RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = step,
                                                        style = TextStyle(
                                                            fontFamily = QaidaDesign.ArabicFont,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 24.sp,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = true),
                                                            lineHeightStyle = LineHeightStyle(
                                                                alignment = LineHeightStyle.Alignment.Center,
                                                                trim = LineHeightStyle.Trim.None
                                                            )
                                                        ),
                                                        color = primaryInk
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val ruleText = card.ijra.ifBlank { card.meaning }
                                    if (ruleText.isNotBlank()) {
                                        val hasArabic = ruleText.any { it in '\u0600'..'\u06FF' }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(ruleBg, RoundedCornerShape(6.dp))
                                                .border(1.dp, chipBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = if (hasArabic) QaidaDesign.toQaidaPrintScript(ruleText) else ruleText,
                                                fontFamily = if (hasArabic) QaidaDesign.ArabicFont else null,
                                                fontSize = if (hasArabic) 22.sp else 15.sp,
                                                lineHeight = if (hasArabic) 34.sp else 22.sp,
                                                color = ruleTextInk,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                } else {
                                    // Subtle tap-to-reveal badge when hints are hidden
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(chipBg)
                                                .border(1.dp, chipBorder.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                                                .clickable {
                                                    hideHints = false
                                                    QaidaCustomStore.saveHideHints(context, false)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = tr("Tap to show hint", "ہنٹ دکھانے کے لیے دبائیں"),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = subInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Controls
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isPlaying = false
                                        if (currentIndex > 0) currentIndex -= 1
                                    },
                                    enabled = currentIndex > 0,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, if (useDarkBlackboard) ChalkGold.copy(alpha = 0.6f) else QaidaDesign.FrameBlack),
                                    modifier = Modifier.weight(1f).height(50.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous", tint = primaryInk)
                                    Text(tr("Prev", "پچھلا"), fontWeight = FontWeight.Bold, color = primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { isPlaying = !isPlaying },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (useDarkBlackboard) ChalkGold else QaidaDesign.EmeraldDeep
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1.2f).height(50.dp)
                                ) {
                                    val btnInk = if (useDarkBlackboard) Color(0xFF071A14) else Color.White
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Auto Play",
                                        tint = btnInk
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isPlaying) tr("Pause", "روکیں") else tr("Auto", "خودکار"), fontWeight = FontWeight.Bold, color = btnInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        isPlaying = false
                                        if (currentIndex < cards.lastIndex) currentIndex += 1
                                    },
                                    enabled = currentIndex < cards.lastIndex,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, if (useDarkBlackboard) ChalkGold.copy(alpha = 0.6f) else QaidaDesign.FrameBlack),
                                    modifier = Modifier.weight(1f).height(50.dp)
                                ) {
                                    Text(tr("Next", "اگلا"), fontWeight = FontWeight.Bold, color = primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next", tint = primaryInk)
                                }
                            }

                            Button(
                                onClick = {
                                    if (isExporting) return@Button
                                    isExporting = true
                                    exportProgress = 0f
                                    val doneText = if (lang == AppLanguage.URDU) "ویڈیو واٹس ایپ کے لیے تیار ہے!" else "Lesson video ready for WhatsApp!"
                                    scope.launch {
                                        val res = QaidaVideoExporter.exportTakhtiVideoFile(
                                            context = context,
                                            takhti = takhti,
                                            cards = cards,
                                            filterLabel = filterLabel,
                                            instituteProfile = instituteProfile,
                                            hideHints = hideHints,
                                            onProgress = { exportProgress = it }
                                        )
                                        isExporting = false
                                        res.fold(
                                            onSuccess = { file ->
                                                QaidaVideoExporter.shareQaidaVideo(
                                                    context = context,
                                                    videoFile = file,
                                                    takhti = takhti,
                                                    filterLabel = filterLabel,
                                                    cardCount = cards.size.coerceAtMost(12),
                                                    instituteProfile = instituteProfile
                                                )
                                                onEmitMessage(doneText)
                                            },
                                            onFailure = { e ->
                                                onEmitMessage("Video export failed: ${e.message ?: "error"}")
                                            }
                                        )
                                    }
                                },
                                enabled = !isExporting,
                                colors = ButtonDefaults.buttonColors(containerColor = QaidaDesign.InkBlack),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                if (isExporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Creating MP4 (${(exportProgress * 100).toInt()}%)...", color = Color.White, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = ChalkGold)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        tr("Share Lesson Video (MP4)", "سبق ویڈیو شیئر کریں (MP4)"),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
