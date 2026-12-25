package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.InstituteProfile
import com.example.data.model.LessonStatus
import com.example.data.model.NoticeCategory
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.ClassNotice
import com.example.data.remote.ExamRecord
import com.example.data.remote.Holiday
import com.example.data.remote.LessonProgress
import com.example.data.remote.Student
import com.example.data.remote.StudentRemark
import com.example.ui.StudentAchievement
import com.example.ui.StudentAttentionAlert
import com.example.ui.i18n.localizedBadgeLabel
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedReason
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.localizedTitle
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * Direct 1-tap WhatsApp, SMS, and PDF sharing helper for Haajiri:
 * - Direct WhatsApp chat to a student's saved parent number (auto-normalizes 10-digit numbers)
 * - Individual Student Report Card PDF & Student QR ID Card PDF (via FileProvider)
 * - Star Performer Parent Appreciation message
 * - Monthly Fee Reminder message
 * - Homework / Class Notice Broadcast & 1-tap Parent Send
 */
object ParentShareHelper {

    private fun signatureLine(profile: InstituteProfile?, language: AppLanguage = AppLanguage.ENGLISH): String {
        val inst = profile?.instituteName?.trim().orEmpty()
        val teacher = profile?.teacherName?.trim().orEmpty()
        return when {
            teacher.isNotEmpty() && inst.isNotEmpty() -> "— $teacher، $inst"
            inst.isNotEmpty() -> "— $inst"
            teacher.isNotEmpty() -> "— $teacher"
            language == AppLanguage.URDU -> "— حاضری ایپ کے ذریعے بھیجا گیا"
            else -> "— Sent via Haajiri"
        }.let { if (language == AppLanguage.URDU) it else it.replace("،", ",") }
    }

    /**
     * Normalizes saved parent phone numbers for direct WhatsApp deep links (`api.whatsapp.com/send?phone=...`):
     * - Strips spaces, hyphens, parentheses, and leading `+` or `00`.
     * - Removes leading `0` on local 11-digit numbers (e.g., `09876543210` -> `919876543210`).
     * - Automatically prefixes `91` on standard 10-digit numbers without a country code.
     * - Preserves explicit international numbers (11–15 digits) as-is.
     */
    fun normalizeWhatsAppDigits(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isEmpty()) return ""
        val hadPlus = trimmed.startsWith("+")
        var digits = trimmed.filter { it.isDigit() }
        if (digits.startsWith("00") && digits.length > 10) {
            digits = digits.drop(2)
        }
        if (!hadPlus && digits.length == 11 && digits.startsWith("0")) {
            digits = "91" + digits.drop(1)
        } else if (!hadPlus && digits.length == 10) {
            digits = "91$digits"
        }
        return if (digits.length in 7..15) digits else ""
    }

    fun shareStudentReportCardPdf(
        context: Context,
        student: Student,
        allAttendance: List<AttendanceRecord>,
        holidayByDate: Map<String, Holiday>,
        monthOffset: Int,
        remarks: List<StudentRemark> = emptyList(),
        instituteProfile: InstituteProfile = InstituteProfile(),
        language: AppLanguage = AppLanguage.ENGLISH
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val safeName = student.name
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "student" }
            .take(28)
        val outFile = File(dir, "haajiri-report-card-$safeName.pdf")
        FileOutputStream(outFile).use { stream ->
            StudentReportCardPdfGenerator.writeStudentReportCardPdf(
                outputStream = stream,
                student = student,
                allAttendance = allAttendance,
                holidayByDate = holidayByDate,
                monthOffset = monthOffset,
                remarks = remarks,
                instituteProfile = instituteProfile
            )
        }
        val subject = if (language == AppLanguage.URDU) {
            "${student.name} — حاضری رپورٹ کارڈ"
        } else {
            "${student.name} — Attendance Report Card"
        }
        val body = if (language == AppLanguage.URDU) {
            "السلام علیکم! براہِ کرم ${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) کا حاضری رپورٹ کارڈ ملاحظہ فرمائیں۔\n${signatureLine(instituteProfile, language)}"
        } else {
            "Please find attached the attendance report card for ${student.name} (Roll #${student.rollNumber}, ${student.className}).\n${signatureLine(instituteProfile, language)}"
        }
        val chooser = if (language == AppLanguage.URDU) {
            "${student.name} کا رپورٹ کارڈ شیئر کریں"
        } else {
            "Share ${student.name}'s Report Card"
        }
        sharePdfFile(
            context = context,
            pdfFile = outFile,
            subject = subject,
            body = body,
            chooserTitle = chooser
        )
    }

    fun shareStudentIdCardsPdf(
        context: Context,
        students: List<Student>,
        instituteProfile: InstituteProfile,
        titleSlug: String
    ): Result<Unit> = runCatching {
        require(students.isNotEmpty()) { "No students selected for ID card generation." }
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val safeSlug = titleSlug.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "id-cards" }
        val outFile = File(dir, "haajiri-id-cards-$safeSlug.pdf")
        FileOutputStream(outFile).use { stream ->
            StudentIdCardPdfGenerator.writeIdCardsPdf(
                outputStream = stream,
                students = students,
                profile = instituteProfile
            )
        }
        sharePdfFile(
            context = context,
            pdfFile = outFile,
            subject = "${instituteProfile.instituteName} — Student QR ID Cards",
            body = "Printable Student QR ID Cards (${students.size} ${if (students.size == 1) "card" else "cards"}) for ${instituteProfile.instituteName}.",
            chooserTitle = "Share Student ID Cards PDF"
        )
    }

    fun shareCertificatePdf(
        context: Context,
        student: Student,
        awardTitle: String,
        citation: String,
        dateIso: String,
        instituteProfile: InstituteProfile
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val safeName = student.name
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "student" }
            .take(28)
        val outFile = File(dir, "haajiri-certificate-$safeName.pdf")
        FileOutputStream(outFile).use { stream ->
            CertificatePdfGenerator.writeCertificatePdf(
                outputStream = stream,
                student = student,
                awardTitle = awardTitle,
                citation = citation,
                dateIso = dateIso,
                profile = instituteProfile
            )
        }
        sharePdfFile(
            context = context,
            pdfFile = outFile,
            subject = "$awardTitle — ${student.name}",
            body = "Congratulations! Please find attached the \"$awardTitle\" certificate for ${student.name} (Roll #${student.rollNumber}, ${student.className}).\n${signatureLine(instituteProfile)}",
            chooserTitle = "Share ${student.name}'s Certificate"
        )
    }

    fun writeBulkCertificatesPreviewFile(
        context: Context,
        items: List<CertificatePdfGenerator.BulkCertificateItem>,
        instituteProfile: InstituteProfile,
        fileName: String = "haajiri-bulk-certificates.pdf"
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val safeFile = fileName.replace(Regex("[^a-zA-Z0-9._-]+"), "_")
        val outFile = File(dir, safeFile)
        FileOutputStream(outFile).use { stream ->
            CertificatePdfGenerator.writeBulkCertificatesPdf(
                outputStream = stream,
                items = items,
                profile = instituteProfile
            )
        }
        outFile
    }

    fun shareExamResultPdf(
        context: Context,
        exam: ExamRecord,
        students: List<Student>,
        instituteProfile: InstituteProfile
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val safeTitle = exam.title
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "exam-result" }
            .take(28)
        val outFile = File(dir, "haajiri-result-$safeTitle.pdf")
        FileOutputStream(outFile).use { stream ->
            ExamResultPdfGenerator.writeExamResultPdf(
                outputStream = stream,
                exam = exam,
                students = students,
                profile = instituteProfile
            )
        }
        sharePdfFile(
            context = context,
            pdfFile = outFile,
            subject = "${exam.title} (${exam.subject}) — Result Sheet",
            body = "Class Result Sheet for ${exam.title} — ${exam.subject} (${exam.className}).\n${signatureLine(instituteProfile)}",
            chooserTitle = "Share Exam Result Sheet PDF"
        )
    }

    fun shareStudentExamResultToParent(
        context: Context,
        student: Student,
        exam: ExamRecord,
        obtainedMarks: Int,
        rank: Int,
        totalStudents: Int,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val maxM = exam.maxMarks.coerceAtLeast(1)
        val pct = ((obtainedMarks.toFloat() / maxM) * 100f).roundToInt()
        val grade = ExamResultPdfGenerator.gradeForPercent(pct, obtainedMarks >= exam.passMarks)
        val passed = obtainedMarks >= exam.passMarks
        val message = if (language == AppLanguage.URDU) {
            val statusLabel = if (passed) "کامیاب" else "مزید محنت کی ضرورت"
            buildString {
                append("السلام علیکم!\n")
                append("امتحانی نتیجہ — ${exam.title}\n")
                append("مضمون: ${exam.subject} • ${DateUtils.formatFullDate(exam.dateIso)}\n\n")
                append("طالب علم: ${student.name} (رول نمبر ${student.rollNumber}، ${student.className})\n")
                append("نمبر: $obtainedMarks / $maxM ($pct%)\n")
                append("گریڈ: $grade • نتیجہ: $statusLabel\n")
                if (rank > 0 && totalStudents > 0) {
                    append("کلاس پوزیشن: $totalStudents میں سے نمبر #$rank\n")
                }
                append("\n${signatureLine(instituteProfile, language)}")
            }
        } else {
            val statusLabel = if (passed) "PASS" else "NEEDS IMPROVEMENT"
            buildString {
                append("Exam Result — ${exam.title}\n")
                append("Subject: ${exam.subject} • ${DateUtils.formatFullDate(exam.dateIso)}\n\n")
                append("Student: ${student.name} (Roll #${student.rollNumber}, ${student.className})\n")
                append("Marks: $obtainedMarks / $maxM ($pct%)\n")
                append("Grade: $grade • Result: $statusLabel\n")
                if (rank > 0 && totalStudents > 0) {
                    append("Class Rank: #$rank out of $totalStudents\n")
                }
                append("\n${signatureLine(instituteProfile, language)}")
            }
        }
        val chooser = if (language == AppLanguage.URDU) {
            "${student.name} کے والدین کو نتیجہ بھیجیں"
        } else {
            "Send Result to ${student.name}'s Parent"
        }
        openDirectWhatsAppOrShare(context, student.parentContact, message, chooser)
    }

    fun shareLessonProgressToParent(
        context: Context,
        student: Student,
        lesson: LessonProgress,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val stLabel = LessonStatus.fromCode(lesson.status).localizedLabel(language)
        val message = if (language == AppLanguage.URDU) {
            val noteLine = if (lesson.notes.isNotBlank()) "\nاستاد کا نوٹ: ${lesson.notes}" else ""
            buildString {
                append("السلام علیکم!\n")
                append("سبق / درس کی پیش رفت\n")
                append("طالب علم: ${student.name} (رول نمبر ${student.rollNumber}، ${student.className})\n")
                append("تاریخ: ${DateUtils.formatFullDate(lesson.dateIso)}\n")
                append("مضمون: ${lesson.subject}\n")
                append("موجودہ سبق: ${lesson.currentLesson}\n")
                append("کیفیت: $stLabel$noteLine\n\n")
                append(signatureLine(instituteProfile, language))
            }
        } else {
            val noteLine = if (lesson.notes.isNotBlank()) "\nTeacher Note: ${lesson.notes}" else ""
            buildString {
                append("Sabaq / Lesson Progress Update\n")
                append("Student: ${student.name} (Roll #${student.rollNumber}, ${student.className})\n")
                append("Date: ${DateUtils.formatFullDate(lesson.dateIso)}\n")
                append("Subject: ${lesson.subject}\n")
                append("Current Sabaq / Lesson: ${lesson.currentLesson}\n")
                append("Status: $stLabel$noteLine\n\n")
                append(signatureLine(instituteProfile, language))
            }
        }
        val chooser = if (language == AppLanguage.URDU) {
            "والدین کو سبق کی اطلاع بھیجیں"
        } else {
            "Send Sabaq Update to Parent"
        }
        openDirectWhatsAppOrShare(context, student.parentContact, message, chooser)
    }

    fun shareFeeReceiptPdf(
        context: Context,
        student: Student,
        monthKey: String,
        monthLabel: String,
        totalFeeAmount: Int,
        paidAmount: Int,
        status: com.example.data.model.FeeStatus,
        paidDateIso: String,
        note: String,
        instituteProfile: InstituteProfile
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val safeName = student.name
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "student" }
            .take(28)
        val outFile = File(dir, "haajiri-fee-receipt-$safeName-$monthKey.pdf")
        FileOutputStream(outFile).use { stream ->
            FeeReceiptPdfGenerator.writeFeeReceiptPdf(
                outputStream = stream,
                student = student,
                monthKey = monthKey,
                monthLabel = monthLabel,
                totalFeeAmount = totalFeeAmount,
                paidAmount = paidAmount,
                status = status,
                paidDateIso = paidDateIso,
                note = note,
                profile = instituteProfile
            )
        }
        sharePdfFile(
            context = context,
            pdfFile = outFile,
            subject = "Fee Receipt ($monthLabel) — ${student.name}",
            body = "Assalamu Alaikum! Please find attached the official Fee Receipt for ${student.name} (Roll #${student.rollNumber}, ${student.className}) for $monthLabel — Paid Rs. $paidAmount.\n${signatureLine(instituteProfile)}",
            chooserTitle = "Share Fee Receipt PDF"
        )
    }

    fun shareTimetableToWhatsApp(
        context: Context,
        dayLabel: String,
        entries: List<com.example.data.remote.TimetableEntry>,
        instituteProfile: InstituteProfile? = null
    ) {
        val text = buildString {
            append("Class Timetable — $dayLabel\n")
            if (!instituteProfile?.instituteName.isNullOrBlank()) {
                append("${instituteProfile?.instituteName}\n")
            }
            append("\n")
            entries.forEachIndexed { idx, item ->
                append("${idx + 1}. ${item.startTime} - ${item.endTime} | ${item.className}: ${item.subject}")
                if (item.note.isNotBlank()) append(" (${item.note})")
                append("\n")
            }
            append("\n${signatureLine(instituteProfile)}")
        }
        sharePlainText(context, text, "Share Class Timetable")
    }

    fun shareDiaryEntryToWhatsApp(
        context: Context,
        entry: com.example.data.remote.DiaryEntry,
        instituteProfile: InstituteProfile? = null
    ) {
        val text = buildString {
            append("Daily Class Diary — ${DateUtils.formatFullDate(entry.dateIso)}\n")
            append("Class: ${entry.className} • Subject: ${entry.subject}\n\n")
            append("Taught Today:\n${entry.taughtToday}\n")
            if (entry.homework.isNotBlank()) {
                append("\nHomework:\n${entry.homework}\n")
            }
            if (entry.planTomorrow.isNotBlank()) {
                append("\nNext Lesson Plan:\n${entry.planTomorrow}\n")
            }
            append("\n${signatureLine(instituteProfile)}")
        }
        sharePlainText(context, text, "Share Daily Class Diary")
    }

    private fun sharePlainText(
        context: Context,
        message: String,
        chooserTitle: String
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun sharePdfFile(
        context: Context,
        pdfFile: File,
        subject: String,
        body: String,
        chooserTitle: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * 1-Tap Direct WhatsApp Chat right next to any student on Attendance / Student list.
     * Automatically tailors the message to Present / Absent / Late / Unmarked status.
     */
    fun openDirectWhatsAppForStudent(
        context: Context,
        student: Student,
        dateIso: String,
        status: AttendanceStatus?,
        note: String = "",
        session: AttendanceSession = AttendanceSession.MORNING,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val formattedDate = DateUtils.formatFullDate(dateIso)
        val message = if (language == AppLanguage.URDU) {
            val sessionLine = if (session != AttendanceSession.MORNING) " (${session.localizedShortLabel(language)})" else ""
            val noteLine = if (note.isNotBlank()) "\nنوٹ: $note" else ""
            when (status) {
                AttendanceStatus.ABSENT -> buildString {
                    append("السلام علیکم!\n")
                    append("${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) کی حاضری کی اطلاع:\n")
                    append("تاریخ: $formattedDate$sessionLine\n")
                    append("حاضری: غیر حاضر$noteLine\n")
                    append("براہِ کرم خیریت سے آگاہ فرمائیں۔\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                AttendanceStatus.LATE -> buildString {
                    append("السلام علیکم!\n")
                    append("${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) کی حاضری کی اطلاع:\n")
                    append("تاریخ: $formattedDate$sessionLine\n")
                    append("حاضری: تاخیر سے آمد$noteLine\n")
                    append("براہِ کرم وقت پر حاضری کی کوشش فرمائیں۔\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                AttendanceStatus.PRESENT -> buildString {
                    append("السلام علیکم!\n")
                    append("${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) کی حاضری کی اطلاع:\n")
                    append("تاریخ: $formattedDate$sessionLine\n")
                    append("حاضری: حاضر$noteLine\n")
                    append("آپ کے تعاون کا بہت شکریہ!\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                AttendanceStatus.LEAVE -> buildString {
                    append("السلام علیکم!\n")
                    append("${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) کی حاضری کی اطلاع:\n")
                    append("تاریخ: $formattedDate$sessionLine\n")
                    append("حاضری: منظور شدہ رخصت$noteLine\n")
                    append("رخصت درج کر لی گئی ہے۔ اللہ خیریت رکھے!\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                null -> buildString {
                    append("السلام علیکم!\n")
                    append("${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) سے متعلق اطلاع — $formattedDate۔\n\n")
                    append(signatureLine(instituteProfile, language))
                }
            }
        } else {
            val sessionLine = if (session != AttendanceSession.MORNING) " (${session.label})" else ""
            val noteLine = if (note.isNotBlank()) "\nNote: $note" else ""
            when (status) {
                AttendanceStatus.ABSENT -> buildString {
                    append("Hello,\n")
                    append("Attendance Alert for ${student.name} (Roll #${student.rollNumber}, ${student.className}):\n")
                    append("Date: $formattedDate$sessionLine\n")
                    append("Status: Absent$noteLine\n")
                    append("Kindly inform us if everything is okay.\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                AttendanceStatus.LATE -> buildString {
                    append("Hello,\n")
                    append("Attendance Update for ${student.name} (Roll #${student.rollNumber}, ${student.className}):\n")
                    append("Date: $formattedDate$sessionLine\n")
                    append("Status: Late$noteLine\n")
                    append("Please help ensure punctual arrival.\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                AttendanceStatus.PRESENT -> buildString {
                    append("Hello,\n")
                    append("Attendance Update for ${student.name} (Roll #${student.rollNumber}, ${student.className}):\n")
                    append("Date: $formattedDate$sessionLine\n")
                    append("Status: Present$noteLine\n")
                    append("Thank you for your continued support!\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                AttendanceStatus.LEAVE -> buildString {
                    append("Hello,\n")
                    append("Attendance Update for ${student.name} (Roll #${student.rollNumber}, ${student.className}):\n")
                    append("Date: $formattedDate$sessionLine\n")
                    append("Status: Approved Leave$noteLine\n")
                    append("We have noted the approved leave. Wishing them well!\n\n")
                    append(signatureLine(instituteProfile, language))
                }
                null -> buildString {
                    append("Hello,\n")
                    append("Parent update regarding ${student.name} (Roll #${student.rollNumber}, ${student.className}) — $formattedDate.\n\n")
                    append(signatureLine(instituteProfile, language))
                }
            }
        }
        val chooser = if (language == AppLanguage.URDU) {
            "${student.name} کے والدین کو میسج"
        } else {
            "Message ${student.name}'s Parent"
        }
        openDirectWhatsAppOrShare(context, student.parentContact, message, chooser)
    }

    fun shareStudentStatusToParent(
        context: Context,
        student: Student,
        dateIso: String,
        status: AttendanceStatus,
        note: String = "",
        session: AttendanceSession = AttendanceSession.MORNING,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        openDirectWhatsAppForStudent(
            context = context,
            student = student,
            dateIso = dateIso,
            status = status,
            note = note,
            session = session,
            instituteProfile = instituteProfile,
            language = language
        )
    }

    fun shareAppreciationToParent(
        context: Context,
        achievement: StudentAchievement,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val s = achievement.student
        val message = if (language == AppLanguage.URDU) {
            val streakText = if (achievement.currentStreak >= 2) {
                " اور مسلسل ${achievement.currentStreak} دن کی بہترین حاضری"
            } else ""
            buildString {
                append("السلام علیکم! ماشاء اللہ!\n\n")
                append("ہمیں یہ بتاتے ہوئے بہت خوشی ہو رہی ہے کہ ${s.name} (رول نمبر ${s.rollNumber}، ${s.className}) نے \"${achievement.tier.localizedTitle(language)}\" (${achievement.tier.localizedBadgeLabel(language)}) حاصل کیا ہے!\n")
                append("حاضری: ${achievement.percentage}% (${achievement.presentDays}/${achievement.totalMarkedDays} دن)$streakText۔\n\n")
                append("بچے کی حوصلہ افزائی اور باقاعدگی پر آپ کا بہت شکریہ!\n\n")
                append(signatureLine(instituteProfile, language))
            }
        } else {
            val streakText = if (achievement.currentStreak >= 2) {
                " with a ${achievement.currentStreak}-day active streak"
            } else ""
            buildString {
                append("Congratulations!\n\n")
                append("We are delighted to share that ${s.name} (Roll #${s.rollNumber}, ${s.className}) has earned the \"${achievement.tier.title}\" (${achievement.tier.badgeLabel}) achievement for ${achievement.periodLabel}!\n")
                append("Attendance: ${achievement.percentage}% (${achievement.presentDays}/${achievement.totalMarkedDays} days)$streakText.\n\n")
                append("Thank you for encouraging such wonderful regularity and dedication!\n\n")
                append(signatureLine(instituteProfile, language))
            }
        }
        val chooser = if (language == AppLanguage.URDU) {
            "والدین کو مبارکباد بھیجیں"
        } else {
            "Send Appreciation to Parent"
        }
        openDirectWhatsAppOrShare(context, s.parentContact, message, chooser)
    }

    fun shareFeeReminderToParent(
        context: Context,
        student: Student,
        monthLabel: String,
        totalAmount: Int,
        paidAmount: Int,
        note: String = "",
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val dueAmount = (totalAmount - paidAmount).coerceAtLeast(0)
        val message = if (language == AppLanguage.URDU) {
            val noteLine = if (note.isNotBlank()) "\nنوٹ: $note" else ""
            buildString {
                append("السلام علیکم!\n")
                append("${student.name} (رول نمبر ${student.rollNumber}، ${student.className}) کی فیس کی یاد دہانی:\n")
                append("مہینہ: $monthLabel\n")
                if (paidAmount > 0 && dueAmount > 0) {
                    append("کل فیس: روپے $totalAmount | جمع شدہ: روپے $paidAmount | بقایا: روپے $dueAmount$noteLine\n\n")
                } else {
                    append("ماہانہ فیس واجب الادا: روپے $totalAmount$noteLine\n\n")
                }
                append("براہِ کرم سہولت کے مطابق بقایا فیس جمع کروا دیں۔ اگر ادا ہو چکی ہو تو نظر انداز فرمائیں۔\n\n")
                append(signatureLine(instituteProfile, language))
            }
        } else {
            val noteLine = if (note.isNotBlank()) "\nNote: $note" else ""
            buildString {
                append("Hello,\n")
                append("Gentle Fee Reminder for ${student.name} (Roll #${student.rollNumber}, ${student.className}):\n")
                append("Month: $monthLabel\n")
                if (paidAmount > 0 && dueAmount > 0) {
                    append("Total Fee: Rs. $totalAmount | Paid: Rs. $paidAmount | Balance Due: Rs. $dueAmount$noteLine\n\n")
                } else {
                    append("Monthly Fee Due: Rs. $totalAmount$noteLine\n\n")
                }
                append("Kindly clear the pending fee at your earliest convenience. Please ignore if already paid.\n\n")
                append(signatureLine(instituteProfile, language))
            }
        }
        val chooser = if (language == AppLanguage.URDU) "فیس کی یاد دہانی بھیجیں" else "Send Fee Reminder"
        openDirectWhatsAppOrShare(context, student.parentContact, message, chooser)
    }

    fun shareFeeReceiptToParent(
        context: Context,
        student: Student,
        monthLabel: String,
        paidAmount: Int,
        paidDateIso: String,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val dateStr = if (paidDateIso.length == 10) DateUtils.formatFullDate(paidDateIso) else DateUtils.formatFullDate(DateUtils.todayIso())
        val message = if (language == AppLanguage.URDU) {
            buildString {
                append("السلام علیکم!\n")
                append("فیس رسید کی تصدیق\n\n")
                append("طالب علم: ${student.name} (رول نمبر ${student.rollNumber}، ${student.className})\n")
                append("مہینہ: $monthLabel\n")
                append("وصول شدہ رقم: روپے $paidAmount\n")
                append("کیفیت: ادا شدہ ($dateStr)\n\n")
                append("بہت شکریہ!\n")
                append(signatureLine(instituteProfile, language))
            }
        } else {
            buildString {
                append("Fee Receipt Confirmation\n\n")
                append("Student: ${student.name} (Roll #${student.rollNumber}, ${student.className})\n")
                append("Month: $monthLabel\n")
                append("Amount Received: Rs. $paidAmount\n")
                append("Status: PAID ($dateStr)\n\n")
                append("Thank you!\n")
                append(signatureLine(instituteProfile, language))
            }
        }
        val chooser = if (language == AppLanguage.URDU) "فیس رسید بھیجیں" else "Send Fee Receipt"
        openDirectWhatsAppOrShare(context, student.parentContact, message, chooser)
    }

    fun formatNoticeMessage(
        notice: ClassNotice,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ): String {
        val catLabel = NoticeCategory.fromCode(notice.category).localizedLabel(language)
        return buildString {
            append("[$catLabel] ${notice.title}\n")
            if (language == AppLanguage.URDU) {
                append("کلاس: ${notice.className} • ${DateUtils.formatFullDate(notice.dateIso)}\n\n")
            } else {
                append("Class: ${notice.className} • ${DateUtils.formatFullDate(notice.dateIso)}\n\n")
            }
            append("${notice.message}\n\n")
            append(signatureLine(instituteProfile, language))
        }
    }

    fun shareNoticeToParent(
        context: Context,
        student: Student,
        notice: ClassNotice,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val prefix = if (language == AppLanguage.URDU) {
            "السلام علیکم! ${student.name} کے والدین،\n\n"
        } else {
            "Dear Parent of ${student.name},\n\n"
        }
        val msg = prefix + formatNoticeMessage(notice, instituteProfile, language)
        val chooser = if (language == AppLanguage.URDU) {
            "${student.name} کے والدین کو اطلاع بھیجیں"
        } else {
            "Send Notice to ${student.name}'s Parent"
        }
        openDirectWhatsAppOrShare(context, student.parentContact, msg, chooser)
    }

    fun shareNoticeBroadcast(
        context: Context,
        notice: ClassNotice,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val msg = formatNoticeMessage(notice, instituteProfile, language)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, notice.title)
            putExtra(Intent.EXTRA_TEXT, msg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = if (language == AppLanguage.URDU) "کلاس گروپ میں اطلاع شیئر کریں" else "Share Notice to Class Group"
        context.startActivity(
            Intent.createChooser(intent, chooser).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    fun shareAttentionAlertToParent(
        context: Context,
        alert: StudentAttentionAlert,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val s = alert.student
        val message = if (language == AppLanguage.URDU) {
            buildString {
                append("السلام علیکم!\n")
                append("${s.name} (رول نمبر ${s.rollNumber}، ${s.className}) کی حاضری کے متعلق گزارش:\n")
                append("خلاصہ: ${alert.localizedReason(language)}۔\n")
                append("براہِ کرم بچے کی باقاعدہ حاضری یقینی بنائیں اور کسی ضرورت کی صورت میں رابطہ فرمائیں۔\n\n")
                append(signatureLine(instituteProfile, language))
            }
        } else {
            buildString {
                append("Hello,\n")
                append("Attendance follow-up for ${s.name} (Roll #${s.rollNumber}, ${s.className}):\n")
                append("Summary: ${alert.reason}.\n")
                append("Kindly ensure regular attendance and reach out if assistance is needed.\n\n")
                append(signatureLine(instituteProfile, language))
            }
        }
        val chooser = if (language == AppLanguage.URDU) "والدین سے رابطہ کریں" else "Follow Up with Parent"
        openDirectWhatsAppOrShare(context, s.parentContact, message, chooser)
    }

    fun shareStudentSummaryToParent(
        context: Context,
        student: Student,
        allAttendance: List<AttendanceRecord>,
        holidayByDate: Map<String, Holiday>,
        monthOffset: Int,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        val records = allAttendance.filter { it.studentId == student.id && it.dateIso !in holidayByDate }
        val present = records.count { it.status == AttendanceStatus.PRESENT.code }
        val absent = records.count { it.status == AttendanceStatus.ABSENT.code }
        val late = records.count { it.status == AttendanceStatus.LATE.code }
        val total = present + absent + late
        val rate = if (total == 0) 0 else (((present + late).toFloat() / total) * 100f).roundToInt()

        val monthLabel = DateUtils.monthLabel(monthOffset)
        val (year, monthZero) = DateUtils.monthYearPair(monthOffset)
        val monthPrefix = String.format("%04d-%02d-", year, monthZero + 1)
        val monthRecs = records.filter { it.dateIso.startsWith(monthPrefix) }
        val mPres = monthRecs.count { it.status == AttendanceStatus.PRESENT.code }
        val mAbs = monthRecs.count { it.status == AttendanceStatus.ABSENT.code }
        val mLate = monthRecs.count { it.status == AttendanceStatus.LATE.code }

        val message = if (language == AppLanguage.URDU) {
            buildString {
                append("السلام علیکم!\n")
                append("حاضری رپورٹ کارڈ — ${student.name}\n")
                append("رول نمبر ${student.rollNumber} • ${student.className}\n\n")
                append("مجموعی حاضری: $rate% ($present حاضر، $absent غیر حاضر، $late تاخیر)\n")
                append("$monthLabel: $mPres حاضر، $mAbs غیر حاضر، $mLate تاخیر\n\n")
                append(signatureLine(instituteProfile, language))
            }
        } else {
            buildString {
                append("Attendance Report Card — ${student.name}\n")
                append("Roll #${student.rollNumber} • ${student.className}\n\n")
                append("Overall Rate: $rate% ($present Present, $absent Absent, $late Late)\n")
                append("$monthLabel: $mPres Present, $mAbs Absent, $mLate Late\n\n")
                append(signatureLine(instituteProfile, language))
            }
        }
        val chooser = if (language == AppLanguage.URDU) "حاضری کا خلاصہ شیئر کریں" else "Share Attendance Summary"
        openDirectWhatsAppOrShare(context, student.parentContact, message, chooser)
    }

    fun shareDailyAbsentList(
        context: Context,
        dateIso: String,
        absentItems: List<Pair<Student, String>>,
        classFilter: String?,
        instituteProfile: InstituteProfile? = null,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        if (absentItems.isEmpty()) return
        val message = if (language == AppLanguage.URDU) {
            val headerClass = classFilter ?: "تمام کلاسیں"
            buildString {
                append("السلام علیکم!\n")
                append("غیر حاضر طلبہ کی فہرست — ${DateUtils.formatFullDate(dateIso)}\n")
                append("کلاس: $headerClass (${absentItems.size} غیر حاضر)\n\n")
                absentItems.forEachIndexed { idx, (student, note) ->
                    val notePart = if (note.isNotBlank()) " — $note" else ""
                    append("${idx + 1}. ${student.name} (رول نمبر ${student.rollNumber}، ${student.className})$notePart\n")
                }
                append("\n${signatureLine(instituteProfile, language)}")
            }
        } else {
            val headerClass = classFilter ?: "All Classes"
            buildString {
                append("Absent Students — ${DateUtils.formatFullDate(dateIso)}\n")
                append("Class: $headerClass (${absentItems.size} absent)\n\n")
                absentItems.forEachIndexed { idx, (student, note) ->
                    val notePart = if (note.isNotBlank()) " — $note" else ""
                    append("${idx + 1}. ${student.name} (Roll #${student.rollNumber}, ${student.className})$notePart\n")
                }
                append("\n${signatureLine(instituteProfile, language)}")
            }
        }
        val subject = if (language == AppLanguage.URDU) {
            "غیر حاضر فہرست — ${DateUtils.formatMediumDate(dateIso)}"
        } else {
            "Absent List — ${DateUtils.formatMediumDate(dateIso)}"
        }
        val chooser = if (language == AppLanguage.URDU) "غیر حاضر فہرست شیئر کریں" else "Share Absent List"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, chooser).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    /**
     * Opens a direct WhatsApp chat straight to the parent's phone number with pre-filled message.
     * Tries WhatsApp (`com.whatsapp`), WhatsApp Business (`com.whatsapp.w4b`), then browser `wa.me`,
     * and gracefully falls back to the Android Share Sheet if no phone number is saved.
     */
    fun openDirectWhatsAppOrShare(
        context: Context,
        rawPhone: String,
        message: String,
        chooserTitle: String
    ) {
        val digits = normalizeWhatsAppDigits(rawPhone)
        if (digits.isNotEmpty()) {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val waUri = Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$encoded")
            // 1. Try WhatsApp / WhatsApp Business directly so Android never shows a browser picker first
            for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
                try {
                    val directIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                        setPackage(pkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (directIntent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(directIntent)
                        return
                    }
                } catch (_: Exception) {
                    // Try next
                }
            }
            // 2. Fallback to standard wa.me URL intent
            try {
                val genericWa = Intent(Intent.ACTION_VIEW, waUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(genericWa)
                return
            } catch (_: Exception) {
                // Fall back to share chooser below
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
