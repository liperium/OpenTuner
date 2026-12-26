package app.opentuner.pitch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PitchTrackerTest {
    private val tracker = PitchTracker()
    private val f3 = 174.6

    private fun hear(hz: Double, power: Double, frames: Int = 5) =
        (1..frames).map { tracker.add(Tone(hz, power)) }.last()

    private fun silence(frames: Int) = repeat(frames) { tracker.add(null) }

    @Test
    fun overtonesOfAFadingNoteAreReadAsTheNote() {
        assertEquals(f3, hear(f3, 1.0)!!, 0.0)
        hear(f3, 0.02)
        for (ratio in listOf(2.0, 3.0, 1 / 2.0, 2 / 3.0)) {
            assertEquals("$ratio", f3, hear(f3 * ratio, 0.01)!!, 1e-9)
        }
        assertEquals(f3, hear(f3, 0.01)!!, 0.0)
    }

    @Test
    fun shortGapsAreBridged() {
        hear(f3, 1.0)
        repeat(3) { assertEquals(f3, tracker.add(null)!!, 0.0) }
        assertNull(tracker.add(null))
        assertEquals(f3, hear(f3, 1.0)!!, 0.0)
        assertEquals(f3, tracker.add(Tone(61.0, 0.5))!!, 0.0)
        assertEquals(f3, tracker.add(Tone(f3, 0.5))!!, 0.0)
    }

    @Test
    fun aNewPluckEndsTheNoteAtOnce() {
        hear(f3, 1.0)
        hear(f3, 0.1)
        assertNull(tracker.add(Tone(220.0, 1.0)))
        assertEquals(220.0, hear(220.0, 1.0)!!, 0.0)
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

    /** As by a singer. It takes a moment, since it could be a string that fades. */
    @Test
    fun aSofterOctaveThatLastsIsHeard() {
        hear(2 * f3, 1.0)
        assertEquals(f3, hear(f3, 0.2, frames = 45)!!, 0.0)
        assertEquals(f3, hear(f3, 0.2, frames = 100)!!, 0.0)
    }

    @Test
    fun anotherSofterNoteIsHeard() {
        hear(f3, 1.0)
        hear(f3, 0.02)
        assertEquals(220.0, hear(220.0, 0.01)!!, 0.0)
    }
}
