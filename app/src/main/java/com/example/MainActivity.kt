package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {

    private var openAttendanceTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(this)
        handleNotificationIntent(intent)

        setContent {
            HaajiriAuthRoot(openAttendanceTrigger = openAttendanceTrigger)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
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
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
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
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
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
                        currentUser = Firebase.auth.currentUser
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
                        // 1. Unmount HaajiriApp first so Firestore listeners detach cleanly before signOut
                        isSigningOut = true
                        justSignedOut = true
                        PhotoUtils.clearCache()
                        scope.launch {
                            withContext(NonCancellable) {
                                // Flush any pending cloud writes (short timeout so offline sign-out never hangs)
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
