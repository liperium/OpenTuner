package app.opentuner.instrument

import app.opentuner.music.Pitch
import app.opentuner.pitch.PitchDetector
import app.opentuner.pitch.StringDetector
import app.opentuner.pitch.TineDetector
import kotlin.math.abs

/** How an instrument is heard, and which note a sound is compared with. */
interface TuningMethod {
    /** Whether the player can pick the note to tune instead of letting [target] find it. */
    val canLock: Boolean

    /** The MIDI numbers that a player's own tuning can use, or null if there can be none. */
    val customNotes: IntRange? get() = null

    fun createDetector(sampleRate: Int): PitchDetector

    /** The note that [frequency] is meant to be, or null if it is not from the instrument. */
    fun target(frequency: Double, notes: List<Pitch>): Pitch?
}

/** Chromatic: compares with the nearest semitone, whether or not a tine has that note. */
object TineMethod : TuningMethod {
    override val canLock = false
    override fun createDetector(sampleRate: Int) = TineDetector(sampleRate)
    override fun target(frequency: Double, notes: List<Pitch>) = Pitch.nearest(frequency)
}

/**
 * Compares with the nearest string, even when it is several semitones off. Sounds below
 * [lowestHz] are not heard.
 */
class StringMethod private constructor(
    private val lowestHz: Double, override val customNotes: IntRange,
) : TuningMethod {
    override val canLock = true
    override fun createDetector(sampleRate: Int) = StringDetector(sampleRate, lowestHz, HIGHEST_HZ)
    override fun target(frequency: Double, notes: List<Pitch>) = notes
        .minByOrNull { abs(it.centsTo(frequency)) }
        ?.takeIf { abs(it.centsTo(frequency)) <= FARTHEST_CENTS }

    companion object {
        private const val FARTHEST_CENTS = 700.0

        /** Above the E5 of a violin tuned well too high. */
        private const val HIGHEST_HZ = 1000.0

        /** The E5 of a violin. */
        private const val HIGHEST_NOTE = 76

        /** Reaches well below a low C2, but not down to the rumble that phones pick up. */
        val Default = StringMethod(lowestHz = 48.0, customNotes = 33..HIGHEST_NOTE)

        /** Reaches well below the B0 of a 5-string bass. */
        val Bass = StringMethod(lowestHz = 24.0, customNotes = 23..HIGHEST_NOTE)
    }
}

/** Names the nearest semitone to any sound with a pitch, from G1 to C7. */
object ChromaticMethod : TuningMethod {
    override val canLock = false
    override fun createDetector(sampleRate: Int) =
        StringDetector(sampleRate, LOWEST_HZ, HIGHEST_HZ, ignoreHigher = true)
    override fun target(frequency: Double, notes: List<Pitch>) = Pitch.nearest(frequency)

    /** Below a flat G1. */
    private const val LOWEST_HZ = 46.0

    /** Enough above C7 (2093 Hz) to hear three partials of it. */
    private const val HIGHEST_HZ = 2700.0
}
