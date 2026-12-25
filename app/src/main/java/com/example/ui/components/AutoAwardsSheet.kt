package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AwardType
import com.example.data.model.InstituteProfile
import com.example.data.remote.AwardRecord
import com.example.data.remote.Student
import com.example.ui.AutoAwardCandidate
import com.example.ui.AutoAwardsBundle
import com.example.ui.i18n.tr
import com.example.util.CertificatePdfGenerator
import com.example.util.DateUtils
import com.example.util.ParentShareHelper
import com.example.util.WelcomeCardPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Auto Awards & Bulk Printable Certificates Center:
 * - Automatically detects Weekly Champions, Monthly Stars, Yearly Legends, Rising Stars & Most Improved.
 * - Generates ONE single multi-page A4 Landscape PDF containing ALL selected winners' certificates!
 * - Saves awarded certificates into each student's permanent Trophy Shelf (Firestore awards collection).
 * - Also includes New Student Welcome Card PDF generator & History log.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoAwardsSheet(
    bundle: AutoAwardsBundle,
    students: List<Student>,
    awardHistory: List<AwardRecord>,
    instituteProfile: InstituteProfile,
    onSaveBulkAwards: (List<AwardRecord>) -> Unit,
    onDeleteAward: (String) -> Unit,
    onOpenSignaturePad: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var isExporting by remember { mutableStateOf(false) }

    val selectedIds = remember { mutableStateMapOf<String, Boolean>() }
    val todayIso = remember { DateUtils.todayIso() }
    val studentsById = remember(students) { students.associateBy { it.id } }

    val activeList: List<AutoAwardCandidate> = when (selectedTab) {
        0 -> bundle.weeklyChampions
        1 -> bundle.monthlyStars
        2 -> bundle.yearlyLegends
        3 -> bundle.risingStars + bundle.mostImproved
        else -> emptyList()
    }

    // Track current pending bulk PDF payload + In-App Preview state
    var pendingBulkItems by remember { mutableStateOf<List<CertificatePdfGenerator.BulkCertificateItem>>(emptyList()) }
    var pendingAwardsToSave by remember { mutableStateOf<List<AwardRecord>>(emptyList()) }
    var pendingWelcomeStudent by remember { mutableStateOf<Student?>(null) }
    var previewFile by remember { mutableStateOf<java.io.File?>(null) }
    var previewCandidates by remember { mutableStateOf<List<AutoAwardCandidate>>(emptyList()) }
    var previewIsLandscape by remember { mutableStateOf(true) }
    var previewTitle by remember { mutableStateOf("") }
    var previewWelcomeStudent by remember { mutableStateOf<Student?>(null) }

    val bulkPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val items = pendingBulkItems
        val toSave = pendingAwardsToSave
        if (uri == null || items.isEmpty()) return@rememberLauncherForActivityResult
        isExporting = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        CertificatePdfGenerator.writeBulkCertificatesPdf(out, items, instituteProfile)
                    } ?: error("Cannot open output stream")
                }.isSuccess
            }
            isExporting = false
            if (ok) {
                onSaveBulkAwards(toSave)
                onShowMessage("Saved ${items.size} print-ready certificate(s) & updated Trophy Shelves!")
            } else {
                onShowMessage("Could not export certificates PDF.")
            }
        }
    }

    val welcomePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val stu = pendingWelcomeStudent ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        isExporting = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        WelcomeCardPdfGenerator.writeWelcomeCardPdf(
                            outputStream = out,
                            student = stu,
                            profile = instituteProfile,
                            joinDateIso = todayIso
                        )
                    } ?: error("Cannot open output stream")
                }.isSuccess
            }
            isExporting = false
            onShowMessage(if (ok) "Welcome Card saved for ${stu.name}!" else "Could not export Welcome Card.")
        }
    }

    fun isCandidateSelected(c: AutoAwardCandidate): Boolean =
        selectedIds[c.deterministicAwardId] ?: true

    fun triggerBulkPrint(candidates: List<AutoAwardCandidate>) {
        if (candidates.isEmpty()) return
        val pdfItems = candidates.map { c ->
            CertificatePdfGenerator.BulkCertificateItem(
                student = c.student,
                awardTitle = c.awardTitle,
                citation = c.citation,
                dateIso = todayIso,
                serialNumber = c.serialNumber,
                periodLabel = c.periodLabel
            )
        }
        pendingBulkItems = pdfItems
        pendingAwardsToSave = candidates.map { c ->
            AwardRecord(
                id = c.deterministicAwardId,
                studentId = c.student.id,
                awardType = c.awardType.code,
                title = c.awardTitle,
                periodLabel = c.periodLabel,
                serialNumber = c.serialNumber,
                issuedDateIso = todayIso,
                citation = c.citation
            )
        }
        val tabTag = when (selectedTab) {
            0 -> "Weekly"
            1 -> "Monthly"
            2 -> "Yearly"
            else -> "Awards"
        }
        bulkPdfLauncher.launch("Haajiri_${tabTag}_Certificates_${todayIso}.pdf")
    }

    fun triggerInAppPreview(candidates: List<AutoAwardCandidate>) {
        if (candidates.isEmpty() || isExporting) return
        val pdfItems = candidates.map { c ->
            CertificatePdfGenerator.BulkCertificateItem(
                student = c.student,
                awardTitle = c.awardTitle,
                citation = c.citation,
                dateIso = todayIso,
                serialNumber = c.serialNumber,
                periodLabel = c.periodLabel
            )
        }
        val toSave = candidates.map { c ->
            AwardRecord(
                id = c.deterministicAwardId,
                studentId = c.student.id,
                awardType = c.awardType.code,
                title = c.awardTitle,
                periodLabel = c.periodLabel,
                serialNumber = c.serialNumber,
                issuedDateIso = todayIso,
                citation = c.citation
            )
        }
        pendingBulkItems = pdfItems
        pendingAwardsToSave = toSave
        isExporting = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                ParentShareHelper.writeBulkCertificatesPreviewFile(
                    context = context,
                    items = pdfItems,
                    instituteProfile = instituteProfile,
                    fileName = "auto-awards-${candidates.size}.pdf"
                )
            }
            isExporting = false
            res.onSuccess { f ->
                onSaveBulkAwards(toSave)
                previewWelcomeStudent = null
                previewCandidates = candidates
                previewIsLandscape = true
                previewTitle = if (candidates.size == 1) candidates.first().awardTitle else "Certificates (${candidates.size})"
                previewFile = f
            }.onFailure {
                onShowMessage("Could not open PDF preview.")
            }
        }
    }

    fun triggerWelcomePreview(stu: Student) {
        if (isExporting) return
        isExporting = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = java.io.File(context.cacheDir, "shared_reports").apply { mkdirs() }
                    val f = java.io.File(dir, "welcome-${stu.id}.pdf")
                    java.io.FileOutputStream(f).use { out ->
                        WelcomeCardPdfGenerator.writeWelcomeCardPdf(
                            outputStream = out,
                            student = stu,
                            profile = instituteProfile,
                            joinDateIso = todayIso
                        )
                    }
                    f
                }
            }
            isExporting = false
            res.onSuccess { f ->
                previewCandidates = emptyList()
                previewWelcomeStudent = stu
                previewIsLandscape = false
                previewTitle = "Welcome — ${stu.name}"
                previewFile = f
            }.onFailure {
                onShowMessage("Could not preview Welcome Card.")
            }
        }
    }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFD97706))
                        }
                    }
                    Column {
                        Text(
                            tr("Auto Awards & Certificates", "خودکار انعامات اور سرٹیفکیٹس"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            tr("1-tap bulk print PDF + Trophy Shelf", "ایک کلک میں سب کے پرنٹ سرٹیفکیٹس"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onOpenSignaturePad) {
                    Icon(
                        Icons.Rounded.Draw,
                        contentDescription = tr("Digital Signature", "ڈیجیٹل دستخط"),
                        tint = if (instituteProfile.signatureThumb.isNotBlank()) Color(0xFF059669) else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                }
            }

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "${tr("Weekly", "ہفتہ وار")} (${bundle.weeklyChampions.size})",
                    "${tr("Monthly", "ماہانہ")} (${bundle.monthlyStars.size})",
                    "${tr("Yearly", "سالانہ")} (${bundle.yearlyLegends.size})",
                    "${tr("Rising & New", "نئے بچے")} (${bundle.risingStars.size + bundle.mostImproved.size})",
                    "${tr("History", "تاریخ")} (${awardHistory.size})"
                )
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("auto_award_tab_$idx")
                    )
                }
            }

            // Bulk Action Bar for Weekly/Monthly/Yearly/Rising
            if (selectedTab in 0..3 && activeList.isNotEmpty()) {
                val selectedCandidates = activeList.filter { isCandidateSelected(it) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${selectedCandidates.size}/${activeList.size} " + tr("winners selected", "فاتح منتخب"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (instituteProfile.signatureThumb.isNotBlank())
                                    tr("Ustad signature ready on all PDFs", "دستخط خودکار شامل ہوں گے")
                                else
                                    tr("Tap pen icon above to add Ustad sign", "دستخط شامل کرنے کیلئے قلم آئیکن دبائیں"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                enabled = selectedCandidates.isNotEmpty() && !isExporting,
                                onClick = { triggerInAppPreview(selectedCandidates) },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("bulk_preview_certificates_btn")
                            ) {
                                if (isExporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                } else {
                                    Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Preview", "پری ویو"), maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = selectedCandidates.isNotEmpty() && !isExporting,
                                onClick = { triggerBulkPrint(selectedCandidates) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("bulk_print_certificates_btn")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("PDF", "PDF"), maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Tab Body
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    0, 1, 2 -> {
                        if (activeList.isEmpty()) {
                            item {
                                EmptyAwardsBanner(
                                    title = tr("No eligible winners yet", "ابھی کوئی اہل فاتح نہیں"),
                                    subtitle = tr(
                                        "Keep marking daily attendance! Students with 100% weekly or 90%+ monthly/yearly attendance appear here automatically.",
                                        "روزانہ حاضری لگاتے رہیں! 100% ہفتہ وار اور 90%+ ماہانہ یا سالانہ حاضری والے بچے یہاں خود آ جائیں گے۔"
                                    )
                                )
                            }
                        } else {
                            items(activeList, key = { it.deterministicAwardId }) { candidate ->
                                AwardCandidateCard(
                                    candidate = candidate,
                                    checked = isCandidateSelected(candidate),
                                    onToggleCheck = { selectedIds[candidate.deterministicAwardId] = it },
                                    onPrintSingle = { triggerInAppPreview(listOf(candidate)) },
                                    onShareWhatsApp = {
                                        ParentShareHelper.openDirectWhatsAppOrShare(
                                            context = context,
                                            rawPhone = candidate.student.parentContact,
                                            message = buildString {
                                                append("Mubarak! \uD83C\uDF1F\n")
                                                append("Institute: ${instituteProfile.instituteName}\n")
                                                append("Student: ${candidate.student.name} (Class ${candidate.student.className}, Roll #${candidate.student.rollNumber})\n")
                                                append("Award: ${candidate.awardTitle} (${candidate.periodLabel})\n")
                                                append("${candidate.citation}\n")
                                                append("Cert No: ${candidate.serialNumber}")
                                            },
                                            chooserTitle = "Share Award Certificate"
                                        )
                                    }
                                )
                            }
                        }
                    }

                    3 -> {
                        // Rising Stars + Most Improved
                        if (activeList.isNotEmpty()) {
                            items(activeList, key = { it.deterministicAwardId }) { candidate ->
                                AwardCandidateCard(
                                    candidate = candidate,
                                    checked = isCandidateSelected(candidate),
                                    onToggleCheck = { selectedIds[candidate.deterministicAwardId] = it },
                                    onPrintSingle = { triggerInAppPreview(listOf(candidate)) },
                                    onShareWhatsApp = {
                                        ParentShareHelper.openDirectWhatsAppOrShare(
                                            context = context,
                                            rawPhone = candidate.student.parentContact,
                                            message = "Mubarak! ${candidate.student.name} earned the ${candidate.awardTitle} (${candidate.periodLabel}) at ${instituteProfile.instituteName}! ${candidate.citation}",
                                            chooserTitle = "Share Award Certificate"
                                        )
                                    }
                                )
                            }
                        }
                        if (bundle.newStudents.isNotEmpty()) {
                            item {
                                Text(
                                    tr("New Students — Welcome Cards", "نئے بچوں کے ویلکم کارڈز"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(bundle.newStudents, key = { "welcome_${it.id}" }) { stu ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFECFDF5),
                                    border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StudentAvatar(
                                            name = stu.name,
                                            colorIndex = stu.avatarColorIndex,
                                            size = 40.dp,
                                            photoThumb = stu.photoThumb
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stu.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${tr("Class", "کلاس")} ${stu.className} • ${tr("Roll #", "رول نمبر ")}${stu.rollNumber}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF065F46)
                                            )
                                            if (stu.parentContact.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(12.dp))
                                                    Text(stu.parentContact, style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                        val isUrduNow = com.example.ui.i18n.LocalAppLanguage.current == com.example.data.model.AppLanguage.URDU
                                        IconButton(
                                            onClick = {
                                                val msg = if (isUrduNow) {
                                                    "السلام علیکم! ${instituteProfile.instituteName} میں ${stu.name} (کلاس ${stu.className}، رول نمبر ${stu.rollNumber}) کو خوش آمدید!"
                                                } else {
                                                    "Assalamu Alaikum! Warm welcome to ${stu.name} (Class ${stu.className}, Roll #${stu.rollNumber}) at ${instituteProfile.instituteName}!"
                                                }
                                                ParentShareHelper.openDirectWhatsAppOrShare(
                                                    context = context,
                                                    rawPhone = stu.parentContact,
                                                    message = msg,
                                                    chooserTitle = if (isUrduNow) "${stu.name} کے والدین کو میسج" else "Message ${stu.name}'s Parent"
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Chat, contentDescription = tr("Direct WhatsApp to Parent", "والدین کو واٹس ایپ میسج"), tint = Color(0xFF059669))
                                        }
                                        OutlinedButton(
                                            onClick = { triggerWelcomePreview(stu) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("Preview", "دیکھیں"))
                                        }
                                    }
                                }
                            }
                        } else if (activeList.isEmpty()) {
                            item {
                                EmptyAwardsBanner(
                                    title = tr("No new or comeback awards yet", "ابھی کوئی نیا یا امپرووڈ ایوارڈ نہیں"),
                                    subtitle = tr(
                                        "Add a new student for a Welcome Card, or keep tracking attendance to spotlight Most Improved learners.",
                                        "نیا بچہ ایڈ کرنے پر ویلکم کارڈ اور حاضری بہتر کرنے والوں کو کم بیک ایوارڈ ملے گا۔"
                                    )
                                )
                            }
                        }
                    }

                    4 -> {
                        if (awardHistory.isEmpty()) {
                            item {
                                EmptyAwardsBanner(
                                    title = tr("No saved certificates yet", "ابھی کوئی سرٹیفکیٹ محفوظ نہیں"),
                                    subtitle = tr(
                                        "Export a certificate from Weekly, Monthly, or Yearly tabs to automatically save it in the Trophy Shelf.",
                                        "ہفتہ وار، ماہانہ یا سالانہ سرٹیفکیٹ ایکسپورٹ کریں تو وہ خود بچے کے ٹرافی شیلف میں محفوظ ہو جائے گا۔"
                                    )
                                )
                            }
                        } else {
                            items(awardHistory, key = { it.id }) { rec ->
                                val stu = studentsById[rec.studentId]
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                        } else {
                                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFFD97706))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stu?.name ?: "Student", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(rec.title, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB45309))
                                            Text(
                                                "${rec.serialNumber} • ${DateUtils.formatFullDate(rec.issuedDateIso)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteAward(rec.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = tr("Delete", "حذف کریں"), tint = MaterialTheme.colorScheme.error)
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

    // Live In-App PDF Preview Dialog for Auto Awards & Welcome Cards
    val activePdf = previewFile
    if (activePdf != null) {
        val welcomeStu = previewWelcomeStudent
        val labels = if (welcomeStu != null) {
            listOf("${welcomeStu.name} • Class ${welcomeStu.className} (#${welcomeStu.rollNumber})")
        } else {
            previewCandidates.map { "${it.student.name} — ${it.awardTitle}" }
        }
        InAppPdfPreviewDialog(
            pdfFile = activePdf,
            title = previewTitle,
            pageLabels = labels,
            isLandscape = previewIsLandscape,
            onMessageCurrentParent = { idx ->
                if (welcomeStu != null) {
                    ParentShareHelper.openDirectWhatsAppOrShare(
                        context = context,
                        rawPhone = welcomeStu.parentContact,
                        message = "Assalamu Alaikum! Warm welcome to ${welcomeStu.name} (Class ${welcomeStu.className}, Roll #${welcomeStu.rollNumber}) at ${instituteProfile.instituteName}!",
                        chooserTitle = "Message ${welcomeStu.name}'s Parent"
                    )
                } else {
                    previewCandidates.getOrNull(idx)?.let { c ->
                        ParentShareHelper.openDirectWhatsAppOrShare(
                            context = context,
                            rawPhone = c.student.parentContact,
                            message = "Mubarak! \uD83C\uDF1F\n${c.student.name} (${c.student.className}, Roll #${c.student.rollNumber}) earned ${c.awardTitle} (${c.periodLabel}) at ${instituteProfile.instituteName}!\nCert No: ${c.serialNumber}",
                            chooserTitle = "Message ${c.student.name}'s Parent"
                        )
                    }
                }
            },
            onSavePdf = {
                if (welcomeStu != null) {
                    pendingWelcomeStudent = welcomeStu
                    welcomePdfLauncher.launch("Welcome_${welcomeStu.name.replace(" ", "_")}.pdf")
                } else {
                    triggerBulkPrint(previewCandidates)
                }
            },
            shareText = "Official certificate(s) from ${instituteProfile.instituteName}.",
            onDismiss = { previewFile = null }
        )
    }
}

@Composable
private fun AwardCandidateCard(
    candidate: AutoAwardCandidate,
    checked: Boolean,
    onToggleCheck: (Boolean) -> Unit,
    onPrintSingle: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val badgeBg = when (candidate.awardType) {
        AwardType.WEEKLY_CHAMPION -> Color(0xFFDBEAFE)
        AwardType.MONTHLY_STAR -> Color(0xFFFEF3C7)
        AwardType.YEARLY_LEGEND -> Color(0xFFFCE7F3)
        AwardType.RISING_STAR -> Color(0xFFD1FAE5)
        AwardType.MOST_IMPROVED -> Color(0xFFEDE9FE)
        AwardType.MANUAL -> Color(0xFFF1F5F9)
    }
    val badgeFg = when (candidate.awardType) {
        AwardType.WEEKLY_CHAMPION -> Color(0xFF1D4ED8)
        AwardType.MONTHLY_STAR -> Color(0xFFB45309)
        AwardType.YEARLY_LEGEND -> Color(0xFFBE185D)
        AwardType.RISING_STAR -> Color(0xFF047857)
        AwardType.MOST_IMPROVED -> Color(0xFF6D28D9)
        AwardType.MANUAL -> Color(0xFF334155)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (checked) badgeFg.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onToggleCheck)
            StudentAvatar(
                name = candidate.student.name,
                colorIndex = candidate.student.avatarColorIndex,
                size = 40.dp,
                photoThumb = candidate.student.photoThumb
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    candidate.student.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Class ${candidate.student.className} • Roll #${candidate.student.rollNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (candidate.student.parentContact.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            candidate.student.parentContact,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF059669),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                if (candidate.awardType == AwardType.MOST_IMPROVED) Icons.Rounded.TrendingUp else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                "${candidate.percentage}% (${candidate.presentDays}/${candidate.totalDays})",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        candidate.serialNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onPrintSingle) {
                Icon(Icons.Rounded.Preview, contentDescription = tr("Preview Certificate", "سرٹیفکیٹ دیکھیں"), tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onShareWhatsApp) {
                Icon(
                    Icons.Rounded.Chat,
                    contentDescription = tr("Direct WhatsApp to Parent", "والدین کو واٹس ایپ میسج"),
                    tint = Color(0xFF059669)
                )
            }
        }
    }
}

@Composable
private fun EmptyAwardsBanner(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(34.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
