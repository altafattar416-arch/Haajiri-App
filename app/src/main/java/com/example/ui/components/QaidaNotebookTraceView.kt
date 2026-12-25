package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Undo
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr

private data class TraceStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

private data class TraceItem(val arabic: String, val label: String)

private val notebookItems = listOf(
    TraceItem("ا", "Alif"),
    TraceItem("ب", "Baa"),
    TraceItem("ت", "Taa"),
    TraceItem("ث", "Saa"),
    TraceItem("ج", "Jeem"),
    TraceItem("ح", "Haa"),
    TraceItem("خ", "Khaa"),
    TraceItem("د", "Daal"),
    TraceItem("ذ", "Zaal"),
    TraceItem("ر", "Raa"),
    TraceItem("ز", "Zaa"),
    TraceItem("س", "Seen"),
    TraceItem("ش", "Sheen"),
    TraceItem("ص", "Saad"),
    TraceItem("ض", "Zaad"),
    TraceItem("ط", "Taa"),
    TraceItem("ظ", "Zaa"),
    TraceItem("ع", "Ain"),
    TraceItem("غ", "Ghain"),
    TraceItem("ف", "Faa"),
    TraceItem("ق", "Qaaf"),
    TraceItem("ک", "Kaaf"),
    TraceItem("ل", "Laam"),
    TraceItem("م", "Meem"),
    TraceItem("ن", "Noon"),
    TraceItem("و", "Waw"),
    TraceItem("ہ", "Haa"),
    TraceItem("ء", "Hamzah"),
    TraceItem("ی", "Yaa"),
    TraceItem("دَرَسَ", "Darasa"),
    TraceItem("کَتَبَ", "Kataba"),
    TraceItem("سَمِعَ", "Sami'a"),
    TraceItem("حَمِدَ", "Hamida"),
    TraceItem("قُلۡ", "Qul")
)

/**
 * Magic Notebook (lined paper) & Chalk Slate finger-tracing pad for kids!
 * - Kids trace Arabic letters or short Qaida words with their finger right on ruled lines.
 * - Toggle between White School Notebook (copy lines + red margin) and Dark Green Slate!
 * - Toggle Guide Letter visibility & Roman hint visibility so kids practice from memory.
 * - 100% offline Compose Canvas — instant & silky smooth!
 */
@Composable
fun QaidaNotebookTraceView(
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var currentIdx by remember { mutableIntStateOf(0) }
    var useSlateMode by remember { mutableStateOf(false) }
    var showGuideLetter by remember { mutableStateOf(true) }
    var showRomanHint by remember { mutableStateOf(false) }
    var thickBrush by remember { mutableStateOf(true) }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var starsCollected by remember { mutableIntStateOf(0) }

    val penPalette = if (useSlateMode) {
        listOf(Color.White, Color(0xFFFDE68A), Color(0xFF6EE7B7), Color(0xFF93C5FD))
    } else {
        listOf(Color(0xFF111827), Color(0xFF065F46), Color(0xFF1D4ED8), Color(0xFFB45309))
    }
    val activeColor = penPalette[selectedColorIdx.coerceIn(0, penPalette.lastIndex)]

    val strokes = remember { mutableStateListOf<TraceStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val item = notebookItems[currentIdx.coerceIn(0, notebookItems.lastIndex)]
    val printArabic = remember(item.arabic) { QaidaDesign.toQaidaPrintScript(item.arabic) }

    val canvasBg = if (useSlateMode) Color(0xFF0F2E24) else Color(0xFFFFFDF7)
    val ruleLineColor = if (useSlateMode) Color.White.copy(alpha = 0.14f) else Color(0xFF93C5FD).copy(alpha = 0.55f)
    val marginColor = if (useSlateMode) Color(0xFFFDE68A).copy(alpha = 0.35f) else Color(0xFFEF4444).copy(alpha = 0.45f)
    val borderCol = if (useSlateMode) Color(0xFF92400E) else QaidaDesign.FrameBlack
    val guideColor = if (useSlateMode) Color.White.copy(alpha = 0.18f) else Color(0xFF000000).copy(alpha = 0.13f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QaidaDesign.PaperBg)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.EmeraldDeep)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("qaida_notebook_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"), tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (useSlateMode) tr("Chalk Slate Tracing", "سلیٹ پر لکھیں") else tr("Magic Notebook", "نوٹ بک پر لکھیں"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFFFDE68A)
                )
                Text(
                    text = "${currentIdx + 1}/${notebookItems.size} • " + tr("Ungli se likhein • Theme badlein", "انگلی سے لکھیں • سلیٹ/کاپی"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { useSlateMode = !useSlateMode },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .testTag("qaida_notebook_theme_toggle")
            ) {
                Icon(Icons.Rounded.Contrast, contentDescription = "Notebook / Slate", tint = Color.White)
            }
            Spacer(Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFEF3C7))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
                Text("$starsCollected", fontWeight = FontWeight.ExtraBold, color = Color(0xFF92400E))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Letter / Word Selector Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(notebookItems) { idx, entry ->
                    val selected = idx == currentIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) QaidaDesign.EmeraldDeep else Color.White)
                            .border(1.5.dp, if (selected) Color(0xFFF59E0B) else QaidaDesign.FrameBlack, RoundedCornerShape(10.dp))
                            .clickable {
                                currentIdx = idx
                                strokes.clear()
                                activePoints = emptyList()
                                QaidaFastChime.play(idx)
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = QaidaDesign.toQaidaPrintScript(entry.arabic),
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
                            color = if (selected) Color.White else QaidaDesign.InkBlack
                        )
                    }
                }
            }

            // Toggles: Guide On/Off, Hints On/Off, Thin/Thick
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = showGuideLetter,
                    onClick = { showGuideLetter = !showGuideLetter },
                    leadingIcon = {
                        Icon(
                            if (showGuideLetter) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(tr("Guide", "نشانی"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QaidaDesign.EmeraldDeep,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color(0xFFFDE68A),
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showRomanHint,
                    onClick = { showRomanHint = !showRomanHint },
                    label = { Text(if (showRomanHint) item.label else tr("Name", "نام"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF92400E),
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = thickBrush,
                    onClick = { thickBrush = !thickBrush },
                    label = { Text(if (thickBrush) tr("Thick", "موٹا") else tr("Thin", "باریک"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1D4ED8),
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(0.9f)
                )
            }

            // MAIN NOTEBOOK / SLATE DRAWING CANVAS
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(canvasBg)
                    .border(if (useSlateMode) 6.dp else 2.5.dp, borderCol, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                val canvasH = maxHeight
                val canvasW = maxWidth
                // Ruled notebook lines & red margin drawn behind the guide & user ink
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = size.height / 7f
                    var y = step
                    while (y < size.height - 8f) {
                        drawLine(
                            color = ruleLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2.5f
                        )
                        y += step
                    }
                    // Red margin line (right side for Urdu/Arabic copybook!)
                    val marginX = size.width - 42.dp.toPx()
                    drawLine(
                        color = marginColor,
                        start = Offset(marginX, 0f),
                        end = Offset(marginX, size.height),
                        strokeWidth = 3f
                    )
                }

                // Giant faint guide letter/word scaled cleanly to available canvas height & width
                if (showGuideLetter) {
                    val len = printArabic.length
                    val hFactor = (canvasH.value * 0.42f).coerceIn(72f, 190f)
                    val wFactor = when {
                        len <= 2 -> (canvasW.value * 0.56f).coerceIn(80f, 190f)
                        len <= 5 -> (canvasW.value * 0.34f).coerceIn(68f, 128f)
                        else -> (canvasW.value * 0.24f).coerceIn(52f, 94f)
                    }
                    val guideSp = minOf(hFactor, wFactor).sp
                    Text(
                        text = printArabic,
                        style = TextStyle(
                            fontFamily = QaidaDesign.ArabicFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = guideSp,
                            platformStyle = PlatformTextStyle(includeFontPadding = true),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.None
                            )
                        ),
                        color = guideColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }

                // User Finger-Tracing Ink Layer
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeColor, thickBrush) {
                            val strokeW = if (thickBrush) 28f else 14f
                            detectDragGestures(
                                onDragStart = { start ->
                                    activePoints = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(TraceStroke(activePoints, activeColor, strokeW))
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    activePoints = emptyList()
                                }
                            )
                        }
                ) {
                    val drawOne: (TraceStroke) -> Unit = { st ->
                        if (st.points.size == 1) {
                            drawCircle(
                                color = st.color,
                                radius = st.widthPx / 2f,
                                center = st.points.first()
                            )
                        } else if (st.points.size >= 2) {
                            val path = Path().apply {
                                moveTo(st.points[0].x, st.points[0].y)
                                for (i in 1 until st.points.size) {
                                    val prev = st.points[i - 1]
                                    val cur = st.points[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    val midY = (prev.y + cur.y) / 2f
                                    quadraticTo(prev.x, prev.y, midX, midY)
                                }
                                lineTo(st.points.last().x, st.points.last().y)
                            }
                            drawPath(
                                path = path,
                                color = st.color,
                                style = Stroke(
                                    width = st.widthPx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                    strokes.forEach(drawOne)
                    if (activePoints.isNotEmpty()) {
                        drawOne(TraceStroke(activePoints, activeColor, if (thickBrush) 28f else 14f))
                    }
                }
            }

            // Ink Colors + Undo / Clear Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    penPalette.forEachIndexed { i, col ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selectedColorIdx == i) 3.5.dp else 1.5.dp,
                                    color = if (selectedColorIdx == i) Color(0xFFF59E0B) else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorIdx = i }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, QaidaDesign.FrameBlack, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = QaidaDesign.InkBlack)
                    }
                    IconButton(
                        onClick = {
                            strokes.clear()
                            activePoints = emptyList()
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, QaidaDesign.FrameBlack, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = Color(0xFFDC2626))
                    }
                }
            }

            // Bottom Navigation + Star Reward
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (currentIdx > 0) {
                            currentIdx -= 1
                            strokes.clear()
                            activePoints = emptyList()
                        }
                    },
                    enabled = currentIdx > 0,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, QaidaDesign.FrameBlack),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(0.9f).height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Prev", tint = QaidaDesign.InkBlack)
                    Text(tr("Prev", "پچھلا"), fontWeight = FontWeight.Bold, color = QaidaDesign.InkBlack)
                }
                val praiseMsg = tr("Shabaash! Bohot khoob likha! ⭐", "شاباش! بہت خوب لکھا! ⭐")
                Button(
                    onClick = {
                        starsCollected += 1
                        QaidaFastChime.play(5)
                        onEmitMessage(praiseMsg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1.2f).height(48.dp).testTag("qaida_notebook_star_btn")
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Shabaash!", "شاباش!"), fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        if (currentIdx < notebookItems.lastIndex) {
                            currentIdx += 1
                            strokes.clear()
                            activePoints = emptyList()
                        }
                    },
                    enabled = currentIdx < notebookItems.lastIndex,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, QaidaDesign.FrameBlack),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(0.9f).height(48.dp)
                ) {
                    Text(tr("Next", "اگلا"), fontWeight = FontWeight.Bold, color = QaidaDesign.InkBlack)
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next", tint = QaidaDesign.InkBlack)
                }
            }
        }
    }
}
