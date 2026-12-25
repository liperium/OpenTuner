package app.opentuner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.opentuner.music.Note
import app.opentuner.music.Pitch
import app.opentuner.music.Tuning

/** Guitar strings from the lowest on the left, with the one being played lit up. */
@Composable
fun GuitarDrawing(
    strings: List<Pitch>, marks: Map<Pitch, Tuning>, playing: Note?, locked: Pitch?, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tuningColors = LocalTuningColors.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    Canvas(modifier) {
        val cell = size.width / strings.size
        val radius = minOf(cell * 0.36f, size.height * 0.12f)
        val labelY = size.height - radius * 2.6f
        val neckEnd = labelY - radius * 1.5f
        val nut = 8.dp.toPx()

        drawRoundRect(colors.surfaceContainerHigh, size = Size(size.width, neckEnd), cornerRadius = CornerRadius(nut))
        for (fret in 1..3) {
            val y = neckEnd * fret / 3.5f
            drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
        }
        drawRoundRect(colors.outline, size = Size(size.width, nut), cornerRadius = CornerRadius(nut / 2))

        strings.forEachIndexed { i, pitch ->
            val x = cell * (i + 0.5f)
            val center = Offset(x, labelY)
            val lit = playing?.takeIf { it.pitch == pitch }?.let { tuningColors.of(it.tuning) }
            val thickness = (4.5f - 0.6f * i).dp.toPx() * if (lit != null) 1.6f else 1f
            drawLine(lit ?: colors.onSurfaceVariant, Offset(x, 0f), Offset(x, neckEnd), thickness)

            drawCircle(lit ?: colors.surfaceContainerHighest, radius, center)
            if (pitch == locked) drawCircle(colors.primary, radius * 1.18f, center, style = Stroke(3.dp.toPx()))
            drawLabel(measurer, pitch.toString(), center, radius * 0.85f, if (lit != null) colors.surface else colors.onSurface)
            marks[pitch]?.let {
                drawLabel(measurer, it.symbol, Offset(x, labelY + radius * 1.85f), radius * 0.9f, tuningColors.of(it))
            }
        }
    }
}
