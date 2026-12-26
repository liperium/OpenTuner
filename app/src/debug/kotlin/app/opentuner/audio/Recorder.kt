package app.opentuner.audio

import android.content.Context
import android.media.MediaRecorder.AudioSource
import android.os.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.opentuner.R
import app.opentuner.TunerModel
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Records what the tuner hears and what it makes of it. The files stay in the app until
 * tools/pull-recordings.sh copies them. Release builds have an empty version of this class.
 */
class Recorder(private val context: Context, private val model: TunerModel) {
    private var take by mutableStateOf<Take?>(null)
    private var seconds by mutableIntStateOf(0)

    /** To be called on the main thread, once the [model] has the reading of the frame. */
    val onFrame: ((Frame) -> Unit)? = { frame ->
        take?.let {
            it.add(frame)
            seconds = it.seconds.toInt()
            if (seconds >= MAX_SECONDS) stop()
        }
    }

    private fun start() {
        seconds = 0
        take = Take(model)
    }

    /** Saves the recording, if there is one. */
    fun stop() {
        val done = take ?: return
        take = null
        if (done.seconds == 0.0) return
        val folder = File(context.filesDir, "recordings").apply { mkdirs() }
        val name = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"))
        File(folder, "$name.tsv").writeText(done.log(about(done)))
        File(folder, "$name.wav").writeBytes(done.wav())
    }

    private fun about(take: Take) = mapOf(
        "app" to context.packageManager.getPackageInfo(context.packageName, 0).versionName +
            ", commit " + context.getString(R.string.commit),
        "phone" to "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
        "microphone" to when (take.source) {
            AudioSource.UNPROCESSED -> "raw"
            AudioSource.VOICE_RECOGNITION -> "speech recognition"
            else -> "source ${take.source}"
        },
    )

    @Composable
    fun Button(modifier: Modifier) {
        val recording = take != null
        Button(
            onClick = { if (recording) stop() else start() },
            modifier,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
        ) {
            Text(if (recording) "■ %d:%02d".format(seconds / 60, seconds % 60) else "● REC")
        }
    }

    private companion object {
        const val MAX_SECONDS = 120
    }
}
