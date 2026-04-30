package app.sonar.eartraining.domain.music

enum class ChordQuality(val displayName: String, val displayNameZh: String, val intervals: List<Int>) {
    MAJ("Major", "大三和弦", listOf(0, 4, 7)),
    MIN("Minor", "小三和弦", listOf(0, 3, 7)),
    AUG("Augmented", "增三和弦", listOf(0, 4, 8)),
    DIM("Diminished", "减三和弦", listOf(0, 3, 6)),
    MAJ7("Major 7", "大七和弦", listOf(0, 4, 7, 11)),
    DOM7("Dominant 7", "属七和弦", listOf(0, 4, 7, 10)),
    MIN7("Minor 7", "小七和弦", listOf(0, 3, 7, 10)),
    M7B5("Half-Diminished", "半减七和弦", listOf(0, 3, 6, 10)),
    DIM7("Diminished 7", "减七和弦", listOf(0, 3, 6, 9)),
}

data class Chord(
    val root: PitchClass,
    val quality: ChordQuality,
    val inversion: Int = 0,
    val octave: Int = 4,
) {
    fun toMidi(): List<Midi> {
        val rootMidi = (octave + 1) * 12 + root.semitone
        val notes = quality.intervals.map { Midi(rootMidi + it) }
        if (inversion == 0) return notes
        // Move the first `inversion` notes up an octave.
        val shifted = notes.toMutableList()
        repeat(inversion.coerceAtMost(notes.size - 1)) { i ->
            shifted[i] = Midi(shifted[i].value + 12)
        }
        return shifted.sortedBy { it.value }
    }

    val displayName: String
        get() = "${root.sharp}${quality.name.lowercase()}" +
                if (inversion > 0) "/$inversion" else ""
}
