package app.sonar.eartraining.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sonar.eartraining.ui.theme.SonarColors
import app.sonar.eartraining.ui.theme.SonarGradients

/**
 * Side-by-side overlay of target vs. user melody — values are MIDI numbers but the
 * Y axis is normalised so a [+12 transposition] is visually the *same shape* offset
 * up the chart, not a different curve. The axis is the contour, not absolute pitch.
 */
@Composable
fun ContourTrace(
    targetMidi: List<Int>,
    userMidi: List<Int>,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
) {
    Box(modifier = modifier.fillMaxWidth().height(height)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val w = size.width
            val h = size.height
            val padX = 24f
            val padY = 24f

            // Combined range so both lines share scale.
            val all = (targetMidi + userMidi)
            if (all.isEmpty()) return@Canvas
            val minVal = (all.min() - 1).toFloat()
            val maxVal = (all.max() + 1).toFloat()
            val span = (maxVal - minVal).coerceAtLeast(1f)

            fun toPoint(values: List<Int>): List<Offset> {
                if (values.isEmpty()) return emptyList()
                val xStep = (w - padX * 2) / (values.size - 1).coerceAtLeast(1)
                return values.mapIndexed { i, v ->
                    val xx = padX + i * xStep
                    val yy = padY + (1f - (v - minVal) / span) * (h - padY * 2)
                    Offset(xx, yy)
                }
            }

            val targetPoints = toPoint(targetMidi)
            val userPoints = toPoint(userMidi)

            // Background grid: 4 horizontal lines.
            for (i in 0..4) {
                val y = padY + (h - padY * 2) * i / 4f
                drawLine(
                    color = SonarColors.Mist.copy(alpha = 0.4f),
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = 1f,
                )
            }

            // Target — pearl dashed line.
            if (targetPoints.size >= 2) {
                val targetPath = Path().apply {
                    moveTo(targetPoints.first().x, targetPoints.first().y)
                    for (i in 1 until targetPoints.size) {
                        lineTo(targetPoints[i].x, targetPoints[i].y)
                    }
                }
                drawPath(
                    path = targetPath,
                    color = SonarColors.Pearl.copy(alpha = 0.7f),
                    style = Stroke(
                        width = 4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    ),
                )
                for (p in targetPoints) {
                    drawCircle(
                        color = SonarColors.Pearl.copy(alpha = 0.7f),
                        radius = 5f,
                        center = p,
                    )
                }
            }

            // User — vivid gradient line.
            if (userPoints.size >= 2) {
                val userPath = Path().apply {
                    moveTo(userPoints.first().x, userPoints.first().y)
                    for (i in 1 until userPoints.size) {
                        lineTo(userPoints[i].x, userPoints[i].y)
                    }
                }
                drawPath(
                    path = userPath,
                    brush = SonarGradients.Sonar,
                    style = Stroke(width = 6f),
                )
                for (p in userPoints) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(SonarColors.Sonar, SonarColors.Plasma),
                            center = p,
                            radius = 14f,
                        ),
                        radius = 8f,
                        center = p,
                    )
                }
            }
        }
    }
}
