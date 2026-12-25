package app.opentuner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import app.opentuner.instrument.Instrument
import app.opentuner.music.Pitch

/** A note such as "D6", with the instrument's own notation beside it if it has one. */
@Composable
fun NoteName(pitch: Pitch, instrument: Instrument, height: Dp, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FixedText(pitch.name, height * 0.8f, color, FontWeight.Bold)
        FixedText(pitch.octave.toString(), height * 0.42f, color, FontWeight.Medium, Modifier.align(Alignment.Bottom))
        when (instrument) {
            Instrument.KALIMBA -> {
                Spacer(Modifier.width(height * 0.22f))
                Engraving(pitch, height, color)
            }
            Instrument.GUITAR -> Unit
        }
    }
}

/** The scale number and octave dots engraved on a kalimba. */
@Composable
private fun Engraving(pitch: Pitch, height: Dp, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Both rows always take space, so the number does not jump between octaves.
        Dots(pitch.dots, height * 0.07f, color)
        FixedText(pitch.degree, height * 0.46f, color, FontWeight.Medium)
        Dots(-pitch.dots, height * 0.07f, color)
    }
}

@Composable
private fun Dots(count: Int, size: Dp, color: Color) {
    Row(Modifier.height(size), horizontalArrangement = Arrangement.spacedBy(size * 0.8f)) {
        repeat(count) { Box(Modifier.size(size).background(color, CircleShape)) }
    }
}

/** Text sized to fit the dial, so it ignores the system font scale; it is already very large. */
@Composable
private fun FixedText(text: String, size: Dp, color: Color, weight: FontWeight, modifier: Modifier = Modifier) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(text, modifier, color = color, fontSize = fontSize, lineHeight = fontSize * 1.15f, fontWeight = weight)
}
