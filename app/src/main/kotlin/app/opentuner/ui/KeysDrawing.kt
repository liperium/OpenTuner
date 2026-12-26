package app.opentuner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.rememberTextMeasurer
import app.opentuner.music.Note
import app.opentuner.music.Pitch

private val octave = (60..71).map(::Pitch)
private val whiteKeys = octave.filter { it.name.length == 1 }
private val blackKeys = octave - whiteKeys.toSet()

/** One octave of piano keys, with the one being played lit up whatever its octave. */
@Composable
fun KeysDrawing(playing: Note?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val tuningColors = LocalTuningColors.current
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val cell = size.width / whiteKeys.size
        val gap = cell * 0.08f
        val corner = CornerRadius(cell * 0.12f)
        fun lit(key: Pitch) = playing?.takeIf { it.pitch.name == key.name }?.let { tuningColors.of(it.tuning) }

        whiteKeys.forEachIndexed { i, key ->
            val lit = lit(key)
            val fill = lit ?: colors.surfaceContainerHighest
            drawRoundRect(fill, Offset(cell * i + gap / 2, 0f), Size(cell - gap, size.height), corner)
            val ink = if (lit != null) colors.surface else colors.onSurface
            drawLabel(measurer, key.name, Offset(cell * (i + 0.5f), size.height - cell * 0.5f), cell * 0.4f, ink)
        }
        for (key in blackKeys) {
            // On the line between the white keys around it.
            val x = cell * whiteKeys.count { it.midi < key.midi }
            val width = cell * 0.6f
            drawRoundRect(lit(key) ?: Color.Black, Offset(x - width / 2, 0f), Size(width, size.height * 0.6f), corner)
        }
    }
}
