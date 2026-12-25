package com.example.data.remote

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@Immutable
@IgnoreExtraProperties
data class ClassBatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val rollNumber: String = "",
    val className: String = "",
    val parentContact: String = "",
    val avatarColorIndex: Int = 0,
    val photoThumb: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val dateIso: String = "",
    val status: String = "",
    val note: String = "",
    val session: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class Holiday(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val monthKey: String = "",
    val amount: Int = 0,
    val paidAmount: Int = 0,
    val status: String = "PENDING",
    val note: String = "",
    val paidAtIso: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class StudentRemark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val dateIso: String = "",
    val category: String = "REMARK",
    val title: String = "",
    val scoreText: String = "",
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class ClassNotice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val category: String = "HOMEWORK",
    val className: String = "All Classes",
    val title: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class ExamRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val className: String = "All Classes",
    val dateIso: String = "",
    val maxMarks: Int = 50,
    val passMarks: Int = 18,
    val scores: Map<String, Int> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val dateIso: String = "",
    val subject: String = "Quran / Sabaq",
    val currentLesson: String = "",
    val status: String = "IN_PROGRESS",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: Int = 1, // 1 = Monday .. 7 = Sunday
    val startTime: String = "08:00 AM",
    val endTime: String = "08:45 AM",
    val sortMinutes: Int = 480,
    val className: String = "All Classes",
    val subject: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class DiaryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val className: String = "All Classes",
    val subject: String = "",
    val taughtToday: String = "",
    val planTomorrow: String = "",
    val homework: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class AwardRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val awardType: String = "WEEKLY_CHAMPION",
    val title: String = "",
    val periodLabel: String = "",
    val serialNumber: String = "",
    val issuedDateIso: String = "",
    val citation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val startDateIso: String = "",
    val endDateIso: String = "",
    val reason: String = "",
    val status: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
