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
import app.opentuner.pitch.PitchDetector
import app.opentuner.pitch.PitchTracker
import app.opentuner.pitch.Tone
import kotlin.concurrent.thread

/** One step of listening: the [sound] looked at, what was found in it, and the settled pitch in Hz. */
class Frame(val sound: FloatArray, val tone: Tone?, val steady: Double?, val source: Int)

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
                record(current, createDetector(SAMPLE_RATE))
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

    private fun record(session: Session, detector: PitchDetector) {
        val recorder = createRecorder()
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "AudioRecord not initialized" }
            recorder.startRecording()
            val tracker = PitchTracker()
            val frame = FloatArray(detector.frameSize)
            val keep = frame.size - HOP
            while (session.running) {
                frame.copyInto(frame, 0, HOP, frame.size)
                var filled = 0
                while (filled < HOP) {
                    val read = recorder.read(
                        frame, keep + filled, HOP - filled, AudioRecord.READ_BLOCKING,
                    )
                    check(read > 0) { "AudioRecord.read returned $read" }
                    filled += read
                }
                val tone = detector.detect(frame)
                val pitch = tracker.add(tone)
                val heard = onFrame?.let { Frame(frame.copyOf(), tone, pitch, recorder.audioSource) }
                main.post {
                    if (session.running) {
                        onPitch(pitch)
                        if (heard != null) onFrame(heard)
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
            .setBufferSizeInBytes(maxOf(minBytes, 4 * HOP * Float.SIZE_BYTES))
            .build()
    }

    companion object {
        private const val TAG = "AudioInput"
        const val SAMPLE_RATE = 48_000
        const val HOP = 2048
    }
}
