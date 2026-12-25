package com.example.ui.components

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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.model.LessonStatus
import com.example.data.remote.LessonProgress
import com.example.data.remote.Student
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ParentShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SabaqTrackerSheet(
    students: List<Student>,
    lessons: List<LessonProgress>,
    availableClasses: List<String>,
    instituteProfile: InstituteProfile,
    onAddLesson: (
        studentId: String,
        subject: String,
        currentLesson: String,
        status: LessonStatus,
        notes: String
    ) -> Unit,
    onUpdateLessonStatus: (String, LessonStatus) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var selectedClass by remember { mutableStateOf<String?>(null) }
    var selectedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var subject by remember { mutableStateOf("Quran / Qaida") }
    var currentLesson by remember { mutableStateOf("") }
    var lessonStatus by remember { mutableStateOf(LessonStatus.IN_PROGRESS) }
    var notes by remember { mutableStateOf("") }

    val filteredStudents = remember(students, selectedClass) {
        if (selectedClass == null) students else students.filter { it.className == selectedClass }
    }
    val studentMap = remember(students) { students.associateBy { it.id } }
    val filteredLessons = remember(lessons, selectedClass, studentMap) {
        if (selectedClass == null) lessons else lessons.filter { studentMap[it.studentId]?.className == selectedClass }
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
            // Header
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
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = tr("Sabaq & Lesson Tracker", "سبق اور نصاب ٹریکر"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr(
                                "Track each student's Para, chapter & revision",
                                "ہر طالب علم کا پارہ، سبق اور دہرائی محفوظ رکھیں"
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

            if (availableClasses.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedClass == null,
                        onClick = { selectedClass = null },
                        label = { Text(tr("All Classes", "تمام کلاسز")) }
                    )
                    availableClasses.forEach { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = if (selectedClass == cls) null else cls },
                            label = { Text(cls) }
                        )
                    }
                }
            }

            if (filteredStudents.isEmpty()) {
                Text(
                    text = tr("Add students first to track Sabaq progress.", "سبق ریکارڈ کرنے کے لیے پہلے طلبہ شامل کریں۔"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Quick Add Sabaq Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr("Log Today's Sabaq / Lesson", "آج کا سبق درج کریں"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredStudents.forEach { st ->
                                FilterChip(
                                    selected = selectedStudent?.id == st.id,
                                    onClick = { selectedStudent = st },
                                    leadingIcon = {
                                        StudentAvatar(
                                            name = st.name,
                                            colorIndex = st.avatarColorIndex,
                                            size = 20.dp,
                                            photoThumb = st.photoThumb
                                        )
                                    },
                                    label = { Text(st.name) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = subject,
                            onValueChange = { if (it.length <= 80) subject = it },
                            label = { Text(tr("Subject / Book", "مضمون / کتاب")) },
                            placeholder = { Text(tr("e.g., Quran, Noorani Qaida, Maths", "مثلاً قرآن، نورانی قاعدہ، ریاضی")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = currentLesson,
                            onValueChange = { if (it.length <= 160) currentLesson = it },
                            label = { Text(tr("Current Sabaq / Chapter *", "موجودہ سبق / پارہ *")) },
                            placeholder = { Text(tr("e.g., Para 5 — Surah Al-Ma'idah (Ayat 1-15)", "مثلاً پارہ 5 — سورۃ المائدہ")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sabaq_lesson_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LessonStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = lessonStatus == st,
                                    onClick = { lessonStatus = st },
                                    label = { Text(st.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { if (it.length <= 240) notes = it },
                            label = { Text(tr("Teacher Note (Optional)", "استاد کی رائے (اختیاری)")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val st = selectedStudent ?: filteredStudents.firstOrNull() ?: return@Button
                                onAddLesson(st.id, subject.trim(), currentLesson.trim(), lessonStatus, notes.trim())
                                currentLesson = ""
                                notes = ""
                            },
                            enabled = currentLesson.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("save_sabaq_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Save Sabaq Entry", "سبق محفوظ کریں"))
                        }
                    }
                }
            }

            // Recent Sabaq Feed
            Text(
                text = tr("Recent Sabaq Progress (${filteredLessons.size})", "حالیہ سبق ریکارڈ (${filteredLessons.size})"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )

            if (filteredLessons.isEmpty()) {
                Text(
                    text = tr("No Sabaq entries recorded yet.", "ابھی کوئی سبق درج نہیں کیا گیا۔"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filteredLessons.take(30).forEach { entry ->
                    val student = studentMap[entry.studentId]
                    val stEnum = LessonStatus.fromCode(entry.status)
                    val nextStatus = when (stEnum) {
                        LessonStatus.IN_PROGRESS -> LessonStatus.COMPLETED
                        LessonStatus.COMPLETED -> LessonStatus.REVISION
                        LessonStatus.REVISION -> LessonStatus.IN_PROGRESS
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (student != null) {
                                    StudentAvatar(
                                        name = student.name,
                                        colorIndex = student.avatarColorIndex,
                                        size = 38.dp,
                                        photoThumb = student.photoThumb
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student?.name ?: tr("Student", "طالب علم"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.subject} • ${DateUtils.formatMediumDate(entry.dateIso)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    onClick = { onUpdateLessonStatus(entry.id, nextStatus) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = when (stEnum) {
                                        LessonStatus.COMPLETED -> ext.presentContainer
                                        LessonStatus.REVISION -> ext.lateContainer
                                        LessonStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Text(
                                        text = stEnum.localizedLabel(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = when (stEnum) {
                                            LessonStatus.COMPLETED -> ext.onPresentContainer
                                            LessonStatus.REVISION -> ext.onLateContainer
                                            LessonStatus.IN_PROGRESS -> MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = entry.currentLesson,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            if (entry.notes.isNotBlank()) {
                                Text(
                                    text = entry.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (student != null) {
                                    val sabaqShareLang = com.example.ui.i18n.LocalAppLanguage.current
                                    FilledTonalButton(
                                        onClick = {
                                            ParentShareHelper.shareLessonProgressToParent(
                                                context = context,
                                                student = student,
                                                lesson = entry,
                                                instituteProfile = instituteProfile,
                                                language = sabaqShareLang
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr("WhatsApp Parent", "والدین کو بھیجیں"), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteLesson(entry.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = tr("Delete", "حذف کریں"),
                                        tint = ext.absent,
                                        modifier = Modifier.size(18.dp)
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
