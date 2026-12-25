package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Authentic Indo-Pak Noorani Qaida typography (FULL real Arabic TTFs — NOT Latin subsets!).
 * - ArabicFont: Scheherazade New Regular & Bold (exact tall harakat & Indo-Pak U+06E1 Jazm!)
 * - UrduFont: Noto Nastaliq Urdu (matches printed Mau UP Qaida headings & footnotes!)
 * - IMPORTANT: Never apply per-diacritic SpanStyle runs on Arabic text, as that breaks
 *   HarfBuzz shaping and detaches Zabar/Zer/Pesh/Jazm. Always draw pure unbroken black ink!
 */
object QaidaDesign {
    val ArabicFont = FontFamily(
        Font(R.font.scheherazade_new, FontWeight.Normal),
        Font(R.font.scheherazade_new_bold, FontWeight.Bold)
    )
    val UrduFont = FontFamily(
        Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
        Font(R.font.noto_nastaliq_urdu, FontWeight.Bold)
    )

    // Authentic Printed Qaida Book Colors (Pure Black Ink on Crisp White Paper)
    val PaperBg = Color(0xFFF5F2EA)
    val PageWhite = Color(0xFFFFFFFF)
    val InkBlack = Color(0xFF000000)
    val InkCharcoal = Color(0xFF1F2937)
    val FrameBlack = Color(0xFF1E293B)
    val EmeraldDeep = Color(0xFF065F46)
    val EmeraldMid = Color(0xFF047857)
    val GoldAccent = Color(0xFFB45309)
    val GoldSoft = Color(0xFFFEF3C7)
    val RuleLine = Color(0xFF334155)

    // Cache converted Indo-Pak strings so scrolling 1000+ cards is zero-allocation fast
    private val scriptCache = HashMap<String, String>(512)

    /**
     * Converts standard Arabic characters into authentic Mau (UP) Indo-Pak Qaida print:
     * - Arabic Kaaf (ك U+0643)  -> Indo-Pak Kaaf (ک U+06A9)
     * - Arabic Alef Maksura (ى U+0649) -> Indo-Pak Yaa (ی U+06CC)
     * - Round Arabic Sukoon (ْ U+0652) -> Authentic Indian Qaida Jazm (ۡ U+06E1)
     */
    fun toQaidaPrintScript(raw: String): String {
        scriptCache[raw]?.let { return it }
        val sb = StringBuilder(raw.length)
        for (i in raw.indices) {
            val ch = raw[i]
            val mapped = when (ch) {
                '\u0643' -> '\u06A9' // ك -> ک
                '\u0649' -> '\u06CC' // ى -> ی
                '\u0652' -> '\u06E1' // ْ -> ۡ (authentic Indian/Mau UP Jazm!)
                else -> ch
            }
            sb.append(mapped)
        }
        val out = sb.toString()
        if (scriptCache.size < 1500) scriptCache[raw] = out
        return out
    }
}

/**
 * Lightweight, pre-synthesized, zero-lag chime player on a single background executor.
 */
object QaidaFastChime {
    private const val SR = 22050
    private val notes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
    private val executor = Executors.newSingleThreadExecutor()

    private val cachedBuffers: List<ShortArray> by lazy {
        notes.map { freq ->
            val len = (SR * 0.22).toInt()
            ShortArray(len) { i ->
                val t = i.toDouble() / SR
                val env = (1.0 - exp(-t * 140.0)) * exp(-t * 11.0)
                val wave = (sin(2.0 * PI * freq * t) * 0.8 + sin(4.0 * PI * freq * t) * 0.2) * env * 0.22
                (wave * Short.MAX_VALUE).toInt().toShort()
            }
        }
    }

    @Volatile
    private var lastTrack: AudioTrack? = null

    fun play(seed: Int) {
        executor.execute {
            try {
                lastTrack?.let {
                    runCatching { it.stop() }
                    runCatching { it.release() }
                }
                val buf = cachedBuffers[seed.coerceAtLeast(0) % cachedBuffers.size]
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buf.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buf, 0, buf.size)
                track.play()
                lastTrack = track
            } catch (_: Exception) {
                // silent fallback
            }
        }
    }

    fun release() {
        executor.execute {
            lastTrack?.let {
                runCatching { it.stop() }
                runCatching { it.release() }
                lastTrack = null
            }
        }
    }
}
