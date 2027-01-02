package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.AlarmSoundStyle
import com.example.data.model.AppLanguage
import com.example.data.model.ReportViewMode
import com.example.data.remote.Student
import com.example.reminder.ReminderAlarmPlayer
import com.example.ui.components.AchievementCelebrationDialog
import com.example.ui.components.AppLockOverlay
import com.example.ui.components.AutoAwardsSheet
import com.example.ui.components.CelebrationSlideItem
import com.example.ui.components.CelebrationVideoShowModal
import com.example.ui.components.CertificateStudioSheet
import com.example.ui.components.toShowItem
import com.example.ui.components.ClassPromotionArchiveSheet
import com.example.ui.components.ClassTeachersSheet
import com.example.ui.components.CsvImportSheet
import com.example.ui.components.ExamResultsSheet
import com.example.ui.components.FeesTrackerSheet
import com.example.ui.components.IdCardStudioSheet
import com.example.ui.components.InAppAlarmPopupDialog
import com.example.ui.components.LeaveRequestsSheet
import com.example.ui.components.NoticeBroadcastSheet
import com.example.ui.components.QaidaTabContent
import com.example.ui.components.QrAttendanceScannerModal
import com.example.ui.components.QuickSwipeAttendanceModal
import com.example.ui.components.RestoreBackupConfirmDialog
import com.example.ui.components.SabaqTrackerSheet
import com.example.ui.components.SignaturePadSheet
import com.example.ui.components.StarBoardSheet
import com.example.ui.components.StudentDetailModal
import com.example.ui.components.StudentFormModal
import com.example.ui.components.TeacherDiarySheet
import com.example.ui.components.TimetableSheet
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.navTabLabel
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.HaajiriAppTheme
import com.example.util.AppLockManager
import com.example.util.DateUtils
import com.example.util.ParentShareHelper
import com.example.util.PdfReportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_HOME = "home"
const val ROUTE_ATTENDANCE = "attendance"
const val ROUTE_QAIDA = "qaida"
const val ROUTE_REPORTS = "reports"
const val ROUTE_SETTINGS = "settings"

private data class HaajiriNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    HaajiriNavTab(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    HaajiriNavTab(
        route = ROUTE_ATTENDANCE,
        labelRes = R.string.nav_attendance,
        selectedIcon = Icons.Rounded.FactCheck,
        unselectedIcon = Icons.Outlined.FactCheck,
        testTag = "nav_tab_attendance"
    ),
    HaajiriNavTab(
        route = ROUTE_QAIDA,
        labelRes = R.string.nav_qaida,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_tab_qaida"
    ),
    HaajiriNavTab(
        route = ROUTE_REPORTS,
        labelRes = R.string.nav_reports,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_tab_reports"
    ),
    HaajiriNavTab(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

@Composable
fun HaajiriApp(
    currentUserId: String,
    sessionKey: String = currentUserId,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit,
    openAttendanceTrigger: Int = 0
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: HaajiriViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer { HaajiriViewModel(app = application, userId = currentUserId) }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailStudentId by viewModel.studentDetailId.collectAsStateWithLifecycle()
    val restorePreview by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()
    val isRestoringBackup by viewModel.isRestoringBackup.collectAsStateWithLifecycle()
    val isClearingData by viewModel.isClearingData.collectAsStateWithLifecycle()
    val activeCelebration by viewModel.activeCelebration.collectAsStateWithLifecycle()
    val bulkUndoSnapshot by viewModel.bulkUndoSnapshot.collectAsStateWithLifecycle()
    val activeAlarmPopup by ReminderAlarmPlayer.activeAlarmPopup.collectAsStateWithLifecycle()
    val awardHistory by viewModel.awardHistory.collectAsStateWithLifecycle()
    val leaveRequests by viewModel.leaveRequests.collectAsStateWithLifecycle()
    val autoAwardsBundle by androidx.compose.runtime.produceState(
        initialValue = AutoAwardsBundle(),
        uiState.students,
        uiState.allAttendance,
        uiState.holidays,
        uiState.lessons,
        awardHistory,
        uiState.todayIso
    ) {
        value = withContext(Dispatchers.Default) {
            AwardsAnalytics.computeBundle(
                students = uiState.students,
                records = uiState.allAttendance,
                holidays = uiState.holidays,
                lessons = uiState.lessons,
                awards = awardHistory,
                referenceDateIso = uiState.todayIso
            )
        }
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val lifecycleOwner = LocalLifecycleOwner.current

    var showAddStudentModal by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingExportSpec by remember { mutableStateOf<ReportExportSpec?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showIdCardStudio by remember { mutableStateOf(false) }
    var showSwipeMode by remember { mutableStateOf(false) }
    var showFeesTracker by remember { mutableStateOf(false) }
    var showNoticeBroadcast by remember { mutableStateOf(false) }
    var showCertificateStudio by remember { mutableStateOf(false) }
    var certificatePreselectedStudent by remember { mutableStateOf<Student?>(null) }
    var certificatePreselectedAward by remember { mutableStateOf<String?>(null) }
    var showExamResults by remember { mutableStateOf(false) }
    var showSabaqTracker by remember { mutableStateOf(false) }
    var showCsvImport by remember { mutableStateOf(false) }
    var showPromotionArchive by remember { mutableStateOf(false) }
    var showTimetableSheet by remember { mutableStateOf(false) }
    var showDiarySheet by remember { mutableStateOf(false) }
    var showAutoAwardsSheet by remember { mutableStateOf(false) }
    var showStarBoardSheet by remember { mutableStateOf(false) }
    var showLeaveRequestsSheet by remember { mutableStateOf(false) }
    var showSignaturePadSheet by remember { mutableStateOf(false) }
    var showClassTeachersSheet by remember { mutableStateOf(false) }
    var activeVideoShowItems by remember { mutableStateOf<List<CelebrationSlideItem>?>(null) }
    var pendingWelcomeCardStudent by remember { mutableStateOf<Student?>(null) }
    val exportWelcomeCardLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val stu = pendingWelcomeCardStudent ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.example.util.WelcomeCardPdfGenerator.writeWelcomeCardPdf(
                            outputStream = out,
                            student = stu,
                            profile = uiState.preferences.instituteProfile,
                            joinDateIso = uiState.todayIso
                        )
                    } ?: error("Cannot open output stream")
                }.isSuccess
            }
            viewModel.emitMessage(if (ok) "Welcome Card PDF saved for ${stu.name}!" else "Could not save Welcome Card PDF.")
        }
    }

    // App Lock state: lock on initial launch when enabled, or after >= 15s in background
    // (short trips to Camera, File Picker, or WhatsApp Share never annoyingly re-lock).
    var isAppLocked by remember { mutableStateOf(false) }
    var hasInitializedAppLock by remember { mutableStateOf(false) }
    var userToggledAppLockInSession by remember { mutableStateOf(false) }
    var lastStoppedAtMs by remember { mutableLongStateOf(0L) }
    val appLockEnabled = uiState.preferences.appLockEnabled

    LaunchedEffect(appLockEnabled) {
        if (appLockEnabled && !hasInitializedAppLock && !userToggledAppLockInSession) {
            hasInitializedAppLock = true
            if (AppLockManager.isDeviceLockAvailable(context)) {
                isAppLocked = true
            }
        }
    }

    DisposableEffect(lifecycleOwner, appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastStoppedAtMs = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    val awayMs = if (lastStoppedAtMs > 0L) System.currentTimeMillis() - lastStoppedAtMs else 0L
                    lastStoppedAtMs = 0L
                    if (appLockEnabled && awayMs >= 15_000L && AppLockManager.isDeviceLockAvailable(context)) {
                        isAppLocked = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(openAttendanceTrigger) {
        if (openAttendanceTrigger > 0) {
            viewModel.jumpToTodayAttendance()
            navigateToTab(ROUTE_ATTENDANCE)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
        if (!granted) {
            viewModel.emitMessage("In-app reminders enabled (system notifications blocked by device settings).")
        }
    }

    fun ensureNotificationPermissionThen(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingNotificationAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.generateBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
            }.onSuccess {
                viewModel.notifyBackupExported()
            }.onFailure { err ->
                viewModel.emitMessage("Export failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read selected file.")
                    decodeTextWithBom(bytes)
                }
            }.onSuccess { rawJson ->
                viewModel.inspectBackupJson(rawJson)
            }.onFailure { err ->
                viewModel.emitMessage("Could not read backup file: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val spec = pendingExportSpec ?: ReportExportSpec(
            timeframe = uiState.reportTimeframe,
            periodOffset = uiState.reportPeriodOffset,
            customStartIso = uiState.customReportStartIso,
            customEndIso = uiState.customReportEndIso,
            classFilter = uiState.reportClassFilter
        )
        pendingExportSpec = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val csv = viewModel.buildReportCsv(spec)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to create CSV file.")
                }
            }.onSuccess {
                viewModel.emitMessage("${spec.timeframe.label} CSV report saved!")
            }.onFailure { err ->
                viewModel.emitMessage("CSV export failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val spec = pendingExportSpec ?: ReportExportSpec(
            timeframe = uiState.reportTimeframe,
            periodOffset = uiState.reportPeriodOffset,
            customStartIso = uiState.customReportStartIso,
            customEndIso = uiState.customReportEndIso,
            classFilter = uiState.reportClassFilter,
            pdfFormat = if (uiState.reportViewMode == ReportViewMode.REGISTER_SHEET) {
                PdfReportFormat.REGISTER_SHEET
            } else {
                PdfReportFormat.NORMAL
            }
        )
        pendingExportSpec = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        viewModel.writeReportPdf(out, spec)
                    } ?: error("Unable to create PDF file.")
                }
            }.onSuccess {
                viewModel.emitMessage("${spec.timeframe.label} ${spec.pdfFormat.label} PDF saved!")
            }.onFailure { err ->
                viewModel.emitMessage("PDF export failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val pickCustomAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomAlarmAudio(uri)
        }
    }

    val appLanguage = uiState.preferences.language
    val layoutDirection = if (appLanguage == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr

    HaajiriAppTheme(themeMode = uiState.preferences.themeMode) {
        CompositionLocalProvider(
            LocalAppLanguage provides appLanguage,
            LocalLayoutDirection provides layoutDirection
        ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = navTabLabel(tab.route, appLanguage)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    alwaysShowLabel = true,
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = navTabLabel(tab.route, appLanguage)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    alwaysShowLabel = true,
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            enterTransition = { fadeIn(animationSpec = tween(90)) },
                            exitTransition = { fadeOut(animationSpec = tween(75)) },
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 680.dp)
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    uiState = uiState,
                                    onTakeTodayAttendance = {
                                        viewModel.jumpToTodayAttendance()
                                        navigateToTab(ROUTE_ATTENDANCE)
                                    },
                                    onOpenReports = { navigateToTab(ROUTE_REPORTS) },
                                    onOpenAddStudent = {
                                        editingStudent = null
                                        showAddStudentModal = true
                                    },
                                    onToggleReminder = { enabled ->
                                        if (enabled) {
                                            ensureNotificationPermissionThen {
                                                viewModel.setReminderEnabled(true)
                                            }
                                        } else {
                                            viewModel.setReminderEnabled(false)
                                        }
                                    },
                                    onUpdateReminderTime = { h, m -> viewModel.setReminderTime(h, m) },
                                    onSelectAlarmTone = { tone -> viewModel.setReminderSoundStyle(tone) },
                                    onToggleAlarmVibrate = { vib -> viewModel.setReminderVibrate(vib) },
                                    onDismissReminderBanner = { viewModel.dismissReminderBanner() },
                                    onTestReminder = {
                                        ensureNotificationPermissionThen {
                                            viewModel.triggerTestReminder()
                                        }
                                    },
                                    onStopAlarmRing = { viewModel.stopAlarmRing() },
                                    onOpenStudentDetail = { id -> viewModel.openStudentDetail(id) },
                                    onCelebrateAchievement = { ach -> viewModel.showAchievementCelebration(ach) },
                                    onNotifyAttentionParent = { alert ->
                                        ParentShareHelper.shareAttentionAlertToParent(
                                            context = context,
                                            alert = alert,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    onOpenQrScanner = {
                                        viewModel.jumpToTodayAttendance()
                                        showQrScanner = true
                                    },
                                    onOpenIdCardStudio = { showIdCardStudio = true },
                                    onOpenFeesTracker = { showFeesTracker = true },
                                    onOpenNoticeBroadcast = { showNoticeBroadcast = true },
                                    onOpenCertificateStudio = {
                                        certificatePreselectedStudent = null
                                        certificatePreselectedAward = null
                                        showCertificateStudio = true
                                    },
                                    onOpenExamResults = { showExamResults = true },
                                    onOpenSabaqTracker = { showSabaqTracker = true },
                                    onOpenAutoAwards = { showAutoAwardsSheet = true },
                                    onOpenStarBoard = { showStarBoardSheet = true },
                                    onOpenLeaveRegister = { showLeaveRequestsSheet = true },
                                    onOpenQaidaKids = { navigateToTab(ROUTE_QAIDA) },
                                    onOpenTimetable = { showTimetableSheet = true },
                                    onOpenTeacherDiary = { showDiarySheet = true },
                                    onPickCustomAlarmAudio = {
                                        pickCustomAudioLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onToggleLanguage = {
                                        val nextLang = if (appLanguage == AppLanguage.URDU) {
                                            AppLanguage.ENGLISH
                                        } else {
                                            AppLanguage.URDU
                                        }
                                        viewModel.setLanguage(nextLang)
                                    },
                                    onCongratulateParent = { ach ->
                                        ParentShareHelper.shareAppreciationToParent(
                                            context = context,
                                            achievement = ach,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    onPlayStarShow = { list ->
                                        if (list.isNotEmpty()) {
                                            activeVideoShowItems = list.map { it.toShowItem() }
                                        }
                                    },
                                    onPlayMissYouShow = { alerts ->
                                        if (alerts.isNotEmpty()) {
                                            activeVideoShowItems = alerts.map { it.toShowItem() }
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_ATTENDANCE) {
                                AttendanceScreen(
                                    uiState = uiState,
                                    bulkUndoSnapshot = bulkUndoSnapshot,
                                    onShiftDate = { delta -> viewModel.shiftAttendanceDate(delta) },
                                    onSelectDate = { iso -> viewModel.selectAttendanceDate(iso) },
                                    onSearchChange = { q -> viewModel.updateSearchQuery(q) },
                                    onSelectClassFilter = { cls -> viewModel.setAttendanceClassFilter(cls) },
                                    onMarkStatus = { studentId, status ->
                                        viewModel.markStudentAttendance(studentId, status)
                                    },
                                    onSaveAttendanceNote = { studentId, note ->
                                        viewModel.updateAttendanceNote(studentId, note)
                                    },
                                    onMarkAllPresent = { viewModel.markAllVisiblePresent() },
                                    onUndoBulkAttendance = { viewModel.undoLastBulkAttendance() },
                                    onDismissBulkUndo = { viewModel.dismissBulkUndo() },
                                    onResetDate = { viewModel.resetVisibleAttendance() },
                                    onMarkHoliday = { reason -> viewModel.markHolidayForSelectedDate(reason) },
                                    onRemoveHoliday = { viewModel.removeHolidayForSelectedDate() },
                                    onConfirmSave = { viewModel.confirmAttendanceSaved() },
                                    onOpenAddStudent = {
                                        editingStudent = null
                                        showAddStudentModal = true
                                    },
                                    onOpenEditStudent = { student ->
                                        editingStudent = student
                                        showAddStudentModal = true
                                    },
                                    onDeleteSelectedStudents = { ids -> viewModel.deleteStudentsBatch(ids) },
                                    onShareStudentStatus = { student, status, note ->
                                        ParentShareHelper.shareStudentStatusToParent(
                                            context = context,
                                            student = student,
                                            dateIso = uiState.selectedAttendanceDateIso,
                                            status = status,
                                            note = note,
                                            session = uiState.selectedAttendanceSession,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    onShareDailyAbsentList = { absentPairs ->
                                        ParentShareHelper.shareDailyAbsentList(
                                            context = context,
                                            dateIso = uiState.selectedAttendanceDateIso,
                                            absentItems = absentPairs,
                                            classFilter = uiState.attendanceClassFilter,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    onSelectSession = { session -> viewModel.setAttendanceSession(session) },
                                    onOpenQrScanner = { showQrScanner = true },
                                    onOpenSwipeMode = { showSwipeMode = true },
                                    onDirectWhatsAppStudent = { student, status, note ->
                                        ParentShareHelper.openDirectWhatsAppForStudent(
                                            context = context,
                                            student = student,
                                            dateIso = uiState.selectedAttendanceDateIso,
                                            status = status,
                                            note = note,
                                            session = uiState.selectedAttendanceSession,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    onOpenLeaveRegister = { showLeaveRequestsSheet = true },
                                    approvedLeaveCount = leaveRequests.count {
                                        it.status == "APPROVED" && uiState.selectedAttendanceDateIso in it.startDateIso..it.endDateIso
                                    }
                                )
                            }

                            composable(ROUTE_QAIDA) {
                                QaidaTabContent(
                                    instituteProfile = uiState.preferences.instituteProfile,
                                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                                    onClose = null
                                )
                            }

                            composable(ROUTE_REPORTS) {
                                ReportsScreen(
                                    uiState = uiState,
                                    onSelectTimeframe = { tf -> viewModel.setReportTimeframe(tf) },
                                    onSelectViewMode = { mode -> viewModel.setReportViewMode(mode) },
                                    onShiftPeriod = { delta -> viewModel.shiftReportPeriod(delta) },
                                    onSelectCustomStart = { iso -> viewModel.setCustomStartDate(iso) },
                                    onSelectCustomEnd = { iso -> viewModel.setCustomEndDate(iso) },
                                    onApplyCustomPreset = { days -> viewModel.setCustomRangePreset(days) },
                                    onSelectClassFilter = { cls -> viewModel.setReportClassFilter(cls) },
                                    onOpenStudentDetail = { id -> viewModel.openStudentDetail(id) },
                                    onShareStudentReportCard = { student ->
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                ParentShareHelper.shareStudentReportCardPdf(
                                                    context = context,
                                                    student = student,
                                                    allAttendance = uiState.allAttendance,
                                                    holidayByDate = uiState.holidayByDate,
                                                    monthOffset = 0,
                                                    remarks = uiState.remarks.filter { it.studentId == student.id },
                                                    instituteProfile = uiState.preferences.instituteProfile,
                                                    language = appLanguage
                                                )
                                            }
                                            result.onFailure { err ->
                                                viewModel.emitMessage("Could not share report card: ${err.message ?: "Error"}")
                                            }
                                        }
                                    },
                                    onCelebrateAchievement = { ach -> viewModel.showAchievementCelebration(ach) },
                                    onNotifyAttentionParent = { alert ->
                                        ParentShareHelper.shareAttentionAlertToParent(
                                            context = context,
                                            alert = alert,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    onExportPdf = { spec ->
                                        pendingExportSpec = spec
                                        exportPdfLauncher.launch("haajiri-${spec.suggestedFileSlug()}.pdf")
                                    },
                                    onExportCsv = { spec ->
                                        pendingExportSpec = spec
                                        exportCsvLauncher.launch("haajiri-${spec.suggestedFileSlug()}.csv")
                                    },
                                    onCongratulateParent = { ach ->
                                        ParentShareHelper.shareAppreciationToParent(
                                            context = context,
                                            achievement = ach,
                                            instituteProfile = uiState.preferences.instituteProfile,
                                            language = appLanguage
                                        )
                                    },
                                    autoAwardsBundle = autoAwardsBundle,
                                    onOpenAutoAwards = { showAutoAwardsSheet = true },
                                    onOpenStarBoard = { showStarBoardSheet = true },
                                    onOpenLeaveRegister = { showLeaveRequestsSheet = true },
                                    onPlayStarShow = { list ->
                                        if (list.isNotEmpty()) {
                                            activeVideoShowItems = list.map { it.toShowItem() }
                                        }
                                    },
                                    onPlayMissYouShow = { alerts ->
                                        if (alerts.isNotEmpty()) {
                                            activeVideoShowItems = alerts.map { it.toShowItem() }
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    isRestoringBackup = isRestoringBackup,
                                    isClearingData = isClearingData,
                                    onSignOut = onSignOut,
                                    onExportBackup = {
                                        exportBackupLauncher.launch("haajiri-backup-${DateUtils.todayIso()}.json")
                                    },
                                    onRestoreBackup = {
                                        restoreBackupLauncher.launch(arrayOf("*/*"))
                                    },
                                    onClearAllData = { viewModel.clearAllData() },
                                    onAddClass = { cls -> viewModel.addClassBatch(cls) },
                                    onDeleteClass = { cls -> viewModel.deleteClassBatch(cls) },
                                    onToggleReminder = { enabled ->
                                        if (enabled) {
                                            ensureNotificationPermissionThen {
                                                viewModel.setReminderEnabled(true)
                                            }
                                        } else {
                                            viewModel.setReminderEnabled(false)
                                        }
                                    },
                                    onUpdateReminderTime = { h, m -> viewModel.setReminderTime(h, m) },
                                    onSelectAlarmTone = { tone -> viewModel.setReminderSoundStyle(tone) },
                                    onToggleAlarmVibrate = { vib -> viewModel.setReminderVibrate(vib) },
                                    onTestReminder = {
                                        ensureNotificationPermissionThen {
                                            viewModel.triggerTestReminder()
                                        }
                                    },
                                    onSelectThemeMode = { mode -> viewModel.setThemeMode(mode) },
                                    onToggleAppLock = { enabled ->
                                        userToggledAppLockInSession = true
                                        hasInitializedAppLock = true
                                        viewModel.setAppLockEnabled(enabled)
                                    },
                                    onLockAppNow = {
                                        if (AppLockManager.isDeviceLockAvailable(context)) {
                                            isAppLocked = true
                                        }
                                    },
                                    onOpenIdCardStudio = { showIdCardStudio = true },
                                    onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                                    onOpenCsvImport = { showCsvImport = true },
                                    onOpenPromotionArchive = { showPromotionArchive = true },
                                    onOpenSignaturePad = { showSignaturePadSheet = true },
                                    onOpenClassTeachers = { showClassTeachersSheet = true },
                                    onPickCustomAlarmAudio = {
                                        pickCustomAudioLauncher.launch(arrayOf("audio/*"))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Global Add / Edit Student Modal (Camera + Gallery Photo Picker)
            if (showAddStudentModal) {
                StudentFormModal(
                    initialStudent = editingStudent,
                    availableClasses = uiState.availableClasses,
                    onDismiss = {
                        showAddStudentModal = false
                        editingStudent = null
                    },
                    onSave = { id, name, rollNo, className, contact, colorIdx, photoThumb ->
                        viewModel.saveStudent(
                            id = id,
                            name = name,
                            rollNumber = rollNo,
                            className = className,
                            parentContact = contact,
                            avatarColorIndex = colorIdx,
                            photoThumb = photoThumb
                        )
                    },
                    onDelete = { student -> viewModel.deleteStudent(student) }
                )
            }

            // Global Student Detail Modal (Monthly Heatmap + Remarks/Test Marks + Report Card PDF + QR ID Card)
            val detailStudent = remember(detailStudentId, uiState.students) {
                uiState.students.firstOrNull { it.id == detailStudentId }
            }
            if (detailStudent != null) {
                val studentRemarks = remember(detailStudent.id, uiState.remarks) {
                    uiState.remarks.filter { it.studentId == detailStudent.id }
                }
                val studentLessons = remember(detailStudent.id, uiState.lessons) {
                    uiState.lessons.filter { it.studentId == detailStudent.id }
                }
                StudentDetailModal(
                    student = detailStudent,
                    allAttendance = uiState.allAttendance,
                    holidayByDate = uiState.holidayByDate,
                    onDismiss = { viewModel.closeStudentDetail() },
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                    onCelebrateAchievement = { ach -> viewModel.showAchievementCelebration(ach) },
                    studentRemarks = studentRemarks,
                    studentLessons = studentLessons,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onAddRemark = { cat, title, score, comment ->
                        viewModel.addStudentRemark(detailStudent.id, cat, title, score, comment)
                    },
                    onDeleteRemark = { remarkId -> viewModel.deleteStudentRemark(remarkId) },
                    onCongratulateParent = { ach ->
                        ParentShareHelper.shareAppreciationToParent(
                            context = context,
                            achievement = ach,
                            instituteProfile = uiState.preferences.instituteProfile,
                            language = appLanguage
                        )
                    },
                    onOpenCertificate = { stu ->
                        viewModel.closeStudentDetail()
                        certificatePreselectedStudent = stu
                        certificatePreselectedAward = null
                        showCertificateStudio = true
                    },
                    onOpenSabaqTracker = {
                        viewModel.closeStudentDetail()
                        showSabaqTracker = true
                    },
                    studentAwards = remember(detailStudent.id, awardHistory) {
                        awardHistory.filter { it.studentId == detailStudent.id }
                    },
                    studentStarCount = remember(detailStudent.id, autoAwardsBundle.starWallets) {
                        autoAwardsBundle.starWallets.firstOrNull { it.student.id == detailStudent.id }?.totalStars ?: 0
                    },
                    onExportWelcomeCard = { stu ->
                        pendingWelcomeCardStudent = stu
                        exportWelcomeCardLauncher.launch("Welcome_${stu.name.replace(" ", "_")}.pdf")
                    }
                )
            }

            // Printable Student QR ID Card Studio + School / Maktab Profile Editor
            if (showIdCardStudio) {
                IdCardStudioSheet(
                    students = uiState.students,
                    availableClasses = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveInstituteProfile = { profile -> viewModel.updateInstituteProfile(profile) },
                    onOpenQrScanner = {
                        showIdCardStudio = false
                        viewModel.jumpToTodayAttendance()
                        showQrScanner = true
                    },
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { showIdCardStudio = false }
                )
            }

            // Monthly Fees / Tuition Tracker Sheet
            if (showFeesTracker) {
                FeesTrackerSheet(
                    students = uiState.students,
                    availableClasses = uiState.availableClasses,
                    allFees = uiState.fees,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveFeeRecord = { studentId, monthKey, amount, paidAmount, status, note ->
                        viewModel.saveFeeRecord(studentId, monthKey, amount, paidAmount, status, note)
                    },
                    onUpdateDefaultMonthlyFee = { amount -> viewModel.updateDefaultMonthlyFee(amount) },
                    onDismiss = { showFeesTracker = false }
                )
            }

            // Homework & Daily Notice Broadcast Sheet
            if (showNoticeBroadcast) {
                NoticeBroadcastSheet(
                    students = uiState.students,
                    availableClasses = uiState.availableClasses,
                    notices = uiState.notices,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveNotice = { cat, cls, title, msg ->
                        viewModel.addClassNotice(cat, cls, title, msg)
                    },
                    onDeleteNotice = { noticeId -> viewModel.deleteClassNotice(noticeId) },
                    onDismiss = { showNoticeBroadcast = false }
                )
            }

            // Full-Screen Quick Swipe Roll Call Mode
            if (showSwipeMode) {
                QuickSwipeAttendanceModal(
                    students = uiState.filteredAttendanceStudents.ifEmpty { uiState.students },
                    selectedDateIso = uiState.selectedAttendanceDateIso,
                    selectedSession = uiState.selectedAttendanceSession,
                    statusMap = uiState.selectedDateStatusMap,
                    onMarkStatus = { studentId, status -> viewModel.markStudentAttendance(studentId, status) },
                    onDismiss = { showSwipeMode = false }
                )
            }

            // Full-Screen Live Camera QR Attendance Scanner
            if (showQrScanner) {
                QrAttendanceScannerModal(
                    students = uiState.students,
                    selectedDateIso = uiState.selectedAttendanceDateIso,
                    selectedSession = uiState.selectedAttendanceSession,
                    statusMap = uiState.selectedDateStatusMap,
                    onMarkStudentPresent = { student -> viewModel.markStudentPresentFromQr(student) },
                    onDismiss = { showQrScanner = false }
                )
            }

            // Global Restore Backup Confirmation Preview Dialog (decoupled from Firestore combine)
            val preview = restorePreview
            if (preview != null) {
                RestoreBackupConfirmDialog(
                    preview = preview,
                    onDismiss = { viewModel.dismissRestorePreview() },
                    onRestore = { mode -> viewModel.confirmRestore(mode) }
                )
            }

            // Global Achievement Celebration Popup Dialog
            val celebration = activeCelebration
            if (celebration != null) {
                AchievementCelebrationDialog(
                    achievement = celebration,
                    onDismiss = { viewModel.dismissAchievementCelebration() },
                    onCongratulateParent = { ach ->
                        ParentShareHelper.shareAppreciationToParent(
                            context = context,
                            achievement = ach,
                            instituteProfile = uiState.preferences.instituteProfile,
                            language = appLanguage
                        )
                    },
                    onGenerateCertificate = { ach ->
                        viewModel.dismissAchievementCelebration()
                        certificatePreselectedStudent = ach.student
                        certificatePreselectedAward = ach.tier.badgeLabel
                        showCertificateStudio = true
                    },
                    onPlayVideoShow = { ach ->
                        activeVideoShowItems = listOf(ach.toShowItem())
                    }
                )
            }

            // Full-Screen Cartoon Animated Star Celebration & Miss-You Video Show
            val showItems = activeVideoShowItems
            if (!showItems.isNullOrEmpty()) {
                CelebrationVideoShowModal(
                    items = showItems,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { activeVideoShowItems = null }
                )
            }

            // Certificate of Appreciation Studio (PDF + WhatsApp Share)
            if (showCertificateStudio) {
                CertificateStudioSheet(
                    students = uiState.students,
                    instituteProfile = uiState.preferences.instituteProfile,
                    initialStudent = certificatePreselectedStudent,
                    initialAwardTitle = certificatePreselectedAward,
                    onSaveBulkAwards = { list -> viewModel.saveBulkAwardRecords(list) },
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { showCertificateStudio = false }
                )
            }

            // Auto Awards, Hall of Fame & Bulk Printable Certificates Sheet
            if (showAutoAwardsSheet) {
                AutoAwardsSheet(
                    bundle = autoAwardsBundle,
                    students = uiState.students,
                    awardHistory = awardHistory,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveBulkAwards = { list -> viewModel.saveBulkAwardRecords(list) },
                    onDeleteAward = { id -> viewModel.deleteAwardRecord(id) },
                    onOpenSignaturePad = { showSignaturePadSheet = true },
                    onShowMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { showAutoAwardsSheet = false }
                )
            }

            // Jannat Garden & Rewards Hub (Upgraded Live Class Star Board)
            if (showStarBoardSheet) {
                StarBoardSheet(
                    wallets = autoAwardsBundle.starWallets,
                    classes = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onShowMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { showStarBoardSheet = false },
                    attendanceRecords = uiState.allAttendance,
                    holidays = uiState.holidays,
                    todayIso = uiState.todayIso
                )
            }

            // Parent Leave Request / Approved Chhutti Register
            if (showLeaveRequestsSheet) {
                LeaveRequestsSheet(
                    students = uiState.students,
                    leaveRequests = leaveRequests,
                    onAddLeaveRequest = { sid, sIso, eIso, rsn, sync, range ->
                        viewModel.addLeaveRequest(sid, sIso, eIso, rsn, sync, range)
                    },
                    onUpdateStatus = { lid, st -> viewModel.updateLeaveRequestStatus(lid, st) },
                    onDeleteLeave = { lid -> viewModel.deleteLeaveRequest(lid) },
                    onDismiss = { showLeaveRequestsSheet = false }
                )
            }

            // Ustad Digital Signature Pad
            if (showSignaturePadSheet) {
                SignaturePadSheet(
                    currentSignatureThumb = uiState.preferences.instituteProfile.signatureThumb,
                    onSaveSignature = { b64 -> viewModel.saveSignatureThumb(b64) },
                    onClearSavedSignature = { viewModel.saveSignatureThumb("") },
                    onDismiss = { showSignaturePadSheet = false }
                )
            }

            // Multi-Ustad / Class-Wise Teachers Assignment Sheet
            if (showClassTeachersSheet) {
                ClassTeachersSheet(
                    classes = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSave = { map -> viewModel.saveClassTeachers(map) },
                    onDismiss = { showClassTeachersSheet = false }
                )
            }

            // Class Exam & Auto-Rank Result Sheet (PDF + Parent WhatsApp)
            if (showExamResults) {
                ExamResultsSheet(
                    exams = uiState.exams,
                    students = uiState.students,
                    availableClasses = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveExam = { id, title, subject, className, dateIso, maxMarks, passMarks, scores ->
                        viewModel.saveExam(id, title, subject, className, dateIso, maxMarks, passMarks, scores)
                    },
                    onDeleteExam = { examId -> viewModel.deleteExam(examId) },
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { showExamResults = false }
                )
            }

            // Sabaq / Lesson & Syllabus Progress Tracker
            if (showSabaqTracker) {
                SabaqTrackerSheet(
                    students = uiState.students,
                    lessons = uiState.lessons,
                    availableClasses = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onAddLesson = { studentId, subject, currentLesson, status, notes ->
                        viewModel.addLessonProgress(studentId, subject, currentLesson, status, notes)
                    },
                    onUpdateLessonStatus = { lessonId, status ->
                        viewModel.updateLessonStatus(lessonId, status)
                    },
                    onDeleteLesson = { lessonId -> viewModel.deleteLessonProgress(lessonId) },
                    onDismiss = { showSabaqTracker = false }
                )
            }

            // Bulk CSV / Excel Student Import Sheet
            if (showCsvImport) {
                CsvImportSheet(
                    defaultClassName = uiState.availableClasses.firstOrNull() ?: "General",
                    onImportStudents = { rows -> viewModel.importStudentsFromCsv(rows) },
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) },
                    onDismiss = { showCsvImport = false }
                )
            }

            // Class Promotion & Student Archive Sheet
            if (showPromotionArchive) {
                ClassPromotionArchiveSheet(
                    activeStudents = uiState.students,
                    archivedStudents = uiState.archivedStudents,
                    availableClasses = uiState.availableClasses,
                    onPromoteStudents = { ids, targetClass ->
                        viewModel.promoteStudentsToClass(ids, targetClass)
                    },
                    onSetArchived = { ids, archived ->
                        viewModel.setStudentsArchived(ids, archived)
                    },
                    onDismiss = { showPromotionArchive = false }
                )
            }

            // Class Timetable / Weekly Schedule Sheet
            if (showTimetableSheet) {
                TimetableSheet(
                    entries = uiState.timetable,
                    availableClasses = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveEntry = { id, dow, start, end, sortMin, cls, subj, note ->
                        viewModel.saveTimetableEntry(
                            id = id,
                            dayOfWeek = dow,
                            startTime = start,
                            endTime = end,
                            sortMinutes = sortMin,
                            className = cls,
                            subject = subj,
                            note = note
                        )
                    },
                    onDeleteEntry = { entryId -> viewModel.deleteTimetableEntry(entryId) },
                    onDismiss = { showTimetableSheet = false }
                )
            }

            // Ustad Daily Diary / Lesson Plan Sheet
            if (showDiarySheet) {
                TeacherDiarySheet(
                    entries = uiState.diaryEntries,
                    availableClasses = uiState.availableClasses,
                    instituteProfile = uiState.preferences.instituteProfile,
                    onSaveDiary = { id, dateIso, cls, subj, taught, plan, hw ->
                        viewModel.saveDiaryEntry(
                            id = id,
                            dateIso = dateIso,
                            className = cls,
                            subject = subj,
                            taughtToday = taught,
                            planTomorrow = plan,
                            homework = hw
                        )
                    },
                    onDeleteDiary = { diaryId -> viewModel.deleteDiaryEntry(diaryId) },
                    onDismiss = { showDiarySheet = false }
                )
            }

            // Global Foreground Alarm Popup Dialog (always appears immediately when alarm rings/tests!)
            val alarmPopup = activeAlarmPopup
            if (alarmPopup != null && !isAppLocked) {
                val activeSoundLabel = if (alarmPopup.style == AlarmSoundStyle.CUSTOM_AUDIO && uiState.preferences.reminder.customAudioName.isNotBlank()) {
                    uiState.preferences.reminder.customAudioName
                } else {
                    alarmPopup.style.localizedLabel(appLanguage)
                }
                InAppAlarmPopupDialog(
                    event = alarmPopup,
                    soundLabel = activeSoundLabel,
                    onMarkNow = {
                        viewModel.stopAlarmRing()
                        viewModel.jumpToTodayAttendance()
                        navigateToTab(ROUTE_ATTENDANCE)
                    },
                    onSnooze5Min = {
                        viewModel.snoozeActiveAlarm(5)
                    },
                    onStop = {
                        viewModel.stopAlarmRing()
                    }
                )
            }

            // Full-Screen App Lock Gate (Fingerprint / Face / Device PIN)
            if (isAppLocked) {
                AppLockOverlay(
                    onUnlocked = {
                        isAppLocked = false
                        lastStoppedAtMs = 0L
                    }
                )
            }
        }
        }
    }
}

private fun decodeTextWithBom(bytes: ByteArray): String {
    if (bytes.size >= 3 &&
        bytes[0] == 0xEF.toByte() &&
        bytes[1] == 0xBB.toByte() &&
        bytes[2] == 0xBF.toByte()
    ) {
        return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
        return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
        return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
    }
    return String(bytes, Charsets.UTF_8)
}
