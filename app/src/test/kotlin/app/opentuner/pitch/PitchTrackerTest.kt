package app.opentuner.pitch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PitchTrackerTest {
    private val tracker = PitchTracker()
    private val f3 = 174.6

    private fun hear(hz: Double, power: Double, frames: Int = 5) =
        (1..frames).map { tracker.add(Tone(hz, power)) }.last()

    private fun silence(frames: Int) = repeat(frames) { assertNull(tracker.add(null)) }

    @Test
    fun overtonesOfAFadingNoteAreNotNewNotes() {
        assertEquals(f3, hear(f3, 1.0)!!, 0.0)
        hear(f3, 0.02)
        for (ratio in listOf(2.0, 3.0, 1 / 2.0, 2 / 3.0)) {
            assertNull("$ratio", hear(f3 * ratio, 0.01))
            silence(2)
        }
        assertEquals(f3, hear(f3, 0.01)!!, 0.0)
    }

    @Test
    fun anOctavePluckedAfterwardsIsHeard() {
        hear(f3, 1.0)
        hear(f3, 0.01)
        assertEquals(2 * f3, hear(2 * f3, 0.1)!!, 0.0)
    }

    @Test
    fun aSofterOctaveIsHeardOnceTheNoteIsMuted() {
        hear(f3, 1.0)
        silence(8)
        assertEquals(2 * f3, hear(2 * f3, 0.05)!!, 0.0)
    }

    /** As on a violin. */
    @Test
    fun anOctaveSlurredAsLoudIsHeard() {
        hear(f3, 1.0)
        assertEquals(2 * f3, hear(2 * f3, 0.6)!!, 0.0)
    }

    @Test
    fun anotherSofterNoteIsHeard() {
        hear(f3, 1.0)
        hear(f3, 0.02)
        assertEquals(220.0, hear(220.0, 0.01)!!, 0.0)
    }
}
