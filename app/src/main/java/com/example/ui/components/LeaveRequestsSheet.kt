package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LeaveRequestStatus
import com.example.data.remote.LeaveRequest
import com.example.data.remote.Student
import com.example.ui.i18n.tr
import com.example.util.DateUtils
import java.time.LocalDate

/**
 * Parent Leave Request / Approved Chhutti Register:
 * Ustad logs approved leave dates once so those days automatically show as Leave (not Absent).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveRequestsSheet(
    students: List<Student>,
    leaveRequests: List<LeaveRequest>,
    onAddLeaveRequest: (
        studentId: String,
        startDateIso: String,
        endDateIso: String,
        reason: String,
        autoSyncAttendance: Boolean,
        dateRangeList: List<String>
    ) -> Unit,
    onUpdateStatus: (String, LeaveRequestStatus) -> Unit,
    onDeleteLeave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val studentsById = remember(students) { students.associateBy { it.id } }
    var showForm by remember { mutableStateOf(leaveRequests.isEmpty()) }

    var selectedStudentId by remember { mutableStateOf(students.firstOrNull()?.id ?: "") }
    var startOffsetDays by remember { mutableIntStateOf(0) }
    var durationDays by remember { mutableIntStateOf(1) }
    var reason by remember { mutableStateOf("Sick leave") }
    var autoSync by remember { mutableStateOf(true) }

    val startDate = remember(startOffsetDays) { LocalDate.now().plusDays(startOffsetDays.toLong()) }
    val endDate = remember(startDate, durationDays) { startDate.plusDays((durationDays - 1).coerceAtLeast(0).toLong()) }

    val presets = listOf("Sick leave", "Family event", "Out of town", "Urgent work")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = Color(0xFFDBEAFE), modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = Color(0xFF1D4ED8))
                        }
                    }
                    Column {
                        Text(
                            tr("Parent Leave Register", "چھٹی رجسٹر (Approved Leave)"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            tr("Auto-marks Leave without hurting attendance", "منظور شدہ چھٹی پر غیر حاضر نہیں لگے گا"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                }
            }

            if (!showForm) {
                Button(
                    onClick = { showForm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_leave_request_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Add Approved Leave", "نئی چھٹی درج کریں"))
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(tr("Select Student", "طالب علم منتخب کریں"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            students.forEach { stu ->
                                FilterChip(
                                    selected = selectedStudentId == stu.id,
                                    onClick = { selectedStudentId = stu.id },
                                    label = { Text("${stu.name} (${stu.rollNumber})", maxLines = 1) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Start Date", "شروع تاریخ"), style = MaterialTheme.typography.labelSmall)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { startOffsetDays -= 1 }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("-") }
                                    Text(
                                        DateUtils.formatShortDayMonth(startDate.toString()),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = { startOffsetDays += 1 }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("+") }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Days", "کتنے دن"), style = MaterialTheme.typography.labelSmall)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { durationDays = (durationDays - 1).coerceAtLeast(1) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("-") }
                                    Text(
                                        "$durationDays d",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = { durationDays = (durationDays + 1).coerceAtMost(30) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("+") }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { preset ->
                                FilterChip(
                                    selected = reason == preset,
                                    onClick = { reason = preset },
                                    label = { Text(preset, maxLines = 1) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text(tr("Reason / Parent Note", "وجہ / والدین کا نوٹ")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = autoSync, onCheckedChange = { autoSync = it })
                            Text(
                                tr("Auto-mark Leave on empty attendance dates", "خالی دنوں میں خود بخود Leave مارک کریں"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (leaveRequests.isNotEmpty()) {
                                OutlinedButton(onClick = { showForm = false }, modifier = Modifier.weight(1f)) {
                                    Text(tr("Cancel", "منسوخ"))
                                }
                            }
                            Button(
                                enabled = selectedStudentId.isNotBlank() && reason.isNotBlank(),
                                onClick = {
                                    val dates = (0 until durationDays).map { startDate.plusDays(it.toLong()).toString() }
                                    onAddLeaveRequest(
                                        selectedStudentId,
                                        startDate.toString(),
                                        endDate.toString(),
                                        reason.trim(),
                                        autoSync,
                                        dates
                                    )
                                    showForm = false
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("save_leave_request_btn")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Save Leave", "چھٹی محفوظ کریں"))
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(leaveRequests, key = { it.id }) { req ->
                    val stu = studentsById[req.studentId]
                    val st = LeaveRequestStatus.fromCode(req.status)
                    val bg = when (st) {
                        LeaveRequestStatus.APPROVED -> Color(0xFFD1FAE5)
                        LeaveRequestStatus.PENDING -> Color(0xFFFEF3C7)
                        LeaveRequestStatus.CANCELLED -> Color(0xFFFEE2E2)
                    }
                    val fg = when (st) {
                        LeaveRequestStatus.APPROVED -> Color(0xFF065F46)
                        LeaveRequestStatus.PENDING -> Color(0xFF92400E)
                        LeaveRequestStatus.CANCELLED -> Color(0xFF991B1B)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (stu != null) {
                                StudentAvatar(
                                    name = stu.name,
                                    colorIndex = stu.avatarColorIndex,
                                    size = 38.dp,
                                    photoThumb = stu.photoThumb
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stu?.name ?: "Student",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${DateUtils.formatShortDayMonth(req.startDateIso)} – ${DateUtils.formatShortDayMonth(req.endDateIso)} • ${req.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = bg
                                ) {
                                    Text(
                                        tr(st.labelEn, st.labelUr),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (st != LeaveRequestStatus.APPROVED) {
                                IconButton(onClick = { onUpdateStatus(req.id, LeaveRequestStatus.APPROVED) }) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Approve", tint = Color(0xFF059669))
                                }
                            }
                            IconButton(onClick = { onDeleteLeave(req.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
