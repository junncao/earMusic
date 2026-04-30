package app.sonar.eartraining.ui.screens.melody

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sonar.eartraining.audio.InstrumentManager
import app.sonar.eartraining.audio.ToneSynthesizer
import app.sonar.eartraining.domain.music.Melody
import app.sonar.eartraining.domain.music.MelodyNote
import app.sonar.eartraining.domain.music.Midi
import app.sonar.eartraining.domain.music.Scale
import app.sonar.eartraining.domain.scoring.DefaultMelodyScorer
import app.sonar.eartraining.domain.scoring.MelodyScore
import app.sonar.eartraining.domain.scoring.ScoreWeights
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class MelodyPhase { LISTEN, ANSWER, RESULT }

data class MelodyUiState(
    val phase: MelodyPhase = MelodyPhase.LISTEN,
    val target: Melody = Melody(emptyList()),
    val scale: Scale = Scale.MAJOR,
    val noteCount: Int = 5,
    val rowCount: Int = 13,
    val drawnRows: List<Int> = emptyList(),  // 0..rowCount-1
    val score: MelodyScore? = null,
    val playing: Boolean = false,
    val playsLeft: Int = 3,
    val weights: ScoreWeights = ScoreWeights.DEFAULT,
)

class MelodyTrainingViewModel(
    private val scorer: DefaultMelodyScorer = DefaultMelodyScorer(),
) : ViewModel() {

    private val synth = ToneSynthesizer(
        instrumentType = InstrumentManager.currentType.value,
    )

    private val _state = MutableStateFlow(MelodyUiState())
    val state: StateFlow<MelodyUiState> = _state.asStateFlow()

    init { newRound() }

    fun newRound() {
        val scales = listOf(Scale.MAJOR, Scale.NATURAL_MINOR, Scale.PENTATONIC_CN, Scale.DORIAN, Scale.BLUES)
        val scale = scales.random()
        val rootMidi = Midi((57..67).random()) // ~A3..G4
        val length = 5
        val degrees = generateMusicalDegrees(scale, length)
        val target = Melody.fromDegrees(scale, rootMidi, degrees, noteDurationMs = 480)

        _state.update {
            MelodyUiState(
                phase = MelodyPhase.LISTEN,
                target = target,
                scale = scale,
                noteCount = length,
                rowCount = 13,
                drawnRows = List(length) { 6 },  // start at middle row
                score = null,
                playing = false,
                playsLeft = 3,
                weights = it.weights,
            )
        }
    }

    fun play() {
        val s = _state.value
        if (s.playsLeft <= 0 || s.playing) return
        viewModelScope.launch {
            _state.update { it.copy(playing = true) }
            synth.playSequence(
                s.target.notes.map { it.midi to it.durationMs },
                gapMs = 40,
                velocity = 0.7f,
            ).join()
            _state.update { it.copy(playing = false, playsLeft = it.playsLeft - 1) }
        }
    }

    fun previewRow(row: Int) {
        // Map row back to a midi for an audible preview as the user draws.
        val s = _state.value
        if (s.target.notes.isEmpty()) return
        val midiValues = s.target.notes.map { it.midi.value }
        val mid = midiValues.average().toInt()
        // row range maps to ±6 semitones around the mid.
        val midi = Midi(mid + (row - s.rowCount / 2))
        viewModelScope.launch { synth.playNote(midi, durationMs = 220, velocity = 0.5f) }
    }

    fun updateDrawn(values: List<Int>) {
        _state.update { it.copy(drawnRows = values, phase = MelodyPhase.ANSWER) }
    }

    fun submit() {
        val s = _state.value
        if (s.target.notes.isEmpty()) return
        val userMelody = drawnToMelody(s)
        val sc = scorer.score(s.target, userMelody, s.weights)
        _state.update { it.copy(phase = MelodyPhase.RESULT, score = sc) }
    }

    fun playUserAnswer() {
        val s = _state.value
        val user = drawnToMelody(s)
        viewModelScope.launch {
            synth.playSequence(user.notes.map { it.midi to 480 }, gapMs = 40, velocity = 0.55f)
        }
    }

    fun changeWeights(weights: ScoreWeights) {
        _state.update { it.copy(weights = weights) }
    }

    private fun drawnToMelody(s: MelodyUiState): Melody {
        val midiValues = s.target.notes.map { it.midi.value }
        val mid = midiValues.average().toInt()
        val notes = s.drawnRows.map { row ->
            MelodyNote(midi = Midi(mid + (row - s.rowCount / 2)), durationMs = 480)
        }
        return Melody(notes)
    }

    /** Generate a musically plausible sequence of scale degrees. */
    private fun generateMusicalDegrees(scale: Scale, length: Int): List<Int> {
        val maxDegree = scale.intervals.size  // typically 7
        var current = Random.nextInt(0, maxDegree)
        val out = mutableListOf(current)
        repeat(length - 1) {
            // Step by ±1, ±2, occasionally ±3.
            val step = listOf(-2, -1, 1, 2, -1, 1, 3, -3, 1, -1).random()
            current = (current + step).coerceIn(0, maxDegree + 4)
            out += current
        }
        return out
    }

    override fun onCleared() {
        synth.stop()
    }
}
