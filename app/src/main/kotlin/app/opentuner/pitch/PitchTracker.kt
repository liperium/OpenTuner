package app.opentuner.pitch

import kotlin.math.abs
import kotlin.math.log2

/** Turns per-frame tones into a steady frequency, or null while there is no settled note. */
class PitchTracker {
    private val smoother = Smoother()
    private val ringing = RingingNote()
    private var unsettled = 0

    fun add(tone: Tone?): Double? {
        val own = ringing.recognise(tone)
        val settled = smoother.add(own)
        if (own != null && settled != null) ringing.remember(settled, own.power)
        unsettled = if (settled == null) unsettled + 1 else 0
        // A quiet note drops out for a moment now and then.
        return settled ?: ringing.frequency.takeIf { unsettled <= MAX_GAP }
    }
}

/** A tone this much stronger than before is a new pluck. */
internal const val PLUCK_POWER_RATIO = 4.0

/** Steps in which a note may be missing. */
internal val MAX_GAP = Listener.steps(seconds = 0.125)

internal fun isSameNote(a: Double, b: Double) = abs(1200 * log2(a / b)) < 40
