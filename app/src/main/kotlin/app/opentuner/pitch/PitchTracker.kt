package app.opentuner.pitch

import kotlin.math.abs
import kotlin.math.log2

/** Turns per-frame tones into a steady frequency, or null while there is no settled note. */
class PitchTracker {
    private val recent = ArrayDeque<Double>()
    private var lastPower = 0.0

    fun add(tone: Tone?): Double? {
        val isPluck = tone != null && tone.power > lastPower * PLUCK_POWER_RATIO
        lastPower = tone?.power ?: 0.0
        if (tone == null || isPluck) {
            recent.clear()
            return null
        }
        recent.addLast(tone.frequency)
        if (recent.size > HISTORY) recent.removeFirst()

        val same = recent.filter { abs(1200 * log2(it / tone.frequency)) < SAME_NOTE_CENTS }
        return if (same.size >= MIN_AGREEING) same.sorted()[same.size / 2] else null
    }

    private companion object {
        const val HISTORY = 7
        const val MIN_AGREEING = 3
        const val SAME_NOTE_CENTS = 40.0
        const val PLUCK_POWER_RATIO = 4.0
    }
}
