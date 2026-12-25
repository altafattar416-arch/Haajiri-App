package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.InstituteProfile
import com.example.data.qaida.NooraniQaidaRepository
import com.example.data.qaida.QaidaCardItem
import com.example.data.qaida.QaidaCustomStore
import com.example.data.qaida.QaidaDrillGenerator
import com.example.data.qaida.QaidaStage
import com.example.data.qaida.QaidaTakhti
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.util.QaidaVideoExporter
import kotlinx.coroutines.launch

/**
 * Authentic Mau (UP) Noorani Qaida Kids & Class Board Studio.
 * - Uses REAL full-Arabic Scheherazade New Bold & Noto Nastaliq Urdu TTFs (no Latin subsets!).
 * - Pure jet-black ink on crisp white Qaida grid cells (ZERO broken SpanStyle diacritics!).
 * - Exact Indo-Pak Jazm (ۡ U+06E1), Kaaf (ک U+06A9), and Yaa (ی U+06CC).
 * - Whole-Class Giant Board mode (130–185sp letters) so every child reads together!
 */
@Composable
fun QaidaKidsSheet(
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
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
                .background(QaidaDesign.PaperBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            QaidaTabContent(
                instituteProfile = instituteProfile,
                onEmitMessage = onEmitMessage,
                onClose = onDismiss
            )
        }
    }
}

/**
 * Full-screen inline Noorani Qaida experience used directly inside the bottom navigation tab.
 * Running inline (no outer Dialog) ensures Android system Phone Keyboard (Gboard/Samsung)
 * opens reliably inside the Typing Board composer!
 */
@Composable
fun QaidaTabContent(
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onClose: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val allTakhtis = remember { NooraniQaidaRepository.allTakhtis }
    var selectedTakhti by remember { mutableStateOf<QaidaTakhti?>(null) }
    var showMakharij by remember { mutableStateOf(false) }
    var showKeyboard by remember { mutableStateOf(false) }
    var showPuzzle by remember { mutableStateOf(false) }
    var puzzleInitialTakhti by remember { mutableStateOf<Int?>(null) }
    var showNotebook by remember { mutableStateOf(false) }
    var lastTakhtiNum by remember { mutableIntStateOf(QaidaCustomStore.loadLastTakhti(context)) }
    var quizCards by remember { mutableStateOf<List<QaidaCardItem>?>(null) }

    val lastTakhti = remember(allTakhtis, lastTakhtiNum) {
        allTakhtis.firstOrNull { it.number == lastTakhtiNum }
    }

    val quizTakhtiMeta = remember {
        QaidaTakhti(
            number = 99,
            badge = "IM",
            stage = QaidaStage.LETTERS,
            titleEn = "Imtihan Quiz (20)",
            titleUr = "امتحان مشق (۲۰)",
            subtitleEn = "Mixed test from Takhtis 1–12",
            pdfPageHint = "Test",
            ruleSummaryEn = "Read each card clearly without hesitation. Tap next after the child reads.",
            ruleSummaryUr = "ہر لفظ بچوں سے بغیر اٹکے پڑھوائیں۔",
            filterTags = listOf("All"),
            cards = emptyList()
        )
    }

    DisposableEffect(Unit) {
        onDispose { QaidaFastChime.release() }
    }

    BackHandler(enabled = showPuzzle || showNotebook || showKeyboard || showMakharij || selectedTakhti != null || quizCards != null) {
        when {
            quizCards != null -> quizCards = null
            showPuzzle -> showPuzzle = false
            showNotebook -> showNotebook = false
            showKeyboard -> showKeyboard = false
            showMakharij -> showMakharij = false
            selectedTakhti != null -> selectedTakhti = null
        }
    }

    val openTakhti: (QaidaTakhti) -> Unit = { t ->
        QaidaCustomStore.saveLastTakhti(context, t.number)
        lastTakhtiNum = t.number
        selectedTakhti = t
    }

    val startImtihanQuiz: () -> Unit = {
        val pool = allTakhtis
            .filter { it.number in 1..12 }
            .flatMap { it.cards }
            .distinctBy { it.arabic }
        if (pool.isNotEmpty()) {
            quizCards = pool.shuffled().take(20)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QaidaDesign.PaperBg)
    ) {
        val active = selectedTakhti
        when {
            showPuzzle -> QaidaPuzzleGameView(
                initialTakhtiFilter = puzzleInitialTakhti,
                onBack = { showPuzzle = false }
            )
            showNotebook -> QaidaNotebookTraceView(
                onEmitMessage = onEmitMessage,
                onBack = { showNotebook = false }
            )
            showKeyboard -> QaidaKeyboardComposerSheet(
                instituteProfile = instituteProfile,
                onEmitMessage = onEmitMessage,
                onBack = { showKeyboard = false },
                wrapInDialog = false
            )
            showMakharij -> MakharijGuideView(onBack = { showMakharij = false })
            active != null -> QaidaTakhtiPracticeView(
                takhti = active,
                instituteProfile = instituteProfile,
                onEmitMessage = onEmitMessage,
                onOpenPuzzle = {
                    puzzleInitialTakhti = active.number
                    showPuzzle = true
                },
                onBack = { selectedTakhti = null }
            )
            else -> QaidaHubView(
                takhtis = allTakhtis,
                lastTakhti = lastTakhti,
                onSelectTakhti = openTakhti,
                onOpenMakharij = { showMakharij = true },
                onOpenKeyboard = { showKeyboard = true },
                onOpenPuzzle = {
                    puzzleInitialTakhti = null
                    showPuzzle = true
                },
                onOpenNotebook = { showNotebook = true },
                onStartQuiz = startImtihanQuiz,
                onClose = onClose
            )
        }

        val activeQuiz = quizCards
        if (!activeQuiz.isNullOrEmpty()) {
            QaidaClassBoardModal(
                takhti = quizTakhtiMeta,
                cards = activeQuiz,
                initialIndex = 0,
                filterLabel = "Imtihan20",
                instituteProfile = instituteProfile,
                onEmitMessage = onEmitMessage,
                startInHorizontalBoard = true,
                onDismiss = { quizCards = null }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QaidaHubView(
    takhtis: List<QaidaTakhti>,
    lastTakhti: QaidaTakhti?,
    onSelectTakhti: (QaidaTakhti) -> Unit,
    onOpenMakharij: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onOpenPuzzle: () -> Unit,
    onOpenNotebook: () -> Unit,
    onStartQuiz: () -> Unit,
    onClose: (() -> Unit)?
) {
    val lang = LocalAppLanguage.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedStage by remember { mutableStateOf<QaidaStage?>(null) }
    var showQuickGuide by remember { mutableStateOf(false) }

    val filtered = remember(takhtis, searchQuery, selectedStage) {
        val q = searchQuery.trim().lowercase()
        takhtis.filter { t ->
            val stageOk = selectedStage == null || t.stage == selectedStage
            val queryOk = q.isEmpty() ||
                t.badge.lowercase().contains(q) ||
                t.titleEn.lowercase().contains(q) ||
                t.titleUr.contains(q) ||
                t.subtitleEn.lowercase().contains(q)
            stageOk && queryOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Premium Mau (UP) Noorani Qaida Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.EmeraldDeep)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_mascot_star_happy),
                contentDescription = "Noorani Qaida",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color(0xFFFDE68A), CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = QaidaDesign.toQaidaPrintScript("نُورَانِی قَاعِدَہ"),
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
                    color = Color(0xFFFDE68A)
                )
                Text(
                    text = tr(
                        "Mau (UP) • ${NooraniQaidaRepository.totalPracticeCards}+ Cards • Offline",
                        "مئو (یوپی) • ${NooraniQaidaRepository.totalPracticeCards}+ الفاظ • آف لائن"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { showQuickGuide = !showQuickGuide },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (showQuickGuide) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.16f))
                    .testTag("qaida_guide_toggle")
            ) {
                Icon(Icons.Rounded.HelpOutline, contentDescription = tr("How to use", "استعمال کا طریقہ"), tint = Color.White)
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("qaida_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"), tint = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Optional friendly 3-step guide for first-time users
            if (showQuickGuide) {
                item(key = "qaida_quick_guide") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFECFDF5))
                            .border(1.5.dp, QaidaDesign.EmeraldMid, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr("Kaise Use Karein? (Asaan 3 Steps)", "استعمال کا آسان طریقہ"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = QaidaDesign.EmeraldDeep
                        )
                        Text(
                            text = tr("1. Neeche se koi bhi Takhti kholein aur harf par tap karke bada Board ya Aada Blackboard dekhein.", "۱۔ نیچے سے کوئی بھی تختی کھولیں اور بڑا بورڈ یا آڑا بلیک بورڈ دیکھیں۔"),
                            style = MaterialTheme.typography.bodySmall,
                            color = QaidaDesign.InkCharcoal
                        )
                        Text(
                            text = tr("2. Upar Eye (Hide Hints) button dabao to neeche ka Roman chhup jayega — bacche khud Arabic padhenge.", "۲۔ آنکھ والے بٹن سے رومن ہنٹ چھپائیں تاکہ بچے خود عربی پڑھیں۔"),
                            style = MaterialTheme.typography.bodySmall,
                            color = QaidaDesign.InkCharcoal
                        )
                        Text(
                            text = tr("3. Puzzle Game, Notebook/Slate aur Typing Board se rozana mazedaar mashq aur video banayein!", "۳۔ پزل گیم، نوٹ بک اور ٹائپنگ بورڈ سے روزانہ مشق اور ویڈیو بنائیں۔"),
                            style = MaterialTheme.typography.bodySmall,
                            color = QaidaDesign.InkCharcoal
                        )
                    }
                }
            }

            // Section Title: Interactive Tools
            item(key = "qaida_tools_header") {
                Text(
                    text = tr("Interactive Games & Tools", "کھیل، لکھنا اور ٹولز"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = QaidaDesign.InkBlack
                )
            }

            // Premium 2x2 Action Grid with Icons & Clear Subtitles
            item(key = "qaida_kids_fun_zone", contentType = "fun_zone") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QaidaToolCard(
                            title = tr("Puzzle Game", "پزل گیم"),
                            subtitle = tr("Harf milao", "حرف ملاؤ"),
                            icon = Icons.Rounded.Extension,
                            bg = Color(0xFFEFF6FF),
                            iconBg = Color(0xFF1D4ED8),
                            borderCol = Color(0xFF93C5FD),
                            onClick = onOpenPuzzle,
                            testTag = "qaida_puzzle_game_button",
                            modifier = Modifier.weight(1f)
                        )
                        QaidaToolCard(
                            title = tr("Notebook", "نوٹ بک"),
                            subtitle = tr("Ungli se likho", "انگلی سے لکھو"),
                            icon = Icons.Rounded.Draw,
                            bg = Color(0xFFFFF7ED),
                            iconBg = Color(0xFFC2410C),
                            borderCol = Color(0xFFFDBA74),
                            onClick = onOpenNotebook,
                            testTag = "qaida_notebook_trace_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QaidaToolCard(
                            title = tr("Typing Board", "ٹائپنگ بورڈ"),
                            subtitle = tr("Khud lafz likho", "خود لفظ لکھو"),
                            icon = Icons.Rounded.Keyboard,
                            bg = Color(0xFFFEFCE8),
                            iconBg = Color(0xFFB45309),
                            borderCol = Color(0xFFFCD34D),
                            onClick = onOpenKeyboard,
                            testTag = "qaida_keyboard_button",
                            modifier = Modifier.weight(1f)
                        )
                        QaidaToolCard(
                            title = tr("Imtihan (20)", "امتحان (۲۰)"),
                            subtitle = tr("Mixed quiz test", "ملا جلا ٹیسٹ"),
                            icon = Icons.Rounded.Quiz,
                            bg = Color(0xFFECFDF5),
                            iconBg = Color(0xFF065F46),
                            borderCol = Color(0xFF6EE7B7),
                            onClick = onStartQuiz,
                            testTag = "qaida_imtihan_quiz_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Makharij full-width clear guide button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.5.dp, QaidaDesign.EmeraldMid.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenMakharij)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("qaida_makharij_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(QaidaDesign.EmeraldDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Makharij Guide (Page 4–5)", "مخارج کی رہنمائی"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = QaidaDesign.InkBlack
                            )
                            Text(
                                text = tr("Harf sahi jagah se ada karne ka tareeqa", "حرف صحیح جگہ سے ادا کرنے کا طریقہ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = QaidaDesign.InkCharcoal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null, tint = QaidaDesign.EmeraldDeep)
                    }
                }
            }

            // Resume Last Lesson Banner (saved locally, zero cloud impact)
            if (lastTakhti != null) {
                item(key = "qaida_resume_banner", contentType = "resume") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(QaidaDesign.GoldSoft)
                            .border(1.5.dp, QaidaDesign.GoldAccent)
                            .clickable {
                                QaidaFastChime.play(lastTakhti.number)
                                onSelectTakhti(lastTakhti)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("qaida_resume_last_takhti"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(QaidaDesign.EmeraldDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Pichhla Sabak Jaari Rakhein", "پچھلا سبق جاری رکھیں"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = QaidaDesign.GoldAccent
                            )
                            Text(
                                text = QaidaDesign.toQaidaPrintScript(
                                    if (lastTakhti.badge == "A") lastTakhti.titleUr else "تختی ${lastTakhti.badge} — ${lastTakhti.titleUr}"
                                ),
                                style = TextStyle(
                                    fontFamily = QaidaDesign.ArabicFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.None
                                    )
                                ),
                                color = QaidaDesign.InkBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = null,
                            tint = QaidaDesign.EmeraldDeep
                        )
                    }
                }
            }

            // Search box
            item(key = "qaida_search", contentType = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(tr("Search Takhti, Zabar, Tanween, Jazm, Madd...", "تختی، زبر، تنوین، جزم، مدّ تلاش کریں..."))
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = QaidaDesign.EmeraldDeep) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = QaidaDesign.EmeraldDeep,
                        unfocusedBorderColor = QaidaDesign.FrameBlack
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("qaida_search_input")
                )
            }

            // Stage filters
            item(key = "qaida_stages", contentType = "stages") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStage == null,
                            onClick = { selectedStage = null },
                            label = { Text(tr("All (${takhtis.size})", "سب (${takhtis.size})"), fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QaidaDesign.EmeraldDeep,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White
                            )
                        )
                    }
                    items(QaidaStage.entries, key = { it.name }) { st ->
                        FilterChip(
                            selected = selectedStage == st,
                            onClick = { selectedStage = if (selectedStage == st) null else st },
                            label = { Text(if (lang == AppLanguage.URDU) st.titleUr else st.titleEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QaidaDesign.EmeraldDeep,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White
                            )
                        )
                    }
                }
            }

            // Authentic Double-Bordered Index Rows (Ultra-fast, crystal clear)
            items(filtered, key = { it.number }, contentType = { "takhti" }) { t ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(QaidaDesign.PageWhite)
                        .border(1.5.dp, QaidaDesign.FrameBlack)
                        .clickable {
                            QaidaFastChime.play(t.number)
                            onSelectTakhti(t)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("qaida_takhti_${t.badge}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(QaidaDesign.EmeraldDeep)
                            .border(2.dp, Color(0xFFF59E0B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = t.badge,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = QaidaDesign.toQaidaPrintScript(t.titleUr),
                            style = TextStyle(
                                fontFamily = QaidaDesign.ArabicFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = true),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.None
                                )
                            ),
                            color = QaidaDesign.InkBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${t.titleEn}  •  ${t.totalCards} cards  •  ${t.pdfPageHint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = QaidaDesign.InkCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                        contentDescription = null,
                        tint = QaidaDesign.EmeraldDeep,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun QaidaToolCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    iconBg: Color,
    borderCol: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.5.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color(0xFFFDE68A),
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = QaidaDesign.InkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = QaidaDesign.InkCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QaidaTakhtiPracticeView(
    takhti: QaidaTakhti,
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onOpenPuzzle: () -> Unit,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTag by remember(takhti.number) { mutableStateOf("All") }
    var useDrill50 by remember(takhti.number) { mutableStateOf(false) }
    var drillSeed by remember(takhti.number) { mutableLongStateOf(1L) }
    var startHorizontalBoard by remember { mutableStateOf(false) }
    var hideHints by remember { mutableStateOf(QaidaCustomStore.loadHideHints(context)) }
    // Layout modes: 0 = Book Grid (2-col), 1 = Big Board (1-col HUGE), 2 = Printed Page (3-col letters)
    var gridColumns by remember(takhti.number) {
        mutableIntStateOf(
            when {
                takhti.number in setOf(17, 20, 25, 27, 28, 29) -> 1
                else -> 2
            }
        )
    }
    var activePlayerIndex by remember { mutableStateOf<Int?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0f) }

    val bookCards = remember(takhti, selectedTag) {
        if (selectedTag == "All") takhti.cards else takhti.cards.filter { it.groupTag == selectedTag }
    }
    val drillCards = remember(takhti, selectedTag, drillSeed) {
        QaidaDrillGenerator.generateDrillsForTakhti(
            takhti = takhti,
            subFilter = selectedTag,
            seed = drillSeed,
            target = 100
        )
    }
    val cards = if (useDrill50) drillCards else bookCards

    Column(modifier = Modifier.fillMaxSize()) {
        // Classic Printed Qaida Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.EmeraldDeep)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("qaida_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"), tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = QaidaDesign.toQaidaPrintScript(
                        if (takhti.badge == "A") takhti.titleUr else "تختی ${takhti.badge} — ${takhti.titleUr}"
                    ),
                    style = TextStyle(
                        fontFamily = QaidaDesign.ArabicFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = true),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.None
                        )
                    ),
                    color = Color(0xFFFDE68A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${takhti.titleEn} • ${cards.size} items • ${takhti.pdfPageHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Hide/Show Roman Hints toggle so children don't peek while reading!
            val hintHiddenMsg = tr("Hints hidden — pure Arabic only!", "رومن ہنٹ چھپ گئے!")
            val hintShownMsg = tr("Hints visible again", "رومن ہنٹ واپس آ گئے")
            IconButton(
                onClick = {
                    hideHints = !hideHints
                    QaidaCustomStore.saveHideHints(context, hideHints)
                    onEmitMessage(if (hideHints) hintHiddenMsg else hintShownMsg)
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (hideHints) Color(0xFFB45309) else Color.White.copy(alpha = 0.18f))
                    .testTag("qaida_grid_hide_hints_toggle")
            ) {
                Icon(
                    imageVector = if (hideHints) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = tr("Hide / Show Hints", "رومن چھپائیں / دکھائیں"),
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(4.dp))
            // Cycle grid density: 2-col -> 1-col HUGE -> 3-col Book Page
            IconButton(
                onClick = {
                    gridColumns = when (gridColumns) {
                        2 -> 1
                        1 -> 3
                        else -> 2
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .testTag("qaida_board_toggle")
            ) {
                Icon(
                    imageVector = when (gridColumns) {
                        1 -> Icons.Rounded.ViewAgenda
                        3 -> Icons.Rounded.MenuBook
                        else -> Icons.Rounded.GridView
                    },
                    contentDescription = "Switch Page Layout",
                    tint = Color.White
                )
            }
        }

        // Action Bar: Class Board + Aada (Horizontal Blackboard) + Share MP4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.PageWhite)
                .border(1.dp, QaidaDesign.FrameBlack)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = {
                    if (cards.isNotEmpty()) {
                        startHorizontalBoard = false
                        activePlayerIndex = 0
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = QaidaDesign.EmeraldDeep),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("qaida_play_show_button")
            ) {
                Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFFDE68A))
                Spacer(Modifier.width(4.dp))
                Text(tr("Board", "بورڈ"), fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Button(
                onClick = {
                    if (cards.isNotEmpty()) {
                        startHorizontalBoard = true
                        activePlayerIndex = 0
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2E24)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(1.1f).height(48.dp).testTag("qaida_aada_board_button")
            ) {
                Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFFDE68A))
                Spacer(Modifier.width(4.dp))
                Text(tr("Aada", "آڑا بورڈ"), fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    if (isExporting || cards.isEmpty()) return@OutlinedButton
                    isExporting = true
                    exportProgress = 0f
                    val doneMsg = if (lang == AppLanguage.URDU) "قاعدہ ویڈیو تیار ہے!" else "Qaida MP4 video ready!"
                    scope.launch {
                        val res = QaidaVideoExporter.exportTakhtiVideoFile(
                            context = context,
                            takhti = takhti,
                            cards = cards,
                            filterLabel = if (useDrill50) "Drill100_$selectedTag" else selectedTag,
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
                                    filterLabel = if (useDrill50) "Drill100_$selectedTag" else selectedTag,
                                    cardCount = cards.size.coerceAtMost(12),
                                    instituteProfile = instituteProfile
                                )
                                onEmitMessage(doneMsg)
                            },
                            onFailure = { e ->
                                onEmitMessage("Video export failed: ${e.message ?: "error"}")
                            }
                        )
                    }
                },
                enabled = !isExporting,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.5.dp, QaidaDesign.FrameBlack),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(0.95f).height(48.dp).testTag("qaida_export_mp4_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = QaidaDesign.EmeraldDeep)
                    Spacer(Modifier.width(4.dp))
                    Text("${(exportProgress * 100).toInt()}%", color = QaidaDesign.InkBlack, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(17.dp), tint = QaidaDesign.InkBlack)
                    Spacer(Modifier.width(4.dp))
                    Text(tr("MP4", "ویڈیو"), color = QaidaDesign.InkBlack, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // SOURCE SWITCHER: Kitab (Authentic Book Examples) vs Nayi Mashq (100 Drills) + Shuffle + Puzzle
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.PaperBg),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "src_kitab") {
                FilterChip(
                    selected = !useDrill50,
                    onClick = { useDrill50 = false },
                    label = {
                        Text(
                            tr("Kitab (${bookCards.size})", "کتاب (${bookCards.size})"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QaidaDesign.EmeraldDeep,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.testTag("qaida_source_kitab")
                )
            }
            item(key = "src_drill") {
                FilterChip(
                    selected = useDrill50,
                    onClick = { useDrill50 = true },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (useDrill50) Color(0xFFFDE68A) else QaidaDesign.GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            tr("Nayi Mashq (100)", "نئی مشق (۱۰۰)"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF92400E),
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.testTag("qaida_source_drill100")
                )
            }
            if (useDrill50) {
                item(key = "src_shuffle") {
                    IconButton(
                        onClick = {
                            drillSeed += 1L
                            QaidaFastChime.play(drillSeed.toInt())
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(QaidaDesign.GoldSoft)
                            .border(1.5.dp, QaidaDesign.GoldAccent, RoundedCornerShape(8.dp))
                            .testTag("qaida_drill_shuffle")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle 100 new examples", tint = QaidaDesign.InkBlack)
                    }
                }
            }
            if (takhti.number in setOf(2, 3, 4, 5, 7, 11, 12, 13)) {
                item(key = "src_puzzle") {
                    FilterChip(
                        selected = false,
                        onClick = onOpenPuzzle,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = Color(0xFF1E3A8A),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(tr("Puzzle", "پزل"), fontWeight = FontWeight.Bold, maxLines = 1)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFFDBEAFE),
                            labelColor = Color(0xFF1E3A8A)
                        ),
                        modifier = Modifier.testTag("qaida_takhti_puzzle_chip")
                    )
                }
            }
        }

        if (hideHints) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFEF3C7))
                    .clickable {
                        hideHints = false
                        QaidaCustomStore.saveHideHints(context, false)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = Color(0xFF92400E), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Hints hidden (sirf Arabic) • Tap here to show again", "رومن ہنٹ چھپے ہیں • واپس لانے کے لیے دبائیں"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF92400E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Sub-filter chips (Zabar, Zabar Mashq, Zer, Zer Mashq, Pesh, Pesh Mashq, Word Mashq, etc.)
        if (takhti.filterTags.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(takhti.filterTags, key = { it }) { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = { selectedTag = tag },
                        label = { Text(tag, maxLines = 1, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QaidaDesign.EmeraldDeep,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        )
                    )
                }
            }
        }

        // AUTHENTIC PRINTED QAIDA BOOK GRID (Pure Black Ink on Crisp White Paper, RTL Book Order!)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(QaidaDesign.PaperBg)
            ) {
                // Printed Qaida Rule Header Box (exact look of top box on every PDF page!)
                item(span = { GridItemSpan(maxLineSpan) }, key = "rule_header", contentType = "header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .background(QaidaDesign.PageWhite)
                            .border(2.dp, QaidaDesign.FrameBlack)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (useDrill50) {
                                val stageHintEn = when {
                                    takhti.number == 3 && selectedTag.contains("Zabar", true) ->
                                        "100 Zabar-only drills (NO Zer/Pesh yet) — Tap 'Kitab' for book examples."
                                    takhti.number == 3 && selectedTag.contains("Zer", true) ->
                                        "100 Zabar + Zer combined drills (NO Pesh yet) — Step-by-step practice."
                                    takhti.number == 3 && selectedTag.contains("Pesh", true) ->
                                        "100 Zabar + Zer + Pesh all-three combined drills!"
                                    takhti.number == 3 ->
                                        "100 graded drills: Zabar only → Zabar + Zer → Zabar + Zer + Pesh!"
                                    else ->
                                        "Practice Mashq (100 progressive examples) — Shuffle for a fresh set anytime!"
                                }
                                val stageHintUr = when {
                                    takhti.number == 3 && selectedTag.contains("Zabar", true) ->
                                        "صرف زبر کی ۱۰۰ مشقیں (ابھی زیر/پیش نہیں) — کتاب کے لیے 'کتاب' دبائیں۔"
                                    takhti.number == 3 && selectedTag.contains("Zer", true) ->
                                        "زبر اور زیر مل کر ۱۰۰ مشقیں (ابھی پیش نہیں)۔"
                                    takhti.number == 3 && selectedTag.contains("Pesh", true) ->
                                        "زبر، زیر اور پیش تینوں مل کر ۱۰۰ مشقیں!"
                                    takhti.number == 3 ->
                                        "ترتیب وار ۱۰۰ مشقیں: پہلے صرف زبر ← پھر زبر زیر ← پھر تینوں!"
                                    else ->
                                        "نئی ۱۰۰ ترتیب وار مشقیں — نئی ترتیب کے لیے شفل دبائیں۔"
                                }
                                if (lang == AppLanguage.URDU) QaidaDesign.toQaidaPrintScript(stageHintUr) else stageHintEn
                            } else if (lang == AppLanguage.URDU) {
                                QaidaDesign.toQaidaPrintScript(takhti.ruleSummaryUr)
                            } else {
                                takhti.ruleSummaryEn
                            },
                            fontFamily = if (lang == AppLanguage.URDU) QaidaDesign.ArabicFont else null,
                            fontSize = if (lang == AppLanguage.URDU) 20.sp else 14.sp,
                            lineHeight = if (lang == AppLanguage.URDU) 32.sp else 20.sp,
                            color = QaidaDesign.InkBlack,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                itemsIndexed(
                    items = cards,
                    key = { idx, item -> "${item.id}_$idx" },
                    contentType = { _, _ -> "qaida_cell" }
                ) { index, card ->
                    val printArabic = remember(card.arabic) { QaidaDesign.toQaidaPrintScript(card.arabic) }
                    val len = printArabic.length
                    val fontSp = when {
                        gridColumns == 1 && len <= 4 -> 92.sp
                        gridColumns == 1 && len <= 12 -> 64.sp
                        gridColumns == 1 && len <= 28 -> 44.sp
                        gridColumns == 1 -> 30.sp
                        gridColumns == 3 && len <= 3 -> 48.sp
                        gridColumns == 3 && len <= 8 -> 34.sp
                        gridColumns == 3 -> 24.sp
                        len <= 3 -> 64.sp
                        len <= 8 -> 48.sp
                        len <= 18 -> 36.sp
                        else -> 26.sp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(
                                min = when (gridColumns) {
                                    1 -> 136.dp
                                    3 -> 96.dp
                                    else -> 114.dp
                                }
                            )
                            .background(QaidaDesign.PageWhite)
                            .border(1.dp, QaidaDesign.FrameBlack)
                            .clickable {
                                QaidaFastChime.play(index)
                                activePlayerIndex = index
                            }
                            .padding(
                                horizontal = if (gridColumns == 3) 4.dp else 8.dp,
                                vertical = when (gridColumns) {
                                    1 -> 18.dp
                                    3 -> 10.dp
                                    else -> 14.dp
                                }
                            )
                            .testTag("qaida_card_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Pure unbroken black ink with generous vertical padding so Zer/descenders never clip!
                            Text(
                                text = printArabic,
                                style = TextStyle(
                                    fontFamily = QaidaDesign.ArabicFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fontSp,
                                    lineHeight = fontSp * 1.62f,
                                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.None
                                    )
                                ),
                                color = QaidaDesign.InkBlack,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )

                            if (!hideHints && card.readAsArabic.isNotBlank()) {
                                val readPrint = remember(card.readAsArabic) { QaidaDesign.toQaidaPrintScript(card.readAsArabic) }
                                Box(
                                    modifier = Modifier
                                        .background(QaidaDesign.GoldSoft)
                                        .border(1.dp, QaidaDesign.GoldAccent)
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = readPrint,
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
                                        color = QaidaDesign.InkBlack,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            if (!hideHints) {
                                Text(
                                    text = card.soundRoman,
                                    fontSize = if (gridColumns == 1) 18.sp else if (gridColumns == 3) 11.sp else 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QaidaDesign.EmeraldDeep,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (gridColumns == 1 && card.meaning.isNotBlank()) {
                                    Text(
                                        text = card.meaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = QaidaDesign.InkCharcoal,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(18.dp)) }
            }
        }
    }

    val playerIdx = activePlayerIndex
    if (playerIdx != null && cards.isNotEmpty()) {
        QaidaClassBoardModal(
            takhti = takhti,
            cards = cards,
            initialIndex = playerIdx.coerceIn(0, cards.lastIndex),
            filterLabel = if (useDrill50) "Drill100_$selectedTag" else selectedTag,
            instituteProfile = instituteProfile,
            onEmitMessage = onEmitMessage,
            startInHorizontalBoard = startHorizontalBoard,
            onDismiss = {
                hideHints = QaidaCustomStore.loadHideHints(context)
                activePlayerIndex = null
            }
        )
    }
}



@Composable
private fun MakharijGuideView(onBack: () -> Unit) {
    val lang = LocalAppLanguage.current
    val items = remember { NooraniQaidaRepository.makharij }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.EmeraldDeep)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"), tint = Color.White)
            }
            Column {
                Text(
                    text = tr("Makharij Guide (p.4–5)", "مخارج کی رہنمائی (صفحہ ۴–۵)"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFDE68A)
                )
                Text(
                    text = tr("Exact Mau (UP) Qaida Reference", "مئو قاعدہ کی اصل ترتیب"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.lettersArabic }) { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(QaidaDesign.PageWhite)
                            .border(1.5.dp, QaidaDesign.FrameBlack)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(QaidaDesign.PaperBg)
                                .border(1.5.dp, QaidaDesign.FrameBlack)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = QaidaDesign.toQaidaPrintScript(m.lettersArabic),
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
                                color = QaidaDesign.InkBlack
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (lang == AppLanguage.URDU) {
                                    QaidaDesign.toQaidaPrintScript(m.placeUr)
                                } else {
                                    m.placeEn
                                },
                                fontFamily = if (lang == AppLanguage.URDU) QaidaDesign.ArabicFont else null,
                                fontSize = if (lang == AppLanguage.URDU) 22.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = QaidaDesign.InkBlack
                            )
                            Text(
                                text = QaidaDesign.toQaidaPrintScript(m.exampleArabic),
                                style = TextStyle(
                                    fontFamily = QaidaDesign.ArabicFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.None
                                    )
                                ),
                                color = QaidaDesign.EmeraldDeep
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
