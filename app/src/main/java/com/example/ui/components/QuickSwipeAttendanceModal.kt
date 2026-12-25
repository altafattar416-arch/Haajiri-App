package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.remote.Student
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen Quick Roll Call / Swipe Mode deck:
 * - Drag RIGHT -> Present
 * - Drag LEFT  -> Absent
 * - Drag UP    -> Late
 * Also provides large 1-handed buttons and Undo Last Card for ultra-fast roll call.
 */
@Composable
fun QuickSwipeAttendanceModal(
    students: List<Student>,
    selectedDateIso: String,
    selectedSession: AttendanceSession,
    statusMap: Map<String, AttendanceStatus>,
    onMarkStatus: (String, AttendanceStatus) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    // Order unmarked students first so teacher finishes remaining students instantly
    val orderedDeck = remember(students) {
        val pending = students.filter { it.id !in statusMap }
        if (pending.isNotEmpty()) pending else students
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val sessionHistory = remember { mutableStateListOf<Pair<Student, AttendanceStatus>>() }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    val currentStudent = orderedDeck.getOrNull(currentIndex)
    val nextStudent = orderedDeck.getOrNull(currentIndex + 1)

    fun commitSwipe(status: AttendanceStatus) {
        val student = orderedDeck.getOrNull(currentIndex) ?: return
        onMarkStatus(student.id, status)
        sessionHistory.add(student to status)
        currentIndex += 1
        scope.launch {
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
        }
    }

    fun animateAndCommit(status: AttendanceStatus) {
        scope.launch {
            when (status) {
                AttendanceStatus.PRESENT -> offsetX.animateTo(900f, spring(stiffness = Spring.StiffnessMediumLow))
                AttendanceStatus.ABSENT -> offsetX.animateTo(-900f, spring(stiffness = Spring.StiffnessMediumLow))
                AttendanceStatus.LATE -> offsetY.animateTo(-900f, spring(stiffness = Spring.StiffnessMediumLow))
                AttendanceStatus.LEAVE -> offsetY.animateTo(900f, spring(stiffness = Spring.StiffnessMediumLow))
            }
            commitSwipe(status)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("quick_swipe_attendance_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Swipe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = tr("Quick Swipe Roll Call", "سوائپ حاضری موڈ"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${DateUtils.formatMediumDate(selectedDateIso)} • ${selectedSession.localizedShortLabel(lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_swipe_mode_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close swipe mode")
                }
            }

            // Progress Bar
            val progress = if (orderedDeck.isEmpty()) 1f else (currentIndex.toFloat() / orderedDeck.size).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${currentIndex.coerceAtMost(orderedDeck.size)} / ${orderedDeck.size} ${tr("students", "طلبہ")}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = tr("Right=P • Left=A • Up=L • Down=LV", "دائیں=ح • بائیں=غ • اوپر=ت • نیچے=ر"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            // Card Deck Center Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (currentStudent == null) {
                    // Completion Summary Card
                    val pCount = sessionHistory.count { it.second == AttendanceStatus.PRESENT }
                    val aCount = sessionHistory.count { it.second == AttendanceStatus.ABSENT }
                    val lCount = sessionHistory.count { it.second == AttendanceStatus.LATE }
                    val lvCount = sessionHistory.count { it.second == AttendanceStatus.LEAVE }
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = ext.present,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = tr("Roll Call Complete!", "حاضری مکمل ہو گئی!"),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = tr(
                                    "Marked ${sessionHistory.size} students in seconds.",
                                    "${sessionHistory.size} طلبہ کی حاضری مکمل ہو گئی۔"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusCountChip(tr("Present", "حاضر"), pCount, ext.presentContainer, ext.onPresentContainer, Modifier.weight(1f))
                                StatusCountChip(tr("Absent", "غیر حاضر"), aCount, ext.absentContainer, ext.onAbsentContainer, Modifier.weight(1f))
                                StatusCountChip(tr("Late", "تاخیر"), lCount, ext.lateContainer, ext.onLateContainer, Modifier.weight(1f))
                                if (lvCount > 0) {
                                    StatusCountChip(tr("Leave", "رخصت"), lvCount, Color(0xFFE0F2FE), Color(0xFF0369A1), Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("swipe_mode_done_button")
                            ) {
                                Text(tr("Finish & Return to Attendance", "مکمل کریں اور واپس جائیں"))
                            }
                        }
                    }
                } else {
                    // Background preview of next card
                    if (nextStudent != null) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(360.dp)
                                .offset(y = 14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                StudentAvatar(
                                    name = nextStudent.name,
                                    colorIndex = nextStudent.avatarColorIndex,
                                    size = 76.dp,
                                    photoThumb = nextStudent.photoThumb
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = nextStudent.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Active Draggable Student Card
                    val xVal = offsetX.value
                    val yVal = offsetY.value
                    val rotation = (xVal / 26f).coerceIn(-16f, 16f)
                    val presentAlpha = ((xVal - 30f) / 140f).coerceIn(0f, 1f)
                    val absentAlpha = ((-xVal - 30f) / 140f).coerceIn(0f, 1f)
                    val lateAlpha = if (abs(xVal) < 90f) ((-yVal - 35f) / 130f).coerceIn(0f, 1f) else 0f
                    val leaveAlpha = if (abs(xVal) < 90f) ((yVal - 35f) / 130f).coerceIn(0f, 1f) else 0f

                    val cardBorderColor = when {
                        presentAlpha > 0.25f -> ext.present
                        absentAlpha > 0.25f -> ext.absent
                        lateAlpha > 0.25f -> ext.late
                        leaveAlpha > 0.25f -> Color(0xFF0284C7)
                        else -> ext.cardBorder
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, cardBorderColor),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(370.dp)
                            .offset { IntOffset(xVal.roundToInt(), yVal.roundToInt()) }
                            .rotate(rotation)
                            .pointerInput(currentStudent.id) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val curX = offsetX.value
                                        val curY = offsetY.value
                                        when {
                                            curX > 150f -> animateAndCommit(AttendanceStatus.PRESENT)
                                            curX < -150f -> animateAndCommit(AttendanceStatus.ABSENT)
                                            curY < -140f -> animateAndCommit(AttendanceStatus.LATE)
                                            curY > 140f -> animateAndCommit(AttendanceStatus.LEAVE)
                                            else -> {
                                                scope.launch {
                                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                                    offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            offsetX.animateTo(0f)
                                            offsetY.animateTo(0f)
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            offsetX.snapTo(offsetX.value + dragAmount.x)
                                            offsetY.snapTo(offsetY.value + dragAmount.y)
                                        }
                                    }
                                )
                            }
                            .testTag("swipe_active_student_card")
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                            // Swipe Stamp Overlays
                            if (presentAlpha > 0.05f) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ext.presentContainer,
                                    border = BorderStroke(2.dp, ext.present),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .alpha(presentAlpha)
                                ) {
                                    Text(
                                        text = tr("PRESENT", "حاضر"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ext.present,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (absentAlpha > 0.05f) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ext.absentContainer,
                                    border = BorderStroke(2.dp, ext.absent),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .alpha(absentAlpha)
                                ) {
                                    Text(
                                        text = tr("ABSENT", "غیر حاضر"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ext.absent,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (lateAlpha > 0.05f) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ext.lateContainer,
                                    border = BorderStroke(2.dp, ext.late),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .alpha(lateAlpha)
                                ) {
                                    Text(
                                        text = tr("LATE", "تاخیر"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ext.late,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (leaveAlpha > 0.05f) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFE0F2FE),
                                    border = BorderStroke(2.dp, Color(0xFF0284C7)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .alpha(leaveAlpha)
                                ) {
                                    Text(
                                        text = tr("LEAVE", "رخصت"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF0284C7),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            // Center Student Identity
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudentAvatar(
                                    name = currentStudent.name,
                                    colorIndex = currentStudent.avatarColorIndex,
                                    size = 108.dp,
                                    photoThumb = currentStudent.photoThumb
                                )
                                Text(
                                    text = currentStudent.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "${tr("Roll", "رول")} #${currentStudent.rollNumber}  •  ${currentStudent.className}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                                statusMap[currentStudent.id]?.let { existing ->
                                    Text(
                                        text = "${tr("Current:", "موجودہ:")} ${existing.localizedLabel(lang)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Tactile Buttons + Undo
            if (currentStudent != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentIndex > 0) {
                        IconButton(
                            onClick = {
                                currentIndex = (currentIndex - 1).coerceAtLeast(0)
                                if (sessionHistory.isNotEmpty()) {
                                    sessionHistory.removeAt(sessionHistory.lastIndex)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("swipe_undo_button")
                        ) {
                            Icon(Icons.Rounded.Undo, contentDescription = "Previous student")
                        }
                    }

                    // Absent Button
                    Surface(
                        shape = CircleShape,
                        color = ext.absentContainer,
                        border = BorderStroke(1.5.dp, ext.absent),
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .testTag("swipe_absent_button"),
                        onClick = { animateAndCommit(AttendanceStatus.ABSENT) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Mark absent",
                                tint = ext.absent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Late Button
                    Surface(
                        shape = CircleShape,
                        color = ext.lateContainer,
                        border = BorderStroke(1.5.dp, ext.late),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .testTag("swipe_late_button"),
                        onClick = { animateAndCommit(AttendanceStatus.LATE) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = "Mark late",
                                tint = ext.late,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Leave Button
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE0F2FE),
                        border = BorderStroke(1.5.dp, Color(0xFF0284C7)),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .testTag("swipe_leave_button"),
                        onClick = { animateAndCommit(AttendanceStatus.LEAVE) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = "Mark leave",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Present Button
                    Surface(
                        shape = CircleShape,
                        color = ext.presentContainer,
                        border = BorderStroke(1.5.dp, ext.present),
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .testTag("swipe_present_button"),
                        onClick = { animateAndCommit(AttendanceStatus.PRESENT) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Mark present",
                                tint = ext.present,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
