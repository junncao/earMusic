package app.sonar.eartraining.domain.music

data class Interval(
    val semitones: Int,
    val shortName: String,
    val displayName: String,
    val displayNameZh: String,
) {
    companion object {
        val UNISON = Interval(0, "P1", "Perfect Unison", "纯一度")
        val MINOR_SECOND = Interval(1, "m2", "Minor Second", "小二度")
        val MAJOR_SECOND = Interval(2, "M2", "Major Second", "大二度")
        val MINOR_THIRD = Interval(3, "m3", "Minor Third", "小三度")
        val MAJOR_THIRD = Interval(4, "M3", "Major Third", "大三度")
        val PERFECT_FOURTH = Interval(5, "P4", "Perfect Fourth", "纯四度")
        val TRITONE = Interval(6, "TT", "Tritone", "三全音")
        val PERFECT_FIFTH = Interval(7, "P5", "Perfect Fifth", "纯五度")
        val MINOR_SIXTH = Interval(8, "m6", "Minor Sixth", "小六度")
        val MAJOR_SIXTH = Interval(9, "M6", "Major Sixth", "大六度")
        val MINOR_SEVENTH = Interval(10, "m7", "Minor Seventh", "小七度")
        val MAJOR_SEVENTH = Interval(11, "M7", "Major Seventh", "大七度")
        val OCTAVE = Interval(12, "P8", "Perfect Octave", "纯八度")

        val ALL = listOf(
            MINOR_SECOND, MAJOR_SECOND, MINOR_THIRD, MAJOR_THIRD,
            PERFECT_FOURTH, TRITONE, PERFECT_FIFTH,
            MINOR_SIXTH, MAJOR_SIXTH, MINOR_SEVENTH, MAJOR_SEVENTH, OCTAVE,
        )

        fun bySemitones(s: Int): Interval =
            ALL.firstOrNull { it.semitones == s } ?: UNISON
    }
}

/** How an interval is presented. */
enum class IntervalDirection { ASCENDING, DESCENDING, HARMONIC }
