package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates real, pleasant, loopable ambient polyphonic WAV files inside app storage for
 * bundled sample tracks so ExoPlayer + MediaSessionService play real offline audio with
 * zero broken URLs or restricted streams.
 */
class SampleAudioGenerator(private val context: Context) {

    private val samplesDir: File by lazy {
        File(context.filesDir, "samples").apply { if (!exists()) mkdirs() }
    }

    suspend fun ensureSampleFile(songId: String, synthSeed: Int, durationSeconds: Int = 24): Pair<String, Long> =
        withContext(Dispatchers.IO) {
            val target = File(samplesDir, "${songId}.wav")
            if (target.exists() && target.length() > 44L) {
                return@withContext Uri.fromFile(target).toString() to target.length()
            }

            val sampleRate = 22_050
            val totalSamples = sampleRate * durationSeconds
            val dataSize = totalSamples * 2 // 16-bit mono PCM

            // Curated lush chord progressions (minor 9th / major 7th ambient voicings)
            val progressions = listOf(
                // Emerald Static (Dm9 - Bbmaj7 - Gm9 - Am7)
                listOf(
                    doubleArrayOf(146.83, 220.00, 261.63, 329.63),
                    doubleArrayOf(116.54, 174.61, 220.00, 293.66),
                    doubleArrayOf(196.00, 233.08, 293.66, 349.23),
                    doubleArrayOf(110.00, 164.81, 196.00, 261.63),
                ),
                // Amber Groove (Fmaj7 - Em7 - Dm9 - Cmaj7)
                listOf(
                    doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                    doubleArrayOf(164.81, 196.00, 246.94, 293.66),
                    doubleArrayOf(146.83, 220.00, 261.63, 329.63),
                    doubleArrayOf(130.81, 196.00, 246.94, 329.63),
                ),
                // Northern Drift (Cmaj9 - Am9 - Fmaj9 - G6)
                listOf(
                    doubleArrayOf(130.81, 196.00, 246.94, 293.66),
                    doubleArrayOf(110.00, 164.81, 246.94, 261.63),
                    doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                    doubleArrayOf(196.00, 246.94, 293.66, 329.63),
                ),
                // Obsidian Pulse (Em9 - Cmaj7 - Am7 - Bm7)
                listOf(
                    doubleArrayOf(164.81, 196.00, 246.94, 369.99),
                    doubleArrayOf(130.81, 196.00, 246.94, 329.63),
                    doubleArrayOf(110.00, 164.81, 196.00, 261.63),
                    doubleArrayOf(123.47, 185.00, 220.00, 293.66),
                ),
            )

            val chordSet = progressions[synthSeed.mod(progressions.size)]
            val chordLenSamples = totalSamples / chordSet.size
            val transpose = when (synthSeed % 3) {
                1 -> 1.059463 // +1 semitone
                2 -> 0.943874 // -1 semitone
                else -> 1.0
            }

            val pcmBytes = ByteArray(dataSize)
            val buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)

            for (i in 0 until totalSamples) {
                val chordIdx = (i / chordLenSamples).coerceAtMost(chordSet.lastIndex)
                val posInChord = i % chordLenSamples
                val chordProgress = posInChord.toDouble() / chordLenSamples.toDouble()

                // Smooth pad attack & release envelope
                val attack = (posInChord.toDouble() / (sampleRate * 0.8)).coerceAtMost(1.0)
                val release = ((chordLenSamples - posInChord).toDouble() / (sampleRate * 0.9)).coerceAtMost(1.0)
                val env = (attack * release).coerceIn(0.0, 1.0)

                val t = i.toDouble() / sampleRate.toDouble()
                val lfo = 0.82 + 0.18 * sin(2.0 * PI * 0.35 * t)

                val freqs = chordSet[chordIdx]
                var sample = 0.0
                for (n in freqs.indices) {
                    val f = freqs[n] * transpose
                    val detune = 1.0 + (n - 1.5) * 0.0018
                    sample += sin(2.0 * PI * f * t) * 0.18
                    sample += sin(2.0 * PI * f * detune * t) * 0.09
                }

                // Gentle bell-like harmonic arpeggio accent
                val arpNoteIdx = ((chordProgress * 4.0).toInt()).coerceIn(0, freqs.lastIndex)
                val arpPhase = (chordProgress * 4.0) - arpNoteIdx
                val arpEnv = (1.0 - arpPhase).let { it * it }
                val arpFreq = freqs[arpNoteIdx] * transpose * 2.0
                sample += sin(2.0 * PI * arpFreq * t) * arpEnv * 0.075

                // Subtle deep sub pulse
                val subEnv = (1.0 - ((t * 1.0) % 1.0)).let { it * it * it }
                sample += sin(2.0 * PI * (freqs[0] * transpose * 0.5) * t) * (0.14 + 0.08 * subEnv)

                // Soft overall fade in/out for seamless looping
                val globalFadeIn = (i.toDouble() / (sampleRate * 0.25)).coerceAtMost(1.0)
                val globalFadeOut = ((totalSamples - i).toDouble() / (sampleRate * 0.25)).coerceAtMost(1.0)
                val finalSample = (sample * env * lfo * globalFadeIn * globalFadeOut)
                    .coerceIn(-0.92, 0.92)

                buffer.putShort((finalSample * Short.MAX_VALUE).toInt().toShort())
            }

            FileOutputStream(target).use { out ->
                out.write(buildWavHeader(dataSize, sampleRate, channels = 1, bitsPerSample = 16))
                out.write(pcmBytes)
            }

            Uri.fromFile(target).toString() to target.length()
        }

    private fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)
        return header.array()
    }
}
