package app.sonar.eartraining.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.sonar.eartraining.ui.theme.SonarColors
import app.sonar.eartraining.ui.theme.SonarGradients
import kotlin.math.roundToInt

/**
 * Lets the user "draw" a melody as a sequence of relative heights.
 * This is the answer surface for the Shape-first listening mode: the user doesn't
 * need to know the absolute key, they need to capture the up/down motion correctly.
 *
 * Each cell is a discrete note slot. Tap a column to set its height; long-press
 * and drag to draw multiple columns at once.
 */
@Composable
fun ContourEditor(
    noteCount: Int,
    rowCount: Int = 13,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    initialValues: List<Int> = List(noteCount) { rowCount / 2 },
    onValuesChange: (List<Int>) -> Unit,
) {
    var values by remember { mutableStateOf(initialValues) }

    LaunchedEffect(values) { onValuesChange(values) }

    fun pointToCell(offset: Offset, w: Float, h: Float): Pair<Int, Int>? {
        val col = (offset.x / (w / noteCount)).toInt().coerceIn(0, noteCount - 1)
        val rowFromTop = (offset.y / (h / rowCount)).toInt().coerceIn(0, rowCount - 1)
        // Higher = larger value. Top row → max value.
        val row = (rowCount - 1) - rowFromTop
        return col to row
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(SonarColors.Slate, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .pointerInput(noteCount, rowCount) {
                detectTapGestures { off ->
                    val (col, row) = pointToCell(off, size.width.toFloat(), size.height.toFloat()) ?: return@detectTapGestures
                    values = values.toMutableList().also { it[col] = row }
                }
            }
            .pointerInput(noteCount, rowCount) {
                detectDragGesturesAfterLongPress(onDrag = { change, _ ->
                    val (col, row) = pointToCell(change.position, size.width.toFloat(), size.height.toFloat()) ?: return@detectDragGesturesAfterLongPress
                    val mutable = values.toMutableList()
                    if (mutable[col] != row) {
                        mutable[col] = row
                        values = mutable
                    }
                })
            },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val w = size.width
            val h = size.height
            val cellW = w / noteCount
            val cellH = h / rowCount

            // Row guidelines.
            for (i in 0..rowCount) {
                val y = i * cellH
                drawLine(
                    color = SonarColors.Mist.copy(alpha = if (i == rowCount / 2) 0.7f else 0.25f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (i == rowCount / 2) 2f else 1f,
                )
            }
            // Column dividers.
            for (i in 1 until noteCount) {
                val x = i * cellW
                drawLine(
                    color = SonarColors.Mist.copy(alpha = 0.15f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f,
                )
            }

            // Connect drawn values.
            val centers = values.mapIndexed { col, row ->
                val cx = cellW * (col + 0.5f)
                val rowFromTop = (rowCount - 1) - row
                val cy = cellH * (rowFromTop + 0.5f)
                Offset(cx, cy)
            }
            if (centers.size >= 2) {
                val path = Path().apply {
                    moveTo(centers.first().x, centers.first().y)
                    for (i in 1 until centers.size) lineTo(centers[i].x, centers[i].y)
                }
                drawPath(
                    path = path,
                    brush = SonarGradients.Sonar,
                    style = Stroke(width = 6f),
                )
            }
            // Note dots.
            for (c in centers) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(SonarColors.Sonar, SonarColors.Plasma),
                        center = c,
                        radius = 22f,
                    ),
                    radius = 14f,
                    center = c,
                )
                drawCircle(
                    color = SonarColors.Pearl,
                    radius = 14f,
                    center = c,
                    style = Stroke(width = 2f),
                )
            }
        }
    }
}
