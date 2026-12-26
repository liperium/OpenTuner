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

    fun add(tone: Tone?): Double? {
        silent = if (tone == null) silent + 1 else 0
        if (silent >= FORGET_AFTER || tone != null && tone.power > quietest * PLUCK_POWER_RATIO) note = null
        if (tone != null && isOvertoneOfFadingNote(tone)) return null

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
     * they are softer than the string was, and nothing was plucked.
     */
    private fun isOvertoneOfFadingNote(tone: Tone): Boolean {
        val note = note ?: return false
        if (tone.power * PLUCK_POWER_RATIO > loudest || OVERTONES.none { isSame(note * it, tone.frequency) }) return false
        quietest = minOf(quietest, tone.power)
        return true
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

        /** Frames without any tone: a quarter of a second. */
        const val FORGET_AFTER = 6

        /** What a detector finds, relative to the note, when few of its overtones are left. */
        val OVERTONES = listOf(2.0, 3.0, 4.0, 1 / 2.0, 1 / 3.0, 2 / 3.0)
    }
}
