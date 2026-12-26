package app.opentuner.audio

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.opentuner.TunerModel

/** Only debug builds can record; see src/debug. */
@Suppress("UNUSED_PARAMETER")
class Recorder(context: Context, model: TunerModel) {
    val onFrame: ((Frame) -> Unit)? = null

    fun stop() = Unit

    @Composable
    fun Button(modifier: Modifier) = Unit
}
