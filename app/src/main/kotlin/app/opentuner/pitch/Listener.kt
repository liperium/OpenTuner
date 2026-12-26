package app.opentuner.pitch

import kotlin.math.roundToInt

/** What was heard in one frame: the [tone] in it, and the frequency of the settled note in Hz. */
class Heard(val tone: Tone?, val steady: Double?)

/** Follows a sound that comes in steps. Not thread-safe. */
class Listener(createDetector: (sampleRate: Int) -> PitchDetector) {
    private val detector = createDetector(SAMPLE_RATE)
    private val tracker = PitchTracker()

    /** The latest samples, which the next result comes from. */
    val frame = FloatArray(detector.frameSize)

    /** Adds [new] samples, usually [STEP] of them, to the end of the [frame]. */
    fun hear(new: FloatArray): Heard {
        frame.copyInto(frame, 0, new.size)
        new.copyInto(frame, frame.size - new.size)
        val tone = detector.detect(frame)
        return Heard(tone, tracker.add(tone))
    }

    companion object {
        const val SAMPLE_RATE = 48_000

        /** Samples between two results. */
        const val STEP = 2048

        /** The number of results in this time. */
        fun steps(seconds: Double) = (seconds * SAMPLE_RATE / STEP).roundToInt()
    }
}
