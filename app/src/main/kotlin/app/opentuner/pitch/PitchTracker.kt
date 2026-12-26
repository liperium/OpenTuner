package app.opentuner.pitch

import kotlin.math.abs
import kotlin.math.log2

/** Turns per-frame tones into a steady frequency, or null while there is no settled note. */
class PitchTracker {
    private val recent = ArrayDeque<Double>()
    private var lastPower = 0.0

    /** The last settled note, until another one is played or it has been silent for a while. */
    private var note: Double? = null
    private var loudest = 0.0
    private var quietest = 0.0
    private var silent = 0
    private var unsettled = 0
    private var overtonesInARow = 0

    fun add(tone: Tone?): Double? {
        silent = if (tone == null) silent + 1 else 0
        if (silent >= FORGET_AFTER || tone != null && tone.power > quietest * PLUCK_POWER_RATIO) note = null

        val settled = settle(tone?.let(::withoutOvertones))
        unsettled = if (settled == null) unsettled + 1 else 0
        // A quiet note drops out for a moment now and then.
        return settled ?: note.takeIf { unsettled <= MAX_GAP }
    }

    private fun settle(tone: Tone?): Double? {
        if (tone == null && silent <= MAX_GAP) return null
        val isPluck = tone != null && tone.power > lastPower * PLUCK_POWER_RATIO
        lastPower = tone?.power ?: 0.0
        if (tone == null || isPluck) {
            recent.clear()
            return null
        }
        recent.addLast(tone.frequency)
        if (recent.size > HISTORY) recent.removeFirst()

        val same = recent.filter { isSame(it, tone.frequency) }
        if (same.size < MIN_AGREEING) return null
        return same.sorted()[same.size / 2].also { remember(it, tone.power) }
    }

    /**
     * The overtones of a string can outlast it over the noise, and then look like another note. But
     * they are softer than the string was, nothing was plucked, and they fade soon. They still tell the
     * frequency of the string.
     */
    private fun withoutOvertones(tone: Tone): Tone {
        val overtone = note?.takeIf { tone.power * FADED_POWER_RATIO < loudest }
            ?.let { note -> OVERTONES.find { isSame(note * it, tone.frequency) } }
        overtonesInARow = if (overtone == null) 0 else overtonesInARow + 1
        if (overtone == null || overtonesInARow > MAX_OVERTONES) {
            if (overtone != null) note = null
            return tone
        }
        return Tone(tone.frequency / overtone, tone.power)
    }

    private fun remember(frequency: Double, power: Double) {
        val isNew = note?.let { !isSame(it, frequency) } ?: true
        note = frequency
        loudest = if (isNew) power else maxOf(loudest, power)
        quietest = if (isNew) power else minOf(quietest, power)
    }

    private fun isSame(a: Double, b: Double) = abs(1200 * log2(a / b)) < SAME_NOTE_CENTS

    private companion object {
        const val HISTORY = 7
        const val MIN_AGREEING = 3
        const val SAME_NOTE_CENTS = 40.0
        const val PLUCK_POWER_RATIO = 4.0
        const val FADED_POWER_RATIO = 2.0

        /** Frames without any tone: a quarter of a second. */
        const val FORGET_AFTER = 6

        /** Frames in which a note may be missing: an eighth of a second. */
        const val MAX_GAP = 3

        /** Frames: 1.5 seconds. An octave that lasts longer is a note, sung or blown. */
        const val MAX_OVERTONES = 35

        /** What a detector finds, relative to the note, when few of its overtones are left. */
        val OVERTONES = listOf(2.0, 3.0, 4.0, 1 / 2.0, 1 / 3.0, 2 / 3.0)
    }
}
