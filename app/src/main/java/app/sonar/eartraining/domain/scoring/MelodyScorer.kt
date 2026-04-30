package app.sonar.eartraining.domain.scoring

import app.sonar.eartraining.domain.music.ContourDir
import app.sonar.eartraining.domain.music.Melody
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Three independent score axes, each in [0, 100].
 *
 * - [pitch]    — how close each note is to the target absolute pitch (in cents-equivalent).
 * - [shape]    — how close the up/down/same contour matches; key-invariant.
 * - [interval] — how close the relative semitone steps match; key-invariant.
 *
 * The Sonar product wager: a high [shape] with a low [pitch] is *not* failure — it
 * means the user has heard the relative shape correctly but is offset in key. We surface
 * that as a positive signal rather than a 0%.
 */
data class MelodyScore(
    val pitch: Float,
    val shape: Float,
    val interval: Float,
    val final: Float,
    val perNoteSemitoneDelta: List<Int>,
    val annotations: List<NoteAnnotation>,
) {
    /** A short human-readable diagnosis for the result screen. */
    val verdict: Verdict
        get() = when {
            pitch >= 85 && shape >= 85 -> Verdict.MASTERED
            shape >= 80 && pitch < 60 -> Verdict.SHAPE_RIGHT_KEY_OFF
            shape < 50 && pitch < 50 -> Verdict.SHAPE_INVERTED
            interval >= 80 && pitch < 70 -> Verdict.RELATIVE_SHIFT
            else -> Verdict.MIXED
        }
}

data class NoteAnnotation(
    val index: Int,
    val targetMidi: Int,
    val userMidi: Int,
    val deltaSemitones: Int,
    val tag: AnnotationTag,
)

enum class AnnotationTag { CORRECT, OFF_BY_HALFSTEP, OFF_BY_WHOLESTEP, FLIPPED, MAJOR_DEVIATION }

enum class Verdict(val message: String) {
    MASTERED("听出来了 — 形状和音准都很到位。"),
    SHAPE_RIGHT_KEY_OFF("形状对了，只是整段移了 key — 这是相对音感很强的表现。"),
    SHAPE_INVERTED("方向反了。回到参考音再听一遍这段上下行的关系。"),
    RELATIVE_SHIFT("相邻音之间的关系基本听对了，只是起点错了一两个音。"),
    MIXED("还差一点 — 看雷达图找你最弱的那一维。"),
}

interface MelodyScorer {
    fun score(target: Melody, user: Melody, weights: ScoreWeights = ScoreWeights.DEFAULT): MelodyScore
}

data class ScoreWeights(val pitch: Float, val shape: Float, val interval: Float) {
    init { require(abs(pitch + shape + interval - 1f) < 1e-3f) { "weights must sum to 1" } }
    companion object {
        val DEFAULT = ScoreWeights(pitch = 0.4f, shape = 0.4f, interval = 0.2f)
        val ABSOLUTE = ScoreWeights(pitch = 0.7f, shape = 0.2f, interval = 0.1f)
        val RELATIVE = ScoreWeights(pitch = 0.15f, shape = 0.55f, interval = 0.30f)
    }
}

class DefaultMelodyScorer : MelodyScorer {
    override fun score(target: Melody, user: Melody, weights: ScoreWeights): MelodyScore {
        val pitchScore = pitchScore(target, user)
        val shapeScore = shapeScore(target.contour, user.contour)
        val intervalScore = intervalScore(target.intervals, user.intervals)

        val finalScore = (
            pitchScore * weights.pitch +
            shapeScore * weights.shape +
            intervalScore * weights.interval
        ).coerceIn(0f, 100f)

        val deltas = target.notes.zip(user.notes).map { (t, u) ->
            u.midi.value - t.midi.value
        }

        val annotations = deltas.mapIndexed { i, d ->
            val tag = when {
                d == 0 -> AnnotationTag.CORRECT
                abs(d) == 1 -> AnnotationTag.OFF_BY_HALFSTEP
                abs(d) == 2 -> AnnotationTag.OFF_BY_WHOLESTEP
                abs(d) >= 7 -> AnnotationTag.MAJOR_DEVIATION
                else -> AnnotationTag.FLIPPED
            }
            NoteAnnotation(
                index = i,
                targetMidi = target.notes[i].midi.value,
                userMidi = user.notes[i].midi.value,
                deltaSemitones = d,
                tag = tag,
            )
        }

        return MelodyScore(
            pitch = pitchScore,
            shape = shapeScore,
            interval = intervalScore,
            final = finalScore,
            perNoteSemitoneDelta = deltas,
            annotations = annotations,
        )
    }
}

// ----- algorithms ---------------------------------------------------------

/**
 * Pitch score is a soft penalty on absolute semitone error.
 * 0 semitones → 100, 1 → ~83, 2 → ~67, 6+ → ~0.
 * Missing or extra notes are treated as worst-case (6 semitones) errors so length
 * mismatches are penalised proportionally instead of via an ad-hoc constant.
 */
internal fun pitchScore(target: Melody, user: Melody): Float {
    if (target.notes.isEmpty() && user.notes.isEmpty()) return 100f
    if (target.notes.isEmpty() || user.notes.isEmpty()) return 0f

    val n = max(target.notes.size, user.notes.size)
    val errors = (0 until n).map { i ->
        val t = target.notes.getOrNull(i)
        val u = user.notes.getOrNull(i)
        if (t == null || u == null) 6 else abs(t.midi.value - u.midi.value)
    }
    val avgErr = errors.average()
    val rawScore = (1.0 - (avgErr.coerceAtMost(6.0) / 6.0)) * 100.0
    return rawScore.toFloat().coerceIn(0f, 100f)
}

/**
 * Shape score = 100 * (1 - editDistance/maxLen) over the contour string.
 * Two contours of the same shape (regardless of key) get 100.
 */
internal fun shapeScore(target: List<ContourDir>, user: List<ContourDir>): Float {
    if (target.isEmpty() && user.isEmpty()) return 100f
    val maxLen = max(target.size, user.size).coerceAtLeast(1)
    val dist = levenshtein(target, user)
    return ((1f - dist.toFloat() / maxLen) * 100f).coerceIn(0f, 100f)
}

/**
 * Interval score: average absolute mismatch between aligned semitone steps.
 * 0 mismatch → 100, ≥6 semitones avg → 0.
 * Length mismatches use DTW-style alignment.
 */
internal fun intervalScore(target: List<Int>, user: List<Int>): Float {
    if (target.isEmpty() && user.isEmpty()) return 100f
    if (target.isEmpty() || user.isEmpty()) return 0f

    val avgMismatch: Double = if (target.size == user.size) {
        target.zip(user).map { (t, u) -> abs(t - u).toDouble() }.average()
    } else {
        dtwAverage(target, user)
    }
    return (((6.0 - avgMismatch.coerceAtMost(6.0)) / 6.0) * 100.0).toFloat().coerceIn(0f, 100f)
}

/** Generic Levenshtein over any list type. */
internal fun <T> levenshtein(a: List<T>, b: List<T>): Int {
    if (a.isEmpty()) return b.size
    if (b.isEmpty()) return a.size

    val prev = IntArray(b.size + 1) { it }
    val curr = IntArray(b.size + 1)

    for (i in 1..a.size) {
        curr[0] = i
        for (j in 1..b.size) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            curr[j] = minOf(
                curr[j - 1] + 1,
                prev[j] + 1,
                prev[j - 1] + cost,
            )
        }
        System.arraycopy(curr, 0, prev, 0, curr.size)
    }
    return prev[b.size]
}

/** DTW alignment that returns the average per-step cost (so shorter inputs aren't unfairly punished). */
internal fun dtwAverage(a: List<Int>, b: List<Int>): Double {
    val n = a.size
    val m = b.size
    val cost = Array(n + 1) { DoubleArray(m + 1) { Double.POSITIVE_INFINITY } }
    cost[0][0] = 0.0
    for (i in 1..n) {
        for (j in 1..m) {
            val d = abs(a[i - 1] - b[j - 1]).toDouble()
            cost[i][j] = d + minOf(cost[i - 1][j], cost[i][j - 1], cost[i - 1][j - 1])
        }
    }
    val pathLen = max(n, m).toDouble()
    return cost[n][m] / pathLen
}
