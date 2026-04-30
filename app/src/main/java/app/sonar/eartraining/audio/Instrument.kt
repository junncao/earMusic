package app.sonar.eartraining.audio

/**
 * Render a note (or chord) into a mono PCM16 buffer at [sampleRate].
 *
 * Implementations are pure functions — no Android APIs — so they can be unit-tested
 * and replaced by a SoundFont/sampler implementation later without touching the
 * playback layer (see [ToneSynthesizer]).
 */
interface Instrument {
    val sampleRate: Int

    /** Render a single note. velocity ∈ [0, 1]. */
    fun renderNote(midiNote: Int, durationMs: Int, velocity: Float = 0.7f): FloatArray

    /**
     * Render multiple notes sounding together (chord). Default impl sums per-voice
     * outputs and applies √N pre-normalisation; override for engines that handle
     * polyphony natively.
     */
    fun renderChord(midiNotes: List<Int>, durationMs: Int, velocity: Float = 0.55f): FloatArray {
        if (midiNotes.isEmpty()) return FloatArray(0)
        val n = (sampleRate.toLong() * durationMs / 1000L).toInt().coerceAtLeast(1)
        val mix = FloatArray(n)
        val voiceGain = 1f / kotlin.math.sqrt(midiNotes.size.toFloat())
        for (note in midiNotes) {
            val v = renderNote(note, durationMs, velocity)
            val len = minOf(v.size, n)
            for (i in 0 until len) mix[i] += v[i] * voiceGain
        }
        return mix
    }
}

/** Convert a normalised [-1, 1] float buffer to PCM16 with soft clipping. */
fun FloatArray.toPcm16(): ShortArray = ShortArray(size) { i ->
    val v = softClip(this[i])
    (v * Short.MAX_VALUE).toInt().toShort()
}

private fun softClip(x: Float): Float {
    // tanh-style soft saturator — protects against momentary overs without
    // the harshness of hard clipping.
    val a = x.coerceIn(-1.5f, 1.5f)
    return a - (a * a * a) / 3f
}
