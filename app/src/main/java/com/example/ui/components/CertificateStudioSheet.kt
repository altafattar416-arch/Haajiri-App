package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AwardType
import com.example.data.model.InstituteProfile
import com.example.data.remote.AwardRecord
import com.example.data.remote.Student
import com.example.ui.i18n.tr
import com.example.util.CertificatePdfGenerator
import com.example.util.DateUtils
import com.example.util.ParentShareHelper
import com.example.util.PhotoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class CertificatePreset(
    val titleEn: String,
    val titleUr: String,
    val pdfAwardTitle: String,
    val defaultCitation: String
)

private val CERTIFICATE_PRESETS = listOf(
    CertificatePreset(
        titleEn = "Perfect Attendance",
        titleUr = "مکمل حاضری",
        pdfAwardTitle = "Certificate of Perfect Attendance",
        defaultCitation = "For demonstrating exemplary regularity, punctuality, and 100% dedication in attending classes."
    ),
    CertificatePreset(
        titleEn = "Star Performer",
        titleUr = "بہترین طالب علم",
        pdfAwardTitle = "Star Performer of the Month",
        defaultCitation = "In recognition of outstanding class participation, consistent attendance, and admirable commitment."
    ),
    CertificatePreset(
        titleEn = "Exam Topper",
        titleUr = "امتحان میں اول",
        pdfAwardTitle = "Certificate of Academic Excellence",
        defaultCitation = "For achieving top distinction and brilliant academic performance in the class examination."
    ),
    CertificatePreset(
        titleEn = "Sabaq & Hifz",
        titleUr = "سبق اور حفظ",
        pdfAwardTitle = "Certificate of Sabaq Excellence",
        defaultCitation = "For remarkable progress, recitation accuracy, and dedication in daily Sabaq and revision."
    ),
    CertificatePreset(
        titleEn = "Best Discipline",
        titleUr = "بہترین اخلاق",
        pdfAwardTitle = "Certificate of Good Conduct",
        defaultCitation = "For exemplary manners, respect, and positive leadership within the classroom community."
    )
)

/**
 * Upgraded Certificate Studio supporting:
 * - Single OR Multi-Student Bulk selection (with Class filter + Select All / Clear!)
 * - All presets: Perfect Attendance, Star Performer, Exam Topper, Sabaq & Hifz, Best Discipline, or Custom
 * - Direct In-App Live Multi-Page PDF Preview (no downloading required!) + 1-tap Share PDF
 * - 1-tap Direct Parent WhatsApp message right next to every student's name
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CertificateStudioSheet(
    students: List<Student>,
    instituteProfile: InstituteProfile,
    initialStudent: Student? = null,
    initialAwardTitle: String? = null,
    onSaveBulkAwards: (List<AwardRecord>) -> Unit = {},
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val classes = remember(students) {
        students.map { it.className }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var selectedClass by remember { mutableStateOf("ALL") }
    val filteredStudents = remember(students, selectedClass) {
        if (selectedClass == "ALL") students
        else students.filter { it.className.equals(selectedClass, ignoreCase = true) }
    }

    // Multi-select map (pre-select initial student if opened from a profile, else first student)
    val checkedMap = remember(initialStudent, students) {
        mutableStateMapOf<String, Boolean>().apply {
            val defaultTarget = initialStudent ?: students.firstOrNull()
            if (defaultTarget != null) {
                this[defaultTarget.id] = true
            }
        }
    }

    val selectedStudents = remember(students, checkedMap.toMap()) {
        students.filter { checkedMap[it.id] == true }
    }

    var awardTitle by remember(initialAwardTitle) {
        mutableStateOf(
            initialAwardTitle?.takeIf { it.isNotBlank() }
                ?: CERTIFICATE_PRESETS.first().pdfAwardTitle
        )
    }
    var citation by remember { mutableStateOf(CERTIFICATE_PRESETS.first().defaultCitation) }
    val todayIso = remember { DateUtils.todayIso() }
    var isExporting by remember { mutableStateOf(false) }

    // Live in-app PDF Preview dialog state
    var previewFile by remember { mutableStateOf<File?>(null) }
    var previewStudentsSnapshot by remember { mutableStateOf<List<Student>>(emptyList()) }

    fun buildBulkItems(list: List<Student>): List<CertificatePdfGenerator.BulkCertificateItem> {
        val yearStr = todayIso.take(4).ifBlank { "2026" }
        val tag = awardTitle
            .uppercase()
            .replace(Regex("[^A-Z]"), "")
            .take(3)
            .ifBlank { "AWD" }
        return list.mapIndexed { idx, st ->
            val rollClean = st.rollNumber.filter { it.isLetterOrDigit() }.ifBlank { "${idx + 1}" }.take(6)
            CertificatePdfGenerator.BulkCertificateItem(
                student = st,
                awardTitle = awardTitle.trim().ifBlank { "Certificate of Appreciation" },
                citation = citation.trim().ifBlank { "For outstanding performance and discipline." },
                dateIso = todayIso,
                serialNumber = "HJ-$tag-$yearStr-$rollClean"
            )
        }
    }

    fun buildAwardRecords(items: List<CertificatePdfGenerator.BulkCertificateItem>): List<AwardRecord> {
        val slug = awardTitle.lowercase().replace(Regex("[^a-z0-9]+"), "").take(10).ifBlank { "awd" }
        return items.map { item ->
            AwardRecord(
                id = "cs_${todayIso.replace("-", "")}_${slug}_${item.student.id}",
                studentId = item.student.id,
                awardType = AwardType.MANUAL.code,
                title = item.awardTitle,
                periodLabel = DateUtils.formatMediumDate(todayIso),
                serialNumber = item.serialNumber,
                issuedDateIso = todayIso,
                citation = item.citation
            )
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val list = if (previewStudentsSnapshot.isNotEmpty()) previewStudentsSnapshot else selectedStudents
        if (uri == null || list.isEmpty()) return@rememberLauncherForActivityResult
        isExporting = true
        scope.launch {
            val items = buildBulkItems(list)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        CertificatePdfGenerator.writeBulkCertificatesPdf(out, items, instituteProfile)
                    } ?: error("Unable to open PDF output stream.")
                }
            }
            isExporting = false
            result.onSuccess {
                onSaveBulkAwards(buildAwardRecords(items))
                onEmitMessage("Saved ${items.size} certificate(s) in 1 PDF!")
            }.onFailure { err ->
                onEmitMessage("Could not save PDF: ${err.message ?: "Error"}")
            }
        }
    }

    fun openInAppPreview() {
        val list = selectedStudents
        if (list.isEmpty() || isExporting) return
        isExporting = true
        val items = buildBulkItems(list)
        val fileName = if (list.size == 1) {
            "cert-${list.first().name.take(18)}.pdf"
        } else {
            "bulk-certs-${list.size}-students.pdf"
        }
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                ParentShareHelper.writeBulkCertificatesPreviewFile(
                    context = context,
                    items = items,
                    instituteProfile = instituteProfile,
                    fileName = fileName
                )
            }
            isExporting = false
            res.onSuccess { file ->
                onSaveBulkAwards(buildAwardRecords(items))
                previewStudentsSnapshot = list
                previewFile = file
            }.onFailure { err ->
                onEmitMessage("Preview failed: ${err.message ?: "Error"}")
            }
        }
    }

    fun messageStudentParent(st: Student) {
        val msg = buildString {
            append("Assalamu Alaikum! \uD83C\uDF1F\n")
            append("Mubarak! ${st.name} (Class ${st.className}, Roll #${st.rollNumber}) has been awarded:\n")
            append("\uD83C\uDFC6 ${awardTitle.ifBlank { "Certificate of Appreciation" }}\n")
            append("${citation}\n")
            append("— ${instituteProfile.teacherForClass(st.className).ifBlank { instituteProfile.instituteName }}")
        }
        ParentShareHelper.openDirectWhatsAppOrShare(
            context = context,
            rawPhone = st.parentContact,
            message = msg,
            chooserTitle = "Message ${st.name}'s Parent"
        )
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
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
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
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = tr("Certificate Studio (Bulk + Preview)", "سرٹیفکیٹ اسٹوڈیو (بلک + پری ویو)"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr(
                                "Pick 1 or ALL students, preview in-app & send!",
                                "ایک یا تمام بچے منتخب کریں، ایپ میں دیکھیں اور بھیجیں!"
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

            if (students.isEmpty()) {
                Text(
                    text = tr(
                        "Add at least one student first to generate certificates.",
                        "سرٹیفکیٹ بنانے کے لیے کم از کم ایک طالب علم شامل کریں۔"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Award Presets
                Text(
                    text = tr("1. Choose Award Preset", "1۔ ایوارڈ منتخب کریں"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CERTIFICATE_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = awardTitle.equals(preset.pdfAwardTitle, ignoreCase = true),
                            onClick = {
                                awardTitle = preset.pdfAwardTitle
                                citation = preset.defaultCitation
                            },
                            label = { Text(tr(preset.titleEn, preset.titleUr)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = awardTitle,
                    onValueChange = { if (it.length <= 60) awardTitle = it },
                    label = { Text(tr("Certificate Title (on PDF)", "سرٹیفکیٹ کا عنوان")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("certificate_title_input")
                )

                OutlinedTextField(
                    value = citation,
                    onValueChange = { if (it.length <= 200) citation = it },
                    label = { Text(tr("Appreciation Note", "تحسینی پیغام")) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("certificate_citation_input")
                )

                // Multi-Student Selection Header + Select All / Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("2. Select Students", "2۔ بچے منتخب کریں") + " (${selectedStudents.size}/${students.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                filteredStudents.forEach { checkedMap[it.id] = true }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("cert_studio_select_all_btn")
                        ) {
                            Text(tr("Select All", "سب منتخب"), style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = {
                                filteredStudents.forEach { checkedMap[it.id] = false }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(tr("Clear", "صاف کریں"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Class Filter Row
                if (classes.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedClass == "ALL",
                            onClick = { selectedClass = "ALL" },
                            label = { Text(tr("All Classes", "تمام کلاسز")) }
                        )
                        classes.forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls, maxLines = 1) }
                            )
                        }
                    }
                }

                // Fast Multi-Select Student List with Direct Parent WhatsApp Button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 230.dp)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filteredStudents, key = { it.id }) { st ->
                            val isChecked = checkedMap[st.id] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { checkedMap[st.id] = !isChecked }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checkedMap[st.id] = it }
                                )
                                StudentAvatar(
                                    name = st.name,
                                    colorIndex = st.avatarColorIndex,
                                    size = 34.dp,
                                    photoThumb = st.photoThumb
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        st.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "${st.className} • #${st.rollNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (st.parentContact.isNotBlank()) {
                                            Icon(
                                                Icons.Rounded.Phone,
                                                contentDescription = null,
                                                tint = Color(0xFF059669),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                st.parentContact,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF059669),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { messageStudentParent(st) },
                                    modifier = Modifier.testTag("cert_studio_wa_${st.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Chat,
                                        contentDescription = "WhatsApp message to ${st.name}'s parent",
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Mini Preview Card for first selected student
                val previewStudent = selectedStudents.firstOrNull() ?: filteredStudents.firstOrNull() ?: students.first()
                CertificatePreviewCard(
                    student = previewStudent,
                    awardTitle = awardTitle,
                    citation = citation,
                    dateIso = todayIso,
                    profile = instituteProfile,
                    totalSelectedCount = selectedStudents.size
                )

                // Action Bar: Preview & Send (In-App!) | Save PDF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openInAppPreview() },
                        enabled = selectedStudents.isNotEmpty() && !isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("cert_studio_preview_send_btn")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (selectedStudents.size > 1)
                                    tr("Preview (${selectedStudents.size})", "پری ویو (${selectedStudents.size})")
                                else
                                    tr("Preview & Send", "پری ویو اور بھیجیں"),
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (selectedStudents.isEmpty()) return@OutlinedButton
                            previewStudentsSnapshot = selectedStudents
                            val fileName = if (selectedStudents.size == 1) {
                                val slug = selectedStudents.first().name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "student" }
                                "haajiri-certificate-$slug.pdf"
                            } else {
                                "haajiri-certificates-${selectedStudents.size}-students.pdf"
                            }
                            savePdfLauncher.launch(fileName)
                        },
                        enabled = selectedStudents.isNotEmpty() && !isExporting,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("save_certificate_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("Save PDF", "PDF محفوظ"), maxLines = 1)
                    }
                }
            }
        }
    }

    // Live In-App PDF Preview Dialog (zero download required!)
    val activePdf = previewFile
    if (activePdf != null && previewStudentsSnapshot.isNotEmpty()) {
        InAppPdfPreviewDialog(
            pdfFile = activePdf,
            title = awardTitle.ifBlank { "Certificates" },
            pageLabels = previewStudentsSnapshot.map { "${it.name} • Class ${it.className} (#${it.rollNumber})" },
            isLandscape = true,
            onMessageCurrentParent = { pageIdx ->
                previewStudentsSnapshot.getOrNull(pageIdx)?.let { stu ->
                    messageStudentParent(stu)
                }
            },
            onSavePdf = {
                val fileName = if (previewStudentsSnapshot.size == 1) {
                    "haajiri-certificate-${previewStudentsSnapshot.first().name.replace(" ", "_")}.pdf"
                } else {
                    "haajiri-certificates-${previewStudentsSnapshot.size}-students.pdf"
                }
                savePdfLauncher.launch(fileName)
            },
            shareText = "Congratulations! Official \"$awardTitle\" certificate(s) from ${instituteProfile.instituteName}.",
            onDismiss = { previewFile = null }
        )
    }
}

@Composable
private fun CertificatePreviewCard(
    student: Student,
    awardTitle: String,
    citation: String,
    dateIso: String,
    profile: InstituteProfile,
    totalSelectedCount: Int
) {
    val logoBitmap = remember(profile.logoThumb) { PhotoUtils.decodeThumbnailCached(profile.logoThumb) }
    val sigBitmap = remember(profile.signatureThumb) { PhotoUtils.decodeThumbnailCached(profile.signatureThumb) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFFFDF7),
        border = BorderStroke(2.dp, Color(0xFF1E1B4B)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(6.dp)
                .border(1.dp, Color(0xFFD97706), RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (totalSelectedCount > 1) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFEF3C7)
                ) {
                    Text(
                        text = tr(
                            "Showing 1 of $totalSelectedCount selected certificates",
                            "$totalSelectedCount میں سے 1 سرٹیفکیٹ کا نمونہ"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF92400E),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (logoBitmap != null) {
                Image(
                    bitmap = logoBitmap,
                    contentDescription = "School Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, Color(0xFFD97706), CircleShape)
                )
            }

            Text(
                text = profile.instituteName.ifBlank { "Haajiri Academy" }.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF1E1B4B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = awardTitle.ifBlank { "CERTIFICATE OF APPRECIATION" }.uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFFD97706),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .border(1.5.dp, Color(0xFFD97706), CircleShape)
                        .padding(2.dp)
                ) {
                    StudentAvatar(
                        name = student.name,
                        colorIndex = student.avatarColorIndex,
                        size = 40.dp,
                        photoThumb = student.photoThumb
                    )
                }
                Column {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1E1B4B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${student.className} • Roll #${student.rollNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF4338CA)
                    )
                }
            }

            Text(
                text = citation.ifBlank { "For outstanding regularity and excellence." },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF334155),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(modifier = Modifier.padding(top = 2.dp), color = Color(0xFFE2E8F0))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateUtils.formatMediumDate(dateIso),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (sigBitmap != null) {
                        Image(
                            bitmap = sigBitmap,
                            contentDescription = "Ustad Signature",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(20.dp)
                        )
                    }
                    Text(
                        text = profile.teacherForClass(student.className).ifBlank { "Teacher Sign" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1E1B4B)
                    )
                }
            }
        }
    }
}
