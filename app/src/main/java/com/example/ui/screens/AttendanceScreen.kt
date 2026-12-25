package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.remote.Student
import com.example.ui.BulkAttendanceUndoSnapshot
import com.example.ui.HaajiriUiState
import com.example.ui.components.AttendanceNoteDialog
import com.example.ui.components.AttendancePillButton
import com.example.ui.components.EmptyHaajiriState
import com.example.ui.components.StatusCountChip
import com.example.ui.components.StudentAvatar
import com.example.ui.components.UstadHolidayDialog
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils

private val LeaveBlue = Color(0xFF0284C7)
private val LeaveBlueBg = Color(0xFFE0F2FE)

private enum class AttendanceSortOrder(val labelEn: String, val labelUr: String) {
    ROLL("Roll #", "رول نمبر"),
    NAME("Name", "نام"),
    PENDING_FIRST("Pending First", "باقی پہلے")
}

private enum class AttendanceQuickFilter(val labelEn: String, val labelUr: String) {
    ALL("All", "سب"),
    PENDING("Unmarked", "باقی"),
    ABSENT("Absent", "غیر حاضر")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    uiState: HaajiriUiState,
    bulkUndoSnapshot: BulkAttendanceUndoSnapshot?,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectClassFilter: (String?) -> Unit,
    onMarkStatus: (String, AttendanceStatus) -> Unit,
    onSaveAttendanceNote: (String, String) -> Unit,
    onMarkAllPresent: () -> Unit,
    onUndoBulkAttendance: () -> Unit,
    onDismissBulkUndo: () -> Unit,
    onResetDate: () -> Unit,
    onMarkHoliday: (String) -> Unit,
    onRemoveHoliday: () -> Unit,
    onConfirmSave: () -> Unit,
    onOpenAddStudent: () -> Unit,
    onOpenEditStudent: (Student) -> Unit,
    onDeleteSelectedStudents: (Set<String>) -> Unit,
    onShareStudentStatus: (Student, AttendanceStatus, String) -> Unit,
    onShareDailyAbsentList: (List<Pair<Student, String>>) -> Unit,
    onSelectSession: (AttendanceSession) -> Unit = {},
    onOpenQrScanner: () -> Unit = {},
    onOpenSwipeMode: () -> Unit = {},
    onOpenAudioRollCall: () -> Unit = {},
    onOpenLeaveRegister: () -> Unit = {},
    approvedLeaveCount: Int = 0,
    onDirectWhatsAppStudent: (Student, AttendanceStatus?, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val isToday = uiState.selectedAttendanceDateIso == uiState.todayIso
    val selectedHoliday = uiState.selectedDateHoliday
    val statusMap = uiState.selectedDateStatusMap
    val noteMap = uiState.selectedDateNoteMap
    val summary = uiState.selectedDateFilteredSummary
    val availableClasses = uiState.availableClasses

    var sortOrder by remember { mutableStateOf(AttendanceSortOrder.ROLL) }
    var quickFilter by remember { mutableStateOf(AttendanceQuickFilter.ALL) }
    val students = remember(uiState.filteredAttendanceStudents, sortOrder, quickFilter, statusMap) {
        val filtered = when (quickFilter) {
            AttendanceQuickFilter.ALL -> uiState.filteredAttendanceStudents
            AttendanceQuickFilter.PENDING -> uiState.filteredAttendanceStudents.filter { it.id !in statusMap }
            AttendanceQuickFilter.ABSENT -> uiState.filteredAttendanceStudents.filter { statusMap[it.id] == AttendanceStatus.ABSENT }
        }
        when (sortOrder) {
            AttendanceSortOrder.ROLL -> filtered
            AttendanceSortOrder.NAME -> filtered.sortedBy { it.name.lowercase() }
            AttendanceSortOrder.PENDING_FIRST -> filtered.sortedWith(
                compareBy<Student> { it.id in statusMap }.thenBy { it.rollNumber.lowercase() }.thenBy { it.name.lowercase() }
            )
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showHolidayDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedStudentIds by remember { mutableStateOf(emptySet<String>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var noteEditingStudent by remember { mutableStateOf<Student?>(null) }

    // Keep selected IDs in sync with currently existing students
    LaunchedEffect(uiState.students) {
        val validIds = uiState.students.map { it.id }.toHashSet()
        selectedStudentIds = selectedStudentIds.filter { it in validIds }.toSet()
        if (uiState.students.isEmpty()) {
            isSelectionMode = false
        }
    }

    fun toggleStudentSelected(studentId: String) {
        selectedStudentIds = if (studentId in selectedStudentIds) {
            selectedStudentIds - studentId
        } else {
            selectedStudentIds + studentId
        }
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedStudentIds = emptySet()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Date Picker Bar + Holiday & Multi-Select Buttons
            item(key = "attendance_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Daily Attendance", "روزانہ حاضری"),
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = if (isSelectionMode) {
                                    tr("Select students to delete in bulk", "ایک ساتھ حذف کرنے کے لیے طلبہ منتخب کریں")
                                } else {
                                    tr("Tap P, A, L, or LV — or mark a holiday", "ح، غ، ت یا ر پر ٹیپ کریں — یا تعطیل لگائیں")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isToday && !isSelectionMode) {
                                TextButton(
                                    onClick = { onSelectDate(uiState.todayIso) },
                                    modifier = Modifier.testTag("jump_today_button")
                                ) {
                                    Text(tr("Today", "آج"))
                                }
                            }
                            if (students.isNotEmpty() && selectedHoliday == null) {
                                OutlinedButton(
                                    onClick = {
                                        if (isSelectionMode) exitSelectionMode() else isSelectionMode = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("toggle_select_students_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSelectionMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                                        contentDescription = if (isSelectionMode) "Cancel selection" else "Select students",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isSelectionMode) tr("Done", "مکمل") else tr("Select", "انتخاب"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            if (!isSelectionMode) {
                                FilledTonalButton(
                                    onClick = { showHolidayDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("holiday_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventBusy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (selectedHoliday != null) tr("Edit Holiday", "تعطیل ترمیم") else tr("Holiday", "تعطیل"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    if (isSelectionMode && selectedHoliday == null) {
                        val allVisibleSelected = students.isNotEmpty() && students.all { it.id in selectedStudentIds }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.absentContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, ext.absent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_selection_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("${selectedStudentIds.size} selected", "${selectedStudentIds.size} منتخب"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.onAbsentContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(
                                        onClick = {
                                            selectedStudentIds = if (allVisibleSelected) {
                                                selectedStudentIds - students.map { it.id }.toSet()
                                            } else {
                                                selectedStudentIds + students.map { it.id }
                                            }
                                        },
                                        modifier = Modifier.testTag("select_all_students_button")
                                    ) {
                                        Text(
                                            text = if (allVisibleSelected) tr("Deselect All", "سب ہٹائیں") else tr("Select All", "سب منتخب"),
                                            color = ext.absent
                                        )
                                    }
                                    TextButton(
                                        onClick = { exitSelectionMode() }
                                    ) {
                                        Text(tr("Cancel", "منسوخ"), color = ext.onAbsentContainer)
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftDate(-1) },
                                modifier = Modifier.testTag("prev_date_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous date"
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showDatePicker = true }
                                    .padding(vertical = 8.dp, horizontal = 8.dp)
                                    .testTag("date_picker_button"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Select date",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = DateUtils.formatFullDate(uiState.selectedAttendanceDateIso),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isToday) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = tr("TODAY", "آج"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onShiftDate(1) },
                                enabled = !isToday,
                                modifier = Modifier.testTag("next_date_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next date"
                                )
                            }
                        }
                    }

                    // Multi-Session Switcher (Morning / Main | Evening | Extra / Subject)
                    if (selectedHoliday == null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AttendanceSession.entries.forEach { session ->
                                    val active = uiState.selectedAttendanceSession == session
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .clickable { onSelectSession(session) }
                                            .testTag("session_tab_${session.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = session.localizedShortLabel(lang),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // If Ustad declared Chutti for this date, show clean Holiday Banner instead of marking cards
            if (selectedHoliday != null) {
                item(key = "holiday_banner") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("selected_date_holiday_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventBusy,
                                    contentDescription = "Holiday declared",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = tr("Holiday", "تعطیل"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = selectedHoliday.reason.ifBlank { tr("Holiday declared by teacher", "استاد کی جانب سے تعطیل کا اعلان") },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = tr(
                                    "No student is marked absent on this date. Attendance % is unaffected.",
                                    "اس تاریخ کو کوئی طالب علم غیر حاضر شمار نہیں ہوگا۔ حاضری فیصد پر کوئی اثر نہیں پڑے گا۔"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showHolidayDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Text(tr("Edit Reason", "وجہ بدلیں"))
                                }
                                Button(
                                    onClick = onRemoveHoliday,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("cancel_holiday_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventAvailable,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Cancel Holiday", "تعطیل منسوخ"))
                                }
                            }
                        }
                    }
                }
            } else {
                // Search bar & Class Filter Chips
                item(key = "attendance_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.attendanceSearchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text(tr("Search name or roll number...", "نام یا رول نمبر تلاش کریں...")) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (uiState.attendanceSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = tr("Clear search", "تلاش صاف کریں"))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_search_input")
                        )

                        if (availableClasses.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = uiState.attendanceClassFilter == null,
                                    onClick = { onSelectClassFilter(null) },
                                    label = { Text(tr("All Students", "تمام طلبہ")) },
                                    modifier = Modifier.testTag("filter_all_students")
                                )
                                availableClasses.forEach { cls ->
                                    FilterChip(
                                        selected = uiState.attendanceClassFilter == cls,
                                        onClick = {
                                            onSelectClassFilter(if (uiState.attendanceClassFilter == cls) null else cls)
                                        },
                                        label = { Text(cls) }
                                    )
                                }
                            }
                        }

                        if (uiState.students.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("View:", "دکھائیں:"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AttendanceQuickFilter.entries.forEach { qf ->
                                    val countBadge = when (qf) {
                                        AttendanceQuickFilter.ALL -> uiState.filteredAttendanceStudents.size
                                        AttendanceQuickFilter.PENDING -> uiState.filteredAttendanceStudents.count { it.id !in statusMap }
                                        AttendanceQuickFilter.ABSENT -> uiState.filteredAttendanceStudents.count { statusMap[it.id] == AttendanceStatus.ABSENT }
                                    }
                                    FilterChip(
                                        selected = quickFilter == qf,
                                        onClick = { quickFilter = qf },
                                        label = {
                                            Text(
                                                "${tr(qf.labelEn, qf.labelUr)} ($countBadge)",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag("quick_filter_${qf.name.lowercase()}")
                                    )
                                }
                                Text(
                                    text = tr("Sort:", "ترتیب:"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AttendanceSortOrder.entries.forEach { order ->
                                    FilterChip(
                                        selected = sortOrder == order,
                                        onClick = { sortOrder = order },
                                        label = { Text(tr(order.labelEn, order.labelUr), style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("sort_${order.name.lowercase()}")
                                    )
                                }
                                FilterChip(
                                    selected = approvedLeaveCount > 0,
                                    onClick = onOpenLeaveRegister,
                                    leadingIcon = {
                                        Icon(Icons.Rounded.EventBusy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = {
                                        Text(
                                            if (approvedLeaveCount > 0) "${tr("Leaves", "چھٹی")} ($approvedLeaveCount)"
                                            else tr("Leave Register", "چھٹی رجسٹر"),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("attendance_leave_register_chip")
                                )
                            }
                        }
                    }
                }

                // Bulk Actions & Live Counter Card
                if (students.isNotEmpty()) {
                    item(key = "attendance_bulk_actions") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusCountChip(
                                        label = tr("Present", "حاضر"),
                                        count = summary.present,
                                        containerColor = ext.presentContainer,
                                        contentColor = ext.onPresentContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusCountChip(
                                        label = tr("Absent", "غیر حاضر"),
                                        count = summary.absent,
                                        containerColor = ext.absentContainer,
                                        contentColor = ext.onAbsentContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusCountChip(
                                        label = tr("Late", "تاخیر"),
                                        count = summary.late,
                                        containerColor = ext.lateContainer,
                                        contentColor = ext.onLateContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (summary.leave > 0) {
                                        StatusCountChip(
                                            label = tr("Leave", "رخصت"),
                                            count = summary.leave,
                                            containerColor = LeaveBlueBg,
                                            contentColor = LeaveBlue,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onMarkAllPresent,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("mark_all_present_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Mark All Present", "سب حاضر کریں"), style = MaterialTheme.typography.labelMedium)
                                    }

                                    OutlinedButton(
                                        onClick = onResetDate,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(42.dp)
                                            .testTag("reset_attendance_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr("Reset", "ری سیٹ"), style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onOpenQrScanner,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("attendance_open_qr_scanner_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.QrCodeScanner,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("QR Scan", "کیو آر اسکین"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }

                                    FilledTonalButton(
                                        onClick = onOpenSwipeMode,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("attendance_open_swipe_mode_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Swipe,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("Swipe Mode", "سوائپ حاضری"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }

                                if (summary.absent > 0) {
                                    val absentPairs = students
                                        .filter { statusMap[it.id] == AttendanceStatus.ABSENT }
                                        .map { it to noteMap[it.id].orEmpty() }
                                    FilledTonalButton(
                                        onClick = { onShareDailyAbsentList(absentPairs) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .testTag("share_daily_absent_list_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tr("Share Absent List (${absentPairs.size})", "غیر حاضر فہرست شیئر کریں (${absentPairs.size})"),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Instant Undo Banner for Mark All Present / Reset
                val activeUndo = bulkUndoSnapshot?.takeIf {
                    it.dateIso == uiState.selectedAttendanceDateIso &&
                        it.session == uiState.selectedAttendanceSession
                }
                item(key = "attendance_undo_banner") {
                    AnimatedVisibility(visible = activeUndo != null) {
                        if (activeUndo != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.inverseSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_undo_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeUndo.label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.inverseOnSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    TextButton(
                                        onClick = onUndoBulkAttendance,
                                        modifier = Modifier.testTag("bulk_undo_action_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Undo,
                                            contentDescription = "Undo",
                                            tint = MaterialTheme.colorScheme.inversePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = tr("Undo", "واپس کریں"),
                                            color = MaterialTheme.colorScheme.inversePrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismissBulkUndo,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss undo",
                                            tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.75f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Student List or Empty State
                if (uiState.students.isEmpty()) {
                    item(key = "attendance_empty") {
                        EmptyHaajiriState(
                            title = tr("No Students Yet", "ابھی کوئی طالب علم نہیں"),
                            subtitle = tr(
                                "Add students (with Camera or Gallery photo!) to your class roster to start taking daily attendance.",
                                "روزانہ حاضری شروع کرنے کے لیے اپنی کلاس میں طلبہ شامل کریں۔"
                            ),
                            primaryActionLabel = tr("+ Add First Student", "+ پہلا طالب علم شامل کریں"),
                            onPrimaryAction = onOpenAddStudent
                        )
                    }
                } else if (students.isEmpty()) {
                    item(key = "attendance_no_matches") {
                        EmptyHaajiriState(
                            title = tr("No Matching Students", "کوئی طالب علم نہیں ملا"),
                            subtitle = tr("Try clearing your search or switching class filters.", "تلاش صاف کریں یا کلاس فلٹر تبدیل کریں۔"),
                            primaryActionLabel = tr("Clear Filters", "فلٹر صاف کریں"),
                            onPrimaryAction = {
                                onSearchChange("")
                                onSelectClassFilter(null)
                            }
                        )
                    }
                } else {
                    items(items = students, key = { it.id }) { student ->
                        val currentStatus = statusMap[student.id]
                        val currentNote = noteMap[student.id].orEmpty()
                        val isSelected = student.id in selectedStudentIds
                        StudentAttendanceCard(
                            student = student,
                            selectedStatus = currentStatus,
                            dailyNote = currentNote,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onToggleSelect = { toggleStudentSelected(student.id) },
                            onLongPressSelect = {
                                if (!isSelectionMode) {
                                    isSelectionMode = true
                                }
                                toggleStudentSelected(student.id)
                            },
                            onSelectStatus = { onMarkStatus(student.id, it) },
                            onEditStudent = { onOpenEditStudent(student) },
                            onEditNote = { noteEditingStudent = student },
                            onNotifyParent = {
                                val st = currentStatus ?: AttendanceStatus.ABSENT
                                onShareStudentStatus(student, st, currentNote)
                            },
                            onDirectWhatsApp = {
                                onDirectWhatsAppStudent(student, currentStatus, currentNote)
                            }
                        )
                    }
                }
            }
        }

        // Bottom Floating Save / Bulk Delete Bar + Add Student FAB
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode && selectedHoliday == null) {
                Button(
                    onClick = { showBulkDeleteConfirm = true },
                    enabled = selectedStudentIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("bulk_delete_students_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedStudentIds.isEmpty()) {
                            tr("Select Students to Delete", "حذف کرنے کے لیے طلبہ منتخب کریں")
                        } else {
                            tr("Delete Selected (${selectedStudentIds.size})", "منتخب حذف کریں (${selectedStudentIds.size})")
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else if (students.isNotEmpty() && selectedHoliday == null) {
                Button(
                    onClick = onConfirmSave,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("save_attendance_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Save Attendance", "حاضری محفوظ کریں"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            if (!isSelectionMode) {
                FloatingActionButton(
                    onClick = onOpenAddStudent,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("add_student_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = tr("Add New Student", "نیا طالب علم شامل کریں")
                    )
                }
            }
        }
    }

    if (showBulkDeleteConfirm && selectedStudentIds.isNotEmpty()) {
        val count = selectedStudentIds.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = tr("Delete $count Selected ${if (count == 1) "Student" else "Students"}?", "$count منتخب طلبہ حذف کریں؟"),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = tr(
                        "This will permanently remove the selected ${if (count == 1) "student" else "students"} and all of their attendance history from cloud storage.",
                        "یہ منتخب طلبہ اور ان کا تمام حاضری ریکارڈ مستقل طور پر کلاؤڈ سے حذف کر دے گا۔"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToDelete = selectedStudentIds
                        showBulkDeleteConfirm = false
                        exitSelectionMode()
                        onDeleteSelectedStudents(idsToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_bulk_delete_button")
                ) {
                    Text(tr("Delete ($count)", "حذف کریں ($count)"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        )
    }

    if (showHolidayDialog) {
        UstadHolidayDialog(
            dateIso = uiState.selectedAttendanceDateIso,
            initialReason = selectedHoliday?.reason ?: "",
            isEditingExisting = selectedHoliday != null,
            onDismiss = { showHolidayDialog = false },
            onConfirmHoliday = { reason ->
                showHolidayDialog = false
                onMarkHoliday(reason)
            },
            onRemoveHoliday = {
                showHolidayDialog = false
                onRemoveHoliday()
            }
        )
    }

    val noteTarget = noteEditingStudent
    if (noteTarget != null) {
        AttendanceNoteDialog(
            studentName = noteTarget.name,
            dateIso = uiState.selectedAttendanceDateIso,
            status = statusMap[noteTarget.id] ?: AttendanceStatus.ABSENT,
            initialNote = noteMap[noteTarget.id].orEmpty(),
            onDismiss = { noteEditingStudent = null },
            onSaveNote = { savedNote ->
                noteEditingStudent = null
                onSaveAttendanceNote(noteTarget.id, savedNote)
            }
        )
    }

    if (showDatePicker) {
        val todayMillis = remember(uiState.todayIso) { DateUtils.isoToUtcMillis(uiState.todayIso) }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoToUtcMillis(uiState.selectedAttendanceDateIso),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayMillis + 86_400_000L
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = DateUtils.utcMillisToIso(millis)
                            if (picked <= uiState.todayIso) {
                                onSelectDate(picked)
                            }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(tr("Select", "منتخب کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudentAttendanceCard(
    student: Student,
    selectedStatus: AttendanceStatus?,
    dailyNote: String,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onLongPressSelect: () -> Unit,
    onSelectStatus: (AttendanceStatus) -> Unit,
    onEditStudent: () -> Unit,
    onEditNote: () -> Unit,
    onNotifyParent: () -> Unit,
    onDirectWhatsApp: () -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    val borderColor = when {
        isSelectionMode && isSelected -> MaterialTheme.colorScheme.error
        selectedStatus == AttendanceStatus.PRESENT -> ext.present.copy(alpha = 0.45f)
        selectedStatus == AttendanceStatus.ABSENT -> ext.absent.copy(alpha = 0.45f)
        selectedStatus == AttendanceStatus.LATE -> ext.late.copy(alpha = 0.45f)
        selectedStatus == AttendanceStatus.LEAVE -> LeaveBlue.copy(alpha = 0.5f)
        else -> ext.cardBorder
    }
    val cardColor = if (isSelectionMode && isSelected) {
        ext.absentContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val showSubActions = !isSelectionMode && (
        selectedStatus == AttendanceStatus.ABSENT ||
            selectedStatus == AttendanceStatus.LATE ||
            selectedStatus == AttendanceStatus.LEAVE ||
            dailyNote.isNotBlank()
        )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(if (isSelectionMode && isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) onToggleSelect() else onEditStudent()
                },
                onLongClick = onLongPressSelect
            )
            .testTag("student_card_${student.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.testTag("select_student_checkbox_${student.id}")
                    )
                }

                StudentAvatar(
                    name = student.name,
                    colorIndex = student.avatarColorIndex,
                    size = 40.dp,
                    photoThumb = student.photoThumb
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isSelectionMode) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ${student.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "${tr("Roll", "رول")} #${student.rollNumber} • ${student.className}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ext.presentContainer)
                            .clickable(onClick = onDirectWhatsApp)
                            .testTag("direct_whatsapp_${student.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = "Direct WhatsApp message to ${student.name}'s parent",
                            tint = ext.present,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (!isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AttendancePillButton(
                        status = AttendanceStatus.PRESENT,
                        selected = selectedStatus == AttendanceStatus.PRESENT,
                        onClick = { onSelectStatus(AttendanceStatus.PRESENT) },
                        testTag = "pill_p_${student.id}",
                        modifier = Modifier.weight(1f)
                    )
                    AttendancePillButton(
                        status = AttendanceStatus.ABSENT,
                        selected = selectedStatus == AttendanceStatus.ABSENT,
                        onClick = { onSelectStatus(AttendanceStatus.ABSENT) },
                        testTag = "pill_a_${student.id}",
                        modifier = Modifier.weight(1f)
                    )
                    AttendancePillButton(
                        status = AttendanceStatus.LATE,
                        selected = selectedStatus == AttendanceStatus.LATE,
                        onClick = { onSelectStatus(AttendanceStatus.LATE) },
                        testTag = "pill_l_${student.id}",
                        modifier = Modifier.weight(1f)
                    )
                    AttendancePillButton(
                        status = AttendanceStatus.LEAVE,
                        selected = selectedStatus == AttendanceStatus.LEAVE,
                        onClick = { onSelectStatus(AttendanceStatus.LEAVE) },
                        testTag = "pill_lv_${student.id}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (showSubActions) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onEditNote)
                            .testTag("note_button_${student.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Attendance note",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = dailyNote.ifBlank { tr("Add reason / note...", "وجہ / نوٹ لکھیں...") },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dailyNote.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (selectedStatus == AttendanceStatus.ABSENT ||
                        selectedStatus == AttendanceStatus.LATE ||
                        selectedStatus == AttendanceStatus.LEAVE
                    ) {
                        val chipBg = when (selectedStatus) {
                            AttendanceStatus.ABSENT -> ext.absentContainer
                            AttendanceStatus.LEAVE -> LeaveBlueBg
                            else -> ext.lateContainer
                        }
                        val chipFg = when (selectedStatus) {
                            AttendanceStatus.ABSENT -> ext.onAbsentContainer
                            AttendanceStatus.LEAVE -> LeaveBlue
                            else -> ext.onLateContainer
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onNotifyParent)
                                .testTag("notify_parent_${student.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = "Notify parent",
                                    tint = chipFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr("Notify", "اطلاع دیں"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = chipFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
