package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FeeStatus
import com.example.data.model.InstituteProfile
import com.example.data.remote.FeeRecord
import com.example.data.remote.Student
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ParentShareHelper

private enum class FeeFilterTab(val labelEn: String, val labelUr: String) {
    ALL("All", "سب"),
    PENDING("Pending", "بقایا"),
    PAID("Paid", "ادا شدہ")
}

/**
 * Monthly Fees / Tuition Tracker Sheet:
 * - Track Paid / Partial / Pending fee per student per month
 * - Configurable default monthly fee
 * - 1-tap Mark Paid / Mark Pending toggle + Edit amount/note
 * - 1-tap direct WhatsApp Fee Reminder (for pending) or Fee Receipt (for paid)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeesTrackerSheet(
    students: List<Student>,
    availableClasses: List<String>,
    allFees: List<FeeRecord>,
    instituteProfile: InstituteProfile,
    onSaveFeeRecord: (studentId: String, monthKey: String, amount: Int, paidAmount: Int, status: FeeStatus, note: String) -> Unit,
    onUpdateDefaultMonthlyFee: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val context = LocalContext.current

    var monthOffset by remember { mutableIntStateOf(0) }
    val (year, monthZero) = DateUtils.monthYearPair(monthOffset)
    val monthKey = remember(year, monthZero) { String.format("%04d-%02d", year, monthZero + 1) }
    val monthLabel = remember(monthOffset) { DateUtils.monthLabel(monthOffset) }

    var selectedClass by remember { mutableStateOf<String?>(null) }
    var filterTab by remember { mutableStateOf(FeeFilterTab.ALL) }
    var editingFeeStudent by remember { mutableStateOf<Pair<Student, FeeRecord?>?>(null) }
    var showDefaultFeeDialog by remember { mutableStateOf(false) }

    val feeByStudentId = remember(allFees, monthKey) {
        allFees.filter { it.monthKey == monthKey }.associateBy { it.studentId }
    }

    val classFilteredStudents = remember(students, selectedClass) {
        if (selectedClass == null) students else students.filter { it.className == selectedClass }
    }

    val defaultFee = instituteProfile.defaultMonthlyFee.coerceAtLeast(0)
    val totalCollected = classFilteredStudents.sumOf { s ->
        val rec = feeByStudentId[s.id]
        when {
            rec == null -> 0
            rec.status == FeeStatus.PAID.code -> rec.paidAmount.coerceAtLeast(rec.amount)
            rec.status == FeeStatus.PARTIAL.code -> rec.paidAmount
            else -> 0
        }
    }
    val totalExpected = classFilteredStudents.sumOf { s ->
        feeByStudentId[s.id]?.amount ?: defaultFee
    }
    val totalPending = (totalExpected - totalCollected).coerceAtLeast(0)
    val paidCount = classFilteredStudents.count { s -> feeByStudentId[s.id]?.status == FeeStatus.PAID.code }

    val visibleStudents = remember(classFilteredStudents, feeByStudentId, filterTab) {
        when (filterTab) {
            FeeFilterTab.ALL -> classFilteredStudents
            FeeFilterTab.PAID -> classFilteredStudents.filter { feeByStudentId[it.id]?.status == FeeStatus.PAID.code }
            FeeFilterTab.PENDING -> classFilteredStudents.filter { feeByStudentId[it.id]?.status != FeeStatus.PAID.code }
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
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = ext.present,
                        modifier = Modifier.size(25.dp)
                    )
                    Column {
                        Text(
                            text = tr("Monthly Fees Tracker", "ماہانہ فیس ٹریکر"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr("Default fee: Rs. $defaultFee / month", "مقررہ فیس: Rs. $defaultFee / ماہ"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = { showDefaultFeeDialog = true },
                    modifier = Modifier.testTag("edit_default_fee_button")
                ) {
                    Text(tr("Set Fee", "فیس مقرر"))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close fees tracker")
                }
            }

            // Month Navigator
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { monthOffset -= 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = { if (monthOffset < 1) monthOffset += 1 }, enabled = monthOffset < 1) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            // Summary KPI Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeeStatBox(
                    label = tr("Collected", "وصول شدہ"),
                    value = "Rs. $totalCollected",
                    bg = ext.presentContainer.copy(alpha = 0.65f),
                    fg = ext.onPresentContainer,
                    modifier = Modifier.weight(1f)
                )
                FeeStatBox(
                    label = tr("Pending", "بقایا"),
                    value = "Rs. $totalPending",
                    bg = ext.absentContainer.copy(alpha = 0.65f),
                    fg = ext.onAbsentContainer,
                    modifier = Modifier.weight(1f)
                )
                FeeStatBox(
                    label = tr("Paid", "ادا شدہ"),
                    value = "$paidCount/${classFilteredStudents.size}",
                    bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    fg = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Filter Pills + Class Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FeeFilterTab.entries.forEach { tab ->
                    FilterChip(
                        selected = filterTab == tab,
                        onClick = { filterTab = tab },
                        label = { Text(tr(tab.labelEn, tab.labelUr)) },
                        modifier = Modifier.testTag("fee_filter_${tab.name.lowercase()}")
                    )
                }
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

            // Student Fee List
            if (visibleStudents.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (students.isEmpty()) {
                            tr("Add students first to track monthly fees.", "فیس ٹریک کرنے کے لیے پہلے طلبہ شامل کریں۔")
                        } else {
                            tr("No students in this filter.", "اس فلٹر میں کوئی طالب علم نہیں۔")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = visibleStudents, key = { it.id }) { student ->
                        val rec = feeByStudentId[student.id]
                        val feeAmt = rec?.amount ?: defaultFee
                        val paidAmt = rec?.paidAmount ?: 0
                        val status = FeeStatus.fromCode(rec?.status)
                        val isPaid = status == FeeStatus.PAID

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isPaid) ext.present.copy(alpha = 0.4f) else ext.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fee_student_card_${student.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudentAvatar(
                                        name = student.name,
                                        colorIndex = student.avatarColorIndex,
                                        size = 40.dp,
                                        photoThumb = student.photoThumb
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = student.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${tr("Roll", "رول")} #${student.rollNumber} • ${student.className}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val amountLine = when (status) {
                                            FeeStatus.PAID -> "Paid Rs. ${paidAmt.coerceAtLeast(feeAmt)}"
                                            FeeStatus.PARTIAL -> "Paid Rs. $paidAmt / Rs. $feeAmt (Due Rs. ${(feeAmt - paidAmt).coerceAtLeast(0)})"
                                            FeeStatus.PENDING -> "Due Rs. $feeAmt"
                                        }
                                        Text(
                                            text = amountLine + if (!rec?.note.isNullOrBlank()) " • ${rec?.note}" else "",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = when (status) {
                                                FeeStatus.PAID -> ext.present
                                                FeeStatus.PARTIAL -> ext.late
                                                FeeStatus.PENDING -> ext.absent
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { editingFeeStudent = student to rec },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit fee amount",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isPaid) {
                                        OutlinedButton(
                                            onClick = {
                                                onSaveFeeRecord(
                                                    student.id,
                                                    monthKey,
                                                    feeAmt,
                                                    0,
                                                    FeeStatus.PENDING,
                                                    rec?.note ?: ""
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.85f).height(38.dp)
                                        ) {
                                            Text(tr("Pending", "بقایا"), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Button(
                                            onClick = {
                                                ParentShareHelper.shareFeeReceiptPdf(
                                                    context = context,
                                                    student = student,
                                                    monthKey = monthKey,
                                                    monthLabel = monthLabel,
                                                    totalFeeAmount = feeAmt,
                                                    paidAmount = paidAmt.coerceAtLeast(feeAmt),
                                                    status = FeeStatus.PAID,
                                                    paidDateIso = rec?.paidAtIso?.ifBlank { DateUtils.todayIso() } ?: DateUtils.todayIso(),
                                                    note = rec?.note ?: "",
                                                    instituteProfile = instituteProfile
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.15f)
                                                .height(38.dp)
                                                .testTag("fee_pdf_receipt_${student.id}")
                                        ) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(tr("PDF Receipt", "رسید PDF"), style = MaterialTheme.typography.labelSmall)
                                        }
                                        val feeShareLang = com.example.ui.i18n.LocalAppLanguage.current
                                        FilledTonalButton(
                                            onClick = {
                                                ParentShareHelper.shareFeeReceiptToParent(
                                                    context = context,
                                                    student = student,
                                                    monthLabel = monthLabel,
                                                    paidAmount = paidAmt.coerceAtLeast(feeAmt),
                                                    paidDateIso = rec?.paidAtIso ?: DateUtils.todayIso(),
                                                    instituteProfile = instituteProfile,
                                                    language = feeShareLang
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.9f).height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(tr("WhatsApp", "واٹس ایپ"), style = MaterialTheme.typography.labelSmall)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                onSaveFeeRecord(
                                                    student.id,
                                                    monthKey,
                                                    feeAmt,
                                                    feeAmt,
                                                    FeeStatus.PAID,
                                                    rec?.note ?: ""
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("mark_fee_paid_${student.id}")
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(tr("Mark Paid", "ادا ہو گئی"), style = MaterialTheme.typography.labelSmall)
                                        }
                                        val feeRemindLang = com.example.ui.i18n.LocalAppLanguage.current
                                        FilledTonalButton(
                                            onClick = {
                                                ParentShareHelper.shareFeeReminderToParent(
                                                    context = context,
                                                    student = student,
                                                    monthLabel = monthLabel,
                                                    totalAmount = feeAmt,
                                                    paidAmount = paidAmt,
                                                    note = rec?.note ?: "",
                                                    instituteProfile = instituteProfile,
                                                    language = feeRemindLang
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .height(38.dp)
                                                .testTag("remind_fee_whatsapp_${student.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Send,
                                                contentDescription = null,
                                                tint = Color(0xFF15803D),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(tr("WhatsApp Remind", "واٹس ایپ یاددہانی"), style = MaterialTheme.typography.labelSmall)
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

    // Edit Individual Student Fee Amount / Partial Payment Dialog
    editingFeeStudent?.let { (stu, existingRec) ->
        var amountText by remember(stu.id) { mutableStateOf((existingRec?.amount ?: defaultFee).toString()) }
        var paidText by remember(stu.id) { mutableStateOf((existingRec?.paidAmount ?: 0).toString()) }
        var noteText by remember(stu.id) { mutableStateOf(existingRec?.note ?: "") }

        AlertDialog(
            onDismissRequest = { editingFeeStudent = null },
            title = { Text(tr("Fee Details — ${stu.name}", "فیس کی تفصیل — ${stu.name}")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "$monthLabel • ${stu.className}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text(tr("Monthly Fee Amount (Rs.)", "ماہانہ فیس رقم (روپے)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text(tr("Paid Amount (Rs.)", "ادا شدہ رقم (روپے)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 160) noteText = it },
                        label = { Text(tr("Note (Optional, e.g., Cash / UPI)", "نوٹ (اختیاری، مثلاً نقد / یو پی آئی)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.toIntOrNull()?.coerceIn(0, 1_000_000) ?: defaultFee
                    val paid = paidText.toIntOrNull()?.coerceIn(0, 1_000_000) ?: 0
                    val st = when {
                        amt > 0 && paid >= amt -> FeeStatus.PAID
                        paid > 0 -> FeeStatus.PARTIAL
                        else -> FeeStatus.PENDING
                    }
                    onSaveFeeRecord(stu.id, monthKey, amt, paid, st, noteText.trim())
                    editingFeeStudent = null
                }) {
                    Text(tr("Save", "محفوظ کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingFeeStudent = null }) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        )
    }

    // Default Monthly Fee Dialog
    if (showDefaultFeeDialog) {
        var feeInput by remember { mutableStateOf(defaultFee.toString()) }
        AlertDialog(
            onDismissRequest = { showDefaultFeeDialog = false },
            title = { Text(tr("Default Monthly Fee", "مقررہ ماہانہ فیس")) },
            text = {
                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { feeInput = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text(tr("Amount (Rs.)", "رقم (Rs.)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = feeInput.toIntOrNull()?.coerceIn(0, 1_000_000) ?: 500
                    onUpdateDefaultMonthlyFee(parsed)
                    showDefaultFeeDialog = false
                }) {
                    Text(tr("Save Default", "محفوظ کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultFeeDialog = false }) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        )
    }
}

@Composable
private fun FeeStatBox(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg.copy(alpha = 0.8f)
        )
    }
}
