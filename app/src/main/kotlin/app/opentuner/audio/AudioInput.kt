package app.opentuner.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder.AudioSource
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import app.opentuner.pitch.Heard
import app.opentuner.pitch.Listener
import app.opentuner.pitch.Listener.Companion.SAMPLE_RATE
import app.opentuner.pitch.Listener.Companion.STEP
import app.opentuner.pitch.PitchDetector
import kotlin.concurrent.thread

/** One step of listening: the [sound] looked at, what was [heard] in it, and the microphone it came from. */
class Frame(val sound: FloatArray, val heard: Heard, val source: Int)

/**
 * Listens to the microphone on its own thread and reports on the main thread.
 * [onPitch] receives null while no note is heard. Audio never leaves memory,
 * except through [onFrame], which only debug builds use. It is called after [onPitch].
 */
class AudioInput(
    private val context: Context,
    private val onPitch: (Double?) -> Unit,
    private val onError: () -> Unit,
    private val onFrame: ((Frame) -> Unit)? = null,
) {
    /** One recording run, so that a late message from a stopped run can be dropped. */
    private class Session {
        @Volatile var running = true
    }

    private val main = Handler(Looper.getMainLooper())
    private var session: Session? = null

    /** Listens with the detector made for the sample rate. The caller must hold RECORD_AUDIO. */
    fun start(createDetector: (sampleRate: Int) -> PitchDetector) {
        if (session != null) return
        val current = Session().also { session = it }
        thread(name = "audio-input") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            try {
                record(current, Listener(createDetector))
            } catch (e: Exception) {
                Log.e(TAG, "Recording failed", e)
                main.post { if (current.running) onError() }
            }
        }
    }

    fun stop() {
        session?.running = false
        session = null
    }

    private fun record(session: Session, listener: Listener) {
        val recorder = createRecorder()
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "AudioRecord not initialized" }
            recorder.startRecording()
            val new = FloatArray(STEP)
            while (session.running) {
                var filled = 0
                while (filled < STEP) {
                    val read = recorder.read(new, filled, STEP - filled, AudioRecord.READ_BLOCKING)
                    check(read > 0) { "AudioRecord.read returned $read" }
                    filled += read
                }
                val heard = listener.hear(new)
                val frame = onFrame?.let { Frame(listener.frame.copyOf(), heard, recorder.audioSource) }
                main.post {
                    if (session.running) {
                        onPitch(heard.steady)
                        if (frame != null) onFrame(frame)
                    }
                }
            }
        } finally {
            recorder.release()
        }
    }

    @SuppressLint("MissingPermission") // Checked by MainActivity before start().
    private fun createRecorder(): AudioRecord {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        val minBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_FLOAT,
        )
        // Prefer a source without noise suppression or automatic gain.
        val unprocessed = context.getSystemService(AudioManager::class.java)
            .getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        return AudioRecord.Builder()
            .setAudioSource(if (unprocessed) AudioSource.UNPROCESSED else AudioSource.VOICE_RECOGNITION)
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(minBytes, 4 * STEP * Float.SIZE_BYTES))
            .build()
    }

    private companion object {
        const val TAG = "AudioInput"
    }
}
