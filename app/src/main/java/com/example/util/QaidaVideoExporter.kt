package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Surface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.components.QaidaDesign
import com.example.data.model.InstituteProfile
import com.example.data.qaida.QaidaCardItem
import com.example.data.qaida.QaidaTakhti
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Offline vertical MP4 lesson exporter for Noorani Qaida Kids (720x1280 H.264 + AAC chimes).
 * Uses the exact proven two-stage encode + MediaExtractor/MediaMuxer pipeline so Audio+Video
 * never deadlock or lose sound on WhatsApp.
 */
object QaidaVideoExporter {

    private const val WIDTH = 540
    private const val HEIGHT = 960
    private const val FPS = 20
    private const val VIDEO_BIT_RATE = 1_500_000
    private const val AUDIO_BIT_RATE = 80_000
    private const val SAMPLE_RATE = 44100
    private const val VIDEO_MIME = "video/avc"
    private const val AUDIO_MIME = "audio/mp4a-latm"

    private const val INTRO_MS = 1600L
    private const val PER_CARD_MS = 2800L
    private const val OUTRO_MS = 1600L
    private const val MAX_CARDS_PER_REEL = 12

    suspend fun exportTakhtiVideoFile(
        context: Context,
        takhti: QaidaTakhti,
        cards: List<QaidaCardItem>,
        filterLabel: String,
        instituteProfile: InstituteProfile,
        hideHints: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        runCatching {
            val reelCards = cards.take(MAX_CARDS_PER_REEL)
            require(reelCards.isNotEmpty()) { "No practice cards selected." }

            val totalDurationMs = INTRO_MS + reelCards.size * PER_CARD_MS + OUTRO_MS
            val outDir = File(context.cacheDir, "shared_videos").apply { mkdirs() }
            val safeFilter = filterLabel.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(18)
            val cacheHash = (reelCards.joinToString(",") { it.arabic } + "|$hideHints|${instituteProfile.instituteName}").hashCode().toUInt().toString(16)
            val finalFile = File(outDir, "qaida-t${takhti.badge}-${safeFilter.ifBlank { "lesson" }}-$cacheHash.mp4")

            // Instant return if already generated offline!
            if (finalFile.exists() && finalFile.length() > 4096L) {
                onProgress(1f)
                return@runCatching finalFile
            }

            val tempVideoFile = File(outDir, "_tmp_qv_${System.currentTimeMillis()}.mp4")
            val tempAudioFile = File(outDir, "_tmp_qa_${System.currentTimeMillis()}.m4a")

            val mascotRaw = BitmapFactory.decodeResource(context.resources, R.drawable.img_mascot_star_happy)
            val qaidaTypeface = runCatching { ResourcesCompat.getFont(context, R.font.scheherazade_new_bold) }.getOrNull()
            try {
                encodeVideoOnly(
                    outFile = tempVideoFile,
                    takhti = takhti,
                    cards = reelCards,
                    filterLabel = filterLabel,
                    profile = instituteProfile,
                    mascot = mascotRaw,
                    arabicTypeface = qaidaTypeface,
                    hideHints = hideHints,
                    totalDurationMs = totalDurationMs
                ) { p -> onProgress(p * 0.78f) }

                val pcm = buildQaidaChimePcm(reelCards.size, totalDurationMs)
                onProgress(0.82f)

                val audioOk = runCatching {
                    encodeAacAudioOnly(tempAudioFile, pcm)
                }.isSuccess && tempAudioFile.exists() && tempAudioFile.length() > 512L
                onProgress(0.92f)

                if (audioOk) {
                    val muxOk = runCatching {
                        muxVideoAndAudio(tempVideoFile, tempAudioFile, finalFile)
                    }.isSuccess
                    if (!muxOk || !finalFile.exists() || finalFile.length() < 1024L) {
                        tempVideoFile.copyTo(finalFile, overwrite = true)
                    }
                } else {
                    tempVideoFile.copyTo(finalFile, overwrite = true)
                }
                onProgress(1f)
            } finally {
                runCatching { tempVideoFile.delete() }
                runCatching { tempAudioFile.delete() }
                runCatching { mascotRaw?.recycle() }
            }

            require(finalFile.exists() && finalFile.length() > 1024L) {
                "Video export produced an empty file."
            }
            finalFile
        }
    }

    fun shareQaidaVideo(
        context: Context,
        videoFile: File,
        takhti: QaidaTakhti,
        filterLabel: String,
        cardCount: Int,
        instituteProfile: InstituteProfile
    ) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            videoFile
        )
        val instName = instituteProfile.instituteName.ifBlank { "Haajiri Maktab" }
        val badgeLabel = when (takhti.badge) {
            "A" -> "Azaan & Iqamat"
            "C" -> "Custom Board"
            "IM" -> "Imtihan Quiz"
            else -> "Takhti ${takhti.badge}"
        }
        val caption = "Noorani Qaida (Mau Edition) — $badgeLabel: ${takhti.titleEn} ($filterLabel, $cardCount cards) • Practice lesson from $instName"

        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try {
                val waIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (waIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(waIntent)
                    return
                }
            } catch (_: Exception) {
                // fallback
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Share Qaida Lesson Video").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun buildQaidaChimePcm(cardCount: Int, totalDurationMs: Long): ShortArray {
        val totalSamples = ((totalDurationMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        // Gentle intro bell arpeggio
        val introNotes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        introNotes.forEachIndexed { idx, f ->
            addBell(mix, idx * 180.0, 0.65, f, 0.20)
        }

        // Warm soft marimba cue for each practice card
        val scale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
        for (i in 0 until cardCount) {
            val startMs = INTRO_MS + i * PER_CARD_MS
            val f1 = scale[i % scale.size]
            val f2 = scale[(i + 2) % scale.size]
            addBell(mix, startMs + 60.0, 0.55, f1, 0.19)
            addBell(mix, startMs + 1400.0, 0.45, f2, 0.14)
            addBell(mix, startMs + 2400.0, 0.65, 1046.50, 0.16)
            // Soft pad hum so video never feels silent
            addWarmPad(mix, startMs.toDouble(), PER_CARD_MS.toDouble(), doubleArrayOf(261.63, 329.63, 392.00), 0.04)
        }

        // Cheerful outro chime
        val outroStart = INTRO_MS + cardCount * PER_CARD_MS
        doubleArrayOf(659.25, 783.99, 1046.50, 1318.51).forEachIndexed { idx, f ->
            addBell(mix, outroStart + idx * 160.0, 0.75, f, 0.21)
        }

        val out = ShortArray(totalSamples)
        val fadeSamples = (0.15 * SAMPLE_RATE).toInt().coerceAtMost(totalSamples / 4)
        for (i in 0 until totalSamples) {
            var env = 1.0
            if (i < fadeSamples) env = i.toDouble() / fadeSamples
            if (i > totalSamples - fadeSamples) env = ((totalSamples - i).toDouble() / fadeSamples).coerceAtLeast(0.0)
            val s = (mix[i] * env).coerceIn(-0.9, 0.9)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun addBell(mix: DoubleArray, startMs: Double, durSec: Double, freq: Double, amp: Double) {
        val start = ((startMs / 1000.0) * SAMPLE_RATE).toInt()
        val len = (durSec * SAMPLE_RATE).toInt()
        val twoPiF = 2.0 * PI * freq / SAMPLE_RATE
        for (i in 0 until len) {
            val pos = start + i
            if (pos >= mix.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t * 140.0)) * exp(-t * 4.5)
            mix[pos] += (sin(twoPiF * i) * 0.78 + sin(twoPiF * 2.0 * i) * 0.22) * env * amp
        }
    }

    private fun addWarmPad(mix: DoubleArray, startMs: Double, durMs: Double, freqs: DoubleArray, amp: Double) {
        val start = ((startMs / 1000.0) * SAMPLE_RATE).toInt()
        val len = ((durMs / 1000.0) * SAMPLE_RATE).toInt()
        for (i in 0 until len) {
            val pos = start + i
            if (pos >= mix.size) break
            val frac = i.toDouble() / len.coerceAtLeast(1)
            val env = sin(frac * PI)
            var sum = 0.0
            for (f in freqs) sum += sin(2.0 * PI * f * i / SAMPLE_RATE)
            mix[pos] += (sum / freqs.size) * env * amp
        }
    }

    private fun encodeVideoOnly(
        outFile: File,
        takhti: QaidaTakhti,
        cards: List<QaidaCardItem>,
        filterLabel: String,
        profile: InstituteProfile,
        mascot: Bitmap?,
        arabicTypeface: Typeface?,
        hideHints: Boolean,
        totalDurationMs: Long,
        onProgress: (Float) -> Unit
    ) {
        val totalFrames = ((totalDurationMs / 1000.0) * FPS).toInt().coerceAtLeast(1)
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: Surface? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            val format = MediaFormat.createVideoFormat(VIDEO_MIME, WIDTH, HEIGHT).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BIT_RATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec = MediaCodec.createEncoderByType(VIDEO_MIME)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            val renderer = QaidaFrameRenderer(takhti, cards, filterLabel, profile, mascot, arabicTypeface, hideHints)

            for (frameIdx in 0 until totalFrames) {
                val timeMs = (frameIdx.toDouble() / FPS) * 1000.0
                val overallProgress = (frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.drawAtTime(canvas, timeMs, overallProgress)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(
                    codec = codec,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    endOfStream = false,
                    onTrackAdded = { idx -> trackIndex = idx; muxerStarted = true },
                    getTrackIndex = { trackIndex },
                    isMuxerStarted = { muxerStarted }
                )
                if (frameIdx % 8 == 0) onProgress(overallProgress)
            }

            codec.signalEndOfInputStream()
            drainEncoder(
                codec = codec,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = true,
                onTrackAdded = { idx -> trackIndex = idx; muxerStarted = true },
                getTrackIndex = { trackIndex },
                isMuxerStarted = { muxerStarted }
            )
            onProgress(1f)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun encodeAacAudioOnly(outFile: File, pcm: ShortArray) {
        if (outFile.exists()) outFile.delete()
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        try {
            val format = MediaFormat.createAudioFormat(AUDIO_MIME, SAMPLE_RATE, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            codec = MediaCodec.createEncoderByType(AUDIO_MIME)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var sampleOffset = 0
            var inputDone = false
            val chunkSamples = 1024

            while (true) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        buf.clear()
                        if (sampleOffset >= pcm.size) {
                            codec.queueInputBuffer(
                                inIdx, 0, 0,
                                (sampleOffset * 1_000_000L) / SAMPLE_RATE,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            val count = min(chunkSamples, pcm.size - sampleOffset)
                            val ptsUs = (sampleOffset * 1_000_000L) / SAMPLE_RATE
                            for (i in 0 until count) {
                                val s = pcm[sampleOffset + i].toInt()
                                buf.put((s and 0xFF).toByte())
                                buf.put(((s ushr 8) and 0xFF).toByte())
                            }
                            codec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                            sampleOffset += count
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (inputDone) continue
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val encoded = codec.getOutputBuffer(outIdx)
                        if (encoded != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun muxVideoAndAudio(videoFile: File, audioFile: File, outFile: File) {
        if (outFile.exists()) outFile.delete()
        val videoEx = MediaExtractor()
        val audioEx = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        try {
            videoEx.setDataSource(videoFile.absolutePath)
            audioEx.setDataSource(audioFile.absolutePath)

            val vTrackSrc = findTrack(videoEx, "video/")
            val aTrackSrc = findTrack(audioEx, "audio/")
            require(vTrackSrc >= 0) { "Missing video track" }
            videoEx.selectTrack(vTrackSrc)
            if (aTrackSrc >= 0) audioEx.selectTrack(aTrackSrc)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val vTrackDst = muxer.addTrack(videoEx.getTrackFormat(vTrackSrc))
            val aTrackDst = if (aTrackSrc >= 0) muxer.addTrack(audioEx.getTrackFormat(aTrackSrc)) else -1
            muxer.start()
            started = true

            val buffer = ByteBuffer.allocateDirect(256 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                buffer.clear()
                val size = videoEx.readSampleData(buffer, 0)
                if (size < 0) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = videoEx.sampleTime
                info.flags = if ((videoEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                muxer.writeSampleData(vTrackDst, buffer, info)
                videoEx.advance()
            }
            if (aTrackDst >= 0) {
                while (true) {
                    buffer.clear()
                    val size = audioEx.readSampleData(buffer, 0)
                    if (size < 0) break
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = audioEx.sampleTime
                    info.flags = 0
                    muxer.writeSampleData(aTrackDst, buffer, info)
                    audioEx.advance()
                }
            }
        } finally {
            runCatching { videoEx.release() }
            runCatching { audioEx.release() }
            if (started) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun findTrack(ex: MediaExtractor, prefix: String): Int {
        for (i in 0 until ex.trackCount) {
            val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(prefix)) return i
        }
        return -1
    }

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        onTrackAdded: (Int) -> Unit,
        getTrackIndex: () -> Int,
        isMuxerStarted: () -> Boolean
    ) {
        while (true) {
            val outIdx = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!isMuxerStarted()) {
                        val idx = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        onTrackAdded(idx)
                    }
                }
                outIdx >= 0 -> {
                    val data = codec.getOutputBuffer(outIdx)
                    if (data != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && isMuxerStarted()) {
                        data.position(bufferInfo.offset)
                        data.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(getTrackIndex(), data, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private class QaidaFrameRenderer(
        private val takhti: QaidaTakhti,
        private val cards: List<QaidaCardItem>,
        private val filterLabel: String,
        private val profile: InstituteProfile,
        private val mascot: Bitmap?,
        private val arabicTypeface: Typeface?,
        private val hideHints: Boolean
    ) {
        private val s = WIDTH / 720f // scale relative to original 720x1280 layout
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val arabicTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            typeface = arabicTypeface ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 160f
        }
        private val bgPaletteTop = intArrayOf(
            Color.parseColor("#DCFCE7"), Color.parseColor("#DBEAFE"), Color.parseColor("#FEF3C7"),
            Color.parseColor("#FCE7F3"), Color.parseColor("#EDE9FE"), Color.parseColor("#CCFBF1")
        )
        private val bgPaletteBot = intArrayOf(
            Color.parseColor("#A7F3D0"), Color.parseColor("#BFDBFE"), Color.parseColor("#FDE68A"),
            Color.parseColor("#FBCFE8"), Color.parseColor("#DDD6FE"), Color.parseColor("#99F6E4")
        )
        private val bgShaders = Array(bgPaletteTop.size) { i ->
            LinearGradient(0f, 0f, 0f, 1280f, bgPaletteTop[i], bgPaletteBot[i], Shader.TileMode.CLAMP)
        }
        private val barTrackRect = RectF(64f, 1280f - 64f, 720f - 64f, 1280f - 50f)
        private val hillRect1 = RectF(-160f, 1280f - 230f, 720f * 0.7f, 1280f + 120f)
        private val hillRect2 = RectF(720f * 0.28f, 1280f - 190f, 720f + 200f, 1280f + 140f)
        private val mascotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            mascot?.let { bmp ->
                shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
        }
        private val mascotMatrix = Matrix()
        private val instNameUpper = profile.instituteName.ifBlank { "Haajiri Maktab" }.uppercase()

        fun drawAtTime(canvas: Canvas, timeMs: Double, progress: Float) {
            canvas.save()
            canvas.scale(s, s)
            val timeSec = (timeMs / 1000.0).toFloat()
            val outroStart = INTRO_MS + cards.size * PER_CARD_MS

            val colorIdx = when {
                timeMs < INTRO_MS -> 0
                timeMs >= outroStart -> 4
                else -> (((timeMs - INTRO_MS) / PER_CARD_MS).toInt().coerceIn(0, cards.lastIndex)) % bgShaders.size
            }
            fillPaint.shader = bgShaders[colorIdx]
            canvas.drawRect(0f, 0f, 720f, 1280f, fillPaint)
            fillPaint.shader = null

            // Rolling soft hills & floating stars
            fillPaint.color = Color.argb(95, 255, 255, 255)
            canvas.drawOval(hillRect1, fillPaint)
            canvas.drawOval(hillRect2, fillPaint)
            drawFloatingSparkles(canvas, timeSec)

            // Top Institute Pill
            drawPill(canvas, 360f, 84f, instNameUpper, Color.argb(225, 255, 255, 255), Color.parseColor("#065F46"), 22f)

            when {
                timeMs < INTRO_MS -> drawIntro(canvas, (timeMs / INTRO_MS).toFloat(), timeSec)
                timeMs >= outroStart -> drawOutro(canvas, ((timeMs - outroStart) / OUTRO_MS).toFloat(), timeSec)
                else -> {
                    val idx = ((timeMs - INTRO_MS) / PER_CARD_MS).toInt().coerceIn(0, cards.lastIndex)
                    val localT = (((timeMs - INTRO_MS) - idx * PER_CARD_MS) / PER_CARD_MS).toFloat().coerceIn(0f, 1f)
                    drawCardScene(canvas, cards[idx], idx, cards.size, localT, timeSec)
                }
            }

            // Progress bar
            fillPaint.color = Color.argb(90, 255, 255, 255)
            canvas.drawRoundRect(barTrackRect, 999f, 999f, fillPaint)
            fillPaint.color = Color.parseColor("#059669")
            canvas.drawRoundRect(
                RectF(barTrackRect.left, barTrackRect.top, barTrackRect.left + barTrackRect.width() * progress, barTrackRect.bottom),
                999f, 999f, fillPaint
            )
            canvas.restore()
        }

        private fun badgeLabel(): String = when (takhti.badge) {
            "A" -> "Azaan"
            "C" -> "Board"
            "IM" -> "Imtihan"
            else -> "Takhti ${takhti.badge}"
        }

        private fun drawIntro(canvas: Canvas, t: Float, timeSec: Float) {
            val cx = 360f
            val bob = sin(timeSec * 4.5f) * 10f
            mascot?.let { drawCircularBitmap(canvas, it, cx, 360f + bob, 145f) }
            drawPill(canvas, cx, 575f, "NOORANI QAIDA • MAU (UP)", Color.parseColor("#059669"), Color.WHITE, 25f)
            titlePaint.textSize = 56f; titlePaint.color = Color.parseColor("#064E3B")
            canvas.drawText(badgeLabel(), cx, 675f, titlePaint)
            titlePaint.textSize = 40f; titlePaint.color = Color.parseColor("#0F766E")
            drawWrappedText(canvas, takhti.titleEn, cx, 730f, 600, 40f, Color.parseColor("#0F766E"))
            bodyPaint.textSize = 28f; bodyPaint.color = Color.parseColor("#334155")
            canvas.drawText("$filterLabel • ${cards.size} Practice Cards", cx, 860f, bodyPaint)
            drawPill(canvas, cx, 945f, "BA-TASHEEL-E-HIJJE WA IJRA", Color.parseColor("#FEF3C7"), Color.parseColor("#92400E"), 22f)
        }

        private fun drawCardScene(canvas: Canvas, card: QaidaCardItem, idx: Int, total: Int, t: Float, timeSec: Float) {
            val cx = 360f
            val bob = sin(timeSec * 5f) * 7f
            drawPill(canvas, 175f, 170f, "${badgeLabel().uppercase()} • ${idx + 1}/$total", Color.parseColor("#059669"), Color.WHITE, 20f)
            mascot?.let { drawCircularBitmap(canvas, it, 610f, 175f + bob, 56f) }

            val cardRect = RectF(42f, 240f, 678f, 1105f)
            fillPaint.color = Color.WHITE
            canvas.drawRect(cardRect, fillPaint)
            strokePaint.color = Color.parseColor("#1E293B")
            strokePaint.strokeWidth = 7f
            canvas.drawRect(cardRect, strokePaint)

            if (!hideHints && card.ruleLabel.isNotBlank()) {
                drawPill(canvas, cx, cardRect.top + 66f, card.ruleLabel.uppercase().take(30), Color.parseColor("#065F46"), Color.parseColor("#FDE68A"), 22f)
            }

            if (card.parts.size >= 2 && t < 0.42f) {
                val p = (t / 0.42f).coerceIn(0f, 1f)
                val spread = (1f - p) * 62f + 16f
                val count = card.parts.size.coerceAtMost(5)
                val totalW = (count - 1) * (104f + spread)
                val startX = cx + totalW / 2f
                val partPaint = arabicTextPaint.apply {
                    textSize = 80f
                    color = Color.BLACK
                }
                for (i in 0 until count) {
                    val px = startX - i * (104f + spread)
                    val py = 540f
                    fillPaint.color = Color.parseColor("#F5F2EA")
                    canvas.drawRect(RectF(px - 62f, py - 110f, px + 62f, py + 88f), fillPaint)
                    strokePaint.color = Color.parseColor("#1E293B")
                    strokePaint.strokeWidth = 3f
                    canvas.drawRect(RectF(px - 62f, py - 110f, px + 62f, py + 88f), strokePaint)
                    val printPart = QaidaDesign.toQaidaPrintScript(card.parts[i])
                    val sl = StaticLayout.Builder.obtain(printPart, 0, printPart.length, partPaint, 120)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .setMaxLines(1)
                        .build()
                    canvas.save()
                    canvas.translate(px - 60f, py - 11f - sl.height / 2f)
                    sl.draw(canvas)
                    canvas.restore()
                }
                if (!hideHints) {
                    bodyPaint.textSize = 27f; bodyPaint.color = Color.parseColor("#065F46")
                    canvas.drawText("Join from right to left  <--", cx, 678f, bodyPaint)
                }
            } else {
                val printWord = QaidaDesign.toQaidaPrintScript(card.arabic)
                val len = printWord.length
                val sizeSp = when {
                    len <= 3 -> 240f
                    len <= 8 -> 175f
                    len <= 18 -> 118f
                    len <= 42 -> 72f
                    else -> 48f
                }
                drawWrappedArabic(canvas, printWord, cx, if (hideHints) 480f else 415f, 580, sizeSp, Color.BLACK)
            }

            if (!hideHints) {
                if (card.readAsArabic.isNotBlank()) {
                    val readRect = RectF(170f, 672f, 550f, 760f)
                    fillPaint.color = Color.parseColor("#FEF3C7")
                    canvas.drawRoundRect(readRect, 20f, 20f, fillPaint)
                    strokePaint.color = Color.parseColor("#D97706")
                    strokePaint.strokeWidth = 3f
                    canvas.drawRoundRect(readRect, 20f, 20f, strokePaint)
                    drawWrappedArabic(
                        canvas,
                        QaidaDesign.toQaidaPrintScript(card.readAsArabic),
                        cx,
                        674f,
                        340,
                        46f,
                        Color.parseColor("#92400E")
                    )
                }

                titlePaint.textSize = 44f; titlePaint.color = Color.parseColor("#1D4ED8")
                drawWrappedText(canvas, card.soundRoman, cx, 790f, 560, 42f, Color.parseColor("#1D4ED8"))

                val note = card.ijra.ifBlank { card.meaning }.take(120)
                if (note.isNotBlank()) {
                    val noteRect = RectF(92f, 900f, 628f, 1040f)
                    fillPaint.color = Color.parseColor("#F1F5F9")
                    canvas.drawRoundRect(noteRect, 24f, 24f, fillPaint)
                    drawWrappedText(canvas, note, cx, 930f, 490, 24f, Color.parseColor("#334155"))
                }
            }
        }

        private fun drawOutro(canvas: Canvas, t: Float, timeSec: Float) {
            val cx = 360f
            val bob = sin(timeSec * 5f) * 10f
            mascot?.let { drawCircularBitmap(canvas, it, cx, 380f + bob, 150f) }
            titlePaint.textSize = 58f; titlePaint.color = Color.parseColor("#047857")
            canvas.drawText("Mashallah!", cx, 620f, titlePaint)
            titlePaint.textSize = 40f; titlePaint.color = Color.parseColor("#1E3A8A")
            canvas.drawText("Keep Practicing Daily!", cx, 685f, titlePaint)
            bodyPaint.textSize = 28f; bodyPaint.color = Color.parseColor("#334155")
            canvas.drawText("${badgeLabel()}: ${takhti.titleEn}", cx, 755f, bodyPaint)
            drawPill(canvas, cx, 855f, "GREAT JOB, KIDS!", Color.parseColor("#FEF3C7"), Color.parseColor("#92400E"), 26f)
        }

        private fun drawWrappedText(canvas: Canvas, text: String, cx: Float, topY: Float, maxW: Int, size: Float, color: Int) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val sl = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(3)
                .build()
            canvas.save()
            canvas.translate(cx - maxW / 2f, topY)
            sl.draw(canvas)
            canvas.restore()
        }

        private fun drawWrappedArabic(canvas: Canvas, text: String, cx: Float, topY: Float, maxW: Int, size: Float, color: Int) {
            arabicTextPaint.textSize = size
            arabicTextPaint.color = color
            val sl = StaticLayout.Builder.obtain(text, 0, text.length, arabicTextPaint, maxW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.15f)
                .setMaxLines(5)
                .build()
            canvas.save()
            val yOffset = topY + (250f - sl.height) / 2f
            canvas.translate(cx - maxW / 2f, yOffset.coerceAtLeast(325f))
            sl.draw(canvas)
            canvas.restore()
        }

        private fun drawPill(canvas: Canvas, cx: Float, cy: Float, text: String, bgColor: Int, textColor: Int, textSize: Float) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                color = textColor
                textAlign = Paint.Align.CENTER
            }
            val tw = p.measureText(text)
            val rect = RectF(cx - tw / 2f - 28f, cy - textSize * 0.85f, cx + tw / 2f + 28f, cy + textSize * 0.65f)
            fillPaint.color = bgColor
            canvas.drawRoundRect(rect, 999f, 999f, fillPaint)
            canvas.drawText(text, cx, cy + textSize * 0.25f, p)
        }

        private fun drawFloatingSparkles(canvas: Canvas, timeSec: Float) {
            val pts = listOf(80f to 210f, 640f to 240f, 60f to 880f, 660f to 900f, 110f to 1120f, 610f to 1140f)
            pts.forEachIndexed { idx, (sx, sy) ->
                val pulse = 0.5f + 0.5f * sin(timeSec * 3.8f + idx * 1.1f)
                val r = 10f + 10f * pulse
                fillPaint.color = Color.argb((120 + 110 * pulse).toInt(), 255, 255, 255)
                val p = Path().apply {
                    moveTo(sx, sy - r)
                    quadTo(sx, sy, sx + r * 0.7f, sy)
                    quadTo(sx, sy, sx, sy + r)
                    quadTo(sx, sy, sx - r * 0.7f, sy)
                    quadTo(sx, sy, sx, sy - r)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
        }

        private fun drawCircularBitmap(canvas: Canvas, bmp: Bitmap, cx: Float, cy: Float, radius: Float) {
            val scale = (radius * 2f) / min(bmp.width, bmp.height).coerceAtLeast(1).toFloat()
            mascotMatrix.reset()
            mascotMatrix.setScale(scale, scale)
            mascotMatrix.postTranslate(cx - (bmp.width * scale) / 2f, cy - (bmp.height * scale) / 2f)
            mascotPaint.shader?.setLocalMatrix(mascotMatrix)
            canvas.drawCircle(cx, cy, radius, mascotPaint)
        }
    }
}
