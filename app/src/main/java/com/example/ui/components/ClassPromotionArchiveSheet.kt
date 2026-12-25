package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Unarchive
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.Student
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme

/**
 * Class Promotion & Student Archive Sheet:
 * - Tab 0 (Promote): Select an entire class or specific students and promote them to the next class in 1 tap.
 * - Tab 1 (Archive): Archive pass-out students (preserving their attendance history) or restore archived students anytime.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassPromotionArchiveSheet(
    activeStudents: List<Student>,
    archivedStudents: List<Student>,
    availableClasses: List<String>,
    onPromoteStudents: (Set<String>, String) -> Unit,
    onSetArchived: (Set<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors

    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Promote, 1 = Archive/Restore
    var sourceClass by remember { mutableStateOf(availableClasses.firstOrNull()) }
    var targetClass by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val promoteCandidates = remember(activeStudents, sourceClass) {
        if (sourceClass == null) activeStudents else activeStudents.filter { it.className == sourceClass }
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
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = tr("Class Promotion & Archive", "کلاس ترقی اور آرکائیو"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr(
                                "Promote batches for new year or archive pass-outs",
                                "نئے سال کے لیے کلاس ترقی دیں یا فارغ طلبہ آرکائیو کریں"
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

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0; selectedIds = emptySet() },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text(tr("Promote Class", "کلاس ترقی"))
                }
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1; selectedIds = emptySet() },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text(tr("Archive (${archivedStudents.size})", "آرکائیو (${archivedStudents.size})"))
                }
            }

            if (tabIndex == 0) {
                // Promote Tab
                Text(
                    text = tr("1. Select Current Class", "1. موجودہ کلاس منتخب کریں"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = sourceClass == null,
                        onClick = { sourceClass = null; selectedIds = emptySet() },
                        label = { Text(tr("All (${activeStudents.size})", "سب (${activeStudents.size})")) }
                    )
                    availableClasses.forEach { cls ->
                        val count = activeStudents.count { it.className == cls }
                        FilterChip(
                            selected = sourceClass == cls,
                            onClick = { sourceClass = cls; selectedIds = emptySet() },
                            label = { Text("$cls ($count)") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("2. Select Students (${selectedIds.size}/${promoteCandidates.size})", "2. طلبہ منتخب کریں (${selectedIds.size}/${promoteCandidates.size})"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == promoteCandidates.size) {
                                emptySet()
                            } else {
                                promoteCandidates.map { it.id }.toSet()
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            if (selectedIds.size == promoteCandidates.size && promoteCandidates.isNotEmpty()) {
                                tr("Clear All", "سب ہٹائیں")
                            } else {
                                tr("Select All", "سب منتخب کریں")
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                promoteCandidates.forEach { st ->
                    val checked = st.id in selectedIds
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else ext.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - st.id else selectedIds + st.id
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedIds = if (checked) selectedIds - st.id else selectedIds + st.id
                                }
                            )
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
                        }
                    }
                }

                OutlinedTextField(
                    value = targetClass,
                    onValueChange = { if (it.length <= 80) targetClass = it },
                    label = { Text(tr("3. New Target Class Name *", "3. نئی کلاس کا نام *")) },
                    placeholder = { Text(tr("e.g., Class 6-A / Hifz Year 2", "مثلاً کلاس 6 / حفظ سال دوم")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promote_target_class_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onPromoteStudents(selectedIds, targetClass.trim())
                            selectedIds = emptySet()
                            targetClass = ""
                        },
                        enabled = selectedIds.isNotEmpty() && targetClass.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_promote_button")
                    ) {
                        Text(tr("Promote (${selectedIds.size})", "ترقی دیں (${selectedIds.size})"))
                    }
                    OutlinedButton(
                        onClick = {
                            onSetArchived(selectedIds, true)
                            selectedIds = emptySet()
                        },
                        enabled = selectedIds.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("archive_selected_students_button")
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("Archive", "آرکائیو"))
                    }
                }
            } else {
                // Archived Students Restore Tab
                if (archivedStudents.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "No archived students yet. Use the Promote tab to archive pass-out students while keeping their complete attendance history safe.",
                                "ابھی کوئی طالب علم آرکائیو نہیں ہے۔ فارغ طلبہ کا ریکارڈ محفوظ رکھتے ہوئے انہیں آرکائیو کرنے کے لیے کلاس ترقی ٹیب استعمال کریں۔"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    archivedStudents.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudentAvatar(name = st.name, colorIndex = st.avatarColorIndex, size = 40.dp, photoThumb = st.photoThumb)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = st.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "#${st.rollNumber} • ${st.className}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onSetArchived(setOf(st.id), false) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("Restore", "بحال کریں"), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
