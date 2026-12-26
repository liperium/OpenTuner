package app.opentuner.recording

import app.opentuner.instrument.Instrument
import app.opentuner.music.Note
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Every recording, heard by the tuner of its instrument and by the chromatic one. Recordings prove
 * that a note is recognised, not that it is accurate: the instrument may have been out of tune.
 */
@RunWith(Parameterized::class)
class RecordingTest(private val recording: Recording, private val listener: Instrument) {
    private val readings = recording.readings(listener)

    @Test
    fun everyNoteIsHeard() {
        val missed = recording.notes.filter { played ->
            during(played).count { it.note?.matches(played) == true } < MIN_READINGS
        }
        report("of ${recording.notes.size} notes missed", missed.map { played ->
            val heard = during(played).mapNotNull { it.note }.map { it.describe() }.distinct()
            "${played.seconds} s: expected ${played.pitch}, heard ${heard.ifEmpty { "nothing" }}"
        })
    }

    @Test
    fun noOtherNoteIsHeardWhileOneSounds() {
        val shown = recording.notes.flatMap { played -> during(played).filter { it.note != null }.map { played to it } }
        val wrong = shown.filter { (played, reading) -> !reading.note!!.matches(played) }
        reportAbove(MAX_WRONG, shown.size, "readings wrong", wrong.map { (played, reading) ->
            "${reading.time()}: expected ${played.pitch}, heard ${reading.note!!.describe()}"
        })
    }

    /** The note before may still ring, and the one after may have begun. */
    @Test
    fun fewNotesAreHeardInBetween() {
        val between = readings.filter { reading -> recording.notes.none { reading.middle in it.seconds } }
        val stray = between.filter { reading ->
            val before = recording.notes.lastOrNull { it.seconds.endInclusive < reading.middle }
            val after = recording.notes.firstOrNull { it.seconds.start > reading.middle }
            reading.note != null && listOfNotNull(before, after).none { reading.note.matches(it) }
        }
        reportAbove(MAX_STRAY, between.size, "frames between notes wrong", stray.map {
            "${it.time()}: expected nothing, heard ${it.note!!.describe()}"
        })
    }

    @Test
    fun greenDoesNotFlicker() {
        val flickering = recording.notes.mapNotNull { played ->
            val times = during(played).zipWithNext().filter { (a, b) -> a.inTune && !b.inTune }.map { it.second.time() }
            "${played.seconds} s, ${played.pitch}: green went out at $times".takeIf { times.size > MAX_GREEN_LOST }
        }
        report("of ${recording.notes.size} notes flicker", flickering)
    }

    private fun during(played: PlayedNote) = readings.filter { it.middle in played.seconds }

    private fun Note.matches(played: PlayedNote) = pitch == played.pitch && abs(cents) <= MAX_CENTS

    private fun Note.describe() = "$pitch %+.0f cents (%.1f Hz)".format(cents, frequency)

    private fun Reading.time() = "%.2f s".format(middle)

    private fun reportAbove(share: Double, total: Int, what: String, problems: List<String>) =
        report("of $total $what", if (problems.size > share * total) problems else emptyList())

    private fun report(what: String, problems: List<String>) = assertTrue(
        "${recording.name}, $listener: ${problems.size} $what\n${problems.joinToString("\n")}", problems.isEmpty(),
    )

    companion object {
        // Loose on purpose: they catch a detector that breaks, not one that scores a little less.

        /** Just over half a semitone, so that it is still the same note. */
        private const val MAX_CENTS = 60.0

        /** Of 43 ms each. Some plucks are too faint for more. */
        private const val MIN_READINGS = 1

        /** Share of the readings that may be wrong while a note sounds. */
        private const val MAX_WRONG = 0.1

        /** Share of the frames between notes in which something else may be heard. */
        private const val MAX_STRAY = 0.2

        /** Times per note. It may slide out of tune, or drop out once near the end. */
        private const val MAX_GREEN_LOST = 2

        @JvmStatic
        @Parameterized.Parameters(name = "{0}, {1}")
        fun parameters() = RECORDINGS.flatMap { recording ->
            listOfNotNull(recording.instrument, Instrument.CHROMATIC.takeIf { recording.chromatic })
                .distinct().map { arrayOf(recording, it) }
        }
    }
}
