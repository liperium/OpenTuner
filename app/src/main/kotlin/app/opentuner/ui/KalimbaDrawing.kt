package app.opentuner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import app.opentuner.music.Note
import app.opentuner.music.Pitch
import app.opentuner.music.Tuning
import kotlin.math.abs

/** Kalimba tines, with the one being played lit up. */
@Composable
fun KalimbaDrawing(tines: List<Pitch>, marks: Map<Pitch, Tuning>, playing: Note?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val tuningColors = LocalTuningColors.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    Canvas(modifier) {
        val cell = size.width / tines.size
        val bridge = cell * 0.4f
        val middle = tines.size / 2
        // Leave room under the longest tine for its symbol.
        val longest = size.height - cell * 1.3f
        tines.forEachIndexed { i, pitch ->
            val tuning = marks[pitch]
            val length = longest * (1 - 0.45f * abs(i - middle) / middle)
            val lit = playing?.takeIf { it.pitch == pitch }?.let { tuningColors.of(it.tuning) }
            val fill = lit ?: colors.surfaceContainerHighest
            val ink = if (lit != null) colors.surface else colors.onSurface
            val x = cell * (i + 0.5f)
            drawTine(measurer, pitch, x, length, cell, fill, ink)
            if (tuning != null) {
                drawLabel(
                    measurer, tuning.symbol, Offset(x, length + cell * 0.6f), cell * 0.8f,
                    tuningColors.of(tuning),
                )
            }
        }
        drawRoundRect(
            colors.outline, Offset(0f, cell * 0.5f), Size(size.width, bridge), CornerRadius(bridge / 2),
        )
    }
}

/** A tine hanging from the top edge, engraved like a real one near its tip. */
private fun DrawScope.drawTine(
    measurer: TextMeasurer, pitch: Pitch, x: Float, length: Float, cell: Float, fill: Color, ink: Color,
) {
    val width = cell * 0.8f
    drawRoundRect(fill, Offset(x - width / 2, 0f), Size(width, length), CornerRadius(width / 2))
    val number = Offset(x, length - cell * 0.8f)
    drawLabel(measurer, pitch.degree, number, cell * 0.68f, ink)
    val dot = cell * 0.06f
    val gap = dot * 3.6f
    val count = abs(pitch.dots)
    val dy = cell * if (pitch.dots > 0) -0.52f else 0.48f
    repeat(count) {
        val dx = (it - (count - 1) / 2f) * gap
        drawCircle(ink, dot, number + Offset(dx, dy))
    }
    drawLabel(measurer, pitch.name, number - Offset(0f, cell * 1.05f), cell * 0.56f, ink)
}
