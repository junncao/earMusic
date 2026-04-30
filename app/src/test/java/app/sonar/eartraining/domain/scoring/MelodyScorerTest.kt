package app.sonar.eartraining.domain.scoring

import app.sonar.eartraining.domain.music.Melody
import app.sonar.eartraining.domain.music.MelodyNote
import app.sonar.eartraining.domain.music.Midi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyScorerTest {
    private val scorer = DefaultMelodyScorer()

    private fun melody(vararg midi: Int): Melody =
        Melody(midi.map { MelodyNote(Midi(it)) })

    @Test fun `identical melodies score 100 across all axes`() {
        val target = melody(60, 62, 64, 65, 67)
        val s = scorer.score(target, target)
        assertEquals(100f, s.pitch, 0.01f)
        assertEquals(100f, s.shape, 0.01f)
        assertEquals(100f, s.interval, 0.01f)
    }

    @Test fun `transposing the melody preserves shape and interval scores`() {
        val target = melody(60, 62, 64, 65, 67)
        val transposed = target.transpose(5)
        val s = scorer.score(target, transposed)
        assertEquals(100f, s.shape, 0.01f)
        assertEquals(100f, s.interval, 0.01f)
        // Pitch should be ~17 because 5/6 * 100 → cap kicks in.
        assertTrue("pitch should be low after transposition: ${s.pitch}", s.pitch < 30f)
    }

    @Test fun `inverted melody flips contour`() {
        val target = melody(60, 64, 67)            // up, up
        val inverted = melody(60, 56, 53)          // down, down
        val s = scorer.score(target, inverted)
        // Contour [UP,UP] vs [DOWN,DOWN] -> edit distance 2 of 2 -> shape 0
        assertEquals(0f, s.shape, 0.01f)
    }

    @Test fun `single semitone shift on one note keeps shape but dings pitch slightly`() {
        val target = melody(60, 62, 64, 65)
        val nudged = melody(60, 62, 65, 65)
        val s = scorer.score(target, nudged)
        // Contour [UP,UP,UP] vs [UP,UP,SAME] -> 1 edit / 3 -> ~67
        assertTrue("shape: ${s.shape}", s.shape in 60f..75f)
        assertTrue("pitch: ${s.pitch}", s.pitch >= 80f)
    }

    @Test fun `verdict surfaces the right framing for shape-correct, key-wrong`() {
        val target = melody(60, 62, 64, 65, 67)
        val transposed = target.transpose(5)
        val s = scorer.score(target, transposed)
        assertEquals(Verdict.SHAPE_RIGHT_KEY_OFF, s.verdict)
    }

    @Test fun `verdict flags inverted contour`() {
        val target = melody(60, 64, 67)
        val inverted = melody(60, 56, 53)
        val s = scorer.score(target, inverted)
        assertEquals(Verdict.SHAPE_INVERTED, s.verdict)
    }

    @Test fun `length mismatch is penalised`() {
        val target = melody(60, 62, 64, 65, 67)
        val short = melody(60, 62, 64)
        val s = scorer.score(target, short)
        assertTrue("pitch should suffer length penalty: ${s.pitch}", s.pitch < 80f)
    }

    @Test fun `weights bias the final score appropriately`() {
        val target = melody(60, 62, 64, 65, 67)
        val transposed = target.transpose(5)
        val balanced = scorer.score(target, transposed, ScoreWeights.DEFAULT)
        val relativeFavored = scorer.score(target, transposed, ScoreWeights.RELATIVE)
        assertTrue(
            "RELATIVE weights should reward shape-correct/key-off more than DEFAULT",
            relativeFavored.final > balanced.final
        )
    }

    @Test fun `levenshtein on ints works as expected`() {
        assertEquals(0, levenshtein(listOf(1,2,3), listOf(1,2,3)))
        assertEquals(1, levenshtein(listOf(1,2,3), listOf(1,2)))
        assertEquals(2, levenshtein(listOf(1,2,3), listOf(4,2,5)))
    }
}
