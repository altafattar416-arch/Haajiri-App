package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.remote.DiaryEntry
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ParentShareHelper

/**
 * Ustad Daily Diary & Lesson Plan Sheet:
 * - Date switcher (< Today >) + All Dates toggle
 * - Structured daily log: Taught Today, Plan for Tomorrow, Homework
 * - 1-tap Share Diary to WhatsApp
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDiarySheet(
    entries: List<DiaryEntry>,
    availableClasses: List<String>,
    instituteProfile: InstituteProfile,
    onSaveDiary: (
        id: String,
        dateIso: String,
        className: String,
        subject: String,
        taughtToday: String,
        planTomorrow: String,
        homework: String
    ) -> Unit,
    onDeleteDiary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val context = LocalContext.current

    var selectedDateIso by remember { mutableStateOf(DateUtils.todayIso()) }
    var showAllDates by remember { mutableStateOf(false) }
    var selectedClass by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<DiaryEntry?>(null) }

    val filteredEntries = remember(entries, selectedDateIso, showAllDates, selectedClass) {
        entries.filter { entry ->
            val dateMatch = showAllDates || entry.dateIso == selectedDateIso
            val clsMatch = selectedClass == null || entry.className == selectedClass
            dateMatch && clsMatch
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
                .fillMaxHeight(0.92f)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                    Column {
                        Text(
                            text = tr("Ustad Daily Diary", "استاد کی روزانہ ڈائری"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr(
                                "Log what you taught today & plan tomorrow's lesson",
                                "آج کیا پڑھایا اور کل کیا پڑھانا ہے محفوظ رکھیں"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close daily diary")
                }
            }

            // Date Navigator + All History Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            showAllDates = false
                            selectedDateIso = DateUtils.addDays(selectedDateIso, -1)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                        }
                        Text(
                            text = if (showAllDates) {
                                tr("All Dates (${entries.size})", "تمام تاریخیں (${entries.size})")
                            } else {
                                DateUtils.formatMediumDate(selectedDateIso)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(onClick = {
                            showAllDates = false
                            selectedDateIso = DateUtils.addDays(selectedDateIso, 1)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                        }
                    }
                }
                FilterChip(
                    selected = showAllDates,
                    onClick = { showAllDates = !showAllDates },
                    label = { Text(tr("All", "سب")) }
                )
            }

            if (availableClasses.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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

            Button(
                onClick = {
                    editingEntry = null
                    showEditor = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_diary_entry_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("Write Today's Diary / Lesson Plan", "آج کی ڈائری / سبق پلان لکھیں"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = tr(
                                "No diary entry for this date yet.",
                                "اس تاریخ کی کوئی ڈائری ابھی محفوظ نہیں۔"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = filteredEntries, key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("diary_card_${entry.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.subject,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${entry.className} • ${DateUtils.formatMediumDate(entry.dateIso)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingEntry = entry
                                                showEditor = true
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit diary", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteDiary(entry.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete diary",
                                                tint = ext.absent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                DiaryFieldBlock(
                                    label = tr("Taught Today", "آج کیا پڑھایا"),
                                    content = entry.taughtToday,
                                    bg = ext.presentContainer.copy(alpha = 0.45f),
                                    accent = ext.onPresentContainer
                                )

                                if (entry.planTomorrow.isNotBlank()) {
                                    DiaryFieldBlock(
                                        label = tr("Tomorrow's Plan", "کل کا سبق پلان"),
                                        content = entry.planTomorrow,
                                        bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        accent = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                if (entry.homework.isNotBlank()) {
                                    DiaryFieldBlock(
                                        label = tr("Homework", "ہوم ورک"),
                                        content = entry.homework,
                                        bg = ext.lateContainer.copy(alpha = 0.55f),
                                        accent = ext.onLateContainer
                                    )
                                }

                                FilledTonalButton(
                                    onClick = {
                                        ParentShareHelper.shareDiaryEntryToWhatsApp(
                                            context = context,
                                            entry = entry,
                                            instituteProfile = instituteProfile
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxWidth().height(38.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Send,
                                        contentDescription = null,
                                        tint = Color(0xFF15803D),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Share Diary on WhatsApp", "ڈائری واٹس ایپ پر شیئر کریں"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        DiaryEntryDialog(
            initial = editingEntry,
            defaultDateIso = selectedDateIso,
            availableClasses = availableClasses,
            onDismiss = {
                showEditor = false
                editingEntry = null
            },
            onSave = { id, dateIso, cls, subject, taught, plan, hw ->
                onSaveDiary(id, dateIso, cls, subject, taught, plan, hw)
                selectedDateIso = dateIso
                showEditor = false
                editingEntry = null
            }
        )
    }
}

@Composable
private fun DiaryFieldBlock(
    label: String,
    content: String,
    bg: Color,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DiaryEntryDialog(
    initial: DiaryEntry?,
    defaultDateIso: String,
    availableClasses: List<String>,
    onDismiss: () -> Unit,
    onSave: (id: String, dateIso: String, cls: String, subject: String, taught: String, plan: String, hw: String) -> Unit
) {
    val dateIso = initial?.dateIso ?: defaultDateIso
    var className by remember(initial) {
        mutableStateOf(initial?.className ?: availableClasses.firstOrNull() ?: "All Classes")
    }
    var subject by remember(initial) { mutableStateOf(initial?.subject ?: "") }
    var taughtToday by remember(initial) { mutableStateOf(initial?.taughtToday ?: "") }
    var planTomorrow by remember(initial) { mutableStateOf(initial?.planTomorrow ?: "") }
    var homework by remember(initial) { mutableStateOf(initial?.homework ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    tr("New Daily Diary Entry", "نئی روزانہ ڈائری")
                } else {
                    tr("Edit Daily Diary Entry", "ڈائری میں ترمیم کریں")
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    text = DateUtils.formatFullDate(dateIso),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 100) subject = it },
                    label = { Text(tr("Subject *", "مضمون *")) },
                    placeholder = { Text(tr("e.g., Quran, Urdu, Science", "مثلاً: قرآن، اردو، دینیات")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = className,
                    onValueChange = { if (it.length <= 80) className = it },
                    label = { Text(tr("Class / Batch", "کلاس / بیچ")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (availableClasses.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = className == cls,
                                onClick = { className = cls },
                                label = { Text(cls) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = taughtToday,
                    onValueChange = { if (it.length <= 600) taughtToday = it },
                    label = { Text(tr("Taught Today *", "آج کیا پڑھایا *")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = planTomorrow,
                    onValueChange = { if (it.length <= 600) planTomorrow = it },
                    label = { Text(tr("Plan for Tomorrow (Optional)", "کل کیا پڑھانا ہے (اختیاری)")) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = homework,
                    onValueChange = { if (it.length <= 600) homework = it },
                    label = { Text(tr("Homework (Optional)", "ہوم ورک (اختیاری)")) },
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subject.isNotBlank() && taughtToday.isNotBlank()) {
                        onSave(
                            initial?.id ?: "",
                            dateIso,
                            className.ifBlank { "All Classes" },
                            subject,
                            taughtToday,
                            planTomorrow,
                            homework
                        )
                    }
                },
                enabled = subject.isNotBlank() && taughtToday.isNotBlank()
            ) {
                Text(tr("Save Diary", "محفوظ کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "منسوخ"))
            }
        }
    )
}
