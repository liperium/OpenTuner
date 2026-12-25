package app.opentuner.music

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTest {
    private fun check(hz: Double, name: String, octave: Int, cents: Double) {
        val note = Note(Pitch.nearest(hz), hz)
        assertEquals(name, note.pitch.name)
        assertEquals(octave, note.pitch.octave)
        assertEquals(cents, note.cents, 0.1)
    }

    private fun checkEngraving(hz: Double, degree: String, dots: Int) {
        val pitch = Pitch.nearest(hz)
        assertEquals(degree, pitch.degree)
        assertEquals(dots, pitch.dots)
    }

    @Test fun referencePitch() = check(440.0, "A", 4, 0.0)
    @Test fun middleC() = check(261.626, "C", 4, 0.0)
    @Test fun octaveChangesAtC() = check(246.942, "B", 3, 0.0)
    @Test fun sharpNote() = check(1318.51 * 1.01, "E", 6, 17.2)
    @Test fun flatNote() = check(440.0 * 0.99, "A", 4, -17.4)

    @Test
    fun kalimbaEngraving() {
        checkEngraving(261.63, "1", 0) // C4
        checkEngraving(987.77, "7", 1) // B5
        checkEngraving(1174.66, "2", 2) // D6
        checkEngraving(554.37, "♯1", 1) // C♯5
        checkEngraving(196.00, "5", -1) // G3
    }

    @Test
    fun tuningThreshold() {
        fun at(cents: Double) = Note(Pitch(69), 440 * 2.0.pow(cents / 1200)).tuning
        assertEquals(Tuning.LOW, at(-5.1))
        assertEquals(Tuning.IN_TUNE, at(-4.9))
        assertEquals(Tuning.IN_TUNE, at(4.9))
        assertEquals(Tuning.HIGH, at(5.1))
    }
}
