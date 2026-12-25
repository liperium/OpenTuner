package app.opentuner.pitch

/** A tone found in one frame. [power] is only comparable between tones of the same detector. */
data class Tone(val frequency: Double, val power: Double)

/** Finds the note in one frame of audio. Implementations reuse buffers and are not thread-safe. */
interface PitchDetector {
    /** Samples per frame. */
    val frameSize: Int

    /** Returns the tone in [frame], or null if there is no clear one. */
    fun detect(frame: FloatArray): Tone?
}
