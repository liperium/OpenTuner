package app.opentuner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.opentuner.music.Tuning

/** Tuning colours, which must keep their meaning whatever the wallpaper colours are. */
@Immutable
class TuningColors(val inTune: Color, val offTune: Color, val inTuneBackground: Color) {
    fun of(tuning: Tuning) = if (tuning == Tuning.IN_TUNE) inTune else offTune
}

private val LightTuning = TuningColors(Color(0xFF176B2E), Color(0xFFA34600), Color(0xFFCDEFD0))
private val DarkTuning = TuningColors(Color(0xFF7ADB90), Color(0xFFFFB68A), Color(0xFF10351B))

val LocalTuningColors = staticCompositionLocalOf { LightTuning }

@Composable
fun TunerTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    CompositionLocalProvider(LocalTuningColors provides if (dark) DarkTuning else LightTuning) {
        MaterialTheme(
            colorScheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
            content = content,
        )
    }
}
