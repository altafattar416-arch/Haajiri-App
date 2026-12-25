package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Tv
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.InstituteProfile
import com.example.data.qaida.QaidaCardItem
import com.example.data.qaida.QaidaCustomStore
import com.example.data.qaida.QaidaDrillGenerator
import com.example.data.qaida.QaidaFocusMode
import com.example.data.qaida.QaidaStage
import com.example.data.qaida.QaidaTakhti
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.util.QaidaVideoExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MarkKey(val mark: String, val labelEn: String, val preview: String)

private val harakatKeys = listOf(
    MarkKey("\u064E", "Zabar", "بَ"),
    MarkKey("\u0650", "Zer", "بِ"),
    MarkKey("\u064F", "Pesh", "بُ"),
    MarkKey("\u064B", "Do Z.", "بً"),
    MarkKey("\u064D", "Do Zi.", "بٍ"),
    MarkKey("\u064C", "Do P.", "بٌ"),
    MarkKey("\u0670", "Khada", "بٰ"),
    MarkKey("\u0656", "Khadi", "بٖ"),
    MarkKey("\u0657", "Ulta", "بٗ"),
    MarkKey("\u06E1", "Jazm", "بۡ"),
    MarkKey("\u0651", "Shad", "بّ"),
    MarkKey("\u0653", "Madd", "بٓ"),
    MarkKey("۝", "Ayat", "۝")
)

private enum class AutoHarakatMode(val mark: String, val labelEn: String, val labelUr: String) {
    NONE("", "Normal", "سادہ"),
    ZABAR("\u064E", "Auto َ", "آٹو زبر"),
    ZER("\u0650", "Auto ِ", "آٹو زیر"),
    PESH("\u064F", "Auto ُ", "آٹو پیش"),
    JAZM("\u06E1", "Auto ۡ", "آٹو جزم"),
    SHADDAH("\u0651", "Auto ّ", "آٹو تشدید")
}

private val arabicPadRow1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ہ", "خ", "ح", "ج")
private val arabicPadRow2 = listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "ط")
private val arabicPadRow3 = listOf("د", "ذ", "ر", "ز", "و", "ة", "ظ", "ئ", "ؤ", "ء")

private val starterWords = listOf(
    "دَرَسَ", "کَتَبَ", "سَمِعَ", "کُتِبَ", "اَبۡ", "یَجۡعَلُ", "إِنَّ", "قُلۡ", "بِسۡمِ"
)

/**
 * Super-Easy Arabic Qaida Typing Composer.
 *
 * Key Upgrades:
 * - Works INLINE inside the Qaida Tab (no blocking nested Dialog!), so the Android System
 *   Phone Keyboard (Gboard / Samsung Arabic/Urdu/Voice Mic) pops up reliably every single time!
 * - Real FocusRequester + delayed keyboard open when switching to "Phone Keyboard".
 * - "Auto-Harakat" sticky mode: pick Auto Zabar -> tap د ر س -> instantly types دَرَسَ in 3 taps!
 * - Quick 1-tap starter words + Undo button + spacious 50.dp phone-style Arabic keys.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QaidaKeyboardComposerSheet(
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit,
    wrapInDialog: Boolean = false
) {
    if (wrapInDialog) {
        Dialog(
            onDismissRequest = onBack,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
        ) {
            QaidaKeyboardComposerBody(
                instituteProfile = instituteProfile,
                onEmitMessage = onEmitMessage,
                onBack = onBack
            )
        }
    } else {
        BackHandler(onBack = onBack)
        QaidaKeyboardComposerBody(
            instituteProfile = instituteProfile,
            onEmitMessage = onEmitMessage,
            onBack = onBack
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QaidaKeyboardComposerBody(
    instituteProfile: InstituteProfile,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val softwareKeyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var fieldValue by remember { mutableStateOf(TextFieldValue("")) }
    val undoStack = remember { mutableStateListOf<String>() }
    var customNote by remember { mutableStateOf("") }
    var showInAppArabicPad by remember { mutableStateOf(true) }
    var autoHarakat by remember { mutableStateOf(AutoHarakatMode.ZABAR) }
    var savedCards by remember { mutableStateOf(QaidaCustomStore.load(context)) }
    var isExporting by remember { mutableStateOf(false) }

    // "1 Letter -> 100 Examples" quick generator
    var focusLetter by remember { mutableStateOf("ب") }
    var focusMode by remember { mutableStateOf(QaidaFocusMode.ZABAR) }
    var focusSeed by remember { mutableLongStateOf(1L) }

    var boardRequest by remember { mutableStateOf<BoardLaunch?>(null) }

    val typedText = fieldValue.text
    val previewPrint = remember(typedText) { QaidaDesign.toQaidaPrintScript(typedText) }
    val previewParts = remember(typedText) { QaidaDrillGenerator.splitArabicUnits(typedText) }
    val previewHijje = remember(typedText) { QaidaDrillGenerator.buildBasicHijje(typedText) }

    fun pushUndoSnapshot() {
        val current = fieldValue.text
        if (undoStack.lastOrNull() != current) {
            undoStack.add(current)
            if (undoStack.size > 30) undoStack.removeAt(0)
        }
    }

    fun insertAtCursor(insert: String, applyAutoHarakat: Boolean = false) {
        pushUndoSnapshot()
        val finalInsert = if (applyAutoHarakat && autoHarakat != AutoHarakatMode.NONE && insert != "ا") {
            insert + autoHarakat.mark
        } else {
            insert
        }
        val text = fieldValue.text
        val selStart = fieldValue.selection.min.coerceIn(0, text.length)
        val selEnd = fieldValue.selection.max.coerceIn(0, text.length)
        val updated = text.substring(0, selStart) + finalInsert + text.substring(selEnd)
        fieldValue = TextFieldValue(text = updated, selection = TextRange(selStart + finalInsert.length))
        QaidaFastChime.play(insert.hashCode())
    }

    fun backspaceAtCursor() {
        val text = fieldValue.text
        if (text.isEmpty()) return
        pushUndoSnapshot()
        val selStart = fieldValue.selection.min.coerceIn(0, text.length)
        val selEnd = fieldValue.selection.max.coerceIn(0, text.length)
        if (selStart != selEnd) {
            fieldValue = TextFieldValue(text = text.removeRange(selStart, selEnd), selection = TextRange(selStart))
        } else if (selStart > 0) {
            fieldValue = TextFieldValue(text = text.removeRange(selStart - 1, selStart), selection = TextRange(selStart - 1))
        }
    }

    fun openSystemPhoneKeyboard() {
        showInAppArabicPad = false
        scope.launch {
            delay(120)
            runCatching { focusRequester.requestFocus() }
            softwareKeyboard?.show()
        }
    }

    fun buildCurrentCard(): QaidaCardItem = QaidaCardItem(
        id = "custom_${System.currentTimeMillis()}",
        arabic = typedText.trim(),
        soundRoman = customNote.trim().ifBlank { "Ustad Board" },
        groupTag = "Custom",
        ruleLabel = "Typed Board",
        parts = QaidaDrillGenerator.splitArabicUnits(typedText),
        hijje = QaidaDrillGenerator.buildBasicHijje(typedText),
        ijra = customNote.trim().ifBlank { "اپنی تیار کردہ مشق — سب بچے مل کر صحیح مخرج سے پڑھیں۔" }
    )

    val customTakhti = remember {
        QaidaTakhti(
            number = 99,
            badge = "C",
            stage = QaidaStage.LETTERS,
            titleEn = "Ustad Board",
            titleUr = "استاد بورڈ",
            subtitleEn = "Custom typed examples",
            ruleSummaryEn = "Custom typed Arabic examples for class reading.",
            ruleSummaryUr = "استاد کی ٹائپ کی ہوئی خاص مشق",
            pdfPageHint = "Custom",
            filterTags = listOf("Custom"),
            cards = emptyList()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QaidaDesign.PaperBg)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(QaidaDesign.EmeraldDeep)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("qaida_kb_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"), tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Super-Easy Typing Board", "آسان عربی ٹائپنگ بورڈ"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFFFDE68A)
                )
                Text(
                    text = tr("Auto-Zabar mode • Phone Keyboard • 100 Drills", "آٹو زبر • فون کی بورڈ • ۱۰۰ مشق"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // LIVE DARK-GREEN BLACKBOARD PREVIEW
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F2E24), RoundedCornerShape(10.dp))
                        .border(3.dp, Color(0xFF92400E), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (typedText.isBlank()) {
                        Text(
                            text = tr(
                                "Tap a starter word below OR type using Auto-Zabar!",
                                "نیچے سے لفظ چنیں یا آٹو زبر سے صرف ۳ بار دبا کر لکھیں!"
                            ),
                            fontFamily = if (lang == AppLanguage.URDU) QaidaDesign.ArabicFont else null,
                            fontSize = if (lang == AppLanguage.URDU) 20.sp else 14.sp,
                            color = Color(0xFFD1FAE5),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        val len = previewPrint.length
                        val sp = when {
                            len <= 4 -> 72.sp
                            len <= 10 -> 54.sp
                            len <= 22 -> 38.sp
                            else -> 28.sp
                        }
                        Text(
                            text = previewPrint,
                            style = TextStyle(
                                fontFamily = QaidaDesign.ArabicFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = true),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.None
                                )
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        if (previewParts.size in 2..8) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                previewParts.forEach { p ->
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFF184536), RoundedCornerShape(5.dp))
                                            .border(1.dp, Color(0xFFFDE68A).copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = QaidaDesign.toQaidaPrintScript(p),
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
                                            color = Color(0xFFFDE68A)
                                        )
                                    }
                                }
                            }
                        }
                        if (previewHijje.isNotBlank() && previewParts.size <= 6) {
                            Text(
                                text = QaidaDesign.toQaidaPrintScript(previewHijje),
                                style = TextStyle(
                                    fontFamily = QaidaDesign.ArabicFont,
                                    fontSize = 18.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.None
                                    )
                                ),
                                color = Color(0xFFD1FAE5),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 1-TAP STARTER WORDS
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(starterWords, key = { it }) { w ->
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QaidaDesign.EmeraldDeep.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    pushUndoSnapshot()
                                    fieldValue = TextFieldValue(text = w, selection = TextRange(w.length))
                                    QaidaFastChime.play(w.hashCode())
                                }
                        ) {
                            Text(
                                text = QaidaDesign.toQaidaPrintScript(w),
                                fontFamily = QaidaDesign.ArabicFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = QaidaDesign.InkBlack,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // REAL EDITABLE TEXT FIELD WITH FOCUS REQUESTER (fixes Phone Keyboard popup!)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { next ->
                        if (next.text != fieldValue.text) pushUndoSnapshot()
                        fieldValue = next
                    },
                    placeholder = {
                        Text(
                            text = tr("Tap here to type or paste Arabic…", "یہاں دبائیں اور عربی لکھیں یا پیسٹ کریں…"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = QaidaDesign.InkCharcoal.copy(alpha = 0.6f)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = QaidaDesign.ArabicFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 56.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = true),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.None
                        ),
                        color = QaidaDesign.InkBlack,
                        textAlign = TextAlign.Start
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        if (undoStack.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    fieldValue = TextFieldValue(text = prev, selection = TextRange(prev.length))
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = QaidaDesign.EmeraldDeep)
                            }
                        }
                    },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = QaidaDesign.EmeraldDeep,
                        unfocusedBorderColor = QaidaDesign.FrameBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("qaida_kb_textfield")
                )
            }

            // Keyboard Switcher: Easy Pad vs Phone Keyboard (FIXED with FocusRequester!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showInAppArabicPad,
                    onClick = {
                        showInAppArabicPad = true
                        softwareKeyboard?.hide()
                    },
                    label = { Text(tr("Easy Arabic Pad", "آسان عربی پیڈ"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF92400E),
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("qaida_kb_mode_pad")
                )
                FilterChip(
                    selected = !showInAppArabicPad,
                    onClick = { openSystemPhoneKeyboard() },
                    leadingIcon = {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(tr("Phone Keyboard", "فون کی بورڈ"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QaidaDesign.EmeraldDeep,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color(0xFFFDE68A),
                        containerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("qaida_kb_mode_phone")
                )
            }

            if (!showInAppArabicPad) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(QaidaDesign.GoldSoft)
                        .border(1.dp, QaidaDesign.GoldAccent, RoundedCornerShape(8.dp))
                        .clickable { openSystemPhoneKeyboard() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = QaidaDesign.GoldAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = tr(
                            "Tap here if keyboard closed. Switch language via 🌐 on your phone keyboard, then tap Zabar/Zer/Pesh below!",
                            "اگر کی بورڈ بند ہو تو یہاں دبائیں — فون کی بورڈ میں 🌐 سے عربی/اردو کریں، نیچے سے زبر/زیر/پیش لگائیں!"
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = QaidaDesign.InkBlack
                    )
                }
            }

            // AUTO-HARAKAT STICKY MODE (Game-changer: 3 taps instead of 6!)
            if (showInAppArabicPad) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tr(
                            "Smart Auto-Harakat (select once, type letters fast!):",
                            "آٹو حرکات (ایک بار چنیں، پھر صرف حروف دبائیں!):"
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = QaidaDesign.EmeraldDeep
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AutoHarakatMode.entries, key = { it.name }) { mode ->
                            FilterChip(
                                selected = autoHarakat == mode,
                                onClick = { autoHarakat = mode },
                                label = {
                                    Text(
                                        if (lang == AppLanguage.URDU) mode.labelUr else mode.labelEn,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QaidaDesign.EmeraldDeep,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // ONE-TAP MANUAL HARAKAT TOOLBAR (always visible, inserts at cursor!)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(harakatKeys, key = { it.labelEn }) { mk ->
                        Surface(
                            color = QaidaDesign.GoldSoft,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QaidaDesign.GoldAccent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { insertAtCursor(mk.mark, applyAutoHarakat = false) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = mk.preview,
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
                                    color = QaidaDesign.InkBlack
                                )
                                Text(
                                    text = mk.labelEn,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QaidaDesign.InkCharcoal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // SPACIOUS 3-ROW PHONE-STYLE ARABIC KEYBOARD
            if (showInAppArabicPad) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE5E7EB), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(10.dp))
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ArabicPhoneKeyRow(
                        keys = arabicPadRow1,
                        autoMarkPreview = autoHarakat.mark,
                        onKey = { insertAtCursor(it, applyAutoHarakat = true) }
                    )
                    ArabicPhoneKeyRow(
                        keys = arabicPadRow2,
                        autoMarkPreview = autoHarakat.mark,
                        onKey = { insertAtCursor(it, applyAutoHarakat = true) }
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            arabicPadRow3.forEach { ch ->
                                PhoneKeyCap(
                                    label = if (autoHarakat != AutoHarakatMode.NONE) "$ch${autoHarakat.mark}" else ch,
                                    modifier = Modifier.weight(1f),
                                    onClick = { insertAtCursor(ch, applyAutoHarakat = true) }
                                )
                            }
                            Surface(
                                color = Color(0xFFCBD5E1),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = ::backspaceAtCursor)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = QaidaDesign.InkBlack,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    pushUndoSnapshot()
                                    fieldValue = TextFieldValue("")
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(tr("Clear", "صاف"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                            }
                        }
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(6.dp),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .weight(2.6f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { insertAtCursor(" ", applyAutoHarakat = false) }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.SpaceBar, contentDescription = "Space", tint = QaidaDesign.InkCharcoal, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Space", "وقفہ"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = QaidaDesign.InkCharcoal)
                            }
                        }
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(6.dp),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { insertAtCursor("لا", applyAutoHarakat = false) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("لا", fontFamily = QaidaDesign.ArabicFont, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = QaidaDesign.InkBlack)
                            }
                        }
                    }
                }
            }

            // Optional short label/note
            OutlinedTextField(
                value = customNote,
                onValueChange = { customNote = it },
                placeholder = { Text(tr("Optional label (e.g. Da-ra-sa or Zabar rule)", "اختیاری نام یا قاعدہ (مثلاً دَرَسَ)")) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = QaidaDesign.EmeraldDeep,
                    unfocusedBorderColor = QaidaDesign.FrameBlack
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // ACTION BUTTONS: Aada Board | Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (typedText.isBlank()) {
                            onEmitMessage(if (lang == AppLanguage.URDU) "پہلے کوئی حرف ٹائپ کریں" else "Type Arabic letters first")
                            return@Button
                        }
                        val card = buildCurrentCard()
                        boardRequest = BoardLaunch(
                            takhti = customTakhti,
                            cards = listOf(card) + savedCards,
                            startHorizontal = true,
                            label = "Custom"
                        )
                    },
                    enabled = typedText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = QaidaDesign.EmeraldDeep),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1.35f).height(48.dp).testTag("qaida_kb_open_aada")
                ) {
                    Icon(Icons.Rounded.ScreenRotation, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Aada Board", "آڑا بورڈ"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        if (typedText.isBlank()) return@OutlinedButton
                        val updated = listOf(buildCurrentCard()) + savedCards
                        savedCards = updated
                        QaidaCustomStore.saveAll(context, updated)
                        QaidaFastChime.play(updated.size)
                        onEmitMessage(if (lang == AppLanguage.URDU) "محفوظ ہو گیا!" else "Saved to Custom Board!")
                    },
                    enabled = typedText.isNotBlank(),
                    border = BorderStroke(1.5.dp, QaidaDesign.FrameBlack),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("qaida_kb_save")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = QaidaDesign.InkBlack, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Save", "محفوظ"), color = QaidaDesign.InkBlack, fontWeight = FontWeight.Bold)
                }
            }

            // "1 LETTER -> 100 EXAMPLES" SHORTCUT CARD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(10.dp))
                    .border(2.dp, QaidaDesign.EmeraldDeep, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QaidaDesign.GoldAccent, modifier = Modifier.size(20.dp))
                    Text(
                        text = tr("1 Letter → 100 Progressive Examples", "۱ حرف چنیں ← ۱۰۰ ترتیب وار مثالیں"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = QaidaDesign.EmeraldDeep
                    )
                }
                Text(
                    text = tr("Ek harf aur mode chunein — 100 tayyar misaal seedha Aada Board par khulengi.", "ایک حرف اور موڈ چنیں — ۱۰۰ مثالیں آڑے بورڈ پر کھلیں گی۔"),
                    style = MaterialTheme.typography.labelSmall,
                    color = QaidaDesign.InkCharcoal
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(QaidaDrillGenerator.letters29, key = { "focus_$it" }) { ch ->
                            val selected = ch == focusLetter
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) QaidaDesign.EmeraldDeep else QaidaDesign.PaperBg)
                                    .border(1.5.dp, if (selected) QaidaDesign.GoldAccent else QaidaDesign.FrameBlack, RoundedCornerShape(8.dp))
                                    .clickable { focusLetter = ch },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch,
                                    fontFamily = QaidaDesign.ArabicFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    color = if (selected) Color.White else QaidaDesign.InkBlack
                                )
                            }
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QaidaFocusMode.entries, key = { it.name }) { mode ->
                        FilterChip(
                            selected = focusMode == mode,
                            onClick = { focusMode = mode },
                            label = {
                                Text(
                                    if (lang == AppLanguage.URDU) mode.labelUr else mode.labelEn,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QaidaDesign.EmeraldDeep,
                                selectedLabelColor = Color.White,
                                containerColor = QaidaDesign.PaperBg
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val generated = QaidaDrillGenerator.generateForFocusLetter(
                                focusLetter = focusLetter,
                                mode = focusMode,
                                seed = focusSeed,
                                count = 100
                            )
                            val t = customTakhti.copy(
                                titleEn = "$focusLetter ${focusMode.labelEn} (100)",
                                titleUr = "$focusLetter ${focusMode.labelUr} (۱۰۰)",
                                cards = generated
                            )
                            boardRequest = BoardLaunch(
                                takhti = t,
                                cards = generated,
                                startHorizontal = true,
                                label = "Focus100_${focusMode.labelEn}"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = QaidaDesign.EmeraldDeep),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("qaida_focus_generate_100")
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Open 100 on Aada Board", "۱۰۰ مثال آڑے بورڈ پر"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = {
                            focusSeed += 1L
                            onEmitMessage(if (lang == AppLanguage.URDU) "نئی ۱۰۰ مثالیں تیار!" else "Shuffled 100 new examples!")
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(QaidaDesign.GoldSoft)
                            .border(1.5.dp, QaidaDesign.GoldAccent, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = QaidaDesign.InkBlack)
                    }
                }
            }

            // SAVED CUSTOM EXAMPLES LIST
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(10.dp))
                    .border(1.5.dp, QaidaDesign.FrameBlack, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Saved Custom Board (${savedCards.size})", "محفوظ شدہ مثالیں (${savedCards.size})"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = QaidaDesign.InkBlack
                    )
                    if (savedCards.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    boardRequest = BoardLaunch(
                                        takhti = customTakhti.copy(cards = savedCards),
                                        cards = savedCards,
                                        startHorizontal = true,
                                        label = "Saved_Custom"
                                    )
                                },
                                border = BorderStroke(1.dp, QaidaDesign.EmeraldDeep),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(tr("Board", "بورڈ"), color = QaidaDesign.EmeraldDeep, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                enabled = !isExporting,
                                onClick = {
                                    isExporting = true
                                    val okMsg = if (lang == AppLanguage.URDU) "ویڈیو تیار ہے!" else "Custom Qaida MP4 ready!"
                                    scope.launch {
                                        val res = QaidaVideoExporter.exportTakhtiVideoFile(
                                            context = context,
                                            takhti = customTakhti.copy(cards = savedCards),
                                            cards = savedCards,
                                            filterLabel = "Custom",
                                            instituteProfile = instituteProfile,
                                            hideHints = QaidaCustomStore.loadHideHints(context)
                                        )
                                        isExporting = false
                                        res.fold(
                                            onSuccess = { file ->
                                                QaidaVideoExporter.shareQaidaVideo(
                                                    context = context,
                                                    videoFile = file,
                                                    takhti = customTakhti,
                                                    filterLabel = "Custom",
                                                    cardCount = savedCards.size.coerceAtMost(12),
                                                    instituteProfile = instituteProfile
                                                )
                                                onEmitMessage(okMsg)
                                            },
                                            onFailure = { e -> onEmitMessage("Export failed: ${e.message}") }
                                        )
                                    }
                                }
                            ) {
                                if (isExporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Movie, contentDescription = "Share MP4", tint = QaidaDesign.InkBlack)
                                }
                            }
                        }
                    }
                }

                if (savedCards.isEmpty()) {
                    Text(
                        text = tr(
                            "Type any word above and tap Save to keep it ready for class.",
                            "اوپر کوئی مثال ٹائپ کریں اور محفوظ کریں — کلاس میں فوراً کام آئے گی۔"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = QaidaDesign.InkCharcoal
                    )
                } else {
                    savedCards.forEachIndexed { idx, card ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(QaidaDesign.PaperBg, RoundedCornerShape(8.dp))
                                .border(1.dp, QaidaDesign.FrameBlack, RoundedCornerShape(8.dp))
                                .clickable {
                                    boardRequest = BoardLaunch(
                                        takhti = customTakhti.copy(cards = savedCards),
                                        cards = savedCards,
                                        initialIndex = idx,
                                        startHorizontal = true,
                                        label = "Custom"
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    val updated = savedCards.filterNot { it.id == card.id }
                                    savedCards = updated
                                    QaidaCustomStore.saveAll(context, updated)
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFDC2626))
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = QaidaDesign.toQaidaPrintScript(card.arabic),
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
                                    color = QaidaDesign.InkBlack,
                                    textAlign = TextAlign.End
                                )
                                if (card.soundRoman.isNotBlank() && card.soundRoman != "Ustad Board") {
                                    Text(
                                        text = card.soundRoman,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QaidaDesign.EmeraldDeep
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    val launch = boardRequest
    if (launch != null && launch.cards.isNotEmpty()) {
        QaidaClassBoardModal(
            takhti = launch.takhti,
            cards = launch.cards,
            initialIndex = launch.initialIndex,
            filterLabel = launch.label,
            instituteProfile = instituteProfile,
            onEmitMessage = onEmitMessage,
            startInHorizontalBoard = launch.startHorizontal,
            onDismiss = { boardRequest = null }
        )
    }
}

@Composable
private fun ArabicPhoneKeyRow(
    keys: List<String>,
    autoMarkPreview: String,
    onKey: (String) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            keys.forEach { ch ->
                val shown = if (autoMarkPreview.isNotEmpty() && ch != "ا") "$ch$autoMarkPreview" else ch
                PhoneKeyCap(
                    label = shown,
                    modifier = Modifier.weight(1f),
                    onClick = { onKey(ch) }
                )
            }
        }
    }
}

@Composable
private fun PhoneKeyCap(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(6.dp),
        shadowElevation = 1.dp,
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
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
                maxLines = 1
            )
        }
    }
}

private data class BoardLaunch(
    val takhti: QaidaTakhti,
    val cards: List<QaidaCardItem>,
    val initialIndex: Int = 0,
    val startHorizontal: Boolean = false,
    val label: String = "Custom"
)
