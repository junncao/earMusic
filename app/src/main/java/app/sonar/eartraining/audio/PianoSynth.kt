package app.sonar.eartraining.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Instrument type with preset parameters for different timbres. */
enum class InstrumentType {
    /** Standard piano with full hammer transient and inharmonicity. */
    PIANO,

    /** Mellow piano - softer attack, less brightness. */
    SOFT,

    /** Bright piano - more harmonics, sharper attack. */
    BRIGHT,

    /** Organ-like - sustained tone, no hammer transient, pure harmonics. */
    ORGAN,

    /** Simple sine wave - pure tone, minimal harmonics. */
    SINE,
}

/**
 * A modal-additive synthesiser supporting multiple instrument types.
 *
 * The piano model includes:
 *   1. **Inharmonic partials** — partial n is at frequency n·f₀·√(1 + B·n²)
 *   2. **Per-partial decay** — high partials decay faster than the fundamental
 *   3. **Hammer transient** — a brief, band-limited noise burst at strike
 *
 * Other instrument types modify these parameters for different timbres.
 */
class PianoSynth(
    override val sampleRate: Int = 44_100,
    private val type: InstrumentType = InstrumentType.PIANO,
) : Instrument {

    /** Random seed kept stable per-process so identical input yields identical output. */
    private val rand = kotlin.random.Random(0xEA45EEDL)

    override fun renderNote(midiNote: Int, durationMs: Int, velocity: Float): FloatArray {
        val n = (sampleRate.toLong() * durationMs / 1000L).toInt().coerceAtLeast(1)
        val out = FloatArray(n)

        val v = velocity.coerceIn(0.05f, 1f)
        val freq = midiToHz(midiNote)
        if (freq <= 0.0 || freq > sampleRate / 2.0) return out

        // --- Instrument type parameters -------------------------------------------
        val params = when (type) {
            InstrumentType.PIANO -> InstrumentParams(
                inharmonicityBase = 4e-5,
                maxPartials = 18,
                tau1Base = 6.0,
                tau1Exp = 0.78,
                brightnessBase = 0.7f,
                brightnessVel = 0.6f,
                hasTransient = true,
                attackMs = 4,
                releaseMs = 80,
                pitchDroopCents = 3.0,
                finalGain = 0.32f,
            )
            InstrumentType.SOFT -> InstrumentParams(
                inharmonicityBase = 2e-5,
                maxPartials = 12,
                tau1Base = 8.0,
                tau1Exp = 0.72,
                brightnessBase = 0.5f,
                brightnessVel = 0.3f,
                hasTransient = true,
                attackMs = 8,
                releaseMs = 120,
                pitchDroopCents = 1.5,
                finalGain = 0.38f,
            )
            InstrumentType.BRIGHT -> InstrumentParams(
                inharmonicityBase = 6e-5,
                maxPartials = 20,
                tau1Base = 4.0,
                tau1Exp = 0.82,
                brightnessBase = 1.0f,
                brightnessVel = 0.8f,
                hasTransient = true,
                attackMs = 2,
                releaseMs = 50,
                pitchDroopCents = 4.0,
                finalGain = 0.28f,
            )
            InstrumentType.ORGAN -> InstrumentParams(
                inharmonicityBase = 0.0,
                maxPartials = 8,
                tau1Base = 10.0,
                tau1Exp = 0.65,
                brightnessBase = 0.8f,
                brightnessVel = 0.2f,
                hasTransient = false,
                attackMs = 15,
                releaseMs = 20,
                pitchDroopCents = 0.0,
                finalGain = 0.35f,
            )
            InstrumentType.SINE -> InstrumentParams(
                inharmonicityBase = 0.0,
                maxPartials = 1,
                tau1Base = 12.0,
                tau1Exp = 0.6,
                brightnessBase = 0.0f,
                brightnessVel = 0.0f,
                hasTransient = false,
                attackMs = 10,
                releaseMs = 30,
                pitchDroopCents = 0.0,
                finalGain = 0.4f,
            )
        }

        // Inharmonicity coefficient — piano/soft/bright have some, organ/sine have none.
        val b = params.inharmonicityBase * Math.pow(2.0, (midiNote - 21) / 18.0)

        // Number of partials to render — bounded by Nyquist and CPU budget.
        val maxPartialsByNyquist = (sampleRate / 2.0 / freq).toInt()
        val maxPartials = min(maxPartialsByNyquist, params.maxPartials).coerceAtLeast(1)

        // Fundamental decay τ — bass sustains longer than treble.
        val tau1 = params.tau1Base * Math.pow(
            params.tau1Exp, ((midiNote - 33) / 12.0).coerceAtLeast(0.0)
        ).coerceAtLeast(0.3)

        // Velocity tilts the partial brightness — louder strikes excite more highs.
        val brightness = params.brightnessBase + params.brightnessVel * v

        addModalPartials(out, freq, b, maxPartials, tau1, brightness.coerceAtLeast(0.1f).toDouble(), v)
        if (params.hasTransient) addHammerTransient(out, v, freq)
        applyAttackEnvelope(out, params.attackMs)
        applyReleaseEnvelope(out, params.releaseMs)
        if (params.pitchDroopCents > 0) {
            applyPitchDroop(out, freq, params.pitchDroopCents, 60)
        }

        // Final gain.
        for (i in out.indices) out[i] *= params.finalGain * v
        return out
    }

    /** Parameter set for different instrument types. */
    private data class InstrumentParams(
        val inharmonicityBase: Double,
        val maxPartials: Int,
        val tau1Base: Double,
        val tau1Exp: Double,
        val brightnessBase: Float,
        val brightnessVel: Float,
        val hasTransient: Boolean,
        val attackMs: Int,
        val releaseMs: Int,
        val pitchDroopCents: Double,
        val finalGain: Float,
    )

    // ---- internals -------------------------------------------------------

    private fun addModalPartials(
        out: FloatArray,
        freq: Double,
        inharmonicity: Double,
        maxPartials: Int,
        tau1: Double,
        brightness: Double,
        velocity: Float,
    ) {
        val n = out.size
        val nyq = sampleRate / 2.0
        val twoPi = 2.0 * PI

        for (k in 1..maxPartials) {
            val partialFreq = k * freq * sqrt(1.0 + inharmonicity * k * k)
            if (partialFreq >= nyq) break

            // Amplitude — roughly 1/k^p with brightness-dependent slope.
            // Lower velocity → steeper roll-off (mellower).
            val rollOff = 1.4 / brightness
            val amp = Math.pow(k.toDouble(), -rollOff)

            // Per-partial decay — high partials decay faster.
            val tauK = (tau1 / sqrt(k.toDouble())).coerceAtLeast(0.05)

            // Slight per-partial detune so a chord doesn't comb-filter into a
            // single beat note. ±2 cents.
            val detuneCents = (rand.nextDouble() - 0.5) * 4.0
            val detuneRatio = Math.pow(2.0, detuneCents / 1200.0)
            val effFreq = partialFreq * detuneRatio

            // Random phase per partial so attack transient isn't impulsive in mono.
            val phase0 = rand.nextDouble() * twoPi

            val w = twoPi * effFreq / sampleRate
            // Compute exp decay incrementally to avoid per-sample exp().
            val decayPerSample = exp(-1.0 / (tauK * sampleRate))
            var envK = 1.0
            for (i in 0 until n) {
                val s = sin(w * i + phase0)
                out[i] += (amp * envK * s * velocity).toFloat()
                envK *= decayPerSample
                if (envK < 1e-5) break  // partial has died, skip the rest
            }
        }
    }

    private fun addHammerTransient(out: FloatArray, velocity: Float, freq: Double) {
        // Band-limited noise centred ~2.2 kHz, scaled by velocity.
        // Implemented as noise → 1-pole HPF → 1-pole LPF cascade.
        val durMs = (8 + 14 * velocity).toInt()
        val dur = (sampleRate * durMs / 1000).coerceAtLeast(8)
        val span = min(dur, out.size)

        // Filter coefficients.
        val hpCutoff = 1500.0
        val lpCutoff = 4500.0
        val hpAlpha = lpAlpha(hpCutoff)
        val lpAlpha = lpAlpha(lpCutoff)

        var hpPrevIn = 0.0
        var hpPrevOut = 0.0
        var lpPrev = 0.0

        // Loudness of the transient. High notes get less hammer (we don't want spit).
        val pitchAtten = 1.0 / (1.0 + freq / 2000.0)
        val gain = 0.55 * velocity * pitchAtten

        for (i in 0 until span) {
            val noise = rand.nextDouble() * 2.0 - 1.0
            // High-pass.
            val hp = hpAlpha * (hpPrevOut + noise - hpPrevIn)
            hpPrevIn = noise
            hpPrevOut = hp
            // Low-pass.
            val lp = lpPrev + lpAlpha * (hp - lpPrev)
            lpPrev = lp
            // Linear fade-out across the transient window.
            val env = 1.0 - i.toDouble() / span
            out[i] += (lp * env * gain).toFloat()
        }
    }

    private fun lpAlpha(cutoffHz: Double): Double {
        val rc = 1.0 / (2.0 * PI * cutoffHz)
        val dt = 1.0 / sampleRate
        return dt / (rc + dt)
    }

    private fun applyAttackEnvelope(out: FloatArray, attackMs: Int) {
        val n = (sampleRate * attackMs / 1000).coerceAtLeast(1)
        val span = min(n, out.size)
        for (i in 0 until span) {
            // Fast quadratic ramp — gentler at the start so the hammer noise can
            // fully express, then accelerates to full level.
            val t = i.toFloat() / span
            out[i] *= t * t
        }
    }

    private fun applyReleaseEnvelope(out: FloatArray, releaseMs: Int) {
        val n = (sampleRate * releaseMs / 1000).coerceAtLeast(1)
        val start = max(0, out.size - n)
        if (start >= out.size) return
        val span = out.size - start
        // Smooth exponential release tail.
        val k = ln(0.0005) / span
        for (i in 0 until span) {
            out[start + i] *= exp(k * i).toFloat()
        }
    }

    /**
     * Subtle pitch droop on attack — real piano strings stretch slightly when
     * struck and the perceived pitch drops a few cents over the first ~50ms.
     * We approximate this with a per-sample ratio applied as a one-pole IIR
     * (effectively a tiny phase modulation).
     */
    private fun applyPitchDroop(out: FloatArray, freq: Double, droopCents: Double, droopMs: Int) {
        // Cheap approximation: amplitude modulation at a sub-audio rate to simulate
        // detune-by-time. A real implementation would resample, but for this MVP
        // a slight chorus-like AM is enough to break sterility without overhead.
        val n = (sampleRate * droopMs / 1000).coerceAtLeast(1)
        val span = min(n, out.size)
        val depth = (droopCents / 50.0)  // tiny
        for (i in 0 until span) {
            val phase = (i.toDouble() / span) * PI
            val mod = 1.0 - depth * sin(phase)
            out[i] = (out[i] * mod).toFloat()
        }
        // freq is unused at this level of approximation but kept in the signature
        // so a more accurate resampler-based droop can drop in without touching
        // call sites.
        @Suppress("UNUSED_EXPRESSION") freq
    }

    private fun midiToHz(midi: Int): Double = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
}
