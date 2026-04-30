package app.sonar.eartraining.ui.screens.interval

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sonar.eartraining.audio.InstrumentManager
import app.sonar.eartraining.audio.ToneSynthesizer
import app.sonar.eartraining.domain.music.Interval
import app.sonar.eartraining.domain.music.IntervalDirection
import app.sonar.eartraining.domain.music.Midi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class IntervalUiState(
    val current: Interval = Interval.MAJOR_THIRD,
    val direction: IntervalDirection = IntervalDirection.ASCENDING,
    val rootMidi: Midi = Midi(60),
    val choices: List<Interval> = emptyList(),
    val selected: Interval? = null,
    val correct: Boolean? = null,
    val streak: Int = 0,
    val correctCount: Int = 0,
    val totalCount: Int = 0,
    val hint: String? = null,
)

class IntervalTrainingViewModel(
) : ViewModel() {

    private val synth = ToneSynthesizer(
        instrumentType = InstrumentManager.currentType.value,
    )

    private val pool = listOf(
        Interval.MAJOR_SECOND,
        Interval.MINOR_THIRD,
        Interval.MAJOR_THIRD,
        Interval.PERFECT_FOURTH,
        Interval.PERFECT_FIFTH,
        Interval.MAJOR_SIXTH,
        Interval.OCTAVE,
    )

    private val _state = MutableStateFlow(IntervalUiState())
    val state: StateFlow<IntervalUiState> = _state.asStateFlow()

    private var consecutiveWrong = 0

    init { nextQuestion() }

    fun nextQuestion() {
        val target = pool.random()
        val rootSemitone = (55..67).random() // ~G3..G4
        val direction = if (Random.nextBoolean()) IntervalDirection.ASCENDING else IntervalDirection.DESCENDING

        val choices = (pool.filter { it != target }.shuffled().take(3) + target).shuffled()

        _state.update {
            it.copy(
                current = target,
                direction = direction,
                rootMidi = Midi(rootSemitone),
                choices = choices,
                selected = null,
                correct = null,
                hint = null,
            )
        }
        playCurrent()
    }

    fun playCurrent() {
        viewModelScope.launch {
            val s = _state.value
            val first = s.rootMidi
            val secondVal = if (s.direction == IntervalDirection.ASCENDING)
                s.rootMidi.value + s.current.semitones
            else s.rootMidi.value - s.current.semitones
            val second = Midi(secondVal)
            synth.playSequence(
                listOf(first to 600, second to 700),
                gapMs = 80,
                velocity = 0.65f,
            )
        }
    }

    fun submit(answer: Interval) {
        val s = _state.value
        if (s.correct != null) return  // already answered
        val isCorrect = answer.semitones == s.current.semitones
        consecutiveWrong = if (isCorrect) 0 else consecutiveWrong + 1

        val hint = when {
            isCorrect -> null
            consecutiveWrong >= 3 -> "试着先在心里唱出参考音和目标音的距离 — 这次的答案是「${s.current.displayNameZh}」"
            consecutiveWrong == 2 -> "再听一次 — 注意是上行还是下行"
            else -> "差一点。${s.current.displayNameZh} 听起来比 ${answer.displayNameZh} 更…"
        }

        _state.update {
            it.copy(
                selected = answer,
                correct = isCorrect,
                streak = if (isCorrect) it.streak + 1 else 0,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                totalCount = it.totalCount + 1,
                hint = hint,
            )
        }

        viewModelScope.launch {
            delay(1500)
            nextQuestion()
        }
    }

    override fun onCleared() {
        synth.stop()
    }
}
