package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.InstituteProfile
import com.example.data.model.LessonStatus
import com.example.data.model.RemarkCategory
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.Holiday
import com.example.data.remote.LessonProgress
import com.example.data.remote.Student
import com.example.data.remote.StudentRemark
import com.example.ui.AchievementTier
import com.example.ui.HaajiriAnalytics
import com.example.ui.StudentAchievement
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.AvatarPaletteLight
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ParentShareHelper
import com.example.util.PhotoUtils
import com.example.util.StudentReportCardPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentFormModal(
    initialStudent: Student?,
    availableClasses: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        id: String,
        name: String,
        rollNo: String,
        className: String,
        contact: String,
        colorIdx: Int,
        photoThumb: String
    ) -> Unit,
    onDelete: ((Student) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(initialStudent) { mutableStateOf(initialStudent?.name ?: "") }
    var rollNumber by remember(initialStudent) { mutableStateOf(initialStudent?.rollNumber ?: "") }
    var className by remember(initialStudent) {
        mutableStateOf(initialStudent?.className ?: availableClasses.firstOrNull() ?: "Class 10-A")
    }
    var parentContact by remember(initialStudent) { mutableStateOf(initialStudent?.parentContact ?: "") }
    var colorIndex by remember(initialStudent) {
        mutableIntStateOf(initialStudent?.avatarColorIndex ?: (0 until AvatarPaletteLight.size).random())
    }
    var photoThumb by remember(initialStudent) { mutableStateOf(initialStudent?.photoThumb ?: "") }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var pendingCameraTarget by remember { mutableStateOf<Pair<java.io.File, Uri>?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // 1. Zero-permission Android Photo Picker (Gallery — Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        photoError = null
        isProcessingPhoto = true
        scope.launch {
            val encoded = PhotoUtils.encodeUriToThumbnailBase64(context, uri)
            if (encoded != null) {
                photoThumb = encoded
            } else {
                photoError = "Could not process selected photo."
            }
            isProcessingPhoto = false
        }
    }

    // 2. Zero-permission Camera Capture via FileProvider (System Camera Intent)
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val target = pendingCameraTarget
        pendingCameraTarget = null
        if (!success || target == null) {
            target?.first?.delete()
            return@rememberLauncherForActivityResult
        }
        photoError = null
        isProcessingPhoto = true
        scope.launch {
            val encoded = PhotoUtils.encodeUriToThumbnailBase64(context, target.second)
            target.first.delete()
            if (encoded != null) {
                photoThumb = encoded
            } else {
                photoError = "Could not process captured photo."
            }
            isProcessingPhoto = false
        }
    }

    fun launchCameraCapture() {
        photoError = null
        runCatching {
            val target = PhotoUtils.createTempCameraCaptureTarget(context)
            pendingCameraTarget = target
            cameraCaptureLauncher.launch(target.second)
        }.onFailure { err ->
            pendingCameraTarget?.first?.delete()
            pendingCameraTarget = null
            photoError = if (err is ActivityNotFoundException) {
                "No camera app available on this device."
            } else {
                "Unable to open camera right now."
            }
        }
    }

    // 3. Zero-permission System Contacts Picker for Parent Phone Number
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val rawNumber = cursor.getString(0)?.trim().orEmpty()
                    if (rawNumber.isNotBlank()) {
                        parentContact = rawNumber.take(40)
                    }
                }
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialStudent == null) tr("Add New Student", "نیا طالب علم شامل کریں") else tr("Edit Student", "طالب علم میں ترمیم کریں"),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close modal")
                }
            }

            // Student Photo Picker (Camera + Gallery) + Avatar Color Ring
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isProcessingPhoto) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("student_photo_avatar_button")
                        ) {
                            StudentAvatar(
                                name = name.ifBlank { "ST" },
                                colorIndex = colorIndex,
                                size = 66.dp,
                                photoThumb = photoThumb
                            )
                            if (isProcessingPhoto) {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Student Photo", "طالب علم کی تصویر"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (photoThumb.isNotBlank()) {
                                    Text(
                                        text = tr("Remove", "ہٹائیں"),
                                        color = HaajiriTheme.extendedColors.absent,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { photoThumb = "" }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("remove_student_photo_button")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { launchCameraCapture() },
                                    enabled = !isProcessingPhoto,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("capture_student_camera_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Take photo with camera",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = tr("Camera", "کیمرہ"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        photoError = null
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isProcessingPhoto,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("pick_student_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Choose photo from gallery",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = tr("Gallery", "گیلری"),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    if (photoError != null) {
                        Text(
                            text = photoError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = HaajiriTheme.extendedColors.absent
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Badge color:", "بیج رنگ:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AvatarPaletteLight.forEachIndexed { idx, color ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (colorIndex == idx) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { colorIndex = idx }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 100) name = it },
                label = { Text(tr("Full Name *", "پورا نام *")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { if (it.length <= 30) rollNumber = it },
                    label = { Text(tr("Roll Number *", "رول نمبر *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("student_roll_input")
                )
                OutlinedTextField(
                    value = className,
                    onValueChange = { if (it.length <= 80) className = it },
                    label = { Text(tr("Class / Batch", "کلاس / بیچ")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("student_class_input")
                )
            }

            if (availableClasses.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                value = parentContact,
                onValueChange = { if (it.length <= 40) parentContact = it },
                label = { Text(tr("Parent Contact (Optional)", "والدین کا فون نمبر (اختیاری)")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            runCatching {
                                val pickIntent = Intent(
                                    Intent.ACTION_PICK,
                                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                                )
                                contactPickerLauncher.launch(pickIntent)
                            }
                        },
                        modifier = Modifier.testTag("pick_parent_contact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contacts,
                            contentDescription = tr("Pick from Contacts", "کانٹیکٹس سے منتخب کریں"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_contact_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (initialStudent != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HaajiriTheme.extendedColors.absentContainer)
                            .testTag("delete_student_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete student",
                            tint = HaajiriTheme.extendedColors.absent
                        )
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            initialStudent?.id ?: "",
                            name.trim(),
                            rollNumber.trim().ifEmpty { "—" },
                            className.trim().ifEmpty { "General" },
                            parentContact.trim(),
                            colorIndex,
                            photoThumb
                        )
                        onDismiss()
                    },
                    enabled = name.isNotBlank() && !isProcessingPhoto,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_student_button")
                ) {
                    Text(
                        text = if (initialStudent == null) tr("Add Student", "طالب علم شامل کریں") else tr("Save Changes", "تبدیلیاں محفوظ کریں"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && initialStudent != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("Remove ${initialStudent.name}?", "${initialStudent.name} کو حذف کریں؟")) },
            text = {
                Text(
                    tr(
                        "This will permanently delete this student and all of their attendance history.",
                        "اس سے طالب علم اور ان کی تمام حاضری کا ریکارڈ مستقل طور پر حذف ہو جائے گا۔"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialStudent)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(tr("Remove", "حذف کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentDetailModal(
    student: Student,
    allAttendance: List<AttendanceRecord>,
    holidayByDate: Map<String, Holiday>,
    onDismiss: () -> Unit,
    onEmitMessage: (String) -> Unit = {},
    onCelebrateAchievement: (StudentAchievement) -> Unit = {},
    studentRemarks: List<StudentRemark> = emptyList(),
    studentLessons: List<LessonProgress> = emptyList(),
    instituteProfile: InstituteProfile = InstituteProfile(),
    onAddRemark: (RemarkCategory, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeleteRemark: (String) -> Unit = {},
    onCongratulateParent: (StudentAchievement) -> Unit = {},
    onOpenCertificate: ((Student) -> Unit)? = null,
    onOpenSabaqTracker: (() -> Unit)? = null,
    studentAwards: List<com.example.data.remote.AwardRecord> = emptyList(),
    studentStarCount: Int = 0,
    onExportWelcomeCard: ((Student) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharingPdf by remember { mutableStateOf(false) }
    var isSavingPdf by remember { mutableStateOf(false) }
    var isSharingIdCard by remember { mutableStateOf(false) }
    var showAddRemarkDialog by remember { mutableStateOf(false) }

    val studentRecords = remember(student.id, allAttendance, holidayByDate) {
        allAttendance
            .filter { it.studentId == student.id && it.dateIso !in holidayByDate }
            .sortedByDescending { it.dateIso }
    }
    val recordByDate = remember(studentRecords) {
        studentRecords.associate { it.dateIso to AttendanceStatus.fromCode(it.status) }
    }

    val totalPresent = studentRecords.count { it.status == AttendanceStatus.PRESENT.code }
    val totalAbsent = studentRecords.count { it.status == AttendanceStatus.ABSENT.code }
    val totalLate = studentRecords.count { it.status == AttendanceStatus.LATE.code }
    val totalLeave = studentRecords.count { it.status == AttendanceStatus.LEAVE.code }
    val totalDays = totalPresent + totalAbsent + totalLate
    val pct = if (totalDays == 0) 0 else (((totalPresent + totalLate).toFloat() / totalDays) * 100f).roundToInt()

    val currentStreak = remember(student.id, allAttendance, holidayByDate) {
        HaajiriAnalytics.computeCurrentStreaks(allAttendance, holidayByDate.keys)[student.id] ?: 0
    }
    val achievementTier = remember(pct, totalDays) {
        AchievementTier.forStats(pct, totalDays)
    }

    var monthOffset by remember { mutableIntStateOf(0) }
    val (year, monthZero) = DateUtils.monthYearPair(monthOffset)
    val monthDays = remember(year, monthZero) { DateUtils.daysInMonth(year, monthZero) }
    val startOffset = remember(year, monthZero) { DateUtils.firstDayMondayOffset(year, monthZero) }

    val (weekStartIso, weekEndIso) = remember { DateUtils.weekRange(0) }
    val weekRecords = remember(studentRecords, weekStartIso, weekEndIso) {
        studentRecords.filter { it.dateIso in weekStartIso..weekEndIso }
    }
    val weekActiveCount = weekRecords.count {
        it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code
    }
    val selectedMonthRecords = remember(studentRecords, monthDays) {
        val set = monthDays.toHashSet()
        studentRecords.filter { it.dateIso in set }
    }
    val selectedMonthActive = selectedMonthRecords.count {
        it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isSavingPdf = true
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        StudentReportCardPdfGenerator.writeStudentReportCardPdf(
                            outputStream = out,
                            student = student,
                            allAttendance = allAttendance,
                            holidayByDate = holidayByDate,
                            monthOffset = monthOffset,
                            remarks = studentRemarks,
                            instituteProfile = instituteProfile
                        )
                    } ?: error("Unable to open destination PDF file.")
                }
            }
            isSavingPdf = false
            result.onSuccess {
                onEmitMessage("${student.name}'s Report Card PDF saved!")
            }.onFailure { err ->
                onEmitMessage("Could not save PDF: ${err.message ?: "Error"}")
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudentAvatar(
                    name = student.name,
                    colorIndex = student.avatarColorIndex,
                    size = 56.dp,
                    photoThumb = student.photoThumb
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${tr("Roll", "رول")} #${student.rollNumber} • ${student.className}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (student.parentContact.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = student.parentContact,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // All-time stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusCountChip(
                    label = tr("Present", "حاضر"),
                    count = totalPresent,
                    containerColor = ext.presentContainer,
                    contentColor = ext.onPresentContainer,
                    modifier = Modifier.weight(1f)
                )
                StatusCountChip(
                    label = tr("Absent", "غیر حاضر"),
                    count = totalAbsent,
                    containerColor = ext.absentContainer,
                    contentColor = ext.onAbsentContainer,
                    modifier = Modifier.weight(1f)
                )
                StatusCountChip(
                    label = tr("Late", "تاخیر"),
                    count = totalLate,
                    containerColor = ext.lateContainer,
                    contentColor = ext.onLateContainer,
                    modifier = Modifier.weight(1f)
                )
                if (totalLeave > 0) {
                    StatusCountChip(
                        label = tr("Leave", "رخصت"),
                        count = totalLeave,
                        containerColor = Color(0xFFE0F2FE),
                        contentColor = Color(0xFF0369A1),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Individual Active Star Performer & Achievement Card
            val isStarPerformer = achievementTier != null || currentStreak >= 3
            val starAccent = when (achievementTier) {
                AchievementTier.PERFECT_STAR -> Color(0xFFD97706)
                AchievementTier.TOP_ACTIVE -> ext.present
                AchievementTier.REGULAR_STAR -> MaterialTheme.colorScheme.primary
                null -> if (currentStreak >= 3) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
            }
            val celebrationObj = remember(student, achievementTier, pct, totalPresent, totalLate, totalDays, currentStreak) {
                val tier = achievementTier ?: if (currentStreak >= 3) AchievementTier.REGULAR_STAR else null
                tier?.let {
                    StudentAchievement(
                        student = student,
                        tier = it,
                        periodLabel = "Overall Profile",
                        presentDays = totalPresent + totalLate,
                        totalMarkedDays = totalDays,
                        percentage = pct,
                        currentStreak = currentStreak,
                        highlightReason = buildString {
                            append("$pct% attendance (${totalPresent + totalLate}/$totalDays days)")
                            if (currentStreak >= 2) append(" • $currentStreak-day active streak")
                        }
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isStarPerformer) Color(0xFFFFFBEB) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isStarPerformer) Color(0xFFF59E0B).copy(alpha = 0.65f) else ext.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .then(
                        if (celebrationObj != null) {
                            Modifier.clickable { onCelebrateAchievement(celebrationObj) }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("student_detail_achievement_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Achievement status",
                            tint = starAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isStarPerformer) {
                                    "Active Star Performer & Achievements"
                                } else {
                                    "Achievement Progress"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isStarPerformer) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    achievementTier != null -> "${achievementTier.title} • Tap to celebrate"
                                    currentStreak >= 3 -> "$currentStreak-day active attendance streak • Tap to celebrate"
                                    totalDays == 0 -> "Mark attendance to unlock Regular Star & Top Active badges"
                                    else -> "Reach 80%+ over 2+ marked days to unlock Regular Star badge"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isStarPerformer) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (achievementTier != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = starAccent.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = starAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = achievementTier.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = starAccent
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr("Streak: ${currentStreak}d", "مسلسل: $currentStreak دن"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tr("Week: $weekActiveCount/${weekRecords.size}d", "ہفتہ: $weekActiveCount/${weekRecords.size}"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tr("Month: $selectedMonthActive/${selectedMonthRecords.size}d", "ماہ: $selectedMonthActive/${selectedMonthRecords.size}"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (celebrationObj != null) {
                        OutlinedButton(
                            onClick = { onCongratulateParent(celebrationObj) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.present.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.present),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .testTag("student_detail_congratulate_parent_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Congratulate Parent on WhatsApp", "والدین کو واٹس ایپ پر مبارکباد دیں"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // 1-Tap Individual Student Report Card PDF (Share + Save), QR ID Card & Message Parent Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val shareLang = com.example.ui.i18n.LocalAppLanguage.current
                    Button(
                        onClick = {
                            if (isSharingPdf) return@Button
                            isSharingPdf = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    ParentShareHelper.shareStudentReportCardPdf(
                                        context = context,
                                        student = student,
                                        allAttendance = allAttendance,
                                        holidayByDate = holidayByDate,
                                        monthOffset = monthOffset,
                                        remarks = studentRemarks,
                                        instituteProfile = instituteProfile,
                                        language = shareLang
                                    )
                                }
                                isSharingPdf = false
                                result.onFailure { err ->
                                    onEmitMessage("Could not share report card: ${err.message ?: "Error"}")
                                }
                            }
                        },
                        enabled = !isSharingPdf && !isSavingPdf && !isSharingIdCard,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("share_student_report_card_pdf_button")
                    ) {
                        if (isSharingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Sharing PDF...", "PDF شیئر ہو رہی ہے..."), style = MaterialTheme.typography.labelMedium)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Share Report PDF", "رپورٹ PDF شیئر"), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val safeName = student.name
                                .lowercase()
                                .replace(Regex("[^a-z0-9]+"), "-")
                                .trim('-')
                                .ifBlank { "student" }
                            savePdfLauncher.launch("haajiri-report-card-$safeName.pdf")
                        },
                        enabled = !isSharingPdf && !isSavingPdf && !isSharingIdCard,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("download_student_report_card_pdf_button")
                    ) {
                        if (isSavingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Save report card PDF",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("Save PDF", "PDF محفوظ"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val summaryShareLang = com.example.ui.i18n.LocalAppLanguage.current
                    FilledTonalButton(
                        onClick = {
                            ParentShareHelper.shareStudentSummaryToParent(
                                context = context,
                                student = student,
                                allAttendance = allAttendance,
                                holidayByDate = holidayByDate,
                                monthOffset = monthOffset,
                                instituteProfile = instituteProfile,
                                language = summaryShareLang
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(44.dp)
                            .testTag("share_student_parent_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("WhatsApp", "واٹس ایپ"), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = {
                            if (isSharingIdCard) return@OutlinedButton
                            isSharingIdCard = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    ParentShareHelper.shareStudentIdCardsPdf(
                                        context = context,
                                        students = listOf(student),
                                        instituteProfile = instituteProfile,
                                        titleSlug = student.name
                                    )
                                }
                                isSharingIdCard = false
                                res.onFailure { err ->
                                    onEmitMessage("Could not generate ID card: ${err.message ?: "Error"}")
                                }
                            }
                        },
                        enabled = !isSharingIdCard && !isSharingPdf && !isSavingPdf,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(44.dp)
                            .testTag("student_detail_id_card_pdf_button")
                    ) {
                        if (isSharingIdCard) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("ID Card", "آئی ڈی کارڈ"), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (onOpenCertificate != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenCertificate(student)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB45309)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .height(44.dp)
                                .testTag("student_detail_certificate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Certificate", "سرٹیفکیٹ"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Trophy Shelf (Won Certificates + Star Points) & Welcome Card Button
                if (studentAwards.isNotEmpty() || studentStarCount > 0 || onExportWelcomeCard != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFCD34D)),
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
                                    text = "★ $studentStarCount " + tr("Stars", "ستارے") + "  •  \uD83C\uDFC6 ${studentAwards.size} " + tr("Certificates", "سرٹیفکیٹس"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                                if (studentAwards.isNotEmpty()) {
                                    Text(
                                        text = studentAwards.take(2).joinToString(" • ") { it.title },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFB45309),
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (onExportWelcomeCard != null) {
                                OutlinedButton(
                                    onClick = { onExportWelcomeCard(student) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(tr("Welcome PDF", "ویلکم کارڈ"), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Attendance Calendar Heatmap
            Surface(
                shape = RoundedCornerShape(20.dp),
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
                        IconButton(onClick = { monthOffset -= 1 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month"
                            )
                        }
                        Text(
                            text = DateUtils.monthLabel(monthOffset),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(
                            onClick = { if (monthOffset < 0) monthOffset += 1 },
                            enabled = monthOffset < 0
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month"
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val totalCells = startOffset + monthDays.size
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayIdx = cellIndex - startOffset
                                if (dayIdx in monthDays.indices) {
                                    val iso = monthDays[dayIdx]
                                    val isHoliday = iso in holidayByDate
                                    val status = recordByDate[iso]
                                    val bg = when {
                                        isHoliday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                        status == AttendanceStatus.PRESENT -> ext.present
                                        status == AttendanceStatus.ABSENT -> ext.absent
                                        status == AttendanceStatus.LATE -> ext.late
                                        status == AttendanceStatus.LEAVE -> Color(0xFF0284C7)
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    val fg = when {
                                        isHoliday -> MaterialTheme.colorScheme.primary
                                        status != null -> Color.White
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isHoliday) "H" else (dayIdx + 1).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (status != null || isHoliday) FontWeight.Bold else FontWeight.Normal,
                                                color = fg
                                            )
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeatmapLegendDot(tr("Present", "حاضر"), ext.present)
                        HeatmapLegendDot(tr("Absent", "غیر حاضر"), ext.absent)
                        HeatmapLegendDot(tr("Late", "تاخیر"), ext.late)
                        HeatmapLegendDot(tr("Leave", "رخصت"), Color(0xFF0284C7))
                        HeatmapLegendDot(tr("Holiday", "تعطیل"), MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Sabaq / Lesson Progress Preview Card
            if (studentLessons.isNotEmpty() || onOpenSabaqTracker != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tr("Sabaq / Lesson Progress", "سبق اور نصاب کی پیشرفت"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (onOpenSabaqTracker != null) {
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenSabaqTracker()
                                    }
                                ) {
                                    Text(tr("Manage", "انتظام"))
                                }
                            }
                        }
                        if (studentLessons.isEmpty()) {
                            Text(
                                text = tr(
                                    "No Sabaq or syllabus milestone logged yet.",
                                    "ابھی کوئی سبق یا نصاب کا ریکارڈ شامل نہیں ہوا۔"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            studentLessons.take(3).forEach { lesson ->
                                val st = LessonStatus.fromCode(lesson.status)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${lesson.subject}: ${lesson.currentLesson}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        if (lesson.notes.isNotBlank()) {
                                            Text(
                                                text = lesson.notes,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = st.localizedLabel(lang),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Teacher Remarks, Behaviour & Test Marks Section (also appears on PDF Report Card!)
            Surface(
                shape = RoundedCornerShape(20.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Grade,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = tr("Remarks & Test Marks", "اساتذہ کی رائے اور ٹیسٹ نمبر"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = tr("Included automatically in Report Card PDF", "رپورٹ کارڈ پی ڈی ایف میں خودکار شامل ہوگا"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { showAddRemarkDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("add_student_remark_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Add", "شامل کریں"), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (studentRemarks.isEmpty()) {
                        Text(
                            text = tr(
                                "No teacher remarks or test scores logged yet. Tap Add to record class performance, behaviour, or test marks.",
                                "ابھی کوئی تبصرہ یا ٹیسٹ نمبر درج نہیں۔ کارکردگی، اخلاق یا ٹیسٹ نمبر شامل کرنے کے لیے 'شامل کریں' پر ٹیپ کریں۔"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            studentRemarks.take(10).forEach { remark ->
                                val cat = RemarkCategory.fromCode(remark.category)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = cat.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (remark.scoreText.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = ext.presentContainer
                                                    ) {
                                                        Text(
                                                            text = remark.scoreText,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = ext.onPresentContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = DateUtils.formatMediumDate(remark.dateIso),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = remark.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            if (remark.comment.isNotBlank()) {
                                                Text(
                                                    text = remark.comment,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteRemark(remark.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete remark",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

            Text(
                text = tr("Recent Attendance Log", "حالیہ حاضری کا ریکارڈ"),
                style = MaterialTheme.typography.titleMedium
            )

            if (studentRecords.isEmpty()) {
                Text(
                    text = tr("No attendance records logged yet.", "ابھی کوئی حاضری ریکارڈ نہیں ہے۔"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    studentRecords.take(20).forEach { rec ->
                        val status = AttendanceStatus.fromCode(rec.status) ?: AttendanceStatus.PRESENT
                        val session = AttendanceSession.fromCode(rec.session)
                        val (bg, fg) = when (status) {
                            AttendanceStatus.PRESENT -> ext.presentContainer to ext.onPresentContainer
                            AttendanceStatus.ABSENT -> ext.absentContainer to ext.onAbsentContainer
                            AttendanceStatus.LATE -> ext.lateContainer to ext.onLateContainer
                            AttendanceStatus.LEAVE -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatFullDate(rec.dateIso),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (session != AttendanceSession.MORNING) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = session.localizedShortLabel(lang),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (rec.note.isNotBlank()) {
                                    Text(
                                        text = "${tr("Note:", "نوٹ:")} ${rec.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bg
                            ) {
                                Text(
                                    text = status.localizedLabel(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }

    if (showAddRemarkDialog) {
        AddStudentRemarkDialog(
            studentName = student.name,
            onDismiss = { showAddRemarkDialog = false },
            onSave = { category, title, score, comment ->
                showAddRemarkDialog = false
                onAddRemark(category, title, score, comment)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddStudentRemarkDialog(
    studentName: String,
    onDismiss: () -> Unit,
    onSave: (RemarkCategory, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf(RemarkCategory.REMARK) }
    var title by remember { mutableStateOf("") }
    var scoreText by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    val presets = remember {
        listOf(
            "Very good in class",
            "Excellent discipline",
            "Neat homework",
            "Needs daily revision",
            "Improved reading"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Grade,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(tr("Add Remark / Test Marks", "تبصرہ / ٹیسٹ نمبر شامل کریں")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = studentName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val dLang = com.example.ui.i18n.LocalAppLanguage.current
                    RemarkCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    when (cat) {
                                        RemarkCategory.REMARK -> com.example.ui.i18n.tr(dLang, "Teacher Remark", "استاد کی رائے")
                                        RemarkCategory.TEST -> com.example.ui.i18n.tr(dLang, "Test Marks", "ٹیسٹ نمبر")
                                        RemarkCategory.BEHAVIOUR -> com.example.ui.i18n.tr(dLang, "Behaviour", "اخلاق و رویہ")
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = {
                        Text(
                            when (category) {
                                RemarkCategory.TEST -> tr("Test / Subject Name *", "ٹیسٹ / مضمون کا نام *")
                                RemarkCategory.BEHAVIOUR -> tr("Behaviour Title *", "اخلاق کا عنوان *")
                                RemarkCategory.REMARK -> tr("Remark Heading *", "رائے کا عنوان *")
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (category) {
                                RemarkCategory.TEST -> tr("e.g., Weekly Surah / Math Test", "مثلاً: ہفتہ وار سورۃ / ریاضی ٹیسٹ")
                                RemarkCategory.BEHAVIOUR -> tr("e.g., Respectful & attentive", "مثلاً: باادب اور متوجہ")
                                RemarkCategory.REMARK -> tr("e.g., Great class participation", "مثلاً: کلاس میں بہترین کارکردگی")
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("remark_title_input")
                )

                if (category == RemarkCategory.TEST) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { if (it.length <= 30) scoreText = it },
                        label = { Text(tr("Score / Marks (e.g., 18/20 or A+)", "نمبر (مثلاً: 18/20 یا A+)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remark_score_input")
                    )
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 240) comment = it },
                    label = { Text(tr("Details / Teacher Comment (Optional)", "تفصیل / استاد کی رائے (اختیاری)")) },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("remark_comment_input")
                )

                if (category != RemarkCategory.TEST) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = title.equals(preset, ignoreCase = true),
                                onClick = { title = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim().ifBlank { category.label }
                    onSave(category, cleanTitle, scoreText.trim(), comment.trim())
                },
                enabled = title.isNotBlank() || scoreText.isNotBlank() || comment.isNotBlank(),
                modifier = Modifier.testTag("save_student_remark_button")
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceNoteDialog(
    studentName: String,
    dateIso: String,
    status: AttendanceStatus,
    initialNote: String,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }
    val presets = listOf(
        tr("Sick leave", "بیماری کی رخصت"),
        tr("Family event", "خاندانی تقریب"),
        tr("Medical visit", "ڈاکٹر کے پاس جانا"),
        tr("Transport delay", "سفر میں تاخیر"),
        tr("Prior permission", "پیشگی اجازت")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = tr("Attendance Note", "حاضری نوٹ / وجہ"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$studentName • ${status.localizedLabel(lang)} • ${DateUtils.formatMediumDate(dateIso)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 160) noteText = it },
                    label = { Text(tr("Reason or teacher note", "وجہ یا استاد کا نوٹ")) },
                    placeholder = { Text(tr("e.g., Sick leave, arrived 15 min late...", "مثلاً: طبی رخصت یا 15 منٹ تاخیر...")) },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attendance_note_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = noteText.equals(preset, ignoreCase = true),
                            onClick = { noteText = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveNote(noteText.trim()) },
                modifier = Modifier.testTag("save_attendance_note_button")
            ) {
                Text(tr("Save Note", "نوٹ محفوظ کریں"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialNote.isNotBlank()) {
                    TextButton(onClick = { onSaveNote("") }) {
                        Text(tr("Clear", "صاف کریں"), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(tr("Cancel", "منسوخ"))
                }
            }
        }
    )
}

@Composable
private fun HeatmapLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
