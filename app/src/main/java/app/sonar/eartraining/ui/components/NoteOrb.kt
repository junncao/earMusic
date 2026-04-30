package app.sonar.eartraining.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sonar.eartraining.ui.theme.SonarColors

/**
 * A breathing colored orb. Used as the centerpiece of training screens to give
 * sound a visible avatar. The hue subtly cycles, the radius pulses on a 1.4s loop.
 */
@Composable
fun NoteOrb(
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    pulsing: Boolean = true,
    color: androidx.compose.ui.graphics.Color = SonarColors.Plasma,
    accent: androidx.compose.ui.graphics.Color = SonarColors.Cherry,
) {
    val transition = rememberInfiniteTransition(label = "NoteOrb")
    val pulse by transition.animateFloat(
        initialValue = if (pulsing) 0.92f else 1f,
        targetValue = if (pulsing) 1.06f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "NoteOrb.pulse",
    )

    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = (this.size.minDimension / 2f) * 0.78f * pulse

            // Outer halo.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = 0.5f),
                        color.copy(alpha = 0.0f),
                    ),
                    center = center,
                    radius = radius * 1.6f,
                ),
                radius = radius * 1.6f,
                center = center,
            )

            // Inner orb.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent, color, color.copy(alpha = 0.8f)),
                    center = center.copy(x = center.x - radius * 0.2f, y = center.y - radius * 0.2f),
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // Highlight bloom.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SonarColors.Pearl.copy(alpha = 0.4f),
                        SonarColors.Pearl.copy(alpha = 0f),
                    ),
                    center = center.copy(x = center.x - radius * 0.35f, y = center.y - radius * 0.4f),
                    radius = radius * 0.6f,
                ),
                radius = radius * 0.5f,
                center = center.copy(x = center.x - radius * 0.35f, y = center.y - radius * 0.4f),
            )
        }
    }
}
