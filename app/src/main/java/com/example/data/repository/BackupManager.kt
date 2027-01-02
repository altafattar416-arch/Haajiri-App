package com.example.data.repository

import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.BackupAttendanceRecord
import com.example.data.model.BackupHoliday
import com.example.data.model.BackupReminder
import com.example.data.model.BackupStudent
import com.example.data.model.HaajiriBackupPayload
import com.example.data.model.PendingRestorePreview
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Rock-solid, schema-tolerant JSON Backup serializer & parser powered by org.json.
 * Zero reflection/ProGuard pitfalls; handles UTF-8 BOM, null fields, numeric IDs (legacy v1),
 * alternate field names, short status codes (P/A/L), wrapped envelopes, and full v2 backups.
 */
class BackupManager {

    fun serialize(payload: HaajiriBackupPayload): String {
        val root = JSONObject().apply {
            put("app", payload.app)
            put("version", payload.version)
            put("exportedAt", payload.exportedAt)
            put("classes", JSONArray().apply {
                payload.classes.forEach { put(it) }
            })
            put("students", JSONArray().apply {
                payload.students.forEach { st ->
                    put(
                        JSONObject().apply {
                            put("id", st.id)
                            put("name", st.name)
                            put("rollNumber", st.rollNumber)
                            put("className", st.className)
                            put("parentContact", st.parentContact)
                            put("avatarColorIndex", st.avatarColorIndex)
                            put("photoThumb", st.photoThumb)
                        }
                    )
                }
            })
            put("attendance", JSONArray().apply {
                payload.attendance.forEach { rec ->
                    put(
                        JSONObject().apply {
                            put("studentId", rec.studentId)
                            put("dateIso", rec.dateIso)
                            put("status", rec.status)
                            if (rec.note.isNotBlank()) put("note", rec.note)
                            if (rec.session.isNotBlank()) put("session", rec.session)
                        }
                    )
                }
            })
            put("holidays", JSONArray().apply {
                payload.holidays.forEach { h ->
                    put(
                        JSONObject().apply {
                            put("dateIso", h.dateIso)
                            put("reason", h.reason)
                        }
                    )
                }
            })
            payload.reminder?.let { rem ->
                put(
                    "reminder",
                    JSONObject().apply {
                        put("enabled", rem.enabled)
                        put("hour", rem.hour)
                        put("minute", rem.minute)
                        rem.soundStyle?.let { put("soundStyle", it) }
                        rem.vibrate?.let { put("vibrate", it) }
                    }
                )
            }
        }
        return root.toString(2)
    }

    fun parseAndValidate(rawJson: String): Result<PendingRestorePreview> {
        return runCatching {
            val cleanedRaw = rawJson
                .replace("\uFEFF", "")
                .replace("\u0000", "")
                .trim()

            if (cleanedRaw.isEmpty()) {
                throw IllegalArgumentException("Selected backup file is empty.")
            }
            if (cleanedRaw.startsWith("%PDF", ignoreCase = true)) {
                throw IllegalArgumentException("This is a PDF report, not a JSON backup. Please select a haajiri-backup-*.json file.")
            }

            // Support top-level JSONObject OR top-level JSONArray of students
            val rootObj: JSONObject = when {
                cleanedRaw.startsWith("{") -> JSONObject(cleanedRaw)
                cleanedRaw.startsWith("[") -> JSONObject().apply {
                    put("app", "Haajiri")
                    put("students", JSONArray(cleanedRaw))
                }
                else -> {
                    val objIdx = cleanedRaw.indexOf('{')
                    val arrIdx = cleanedRaw.indexOf('[')
                    val candidateIdx = listOf(objIdx, arrIdx).filter { it >= 0 }.minOrNull() ?: -1
                    if (candidateIdx < 0) {
                        throw IllegalArgumentException("File is not valid JSON. Please choose your haajiri-backup-*.json file.")
                    }
                    val sliced = cleanedRaw.substring(candidateIdx).trim()
                    if (sliced.startsWith("{")) {
                        JSONObject(sliced)
                    } else {
                        JSONObject().apply {
                            put("app", "Haajiri")
                            put("students", JSONArray(sliced))
                        }
                    }
                }
            }

            // Unwrap nested envelope like {"data": {...}} or {"backup": {...}} if present
            val obj = unwrapEnvelope(rootObj)

            val appName = obj.optCleanString("app", "appName").ifBlank { "" }
            val version = obj.optIntSafe("version", 2)
            val exportedAt = parseTimestamp(obj, "exportedAt", "exported_at", "timestamp", "createdAt")

            val parsedClasses = parseClasses(obj)
            val parsedStudents = parseStudents(obj)
            val parsedAttendance = parseAttendance(obj, parsedStudents)
            val parsedHolidays = parseHolidays(obj)
            val parsedReminder = parseReminder(obj)

            val isRecognizedBackup = appName.equals("Haajiri", ignoreCase = true) ||
                parsedStudents.isNotEmpty() ||
                parsedClasses.isNotEmpty() ||
                parsedAttendance.isNotEmpty() ||
                parsedHolidays.isNotEmpty() ||
                obj.has("students") ||
                obj.has("attendance") ||
                obj.has("classes")

            if (!isRecognizedBackup) {
                throw IllegalArgumentException("This JSON file does not contain Haajiri students, classes, or attendance data.")
            }

            val finalClasses = (parsedClasses + parsedStudents.map { it.className })
                .map { it.trim().take(80) }
                .filter { it.isNotEmpty() }
                .distinct()

            val sanitized = HaajiriBackupPayload(
                app = appName.ifBlank { "Haajiri" },
                version = version,
                exportedAt = exportedAt,
                classes = finalClasses,
                students = parsedStudents,
                attendance = parsedAttendance,
                holidays = parsedHolidays,
                reminder = parsedReminder
            )

            PendingRestorePreview(
                payload = sanitized,
                studentCount = parsedStudents.size,
                classCount = finalClasses.size,
                recordCount = parsedAttendance.size,
                holidayCount = parsedHolidays.size,
                exportedAt = exportedAt
            )
        }
    }

    private fun unwrapEnvelope(root: JSONObject): JSONObject {
        val directKeys = listOf("students", "attendance", "records", "attendanceRecords", "classes", "batches", "holidays")
        if (directKeys.any { root.has(it) } || root.optCleanString("app").equals("Haajiri", ignoreCase = true)) {
            return root
        }
        for (wrapperKey in listOf("data", "backup", "payload", "haajiri")) {
            val inner = root.optJSONObject(wrapperKey)
            if (inner != null) return inner
        }
        return root
    }

    private fun parseClasses(obj: JSONObject): List<String> {
        val arr = obj.optFirstArray("classes", "batches", "classList") ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i) ?: continue
            val name = when (item) {
                is String -> item.trim()
                is JSONObject -> item.optCleanString("name", "className", "title", "batch")
                else -> item.toString().trim()
            }
            if (name.isNotEmpty() && !name.equals("null", ignoreCase = true)) {
                out.add(name.take(80))
            }
        }
        return out.distinct()
    }

    private fun parseStudents(obj: JSONObject): List<BackupStudent> {
        val arr = obj.optFirstArray("students", "studentList", "pupils", "learners") ?: return emptyList()
        val out = mutableListOf<BackupStudent>()
        val usedIds = HashSet<String>()
        for (i in 0 until arr.length()) {
            val stObj = arr.optJSONObject(i) ?: continue
            val name = stObj.optCleanString("name", "studentName", "fullName", "student_name")
            if (name.isBlank()) continue

            val rawId = stObj.optCleanString("id", "studentId", "_id", "student_id")
            val baseId = rawId.ifBlank { "imported_${i + 1}" }
            val uniqueId = if (baseId in usedIds) "${baseId}_${i + 1}" else baseId
            usedIds.add(uniqueId)

            val roll = stObj.optCleanString("rollNumber", "rollNo", "roll", "roll_number")
                .ifBlank { (i + 1).toString() }
                .take(30)
            val cls = stObj.optCleanString("className", "class", "batch", "grade", "class_name")
                .ifBlank { "General" }
                .take(80)
            val contact = stObj.optCleanString("parentContact", "parentPhone", "phone", "contact", "mobile", "parent_contact")
                .take(40)
            val colorIdx = stObj.optIntSafe("avatarColorIndex", stObj.optIntSafe("colorIndex", i % 6))
                .coerceIn(0, 20)
            val rawPhoto = stObj.optCleanString("photoThumb", "photo", "avatar", "photo_thumb")
            val photo = if (rawPhoto.length <= 45_000) rawPhoto else ""

            out.add(
                BackupStudent(
                    id = uniqueId,
                    name = name.take(100),
                    rollNumber = roll,
                    className = cls,
                    parentContact = contact,
                    avatarColorIndex = colorIdx,
                    photoThumb = photo
                )
            )
        }
        return out
    }

    private fun parseAttendance(obj: JSONObject, students: List<BackupStudent>): List<BackupAttendanceRecord> {
        val validStudentIds = students.map { it.id }.toHashSet()
        val idByRoll = students.associate { it.rollNumber.trim().lowercase() to it.id }
        val idByName = students.associate { it.name.trim().lowercase() to it.id }
        val dedup = LinkedHashMap<String, BackupAttendanceRecord>()

        // 1. Standard top-level attendance array
        val arr = obj.optFirstArray("attendance", "records", "attendanceRecords", "logs", "entries")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val recObj = arr.optJSONObject(i) ?: continue
                val rawSid = recObj.optCleanString("studentId", "student_id", "sid")
                val resolvedId = when {
                    rawSid in validStudentIds -> rawSid
                    rawSid.isNotBlank() && idByRoll[rawSid.lowercase()] != null -> idByRoll[rawSid.lowercase()]!!
                    else -> {
                        val roll = recObj.optCleanString("rollNumber", "rollNo", "roll").lowercase()
                        val name = recObj.optCleanString("studentName", "name").lowercase()
                        idByRoll[roll] ?: idByName[name] ?: ""
                    }
                }
                if (resolvedId.isBlank()) continue

                val dateIso = normalizeDateIso(recObj.optCleanString("dateIso", "date", "day", "date_iso")) ?: continue
                val status = normalizeAttendanceStatus(recObj.optCleanString("status", "attendanceStatus", "mark", "state")) ?: continue
                val note = recObj.optCleanString("note", "reason", "remark", "comment").take(160)
                val session = AttendanceSession.fromCode(recObj.optCleanString("session", "shift", "period"))
                val recKey = session.recordId(dateIso, resolvedId)

                dedup[recKey] = BackupAttendanceRecord(
                    studentId = resolvedId,
                    dateIso = dateIso,
                    status = status.code,
                    note = note,
                    session = if (session == AttendanceSession.MORNING) "" else session.code
                )
            }
        }

        // 2. Also support nested per-student attendance map/array if provided
        val stArr = obj.optFirstArray("students", "studentList", "pupils", "learners")
        if (stArr != null) {
            for (i in 0 until stArr.length()) {
                val stObj = stArr.optJSONObject(i) ?: continue
                val stName = stObj.optCleanString("name", "studentName", "fullName", "student_name")
                val rawId = stObj.optCleanString("id", "studentId", "_id", "student_id")
                val resolvedId = when {
                    rawId in validStudentIds -> rawId
                    stName.isNotBlank() && idByName[stName.lowercase()] != null -> idByName[stName.lowercase()]!!
                    else -> continue
                }
                val nestedArr = stObj.optFirstArray("attendance", "records", "logs")
                if (nestedArr != null) {
                    for (j in 0 until nestedArr.length()) {
                        val recObj = nestedArr.optJSONObject(j) ?: continue
                        val dateIso = normalizeDateIso(recObj.optCleanString("dateIso", "date", "day")) ?: continue
                        val status = normalizeAttendanceStatus(recObj.optCleanString("status", "mark", "state")) ?: continue
                        val note = recObj.optCleanString("note", "reason", "remark", "comment").take(160)
                        dedup["${dateIso}_$resolvedId"] = BackupAttendanceRecord(
                            studentId = resolvedId,
                            dateIso = dateIso,
                            status = status.code,
                            note = note
                        )
                    }
                }
                val nestedMap = stObj.optJSONObject("attendance") ?: stObj.optJSONObject("days")
                if (nestedMap != null) {
                    val keys = nestedMap.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val dateIso = normalizeDateIso(k) ?: continue
                        val status = normalizeAttendanceStatus(nestedMap.optString(k, "")) ?: continue
                        dedup["${dateIso}_$resolvedId"] = BackupAttendanceRecord(
                            studentId = resolvedId,
                            dateIso = dateIso,
                            status = status.code
                        )
                    }
                }
            }
        }

        return dedup.values.toList()
    }

    private fun parseHolidays(obj: JSONObject): List<BackupHoliday> {
        val arr = obj.optFirstArray("holidays", "chutti", "chuttis", "offDays") ?: return emptyList()
        val dedup = LinkedHashMap<String, BackupHoliday>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i) ?: continue
            val (rawDate, rawReason) = when (item) {
                is String -> item to "Holiday"
                is JSONObject -> item.optCleanString("dateIso", "date", "day", "date_iso") to
                    item.optCleanString("reason", "title", "note", "label").ifBlank { "Holiday" }
                else -> continue
            }
            val dateIso = normalizeDateIso(rawDate) ?: continue
            dedup[dateIso] = BackupHoliday(
                dateIso = dateIso,
                reason = rawReason.take(120)
            )
        }
        return dedup.values.toList()
    }

    private fun parseReminder(obj: JSONObject): BackupReminder? {
        val remObj = obj.optJSONObject("reminder") ?: return null
        val enabled = when (val raw = remObj.opt("enabled")) {
            is Boolean -> raw
            is String -> raw.equals("true", ignoreCase = true)
            is Number -> raw.toInt() != 0
            else -> true
        }
        val hour = remObj.optIntSafe("hour", 9).coerceIn(0, 23)
        val minute = remObj.optIntSafe("minute", 30).coerceIn(0, 59)
        val soundStyle = remObj.optCleanString("soundStyle", "sound_style").ifBlank { null }
        val vibrate = if (remObj.has("vibrate") && !remObj.isNull("vibrate")) {
            when (val raw = remObj.opt("vibrate")) {
                is Boolean -> raw
                is String -> raw.equals("true", ignoreCase = true)
                else -> true
            }
        } else {
            null
        }
        return BackupReminder(
            enabled = enabled,
            hour = hour,
            minute = minute,
            soundStyle = soundStyle,
            vibrate = vibrate
        )
    }

    private fun normalizeAttendanceStatus(raw: String): AttendanceStatus? {
        val cleaned = raw.trim().uppercase(Locale.US)
        return when (cleaned) {
            "PRESENT", "P", "1", "ATTENDED", "AAYE" -> AttendanceStatus.PRESENT
            "ABSENT", "A", "0", "NAHI AAYE" -> AttendanceStatus.ABSENT
            "LATE", "L", "2", "DELAYED" -> AttendanceStatus.LATE
            "LEAVE", "LV", "EXCUSED", "CHUTTI", "3" -> AttendanceStatus.LEAVE
            else -> AttendanceStatus.fromCode(cleaned)
        }
    }

    private fun normalizeDateIso(raw: String): String? {
        val cleaned = raw.trim().take(10)
        if (cleaned.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return cleaned
        // Support yyyy-M-d or yyyy/M/d
        val ymd = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$").matchEntire(raw.trim())
        if (ymd != null) {
            val y = ymd.groupValues[1].toIntOrNull() ?: return null
            val m = ymd.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            val d = ymd.groupValues[3].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
            return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
        }
        // Support dd-MM-yyyy or dd/MM/yyyy
        val dmy = Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$").matchEntire(raw.trim())
        if (dmy != null) {
            val d = dmy.groupValues[1].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
            val m = dmy.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            val y = dmy.groupValues[3].toIntOrNull() ?: return null
            return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
        }
        return null
    }

    private fun parseTimestamp(obj: JSONObject, vararg keys: String): Long {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val v = obj.opt(k) ?: continue
            when (v) {
                is Number -> return v.toLong()
                is String -> {
                    v.trim().toLongOrNull()?.let { return it }
                    runCatching {
                        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(v.trim().take(19))?.time
                    }.getOrNull()?.let { return it }
                }
            }
        }
        return 0L
    }

    private fun JSONObject.optFirstArray(vararg keys: String): JSONArray? {
        for (k in keys) {
            val arr = optJSONArray(k)
            if (arr != null) return arr
        }
        return null
    }

    private fun JSONObject.optCleanString(vararg keys: String): String {
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val raw = opt(k) ?: continue
            if (raw === JSONObject.NULL) continue
            val s = raw.toString().trim()
            if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) {
                return s
            }
        }
        return ""
    }

    private fun JSONObject.optIntSafe(key: String, default: Int): Int {
        if (!has(key) || isNull(key)) return default
        val raw = opt(key) ?: return default
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: default
            else -> default
        }
    }

    fun buildReportCsv(
        periodTitle: String,
        holidayCount: Int,
        rows: List<CsvStudentReportRow>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Haajiri Attendance Report,${csvEscape(periodTitle)},Holidays: $holidayCount")
        val stars = rows.filter { it.achievement.isNotBlank() }.take(5)
        if (stars.isNotEmpty()) {
            val summary = stars.mapIndexed { idx, s ->
                "#${idx + 1} ${s.studentName} (${s.achievement} ${s.percentage}%)"
            }.joinToString(" | ")
            sb.appendLine("Active Star Performers & Achievements,${csvEscape(summary)}")
        }
        sb.appendLine("Roll No,Student Name,Class,Present,Absent,Late,Working Days,Attendance %,Achievement,Active Streak (Days)")
        rows.forEach { row ->
            sb.appendLine(
                listOf(
                    csvEscape(row.rollNumber),
                    csvEscape(row.studentName),
                    csvEscape(row.className),
                    row.present.toString(),
                    row.absent.toString(),
                    row.late.toString(),
                    row.total.toString(),
                    "${row.percentage}%",
                    csvEscape(row.achievement.ifBlank { "—" }),
                    row.currentStreak.toString()
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}

data class CsvStudentReportRow(
    val rollNumber: String,
    val studentName: String,
    val className: String,
    val present: Int,
    val absent: Int,
    val late: Int,
    val total: Int,
    val percentage: Int,
    val achievement: String = "",
    val currentStreak: Int = 0
)
