package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.remote.Student
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.ParentShareHelper
import com.example.util.PhotoUtils
import com.example.util.QrCodeUtils
import com.example.util.StudentIdCardPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Printable Student QR ID Card Studio & School / Maktab Profile Editor:
 * - Teachers customize School/Maktab Name, Teacher/Ustad Name, Phone, Address, Academic Session, Subtitle
 * - Live preview of a real Student QR ID Card
 * - Export printable A4 sheet (8 cards/page) for All Classes or a specific Class, or open Live QR Scanner
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdCardStudioSheet(
    students: List<Student>,
    availableClasses: List<String>,
    instituteProfile: InstituteProfile,
    onSaveInstituteProfile: (InstituteProfile) -> Unit,
    onOpenQrScanner: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedClass by remember { mutableStateOf<String?>(null) }
    var editingProfile by remember { mutableStateOf(instituteProfile.teacherName.isBlank()) }

    var instName by remember(instituteProfile) { mutableStateOf(instituteProfile.instituteName) }
    var teacherName by remember(instituteProfile) { mutableStateOf(instituteProfile.teacherName) }
    var contactPhone by remember(instituteProfile) { mutableStateOf(instituteProfile.contactPhone) }
    var address by remember(instituteProfile) { mutableStateOf(instituteProfile.address) }
    var academicYear by remember(instituteProfile) { mutableStateOf(instituteProfile.academicYear) }
    var cardSubtitle by remember(instituteProfile) { mutableStateOf(instituteProfile.cardSubtitle) }
    var logoThumb by remember(instituteProfile) { mutableStateOf(instituteProfile.logoThumb) }
    var isProcessingLogo by remember { mutableStateOf(false) }

    var isExporting by remember { mutableStateOf(false) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessingLogo = true
        scope.launch {
            val encoded = PhotoUtils.encodeUriToThumbnailBase64(context, uri)
            if (encoded != null) {
                logoThumb = encoded
            } else {
                onEmitMessage("Could not process logo image.")
            }
            isProcessingLogo = false
        }
    }

    val draftProfile = InstituteProfile(
        instituteName = instName.ifBlank { "Haajiri Academy" },
        teacherName = teacherName,
        contactPhone = contactPhone,
        address = address,
        academicYear = academicYear.ifBlank { "2026-2027" },
        cardSubtitle = cardSubtitle.ifBlank { "Student Identity Card" },
        defaultMonthlyFee = instituteProfile.defaultMonthlyFee,
        logoThumb = logoThumb
    )

    val filteredStudents = remember(students, selectedClass) {
        if (selectedClass == null) students else students.filter { it.className == selectedClass }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null || filteredStudents.isEmpty()) return@rememberLauncherForActivityResult
        isExporting = true
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        StudentIdCardPdfGenerator.writeIdCardsPdf(
                            outputStream = out,
                            students = filteredStudents,
                            profile = draftProfile
                        )
                    } ?: error("Unable to open PDF output file.")
                }
            }
            isExporting = false
            result.onSuccess {
                onEmitMessage("Saved ${filteredStudents.size} Student QR ID Cards PDF!")
            }.onFailure { err ->
                onEmitMessage("Could not save ID Cards PDF: ${err.message ?: "Error"}")
            }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = tr("Student QR ID Cards", "طلبہ QR شناختی کارڈز"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr("Print ID cards & scan QR to mark Present", "کارڈ پرنٹ کریں اور QR اسکین سے حاضری لگائیں"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close ID card studio")
                }
            }

            // School / Maktab & Teacher Details Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = tr("School / Maktab & Logo", "اسکول / مکتب اور لوگو"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${draftProfile.instituteName}${if (draftProfile.teacherName.isNotBlank()) " • ${draftProfile.teacherName}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { editingProfile = !editingProfile },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("toggle_edit_institute_profile")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (editingProfile) tr("Hide", "چھپائیں") else tr("Edit", "ترمیم"), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (editingProfile) {
                        // School / Maktab Logo Upload Row
                        val decodedLogo = remember(logoThumb) { PhotoUtils.decodeThumbnailCached(logoThumb) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (decodedLogo != null) {
                                        Image(
                                            bitmap = decodedLogo,
                                            contentDescription = "School logo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("School / Maktab Logo", "اسکول / مکتب کا لوگو"),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = tr("Printed on ID Cards, Report Cards & Certificates", "آئی ڈی کارڈز، رپورٹس اور سرٹیفکیٹس پر پرنٹ ہوگا"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        logoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isProcessingLogo,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("upload_school_logo_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (logoThumb.isBlank()) tr("Logo", "لوگو") else tr("Change", "بدلیں"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (logoThumb.isNotBlank()) {
                                    IconButton(
                                        onClick = { logoThumb = "" },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("remove_school_logo_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove logo",
                                            tint = ext.absent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = instName,
                            onValueChange = { if (it.length <= 80) instName = it },
                            label = { Text(tr("School / Maktab / Institute Name *", "اسکول / مکتب / ادارے کا نام *")) },
                            placeholder = { Text(tr("e.g., Al-Noor Maktab & Academy", "مثلاً: النور مکتب و اکیڈمی")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("idcard_institute_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = teacherName,
                                onValueChange = { if (it.length <= 60) teacherName = it },
                                label = { Text(tr("Teacher / Ustad Name", "استاد کا نام")) },
                                placeholder = { Text(tr("e.g., Ustad Altaf", "مثلاً: استاد الطاف")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("idcard_teacher_name_input")
                            )
                            OutlinedTextField(
                                value = academicYear,
                                onValueChange = { if (it.length <= 30) academicYear = it },
                                label = { Text(tr("Session", "تعلیمی سال")) },
                                placeholder = { Text("2026-2027") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { if (it.length <= 30) contactPhone = it },
                                label = { Text(tr("Office / Teacher Phone", "فون نمبر")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cardSubtitle,
                                onValueChange = { if (it.length <= 50) cardSubtitle = it },
                                label = { Text(tr("Card Subtitle", "کارڈ ذیلی عنوان")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { if (it.length <= 120) address = it },
                            label = { Text(tr("School / Maktab Address", "ادارے کا پتہ")) },
                            placeholder = { Text(tr("e.g., Main Road, Near City Center", "مثلاً: مین روڈ، جامع مسجد کے قریب")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveInstituteProfile(draftProfile)
                                editingProfile = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("save_institute_profile_button")
                        ) {
                            Text(tr("Save School & Teacher Details", "اسکول اور استاد کی تفصیل محفوظ کریں"))
                        }
                    }
                }
            }

            // Class Filter Chips
            if (availableClasses.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedClass == null,
                        onClick = { selectedClass = null },
                        label = { Text(tr("All (${students.size})", "سب (${students.size})")) }
                    )
                    availableClasses.forEach { cls ->
                        val count = students.count { it.className == cls }
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = if (selectedClass == cls) null else cls },
                            label = { Text("$cls ($count)") }
                        )
                    }
                }
            }

            // Live Visual ID Card Preview (first student in filter)
            val previewStudent = filteredStudents.firstOrNull()
            if (previewStudent != null) {
                Text(
                    text = tr(
                        "Live ID Card Preview (${filteredStudents.size} ready to print)",
                        "لائیو آئی ڈی کارڈ پری ویو (${filteredStudents.size} پرنٹ کے لیے تیار)"
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StudentIdCardVisualPreview(
                    student = previewStudent,
                    profile = draftProfile
                )
            } else {
                Text(
                    text = tr(
                        "Add at least one student to generate QR ID Cards.",
                        "کیو آر آئی ڈی کارڈ بنانے کے لیے کم از کم ایک طالب علم شامل کریں۔"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Export / Share / Scan Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveInstituteProfile(draftProfile)
                        val slug = (selectedClass ?: "all-classes")
                            .lowercase()
                            .replace(Regex("[^a-z0-9]+"), "-")
                            .trim('-')
                        savePdfLauncher.launch("haajiri-id-cards-$slug.pdf")
                    },
                    enabled = filteredStudents.isNotEmpty() && !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("download_id_cards_pdf_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Save Print PDF", "پرنٹ PDF محفوظ"))
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (isExporting || filteredStudents.isEmpty()) return@OutlinedButton
                        onSaveInstituteProfile(draftProfile)
                        isExporting = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                ParentShareHelper.shareStudentIdCardsPdf(
                                    context = context,
                                    students = filteredStudents,
                                    instituteProfile = draftProfile,
                                    titleSlug = selectedClass ?: "all-students"
                                )
                            }
                            isExporting = false
                            result.onFailure { err ->
                                onEmitMessage("Share failed: ${err.message ?: "Error"}")
                            }
                        }
                    },
                    enabled = filteredStudents.isNotEmpty() && !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("share_id_cards_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(tr("Share PDF", "PDF شیئر"))
                }
            }

            FilledTonalButton(
                onClick = {
                    onSaveInstituteProfile(draftProfile)
                    onDismiss()
                    onOpenQrScanner()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_qr_scanner_from_studio_button")
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr("Open Live QR Camera Scanner", "لائیو QR کیمرہ اسکینر کھولیں"))
            }
        }
    }
}

@Composable
fun StudentIdCardVisualPreview(
    student: Student,
    profile: InstituteProfile,
    modifier: Modifier = Modifier
) {
    val qrBitmap = remember(student.id) {
        QrCodeUtils.generateQrBitmap(QrCodeUtils.studentQrPayload(student.id), 220)
    }
    val logoBitmap = remember(profile.logoThumb) {
        PhotoUtils.decodeThumbnailCached(profile.logoThumb)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Indigo Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF3730A3))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (logoBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, Color.White, CircleShape)
                        ) {
                            Image(
                                bitmap = logoBitmap,
                                contentDescription = "Institute logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.instituteName.ifBlank { "Haajiri Academy" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile.cardSubtitle.ifBlank { "Student Identity Card" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0E7FF),
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF4F46E5)
                    ) {
                        Text(
                            text = profile.academicYear.ifBlank { "2026-2027" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0xFFF59E0B))
            )

            // Body: Student Photo + Info on left, Real QR Code on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudentAvatar(
                            name = student.name,
                            colorIndex = student.avatarColorIndex,
                            size = 48.dp,
                            photoThumb = student.photoThumb
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${student.className} • ${tr("Roll #", "رول نمبر ")}${student.rollNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF4F46E5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (student.parentContact.isNotBlank()) {
                        Text(
                            text = "${tr("Parent", "والدین")}: ${student.parentContact}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF475569),
                            maxLines = 1
                        )
                    }
                    if (profile.teacherName.isNotBlank()) {
                        Text(
                            text = "${tr("Teacher", "استاد")}: ${profile.teacherName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF1E293B),
                            maxLines = 1
                        )
                    }
                }

                // Scannable QR Box
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = tr("QR code for ${student.name}", "${student.name} کا کیو آر کوڈ"),
                                modifier = Modifier
                                    .size(78.dp)
                                    .padding(4.dp)
                            )
                        }
                    }
                    Text(
                        text = tr("SCAN ATTENDANCE", "حاضری اسکین کریں"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF3730A3)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = profile.address.ifBlank { profile.contactPhone.ifBlank { tr("Official Student Identity Card", "سرکاری طالب علم شناختی کارڈ") } },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Teacher Sign", "دستخط استاد"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}
