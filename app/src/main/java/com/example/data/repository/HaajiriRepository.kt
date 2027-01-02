package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.AwardType
import com.example.data.model.BackupAttendanceRecord
import com.example.data.model.BackupHoliday
import com.example.data.model.BackupReminder
import com.example.data.model.BackupStudent
import com.example.data.model.FeeStatus
import com.example.data.model.HaajiriBackupPayload
import com.example.data.model.InstituteProfile
import com.example.data.model.LeaveRequestStatus
import com.example.data.model.LessonStatus
import com.example.data.model.NoticeCategory
import com.example.data.model.RemarkCategory
import com.example.data.model.ReminderSettings
import com.example.data.model.RestoreMode
import com.example.data.remote.AttendanceRecord
import com.example.data.remote.AwardRecord
import com.example.data.remote.ClassBatch
import com.example.data.remote.ClassNotice
import com.example.data.remote.DiaryEntry
import com.example.data.remote.ExamRecord
import com.example.data.remote.FeeRecord
import com.example.data.remote.Holiday
import com.example.data.remote.LeaveRequest
import com.example.data.remote.LessonProgress
import com.example.data.remote.OperationType
import com.example.data.remote.Student
import com.example.data.remote.StudentRemark
import com.example.data.remote.TimetableEntry
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class CsvStudentImportRow(
    val name: String,
    val rollNumber: String,
    val className: String,
    val parentContact: String
)

/**
 * Cloud-backed, offline-capable HaajiriRepository powered by Firebase Firestore.
 * Uses the named database ID (R.string.firestore_database_id) and strict per-user scoping
 * under /users/{uid}/... with 1:1 parity to firestore.rules.
 */
class HaajiriRepository(
    private val db: FirebaseFirestore,
    private val preferencesRepository: PreferencesRepository,
    private val expectedUserId: String? = null,
    private val backupManager: BackupManager = BackupManager()
) {
    constructor(
        context: Context,
        preferencesRepository: PreferencesRepository,
        expectedUserId: String? = null
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        preferencesRepository = preferencesRepository,
        expectedUserId = expectedUserId
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        if (!expectedUserId.isNullOrBlank()) {
            require(uid == expectedUserId) {
                "Signed-in account changed. Reloading your Haajiri data."
            }
        }
        return uid
    }

    private fun classesCol(uid: String) = db.collection("users").document(uid).collection("classes")
    private fun studentsCol(uid: String) = db.collection("users").document(uid).collection("students")
    private fun attendanceCol(uid: String) = db.collection("users").document(uid).collection("attendance")
    private fun holidaysCol(uid: String) = db.collection("users").document(uid).collection("holidays")
    private fun feesCol(uid: String) = db.collection("users").document(uid).collection("fees")
    private fun remarksCol(uid: String) = db.collection("users").document(uid).collection("remarks")
    private fun noticesCol(uid: String) = db.collection("users").document(uid).collection("notices")
    private fun examsCol(uid: String) = db.collection("users").document(uid).collection("exams")
    private fun lessonsCol(uid: String) = db.collection("users").document(uid).collection("lessons")
    private fun timetableCol(uid: String) = db.collection("users").document(uid).collection("timetable")
    private fun diaryCol(uid: String) = db.collection("users").document(uid).collection("diary")
    private fun awardsCol(uid: String) = db.collection("users").document(uid).collection("awards")
    private fun leaveRequestsCol(uid: String) = db.collection("users").document(uid).collection("leave_requests")

    val preferencesFlow: Flow<AppPreferences> = preferencesRepository.preferencesFlow

    // --- Real-Time Firestore Snapshot Flows (with ServerTimestampBehavior.ESTIMATE) ---

    fun observeClasses(uid: String): Flow<List<ClassBatch>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/classes"
        emitAll(
            classesCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassBatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeStudents(uid: String): Flow<List<Student>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/students"
        emitAll(
            studentsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareBy<Student> { it.className.lowercase() }.thenBy { it.rollNumber.lowercase() }.thenBy { it.name.lowercase() })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAttendance(uid: String): Flow<List<AttendanceRecord>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/attendance"
        emitAll(
            attendanceCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeHolidays(uid: String): Flow<List<Holiday>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/holidays"
        emitAll(
            holidaysCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Holiday::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeFees(uid: String): Flow<List<FeeRecord>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/fees"
        emitAll(
            feesCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedByDescending { it.monthKey }
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeRemarks(uid: String): Flow<List<StudentRemark>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/remarks"
        emitAll(
            remarksCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentRemark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<StudentRemark> { it.dateIso }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeNotices(uid: String): Flow<List<ClassNotice>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/notices"
        emitAll(
            noticesCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<ClassNotice> { it.dateIso }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeExams(uid: String): Flow<List<ExamRecord>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/exams"
        emitAll(
            examsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<ExamRecord> { it.dateIso }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeLessons(uid: String): Flow<List<LessonProgress>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/lessons"
        emitAll(
            lessonsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LessonProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<LessonProgress> { it.dateIso }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
    }

    // --- Class / Batch Mutations ---

    suspend fun addClassBatch(name: String, existingNames: Set<String> = emptySet()): Result<Unit> {
        val cleaned = name.trim().take(80)
        if (cleaned.isEmpty()) return Result.success(Unit)
        if (existingNames.any { it.equals(cleaned, ignoreCase = true) }) return Result.success(Unit)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/classes"
        return try {
            val uid = requireUserId()
            val docRef = classesCol(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleaned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClassBatch(classBatch: ClassBatch): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/classes/${classBatch.id}"
        return try {
            val uid = requireUserId()
            if (classBatch.id.isBlank()) return Result.success(Unit)
            val docRef = classesCol(uid).document(classBatch.id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Student Mutations (with optional compressed photoThumb) ---

    suspend fun upsertStudent(
        id: String,
        name: String,
        rollNumber: String,
        className: String,
        parentContact: String,
        avatarColorIndex: Int,
        photoThumb: String,
        existingClassNames: Set<String>
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Student name is required."))
        val cleanRoll = rollNumber.trim().ifEmpty { "—" }.take(30)
        val cleanClass = className.trim().ifEmpty { "General" }.take(80)
        val cleanContact = parentContact.trim().take(40)
        val cleanColor = avatarColorIndex.coerceIn(0, 20)
        val cleanPhoto = photoThumb.trim().take(45_000)

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            // Ensure class batch exists if brand new
            if (existingClassNames.none { it.equals(cleanClass, ignoreCase = true) }) {
                addClassBatch(cleanClass, existingClassNames)
            }

            if (id.isBlank()) {
                val docRef = studentsCol(uid).document()
                docPath = docRef.path
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", cleanName)
                    put("rollNumber", cleanRoll)
                    put("className", cleanClass)
                    if (cleanContact.isNotEmpty()) put("parentContact", cleanContact)
                    put("avatarColorIndex", cleanColor)
                    if (cleanPhoto.isNotEmpty()) put("photoThumb", cleanPhoto)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = studentsCol(uid).document(id)
                docPath = docRef.path
                val updates = mapOf<String, Any>(
                    "name" to cleanName,
                    "rollNumber" to cleanRoll,
                    "className" to cleanClass,
                    "parentContact" to cleanContact,
                    "avatarColorIndex" to cleanColor,
                    "photoThumb" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String, relatedAttendanceIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            require(studentId.isNotBlank()) { "Student ID required" }
            val refsToDelete = mutableListOf<DocumentReference>()
            refsToDelete.add(studentsCol(uid).document(studentId))
            relatedAttendanceIds.forEach { recId ->
                if (recId.isNotBlank()) {
                    refsToDelete.add(attendanceCol(uid).document(recId))
                }
            }
            commitDeletesInChunks(refsToDelete)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentsBatch(
        studentIds: Set<String>,
        relatedAttendanceIds: List<String>
    ): Result<Unit> {
        val cleanStudentIds = studentIds.filter { it.isNotBlank() }
        if (cleanStudentIds.isEmpty()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val refsToDelete = mutableListOf<DocumentReference>()
            cleanStudentIds.forEach { sid ->
                refsToDelete.add(studentsCol(uid).document(sid))
            }
            relatedAttendanceIds.forEach { recId ->
                if (recId.isNotBlank()) {
                    refsToDelete.add(attendanceCol(uid).document(recId))
                }
            }
            commitDeletesInChunks(refsToDelete)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllCloudData(): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            clearAllCloudDataInternal(uid)
            preferencesRepository.setTodayReminderStatus("", "")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Attendance Mutations (Session-Aware, 100% backward compatible with Morning/Main) ---

    suspend fun setAttendanceStatus(
        studentId: String,
        dateIso: String,
        status: AttendanceStatus,
        alreadyExists: Boolean,
        session: AttendanceSession = AttendanceSession.MORNING
    ): Result<Unit> {
        val recordId = session.recordId(dateIso, studentId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance/$recordId"
        return try {
            val uid = requireUserId()
            val docRef = attendanceCol(uid).document(recordId)
            docPath = docRef.path
            val updatePayload = buildMap<String, Any> {
                put("status", status.code)
                if (session != AttendanceSession.MORNING) put("session", session.code)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val createPayload = buildMap<String, Any> {
                put("userId", uid)
                put("studentId", studentId)
                put("dateIso", dateIso)
                put("status", status.code)
                if (session != AttendanceSession.MORNING) put("session", session.code)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (alreadyExists) {
                try {
                    docRef.update(updatePayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createPayload).await()
                    } else {
                        throw e
                    }
                }
            } else {
                try {
                    docRef.set(createPayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        docRef.update(updatePayload).await()
                    } else {
                        throw e
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAllStudents(
        studentIds: List<String>,
        dateIso: String,
        status: AttendanceStatus,
        existingRecordIds: Set<String>,
        session: AttendanceSession = AttendanceSession.MORNING
    ): Result<Unit> {
        if (studentIds.isEmpty()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            studentIds.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { sid ->
                    val recId = session.recordId(dateIso, sid)
                    val docRef = attendanceCol(uid).document(recId)
                    if (recId in existingRecordIds) {
                        batch.update(
                            docRef,
                            buildMap<String, Any> {
                                put("status", status.code)
                                if (session != AttendanceSession.MORNING) put("session", session.code)
                                put("updatedAt", FieldValue.serverTimestamp())
                            }
                        )
                    } else {
                        batch.set(
                            docRef,
                            buildMap<String, Any> {
                                put("userId", uid)
                                put("studentId", sid)
                                put("dateIso", dateIso)
                                put("status", status.code)
                                if (session != AttendanceSession.MORNING) put("session", session.code)
                                put("createdAt", FieldValue.serverTimestamp())
                                put("updatedAt", FieldValue.serverTimestamp())
                            }
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAttendanceNote(
        studentId: String,
        dateIso: String,
        status: AttendanceStatus,
        note: String,
        alreadyExists: Boolean,
        session: AttendanceSession = AttendanceSession.MORNING
    ): Result<Unit> {
        val cleanNote = note.trim().take(160)
        val recordId = session.recordId(dateIso, studentId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance/$recordId"
        return try {
            val uid = requireUserId()
            val docRef = attendanceCol(uid).document(recordId)
            docPath = docRef.path
            val updatePayload = buildMap<String, Any> {
                put("status", status.code)
                put("note", cleanNote)
                if (session != AttendanceSession.MORNING) put("session", session.code)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val createPayload = buildMap<String, Any> {
                put("userId", uid)
                put("studentId", studentId)
                put("dateIso", dateIso)
                put("status", status.code)
                put("note", cleanNote)
                if (session != AttendanceSession.MORNING) put("session", session.code)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (alreadyExists) {
                try {
                    docRef.update(updatePayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createPayload).await()
                    } else {
                        throw e
                    }
                }
            } else {
                try {
                    docRef.set(createPayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        docRef.update(updatePayload).await()
                    } else {
                        throw e
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restoreAttendanceSnapshot(
        dateIso: String,
        previousRecordsByStudent: Map<String, Pair<AttendanceStatus, String>?>,
        currentlyExistingStudentIds: Set<String>,
        session: AttendanceSession = AttendanceSession.MORNING
    ): Result<Unit> {
        if (previousRecordsByStudent.isEmpty()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            val entries = previousRecordsByStudent.entries.toList()
            entries.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (sid, prev) ->
                    val recId = session.recordId(dateIso, sid)
                    val docRef = attendanceCol(uid).document(recId)
                    if (prev == null) {
                        if (sid in currentlyExistingStudentIds) {
                            batch.delete(docRef)
                        }
                    } else {
                        val (st, note) = prev
                        if (sid in currentlyExistingStudentIds) {
                            batch.update(
                                docRef,
                                buildMap<String, Any> {
                                    put("status", st.code)
                                    put("note", note.take(160))
                                    if (session != AttendanceSession.MORNING) put("session", session.code)
                                    put("updatedAt", FieldValue.serverTimestamp())
                                }
                            )
                        } else {
                            batch.set(
                                docRef,
                                buildMap<String, Any> {
                                    put("userId", uid)
                                    put("studentId", sid)
                                    put("dateIso", dateIso)
                                    put("status", st.code)
                                    if (note.isNotBlank()) put("note", note.take(160))
                                    if (session != AttendanceSession.MORNING) put("session", session.code)
                                    put("createdAt", FieldValue.serverTimestamp())
                                    put("updatedAt", FieldValue.serverTimestamp())
                                }
                            )
                        }
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAttendanceRecords(recordIds: List<String>): Result<Unit> {
        if (recordIds.isEmpty()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            val refs = recordIds.filter { it.isNotBlank() }.map { attendanceCol(uid).document(it) }
            commitDeletesInChunks(refs)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Manual Holiday Mutations ---

    suspend fun markHoliday(
        dateIso: String,
        reason: String,
        alreadyHoliday: Boolean,
        attendanceIdsToClear: List<String>
    ): Result<Unit> {
        val cleanReason = reason.trim().ifEmpty { "Holiday" }.take(120)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/holidays/$dateIso"
        return try {
            val uid = requireUserId()
            val docRef = holidaysCol(uid).document(dateIso)
            docPath = docRef.path
            if (alreadyHoliday) {
                docRef.update(
                    mapOf(
                        "reason" to cleanReason,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateIso" to dateIso,
                        "reason" to cleanReason,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Clear any attendance marks on that holiday date so it never counts as absent
            if (attendanceIdsToClear.isNotEmpty()) {
                val refs = attendanceIdsToClear.map { attendanceCol(uid).document(it) }
                commitDeletesInChunks(refs)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeHoliday(dateIso: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/holidays/$dateIso"
        return try {
            val uid = requireUserId()
            val docRef = holidaysCol(uid).document(dateIso)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Monthly Fees / Tuition Mutations ---

    suspend fun upsertFeeRecord(
        studentId: String,
        monthKey: String,
        amount: Int,
        paidAmount: Int,
        status: FeeStatus,
        note: String,
        paidAtIso: String,
        alreadyExists: Boolean
    ): Result<Unit> {
        val cleanAmount = amount.coerceIn(0, 1_000_000)
        val cleanPaid = paidAmount.coerceIn(0, 1_000_000)
        val cleanNote = note.trim().take(160)
        val cleanPaidAt = paidAtIso.trim().take(10)
        val docId = "${monthKey}_${studentId}"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fees/$docId"
        return try {
            val uid = requireUserId()
            val docRef = feesCol(uid).document(docId)
            docPath = docRef.path
            val updatePayload = mapOf<String, Any>(
                "amount" to cleanAmount,
                "paidAmount" to cleanPaid,
                "status" to status.code,
                "note" to cleanNote,
                "paidAtIso" to cleanPaidAt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createPayload = buildMap<String, Any> {
                put("userId", uid)
                put("studentId", studentId)
                put("monthKey", monthKey)
                put("amount", cleanAmount)
                put("paidAmount", cleanPaid)
                put("status", status.code)
                if (cleanNote.isNotEmpty()) put("note", cleanNote)
                if (cleanPaidAt.isNotEmpty()) put("paidAtIso", cleanPaidAt)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (alreadyExists) {
                try {
                    docRef.update(updatePayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createPayload).await()
                    } else throw e
                }
            } else {
                try {
                    docRef.set(createPayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        docRef.update(updatePayload).await()
                    } else throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Student Remarks & Test Marks Mutations ---

    suspend fun addStudentRemark(
        studentId: String,
        dateIso: String,
        category: RemarkCategory,
        title: String,
        scoreText: String,
        comment: String
    ): Result<Unit> {
        val cleanTitle = title.trim().ifBlank { category.label }.take(80)
        val cleanScore = scoreText.trim().take(30)
        val cleanComment = comment.trim().take(240)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/remarks"
        return try {
            val uid = requireUserId()
            val docRef = remarksCol(uid).document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("studentId", studentId)
                put("dateIso", dateIso)
                put("category", category.code)
                put("title", cleanTitle)
                if (cleanScore.isNotEmpty()) put("scoreText", cleanScore)
                put("comment", cleanComment)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentRemark(remarkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/remarks/$remarkId"
        return try {
            val uid = requireUserId()
            if (remarkId.isBlank()) return Result.success(Unit)
            val docRef = remarksCol(uid).document(remarkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Homework & Daily Class Notice Mutations ---

    suspend fun addClassNotice(
        dateIso: String,
        category: NoticeCategory,
        className: String,
        title: String,
        message: String
    ): Result<Unit> {
        val cleanClass = className.trim().ifBlank { "All Classes" }.take(80)
        val cleanTitle = title.trim().ifBlank { category.label }.take(100)
        val cleanMsg = message.trim().take(1000)
        if (cleanMsg.isEmpty()) return Result.failure(IllegalArgumentException("Notice message is required."))
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notices"
        return try {
            val uid = requireUserId()
            val docRef = noticesCol(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateIso" to dateIso,
                "category" to category.code,
                "className" to cleanClass,
                "title" to cleanTitle,
                "message" to cleanMsg,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClassNotice(noticeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notices/$noticeId"
        return try {
            val uid = requireUserId()
            if (noticeId.isBlank()) return Result.success(Unit)
            val docRef = noticesCol(uid).document(noticeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Class Exams & Result Sheet Mutations ---

    suspend fun upsertExam(
        id: String,
        title: String,
        subject: String,
        className: String,
        dateIso: String,
        maxMarks: Int,
        passMarks: Int,
        scores: Map<String, Int>
    ): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        val cleanSubject = subject.trim().ifBlank { "General" }.take(80)
        val cleanClass = className.trim().ifBlank { "All Classes" }.take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Exam title is required."))
        val safeMax = maxMarks.coerceIn(1, 1000)
        val safePass = passMarks.coerceIn(0, safeMax)
        val cleanScores = scores.entries
            .filter { it.key.isNotBlank() }
            .take(500)
            .associate { it.key to it.value.coerceIn(0, safeMax) }

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams"
        return try {
            val uid = requireUserId()
            if (id.isBlank()) {
                val docRef = examsCol(uid).document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "className" to cleanClass,
                    "dateIso" to dateIso,
                    "maxMarks" to safeMax,
                    "passMarks" to safePass,
                    "scores" to cleanScores,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = examsCol(uid).document(id)
                docPath = docRef.path
                val updates = mapOf<String, Any>(
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "className" to cleanClass,
                    "dateIso" to dateIso,
                    "maxMarks" to safeMax,
                    "passMarks" to safePass,
                    "scores" to cleanScores,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExam(examId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val uid = requireUserId()
            if (examId.isBlank()) return Result.success(Unit)
            val docRef = examsCol(uid).document(examId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Sabaq / Lesson & Syllabus Progress Mutations ---

    suspend fun addLessonProgress(
        studentId: String,
        dateIso: String,
        subject: String,
        currentLesson: String,
        status: LessonStatus,
        notes: String
    ): Result<Unit> {
        val cleanSubject = subject.trim().ifBlank { "General" }.take(80)
        val cleanLesson = currentLesson.trim().take(160)
        val cleanNotes = notes.trim().take(240)
        if (cleanLesson.isEmpty()) return Result.failure(IllegalArgumentException("Lesson details are required."))
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons"
        return try {
            val uid = requireUserId()
            val docRef = lessonsCol(uid).document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("studentId", studentId)
                put("dateIso", dateIso)
                put("subject", cleanSubject)
                put("currentLesson", cleanLesson)
                put("status", status.code)
                if (cleanNotes.isNotEmpty()) put("notes", cleanNotes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLessonProgressStatus(lessonId: String, status: LessonStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons/$lessonId"
        return try {
            val uid = requireUserId()
            if (lessonId.isBlank()) return Result.success(Unit)
            val docRef = lessonsCol(uid).document(lessonId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLessonProgress(lessonId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons/$lessonId"
        return try {
            val uid = requireUserId()
            if (lessonId.isBlank()) return Result.success(Unit)
            val docRef = lessonsCol(uid).document(lessonId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Class Promotion, Student Archiving & Bulk CSV Import ---

    suspend fun promoteStudentsToClass(
        studentIds: Set<String>,
        targetClassName: String,
        existingClassNames: Set<String>
    ): Result<Unit> {
        val cleanClass = targetClassName.trim().take(80)
        val cleanIds = studentIds.filter { it.isNotBlank() }
        if (cleanClass.isEmpty() || cleanIds.isEmpty()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            if (existingClassNames.none { it.equals(cleanClass, ignoreCase = true) }) {
                addClassBatch(cleanClass, existingClassNames)
            }
            cleanIds.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { sid ->
                    batch.update(
                        studentsCol(uid).document(sid),
                        mapOf(
                            "className" to cleanClass,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setStudentsArchived(
        studentIds: Set<String>,
        archived: Boolean
    ): Result<Unit> {
        val cleanIds = studentIds.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            cleanIds.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { sid ->
                    batch.update(
                        studentsCol(uid).document(sid),
                        mapOf(
                            "archived" to archived,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun importStudentsBatch(
        rows: List<CsvStudentImportRow>,
        existingClassNames: Set<String>
    ): Result<Int> {
        val valid = rows.filter { it.name.trim().isNotEmpty() }
        if (valid.isEmpty()) return Result.success(0)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val knownClasses = existingClassNames.map { it.trim().lowercase() }.toMutableSet()
            val setOps = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()

            valid.forEachIndexed { idx, row ->
                val cleanClass = row.className.trim().ifBlank { "General" }.take(80)
                if (cleanClass.lowercase() !in knownClasses) {
                    knownClasses.add(cleanClass.lowercase())
                    val clsRef = classesCol(uid).document()
                    setOps.add(
                        clsRef to mapOf(
                            "userId" to uid,
                            "name" to cleanClass,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val stRef = studentsCol(uid).document()
                val cleanName = row.name.trim().take(100)
                val cleanRoll = row.rollNumber.trim().ifBlank { (idx + 1).toString() }.take(30)
                val cleanPhone = row.parentContact.trim().take(40)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", cleanName)
                    put("rollNumber", cleanRoll)
                    put("className", cleanClass)
                    if (cleanPhone.isNotEmpty()) put("parentContact", cleanPhone)
                    put("avatarColorIndex", idx % 6)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                setOps.add(stRef to payload)
            }
            commitSetsInChunks(setOps)
            Result.success(valid.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Class Timetable / Weekly Schedule ---

    fun observeTimetable(uid: String): Flow<List<TimetableEntry>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/timetable"
        emitAll(
            timetableCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TimetableEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareBy<TimetableEntry> { it.dayOfWeek }.thenBy { it.sortMinutes }.thenBy { it.className.lowercase() })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun upsertTimetableEntry(
        id: String = "",
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        sortMinutes: Int,
        className: String,
        subject: String,
        note: String
    ): Result<Unit> {
        val cleanStart = startTime.trim().ifBlank { "08:00 AM" }.take(20)
        val cleanEnd = endTime.trim().ifBlank { "08:45 AM" }.take(20)
        val cleanClass = className.trim().ifBlank { "All Classes" }.take(80)
        val cleanSubject = subject.trim().take(100)
        if (cleanSubject.isEmpty()) return Result.failure(IllegalArgumentException("Subject is required."))
        val cleanNote = note.trim().take(200)
        val safeDay = dayOfWeek.coerceIn(1, 7)
        val safeSort = sortMinutes.coerceIn(0, 1440)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/timetable"
        return try {
            val uid = requireUserId()
            if (id.isBlank()) {
                val ref = timetableCol(uid).document()
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("dayOfWeek", safeDay)
                    put("startTime", cleanStart)
                    put("endTime", cleanEnd)
                    put("sortMinutes", safeSort)
                    put("className", cleanClass)
                    put("subject", cleanSubject)
                    if (cleanNote.isNotEmpty()) put("note", cleanNote)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val ref = timetableCol(uid).document(id)
                val payload = mapOf<String, Any>(
                    "dayOfWeek" to safeDay,
                    "startTime" to cleanStart,
                    "endTime" to cleanEnd,
                    "sortMinutes" to safeSort,
                    "className" to cleanClass,
                    "subject" to cleanSubject,
                    "note" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimetableEntry(entryId: String): Result<Unit> {
        if (entryId.isBlank()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/timetable/$entryId"
        return try {
            val uid = requireUserId()
            timetableCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Ustad Daily Diary & Lesson Plan ---

    fun observeDiary(uid: String): Flow<List<DiaryEntry>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/diary"
        emitAll(
            diaryCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiaryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<DiaryEntry> { it.dateIso }.thenBy { it.className.lowercase() })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun upsertDiaryEntry(
        id: String = "",
        dateIso: String,
        className: String,
        subject: String,
        taughtToday: String,
        planTomorrow: String,
        homework: String
    ): Result<Unit> {
        val cleanClass = className.trim().ifBlank { "All Classes" }.take(80)
        val cleanSubject = subject.trim().take(100)
        val cleanTaught = taughtToday.trim().take(600)
        if (cleanSubject.isEmpty() || cleanTaught.isEmpty()) {
            return Result.failure(IllegalArgumentException("Subject and what was taught today are required."))
        }
        val cleanPlan = planTomorrow.trim().take(600)
        val cleanHw = homework.trim().take(600)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/diary"
        return try {
            val uid = requireUserId()
            if (id.isBlank()) {
                val ref = diaryCol(uid).document()
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("dateIso", dateIso)
                    put("className", cleanClass)
                    put("subject", cleanSubject)
                    put("taughtToday", cleanTaught)
                    if (cleanPlan.isNotEmpty()) put("planTomorrow", cleanPlan)
                    if (cleanHw.isNotEmpty()) put("homework", cleanHw)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val ref = diaryCol(uid).document(id)
                val payload = mapOf<String, Any>(
                    "dateIso" to dateIso,
                    "className" to cleanClass,
                    "subject" to cleanSubject,
                    "taughtToday" to cleanTaught,
                    "planTomorrow" to cleanPlan,
                    "homework" to cleanHw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDiaryEntry(diaryId: String): Result<Unit> {
        if (diaryId.isBlank()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/diary/$diaryId"
        return try {
            val uid = requireUserId()
            diaryCol(uid).document(diaryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Student Awards & Certificate History (Trophy Shelf) ---

    fun observeAwards(uid: String): Flow<List<AwardRecord>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/awards"
        emitAll(
            awardsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AwardRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<AwardRecord> { it.issuedDateIso }.thenBy { it.serialNumber })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveAwardRecord(
        studentId: String,
        awardType: AwardType,
        title: String,
        periodLabel: String,
        serialNumber: String,
        issuedDateIso: String,
        citation: String = "",
        deterministicId: String? = null
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        val cleanPeriod = periodLabel.trim().take(80)
        val cleanSerial = serialNumber.trim().take(40)
        val cleanCitation = citation.trim().take(400)
        if (studentId.isBlank() || cleanTitle.isEmpty() || cleanSerial.isEmpty()) {
            return Result.failure(IllegalArgumentException("Student, award title, and serial number are required."))
        }
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/awards"
        return try {
            val uid = requireUserId()
            val ref = if (!deterministicId.isNullOrBlank()) {
                awardsCol(uid).document(deterministicId.take(120))
            } else {
                awardsCol(uid).document()
            }
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                ref.update(
                    mapOf(
                        "awardType" to awardType.code,
                        "title" to cleanTitle,
                        "periodLabel" to cleanPeriod,
                        "serialNumber" to cleanSerial,
                        "issuedDateIso" to issuedDateIso,
                        "citation" to cleanCitation,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("studentId", studentId)
                    put("awardType", awardType.code)
                    put("title", cleanTitle)
                    put("periodLabel", cleanPeriod)
                    put("serialNumber", cleanSerial)
                    put("issuedDateIso", issuedDateIso)
                    if (cleanCitation.isNotEmpty()) put("citation", cleanCitation)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBulkAwardRecords(items: List<AwardRecord>): Result<Int> {
        if (items.isEmpty()) return Result.success(0)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/awards"
        return try {
            val uid = requireUserId()
            val ops = items.mapNotNull { item ->
                val cleanTitle = item.title.trim().take(120)
                val cleanSerial = item.serialNumber.trim().take(40)
                if (item.studentId.isBlank() || cleanTitle.isEmpty() || cleanSerial.isEmpty()) return@mapNotNull null
                val ref = if (item.id.isNotBlank()) awardsCol(uid).document(item.id.take(120)) else awardsCol(uid).document()
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("studentId", item.studentId)
                    put("awardType", AwardType.fromCode(item.awardType).code)
                    put("title", cleanTitle)
                    put("periodLabel", item.periodLabel.trim().take(80))
                    put("serialNumber", cleanSerial)
                    put("issuedDateIso", item.issuedDateIso)
                    val cleanCit = item.citation.trim().take(400)
                    if (cleanCit.isNotEmpty()) put("citation", cleanCit)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref to payload
            }
            commitSetsInChunks(ops)
            Result.success(ops.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAwardRecord(awardId: String): Result<Unit> {
        if (awardId.isBlank()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/awards/$awardId"
        return try {
            val uid = requireUserId()
            awardsCol(uid).document(awardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Parent Leave Requests / Approved Chhutti Register ---

    fun observeLeaveRequests(uid: String): Flow<List<LeaveRequest>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid/leave_requests"
        emitAll(
            leaveRequestsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isBlank() || it.userId == uid }
                        .sortedWith(compareByDescending<LeaveRequest> { it.startDateIso }.thenBy { it.status })
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun upsertLeaveRequest(
        id: String = "",
        studentId: String,
        startDateIso: String,
        endDateIso: String,
        reason: String,
        status: LeaveRequestStatus = LeaveRequestStatus.APPROVED,
        autoSyncAttendance: Boolean = true,
        existingAttendanceIds: Set<String> = emptySet(),
        dateRangeList: List<String> = emptyList()
    ): Result<Unit> {
        val cleanReason = reason.trim().ifBlank { "Approved family leave" }.take(200)
        if (studentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select a student."))
        }
        val safeStart = if (startDateIso <= endDateIso) startDateIso else endDateIso
        val safeEnd = if (startDateIso <= endDateIso) endDateIso else startDateIso
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leave_requests"
        return try {
            val uid = requireUserId()
            if (id.isBlank()) {
                val ref = leaveRequestsCol(uid).document()
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "studentId" to studentId,
                    "startDateIso" to safeStart,
                    "endDateIso" to safeEnd,
                    "reason" to cleanReason,
                    "status" to status.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val ref = leaveRequestsCol(uid).document(id)
                ref.update(
                    mapOf(
                        "startDateIso" to safeStart,
                        "endDateIso" to safeEnd,
                        "reason" to cleanReason,
                        "status" to status.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Safely mark LEAVE on uncovered dates without overwriting existing PRESENT/LATE/ABSENT records
            if (autoSyncAttendance && status == LeaveRequestStatus.APPROVED && dateRangeList.isNotEmpty()) {
                val ops = dateRangeList.mapNotNull { dIso ->
                    val recId = "${dIso}_${studentId}"
                    if (recId in existingAttendanceIds) return@mapNotNull null
                    val ref = attendanceCol(uid).document(recId)
                    ref to mapOf<String, Any>(
                        "userId" to uid,
                        "studentId" to studentId,
                        "dateIso" to dIso,
                        "status" to AttendanceStatus.LEAVE.code,
                        "note" to "Approved Leave: $cleanReason".take(160),
                        "session" to AttendanceSession.MORNING.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                if (ops.isNotEmpty()) {
                    commitSetsInChunks(ops)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLeaveRequestStatus(
        leaveId: String,
        status: LeaveRequestStatus
    ): Result<Unit> {
        if (leaveId.isBlank()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leave_requests/$leaveId"
        return try {
            val uid = requireUserId()
            leaveRequestsCol(uid).document(leaveId).update(
                mapOf(
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLeaveRequest(leaveId: String): Result<Unit> {
        if (leaveId.isBlank()) return Result.success(Unit)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leave_requests/$leaveId"
        return try {
            val uid = requireUserId()
            leaveRequestsCol(uid).document(leaveId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Internal Batch Helpers ---

    private suspend fun getSnapshotFast(col: CollectionReference): QuerySnapshot {
        val remote = withTimeoutOrNull(4_500L) {
            runCatching { col.get().await() }.getOrNull()
        }
        return remote ?: col.get(Source.CACHE).await()
    }

    private suspend fun clearAllCloudDataInternal(uid: String) {
        val refs = mutableListOf<DocumentReference>()
        refs += getSnapshotFast(attendanceCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(holidaysCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(feesCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(remarksCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(noticesCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(examsCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(lessonsCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(timetableCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(diaryCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(studentsCol(uid)).documents.map { it.reference }
        refs += getSnapshotFast(classesCol(uid)).documents.map { it.reference }
        commitDeletesInChunks(refs)
    }

    private suspend fun commitSetsInChunks(ops: List<Pair<DocumentReference, Map<String, Any>>>) {
        ops.chunked(380).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (ref, data) -> batch.set(ref, data) }
            batch.commit().await()
        }
    }

    private suspend fun commitDeletesInChunks(refs: List<DocumentReference>) {
        refs.chunked(380).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
        }
    }

    // --- Preferences Delegation ---

    suspend fun setReminderEnabled(enabled: Boolean) = preferencesRepository.setReminderEnabled(enabled)
    suspend fun setReminderTime(hour: Int, minute: Int) = preferencesRepository.setReminderTime(hour, minute)
    suspend fun setReminderSoundStyle(style: AlarmSoundStyle) = preferencesRepository.setReminderSoundStyle(style)
    suspend fun setReminderVibrate(vibrate: Boolean) = preferencesRepository.setReminderVibrate(vibrate)
    suspend fun setReminderCustomAudioName(name: String) = preferencesRepository.setReminderCustomAudioName(name)
    suspend fun setThemeMode(mode: AppThemeMode) = preferencesRepository.setThemeMode(mode)
    suspend fun setLanguage(language: AppLanguage) = preferencesRepository.setLanguage(language)
    suspend fun setAppLockEnabled(enabled: Boolean) = preferencesRepository.setAppLockEnabled(enabled)
    suspend fun updateInstituteProfile(profile: InstituteProfile) = preferencesRepository.updateInstituteProfile(profile)
    suspend fun setSignatureThumb(signatureBase64: String) = preferencesRepository.setSignatureThumb(signatureBase64)
    suspend fun setClassTeachers(map: Map<String, String>) = preferencesRepository.setClassTeachers(map)
    suspend fun setDefaultMonthlyFee(amount: Int) = preferencesRepository.setDefaultMonthlyFee(amount)
    suspend fun setTodayReminderStatus(markedDateIso: String, holidayDateIso: String) =
        preferencesRepository.setTodayReminderStatus(markedDateIso, holidayDateIso)

    // --- JSON Backup Export / Restore (Synced to Cloud Firestore) ---

    suspend fun exportBackupJson(
        classes: List<ClassBatch>,
        students: List<Student>,
        records: List<AttendanceRecord>,
        holidays: List<Holiday>
    ): String {
        val prefs = preferencesRepository.getSnapshot()
        val now = System.currentTimeMillis()
        val payload = HaajiriBackupPayload(
            app = "Haajiri",
            version = 2,
            exportedAt = now,
            classes = classes.map { it.name },
            students = students.map {
                BackupStudent(
                    id = it.id,
                    name = it.name,
                    rollNumber = it.rollNumber,
                    className = it.className,
                    parentContact = it.parentContact,
                    avatarColorIndex = it.avatarColorIndex,
                    photoThumb = it.photoThumb
                )
            },
            attendance = records.map {
                BackupAttendanceRecord(
                    studentId = it.studentId,
                    dateIso = it.dateIso,
                    status = it.status,
                    note = it.note,
                    session = it.session
                )
            },
            holidays = holidays.map {
                BackupHoliday(
                    dateIso = it.dateIso,
                    reason = it.reason
                )
            },
            reminder = BackupReminder(
                enabled = prefs.reminder.enabled,
                hour = prefs.reminder.hour,
                minute = prefs.reminder.minute,
                soundStyle = prefs.reminder.soundStyle.code,
                vibrate = prefs.reminder.vibrate
            )
        )
        preferencesRepository.setLastBackupTimestamp(now)
        return backupManager.serialize(payload)
    }

    fun parseBackupJson(rawJson: String) = backupManager.parseAndValidate(rawJson)

    suspend fun restoreFromBackup(
        payload: HaajiriBackupPayload,
        mode: RestoreMode,
        currentClasses: List<ClassBatch>,
        currentStudents: List<Student>,
        currentAttendanceIds: Set<String>,
        currentHolidayDates: Set<String>
    ): Result<Unit> {
        val basePath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            if (mode == RestoreMode.REPLACE) {
                clearAllCloudDataInternal(uid)
            }

            // In MERGE mode, read authoritative existing doc IDs from Firestore so we never call
            // update() on a missing doc or set() (overwriting createdAt) on an existing doc.
            val existingClassNames = mutableSetOf<String>()
            val existingByKey = mutableMapOf<String, Student>()
            val existingRecSet = mutableSetOf<String>()
            val existingHolidaySet = mutableSetOf<String>()

            if (mode == RestoreMode.MERGE) {
                val liveClasses = runCatching {
                    getSnapshotFast(classesCol(uid)).toObjects(ClassBatch::class.java)
                }.getOrDefault(currentClasses)
                liveClasses.forEach { existingClassNames.add(it.name.trim().lowercase()) }

                val liveStudents = runCatching {
                    getSnapshotFast(studentsCol(uid)).toObjects(Student::class.java)
                }.getOrDefault(currentStudents)
                liveStudents.forEach { st ->
                    val k = "${st.className.trim().lowercase()}|${st.rollNumber.trim().lowercase()}|${st.name.trim().lowercase()}"
                    existingByKey[k] = st
                }

                val liveAttIds = runCatching {
                    getSnapshotFast(attendanceCol(uid)).documents.map { it.id }
                }.getOrDefault(currentAttendanceIds)
                existingRecSet.addAll(liveAttIds)

                val liveHolidayIds = runCatching {
                    getSnapshotFast(holidaysCol(uid)).documents.map { it.id }
                }.getOrDefault(currentHolidayDates)
                existingHolidaySet.addAll(liveHolidayIds)
            }

            val setOps = LinkedHashMap<String, Pair<DocumentReference, Map<String, Any>>>()
            val updateOps = LinkedHashMap<String, Pair<DocumentReference, Map<String, Any>>>()

            val allClassNames = (payload.classes + payload.students.map { it.className })
                .map { it.trim().take(80) }
                .filter { it.isNotEmpty() }
                .distinct()

            allClassNames.forEach { clsName ->
                if (clsName.lowercase() !in existingClassNames) {
                    existingClassNames.add(clsName.lowercase())
                    val ref = classesCol(uid).document()
                    setOps[ref.path] = ref to mapOf(
                        "userId" to uid,
                        "name" to clsName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }

            val idMap = mutableMapOf<String, String>()
            payload.students.forEach { s ->
                val cleanName = s.name.trim().take(100)
                if (cleanName.isEmpty()) return@forEach
                val cleanRoll = s.rollNumber.trim().ifEmpty { "—" }.take(30)
                val cleanClass = s.className.trim().ifEmpty { "General" }.take(80)
                val key = "${cleanClass.lowercase()}|${cleanRoll.lowercase()}|${cleanName.lowercase()}"
                val existing = existingByKey[key]
                if (existing != null && existing.id.isNotBlank()) {
                    idMap[s.id] = existing.id
                } else {
                    val ref = studentsCol(uid).document()
                    idMap[s.id] = ref.id
                    existingByKey[key] = Student(
                        id = ref.id,
                        userId = uid,
                        name = cleanName,
                        rollNumber = cleanRoll,
                        className = cleanClass
                    )
                    setOps[ref.path] = ref to buildMap {
                        put("userId", uid)
                        put("name", cleanName)
                        put("rollNumber", cleanRoll)
                        put("className", cleanClass)
                        val c = s.parentContact.trim().take(40)
                        if (c.isNotEmpty()) put("parentContact", c)
                        put("avatarColorIndex", s.avatarColorIndex.coerceIn(0, 20))
                        val p = s.photoThumb.trim()
                        if (p.isNotEmpty() && p.length <= 45_000) put("photoThumb", p)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                }
            }

            val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
            payload.attendance.forEach { rec ->
                val targetStudentId = idMap[rec.studentId] ?: return@forEach
                val cleanDate = rec.dateIso.trim()
                if (!cleanDate.matches(dateRegex)) return@forEach
                val normalizedStatus = AttendanceStatus.fromCode(rec.status)?.code ?: return@forEach
                val session = AttendanceSession.fromCode(rec.session)
                val recId = session.recordId(cleanDate, targetStudentId)
                val ref = attendanceCol(uid).document(recId)
                val cleanNote = rec.note.trim().take(160)
                if (recId in existingRecSet) {
                    updateOps[ref.path] = ref to buildMap<String, Any> {
                        put("status", normalizedStatus)
                        if (cleanNote.isNotEmpty()) put("note", cleanNote)
                        if (session != AttendanceSession.MORNING) put("session", session.code)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                } else {
                    setOps[ref.path] = ref to buildMap<String, Any> {
                        put("userId", uid)
                        put("studentId", targetStudentId)
                        put("dateIso", cleanDate)
                        put("status", normalizedStatus)
                        if (cleanNote.isNotEmpty()) put("note", cleanNote)
                        if (session != AttendanceSession.MORNING) put("session", session.code)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                }
            }

            payload.holidays.forEach { h ->
                val cleanDate = h.dateIso.trim()
                if (!cleanDate.matches(dateRegex)) return@forEach
                val ref = holidaysCol(uid).document(cleanDate)
                val cleanReason = h.reason.trim().ifEmpty { "Holiday" }.take(120)
                if (cleanDate in existingHolidaySet) {
                    updateOps[ref.path] = ref to mapOf(
                        "reason" to cleanReason,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    setOps[ref.path] = ref to mapOf(
                        "userId" to uid,
                        "dateIso" to cleanDate,
                        "reason" to cleanReason,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }

            commitSetsInChunks(setOps.values.toList())
            updateOps.values.toList().chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data) -> batch.update(ref, data) }
                batch.commit().await()
            }

            payload.reminder?.let { rem ->
                preferencesRepository.setReminderSettings(
                    ReminderSettings(
                        enabled = rem.enabled,
                        hour = rem.hour.coerceIn(0, 23),
                        minute = rem.minute.coerceIn(0, 59),
                        soundStyle = AlarmSoundStyle.fromCode(rem.soundStyle),
                        vibrate = rem.vibrate ?: true
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    fun buildReportCsv(
        periodTitle: String,
        holidayCount: Int,
        rows: List<CsvStudentReportRow>
    ): String = backupManager.buildReportCsv(periodTitle, holidayCount, rows)
}
