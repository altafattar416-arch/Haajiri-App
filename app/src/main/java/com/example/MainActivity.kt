package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.AuthScreen
import com.example.auth.signOutGoogle
import com.example.data.repository.PreferencesRepository
import com.example.reminder.ReminderAlarmPlayer
import com.example.reminder.ReminderScheduler
import com.example.ui.HaajiriApp
import com.example.ui.theme.HaajiriAppTheme
import com.example.util.PhotoUtils
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private fun isFirebaseReady(context: Context): Boolean {
    val appCtx = context.applicationContext
    return runCatching {
        FirebaseApp.getApps(appCtx).isNotEmpty() || FirebaseApp.initializeApp(appCtx) != null
    }.getOrDefault(false)
}

class MainActivity : ComponentActivity() {

    private var openAttendanceTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching { ReminderScheduler.ensureChannel(this) }
        runCatching { handleNotificationIntent(intent) }

        setContent {
            HaajiriAuthRoot(openAttendanceTrigger = openAttendanceTrigger)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { handleNotificationIntent(intent) }
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_ATTENDANCE, false) == true) {
            ReminderScheduler.stopAlarmService(this)
            ReminderAlarmPlayer.stopRinging(this)
            ReminderScheduler.cancelReminderNotification(this)
            openAttendanceTrigger += 1
        }
    }
}

@Composable
private fun HaajiriAuthRoot(openAttendanceTrigger: Int) {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseReady(context) }

    if (!firebaseReady) {
        HaajiriAppTheme {
            FirebaseConfigMissingScreen()
        }
        return
    }

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }

    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }
    var isSigningOut by remember { mutableStateOf(false) }
    var justSignedOut by remember { mutableStateOf(false) }
    var authSessionNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val nextUser = auth.currentUser
            if (nextUser?.uid != currentUser?.uid) {
                authSessionNonce += 1
            }
            currentUser = nextUser
        }
        runCatching { Firebase.auth.addAuthStateListener(listener) }
        onDispose {
            runCatching { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val signedInUser = currentUser
    when {
        isSigningOut -> {
            HaajiriAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Syncing & signing out safely...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        signedInUser == null -> {
            HaajiriAppTheme {
                AuthScreen(
                    skipAutoSignIn = justSignedOut,
                    onAuthSuccess = {
                        justSignedOut = false
                        authSessionNonce += 1
                        currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                    }
                )
            }
        }
        else -> {
            val uid = signedInUser.uid
            val sessionKey = "${uid}_$authSessionNonce"
            key(sessionKey) {
                HaajiriApp(
                    currentUserId = uid,
                    sessionKey = sessionKey,
                    userDisplayName = signedInUser.displayName.orEmpty(),
                    userEmail = signedInUser.email.orEmpty(),
                    onSignOut = {
                        if (isSigningOut) return@HaajiriApp
                        isSigningOut = true
                        justSignedOut = true
                        PhotoUtils.clearCache()
                        scope.launch {
                            withContext(NonCancellable) {
                                runCatching {
                                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                    withTimeoutOrNull(1_500L) {
                                        FirebaseFirestore.getInstance(dbId).waitForPendingWrites().await()
                                    }
                                }
                                runCatching { prefsRepo.setTodayReminderStatus("", "") }
                                delay(80L)
                            }
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    authSessionNonce += 1
                                    currentUser = null
                                    isSigningOut = false
                                }
                            )
                        }
                    },
                    openAttendanceTrigger = openAttendanceTrigger
                )
            }
        }
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = "Cloud setup missing",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = "Haajiri Cloud Setup Pending",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Is GitHub APK build mein Firebase config file (google-services.json) shaamil nahi thi. Isliye Google Login aur Cloud Data sync abhi ruk gaya hai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Theek karne ke 3 aasan steps:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1. GitHub repo → Settings → Secrets and variables → Actions kholein.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "2. New repository secret banayein: Name = GOOGLE_SERVICES_JSON, Value = app/google-services.json ka poora text paste karein.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "3. Optional (same signature ke liye): DEBUG_KEYSTORE_BASE64 secret mein debug.keystore.base64 ka text paste karein, phir Actions se naya APK build chalayein.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
