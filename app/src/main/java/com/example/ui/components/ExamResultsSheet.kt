package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.remote.ExamRecord
import com.example.data.remote.Student
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ExamResultPdfGenerator
import com.example.util.ParentShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultsSheet(
    exams: List<ExamRecord>,
    students: List<Student>,
    availableClasses: List<String>,
    instituteProfile: InstituteProfile,
    onSaveExam: (
        id: String,
        title: String,
        subject: String,
        className: String,
        dateIso: String,
        maxMarks: Int,
        passMarks: Int,
        scores: Map<String, Int>
    ) -> Unit,
    onDeleteExam: (String) -> Unit,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingExam by remember { mutableStateOf<ExamRecord?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var viewingExamId by remember { mutableStateOf<String?>(null) }
    var pdfExportExam by remember { mutableStateOf<ExamRecord?>(null) }

    val activeExam = exams.firstOrNull { it.id == viewingExamId }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val exam = pdfExportExam ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ExamResultPdfGenerator.writeExamResultPdf(
                            outputStream = out,
                            exam = exam,
                            students = students,
                            profile = instituteProfile
                        )
                    } ?: error("Unable to open PDF output.")
                }
            }
            res.onSuccess { onEmitMessage("Exam Result Sheet PDF saved!") }
                .onFailure { err -> onEmitMessage("Save failed: ${err.message ?: "Error"}") }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                isCreatingNew || editingExam != null -> {
                    ExamEditorContent(
                        initialExam = editingExam,
                        students = students,
                        availableClasses = availableClasses,
                        onBack = {
                            isCreatingNew = false
                            editingExam = null
                        },
                        onSave = { id, title, subject, cls, dateIso, maxM, passM, scores ->
                            onSaveExam(id, title, subject, cls, dateIso, maxM, passM, scores)
                            isCreatingNew = false
                            editingExam = null
                        }
                    )
                }

                activeExam != null -> {
                    val ranked = remember(activeExam, students) {
                        ExamResultPdfGenerator.computeRankedEntries(activeExam, students)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { viewingExamId = null }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeExam.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeExam.subject} • ${activeExam.className} • ${DateUtils.formatMediumDate(activeExam.dateIso)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingExam = activeExam }) {
                            Icon(Icons.Rounded.Edit, contentDescription = tr("Edit Marks", "نمبر ترمیم کریں"))
                        }
                        IconButton(onClick = {
                            onDeleteExam(activeExam.id)
                            viewingExamId = null
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = tr("Delete", "حذف کریں"), tint = ext.absent)
                        }
                    }

                    // PDF Save & Share buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                pdfExportExam = activeExam
                                val slug = activeExam.title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "result" }
                                savePdfLauncher.launch("haajiri-result-$slug.pdf")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_exam_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Save PDF", "PDF محفوظ کریں"))
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        ParentShareHelper.shareExamResultPdf(
                                            context = context,
                                            exam = activeExam,
                                            students = students,
                                            instituteProfile = instituteProfile
                                        )
                                    }
                                    res.onFailure { onEmitMessage("Share failed: ${it.message ?: "Error"}") }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("share_exam_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Share Sheet", "شیٹ شیئر کریں"))
                        }
                    }

                    if (ranked.isEmpty()) {
                        Text(
                            text = tr(
                                "No marks recorded yet. Tap the edit icon to enter student scores.",
                                "ابھی کوئی نمبر درج نہیں کیے گئے۔ نمبر درج کرنے کے لیے ترمیم بٹن دبائیں۔"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ranked.forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    1.dp,
                                    if (entry.rank <= 3) Color(0xFFF59E0B).copy(alpha = 0.55f) else ext.cardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (entry.rank <= 3) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "#${entry.rank}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (entry.rank <= 3) Color(0xFFB45309) else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                    StudentAvatar(
                                        name = entry.student.name,
                                        colorIndex = entry.student.avatarColorIndex,
                                        size = 38.dp,
                                        photoThumb = entry.student.photoThumb
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.student.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${entry.marks}/${entry.maxMarks} (${entry.percentage}%) • ${tr("Grade", "گریڈ")} ${entry.grade}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (entry.passed) ext.present else ext.absent
                                        )
                                    }
                                    val examShareLang = com.example.ui.i18n.LocalAppLanguage.current
                                    FilledTonalButton(
                                        onClick = {
                                            ParentShareHelper.shareStudentExamResultToParent(
                                                context = context,
                                                student = entry.student,
                                                exam = activeExam,
                                                obtainedMarks = entry.marks,
                                                rank = entry.rank,
                                                totalStudents = ranked.size,
                                                instituteProfile = instituteProfile,
                                                language = examShareLang
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr("Parent", "والدین"), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Exams List View
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Grading,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = tr("Exams & Result Sheets", "امتحانات اور رزلٹ شیٹ"),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = tr(
                                        "Auto-rank, grades, PDF sheet & WhatsApp result",
                                        "خودکار پوزیشن، گریڈ، PDF اور واٹس ایپ رزلٹ"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                        }
                    }

                    Button(
                        onClick = { isCreatingNew = true },
                        enabled = students.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("create_new_exam_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("New Exam / Class Test", "نیا امتحان / ٹیسٹ بنائیں"))
                    }

                    if (exams.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    "No exams yet. Create a test to enter marks for all students on one screen and generate ranked PDF sheets.",
                                    "ابھی کوئی امتحان نہیں ہے۔ ایک اسکرین پر تمام طلبہ کے نمبر درج کرنے اور پوزیشن والی PDF شیٹ بنانے کے لیے نیا امتحان بنائیں۔"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        exams.forEach { exam ->
                            val rankedCount = exam.scores.size
                            Surface(
                                onClick = { viewingExamId = exam.id },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exam.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${exam.subject} • ${exam.className} • ${DateUtils.formatMediumDate(exam.dateIso)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${tr("Max", "کل نمبر")}: ${exam.maxMarks} • ${tr("Graded", "نمبر درج")}: $rankedCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { viewingExamId = exam.id },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(tr("Results", "رزلٹ"), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamEditorContent(
    initialExam: ExamRecord?,
    students: List<Student>,
    availableClasses: List<String>,
    onBack: () -> Unit,
    onSave: (
        id: String,
        title: String,
        subject: String,
        className: String,
        dateIso: String,
        maxMarks: Int,
        passMarks: Int,
        scores: Map<String, Int>
    ) -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    var title by remember(initialExam) { mutableStateOf(initialExam?.title ?: "") }
    var subject by remember(initialExam) { mutableStateOf(initialExam?.subject ?: "") }
    var selectedClass by remember(initialExam) { mutableStateOf(initialExam?.className ?: "All Classes") }
    var maxMarksText by remember(initialExam) { mutableStateOf((initialExam?.maxMarks ?: 100).toString()) }
    var passMarksText by remember(initialExam) { mutableStateOf((initialExam?.passMarks ?: 35).toString()) }
    val dateIso = remember(initialExam) { initialExam?.dateIso?.ifBlank { DateUtils.todayIso() } ?: DateUtils.todayIso() }

    val scoreInputs = remember(initialExam) {
        mutableStateMapOf<String, String>().apply {
            initialExam?.scores?.forEach { (sid, score) -> put(sid, score.toString()) }
        }
    }

    val targetStudents = remember(students, selectedClass) {
        if (selectedClass == "All Classes") students else students.filter { it.className == selectedClass }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = tr("Back", "واپس"))
        }
        Text(
            text = if (initialExam == null) tr("New Exam / Test", "نیا امتحان / ٹیسٹ") else tr("Edit Exam Marks", "امتحان کے نمبر ترمیم کریں"),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
    }

    OutlinedTextField(
        value = title,
        onValueChange = { if (it.length <= 100) title = it },
        label = { Text(tr("Exam Title *", "امتحان کا نام *")) },
        placeholder = { Text(tr("e.g., Monthly Test / Term 1", "مثلاً ماہانہ ٹیسٹ / ششماہی")) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_title_input")
    )

    OutlinedTextField(
        value = subject,
        onValueChange = { if (it.length <= 80) subject = it },
        label = { Text(tr("Subject *", "مضمون *")) },
        placeholder = { Text(tr("e.g., Quran / Urdu / Maths", "مثلاً قرآن / اردو / ریاضی")) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_subject_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = maxMarksText,
            onValueChange = { maxMarksText = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text(tr("Max Marks", "کل نمبر")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = passMarksText,
            onValueChange = { passMarksText = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text(tr("Pass Marks", "پاس نمبر")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f)
        )
    }

    if (availableClasses.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedClass == "All Classes",
                onClick = { selectedClass = "All Classes" },
                label = { Text(tr("All Classes", "تمام کلاسز")) }
            )
            availableClasses.forEach { cls ->
                FilterChip(
                    selected = selectedClass == cls,
                    onClick = { selectedClass = cls },
                    label = { Text(cls) }
                )
            }
        }
    }

    Text(
        text = tr("Enter Marks (${targetStudents.size} students)", "نمبر درج کریں (${targetStudents.size} طلبہ)"),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    )

    val maxM = (maxMarksText.toIntOrNull() ?: 100).coerceIn(1, 1000)
    targetStudents.forEach { st ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentAvatar(name = st.name, colorIndex = st.avatarColorIndex, size = 36.dp, photoThumb = st.photoThumb)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = st.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "#${st.rollNumber} • ${st.className}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = scoreInputs[st.id] ?: "",
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        if (digits.isEmpty()) {
                            scoreInputs.remove(st.id)
                        } else {
                            val clamped = digits.toIntOrNull()?.coerceAtMost(maxM) ?: 0
                            scoreInputs[st.id] = clamped.toString()
                        }
                    },
                    placeholder = { Text("/$maxM") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.width(88.dp)
                )
            }
        }
    }

    Button(
        onClick = {
            val safeMax = (maxMarksText.toIntOrNull() ?: 100).coerceIn(1, 1000)
            val safePass = (passMarksText.toIntOrNull() ?: 35).coerceIn(0, safeMax)
            val parsedScores = scoreInputs.entries.mapNotNull { (sid, txt) ->
                txt.toIntOrNull()?.let { sid to it.coerceIn(0, safeMax) }
            }.toMap()
            onSave(
                initialExam?.id ?: "",
                title.trim(),
                subject.trim().ifBlank { "General" },
                selectedClass,
                dateIso,
                safeMax,
                safePass,
                parsedScores
            )
        },
        enabled = title.isNotBlank(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("save_exam_button")
    ) {
        Text(tr("Save Exam & Calculate Ranks", "امتحان محفوظ کریں اور پوزیشن نکالیں"))
    }
}
