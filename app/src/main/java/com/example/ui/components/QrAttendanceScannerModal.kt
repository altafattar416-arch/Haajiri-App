package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.remote.Student
import com.example.util.DateUtils
import com.example.util.QrCodeUtils
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

private data class ScanFeedback(
    val student: Student?,
    val headline: String,
    val subtitle: String,
    val isSuccess: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Composable
fun QrAttendanceScannerModal(
    students: List<Student>,
    selectedDateIso: String,
    selectedSession: AttendanceSession,
    statusMap: Map<String, AttendanceStatus>,
    onMarkStudentPresent: (Student) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentStudents by rememberUpdatedState(students)
    val currentStatusMap by rememberUpdatedState(statusMap)
    val currentOnMarkPresent by rememberUpdatedState(onMarkStudentPresent)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var feedback by remember { mutableStateOf<ScanFeedback?>(null) }
    var scannedCountThisSession by remember { mutableIntStateOf(0) }
    val recentScanTimestamps = remember { HashMap<String, Long>() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Auto-clear scan banner after 3.2 seconds
    LaunchedEffect(feedback?.timestamp) {
        if (feedback != null) {
            delay(3200L)
            feedback = null
        }
    }

    fun playSuccessCue() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 130)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(70L)
                }
            }
        }
    }

    fun handleQrDetected(rawText: String) {
        val now = System.currentTimeMillis()
        val lastAt = recentScanTimestamps[rawText] ?: 0L
        if (now - lastAt < 2500L) return
        recentScanTimestamps[rawText] = now

        val matched = QrCodeUtils.resolveStudentFromQr(rawText, currentStudents)
        if (matched == null) {
            feedback = ScanFeedback(
                student = null,
                headline = "Unrecognized QR Code",
                subtitle = "Scan a Haajiri Student ID Card from your class",
                isSuccess = false
            )
            return
        }

        val alreadyPresent = currentStatusMap[matched.id] == AttendanceStatus.PRESENT
        if (alreadyPresent) {
            playSuccessCue()
            feedback = ScanFeedback(
                student = matched,
                headline = "Already Marked Present",
                subtitle = "${matched.name} • Roll #${matched.rollNumber} (${matched.className})",
                isSuccess = true
            )
        } else {
            playSuccessCue()
            currentOnMarkPresent(matched)
            scannedCountThisSession += 1
            feedback = ScanFeedback(
                student = matched,
                headline = "Marked Present!",
                subtitle = "${matched.name} • Roll #${matched.rollNumber} (${matched.className})",
                isSuccess = true
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("qr_attendance_scanner_modal")
    ) {
        if (hasCameraPermission) {
            val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
            val qrReader = remember { QRCodeReader() }

            DisposableEffect(Unit) {
                onDispose {
                    runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                    analysisExecutor.shutdown()
                }
            }

            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            val decoded = QrCodeUtils.decodeQrFromImageProxy(imageProxy, qrReader)
                                            if (!decoded.isNullOrBlank()) {
                                                ContextCompat.getMainExecutor(ctx).execute {
                                                    handleQrDetected(decoded)
                                                }
                                            }
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                }
                            cameraProvider.unbindAll()
                            boundCamera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Viewfinder reticle overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boxSize = minOf(size.width, size.height) * 0.66f
                val left = (size.width - boxSize) / 2f
                val top = (size.height - boxSize) / 2f - 28f
                val cornerLen = 34f
                val stroke = 5.dp.toPx()

                // Dimmed outer vignette
                val scrim = Color.Black.copy(alpha = 0.50f)
                drawRect(scrim, Offset(0f, 0f), Size(size.width, top))
                drawRect(scrim, Offset(0f, top + boxSize), Size(size.width, size.height - top - boxSize))
                drawRect(scrim, Offset(0f, top), Size(left, boxSize))
                drawRect(scrim, Offset(left + boxSize, top), Size(size.width - left - boxSize, boxSize))

                // Subtle frame border
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(left, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Vibrant emerald corner brackets
                val accent = Color(0xFF10B981)
                // Top-left
                drawLine(accent, Offset(left, top + cornerLen), Offset(left, top), stroke, StrokeCap.Round)
                drawLine(accent, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
                // Top-right
                drawLine(accent, Offset(left + boxSize - cornerLen, top), Offset(left + boxSize, top), stroke, StrokeCap.Round)
                drawLine(accent, Offset(left + boxSize, top), Offset(left + boxSize, top + cornerLen), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(accent, Offset(left, top + boxSize - cornerLen), Offset(left, top + boxSize), stroke, StrokeCap.Round)
                drawLine(accent, Offset(left, top + boxSize), Offset(left + cornerLen, top + boxSize), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(accent, Offset(left + boxSize - cornerLen, top + boxSize), Offset(left + boxSize, top + boxSize), stroke, StrokeCap.Round)
                drawLine(accent, Offset(left + boxSize, top + boxSize - cornerLen), Offset(left + boxSize, top + boxSize), stroke, StrokeCap.Round)
            }
        } else {
            // Permission Request / Rationale View
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(78.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Camera permission",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = com.example.ui.i18n.tr("Camera Permission Needed", "کیمرے کی اجازت ضروری ہے"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = com.example.ui.i18n.tr(
                        "Allow camera access so Haajiri can scan Student QR ID Cards and mark Present automatically.",
                        "طالب علم کے کیو آر آئی ڈی کارڈ اسکین کرکے خودکار حاضری لگانے کے لیے کیمرے کی اجازت دیں۔"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("grant_camera_permission_button")
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(com.example.ui.i18n.tr("Allow Camera & Scan QR", "کیمرہ کھولیں اور اسکین کریں"))
                }
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = onDismiss) {
                    Text(com.example.ui.i18n.tr("Cancel", "منسوخ"))
                }
            }
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = com.example.ui.i18n.tr("QR Attendance Scanner", "کیو آر حاضری اسکینر"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${DateUtils.formatMediumDate(selectedDateIso)} • ${com.example.ui.i18n.tr(selectedSession.shortLabel, when (selectedSession.name) { "MORNING" -> "صبح"; "EVENING" -> "شام"; else -> "اضافی" })}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasCameraPermission && boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                    IconButton(
                        onClick = {
                            torchEnabled = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(torchEnabled)
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .testTag("qr_scanner_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = com.example.ui.i18n.tr("Toggle flashlight", "ٹارچ چلائیں"),
                            tint = if (torchEnabled) Color(0xFFFBBF24) else Color.White
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .testTag("qr_scanner_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = com.example.ui.i18n.tr("Close scanner", "اسکینر بند کریں"),
                        tint = Color.White
                    )
                }
            }
        }

        // Bottom Live Counter + Scan Confirmation Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = feedback != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                val fb = feedback
                if (fb != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (fb.isSuccess) Color(0xFF065F46) else Color(0xFF991B1B),
                        border = BorderStroke(
                            1.dp,
                            if (fb.isSuccess) Color(0xFF34D399) else Color(0xFFF87171)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (fb.student != null) {
                                StudentAvatar(
                                    name = fb.student.name,
                                    colorIndex = fb.student.avatarColorIndex,
                                    size = 44.dp,
                                    photoThumb = fb.student.photoThumb
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fb.headline,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = fb.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (fb.isSuccess) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = com.example.ui.i18n.tr("Present marked", "حاضر لگ گیا"),
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (hasCameraPermission) {
                val presentTotal = statusMap.values.count { it == AttendanceStatus.PRESENT }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.example.ui.i18n.tr("Point camera at a Student QR ID Card", "کیمرہ طالب علم کے کیو آر کارڈ پر رکھیں"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            Text(
                                text = com.example.ui.i18n.tr(
                                    "Present today: $presentTotal / ${students.size} • Scanned now: $scannedCountThisSession",
                                    "آج حاضر: $presentTotal / ${students.size} • ابھی اسکین ہوئے: $scannedCountThisSession"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF34D399)
                            )
                        }
                        TextButton(onClick = onDismiss) {
                            Text(com.example.ui.i18n.tr("Done", "مکمل"), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
