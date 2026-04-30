package app.sonar.eartraining.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sonar.eartraining.ui.theme.SonarColors

/**
 * "Glass" card. We layer a subtle gradient on top of [SonarColors.Slate] so the surface
 * still reads as a tactile material under deep dark backgrounds.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: Dp = 20.dp,
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val backgroundBrush = Brush.linearGradient(
        colors = listOf(
            SonarColors.Slate.copy(alpha = 0.95f),
            SonarColors.Ink.copy(alpha = 0.92f),
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = backgroundBrush, shape = shape)
            .border(BorderStroke(1.dp, accent ?: SonarColors.Mist), shape)
            .padding(contentPadding),
    ) {
        content()
    }
}
