package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.remote.TimetableEntry
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedWeekdayFull
import com.example.ui.i18n.localizedWeekdayShort
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ParentShareHelper
import java.util.Calendar

private fun todayDayOfWeekOneToSeven(): Int {
    val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return when (dow) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        else -> 7
    }
}

private fun parseMinutesFromLabel(timeStr: String): Int {
    val cleaned = timeStr.trim().uppercase()
    val isPm = cleaned.contains("PM")
    val isAm = cleaned.contains("AM")
    val digits = cleaned.replace(Regex("[^0-9:]"), "")
    val parts = digits.split(":")
    var h = parts.getOrNull(0)?.toIntOrNull() ?: 8
    val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    if (isPm && h in 1..11) h += 12
    if (isAm && h == 12) h = 0
    return (h.coerceIn(0, 23) * 60) + m
}

/**
 * Class Timetable / Weekly Schedule Sheet:
 * - Mon–Sun weekday strip (defaults to Today)
 * - Optional class filter
 * - Add / Edit / Delete class periods sorted chronologically
 * - 1-tap Share Day's Timetable to WhatsApp
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableSheet(
    entries: List<TimetableEntry>,
    availableClasses: List<String>,
    instituteProfile: InstituteProfile,
    onSaveEntry: (
        id: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        sortMinutes: Int,
        className: String,
        subject: String,
        note: String
    ) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var selectedDay by remember { mutableIntStateOf(todayDayOfWeekOneToSeven()) }
    var selectedClass by remember { mutableStateOf<String?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<TimetableEntry?>(null) }

    val dayEntries = remember(entries, selectedDay, selectedClass) {
        entries
            .filter { it.dayOfWeek == selectedDay && (selectedClass == null || it.className == selectedClass) }
            .sortedBy { it.sortMinutes }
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
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                    Column {
                        Text(
                            text = tr("Class Timetable", "کلاس ٹائم ٹیبل"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr(
                                "Weekly period & subject schedule",
                                "ہفتہ وار کلاسز اور اسباق کا شیڈول"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (dayEntries.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            ParentShareHelper.shareTimetableToWhatsApp(
                                context = context,
                                dayLabel = localizedWeekdayFull(selectedDay, lang),
                                entries = dayEntries,
                                instituteProfile = instituteProfile
                            )
                        },
                        modifier = Modifier.testTag("share_timetable_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share timetable",
                            tint = ext.present
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close timetable")
                }
            }

            // Weekday Selector Strip (Mon - Sun)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { day ->
                    val count = entries.count { it.dayOfWeek == day }
                    val label = if (count > 0) {
                        "${localizedWeekdayShort(day, lang)} ($count)"
                    } else {
                        localizedWeekdayShort(day, lang)
                    }
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { selectedDay = day },
                        label = { Text(label) },
                        modifier = Modifier.testTag("timetable_day_$day")
                    )
                }
            }

            // Optional Class Filter Chips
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

            // Add Period CTA
            Button(
                onClick = {
                    editingEntry = null
                    showEditorDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_timetable_period_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr(
                        "Add Period for ${localizedWeekdayFull(selectedDay, lang)}",
                        "${localizedWeekdayFull(selectedDay, lang)} کا نیا پیریڈ شامل کریں"
                    ),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Period List
            if (dayEntries.isEmpty()) {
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
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = tr(
                                "No periods scheduled for ${localizedWeekdayFull(selectedDay, lang)}",
                                "${localizedWeekdayFull(selectedDay, lang)} کے لیے کوئی پیریڈ مقرر نہیں"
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
                    items(items = dayEntries, key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timetable_item_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Time Pillar
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = entry.startTime,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = entry.endTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = entry.subject,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ext.presentContainer.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = entry.className,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = ext.onPresentContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (entry.note.isNotBlank()) {
                                        Text(
                                            text = entry.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        editingEntry = entry
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit period",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteEntry(entry.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete period",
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

    if (showEditorDialog) {
        TimetableEntryDialog(
            initial = editingEntry,
            defaultDay = selectedDay,
            availableClasses = availableClasses,
            onDismiss = {
                showEditorDialog = false
                editingEntry = null
            },
            onSave = { id, day, start, end, cls, subject, note ->
                onSaveEntry(id, day, start, end, parseMinutesFromLabel(start), cls, subject, note)
                selectedDay = day
                showEditorDialog = false
                editingEntry = null
            }
        )
    }
}

@Composable
private fun TimetableEntryDialog(
    initial: TimetableEntry?,
    defaultDay: Int,
    availableClasses: List<String>,
    onDismiss: () -> Unit,
    onSave: (id: String, day: Int, start: String, end: String, cls: String, subject: String, note: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var day by remember(initial, defaultDay) { mutableIntStateOf(initial?.dayOfWeek ?: defaultDay) }
    var startTime by remember(initial) { mutableStateOf(initial?.startTime ?: "08:00 AM") }
    var endTime by remember(initial) { mutableStateOf(initial?.endTime ?: "08:45 AM") }
    var className by remember(initial) {
        mutableStateOf(initial?.className ?: availableClasses.firstOrNull() ?: "All Classes")
    }
    var subject by remember(initial) { mutableStateOf(initial?.subject ?: "") }
    var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    tr("Add Class Period", "نیا پیریڈ شامل کریں")
                } else {
                    tr("Edit Class Period", "پیریڈ میں ترمیم کریں")
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    (1..7).forEach { d ->
                        FilterChip(
                            selected = day == d,
                            onClick = { day = d },
                            label = { Text(localizedWeekdayShort(d, lang)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStartPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${tr("Start", "شروع")}: $startTime", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { showEndPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${tr("End", "اختتام")}: $endTime", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 100) subject = it },
                    label = { Text(tr("Subject / Sabaq *", "مضمون / سبق *")) },
                    placeholder = { Text(tr("e.g., Quran Nazra / Tajweed / Maths", "مثلاً: قرآن ناظرہ / تجوید / اردو")) },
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
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text(tr("Room / Note (Optional)", "کمرہ / نوٹ (اختیاری)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subject.isNotBlank()) {
                        onSave(initial?.id ?: "", day, startTime, endTime, className.ifBlank { "All Classes" }, subject, note)
                    }
                },
                enabled = subject.isNotBlank()
            ) {
                Text(tr("Save", "محفوظ کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "منسوخ"))
            }
        }
    )

    if (showStartPicker) {
        val mins = parseMinutesFromLabel(startTime)
        ReminderTimePickerDialog(
            initialHour = mins / 60,
            initialMinute = mins % 60,
            onDismiss = { showStartPicker = false },
            onConfirm = { h, m ->
                startTime = DateUtils.formatTime12Hour(h, m)
                val endMins = ((h * 60) + m + 45).coerceAtMost(23 * 60 + 55)
                endTime = DateUtils.formatTime12Hour(endMins / 60, endMins % 60)
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        val mins = parseMinutesFromLabel(endTime)
        ReminderTimePickerDialog(
            initialHour = mins / 60,
            initialMinute = mins % 60,
            onDismiss = { showEndPicker = false },
            onConfirm = { h, m ->
                endTime = DateUtils.formatTime12Hour(h, m)
                showEndPicker = false
            }
        )
    }
}
