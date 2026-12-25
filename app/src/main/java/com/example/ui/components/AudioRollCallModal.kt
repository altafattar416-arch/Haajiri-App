package com.example.ui.components

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.remote.Student
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import java.util.Locale

private val LeaveBlue = Color(0xFF0284C7)

/**
 * Offline Hands-Free Audio Roll Call powered by Android TextToSpeech.
 * Speaks each student's roll number and name aloud in English or Urdu so the teacher
 * can listen for responses and tap giant Present / Absent / Late / Leave buttons.
 */
@Composable
fun AudioRollCallModal(
    students: List<Student>,
    dateIso: String,
    session: AttendanceSession,
    statusMap: Map<String, AttendanceStatus>,
    onMarkStatus: (String, AttendanceStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    val orderedStudents = remember(students) {
        students.sortedWith(
            compareBy<Student> { it.rollNumber.toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.rollNumber.lowercase() }
                .thenBy { it.name.lowercase() }
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var ttsReady by remember { mutableStateOf(false) }
    val historyIndices = remember { mutableStateListOf<Int>() }

    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context, lang) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val targetLocale = if (lang == AppLanguage.URDU) Locale("ur", "PK") else Locale.US
                val avail = engine?.isLanguageAvailable(targetLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                if (avail >= TextToSpeech.LANG_AVAILABLE) {
                    engine?.language = targetLocale
                } else {
                    engine?.language = Locale.US
                }
                ttsReady = true
            }
        }
        ttsInstance = engine
        onDispose {
            engine?.stop()
            engine?.shutdown()
            ttsInstance = null
        }
    }

    fun speakStudent(student: Student) {
        if (isMuted || !ttsReady) return
        val engine = ttsInstance ?: return
        engine.setSpeechRate(speechRate)
        val phrase = if (lang == AppLanguage.URDU) {
            "رول نمبر ${student.rollNumber}، ${student.name}"
        } else {
            "Roll number ${student.rollNumber}, ${student.name}"
        }
        engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "haajiri_roll_${student.id}")
    }

    val currentStudent = orderedStudents.getOrNull(currentIndex)

    LaunchedEffect(currentIndex, ttsReady, isMuted, speechRate) {
        if (currentStudent != null && ttsReady && !isMuted) {
            speakStudent(currentStudent)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("audio_roll_call_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = tr("Audio Roll Call", "آواز کے ساتھ حاضری"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${DateUtils.formatMediumDate(dateIso)} • ${session.localizedShortLabel(lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(
                                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = tr("Mute / Unmute", "آواز بند یا چالو کریں")
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                        }
                    }
                }

                // Speed selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${currentIndex.coerceAtMost(orderedStudents.size)} / ${orderedStudents.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.8f to "0.8x", 1.0f to "1.0x", 1.2f to "1.2x").forEach { (rate, label) ->
                            Surface(
                                onClick = { speechRate = rate },
                                shape = RoundedCornerShape(8.dp),
                                color = if (speechRate == rate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (speechRate == rate) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = {
                        if (orderedStudents.isEmpty()) 1f else (currentIndex.toFloat() / orderedStudents.size).coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )

                if (currentStudent == null) {
                    // Finished State
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ext.present,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = tr("Roll Call Complete!", "حاضری مکمل ہو گئی!"),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = tr(
                            "All ${orderedStudents.size} students called and synced to cloud.",
                            "تمام ${orderedStudents.size} طلبہ کے نام پکارے گئے اور محفوظ ہو گئے۔"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(tr("Done", "مکمل"))
                    }
                } else {
                    // Active Student Card
                    val existingStatus = statusMap[currentStudent.id]
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudentAvatar(
                                name = currentStudent.name,
                                colorIndex = currentStudent.avatarColorIndex,
                                size = 72.dp,
                                photoThumb = currentStudent.photoThumb
                            )
                            Text(
                                text = "${tr("Roll", "رول نمبر")} #${currentStudent.rollNumber}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = currentStudent.name,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = currentStudent.className,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (existingStatus != null) {
                                Text(
                                    text = "${tr("Current", "موجودہ")}: ${existingStatus.localizedLabel(lang)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // 4 Large Tactile Attendance Buttons
                    fun markAndAdvance(status: AttendanceStatus) {
                        onMarkStatus(currentStudent.id, status)
                        historyIndices.add(currentIndex)
                        currentIndex++
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { markAndAdvance(AttendanceStatus.PRESENT) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.present),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("audio_mark_present_button")
                        ) {
                            Text(
                                text = AttendanceStatus.PRESENT.localizedLabel(lang),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Button(
                            onClick = { markAndAdvance(AttendanceStatus.ABSENT) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.absent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("audio_mark_absent_button")
                        ) {
                            Text(
                                text = AttendanceStatus.ABSENT.localizedLabel(lang),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { markAndAdvance(AttendanceStatus.LATE) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.late),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("audio_mark_late_button")
                        ) {
                            Text(
                                text = AttendanceStatus.LATE.localizedLabel(lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Button(
                            onClick = { markAndAdvance(AttendanceStatus.LEAVE) },
                            colors = ButtonDefaults.buttonColors(containerColor = LeaveBlue),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("audio_mark_leave_button")
                        ) {
                            Text(
                                text = AttendanceStatus.LEAVE.localizedLabel(lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    // Repeat / Undo / Skip Utility Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { speakStudent(currentStudent) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Repeat", "دہرائیں"), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                if (historyIndices.isNotEmpty()) {
                                    currentIndex = historyIndices.removeAt(historyIndices.lastIndex)
                                }
                            },
                            enabled = historyIndices.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Back", "پیچھے"), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                historyIndices.add(currentIndex)
                                currentIndex++
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Skip", "چھوڑیں"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
