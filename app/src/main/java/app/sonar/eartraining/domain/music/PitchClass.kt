package app.sonar.eartraining.domain.music

/** 12 pitch classes. Sharp spelling is the canonical form; flat aliases are computed. */
enum class PitchClass(val semitone: Int, val sharp: String, val flat: String, val solfege: String) {
    C(0, "C", "C", "Do"),
    Cs(1, "C♯", "D♭", "Di"),
    D(2, "D", "D", "Re"),
    Ds(3, "D♯", "E♭", "Ri"),
    E(4, "E", "E", "Mi"),
    F(5, "F", "F", "Fa"),
    Fs(6, "F♯", "G♭", "Fi"),
    G(7, "G", "G", "Sol"),
    Gs(8, "G♯", "A♭", "Si"),
    A(9, "A", "A", "La"),
    As(10, "A♯", "B♭", "Li"),
    B(11, "B", "B", "Ti");

    companion object {
        fun fromSemitone(s: Int): PitchClass {
            val n = ((s % 12) + 12) % 12
            return entries.first { it.semitone == n }
        }
    }
}

/**
 * MIDI note number. C4 (middle C) = 60.
 * The Android value class avoids autoboxing while keeping the type distinct.
 */
@JvmInline
value class Midi(val value: Int) {
    val pitchClass: PitchClass get() = PitchClass.fromSemitone(value)
    val octave: Int get() = (value / 12) - 1
    val frequencyHz: Double get() = 440.0 * Math.pow(2.0, (value - 69) / 12.0)
    fun displayName(useFlats: Boolean = false): String =
        (if (useFlats) pitchClass.flat else pitchClass.sharp) + octave

    operator fun plus(semitones: Int): Midi = Midi(value + semitones)
    operator fun minus(other: Midi): Int = value - other.value

    companion object {
        val C4 = Midi(60)
        val A4 = Midi(69)
    }
}
