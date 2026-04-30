package app.sonar.eartraining.ui.screens.melody

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.sonar.eartraining.ui.components.ContourEditor
import app.sonar.eartraining.ui.components.ContourTrace
import app.sonar.eartraining.ui.components.GlassCard
import app.sonar.eartraining.ui.components.NoteOrb
import app.sonar.eartraining.ui.components.PlasmaButton
import app.sonar.eartraining.ui.components.ScoreRadar
import app.sonar.eartraining.ui.components.ScoreRadarLegend
import app.sonar.eartraining.ui.theme.SonarColors
import app.sonar.eartraining.ui.theme.SonarGradients

@Composable
fun MelodyTrainingScreen(
    onBack: () -> Unit,
    vm: MelodyTrainingViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonarColors.Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        TopBar(
            onBack = onBack,
            scaleName = state.scale.displayNameZh,
            mood = state.scale.moodTag,
        )
        Spacer(Modifier.height(20.dp))

        AnimatedContent(
            targetState = state.phase,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "MelodyPhase",
        ) { phase ->
            when (phase) {
                MelodyPhase.LISTEN, MelodyPhase.ANSWER -> AnswerPhase(state, vm)
                MelodyPhase.RESULT -> ResultPhase(state, vm)
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun AnswerPhase(state: MelodyUiState, vm: MelodyTrainingViewModel) {
    Column {
        // Hero — the orb plus a play CTA.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center,
        ) {
            NoteOrb(
                pulsing = state.playing,
                color = SonarColors.Plasma,
                accent = SonarColors.Cherry,
            )
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(SonarColors.Ink.copy(alpha = 0.55f))
                    .clickable(enabled = state.playsLeft > 0) { vm.play() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play melody",
                    tint = SonarColors.Pearl,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Text(
            text = "可重听 ${state.playsLeft} 次",
            color = SonarColors.Ash,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(20.dp))

        Text(
            "画出你听到的形状",
            color = SonarColors.Pearl,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        Text(
            "音不对没关系 — 重要的是上行/下行的关系。轻点格子设定每个音的高低。",
            color = SonarColors.Ash,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(14.dp))

        ContourEditor(
            noteCount = state.noteCount,
            rowCount = state.rowCount,
            initialValues = state.drawnRows,
            onValuesChange = { vm.updateDrawn(it) },
        )

        Spacer(Modifier.height(20.dp))
        PlasmaButton(
            text = "提交答案",
            onClick = { vm.submit() },
            modifier = Modifier.fillMaxWidth(),
            gradient = SonarGradients.Aurora,
        )
    }
}

@Composable
private fun ResultPhase(state: MelodyUiState, vm: MelodyTrainingViewModel) {
    val score = state.score ?: return
    Column {
        // Verdict headline.
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 32.dp,
            accent = when {
                score.final >= 80 -> SonarColors.Success
                score.shape >= 80 -> SonarColors.Sonar
                else -> SonarColors.Cherry
            },
        ) {
            Column {
                Text(
                    "%.0f".format(score.final),
                    color = SonarColors.Pearl,
                    style = MaterialTheme.typography.displayLarge,
                )
                Text(
                    score.verdict.message,
                    color = SonarColors.Pearl,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        // Radar chart.
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            ScoreRadar(
                pitch = score.pitch,
                shape = score.shape,
                interval = score.interval,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ScoreRadarLegend()
        }
        Spacer(Modifier.height(20.dp))

        // Score breakdown.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScoreChip("音准", score.pitch, SonarColors.Cherry, Modifier.weight(1f))
            ScoreChip("形状", score.shape, SonarColors.Sonar, Modifier.weight(1f))
            ScoreChip("音程", score.interval, SonarColors.Plasma, Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))

        // Contour trace overlay.
        Text(
            "你的形状 vs 真正的形状",
            color = SonarColors.Pearl,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(12.dp))
        ContourTrace(
            targetMidi = state.target.notes.map { it.midi.value },
            userMidi = drawnToMidi(state),
        )
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SecondaryButton(
                text = "再听一遍",
                onClick = { vm.play() },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = "听我的答案",
                onClick = { vm.playUserAnswer() },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        PlasmaButton(
            text = "下一题",
            onClick = { vm.newRound() },
            modifier = Modifier.fillMaxWidth(),
            gradient = SonarGradients.Aurora,
        )
    }
}

@Composable
private fun ScoreChip(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SonarColors.Slate)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = color, style = MaterialTheme.typography.labelLarge)
            Text(
                "%.0f".format(value),
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(SonarColors.Slate)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Filled.Replay,
                contentDescription = null,
                tint = SonarColors.Pearl,
                modifier = Modifier.size(18.dp),
            )
            Text(text, color = SonarColors.Pearl, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TopBar(onBack: () -> Unit, scaleName: String, mood: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SonarColors.Slate)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = SonarColors.Pearl,
            )
        }
        Spacer(Modifier.size(12.dp))
        Column {
            Text(
                "旋律 · $scaleName",
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(mood, color = SonarColors.Ash, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(SonarColors.Slate)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text("形状评分 ★", color = SonarColors.Sonar, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun drawnToMidi(state: MelodyUiState): List<Int> {
    if (state.target.notes.isEmpty()) return emptyList()
    val midiValues = state.target.notes.map { it.midi.value }
    val mid = midiValues.average().toInt()
    return state.drawnRows.map { row -> mid + (row - state.rowCount / 2) }
}

