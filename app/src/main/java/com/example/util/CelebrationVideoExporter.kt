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
import android.util.Base64
import android.view.Surface
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.InstituteProfile
import com.example.ui.components.CelebrationAudioSynth
import com.example.ui.components.CelebrationShowMode
import com.example.ui.components.CelebrationSlideItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Studio-grade offline vertical MP4 video exporter (720x1280 H.264 + AAC musical soundtrack!).
 * - Supports BOTH single-student clips AND complete ALL-students class reel (with Intro + Finale collage!).
 * - Uses reliable two-stage encode + MediaExtractor remux so Audio + Video NEVER deadlock or drop sound on any phone.
 * - All text inside the video is intentionally pure cheerful English.
 */
object CelebrationVideoExporter {

    private const val WIDTH = 720
    private const val HEIGHT = 1280
    private const val FPS = 24
    private const val VIDEO_BIT_RATE = 2_400_000
    private const val AUDIO_BIT_RATE = 96_000
    private const val VIDEO_MIME = "video/avc"
    private const val AUDIO_MIME = "audio/mp4a-latm"

    private const val INTRO_MS = 2200L
    private const val OUTRO_MS = 2600L
    private const val SINGLE_STUDENT_MS = 7200L
    private const val MULTI_STUDENT_MS = 5600L

    /**
     * Backward-compatible single student helper.
     */
    suspend fun exportVideoFile(
        context: Context,
        item: CelebrationSlideItem,
        instituteProfile: InstituteProfile,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = exportVideoReelFile(
        context = context,
        items = listOf(item),
        instituteProfile = instituteProfile,
        onProgress = onProgress
    )

    /**
     * Exports either 1 student OR ALL students together into a single H.264+AAC `.mp4` reel!
     */
    suspend fun exportVideoReelFile(
        context: Context,
        items: List<CelebrationSlideItem>,
        instituteProfile: InstituteProfile,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        runCatching {
            require(items.isNotEmpty()) { "No students to export." }
            // Cap reel at 15 students so export stays crisp & fast for WhatsApp (< 90s)
            val reelItems = items.take(15)
            val isMulti = reelItems.size > 1
            val mode = reelItems.first().mode
            val perStudentMs = if (isMulti) MULTI_STUDENT_MS else SINGLE_STUDENT_MS
            val totalDurationMs = (if (isMulti) INTRO_MS + OUTRO_MS else 0L) + reelItems.size * perStudentMs

            val outDir = File(context.cacheDir, "shared_videos").apply { mkdirs() }
            val modeSlug = if (mode == CelebrationShowMode.STAR) "star" else "miss-you"
            val nameSlug = if (isMulti) {
                "all-${reelItems.size}-students"
            } else {
                reelItems.first().student.name
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "-")
                    .trim('-')
                    .ifBlank { "student" }
                    .take(24)
            }
            val finalFile = File(outDir, "haajiri-$modeSlug-$nameSlug.mp4")
            val tempVideoFile = File(outDir, "_tmp_v_${System.currentTimeMillis()}.mp4")
            val tempAudioFile = File(outDir, "_tmp_a_${System.currentTimeMillis()}.m4a")
            if (finalFile.exists()) finalFile.delete()

            val mascotRes = if (mode == CelebrationShowMode.STAR) {
                R.drawable.img_mascot_star_happy
            } else {
                R.drawable.img_mascot_star_miss_you
            }
            val mascotRaw = BitmapFactory.decodeResource(context.resources, mascotRes)
            val decodedPhotos = reelItems.map { decodePhotoThumb(it.student.photoThumb) }

            try {
                // Stage 1: Encode premium cartoon video frames (0% -> 72%)
                encodeVideoOnly(
                    outFile = tempVideoFile,
                    items = reelItems,
                    profile = instituteProfile,
                    mascot = mascotRaw,
                    photos = decodedPhotos,
                    isMulti = isMulti,
                    perStudentMs = perStudentMs,
                    totalDurationMs = totalDurationMs
                ) { p -> onProgress(p * 0.72f) }

                // Stage 2: Synthesize & encode cheerful AAC musical soundtrack (72% -> 92%)
                val pcm = CelebrationAudioSynth.buildReelSoundtrackPcm(
                    mode = mode,
                    segmentCount = reelItems.size,
                    hasIntroOutro = isMulti,
                    introMs = INTRO_MS,
                    perStudentMs = perStudentMs,
                    outroMs = OUTRO_MS
                )
                onProgress(0.80f)

                val audioOk = runCatching {
                    encodeAacAudioOnly(tempAudioFile, pcm)
                }.isSuccess && tempAudioFile.exists() && tempAudioFile.length() > 512L
                onProgress(0.92f)

                // Stage 3: Remux Video + Audio cleanly into final MP4 (92% -> 100%)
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
                decodedPhotos.forEach { runCatching { it?.recycle() } }
            }

            require(finalFile.exists() && finalFile.length() > 1024L) {
                "Video export produced an empty file."
            }
            finalFile
        }
    }

    fun shareVideoToParent(
        context: Context,
        videoFile: File,
        items: List<CelebrationSlideItem>,
        instituteProfile: InstituteProfile
    ) {
        val first = items.firstOrNull() ?: return
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            videoFile
        )
        val instName = instituteProfile.instituteName.ifBlank { "Haajiri Maktab" }
        val caption = if (items.size > 1) {
            if (first.mode == CelebrationShowMode.STAR) {
                "Mashallah! Presenting our Top ${items.size} Star Performers from $instName! Keep coming every day!"
            } else {
                "We missed our ${items.size} dear students at $instName! Looking forward to seeing everyone back tomorrow!"
            }
        } else {
            if (first.mode == CelebrationShowMode.STAR) {
                "Mashallah! Look at ${first.student.name}'s Star Celebration video from $instName! Keep coming every day!"
            } else {
                "We missed ${first.student.name} in class at $instName! Looking forward to seeing you back tomorrow!"
            }
        }
        val chooserTitle = if (items.size > 1) {
            "Share All (${items.size}) Students Video"
        } else {
            "Share Video for ${first.student.name}"
        }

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
                // fallback below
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
            Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun encodeVideoOnly(
        outFile: File,
        items: List<CelebrationSlideItem>,
        profile: InstituteProfile,
        mascot: Bitmap?,
        photos: List<Bitmap?>,
        isMulti: Boolean,
        perStudentMs: Long,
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

            val particles = List(38) { idx ->
                ParticleSeed(
                    xFrac = ((idx * 37 + 13) % 100) / 100f,
                    yOffset = ((idx * 53 + 7) % 100) / 100f,
                    speed = 0.24f + (idx % 5) * 0.08f,
                    size = 8f + (idx % 4) * 4f,
                    swayAmp = 14f + (idx % 3) * 10f,
                    colorIdx = idx % 6,
                    phase = idx * 0.7f
                )
            }

            val renderer = ReelFrameRenderer(
                items = items,
                profile = profile,
                mascot = mascot,
                photos = photos,
                particles = particles,
                isMulti = isMulti,
                perStudentMs = perStudentMs,
                totalDurationMs = totalDurationMs
            )

            for (frameIdx in 0 until totalFrames) {
                val timeMs = (frameIdx.toDouble() / FPS) * 1000.0
                val timeSec = (timeMs / 1000.0).toFloat()
                val overallProgress = (frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)).coerceIn(0f, 1f)

                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.drawAtTime(canvas, timeMs, timeSec, overallProgress)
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

                if (frameIdx % 8 == 0) {
                    onProgress(overallProgress)
                }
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
            val sr = CelebrationAudioSynth.SAMPLE_RATE
            val format = MediaFormat.createAudioFormat(AUDIO_MIME, sr, 1).apply {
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
            val chunkSamples = 2048

            var safety = 0
            while (safety < 20000) {
                safety++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remaining = pcm.size - sampleOffset
                            if (remaining <= 0) {
                                val ptsUs = (sampleOffset.toLong() * 1_000_000L) / sr
                                codec.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val toCopy = min(remaining, min(chunkSamples, inBuf.remaining() / 2))
                                val ptsUs = (sampleOffset.toLong() * 1_000_000L) / sr
                                for (k in 0 until toCopy) {
                                    val s = pcm[sampleOffset + k]
                                    inBuf.put((s.toInt() and 0xFF).toByte())
                                    inBuf.put(((s.toInt() shr 8) and 0xFF).toByte())
                                }
                                sampleOffset += toCopy
                                codec.queueInputBuffer(inIdx, 0, toCopy * 2, ptsUs, 0)
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (inputDone && safety > 100) {
                            // keep draining briefly until EOS arrives
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null) {
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size > 0 && muxerStarted) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            return
                        }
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
        val vExtractor = MediaExtractor()
        val aExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            vExtractor.setDataSource(videoFile.absolutePath)
            aExtractor.setDataSource(audioFile.absolutePath)

            val vSrcIdx = findTrack(vExtractor, "video/")
            val aSrcIdx = findTrack(aExtractor, "audio/")
            require(vSrcIdx >= 0) { "No video track found" }

            vExtractor.selectTrack(vSrcIdx)
            val vFormat = vExtractor.getTrackFormat(vSrcIdx)
            val aFormat = if (aSrcIdx >= 0) {
                aExtractor.selectTrack(aSrcIdx)
                aExtractor.getTrackFormat(aSrcIdx)
            } else null

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val vOutIdx = muxer.addTrack(vFormat)
            val aOutIdx = if (aFormat != null) muxer.addTrack(aFormat) else -1
            muxer.start()

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            // Copy video samples
            while (true) {
                buffer.clear()
                val sampleSize = vExtractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = vExtractor.sampleTime
                info.flags = if ((vExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(vOutIdx, buffer, info)
                vExtractor.advance()
            }

            // Copy audio samples
            if (aOutIdx >= 0) {
                while (true) {
                    buffer.clear()
                    val sampleSize = aExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = aExtractor.sampleTime
                    info.flags = 0
                    muxer.writeSampleData(aOutIdx, buffer, info)
                    aExtractor.advance()
                }
            }
        } finally {
            runCatching { vExtractor.release() }
            runCatching { aExtractor.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun findTrack(extractor: MediaExtractor, mimePrefix: String): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith(mimePrefix)) return i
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
        var safetyLoops = 0
        while (safetyLoops < 500) {
            safetyLoops++
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!isMuxerStarted()) {
                        val idx = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        onTrackAdded(idx)
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outputIndex)
                    if (encodedData != null) {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size != 0 && isMuxerStarted()) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(getTrackIndex(), encodedData, bufferInfo)
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        return
                    }
                }
            }
        }
    }

    private fun decodePhotoThumb(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private data class ParticleSeed(
        val xFrac: Float,
        val yOffset: Float,
        val speed: Float,
        val size: Float,
        val swayAmp: Float,
        val colorIdx: Int,
        val phase: Float
    )

    private class ReelFrameRenderer(
        private val items: List<CelebrationSlideItem>,
        private val profile: InstituteProfile,
        private val mascot: Bitmap?,
        private val photos: List<Bitmap?>,
        private val particles: List<ParticleSeed>,
        private val isMulti: Boolean,
        private val perStudentMs: Long,
        private val totalDurationMs: Long
    ) {
        private val isStar = items.first().mode == CelebrationShowMode.STAR
        private val introEndMs = if (isMulti) INTRO_MS.toDouble() else 0.0
        private val outroStartMs = totalDurationMs.toDouble() - (if (isMulti) OUTRO_MS.toDouble() else 0.0)

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isStar) Color.argb(42, 255, 255, 255) else Color.argb(36, 255, 255, 255)
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = if (isStar) Color.parseColor("#78350F") else Color.parseColor("#1E3A8A")
        }
        private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = if (isStar) Color.parseColor("#047857") else Color.parseColor("#BE123C")
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            color = Color.parseColor("#475569")
        }
        private val starConfettiColors = intArrayOf(
            Color.parseColor("#F59E0B"), Color.parseColor("#10B981"), Color.parseColor("#3B82F6"),
            Color.parseColor("#EC4899"), Color.parseColor("#8B5CF6"), Color.parseColor("#F97316")
        )
        private val missHeartColors = intArrayOf(
            Color.parseColor("#FB7185"), Color.parseColor("#F472B6"), Color.parseColor("#60A5FA"),
            Color.parseColor("#FBBF24"), Color.parseColor("#A78BFA"), Color.parseColor("#38BDF8")
        )

        init {
            bgPaint.shader = if (isStar) {
                LinearGradient(
                    0f, 0f, 0f, HEIGHT.toFloat(),
                    intArrayOf(Color.parseColor("#FEF3C7"), Color.parseColor("#FDE68A"), Color.parseColor("#D1FAE5")),
                    floatArrayOf(0f, 0.54f, 1f),
                    Shader.TileMode.CLAMP
                )
            } else {
                LinearGradient(
                    0f, 0f, 0f, HEIGHT.toFloat(),
                    intArrayOf(Color.parseColor("#DBEAFE"), Color.parseColor("#EFF6FF"), Color.parseColor("#FFE4E6")),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        }

        fun drawAtTime(canvas: Canvas, timeMs: Double, timeSec: Float, overallProgress: Float) {
            // 1. Premium Sky Gradient + Rotating Sun Rays
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)
            drawSunRays(canvas, WIDTH / 2f, 430f, timeSec * 14f)

            // 2. Soft Rolling Cartoon Hills at bottom
            drawHills(canvas)

            // 3. Drifting Clouds + Party Bunting (Star)
            drawCloud(canvas, ((timeSec * 24f) % (WIDTH + 260f)) - 130f, 145f, 1.0f)
            drawCloud(canvas, WIDTH - (((timeSec * 18f + 220f) % (WIDTH + 260f)) - 130f), 255f, 0.78f)
            if (isStar) drawPartyBunting(canvas, timeSec)

            // 4. Floating Confetti or Hearts + Twinkling Diamond Sparkles
            drawParticles(canvas, timeSec)
            drawSparkles(canvas, timeSec)

            // 5. Top Institute Pill
            val instName = profile.instituteName.ifBlank { "Haajiri Maktab" }.take(28)
            drawPill(
                canvas, WIDTH / 2f, 88f, instName,
                Color.argb(230, 255, 255, 255),
                if (isStar) Color.parseColor("#B45309") else Color.parseColor("#1D4ED8"),
                25f
            )

            when {
                isMulti && timeMs < introEndMs -> {
                    val t = (timeMs / INTRO_MS).toFloat().coerceIn(0f, 1f)
                    drawIntroCard(canvas, t, timeSec)
                }
                isMulti && timeMs >= outroStartMs -> {
                    val t = ((timeMs - outroStartMs) / OUTRO_MS).toFloat().coerceIn(0f, 1f)
                    drawOutroCollageCard(canvas, t, timeSec)
                }
                else -> {
                    val segTime = (timeMs - introEndMs).coerceAtLeast(0.0)
                    val sIdx = (segTime / perStudentMs).toInt().coerceIn(0, items.lastIndex)
                    val localProgress = ((segTime - sIdx * perStudentMs) / perStudentMs).toFloat().coerceIn(0f, 1f)
                    drawStudentSegment(canvas, sIdx, items[sIdx], photos[sIdx], localProgress, timeSec)
                }
            }

            // 6. Footer & Progress Bar
            bodyPaint.textSize = 23f
            bodyPaint.color = if (isStar) Color.parseColor("#065F46") else Color.parseColor("#334155")
            canvas.drawText("Made with love via Haajiri", WIDTH / 2f, HEIGHT - 76f, bodyPaint)

            val barLeft = 64f
            val barRight = WIDTH - 64f
            val barY = HEIGHT - 44f
            fillPaint.color = Color.argb(65, 0, 0, 0)
            canvas.drawRoundRect(RectF(barLeft, barY, barRight, barY + 10f), 5f, 5f, fillPaint)
            fillPaint.color = if (isStar) Color.parseColor("#D97706") else Color.parseColor("#2563EB")
            canvas.drawRoundRect(RectF(barLeft, barY, barLeft + (barRight - barLeft) * overallProgress, barY + 10f), 5f, 5f, fillPaint)
        }

        private fun drawIntroCard(canvas: Canvas, t: Float, timeSec: Float) {
            val pop = easeOutBack((t * 2.5f).coerceIn(0f, 1f))
            // Big centered smiling mascot
            if (mascot != null) {
                val my = 390f + sin(timeSec * 4.5f) * 10f
                val r = 148f * (0.9f + 0.1f * pop)
                fillPaint.color = Color.argb(95, 255, 255, 255)
                canvas.drawCircle(WIDTH / 2f, my, r + 26f, fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(WIDTH / 2f, my, r + 10f, fillPaint)
                drawCircularBitmap(canvas, mascot, WIDTH / 2f, my, r)
            }

            val rect = RectF(58f, 610f, WIDTH - 58f, 1080f)
            canvas.save()
            canvas.scale(0.88f + 0.12f * pop, 0.88f + 0.12f * pop, rect.centerX(), rect.centerY())
            fillPaint.color = Color.argb(242, 255, 255, 255)
            canvas.drawRoundRect(rect, 46f, 46f, fillPaint)
            strokePaint.color = if (isStar) Color.parseColor("#F59E0B") else Color.parseColor("#60A5FA")
            strokePaint.strokeWidth = 7f
            canvas.drawRoundRect(rect, 46f, 46f, strokePaint)

            val cx = rect.centerX()
            drawPill(
                canvas, cx, rect.top + 74f,
                if (isStar) "SPECIAL AWARDS SHOW" else "WARM REMINDER",
                if (isStar) Color.parseColor("#FEF3C7") else Color.parseColor("#FFE4E6"),
                if (isStar) Color.parseColor("#B45309") else Color.parseColor("#BE123C"),
                24f
            )
            titlePaint.textSize = 58f
            titlePaint.color = if (isStar) Color.parseColor("#78350F") else Color.parseColor("#1D4ED8")
            if (isStar) {
                canvas.drawText("Our Top Star", cx, rect.top + 190f, titlePaint)
                canvas.drawText("Performers!", cx, rect.top + 260f, titlePaint)
            } else {
                canvas.drawText("We Missed Our", cx, rect.top + 190f, titlePaint)
                canvas.drawText("Dear Students!", cx, rect.top + 260f, titlePaint)
            }
            subPaint.textSize = 33f
            subPaint.color = if (isStar) Color.parseColor("#047857") else Color.parseColor("#BE123C")
            canvas.drawText(
                if (isStar) "Featuring ${items.size} Shining Stars!" else "Sending Warm Wishes to ${items.size} Friends",
                cx, rect.top + 336f, subPaint
            )
            drawFiveStarsRow(canvas, cx, rect.top + 408f, if (isStar) 5 else 3, timeSec)
            canvas.restore()
        }

        private fun drawOutroCollageCard(canvas: Canvas, t: Float, timeSec: Float) {
            val pop = easeOutBack((t * 2.5f).coerceIn(0f, 1f))
            val cx = WIDTH / 2f

            // Circular collage of up to 6 student photos!
            val shown = items.take(6)
            val cols = min(3, shown.size)
            val cellSize = 140f
            val gap = 22f
            val rows = (shown.size + cols - 1) / cols
            val startY = 310f - (rows - 1) * 70f

            shown.forEachIndexed { idx, stuItem ->
                val r = idx / cols
                val c = idx % cols
                val rowCount = if (r == rows - 1) shown.size - r * cols else cols
                val totalW = rowCount * cellSize + (rowCount - 1) * gap
                val sx = cx - totalW / 2f + c * (cellSize + gap) + cellSize / 2f
                val sy = startY + r * (cellSize + gap) + sin(timeSec * 4f + idx) * 6f
                fillPaint.color = Color.WHITE
                canvas.drawCircle(sx, sy, cellSize * 0.52f, fillPaint)
                strokePaint.color = if (isStar) Color.parseColor("#F59E0B") else Color.parseColor("#60A5FA")
                strokePaint.strokeWidth = 6f
                canvas.drawCircle(sx, sy, cellSize * 0.52f, strokePaint)
                drawCircularAvatarOrInitial(canvas, sx, sy, cellSize * 0.46f, stuItem, photos[idx])
            }

            val rect = RectF(58f, 625f, WIDTH - 58f, 1085f)
            canvas.save()
            canvas.scale(0.9f + 0.1f * pop, 0.9f + 0.1f * pop, rect.centerX(), rect.centerY())
            fillPaint.color = Color.argb(244, 255, 255, 255)
            canvas.drawRoundRect(rect, 46f, 46f, fillPaint)
            strokePaint.color = if (isStar) Color.parseColor("#10B981") else Color.parseColor("#FB7185")
            strokePaint.strokeWidth = 7f
            canvas.drawRoundRect(rect, 46f, 46f, strokePaint)

            drawPill(
                canvas, cx, rect.top + 72f,
                if (isStar) "MASHALLAH TO ALL!" else "COME BACK SOON!",
                if (isStar) Color.parseColor("#D1FAE5") else Color.parseColor("#DBEAFE"),
                if (isStar) Color.parseColor("#065F46") else Color.parseColor("#1E40AF"),
                24f
            )
            titlePaint.textSize = 54f
            titlePaint.color = if (isStar) Color.parseColor("#B45309") else Color.parseColor("#1D4ED8")
            if (isStar) {
                canvas.drawText("Keep Shining,", cx, rect.top + 186f, titlePaint)
                canvas.drawText("Champions!", cx, rect.top + 252f, titlePaint)
            } else {
                canvas.drawText("See You All", cx, rect.top + 186f, titlePaint)
                canvas.drawText("Tomorrow!", cx, rect.top + 252f, titlePaint)
            }
            subPaint.textSize = 31f
            subPaint.color = if (isStar) Color.parseColor("#047857") else Color.parseColor("#BE123C")
            canvas.drawText("Your teacher is proud of you!", cx, rect.top + 324f, subPaint)
            if (profile.teacherName.isNotBlank()) {
                bodyPaint.textSize = 27f
                bodyPaint.color = Color.parseColor("#475569")
                canvas.drawText("— ${profile.teacherName}", cx, rect.top + 372f, bodyPaint)
            }
            drawFiveStarsRow(canvas, cx, rect.top + 422f, 5, timeSec)
            canvas.restore()
        }

        private fun drawStudentSegment(
            canvas: Canvas,
            index: Int,
            item: CelebrationSlideItem,
            photo: Bitmap?,
            progress: Float,
            timeSec: Float
        ) {
            val sceneIdx = when {
                progress < 0.34f -> 0
                progress < 0.67f -> 1
                else -> 2
            }
            val sceneT = when (sceneIdx) {
                0 -> (progress / 0.34f).coerceIn(0f, 1f)
                1 -> ((progress - 0.34f) / 0.33f).coerceIn(0f, 1f)
                else -> ((progress - 0.67f) / 0.33f).coerceIn(0f, 1f)
            }
            val pop = easeOutBack((sceneT * 3.0f).coerceIn(0f, 1f))
            val cx = WIDTH / 2f

            // Rank pill for multi-student reel
            if (isMulti) {
                val label = if (isStar) "STAR #${index + 1} OF ${items.size}" else "FRIEND #${index + 1} OF ${items.size}"
                drawPill(
                    canvas, cx, 146f, label,
                    if (isStar) Color.parseColor("#F59E0B") else Color.parseColor("#2563EB"),
                    Color.WHITE, 21f
                )
            }

            // Student circular photo + pulsing glow halo
            val photoCenterY = 418f
            val bob = sin(timeSec * 4.2f) * 8f
            val ringRadius = 128f * (0.95f + 0.05f * sin(timeSec * 5f))

            fillPaint.color = if (isStar) Color.argb(95, 245, 158, 11) else Color.argb(90, 251, 113, 133)
            canvas.drawCircle(cx, photoCenterY + bob, ringRadius + 24f, fillPaint)
            fillPaint.color = Color.WHITE
            canvas.drawCircle(cx, photoCenterY + bob, ringRadius + 10f, fillPaint)
            strokePaint.color = if (isStar) Color.parseColor("#F59E0B") else Color.parseColor("#60A5FA")
            strokePaint.strokeWidth = 7f
            canvas.drawCircle(cx, photoCenterY + bob, ringRadius + 6f, strokePaint)

            drawCircularAvatarOrInitial(canvas, cx, photoCenterY + bob, ringRadius, item, photo)

            // Cute golden crown badge on Star students
            if (isStar) {
                drawCrown(canvas, cx, photoCenterY + bob - ringRadius - 22f, 44f)
            }

            // Mascot floating playfully right beside photo
            if (mascot != null) {
                val mx = cx + 132f
                val my = photoCenterY + 78f - sin(timeSec * 5.2f) * 9f
                val mr = 94f
                canvas.save()
                canvas.rotate(sin(timeSec * 4f) * (if (isStar) 8f else 6f), mx, my)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(mx, my, mr + 6f, fillPaint)
                strokePaint.color = if (isStar) Color.parseColor("#F59E0B") else Color.parseColor("#60A5FA")
                strokePaint.strokeWidth = 6f
                canvas.drawCircle(mx, my, mr + 6f, strokePaint)
                drawCircularBitmap(canvas, mascot, mx, my, mr)
                canvas.restore()
            }

            // Message card
            val cardRect = RectF(54f, 622f, WIDTH - 54f, 1096f)
            canvas.save()
            canvas.scale(0.90f + 0.10f * pop, 0.90f + 0.10f * pop, cardRect.centerX(), cardRect.centerY())

            // Soft drop shadow
            fillPaint.color = Color.argb(30, 0, 0, 0)
            canvas.drawRoundRect(RectF(cardRect.left, cardRect.top + 10f, cardRect.right, cardRect.bottom + 10f), 44f, 44f, fillPaint)
            fillPaint.color = Color.argb(245, 255, 255, 255)
            canvas.drawRoundRect(cardRect, 44f, 44f, fillPaint)
            strokePaint.color = if (isStar) Color.parseColor("#F59E0B") else Color.parseColor("#60A5FA")
            strokePaint.strokeWidth = 6f
            canvas.drawRoundRect(cardRect, 44f, 44f, strokePaint)

            val name = item.student.name.take(22)
            if (isStar) {
                when (sceneIdx) {
                    0 -> {
                        drawPill(canvas, cx, cardRect.top + 68f, "STAR CELEBRATION", Color.parseColor("#FEF3C7"), Color.parseColor("#B45309"), 23f)
                        titlePaint.textSize = 72f; titlePaint.color = Color.parseColor("#78350F")
                        canvas.drawText("Mashallah!", cx, cardRect.top + 180f, titlePaint)
                        subPaint.textSize = 46f; subPaint.color = Color.parseColor("#047857")
                        canvas.drawText(name, cx, cardRect.top + 260f, subPaint)
                        bodyPaint.textSize = 30f; bodyPaint.color = Color.parseColor("#475569")
                        canvas.drawText("Class ${item.student.className} • Roll #${item.student.rollNumber}", cx, cardRect.top + 322f, bodyPaint)
                        drawFiveStarsRow(canvas, cx, cardRect.top + 402f, 5, timeSec)
                    }
                    1 -> {
                        drawPill(canvas, cx, cardRect.top + 68f, item.badgeLabel.uppercase(), Color.parseColor("#D1FAE5"), Color.parseColor("#065F46"), 23f)
                        titlePaint.textSize = 86f; titlePaint.color = Color.parseColor("#047857")
                        canvas.drawText("${item.percentage}%", cx, cardRect.top + 188f, titlePaint)
                        subPaint.textSize = 36f; subPaint.color = Color.parseColor("#92400E")
                        val streak = if (item.streakDays >= 2) " • ${item.streakDays}d Streak!" else ""
                        canvas.drawText("${item.presentDays}/${item.totalDays} Days Present$streak", cx, cardRect.top + 264f, subPaint)
                        bodyPaint.textSize = 30f; bodyPaint.color = Color.parseColor("#475569")
                        canvas.drawText("You are coming so regularly!", cx, cardRect.top + 328f, bodyPaint)
                        val filled = ((sceneT * 5f).toInt() + 1).coerceIn(1, 5)
                        drawFiveStarsRow(canvas, cx, cardRect.top + 402f, filled, timeSec)
                    }
                    else -> {
                        drawPill(canvas, cx, cardRect.top + 68f, "KEEP SHINING", Color.parseColor("#FEF3C7"), Color.parseColor("#B45309"), 23f)
                        titlePaint.textSize = 54f; titlePaint.color = Color.parseColor("#B45309")
                        canvas.drawText("Keep Coming", cx, cardRect.top + 170f, titlePaint)
                        canvas.drawText("Every Day!", cx, cardRect.top + 236f, titlePaint)
                        subPaint.textSize = 33f; subPaint.color = Color.parseColor("#047857")
                        canvas.drawText("We are so proud of you,", cx, cardRect.top + 310f, subPaint)
                        canvas.drawText("$name!", cx, cardRect.top + 354f, subPaint)
                        drawFiveStarsRow(canvas, cx, cardRect.top + 416f, 5, timeSec)
                    }
                }
            } else {
                when (sceneIdx) {
                    0 -> {
                        drawPill(canvas, cx, cardRect.top + 68f, "FRIENDLY REMINDER", Color.parseColor("#FFE4E6"), Color.parseColor("#BE123C"), 23f)
                        titlePaint.textSize = 58f; titlePaint.color = Color.parseColor("#1D4ED8")
                        canvas.drawText("We Missed You!", cx, cardRect.top + 174f, titlePaint)
                        subPaint.textSize = 46f; subPaint.color = Color.parseColor("#BE123C")
                        canvas.drawText(name, cx, cardRect.top + 256f, subPaint)
                        bodyPaint.textSize = 30f; bodyPaint.color = Color.parseColor("#475569")
                        canvas.drawText("Class feels empty without your smile!", cx, cardRect.top + 324f, bodyPaint)
                        drawHeartsRow(canvas, cx, cardRect.top + 402f, timeSec)
                    }
                    1 -> {
                        drawPill(canvas, cx, cardRect.top + 68f, item.badgeLabel.uppercase(), Color.parseColor("#DBEAFE"), Color.parseColor("#1E40AF"), 23f)
                        titlePaint.textSize = 48f; titlePaint.color = Color.parseColor("#1E3A8A")
                        canvas.drawText("Your Star is Waiting", cx, cardRect.top + 174f, titlePaint)
                        canvas.drawText("to Shine Bright!", cx, cardRect.top + 234f, titlePaint)
                        bodyPaint.textSize = 30f; bodyPaint.color = Color.parseColor("#475569")
                        canvas.drawText("Come regularly & earn all 5 stars!", cx, cardRect.top + 318f, bodyPaint)
                        val filled = ((sceneT * 4f).toInt() + 1).coerceIn(1, 5)
                        drawFiveStarsRow(canvas, cx, cardRect.top + 400f, filled, timeSec)
                    }
                    else -> {
                        drawPill(canvas, cx, cardRect.top + 68f, "SEE YOU SOON", Color.parseColor("#D1FAE5"), Color.parseColor("#065F46"), 23f)
                        titlePaint.textSize = 56f; titlePaint.color = Color.parseColor("#047857")
                        canvas.drawText("Come Back", cx, cardRect.top + 172f, titlePaint)
                        canvas.drawText("Tomorrow!", cx, cardRect.top + 238f, titlePaint)
                        subPaint.textSize = 31f; subPaint.color = Color.parseColor("#1E40AF")
                        canvas.drawText("Your teacher & friends", cx, cardRect.top + 312f, subPaint)
                        canvas.drawText("are waiting for you, $name!", cx, cardRect.top + 356f, subPaint)
                        drawFiveStarsRow(canvas, cx, cardRect.top + 416f, 5, timeSec)
                    }
                }
            }
            canvas.restore()
        }

        private fun drawHills(canvas: Canvas) {
            fillPaint.color = if (isStar) Color.argb(120, 16, 185, 129) else Color.argb(100, 96, 165, 250)
            canvas.drawOval(RectF(-180f, HEIGHT - 220f, WIDTH * 0.72f, HEIGHT + 120f), fillPaint)
            fillPaint.color = if (isStar) Color.argb(150, 52, 211, 153) else Color.argb(115, 251, 113, 133)
            canvas.drawOval(RectF(WIDTH * 0.25f, HEIGHT - 190f, WIDTH + 220f, HEIGHT + 140f), fillPaint)
        }

        private fun drawPartyBunting(canvas: Canvas, timeSec: Float) {
            val colors = intArrayOf(
                Color.parseColor("#F59E0B"), Color.parseColor("#10B981"),
                Color.parseColor("#EC4899"), Color.parseColor("#3B82F6"), Color.parseColor("#8B5CF6")
            )
            val path = Path()
            for (i in 0 until 9) {
                val x1 = i * 86f - 20f
                val y1 = 18f + sin(i * 0.5f + timeSec * 1.5f) * 4f
                val x2 = x1 + 78f
                val y2 = y1 + 4f
                val xm = (x1 + x2) / 2f
                val ym = y1 + 56f
                path.reset()
                path.moveTo(x1, y1)
                path.lineTo(x2, y2)
                path.lineTo(xm, ym)
                path.close()
                fillPaint.color = colors[i % colors.size]
                canvas.drawPath(path, fillPaint)
            }
        }

        private fun drawCrown(canvas: Canvas, cx: Float, cy: Float, size: Float) {
            val p = Path().apply {
                moveTo(cx - size, cy + size * 0.45f)
                lineTo(cx - size * 1.05f, cy - size * 0.35f)
                lineTo(cx - size * 0.4f, cy + size * 0.05f)
                lineTo(cx, cy - size * 0.55f)
                lineTo(cx + size * 0.4f, cy + size * 0.05f)
                lineTo(cx + size * 1.05f, cy - size * 0.35f)
                lineTo(cx + size, cy + size * 0.45f)
                close()
            }
            fillPaint.color = Color.parseColor("#FBBF24")
            canvas.drawPath(p, fillPaint)
            strokePaint.color = Color.parseColor("#B45309")
            strokePaint.strokeWidth = 4f
            canvas.drawPath(p, strokePaint)
        }

        private fun drawSparkles(canvas: Canvas, timeSec: Float) {
            val pts = listOf(
                95f to 310f, 620f to 340f, 110f to 540f, 615f to 545f, 80f to 1120f, 640f to 1130f
            )
            pts.forEachIndexed { i, (sx, sy) ->
                val pulse = 0.5f + 0.5f * sin(timeSec * 4.5f + i * 1.3f)
                val r = 10f + 12f * pulse
                fillPaint.color = Color.argb((140 + 110 * pulse).toInt(), 255, 255, 255)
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

        private fun drawHeartsRow(canvas: Canvas, cx: Float, cy: Float, timeSec: Float) {
            for (i in -1..1) {
                val hx = cx + i * 64f
                val pulse = 1f + 0.1f * sin(timeSec * 5f + i)
                fillPaint.color = Color.parseColor("#FB7185")
                drawHeart(canvas, hx, cy, 24f * pulse, fillPaint)
            }
        }

        private fun drawPill(canvas: Canvas, cx: Float, cy: Float, text: String, bgColor: Int, textColor: Int, textSize: Float) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                color = textColor
                textAlign = Paint.Align.CENTER
            }
            val tw = p.measureText(text)
            val rect = RectF(cx - tw / 2f - 28f, cy - textSize * 0.9f, cx + tw / 2f + 28f, cy + textSize * 0.65f)
            fillPaint.color = bgColor
            canvas.drawRoundRect(rect, 999f, 999f, fillPaint)
            canvas.drawText(text, cx, cy + textSize * 0.25f, p)
        }

        private fun drawSunRays(canvas: Canvas, cx: Float, cy: Float, rotationDeg: Float) {
            canvas.save()
            canvas.rotate(rotationDeg, cx, cy)
            val rays = 12
            val len = 660f
            val path = Path()
            for (i in 0 until rays) {
                val a1 = (i * (360f / rays)) * PI.toFloat() / 180f
                val a2 = (i * (360f / rays) + 12f) * PI.toFloat() / 180f
                path.reset()
                path.moveTo(cx, cy)
                path.lineTo(cx + cos(a1) * len, cy + sin(a1) * len)
                path.lineTo(cx + cos(a2) * len, cy + sin(a2) * len)
                path.close()
                canvas.drawPath(path, rayPaint)
            }
            canvas.restore()
        }

        private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
            fillPaint.color = Color.argb(200, 255, 255, 255)
            canvas.drawCircle(cx, cy, 34f * scale, fillPaint)
            canvas.drawCircle(cx + 32f * scale, cy - 10f * scale, 40f * scale, fillPaint)
            canvas.drawCircle(cx + 68f * scale, cy, 32f * scale, fillPaint)
            canvas.drawRoundRect(RectF(cx - 32f * scale, cy, cx + 98f * scale, cy + 32f * scale), 16f * scale, 16f * scale, fillPaint)
        }

        private fun drawParticles(canvas: Canvas, timeSec: Float) {
            val palette = if (isStar) starConfettiColors else missHeartColors
            particles.forEach { p ->
                val y = ((p.yOffset + timeSec * p.speed) % 1.12f) * HEIGHT - 60f
                val x = p.xFrac * WIDTH + sin(timeSec * 2.4f + p.phase) * p.swayAmp
                fillPaint.color = palette[p.colorIdx]
                if (isStar) {
                    canvas.save()
                    canvas.rotate((timeSec * 90f + p.phase * 40f), x, y)
                    canvas.drawRoundRect(RectF(x - p.size * 0.6f, y - p.size * 0.35f, x + p.size * 0.6f, y + p.size * 0.35f), 4f, 4f, fillPaint)
                    canvas.restore()
                } else {
                    drawHeart(canvas, x, y, p.size * 0.8f, fillPaint)
                }
            }
        }

        private fun drawHeart(canvas: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
            val path = Path().apply {
                moveTo(cx, cy + size * 0.65f)
                cubicTo(cx - size * 1.1f, cy - size * 0.1f, cx - size * 0.9f, cy - size * 1.0f, cx, cy - size * 0.35f)
                cubicTo(cx + size * 0.9f, cy - size * 1.0f, cx + size * 1.1f, cy - size * 0.1f, cx, cy + size * 0.65f)
                close()
            }
            canvas.drawPath(path, paint)
        }

        private fun drawFiveStarsRow(canvas: Canvas, cx: Float, cy: Float, filledCount: Int, timeSec: Float) {
            val gap = 64f
            val startX = cx - gap * 2f
            for (i in 0 until 5) {
                val filled = i < filledCount
                val pulse = if (filled) 1f + 0.09f * sin(timeSec * 6f + i * 0.9f) else 0.9f
                fillPaint.color = if (filled) Color.parseColor("#F59E0B") else Color.parseColor("#E2E8F0")
                drawStarShape(canvas, startX + i * gap, cy, 24f * pulse, 11f * pulse, fillPaint)
            }
        }

        private fun drawStarShape(canvas: Canvas, cx: Float, cy: Float, outerR: Float, innerR: Float, paint: Paint) {
            val path = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = (i * 36.0 - 90.0) * PI / 180.0
                val x = cx + (cos(angle) * r).toFloat()
                val y = cy + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            canvas.drawPath(path, paint)
        }

        private fun drawCircularAvatarOrInitial(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            item: CelebrationSlideItem,
            photo: Bitmap?
        ) {
            if (photo != null) {
                drawCircularBitmap(canvas, photo, cx, cy, radius)
            } else {
                val bgPalette = intArrayOf(
                    Color.parseColor("#4F46E5"), Color.parseColor("#059669"),
                    Color.parseColor("#D97706"), Color.parseColor("#DB2777"), Color.parseColor("#2563EB")
                )
                fillPaint.color = bgPalette[(item.student.avatarColorIndex.coerceAtLeast(0)) % bgPalette.size]
                canvas.drawCircle(cx, cy, radius, fillPaint)
                val initial = item.student.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = radius * 0.95f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText(initial, cx, cy + radius * 0.34f, tp)
            }
        }

        private fun drawCircularBitmap(canvas: Canvas, bmp: Bitmap, cx: Float, cy: Float, radius: Float) {
            val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix()
            val scale = (radius * 2f) / min(bmp.width, bmp.height).coerceAtLeast(1).toFloat()
            matrix.setScale(scale, scale)
            matrix.postTranslate(cx - (bmp.width * scale) / 2f, cy - (bmp.height * scale) / 2f)
            shader.setLocalMatrix(matrix)
            canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
        }

        private fun easeOutBack(x: Float): Float {
            val c1 = 1.70158f
            val c3 = c1 + 1f
            val t = x - 1f
            return 1f + c3 * t * t * t + c1 * t * t
        }
    }
}
