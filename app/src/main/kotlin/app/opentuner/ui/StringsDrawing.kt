package app.opentuner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

/** The strings on a neck, with or without [frets], with the one being played lit up. */
@Composable
fun StringsDrawing(
    strings: List<Pitch>, frets: Boolean, marks: Map<Pitch, Tuning>, playing: Note?, locked: Pitch?,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tuningColors = LocalTuningColors.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    // The lowest string is not always on the left, so go by pitch.
    val fromLowest = remember(strings) { strings.sortedBy { it.midi } }
    Canvas(modifier) {
        val cell = size.width / strings.size
        val radius = minOf(cell * 0.4f, size.height * 0.13f)
        // Leave room for the ring of a locked string.
        val labelY = size.height - radius * 1.25f
        val neckEnd = labelY - radius * 1.5f
        val nut = 8.dp.toPx()

        drawRoundRect(colors.surfaceContainerHigh, size = Size(size.width, neckEnd), cornerRadius = CornerRadius(nut))
        if (frets) for (fret in 1..3) {
            val y = neckEnd * fret / 3.5f
            drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
        }
        drawRoundRect(colors.outline, size = Size(size.width, nut), cornerRadius = CornerRadius(nut / 2))

        strings.forEachIndexed { i, pitch ->
            val x = cell * (i + 0.5f)
            val center = Offset(x, labelY)
            val lit = playing?.takeIf { it.pitch == pitch }?.let { tuningColors.of(it.tuning) }
            val height = fromLowest.indexOf(pitch).toFloat() / strings.lastIndex.coerceAtLeast(1)
            val thickness = (4.5f - 3f * height).dp.toPx() * if (lit != null) 1.6f else 1f
            drawLine(lit ?: colors.onSurfaceVariant, Offset(x, 0f), Offset(x, neckEnd), thickness)

            val mark = marks[pitch]
            val markColor = mark?.let(tuningColors::of)
            val fill = lit
                ?: tuningColors.inTuneBackground.takeIf { mark == Tuning.IN_TUNE }
                ?: colors.surfaceContainerHighest
            val ink = if (lit != null) colors.surface else markColor ?: colors.onSurface
            drawCircle(fill, radius, center)
            // The whole screen takes the same green while a string is in tune.
            if (markColor != null) drawCircle(markColor, radius, center, style = Stroke(1.5.dp.toPx()))
            if (pitch == locked) drawCircle(colors.primary, radius * 1.18f, center, style = Stroke(3.dp.toPx()))
            val name = if (mark == null) center else center - Offset(0f, radius * 0.22f)
            drawLabel(measurer, pitch.toString(), name, radius * 0.75f, ink)
            if (mark != null) drawLabel(measurer, mark.symbol, center + Offset(0f, radius * 0.5f), radius * 0.6f, ink)
        }
    }
}
