package app.sonar.eartraining.domain.music

enum class ContourDir { UP, DOWN, SAME }

data class MelodyNote(
    val midi: Midi,
    val durationMs: Int = 500,
    val velocity: Int = 96, // 0..127
)

/**
 * A melody is an ordered list of notes with derived contour and interval views.
 * The contour view collapses absolute pitch to up/down/same direction — this is
 * what enables Shape scoring.
 */
data class Melody(val notes: List<MelodyNote>) {

    /** Direction of motion between consecutive notes. Length is notes.size - 1. */
    val contour: List<ContourDir> by lazy {
        notes.zipWithNext { a, b ->
            val d = b.midi.value - a.midi.value
            when {
                d > 0 -> ContourDir.UP
                d < 0 -> ContourDir.DOWN
                else -> ContourDir.SAME
            }
        }
    }

    /** Signed semitone differences between consecutive notes. */
    val intervals: List<Int> by lazy {
        notes.zipWithNext { a, b -> b.midi.value - a.midi.value }
    }

    val durationMs: Int by lazy { notes.sumOf { it.durationMs } }

    fun transpose(semitones: Int): Melody =
        copy(notes = notes.map { it.copy(midi = Midi(it.midi.value + semitones)) })

    companion object {
        /** Build a melody from a scale + a list of scale degree indices (0-based). */
        fun fromDegrees(
            scale: Scale,
            root: Midi,
            degrees: List<Int>,
            noteDurationMs: Int = 500,
        ): Melody {
            val pitches = scale.degrees(root)
            val extended = pitches + pitches.drop(1).map { Midi(it.value + 12) }
            return Melody(degrees.map {
                MelodyNote(
                    midi = extended.getOrElse(it) { extended.last() },
                    durationMs = noteDurationMs
                )
            })
        }
    }
}
