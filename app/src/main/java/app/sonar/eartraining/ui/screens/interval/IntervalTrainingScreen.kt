package app.sonar.eartraining.ui.screens.interval

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.sonar.eartraining.domain.music.Interval
import app.sonar.eartraining.domain.music.IntervalDirection
import app.sonar.eartraining.ui.components.GlassCard
import app.sonar.eartraining.ui.components.NoteOrb
import app.sonar.eartraining.ui.theme.SonarColors
import app.sonar.eartraining.ui.theme.SonarGradients

@Composable
fun IntervalTrainingScreen(
    onBack: () -> Unit,
    vm: IntervalTrainingViewModel = viewModel()
) {
    val state by vm.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonarColors.Ink)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        TopBar(
            title = "音程",
            subtitle = "${state.correctCount} / ${state.totalCount} · 连击 ${state.streak}",
            onBack = onBack,
        )
        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
            contentAlignment = Alignment.Center
        ) {
            NoteOrb(
                pulsing = state.correct == null,
                color = when (state.correct) {
                    true -> SonarColors.Success
                    false -> SonarColors.Error
                    null -> SonarColors.Plasma
                },
                accent = SonarColors.Cherry,
            )
            // Play button overlay
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SonarColors.Ink.copy(alpha = 0.5f))
                    .clickable { vm.playCurrent() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = SonarColors.Pearl,
                    modifier = Modifier.size(36.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = if (state.direction == IntervalDirection.ASCENDING) "↑ 上行音程" else "↓ 下行音程",
            color = SonarColors.Ash,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(24.dp))

        // Choice grid (2x2).
        val rows = state.choices.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { interval ->
                        ChoiceCard(
                            interval = interval,
                            state = state,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.submit(interval) },
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        AnimatedVisibility(
            visible = state.hint != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accent = if (state.correct == true) SonarColors.Success else SonarColors.Cherry,
            ) {
                Text(
                    state.hint ?: "",
                    color = SonarColors.Pearl,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun ChoiceCard(
    interval: Interval,
    state: IntervalUiState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isSelected = state.selected == interval
    val correct = state.correct
    val brush: Brush = when {
        isSelected && correct == true ->
            Brush.linearGradient(listOf(SonarColors.Success, SonarColors.Sonar))
        isSelected && correct == false ->
            Brush.linearGradient(listOf(SonarColors.Error, SonarColors.Cherry))
        correct != null && interval.semitones == state.current.semitones ->
            Brush.linearGradient(listOf(SonarColors.Success.copy(alpha = 0.6f), SonarColors.Sonar.copy(alpha = 0.6f)))
        else -> SonarGradients.Night
    }

    Box(
        modifier = modifier
            .height(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .clickable(enabled = correct == null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = interval.displayNameZh,
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = interval.shortName,
                color = SonarColors.Pearl.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun TopBar(title: String, subtitle: String, onBack: () -> Unit) {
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
            Text(title, color = SonarColors.Pearl, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, color = SonarColors.Ash, style = MaterialTheme.typography.labelLarge)
        }
    }
}

