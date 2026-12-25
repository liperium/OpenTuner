package app.opentuner.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import app.opentuner.music.Tuning

val Tuning.symbol
    get() = when (this) {
        Tuning.LOW -> "↓"
        Tuning.IN_TUNE -> "✓"
        Tuning.HIGH -> "↑"
    }

/** Draws [text] centred on [center]; [height] is the font size in pixels. */
fun DrawScope.drawLabel(measurer: TextMeasurer, text: String, center: Offset, height: Float, color: Color) {
    val layout = measurer.measure(text, TextStyle(fontSize = height.toSp(), fontWeight = FontWeight.SemiBold))
    drawText(layout, color, center - Offset(layout.size.width / 2f, layout.size.height / 2f))
}
