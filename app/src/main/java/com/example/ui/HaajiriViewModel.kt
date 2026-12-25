package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.AwardType
import com.example.data.model.FeeStatus
import com.example.data.model.InstituteProfile
import com.example.data.model.LeaveRequestStatus
import com.example.data.model.LessonStatus
import com.example.data.model.NoticeCategory
import com.example.data.model.PendingRestorePreview
import com.example.data.model.RemarkCategory
import com.example.data.model.ReportTimeframe
import com.example.data.model.ReportViewMode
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
import com.example.data.remote.Student
import com.example.data.remote.StudentRemark
import com.example.data.remote.TimetableEntry
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.repository.CsvStudentImportRow
import com.example.data.repository.HaajiriRepository
import com.example.data.repository.PreferencesRepository
import com.example.reminder.ReminderAlarmPlayer
import com.example.reminder.ReminderScheduler
import com.example.util.DateUtils
import com.example.util.PdfReportFormat
import com.example.util.PdfReportGenerator
import com.example.widget.HaajiriWidgetProvider
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.OutputStream

@Immutable
data class ReportExportSpec(
    val timeframe: ReportTimeframe,
    val periodOffset: Int = 0,
    val customStartIso: String = DateUtils.addDays(DateUtils.todayIso(), -13),
    val customEndIso: String = DateUtils.todayIso(),
    val classFilter: String? = null,
    val pdfFormat: PdfReportFormat = PdfReportFormat.NORMAL
) {
    fun suggestedFileSlug(): String {
        val base = when (timeframe) {
            ReportTimeframe.WEEKLY -> {
                val (s, e) = DateUtils.weekRange(periodOffset)
                "weekly-${s}_to_${e}"
            }
            ReportTimeframe.MONTHLY -> {
                val (year, monthZero) = DateUtils.monthYearPair(periodOffset)
                String.format("monthly-%04d-%02d", year, monthZero + 1)
            }
            ReportTimeframe.YEARLY -> "yearly-${DateUtils.yearNumber(periodOffset)}"
            ReportTimeframe.CUSTOM -> {
                val (s, e) = if (customStartIso <= customEndIso) customStartIso to customEndIso else customEndIso to customStartIso
                "custom-${s}_to_${e}"
            }
        }
        return if (pdfFormat == PdfReportFormat.REGISTER_SHEET) "register-$base" else base
    }
}

@Immutable
data class BulkAttendanceUndoSnapshot(
    val dateIso: String,
    val session: AttendanceSession = AttendanceSession.MORNING,
    val label: String,
    val previousByStudent: Map<String, Pair<AttendanceStatus, String>?>
)

@Immutable
data class HaajiriUiState(
    val isLoadingCloud: Boolean = true,
    val cloudError: String? = null,
    val classes: List<ClassBatch> = emptyList(),
    val availableClasses: List<String> = emptyList(),
    val students: List<Student> = emptyList(),
    val archivedStudents: List<Student> = emptyList(),
    val allAttendance: List<AttendanceRecord> = emptyList(),
    val holidays: List<Holiday> = emptyList(),
    val holidayByDate: Map<String, Holiday> = emptyMap(),
    val fees: List<FeeRecord> = emptyList(),
    val remarks: List<StudentRemark> = emptyList(),
    val notices: List<ClassNotice> = emptyList(),
    val exams: List<ExamRecord> = emptyList(),
    val lessons: List<LessonProgress> = emptyList(),
    val timetable: List<TimetableEntry> = emptyList(),
    val diaryEntries: List<DiaryEntry> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val todayIso: String = DateUtils.todayIso(),
    val selectedAttendanceDateIso: String = DateUtils.todayIso(),
    val selectedAttendanceSession: AttendanceSession = AttendanceSession.MORNING,
    val attendanceSearchQuery: String = "",
    val attendanceClassFilter: String? = null,
    val reportTimeframe: ReportTimeframe = ReportTimeframe.WEEKLY,
    val reportViewMode: ReportViewMode = ReportViewMode.CARDS,
    val reportPeriodOffset: Int = 0,
    val customReportStartIso: String = DateUtils.addDays(DateUtils.todayIso(), -13),
    val customReportEndIso: String = DateUtils.todayIso(),
    val reportClassFilter: String? = null,
    val showInAppReminderBanner: Boolean = false,
    val isAlarmRinging: Boolean = false,
    val reminderDismissedForToday: Boolean = false,
    // Pre-computed on Dispatchers.Default for smooth 60fps UI scrolling
    val todayOverview: DayOverviewSummary = DayOverviewSummary(),
    val weeklyAttendanceRate: Int = 0,
    val topAttendees: List<StudentPeriodReport> = emptyList(),
    val frequentAbsentees: List<StudentPeriodReport> = emptyList(),
    val needsAttentionAlerts: List<StudentAttentionAlert> = emptyList(),
    val weeklyAchievements: List<StudentAchievement> = emptyList(),
    val monthlyAchievements: List<StudentAchievement> = emptyList(),
    val filteredAttendanceStudents: List<Student> = emptyList(),
    val selectedDateStatusMap: Map<String, AttendanceStatus> = emptyMap(),
    val selectedDateNoteMap: Map<String, String> = emptyMap(),
    val selectedDateFilteredSummary: DayOverviewSummary = DayOverviewSummary(),
    val periodReport: PeriodAnalyticsReport = PeriodAnalyticsReport()
) {
    val todayHoliday: Holiday? get() = holidayByDate[todayIso]
    val selectedDateHoliday: Holiday? get() = holidayByDate[selectedAttendanceDateIso]
}

class HaajiriViewModel(
    private val app: Application,
    private val userId: String,
    private val repository: HaajiriRepository = HaajiriRepository(
        context = app,
        preferencesRepository = PreferencesRepository(app),
        expectedUserId = userId
    )
) : ViewModel() {

    private val _selectedDateIso = MutableStateFlow(DateUtils.todayIso())
    private val _selectedAttendanceSession = MutableStateFlow(AttendanceSession.MORNING)
    private val _searchQuery = MutableStateFlow("")
    private val _attendanceClassFilter = MutableStateFlow<String?>(null)
    private val _reportTimeframe = MutableStateFlow(ReportTimeframe.WEEKLY)
    private val _reportViewMode = MutableStateFlow(ReportViewMode.CARDS)
    private val _reportPeriodOffset = MutableStateFlow(0)
    private val _customReportStartIso = MutableStateFlow(DateUtils.addDays(DateUtils.todayIso(), -13))
    private val _customReportEndIso = MutableStateFlow(DateUtils.todayIso())
    private val _reportClassFilter = MutableStateFlow<String?>(null)
    private val _reminderDismissed = MutableStateFlow(false)
    private val _forcedReminderPreview = MutableStateFlow(false)
    private val _clockTick = MutableStateFlow(System.currentTimeMillis())
    private val _cloudError = MutableStateFlow<String?>(null)

    // Dedicated StateFlows decoupled from Firestore combine() so system File Picker ON_STOP never drops restore dialogs
    private val _pendingRestorePreview = MutableStateFlow<PendingRestorePreview?>(null)
    val pendingRestorePreview: StateFlow<PendingRestorePreview?> = _pendingRestorePreview.asStateFlow()

    private val _isRestoringBackup = MutableStateFlow(false)
    val isRestoringBackup: StateFlow<Boolean> = _isRestoringBackup.asStateFlow()

    private val _isClearingData = MutableStateFlow(false)
    val isClearingData: StateFlow<Boolean> = _isClearingData.asStateFlow()

    private val _activeCelebration = MutableStateFlow<StudentAchievement?>(null)
    val activeCelebration: StateFlow<StudentAchievement?> = _activeCelebration.asStateFlow()

    val awardHistory: StateFlow<List<AwardRecord>> = repository.observeAwards(userId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val leaveRequests: StateFlow<List<LeaveRequest>> = repository.observeLeaveRequests(userId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _bulkUndoSnapshot = MutableStateFlow<BulkAttendanceUndoSnapshot?>(null)
    val bulkUndoSnapshot: StateFlow<BulkAttendanceUndoSnapshot?> = _bulkUndoSnapshot.asStateFlow()

    private var bulkUndoDismissJob: kotlinx.coroutines.Job? = null
    private val celebratedStreakKeys = HashSet<String>()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _studentDetailId = MutableStateFlow<String?>(null)
    val studentDetailId: StateFlow<String?> = _studentDetailId.asStateFlow()

    private fun <T> observeCloudSafely(
        flow: kotlinx.coroutines.flow.Flow<List<T>>,
        fallbackMessage: String
    ): kotlinx.coroutines.flow.Flow<CloudSlice<T>> {
        return flow
            .map { list -> CloudSlice(items = list, loaded = true, error = null) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val friendly = friendlyFirestoreMessage(firestoreError ?: error, fallbackMessage)
                emit(CloudSlice(items = emptyList(), loaded = true, error = friendly))
            }
    }

    private val coreCloudDataFlow = combine(
        observeCloudSafely(repository.observeClasses(userId), "Unable to sync classes from cloud."),
        observeCloudSafely(repository.observeStudents(userId), "Unable to sync students from cloud."),
        observeCloudSafely(repository.observeAttendance(userId), "Unable to sync attendance from cloud."),
        observeCloudSafely(repository.observeHolidays(userId), "Unable to sync holidays from cloud.")
    ) { classesSlice, studentsSlice, attendanceSlice, holidaysSlice ->
        val err = classesSlice.error
            ?: studentsSlice.error
            ?: attendanceSlice.error
            ?: holidaysSlice.error
        CloudSnapshot(
            loaded = classesSlice.loaded && studentsSlice.loaded && attendanceSlice.loaded && holidaysSlice.loaded,
            error = err,
            classes = classesSlice.items,
            students = studentsSlice.items,
            attendance = attendanceSlice.items,
            holidays = holidaysSlice.items
        )
    }

    private val extraCloudDataFlow = combine(
        observeCloudSafely(repository.observeFees(userId), "Unable to sync monthly fees."),
        observeCloudSafely(repository.observeRemarks(userId), "Unable to sync student remarks."),
        observeCloudSafely(repository.observeNotices(userId), "Unable to sync class notices."),
        observeCloudSafely(repository.observeExams(userId), "Unable to sync class exams."),
        observeCloudSafely(repository.observeLessons(userId), "Unable to sync Sabaq lessons."),
        observeCloudSafely(repository.observeTimetable(userId), "Unable to sync class timetable."),
        observeCloudSafely(repository.observeDiary(userId), "Unable to sync daily diary.")
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ExtraCloudSnapshot(
            fees = (arr[0] as CloudSlice<FeeRecord>).items,
            remarks = (arr[1] as CloudSlice<StudentRemark>).items,
            notices = (arr[2] as CloudSlice<ClassNotice>).items,
            exams = (arr[3] as CloudSlice<ExamRecord>).items,
            lessons = (arr[4] as CloudSlice<LessonProgress>).items,
            timetable = (arr[5] as CloudSlice<TimetableEntry>).items,
            diaryEntries = (arr[6] as CloudSlice<DiaryEntry>).items
        )
    }

    private val customRangeFlow = combine(_customReportStartIso, _customReportEndIso) { s, e -> s to e }

    private val filterStateFlow = combine(
        _selectedDateIso,
        _selectedAttendanceSession,
        _searchQuery,
        _attendanceClassFilter,
        _reportTimeframe,
        _reportPeriodOffset,
        customRangeFlow,
        _reportViewMode
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val range = arr[6] as Pair<String, String>
        FilterBundle(
            dateIso = arr[0] as String,
            attendanceSession = arr[1] as AttendanceSession,
            searchQuery = arr[2] as String,
            attendanceClassFilter = arr[3] as String?,
            timeframe = arr[4] as ReportTimeframe,
            periodOffset = arr[5] as Int,
            customStartIso = range.first,
            customEndIso = range.second,
            reportViewMode = arr[7] as ReportViewMode
        )
    }

    // Only emits when calendar day changes or reminder-time threshold flips (avoids 30s full recomputations)
    private val clockStatusFlow = combine(_clockTick, repository.preferencesFlow) { _, prefs ->
        DateUtils.todayIso() to DateUtils.hasReachedReminderTime(prefs.reminder.hour, prefs.reminder.minute)
    }.distinctUntilChanged()

    private val todayIsoFlow = clockStatusFlow.map { it.first }.distinctUntilChanged()

    /**
     * Memoized heavy Home/Insights analytics flow: ONLY recomputes when students, attendance,
     * holidays, or calendar day actually change — ZERO work on search typing, date browsing,
     * language/theme toggle, or Fees/Timetable/Diary edits!
     */
    private val homeAnalyticsFlow = combine(coreCloudDataFlow, todayIsoFlow) { core, today ->
        val holidayByDate = core.holidays.associateBy { it.dateIso }
        val holidayDates = holidayByDate.keys
        val activeStudents = core.students.filter { !it.archived }
        val archivedStudents = core.students.filter { it.archived }
        val availableClasses = (core.classes.map { it.name } + activeStudents.map { it.className })
            .distinct()
            .sorted()

        val todayOverview = HaajiriAnalytics.computeDayOverview(activeStudents, core.attendance, today)
        val weeklyRate = HaajiriAnalytics.computeRecentWeeklyRate(activeStudents, core.attendance, holidayDates)
        val (topAttendees, frequentAbsentees) = HaajiriAnalytics.computeStudentInsights(
            activeStudents,
            core.attendance,
            holidayDates
        )
        val needsAttentionAlerts = HaajiriAnalytics.computeNeedsAttentionAlerts(
            activeStudents,
            core.attendance,
            holidayDates
        )
        val (weekStart, weekEnd) = DateUtils.weekRange(0)
        val weeklyAchievements = HaajiriAnalytics.computeSpotlightAchievements(
            students = activeStudents,
            allRecords = core.attendance,
            holidays = core.holidays,
            startIso = weekStart,
            endIso = weekEnd,
            periodLabel = "This Week",
            limit = 5
        )
        val (monthStart, monthEnd) = DateUtils.monthRange(0)
        val monthlyAchievements = HaajiriAnalytics.computeSpotlightAchievements(
            students = activeStudents,
            allRecords = core.attendance,
            holidays = core.holidays,
            startIso = monthStart,
            endIso = monthEnd,
            periodLabel = DateUtils.monthLabel(0),
            limit = 5
        )
        HomeAnalyticsBundle(
            core = core,
            today = today,
            holidayByDate = holidayByDate,
            activeStudents = activeStudents,
            archivedStudents = archivedStudents,
            availableClasses = availableClasses,
            todayOverview = todayOverview,
            weeklyRate = weeklyRate,
            topAttendees = topAttendees,
            frequentAbsentees = frequentAbsentees,
            needsAttentionAlerts = needsAttentionAlerts,
            weeklyAchievements = weeklyAchievements,
            monthlyAchievements = monthlyAchievements
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)

    private val reportFilterFlow = combine(
        _reportTimeframe,
        _reportPeriodOffset,
        customRangeFlow,
        _reportClassFilter
    ) { tf, offset, range, cls ->
        ReportFilterKey(tf, offset, range.first, range.second, cls)
    }.distinctUntilChanged()

    /**
     * Memoized heavy Period Report flow: ONLY recomputes when report filters or attendance change!
     */
    private val periodReportFlow = combine(coreCloudDataFlow, reportFilterFlow) { core, rf ->
        val activeStudents = core.students.filter { !it.archived }
        HaajiriAnalytics.computePeriodReport(
            timeframe = rf.timeframe,
            periodOffset = rf.periodOffset,
            students = activeStudents,
            allRecords = core.attendance,
            holidays = core.holidays,
            classFilter = rf.classFilter,
            customStartIso = rf.customStartIso,
            customEndIso = rf.customEndIso
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)

    private val metaStateFlow = combine(
        _reportClassFilter,
        _reminderDismissed,
        _forcedReminderPreview,
        clockStatusFlow,
        ReminderAlarmPlayer.isRinging,
        _cloudError
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val clockStatus = arr[3] as Pair<String, Boolean>
        MetaBundle(
            reportClassFilter = arr[0] as String?,
            reminderDismissed = arr[1] as Boolean,
            forcedReminder = arr[2] as Boolean,
            todayIso = clockStatus.first,
            reminderTimeReached = clockStatus.second,
            isAlarmRinging = arr[4] as Boolean,
            transientCloudError = arr[5] as String?
        )
    }

    val uiState: StateFlow<HaajiriUiState> = combine(
        homeAnalyticsFlow,
        periodReportFlow,
        extraCloudDataFlow,
        repository.preferencesFlow,
        filterStateFlow,
        metaStateFlow
    ) { arr ->
        val analytics = arr[0] as HomeAnalyticsBundle
        val periodReport = arr[1] as PeriodAnalyticsReport
        val extra = arr[2] as ExtraCloudSnapshot
        val prefs = arr[3] as AppPreferences
        val filters = arr[4] as FilterBundle
        val meta = arr[5] as MetaBundle

        val core = analytics.core
        val today = analytics.today
        val activeStudents = analytics.activeStudents
        val isTodayHoliday = today in analytics.holidayByDate
        val todayMarked = analytics.todayOverview.isMarked
        val shouldShowBanner = activeStudents.isNotEmpty() && !todayMarked && !isTodayHoliday && (
            meta.forcedReminder || (prefs.reminder.enabled && meta.reminderTimeReached && !meta.reminderDismissed)
        )

        val query = filters.searchQuery.trim()
        val filteredStudents = activeStudents.filter { student ->
            val matchesClass = filters.attendanceClassFilter == null || student.className == filters.attendanceClassFilter
            val matchesSearch = query.isEmpty() ||
                student.name.contains(query, ignoreCase = true) ||
                student.rollNumber.contains(query, ignoreCase = true) ||
                student.className.contains(query, ignoreCase = true)
            matchesClass && matchesSearch
        }

        val selectedStatusMap = HashMap<String, AttendanceStatus>(filteredStudents.size)
        val selectedNoteMap = HashMap<String, String>(filteredStudents.size)
        val selectedSessionRecords = ArrayList<AttendanceRecord>(filteredStudents.size)
        core.attendance.forEach { rec ->
            if (rec.dateIso == filters.dateIso && AttendanceSession.fromCode(rec.session) == filters.attendanceSession) {
                selectedSessionRecords.add(rec)
                AttendanceStatus.fromCode(rec.status)?.let { selectedStatusMap[rec.studentId] = it }
                if (rec.note.isNotBlank()) {
                    selectedNoteMap[rec.studentId] = rec.note
                }
            }
        }

        val selectedSummary = HaajiriAnalytics.computeDayOverview(
            filteredStudents,
            selectedSessionRecords,
            filters.dateIso
        )

        HaajiriUiState(
            isLoadingCloud = !core.loaded,
            cloudError = core.error ?: meta.transientCloudError,
            classes = core.classes,
            availableClasses = analytics.availableClasses,
            students = activeStudents,
            archivedStudents = analytics.archivedStudents,
            allAttendance = core.attendance,
            holidays = core.holidays,
            holidayByDate = analytics.holidayByDate,
            fees = extra.fees,
            remarks = extra.remarks,
            notices = extra.notices,
            exams = extra.exams,
            lessons = extra.lessons,
            timetable = extra.timetable,
            diaryEntries = extra.diaryEntries,
            preferences = prefs,
            todayIso = today,
            selectedAttendanceDateIso = filters.dateIso,
            selectedAttendanceSession = filters.attendanceSession,
            attendanceSearchQuery = filters.searchQuery,
            attendanceClassFilter = filters.attendanceClassFilter,
            reportTimeframe = filters.timeframe,
            reportViewMode = filters.reportViewMode,
            reportPeriodOffset = filters.periodOffset,
            customReportStartIso = filters.customStartIso,
            customReportEndIso = filters.customEndIso,
            reportClassFilter = meta.reportClassFilter,
            showInAppReminderBanner = shouldShowBanner,
            isAlarmRinging = meta.isAlarmRinging,
            reminderDismissedForToday = meta.reminderDismissed,
            todayOverview = analytics.todayOverview,
            weeklyAttendanceRate = analytics.weeklyRate,
            topAttendees = analytics.topAttendees,
            frequentAbsentees = analytics.frequentAbsentees,
            needsAttentionAlerts = analytics.needsAttentionAlerts,
            weeklyAchievements = analytics.weeklyAchievements,
            monthlyAchievements = analytics.monthlyAchievements,
            filteredAttendanceStudents = filteredStudents,
            selectedDateStatusMap = selectedStatusMap,
            selectedDateNoteMap = selectedNoteMap,
            selectedDateFilteredSummary = selectedSummary,
            periodReport = periodReport
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HaajiriUiState()
        )

    init {
        // 1. Keep synchronous SharedPreferences alarm mirror updated for instant offline BroadcastReceiver reads
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                ReminderScheduler.syncAlarmMirror(
                    context = app,
                    enabled = prefs.reminder.enabled,
                    hour = prefs.reminder.hour,
                    minute = prefs.reminder.minute,
                    soundStyle = prefs.reminder.soundStyle,
                    vibrate = prefs.reminder.vibrate,
                    lastMarkedDateIso = prefs.lastMarkedDateIso,
                    lastHolidayDateIso = prefs.lastHolidayDateIso,
                    customAudioName = prefs.reminder.customAudioName
                )
            }
        }
        // 2. Only re-arm AlarmManager when (enabled, hour, minute) actually changes!
        viewModelScope.launch {
            repository.preferencesFlow
                .map { Triple(it.reminder.enabled, it.reminder.hour, it.reminder.minute) }
                .distinctUntilChanged()
                .collect { (enabled, hour, minute) ->
                    ReminderScheduler.scheduleDailyReminder(
                        context = app,
                        enabled = enabled,
                        hour = hour,
                        minute = minute
                    )
                }
        }
        // 3. Keep lightweight DataStore flags + Home Screen Widget synced whenever today's summary changes
        viewModelScope.launch {
            uiState
                .map { state ->
                    WidgetSyncKey(
                        loaded = !state.isLoadingCloud,
                        todayIso = state.todayIso,
                        overview = state.todayOverview,
                        holidayReason = state.todayHoliday?.reason,
                        instituteName = state.preferences.instituteProfile.instituteName,
                        language = state.preferences.language,
                        lastMarkedIso = state.preferences.lastMarkedDateIso,
                        lastHolidayIso = state.preferences.lastHolidayDateIso
                    )
                }
                .distinctUntilChanged()
                .collect { snap ->
                    if (snap.loaded) {
                        val markedIso = if (snap.overview.isMarked) snap.todayIso else ""
                        val holidayIso = if (snap.holidayReason != null) snap.todayIso else ""
                        if (markedIso != snap.lastMarkedIso || holidayIso != snap.lastHolidayIso) {
                            repository.setTodayReminderStatus(markedIso, holidayIso)
                        }
                        HaajiriWidgetProvider.syncSnapshotAndRefresh(
                            context = app,
                            dateIso = snap.todayIso,
                            instituteName = snap.instituteName,
                            present = snap.overview.present,
                            absent = snap.overview.absent,
                            lateAndLeave = snap.overview.late + snap.overview.leave,
                            totalStudents = snap.overview.totalStudents,
                            attendanceRate = snap.overview.attendanceRate,
                            holidayReason = snap.holidayReason,
                            language = snap.language
                        )
                    }
                }
        }
        // 4. Lightweight 5-second clock ticker for exact-minute in-app alarm backup
        viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                _clockTick.value = System.currentTimeMillis()
                val state = uiState.value
                val rem = state.preferences.reminder
                if (rem.enabled && state.todayHoliday == null) {
                    val nowCal = java.util.Calendar.getInstance()
                    val nowH = nowCal.get(java.util.Calendar.HOUR_OF_DAY)
                    val nowM = nowCal.get(java.util.Calendar.MINUTE)
                    if (nowH == rem.hour && nowM == rem.minute) {
                        val today = DateUtils.todayIso()
                        if (ReminderScheduler.markMinuteTriggeredIfFresh(app, today, rem.hour, rem.minute)) {
                            val started = ReminderScheduler.startAlarmService(
                                context = app,
                                style = rem.soundStyle,
                                vibrate = rem.vibrate,
                                alreadyMarkedToday = state.todayOverview.isMarked
                            )
                            if (!started) {
                                ReminderScheduler.showReminderNotification(app, state.todayOverview.isMarked)
                                ReminderAlarmPlayer.startRinging(
                                    context = app,
                                    style = rem.soundStyle,
                                    vibrate = rem.vibrate,
                                    durationMillis = 25_000L,
                                    showPopup = true,
                                    alreadyMarkedToday = state.todayOverview.isMarked
                                )
                            }
                            if (!state.todayOverview.isMarked) {
                                _reminderDismissed.value = false
                                _forcedReminderPreview.value = true
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Do not kill an active background ReminderAlarmService when Activity finishes; only stop local player if needed.
    }

    // --- Attendance Navigation & Marking ---

    fun selectAttendanceDate(dateIso: String) {
        if (_selectedDateIso.value != dateIso) dismissBulkUndo()
        _selectedDateIso.value = dateIso
    }

    fun shiftAttendanceDate(daysDelta: Int) {
        val next = DateUtils.addDays(_selectedDateIso.value, daysDelta)
        if (next <= DateUtils.todayIso()) {
            dismissBulkUndo()
            _selectedDateIso.value = next
        }
    }

    fun jumpToTodayAttendance() {
        val today = DateUtils.todayIso()
        if (_selectedDateIso.value != today) dismissBulkUndo()
        _selectedDateIso.value = today
        stopAlarmRing()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setAttendanceClassFilter(className: String?) {
        _attendanceClassFilter.value = className
    }

    fun setAttendanceSession(session: AttendanceSession) {
        if (_selectedAttendanceSession.value != session) {
            dismissBulkUndo()
            _selectedAttendanceSession.value = session
        }
    }

    fun markStudentPresentFromQr(student: Student) {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        if (dateIso in state.holidayByDate) {
            emitMessage("Remove the holiday first to mark attendance on this day.")
            return
        }
        val alreadyPresent = state.selectedDateStatusMap[student.id] == AttendanceStatus.PRESENT
        if (!alreadyPresent) {
            markStudentAttendance(student.id, AttendanceStatus.PRESENT)
        }
    }

    fun markStudentAttendance(studentId: String, status: AttendanceStatus) {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        val session = state.selectedAttendanceSession
        if (dateIso in state.holidayByDate) {
            emitMessage("Remove the holiday first to mark attendance on this day.")
            return
        }
        val alreadyExists = studentId in state.selectedDateStatusMap
        val previousStatus = state.selectedDateStatusMap[studentId]
        val targetStudent = state.students.firstOrNull { it.id == studentId }
        viewModelScope.launch {
            val result = repository.setAttendanceStatus(studentId, dateIso, status, alreadyExists, session)
            result.onSuccess {
                if (status == AttendanceStatus.PRESENT && previousStatus != AttendanceStatus.PRESENT && targetStudent != null) {
                    val milestone = HaajiriAnalytics.evaluateStreakMilestone(
                        student = targetStudent,
                        allRecords = state.allAttendance,
                        dateIso = dateIso,
                        holidayDates = state.holidayByDate.keys
                    )
                    if (milestone != null) {
                        val key = "${targetStudent.id}_${dateIso}_${milestone.currentStreak}"
                        if (celebratedStreakKeys.add(key)) {
                            _activeCelebration.value = milestone
                        }
                    }
                }
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save attendance."))
            }
            if (dateIso == DateUtils.todayIso()) {
                _forcedReminderPreview.value = false
                stopAlarmRing()
            }
        }
    }

    fun updateAttendanceNote(studentId: String, note: String) {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        val session = state.selectedAttendanceSession
        if (dateIso in state.holidayByDate) {
            emitMessage("Remove the holiday first to add notes for this date.")
            return
        }
        val currentStatus = state.selectedDateStatusMap[studentId] ?: AttendanceStatus.ABSENT
        val alreadyExists = studentId in state.selectedDateStatusMap
        viewModelScope.launch {
            repository.updateAttendanceNote(studentId, dateIso, currentStatus, note, alreadyExists, session)
                .onSuccess {
                    emitMessage(if (note.isBlank()) "Note cleared" else "Attendance note saved")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not save note."))
                }
        }
    }

    private fun stageBulkUndo(snapshot: BulkAttendanceUndoSnapshot) {
        _bulkUndoSnapshot.value = snapshot
        bulkUndoDismissJob?.cancel()
        bulkUndoDismissJob = viewModelScope.launch {
            delay(12_000L)
            if (_bulkUndoSnapshot.value == snapshot) {
                _bulkUndoSnapshot.value = null
            }
        }
    }

    fun dismissBulkUndo() {
        bulkUndoDismissJob?.cancel()
        _bulkUndoSnapshot.value = null
    }

    fun undoLastBulkAttendance() {
        val snapshot = _bulkUndoSnapshot.value ?: return
        dismissBulkUndo()
        val currentExistingStudentIds = uiState.value.allAttendance
            .filter {
                it.dateIso == snapshot.dateIso &&
                    AttendanceSession.fromCode(it.session) == snapshot.session
            }
            .map { it.studentId }
            .toHashSet()
        viewModelScope.launch {
            repository.restoreAttendanceSnapshot(
                dateIso = snapshot.dateIso,
                previousRecordsByStudent = snapshot.previousByStudent,
                currentlyExistingStudentIds = currentExistingStudentIds,
                session = snapshot.session
            ).onSuccess {
                emitMessage("Previous attendance restored")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not undo bulk action."))
            }
        }
    }

    fun markAllVisiblePresent() {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        val session = state.selectedAttendanceSession
        if (dateIso in state.holidayByDate) {
            emitMessage("Remove the holiday first to mark attendance on this day.")
            return
        }
        val visibleIds = state.filteredAttendanceStudents.map { it.id }
        if (visibleIds.isEmpty()) return
        val previousMap = LinkedHashMap<String, Pair<AttendanceStatus, String>?>(visibleIds.size)
        visibleIds.forEach { sid ->
            val st = state.selectedDateStatusMap[sid]
            val note = state.selectedDateNoteMap[sid].orEmpty()
            previousMap[sid] = st?.let { it to note }
        }
        val existingRecordIds = state.allAttendance
            .filter { it.dateIso == dateIso && AttendanceSession.fromCode(it.session) == session }
            .map { it.id.ifBlank { session.recordId(it.dateIso, it.studentId) } }
            .toHashSet()
        viewModelScope.launch {
            repository.markAllStudents(visibleIds, dateIso, AttendanceStatus.PRESENT, existingRecordIds, session)
                .onSuccess {
                    if (dateIso == DateUtils.todayIso()) {
                        _forcedReminderPreview.value = false
                        stopAlarmRing()
                    }
                    val sessionTag = if (session == AttendanceSession.MORNING) "" else " (${session.shortLabel})"
                    stageBulkUndo(
                        BulkAttendanceUndoSnapshot(
                            dateIso = dateIso,
                            session = session,
                            label = "Marked ${visibleIds.size} ${if (visibleIds.size == 1) "student" else "students"} Present$sessionTag",
                            previousByStudent = previousMap
                        )
                    )
                    emitMessage("Marked ${visibleIds.size} students present$sessionTag for ${DateUtils.formatMediumDate(dateIso)}")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Failed to mark all present."))
                }
        }
    }

    fun resetVisibleAttendance() {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        val session = state.selectedAttendanceSession
        val visibleIds = state.filteredAttendanceStudents.map { it.id }.toHashSet()
        if (visibleIds.isEmpty()) return
        val isFiltered = _attendanceClassFilter.value != null || _searchQuery.value.isNotBlank()
        val matchingRecords = state.allAttendance
            .filter {
                it.dateIso == dateIso &&
                    AttendanceSession.fromCode(it.session) == session &&
                    (!isFiltered || it.studentId in visibleIds)
            }
        val recordIds = matchingRecords.map { it.id.ifBlank { session.recordId(it.dateIso, it.studentId) } }
        if (recordIds.isEmpty()) {
            emitMessage("No attendance entries to reset for this session.")
            return
        }
        val previousMap = LinkedHashMap<String, Pair<AttendanceStatus, String>?>(matchingRecords.size)
        matchingRecords.forEach { rec ->
            AttendanceStatus.fromCode(rec.status)?.let { st ->
                previousMap[rec.studentId] = st to rec.note
            }
        }
        viewModelScope.launch {
            repository.resetAttendanceRecords(recordIds)
                .onSuccess {
                    stageBulkUndo(
                        BulkAttendanceUndoSnapshot(
                            dateIso = dateIso,
                            session = session,
                            label = "Reset ${recordIds.size} attendance ${if (recordIds.size == 1) "entry" else "entries"}",
                            previousByStudent = previousMap
                        )
                    )
                    emitMessage("Attendance reset for ${DateUtils.formatMediumDate(dateIso)}")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Failed to reset attendance."))
                }
        }
    }

    fun confirmAttendanceSaved() {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        if (state.selectedDateHoliday != null) {
            emitMessage("Holiday saved for ${DateUtils.formatMediumDate(dateIso)}!")
            return
        }
        val summary = state.selectedDateFilteredSummary
        if (summary.markedCount == 0) {
            emitMessage("Tap P, A, L, or LV for at least one student to record attendance.")
        } else {
            emitMessage("Attendance synced to cloud for ${DateUtils.formatMediumDate(dateIso)}!")
        }
    }

    // --- Manual Holidays ---

    fun markHolidayForSelectedDate(reason: String) {
        val state = uiState.value
        val dateIso = state.selectedAttendanceDateIso
        val alreadyHoliday = dateIso in state.holidayByDate
        val attendanceIdsOnDate = state.allAttendance
            .filter { it.dateIso == dateIso }
            .map { it.id.ifBlank { "${it.dateIso}_${it.studentId}" } }
        viewModelScope.launch {
            repository.markHoliday(dateIso, reason, alreadyHoliday, attendanceIdsOnDate)
                .onSuccess {
                    if (dateIso == DateUtils.todayIso()) {
                        _forcedReminderPreview.value = false
                        stopAlarmRing()
                    }
                    emitMessage("Holiday marked for ${DateUtils.formatMediumDate(dateIso)}")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not mark holiday."))
                }
        }
    }

    fun removeHolidayForSelectedDate() {
        val dateIso = _selectedDateIso.value
        viewModelScope.launch {
            repository.removeHoliday(dateIso)
                .onSuccess {
                    emitMessage("Holiday removed — ${DateUtils.formatMediumDate(dateIso)} is now a class day")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not remove holiday."))
                }
        }
    }

    // --- Students & Classes ---

    fun saveStudent(
        id: String = "",
        name: String,
        rollNumber: String,
        className: String,
        parentContact: String,
        avatarColorIndex: Int,
        photoThumb: String = ""
    ) {
        if (name.isBlank()) return
        val existingClasses = uiState.value.classes.map { it.name }.toSet()
        viewModelScope.launch {
            repository.upsertStudent(
                id = id,
                name = name,
                rollNumber = rollNumber,
                className = className,
                parentContact = parentContact,
                avatarColorIndex = avatarColorIndex,
                photoThumb = photoThumb,
                existingClassNames = existingClasses
            ).onSuccess {
                emitMessage(if (id.isBlank()) "Added $name to cloud" else "Updated $name")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save student."))
            }
        }
    }

    fun deleteStudent(student: Student) {
        val relatedRecordIds = uiState.value.allAttendance
            .filter { it.studentId == student.id }
            .map { it.id.ifBlank { "${it.dateIso}_${it.studentId}" } }
        viewModelScope.launch {
            repository.deleteStudent(student.id, relatedRecordIds)
                .onSuccess {
                    if (_studentDetailId.value == student.id) {
                        _studentDetailId.value = null
                    }
                    emitMessage("Removed ${student.name}")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not remove student."))
                }
        }
    }

    fun deleteStudentsBatch(studentIds: Set<String>) {
        if (studentIds.isEmpty()) return
        val relatedRecordIds = uiState.value.allAttendance
            .filter { it.studentId in studentIds }
            .map { it.id.ifBlank { "${it.dateIso}_${it.studentId}" } }
        viewModelScope.launch {
            repository.deleteStudentsBatch(studentIds, relatedRecordIds)
                .onSuccess {
                    if (_studentDetailId.value in studentIds) {
                        _studentDetailId.value = null
                    }
                    val count = studentIds.size
                    val label = if (count == 1) "student" else "students"
                    emitMessage("Deleted $count $label successfully")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not delete selected students."))
                }
        }
    }

    fun showAchievementCelebration(achievement: StudentAchievement) {
        _activeCelebration.value = achievement
    }

    fun dismissAchievementCelebration() {
        _activeCelebration.value = null
    }

    fun addClassBatch(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        val existing = uiState.value.classes.map { it.name }.toSet()
        viewModelScope.launch {
            repository.addClassBatch(cleaned, existing)
                .onSuccess { emitMessage("Class \"$cleaned\" added") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not add class.")) }
        }
    }

    fun deleteClassBatch(className: String) {
        val target = uiState.value.classes.firstOrNull { it.name == className }
        viewModelScope.launch {
            if (target != null) {
                repository.deleteClassBatch(target)
                    .onFailure { err ->
                        emitMessage(friendlyFirestoreMessage(err, "Could not delete class."))
                        return@launch
                    }
            }
            if (_attendanceClassFilter.value == className) _attendanceClassFilter.value = null
            if (_reportClassFilter.value == className) _reportClassFilter.value = null
            emitMessage("Class \"$className\" removed")
        }
    }

    // --- Reports (Cards / Register Sheet, Weekly/Monthly/Yearly/Custom, PDF & CSV) ---

    fun setReportTimeframe(timeframe: ReportTimeframe) {
        _reportTimeframe.value = timeframe
        _reportPeriodOffset.value = 0
    }

    fun setReportViewMode(mode: ReportViewMode) {
        _reportViewMode.value = mode
    }

    fun shiftReportPeriod(delta: Int) {
        val next = _reportPeriodOffset.value + delta
        if (next <= 0) {
            _reportPeriodOffset.value = next
        }
    }

    fun setCustomStartDate(startIso: String) {
        _customReportStartIso.value = startIso
        if (startIso > _customReportEndIso.value) {
            _customReportEndIso.value = startIso
        }
    }

    fun setCustomEndDate(endIso: String) {
        _customReportEndIso.value = endIso
        if (endIso < _customReportStartIso.value) {
            _customReportStartIso.value = endIso
        }
    }

    fun setCustomRangePreset(daysBack: Int) {
        val today = DateUtils.todayIso()
        _customReportStartIso.value = DateUtils.addDays(today, -(daysBack - 1).coerceAtLeast(0))
        _customReportEndIso.value = today
    }

    fun setReportClassFilter(className: String?) {
        _reportClassFilter.value = className
    }

    fun openStudentDetail(studentId: String) {
        _studentDetailId.value = studentId
    }

    fun closeStudentDetail() {
        _studentDetailId.value = null
    }

    fun buildReportCsv(spec: ReportExportSpec): String {
        val report = computeReportForSpec(spec)
        return repository.buildReportCsv(report.periodLabel, report.holidayCount, report.toCsvRows())
    }

    fun writeReportPdf(outputStream: OutputStream, spec: ReportExportSpec) {
        val report = computeReportForSpec(spec)
        PdfReportGenerator.writeReportPdf(
            outputStream = outputStream,
            report = report,
            classFilter = spec.classFilter,
            format = spec.pdfFormat
        )
    }

    fun computeReportForSpec(spec: ReportExportSpec): PeriodAnalyticsReport {
        val state = uiState.value
        return HaajiriAnalytics.computePeriodReport(
            timeframe = spec.timeframe,
            periodOffset = spec.periodOffset,
            students = state.students,
            allRecords = state.allAttendance,
            holidays = state.holidays,
            classFilter = spec.classFilter,
            customStartIso = spec.customStartIso,
            customEndIso = spec.customEndIso
        )
    }

    // --- Reminders & Power Alarm ---

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setReminderEnabled(enabled)
            val prefs = uiState.value.preferences
            val rem = prefs.reminder
            ReminderScheduler.syncAlarmMirror(
                context = app,
                enabled = enabled,
                hour = rem.hour,
                minute = rem.minute,
                soundStyle = rem.soundStyle,
                vibrate = rem.vibrate,
                lastMarkedDateIso = prefs.lastMarkedDateIso,
                lastHolidayDateIso = prefs.lastHolidayDateIso,
                customAudioName = rem.customAudioName
            )
            ReminderScheduler.clearLastTriggeredMinute(app)
            ReminderScheduler.scheduleDailyReminder(
                context = app,
                enabled = enabled,
                hour = rem.hour,
                minute = rem.minute
            )
            if (enabled) {
                _reminderDismissed.value = false
                val timeLabel = DateUtils.formatTime12Hour(rem.hour, rem.minute)
                if (!ReminderScheduler.canScheduleExactAlarms(app)) {
                    emitMessage("Alarm set for $timeLabel. Tap 'Enable Lock-Screen Exact Alarm' so it rings even when locked.")
                } else {
                    emitMessage("Offline & lock-screen alarm set for $timeLabel")
                }
            } else {
                _forcedReminderPreview.value = false
                stopAlarmRing()
                emitMessage("Daily reminder paused")
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setReminderTime(hour, minute)
            repository.setReminderEnabled(true)
            val prefs = uiState.value.preferences
            val rem = prefs.reminder
            ReminderScheduler.syncAlarmMirror(
                context = app,
                enabled = true,
                hour = hour,
                minute = minute,
                soundStyle = rem.soundStyle,
                vibrate = rem.vibrate,
                lastMarkedDateIso = prefs.lastMarkedDateIso,
                lastHolidayDateIso = prefs.lastHolidayDateIso,
                customAudioName = rem.customAudioName
            )
            ReminderScheduler.clearLastTriggeredMinute(app)
            ReminderScheduler.scheduleDailyReminder(
                context = app,
                enabled = true,
                hour = hour,
                minute = minute
            )
            _reminderDismissed.value = false
            _clockTick.value = System.currentTimeMillis()
            val label = DateUtils.formatTime12Hour(hour, minute)
            if (!ReminderScheduler.canScheduleExactAlarms(app)) {
                emitMessage("Alarm set for $label. Tap 'Enable Lock-Screen Exact Alarm' so it rings when locked.")
            } else {
                emitMessage("Daily alarm active for $label (works offline & locked)")
            }
        }
    }

    fun setReminderSoundStyle(style: AlarmSoundStyle) {
        viewModelScope.launch {
            repository.setReminderSoundStyle(style)
            val vibrate = uiState.value.preferences.reminder.vibrate
            ReminderAlarmPlayer.startRinging(
                context = app,
                style = style,
                vibrate = vibrate,
                durationMillis = 5_000L,
                showPopup = false,
                isPreview = true
            )
            emitMessage("Alarm tone set to ${style.label}")
        }
    }

    fun setCustomAlarmAudio(uri: Uri) {
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
                ReminderAlarmPlayer.saveCustomAudioFromUri(app, uri)
            }
            result.onSuccess { displayName ->
                repository.setReminderCustomAudioName(displayName)
                repository.setReminderSoundStyle(AlarmSoundStyle.CUSTOM_AUDIO)
                val vibrate = uiState.value.preferences.reminder.vibrate
                ReminderAlarmPlayer.startRinging(
                    context = app,
                    style = AlarmSoundStyle.CUSTOM_AUDIO,
                    vibrate = vibrate,
                    durationMillis = 6_000L,
                    showPopup = false,
                    isPreview = true
                )
                emitMessage("Custom audio set: $displayName")
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not load selected audio file.")
            }
        }
    }

    fun setReminderVibrate(vibrate: Boolean) {
        viewModelScope.launch {
            repository.setReminderVibrate(vibrate)
        }
    }

    fun stopAlarmRing() {
        ReminderScheduler.stopAlarmService(app)
        ReminderAlarmPlayer.stopRinging(app)
        ReminderScheduler.cancelReminderNotification(app)
    }

    fun snoozeActiveAlarm(minutes: Int = 5) {
        stopAlarmRing()
        ReminderScheduler.scheduleSnoozeReminder(app, minutes)
        emitMessage("Alarm snoozed for $minutes minutes")
    }

    fun dismissReminderBanner() {
        _reminderDismissed.value = true
        _forcedReminderPreview.value = false
        stopAlarmRing()
    }

    fun triggerTestReminder() {
        if (ReminderAlarmPlayer.isRinging.value) {
            stopAlarmRing()
            emitMessage("Alarm stopped")
            return
        }
        val state = uiState.value
        val rem = state.preferences.reminder
        val alreadyMarked = state.todayOverview.isMarked
        val startedService = ReminderScheduler.startAlarmService(
            context = app,
            style = rem.soundStyle,
            vibrate = rem.vibrate,
            alreadyMarkedToday = alreadyMarked
        )
        if (!startedService) {
            ReminderScheduler.showReminderNotification(app, alreadyMarked)
            ReminderAlarmPlayer.startRinging(
                context = app,
                style = rem.soundStyle,
                vibrate = rem.vibrate,
                durationMillis = 15_000L,
                showPopup = true,
                alreadyMarkedToday = alreadyMarked,
                isPreview = true
            )
        }
        val todayMarkedOrHoliday = alreadyMarked || state.todayHoliday != null
        if (!todayMarkedOrHoliday) {
            _reminderDismissed.value = false
            _forcedReminderPreview.value = true
        }
        val msg = if (!todayMarkedOrHoliday) {
            "${rem.soundStyle.label} alarm ringing! Tap Stop or Mark Now."
        } else {
            "Testing ${rem.soundStyle.label} alarm popup! Tap Stop to silence."
        }
        emitMessage(msg)
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAppLockEnabled(enabled)
            emitMessage(if (enabled) "App Lock enabled" else "App Lock disabled")
        }
    }

    // --- Backup, Restore, Sample Data & Clear All ---

    suspend fun generateBackupJson(): String {
        val s = uiState.value
        return repository.exportBackupJson(s.classes, s.students, s.allAttendance, s.holidays)
    }

    fun notifyBackupExported() {
        emitMessage("Backup exported successfully!")
    }

    fun inspectBackupJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val result = repository.parseBackupJson(rawJson)
            result.onSuccess { preview ->
                _pendingRestorePreview.value = preview
            }.onFailure { err ->
                emitMessage(err.message ?: "Invalid backup JSON file.")
            }
        }
    }

    fun dismissRestorePreview() {
        _pendingRestorePreview.value = null
    }

    fun confirmRestore(mode: RestoreMode) {
        val preview = _pendingRestorePreview.value ?: return
        if (_isRestoringBackup.value) return
        _pendingRestorePreview.value = null
        _isRestoringBackup.value = true
        val state = uiState.value
        val currentAttIds = state.allAttendance.map { it.id.ifBlank { "${it.dateIso}_${it.studentId}" } }.toSet()
        val currentHolidayDates = state.holidayByDate.keys
        viewModelScope.launch {
            try {
                repository.restoreFromBackup(
                    payload = preview.payload,
                    mode = mode,
                    currentClasses = state.classes,
                    currentStudents = state.students,
                    currentAttendanceIds = currentAttIds,
                    currentHolidayDates = currentHolidayDates
                ).onSuccess {
                    val actionWord = if (mode == RestoreMode.REPLACE) "Restored" else "Merged"
                    emitMessage("$actionWord ${preview.studentCount} students & ${preview.recordCount} records to cloud!")
                }.onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Restore failed."))
                }
            } finally {
                _isRestoringBackup.value = false
            }
        }
    }

    fun clearAllData() {
        if (_isClearingData.value) return
        _isClearingData.value = true
        viewModelScope.launch {
            try {
                repository.clearAllCloudData()
                    .onSuccess {
                        _studentDetailId.value = null
                        _attendanceClassFilter.value = null
                        _reportClassFilter.value = null
                        emitMessage("All cloud data cleared successfully.")
                    }
                    .onFailure { err ->
                        emitMessage(friendlyFirestoreMessage(err, "Could not clear data."))
                    }
            } finally {
                _isClearingData.value = false
            }
        }
    }

    // --- Monthly Fees, Student Remarks, Class Notices & School/Maktab Profile ---

    fun updateInstituteProfile(profile: InstituteProfile) {
        viewModelScope.launch {
            repository.updateInstituteProfile(profile)
            emitMessage("School / Maktab profile saved!")
        }
    }

    fun saveSignatureThumb(signatureBase64: String) {
        viewModelScope.launch {
            repository.setSignatureThumb(signatureBase64)
            emitMessage(if (signatureBase64.isBlank()) "Saved signature removed." else "Ustad digital signature saved!")
        }
    }

    fun saveClassTeachers(map: Map<String, String>) {
        viewModelScope.launch {
            repository.setClassTeachers(map)
            emitMessage("Class-wise Ustad names saved!")
        }
    }

    fun saveBulkAwardRecords(items: List<AwardRecord>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.saveBulkAwardRecords(items)
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not save certificates history.")) }
        }
    }

    fun deleteAwardRecord(awardId: String) {
        viewModelScope.launch {
            repository.deleteAwardRecord(awardId)
                .onSuccess { emitMessage("Award record removed.") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not remove award record.")) }
        }
    }

    fun addLeaveRequest(
        studentId: String,
        startDateIso: String,
        endDateIso: String,
        reason: String,
        autoSyncAttendance: Boolean,
        dateRangeList: List<String>
    ) {
        viewModelScope.launch {
            val existingIds = uiState.value.allAttendance
                .filter { AttendanceSession.fromCode(it.session) == AttendanceSession.MORNING }
                .map { "${it.dateIso}_${it.studentId}" }
                .toSet()
            repository.upsertLeaveRequest(
                studentId = studentId,
                startDateIso = startDateIso,
                endDateIso = endDateIso,
                reason = reason,
                status = LeaveRequestStatus.APPROVED,
                autoSyncAttendance = autoSyncAttendance,
                existingAttendanceIds = existingIds,
                dateRangeList = dateRangeList
            ).onSuccess {
                emitMessage(
                    if (autoSyncAttendance) "Approved leave saved & empty days marked Leave!"
                    else "Approved leave request saved!"
                )
            }.onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not save leave request.")) }
        }
    }

    fun updateLeaveRequestStatus(leaveId: String, status: LeaveRequestStatus) {
        viewModelScope.launch {
            repository.updateLeaveRequestStatus(leaveId, status)
                .onSuccess { emitMessage("Leave status updated to ${status.labelEn}.") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update leave status.")) }
        }
    }

    fun deleteLeaveRequest(leaveId: String) {
        viewModelScope.launch {
            repository.deleteLeaveRequest(leaveId)
                .onSuccess { emitMessage("Leave record removed.") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not delete leave record.")) }
        }
    }

    fun updateDefaultMonthlyFee(amount: Int) {
        viewModelScope.launch {
            repository.setDefaultMonthlyFee(amount)
            emitMessage("Default monthly fee set to Rs. ${amount.coerceIn(0, 1_000_000)}")
        }
    }

    fun saveFeeRecord(
        studentId: String,
        monthKey: String,
        amount: Int,
        paidAmount: Int,
        status: FeeStatus,
        note: String
    ) {
        val docId = "${monthKey}_${studentId}"
        val alreadyExists = uiState.value.fees.any {
            it.id == docId || (it.studentId == studentId && it.monthKey == monthKey)
        }
        val paidAtIso = if (status == FeeStatus.PAID || paidAmount > 0) DateUtils.todayIso() else ""
        viewModelScope.launch {
            repository.upsertFeeRecord(
                studentId = studentId,
                monthKey = monthKey,
                amount = amount,
                paidAmount = paidAmount,
                status = status,
                note = note,
                paidAtIso = paidAtIso,
                alreadyExists = alreadyExists
            ).onSuccess {
                emitMessage("Fee status updated (${status.label})")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not update fee record."))
            }
        }
    }

    fun addStudentRemark(
        studentId: String,
        category: RemarkCategory,
        title: String,
        scoreText: String,
        comment: String
    ) {
        viewModelScope.launch {
            repository.addStudentRemark(
                studentId = studentId,
                dateIso = DateUtils.todayIso(),
                category = category,
                title = title,
                scoreText = scoreText,
                comment = comment
            ).onSuccess {
                emitMessage("${category.label} added to student profile")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save remark."))
            }
        }
    }

    fun deleteStudentRemark(remarkId: String) {
        viewModelScope.launch {
            repository.deleteStudentRemark(remarkId)
                .onSuccess { emitMessage("Remark removed") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not delete remark.")) }
        }
    }

    fun addClassNotice(
        category: NoticeCategory,
        className: String,
        title: String,
        message: String
    ) {
        viewModelScope.launch {
            repository.addClassNotice(
                dateIso = DateUtils.todayIso(),
                category = category,
                className = className,
                title = title,
                message = message
            ).onSuccess {
                emitMessage("${category.label} saved — ready to share on WhatsApp!")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save notice."))
            }
        }
    }

    fun deleteClassNotice(noticeId: String) {
        viewModelScope.launch {
            repository.deleteClassNotice(noticeId)
                .onSuccess { emitMessage("Notice deleted") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not delete notice.")) }
        }
    }

    // --- Language, Class Exams, Sabaq / Lesson Tracker, Promotion, Archive & Bulk CSV Import ---

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
            val msg = if (language == AppLanguage.URDU) "زبان اردو میں تبدیل ہو گئی" else "Language switched to English"
            emitMessage(msg)
        }
    }

    fun saveExam(
        id: String = "",
        title: String,
        subject: String,
        className: String,
        dateIso: String,
        maxMarks: Int,
        passMarks: Int,
        scores: Map<String, Int>
    ) {
        viewModelScope.launch {
            repository.upsertExam(
                id = id,
                title = title,
                subject = subject,
                className = className,
                dateIso = dateIso,
                maxMarks = maxMarks,
                passMarks = passMarks,
                scores = scores
            ).onSuccess {
                emitMessage(if (id.isBlank()) "Exam \"$title\" saved to cloud!" else "Exam marks updated!")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save exam."))
            }
        }
    }

    fun deleteExam(examId: String) {
        viewModelScope.launch {
            repository.deleteExam(examId)
                .onSuccess { emitMessage("Exam deleted") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not delete exam.")) }
        }
    }

    fun addLessonProgress(
        studentId: String,
        subject: String,
        currentLesson: String,
        status: LessonStatus,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addLessonProgress(
                studentId = studentId,
                dateIso = DateUtils.todayIso(),
                subject = subject,
                currentLesson = currentLesson,
                status = status,
                notes = notes
            ).onSuccess {
                emitMessage("Sabaq / Lesson progress saved!")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save lesson progress."))
            }
        }
    }

    fun updateLessonStatus(lessonId: String, status: LessonStatus) {
        viewModelScope.launch {
            repository.updateLessonProgressStatus(lessonId, status)
                .onSuccess { emitMessage("Sabaq status updated (${status.label})") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not update Sabaq status.")) }
        }
    }

    fun deleteLessonProgress(lessonId: String) {
        viewModelScope.launch {
            repository.deleteLessonProgress(lessonId)
                .onSuccess { emitMessage("Sabaq entry removed") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not remove Sabaq entry.")) }
        }
    }

    fun promoteStudentsToClass(studentIds: Set<String>, targetClassName: String) {
        if (studentIds.isEmpty() || targetClassName.isBlank()) return
        val existing = uiState.value.classes.map { it.name }.toSet()
        viewModelScope.launch {
            repository.promoteStudentsToClass(studentIds, targetClassName.trim(), existing)
                .onSuccess {
                    val c = studentIds.size
                    emitMessage("Promoted $c ${if (c == 1) "student" else "students"} to ${targetClassName.trim()}!")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not promote students."))
                }
        }
    }

    fun setStudentsArchived(studentIds: Set<String>, archived: Boolean) {
        if (studentIds.isEmpty()) return
        viewModelScope.launch {
            repository.setStudentsArchived(studentIds, archived)
                .onSuccess {
                    val c = studentIds.size
                    val action = if (archived) "Archived" else "Restored"
                    emitMessage("$action $c ${if (c == 1) "student" else "students"}!")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "Could not update student archive status."))
                }
        }
    }

    fun importStudentsFromCsv(rows: List<CsvStudentImportRow>) {
        if (rows.isEmpty()) return
        val existing = uiState.value.classes.map { it.name }.toSet()
        viewModelScope.launch {
            repository.importStudentsBatch(rows, existing)
                .onSuccess { count ->
                    emitMessage("Imported $count ${if (count == 1) "student" else "students"} into cloud!")
                }
                .onFailure { err ->
                    emitMessage(friendlyFirestoreMessage(err, "CSV import failed."))
                }
        }
    }

    // --- Class Timetable & Ustad Daily Diary ---

    fun saveTimetableEntry(
        id: String = "",
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        sortMinutes: Int,
        className: String,
        subject: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.upsertTimetableEntry(
                id = id,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                sortMinutes = sortMinutes,
                className = className,
                subject = subject,
                note = note
            ).onSuccess {
                emitMessage(if (id.isBlank()) "Timetable period added!" else "Timetable updated!")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save timetable period."))
            }
        }
    }

    fun deleteTimetableEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteTimetableEntry(entryId)
                .onSuccess { emitMessage("Timetable period removed") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not delete timetable entry.")) }
        }
    }

    fun saveDiaryEntry(
        id: String = "",
        dateIso: String,
        className: String,
        subject: String,
        taughtToday: String,
        planTomorrow: String,
        homework: String
    ) {
        viewModelScope.launch {
            repository.upsertDiaryEntry(
                id = id,
                dateIso = dateIso,
                className = className,
                subject = subject,
                taughtToday = taughtToday,
                planTomorrow = planTomorrow,
                homework = homework
            ).onSuccess {
                emitMessage(if (id.isBlank()) "Daily diary entry saved!" else "Daily diary updated!")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not save diary entry."))
            }
        }
    }

    fun deleteDiaryEntry(diaryId: String) {
        viewModelScope.launch {
            repository.deleteDiaryEntry(diaryId)
                .onSuccess { emitMessage("Diary entry removed") }
                .onFailure { err -> emitMessage(friendlyFirestoreMessage(err, "Could not delete diary entry.")) }
        }
    }

    fun emitMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    private data class CloudSlice<T>(
        val items: List<T>,
        val loaded: Boolean,
        val error: String?
    )

    private data class ExtraCloudSnapshot(
        val fees: List<FeeRecord>,
        val remarks: List<StudentRemark>,
        val notices: List<ClassNotice>,
        val exams: List<ExamRecord>,
        val lessons: List<LessonProgress>,
        val timetable: List<TimetableEntry>,
        val diaryEntries: List<DiaryEntry>
    )

    private data class CloudSnapshot(
        val loaded: Boolean,
        val error: String?,
        val classes: List<ClassBatch>,
        val students: List<Student>,
        val attendance: List<AttendanceRecord>,
        val holidays: List<Holiday>
    )

    private data class HomeAnalyticsBundle(
        val core: CloudSnapshot,
        val today: String,
        val holidayByDate: Map<String, Holiday>,
        val activeStudents: List<Student>,
        val archivedStudents: List<Student>,
        val availableClasses: List<String>,
        val todayOverview: DayOverviewSummary,
        val weeklyRate: Int,
        val topAttendees: List<StudentPeriodReport>,
        val frequentAbsentees: List<StudentPeriodReport>,
        val needsAttentionAlerts: List<StudentAttentionAlert>,
        val weeklyAchievements: List<StudentAchievement>,
        val monthlyAchievements: List<StudentAchievement>
    )

    private data class ReportFilterKey(
        val timeframe: ReportTimeframe,
        val periodOffset: Int,
        val customStartIso: String,
        val customEndIso: String,
        val classFilter: String?
    )

    private data class WidgetSyncKey(
        val loaded: Boolean,
        val todayIso: String,
        val overview: DayOverviewSummary,
        val holidayReason: String?,
        val instituteName: String,
        val language: AppLanguage,
        val lastMarkedIso: String,
        val lastHolidayIso: String
    )

    private data class FilterBundle(
        val dateIso: String,
        val attendanceSession: AttendanceSession,
        val searchQuery: String,
        val attendanceClassFilter: String?,
        val timeframe: ReportTimeframe,
        val periodOffset: Int,
        val customStartIso: String,
        val customEndIso: String,
        val reportViewMode: ReportViewMode
    )

    private data class MetaBundle(
        val reportClassFilter: String?,
        val reminderDismissed: Boolean,
        val forcedReminder: Boolean,
        val todayIso: String,
        val reminderTimeReached: Boolean,
        val isAlarmRinging: Boolean,
        val transientCloudError: String?
    )
}
