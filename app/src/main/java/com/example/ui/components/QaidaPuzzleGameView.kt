package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.qaida.NooraniQaidaRepository
import com.example.data.qaida.QaidaCardItem
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch

private data class PuzzleTile(
    val id: Int,
    val text: String,
    val tone: Color
)

private enum class PuzzleLevel(val labelEn: String, val labelUr: String, val takhtis: Set<Int>) {
    ALL("Mix All", "سب مل کر", setOf(2, 3, 4, 5, 7, 11, 12, 13)),
    T2("Takhti 2", "تختی ۲", setOf(2)),
    T3("Takhti 3", "تختی ۳", setOf(3)),
    T4_5("Madd / Leen", "مدّ و لین", setOf(4, 5)),
    T11_13("Jazm / Shad", "جزم و تشدید", setOf(11, 12, 13))
}

private val tilePalette = listOf(
    Color(0xFFDCFCE7),
    Color(0xFFDBEAFE),
    Color(0xFFFEF3C7),
    Color(0xFFFCE7F3),
    Color(0xFFEDE9FE),
    Color(0xFFCCFBF1)
)

/**
 * Interactive "Harf Milao" Cartoon Puzzle Game for kids!
 * - Pick shuffled colorful Arabic letter blocks in Right-to-Left order to build the word.
 * - Optional "Hide Hints" toggle hides the Roman sound & target word so kids build from listening/memory.
 * - 100% offline, instant, zero loading!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QaidaPuzzleGameView(
    initialTakhtiFilter: Int? = null,
    onBack: () -> Unit
) {
    val allTakhtis = remember { NooraniQaidaRepository.allTakhtis }
    var selectedLevel by remember {
        mutableStateOf(
            when (initialTakhtiFilter) {
                2 -> PuzzleLevel.T2
                3 -> PuzzleLevel.T3
                4, 5 -> PuzzleLevel.T4_5
                11, 12, 13 -> PuzzleLevel.T11_13
                else -> PuzzleLevel.ALL
            }
        )
    }
    var hideWordPreview by remember { mutableStateOf(false) }
    var hideRomanHint by remember { mutableStateOf(true) }
    var roundSeed by remember { mutableIntStateOf(1) }
    var starsWon by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var feedbackText by remember { mutableStateOf("") }
    var feedbackGood by remember { mutableStateOf(true) }

    val pool = remember(allTakhtis, selectedLevel, roundSeed) {
        allTakhtis
            .filter { it.number in selectedLevel.takhtis }
            .flatMap { it.cards }
            .filter { it.parts.size in 2..5 }
            .distinctBy { it.arabic }
            .shuffled(java.util.Random(roundSeed * 997L + selectedLevel.ordinal * 31L))
            .ifEmpty {
                listOf(
                    QaidaCardItem(
                        id = "pz_fallback_1",
                        arabic = "دَرَسَ",
                        soundRoman = "Darasa",
                        groupTag = "Mashq",
                        parts = listOf("دَ", "رَ", "سَ")
                    ),
                    QaidaCardItem(
                        id = "pz_fallback_2",
                        arabic = "کَتَبَ",
                        soundRoman = "Kataba",
                        groupTag = "Mashq",
                        parts = listOf("کَ", "تَ", "بَ")
                    )
                )
            }
    }

    var cardIdx by remember(selectedLevel, roundSeed) { mutableIntStateOf(0) }
    val currentCard = pool[cardIdx.coerceIn(0, pool.lastIndex)]
    val targetParts = remember(currentCard) {
        currentCard.parts.map { QaidaDesign.toQaidaPrintScript(it) }
    }
    val printWord = remember(currentCard) { QaidaDesign.toQaidaPrintScript(currentCard.arabic) }

    val shuffledTiles = remember(currentCard, roundSeed) {
        targetParts.mapIndexed { idx, txt ->
            PuzzleTile(id = idx, text = txt, tone = tilePalette[idx % tilePalette.size])
        }.shuffled(java.util.Random(currentCard.id.hashCode().toLong() + roundSeed * 17L))
            .let { list ->
                // Make sure 2+ tiles aren't accidentally in exact solved order on start
                if (list.size >= 2 && list.map { it.text } == targetParts) list.reversed() else list
            }
    }

    var placedTileIds by remember(currentCard, roundSeed) { mutableStateOf(listOf<Int>()) }
    var isSolved by remember(currentCard, roundSeed) { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(0f) }
    val winScale = remember { Animatable(0.7f) }

    LaunchedEffect(isSolved) {
        if (isSolved) {
            winScale.snapTo(0.65f)
            winScale.animateTo(
                1f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    val rightMsg = tr("MashaAllah! Sahi joda!", "ماشاءاللہ! بالکل صحیح جوڑا!")
    val wrongMsg = tr("Dobara koshish karo! Pehle agla harf chuno.", "دوبارہ کوشش کریں! صحیح حرف چنیں۔")

    val handleTileTap: (PuzzleTile) -> Unit = { tile ->
        if (!isSolved && tile.id !in placedTileIds) {
            val expectedPos = placedTileIds.size
            val expectedText = targetParts.getOrNull(expectedPos)
            if (tile.text == expectedText) {
                QaidaFastChime.play(expectedPos + 1)
                val updated = placedTileIds + tile.id
                placedTileIds = updated
                feedbackText = ""
                if (updated.size == targetParts.size) {
                    isSolved = true
                    starsWon += 1
                    streak += 1
                    QaidaFastChime.play(5)
                    feedbackGood = true
                    feedbackText = rightMsg
                }
            } else {
                streak = 0
                feedbackGood = false
                feedbackText = wrongMsg
                scope.launch {
                    shakeOffset.snapTo(0f)
                    listOf(18f, -18f, 12f, -12f, 0f).forEach { target ->
                        shakeOffset.animateTo(target, tween(45, easing = FastOutSlowInEasing))
                    }
                }
            }
        }
    }

    val nextQuestion: () -> Unit = {
        feedbackText = ""
        if (cardIdx < pool.lastIndex) {
            cardIdx += 1
        } else {
            roundSeed += 1
            cardIdx = 0
        }
    }

    val revealHintTile: () -> Unit = {
        if (!isSolved) {
            val nextIdx = placedTileIds.size
            val expectedText = targetParts.getOrNull(nextIdx)
            val match = shuffledTiles.firstOrNull { it.id !in placedTileIds && it.text == expectedText }
            if (match != null) handleTileTap(match)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QaidaDesign.PaperBg)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F2E24))
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("qaida_puzzle_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"), tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Harf Milao Puzzle", "حرف ملاؤ پزل گیم"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFFFDE68A)
                )
                Text(
                    text = tr("Blocks ko daayen se baayen jodein!", "بلاکس کو دائیں سے بائیں جوڑیں"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
            // Star Counter Badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFEF3C7))
                    .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                Text(
                    text = "$starsWon",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF92400E)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Level Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PuzzleLevel.entries, key = { it.name }) { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = {
                            selectedLevel = lvl
                            feedbackText = ""
                        },
                        label = {
                            Text(tr(lvl.labelEn, lvl.labelUr), fontWeight = FontWeight.Bold)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QaidaDesign.EmeraldDeep,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        )
                    )
                }
            }

            // Control Pills: Hide Word Preview / Hide Roman Hint / Help Hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = hideWordPreview,
                    onClick = { hideWordPreview = !hideWordPreview },
                    leadingIcon = {
                        Icon(
                            if (hideWordPreview) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (hideWordPreview) tr("Word: OFF", "لفظ: بند") else tr("Word: ON", "لفظ: چالو"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF92400E),
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color(0xFFFDE68A),
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("qaida_puzzle_hide_word")
                )
                FilterChip(
                    selected = hideRomanHint,
                    onClick = { hideRomanHint = !hideRomanHint },
                    leadingIcon = {
                        Icon(
                            if (hideRomanHint) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (hideRomanHint) tr("Roman: OFF", "رومن: بند") else tr("Roman: ON", "رومن: چالو"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QaidaDesign.EmeraldDeep,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color(0xFFFDE68A),
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("qaida_puzzle_hide_roman")
                )
            }

            // Target Board Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shakeOffset.value }
                    .background(QaidaDesign.PageWhite, RoundedCornerShape(14.dp))
                    .border(2.5.dp, if (isSolved) Color(0xFF059669) else QaidaDesign.FrameBlack, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Sawal ${cardIdx + 1} / ${pool.size}", "سوال ${cardIdx + 1} / ${pool.size}"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = QaidaDesign.EmeraldDeep
                    )
                    if (streak >= 2) {
                        Text(
                            text = "Streak: $streak ⭐",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFB45309)
                        )
                    }
                }

                // Target Word Preview (unless teacher hides it!)
                if (!hideWordPreview || isSolved) {
                    Text(
                        text = printWord,
                        style = TextStyle(
                            fontFamily = QaidaDesign.ArabicFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isSolved) 72.sp else 56.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = true),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.None
                            )
                        ),
                        color = if (isSolved) QaidaDesign.EmeraldDeep else QaidaDesign.InkBlack.copy(alpha = 0.28f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .then(
                                if (isSolved) {
                                    Modifier.graphicsLayer {
                                        scaleX = winScale.value
                                        scaleY = winScale.value
                                    }
                                } else Modifier
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(QaidaDesign.GoldSoft)
                            .border(1.5.dp, QaidaDesign.GoldAccent, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = tr("?  Sahi blocks jod kar lafz banayein  ?", "؟ صحیح بلاکس جوڑ کر لفظ بنائیں ؟"),
                            fontWeight = FontWeight.Bold,
                            color = QaidaDesign.GoldAccent,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (!hideRomanHint || isSolved) {
                    Text(
                        text = currentCard.soundRoman,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = QaidaDesign.EmeraldDeep
                    )
                }

                val orderHintEn = remember(targetParts.size) {
                    val steps = (1..targetParts.size).joinToString("  →  ") {
                        when (it) {
                            1 -> "1 (Right)"
                            targetParts.size -> "$it (Left)"
                            else -> "$it"
                        }
                    }
                    "Order:  $steps"
                }
                val orderHintUr = remember(targetParts.size) {
                    val steps = (1..targetParts.size).joinToString(" ← ") {
                        when (it) {
                            1 -> "1 (دائیں)"
                            targetParts.size -> "$it (بائیں)"
                            else -> "$it"
                        }
                    }
                    "ترتیب:  $steps"
                }
                // Clear small helper showing RTL order
                Text(
                    text = tr(orderHintEn, orderHintUr),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF64748B)
                )

                // RTL Joined Slots (extra tall so Zer, Khadi Zer & descenders NEVER clip!)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        targetParts.indices.forEach { slotIndex ->
                            val placedId = placedTileIds.getOrNull(slotIndex)
                            val placedTile = placedId?.let { id -> shuffledTiles.firstOrNull { it.id == id } }
                            Box(
                                modifier = Modifier
                                    .size(width = 86.dp, height = 114.dp)
                                    .background(
                                        color = when {
                                            isSolved -> Color(0xFFDCFCE7)
                                            placedTile != null -> placedTile.tone
                                            else -> Color(0xFFF8FAFC)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .border(
                                        width = if (placedTile != null) 2.5.dp else 1.8.dp,
                                        color = when {
                                            isSolved -> Color(0xFF059669)
                                            placedTile != null -> QaidaDesign.EmeraldDeep
                                            else -> Color(0xFFCBD5E1)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (placedTile != null) {
                                    Text(
                                        text = placedTile.text,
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
                                        color = QaidaDesign.InkBlack,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "${slotIndex + 1}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isSolved,
                    enter = fadeIn() + scaleIn(initialScale = 0.7f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF3C7))
                            .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mascot_star_happy),
                            contentDescription = "Happy star",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, QaidaDesign.EmeraldDeep, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("MashaAllah! Shabash! ⭐", "ماشاءاللہ! شاباش! ⭐"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = QaidaDesign.EmeraldDeep
                            )
                            Text(
                                text = printWord + if (!hideRomanHint) "  •  ${currentCard.soundRoman}" else "",
                                style = TextStyle(
                                    fontFamily = QaidaDesign.ArabicFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.None
                                    )
                                ),
                                color = QaidaDesign.InkBlack
                            )
                        }
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                if (feedbackText.isNotBlank() && !isSolved) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (feedbackGood) Color(0xFF047857) else Color(0xFFDC2626),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Shuffled Cartoon Letter Blocks Pool
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .border(2.dp, QaidaDesign.FrameBlack, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tr("Sahi order mein blocks par tap karein:", "صحیح ترتیب میں بلاکس پر دبائیں:"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = QaidaDesign.InkCharcoal
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        shuffledTiles.forEach { tile ->
                            val used = tile.id in placedTileIds
                            Box(
                                modifier = Modifier
                                    .size(width = 92.dp, height = 122.dp)
                                    .background(
                                        color = if (used) Color(0xFFE5E7EB) else tile.tone,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        width = 2.5.dp,
                                        color = if (used) Color(0xFFCBD5E1) else QaidaDesign.EmeraldDeep.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable(enabled = !used && !isSolved) { handleTileTap(tile) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("qaida_puzzle_tile_${tile.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tile.text,
                                    style = TextStyle(
                                        fontFamily = QaidaDesign.ArabicFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 40.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = true),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.None
                                        )
                                    ),
                                    color = if (used) Color(0xFF94A3B8) else QaidaDesign.InkBlack,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (placedTileIds.isNotEmpty() && !isSolved) {
                            placedTileIds = placedTileIds.dropLast(1)
                            feedbackText = ""
                        }
                    },
                    enabled = placedTileIds.isNotEmpty() && !isSolved,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, QaidaDesign.FrameBlack),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(0.9f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.Backspace, contentDescription = "Undo", tint = QaidaDesign.InkBlack, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Undo", "واپس"), color = QaidaDesign.InkBlack, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = revealHintTile,
                    enabled = !isSolved,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, QaidaDesign.GoldAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(0.9f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", tint = QaidaDesign.GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Hint", "مدد"), color = QaidaDesign.GoldAccent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        if (isSolved) {
                            nextQuestion()
                        } else {
                            roundSeed += 1
                            feedbackText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QaidaDesign.EmeraldDeep),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.weight(1.3f).height(50.dp).testTag("qaida_puzzle_next")
                ) {
                    if (isSolved) {
                        Text(tr("Agla Sawal", "اگلا سوال"), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Naya Lafz", "نیا لفظ"), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
