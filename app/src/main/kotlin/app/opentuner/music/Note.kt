package app.opentuner.music

import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

enum class Tuning { LOW, IN_TUNE, HIGH }

/** An equal-tempered note, identified by its MIDI number (A4 = 69). */
@JvmInline
value class Pitch(val midi: Int) {
    val name get() = NAMES[midi.mod(12)]
    val octave get() = midi.floorDiv(12) - 1

    /** Position in the C major scale, as engraved on a kalimba: C is 1, D is 2, ... B is 7. */
    val degree get() = DEGREES[midi.mod(12)]

    /** Engraved octave dots: above the number when positive, below it when negative. */
    val dots get() = octave - 4

    /** How many cents [frequency] is above this pitch, when A4 is at [a4] Hz. */
    fun centsTo(frequency: Double, a4: Int) = (midiOf(frequency, a4) - midi) * 100

    override fun toString() = "$name$octave"

    companion object {
        fun nearest(frequency: Double, a4: Int) = Pitch(midiOf(frequency, a4).roundToInt())

        /** The MIDI number of [frequency], with a fraction when it is between two notes. */
        private fun midiOf(frequency: Double, a4: Int) = 69 + 12 * log2(frequency / a4)

        /** Reads what [toString] gives, or null. Also takes # for ♯. */
        fun parse(text: String): Pitch? {
            val name = NAMES.indexOf(text.dropLast(1).replace('#', '♯'))
            val octave = text.lastOrNull()?.digitToIntOrNull()
            return if (name < 0 || octave == null) null else Pitch(12 * (octave + 1) + name)
        }

        private val NAMES = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
        private val DEGREES = arrayOf("1", "♯1", "2", "♯2", "3", "4", "♯4", "5", "♯5", "6", "♯6", "7")
    }
}

/**
 * A sound compared with the [pitch] it is meant to be, when A4 is at [a4] Hz. If it [wasInTune], it
 * stays so a little further out, or it would flicker at the limit.
 */
data class Note(val pitch: Pitch, val frequency: Double, val a4: Int, val wasInTune: Boolean = false) {
    val cents = pitch.centsTo(frequency, a4)
    val tuning
        get() = when {
            abs(cents) <= if (wasInTune) STILL_IN_TUNE_CENTS else IN_TUNE_CENTS -> Tuning.IN_TUNE
            cents < 0 -> Tuning.LOW
            else -> Tuning.HIGH
        }

    companion object {
        const val IN_TUNE_CENTS = 5.0
        private const val STILL_IN_TUNE_CENTS = 7.0
    }
}
