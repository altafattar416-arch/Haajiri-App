package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.tr
import com.example.util.PhotoUtils
import java.io.ByteArrayOutputStream

/**
 * Finger-friendly Digital Signature Pad modal.
 * Ustad draws their signature once, and it is automatically embedded on all Certificates,
 * Welcome Cards, Individual Report Cards, and Fee Receipts!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturePadSheet(
    currentSignatureThumb: String,
    onSaveSignature: (String) -> Unit,
    onClearSavedSignature: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(600, 240)) }
    val savedBitmap = remember(currentSignatureThumb) { PhotoUtils.decodeThumbnailCached(currentSignatureThumb) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        tr("Ustad Digital Signature", "استاد کے ڈیجیٹل دستخط"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                }
            }

            Text(
                tr(
                    "Draw your signature once below. It will automatically appear on Certificates, Welcome Cards, Report Cards & Fee Receipts.",
                    "نیچے اپنے دستخط ایک بار بنائیں۔ یہ خود بخود تمام سرٹیفکیٹس، ویلکم کارڈ، رپورٹ کارڈ اور فیس رسیدوں پر آ جائیں گے۔"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (savedBitmap != null && strokes.isEmpty() && activeStroke.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                tr("Saved Signature", "محفوظ شدہ دستخط"),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.SemiBold
                            )
                            Image(
                                bitmap = savedBitmap,
                                contentDescription = tr("Saved Signature", "محفوظ شدہ دستخط"),
                                modifier = Modifier
                                    .height(48.dp)
                                    .fillMaxWidth(0.75f),
                                contentScale = ContentScale.Fit
                            )
                        }
                        TextButton(onClick = onClearSavedSignature) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Remove", "ہٹائیں"))
                        }
                    }
                }
            }

            // Drawing Canvas Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .testTag("signature_canvas_surface")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activeStroke = listOf(offset)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeStroke = activeStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (activeStroke.size > 1) {
                                            strokes.add(activeStroke)
                                        }
                                        activeStroke = emptyList()
                                    },
                                    onDragCancel = {
                                        activeStroke = emptyList()
                                    }
                                )
                            }
                    ) {
                        // Subtle signing guide line
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(32f, size.height - 44f),
                            end = Offset(size.width - 32f, size.height - 44f),
                            strokeWidth = 2f
                        )
                        val inkColor = Color(0xFF1E1B4B)
                        fun drawStroke(pts: List<Offset>) {
                            if (pts.size < 2) return
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = inkColor,
                                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        strokes.forEach { drawStroke(it) }
                        drawStroke(activeStroke)
                    }

                    if (strokes.isEmpty() && activeStroke.isEmpty()) {
                        Text(
                            tr("Sign here with your finger", "یہاں اپنی انگلی سے دستخط کریں"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        strokes.clear()
                        activeStroke = emptyList()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signature_clear_btn")
                ) {
                    Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Clear", "صاف کریں"))
                }
                Button(
                    enabled = strokes.isNotEmpty() && canvasSize.width > 0 && canvasSize.height > 0,
                    onClick = {
                        val b64 = renderStrokesToBase64(strokes.toList(), canvasSize.width, canvasSize.height)
                        if (b64.isNotBlank()) {
                            onSaveSignature(b64)
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("signature_save_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Save Signature", "دستخط محفوظ کریں"))
                }
            }
        }
    }
}

private fun renderStrokesToBase64(
    strokes: List<List<Offset>>,
    sourceW: Int,
    sourceH: Int
): String {
    if (strokes.isEmpty() || sourceW <= 0 || sourceH <= 0) return ""
    return runCatching {
        val outW = 420
        val outH = ((outW.toFloat() / sourceW) * sourceH).toInt().coerceIn(110, 220)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.drawColor(AndroidColor.TRANSPARENT)
        val scaleX = outW.toFloat() / sourceW
        val scaleY = outH.toFloat() / sourceH
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1E1B4B")
            style = AndroidPaint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        strokes.forEach { pts ->
            if (pts.size >= 2) {
                val p = AndroidPath().apply {
                    moveTo(pts.first().x * scaleX, pts.first().y * scaleY)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x * scaleX, pts[i].y * scaleY)
                    }
                }
                canvas.drawPath(p, paint)
            }
        }
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 90, baos)
        bmp.recycle()
        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }.getOrDefault("")
}
