package app.sonar.eartraining.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import app.sonar.eartraining.domain.music.Midi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max

/**
 * A synthesiser using a modal piano model.
 *
 * Uses [PianoSynth] for per-note rendering with proper inharmonic partials,
 * per-partial decay, and hammer transients. Chords are rendered with
 * gain normalisation to avoid clipping when multiple notes overlap.
 */
class ToneSynthesizer(
    private val sampleRate: Int = 44_100,
    instrumentType: InstrumentType = InstrumentType.PIANO,
) {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var currentJob: Job? = null

    // Instrument instance reused for all notes.
    private val piano = PianoSynth(sampleRate, instrumentType)

    fun stop() {
        currentJob?.cancel()
        currentJob = null
    }

    /** Plays a single MIDI note for [durationMs]. */
    fun playNote(midi: Midi, durationMs: Int = 600, velocity: Float = 0.7f): Job {
        return playFrequencies(listOf(midi.frequencyHz.toFloat()), durationMs, velocity)
    }

    /** Plays a list of notes simultaneously (a chord). */
    fun playChord(notes: List<Midi>, durationMs: Int = 1200, velocity: Float = 0.55f): Job {
        if (notes.isEmpty()) return scope.launch { /* no-op */ }
        val freqs = notes.map { it.frequencyHz.toFloat() }
        return playFrequencies(freqs, durationMs, velocity)
    }

    /**
     * Plays a sequence of (note, durationMs) pairs in order with optional gap.
     * The returned Job lets the caller cancel mid-sequence.
     */
    fun playSequence(
        notes: List<Pair<Midi, Int>>,
        gapMs: Int = 30,
        velocity: Float = 0.7f,
    ): Job {
        stop()
        val job = scope.launch {
            for ((midi, dur) in notes) {
                if (!isActive) break
                playFrequencies(listOf(midi.frequencyHz.toFloat()), dur, velocity).join()
                if (gapMs > 0) delay(gapMs.toLong())
            }
        }
        currentJob = job
        return job
    }

    private fun playFrequencies(freqs: List<Float>, durationMs: Int, velocity: Float): Job {
        val job = scope.launch {
            withContext(Dispatchers.Default) {
                renderAndPlay(freqs, durationMs, velocity)
            }
        }
        if (currentJob == null || currentJob?.isActive != true) currentJob = job
        return job
    }

    private fun renderAndPlay(freqs: List<Float>, durationMs: Int, velocity: Float) {
        // Render each MIDI note independently using PianoSynth.
        val notes = freqs.map { hzToMidi(it.toDouble()) }
        val rendered = notes.map { piano.renderNote(it, durationMs, velocity) }

        val totalSamples = rendered.firstOrNull()?.size ?: 0
        if (totalSamples == 0) return

        // Mix all notes together with normalisation.
        val mixed = FloatArray(totalSamples)
        for (note in rendered) {
            for (i in note.indices) {
                mixed[i] += note[i]
            }
        }

        // Find peak and normalise to prevent clipping.
        var peak = 0f
        for (i in mixed.indices) {
            peak = max(peak, abs(mixed[i]))
        }
        val normGain = if (peak > 1.0f) 0.9f / peak else 1.0f

        // Convert to PCM16.
        val buf = ShortArray(totalSamples)
        for (i in buf.indices) {
            val v = (mixed[i] * normGain).coerceIn(-1f, 1f)
            buf[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(buf.size * 2)
            .build()

        track.write(buf, 0, buf.size)
        track.play()
        // Block this dispatcher thread until playback ends, then release.
        val playMs = (durationMs.toLong() + 50L)
        try {
            Thread.sleep(playMs)
        } catch (_: InterruptedException) {
            // ignore
        } finally {
            try { track.stop() } catch (_: IllegalStateException) {}
            track.release()
        }
    }

    @Suppress("unused")
    private fun computeMinBufferSize(): Int = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(2048)

    @Suppress("unused")
    private val streamType = AudioManager.STREAM_MUSIC // reserved for future streaming mode

    /** Convert frequency Hz to MIDI note number (rounded to nearest int). */
    private fun hzToMidi(hz: Double): Int {
        if (hz <= 0) return 60 // Default to middle C if invalid
        val midi = 69 + 12 * (Math.log(hz / 440.0) / Math.log(2.0))
        return midi.toInt().coerceIn(21, 108) // Clamp to standard piano range
    }
}
