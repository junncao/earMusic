package app.sonar.eartraining.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sonar.eartraining.ui.theme.SonarColors
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Three-axis radar:
 *   axis 0 (top, 12 o'clock)        — Pitch (Cherry)
 *   axis 1 (bottom-right, 4 o'clock) — Shape (Sonar)
 *   axis 2 (bottom-left, 8 o'clock)  — Interval (Plasma)
 *
 * Each value is in [0, 100]. Animates from 0 on first composition.
 */
@Composable
fun ScoreRadar(
    pitch: Float,
    shape: Float,
    interval: Float,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
) {
    val pitchAnim by animateFloatAsState(pitch, tween(800), label = "radar.pitch")
    val shapeAnim by animateFloatAsState(shape, tween(800, delayMillis = 80), label = "radar.shape")
    val intervalAnim by animateFloatAsState(interval, tween(800, delayMillis = 160), label = "radar.interval")

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = min(this.size.width, this.size.height) / 2f * 0.85f

            // Concentric guide rings.
            for (level in 1..4) {
                val r = radius * level / 4f
                drawTriangleRing(center, r, SonarColors.Mist.copy(alpha = 0.4f))
            }

            // Axis labels (drawn through native canvas for simplicity).
            val labelOffsets = listOf(
                Offset(0f, -radius - 28f),
                Offset(radius * 0.95f, radius * 0.55f + 18f),
                Offset(-radius * 0.95f, radius * 0.55f + 18f),
            )
            val labels = listOf("音准 Pitch", "形状 Shape", "音程 Interval")
            val colors = listOf(
                SonarColors.Cherry,
                SonarColors.Sonar,
                SonarColors.Plasma,
            )
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 26f
                    typeface = android.graphics.Typeface.create(
                        android.graphics.Typeface.SANS_SERIF,
                        android.graphics.Typeface.BOLD
                    )
                }
                for (i in labels.indices) {
                    paint.color = colors[i].toArgb()
                    canvas.nativeCanvas.drawText(
                        labels[i],
                        center.x + labelOffsets[i].x,
                        center.y + labelOffsets[i].y,
                        paint,
                    )
                }
            }

            // Data polygon.
            val values = listOf(pitchAnim, shapeAnim, intervalAnim).map { (it / 100f).coerceIn(0f, 1f) }
            val points = (values.indices).map { i ->
                val angleRad = Math.toRadians((-90.0 + i * 120.0))
                Offset(
                    x = center.x + (radius * values[i] * cos(angleRad)).toFloat(),
                    y = center.y + (radius * values[i] * sin(angleRad)).toFloat(),
                )
            }
            val path = Path().apply {
                moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    listOf(
                        SonarColors.Cherry.copy(alpha = 0.55f),
                        SonarColors.Sonar.copy(alpha = 0.55f),
                        SonarColors.Plasma.copy(alpha = 0.55f),
                    )
                ),
            )
            drawPath(
                path = path,
                color = SonarColors.Pearl,
                style = Stroke(width = 3f),
            )

            // Vertex markers.
            for ((i, p) in points.withIndex()) {
                drawCircle(color = colors[i], radius = 7f, center = p)
                drawCircle(color = SonarColors.Pearl, radius = 7f, center = p, style = Stroke(width = 2f))
            }
        }

        // Centered final headline number is rendered by the caller above this if desired.
    }
}

@Composable
fun ScoreRadarLegend(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
    ) {
        LegendDot("音准", SonarColors.Cherry)
        LegendDot("形状", SonarColors.Sonar)
        LegendDot("音程", SonarColors.Plasma)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, androidx.compose.foundation.shape.CircleShape)
        )
        Text(label, color = SonarColors.Ash, style = MaterialTheme.typography.labelLarge)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTriangleRing(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val pts = (0..2).map {
        val angleRad = Math.toRadians((-90.0 + it * 120.0))
        Offset(
            x = center.x + (radius * cos(angleRad)).toFloat(),
            y = center.y + (radius * sin(angleRad)).toFloat(),
        )
    }
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        lineTo(pts[1].x, pts[1].y)
        lineTo(pts[2].x, pts[2].y)
        close()
    }
    drawPath(path, color = color, style = Stroke(width = 1.2f))
}

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(),
    (red * 255).toInt(),
    (green * 255).toInt(),
    (blue * 255).toInt(),
)

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIntoCanvas(
    block: (androidx.compose.ui.graphics.Canvas) -> Unit
) {
    drawContext.canvas.also(block)
}
