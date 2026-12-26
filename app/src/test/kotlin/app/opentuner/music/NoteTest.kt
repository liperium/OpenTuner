package app.opentuner.music

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTest {
    private fun check(hz: Double, name: String, octave: Int, cents: Double) {
        val note = Note(Pitch.nearest(hz, STANDARD_A4), hz, STANDARD_A4)
        assertEquals(name, note.pitch.name)
        assertEquals(octave, note.pitch.octave)
        assertEquals(cents, note.cents, 0.1)
    }

    private fun checkEngraving(hz: Double, degree: String, dots: Int) {
        val pitch = Pitch.nearest(hz, STANDARD_A4)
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
    fun notesFollowA4() {
        for (a4 in listOf(415, 440, 442, 466)) {
            assertEquals(0.0, Pitch(69).centsTo(a4.toDouble(), a4), 1e-9)
            for (midi in 23..96) {
                val inTune = a4 * 2.0.pow((midi - 69) / 12.0)
                for (cents in listOf(-49.0, 0.0, 49.0)) {
                    val hz = inTune * 2.0.pow(cents / 1200)
                    assertEquals("A4 = $a4", Pitch(midi), Pitch.nearest(hz, a4))
                    assertEquals("A4 = $a4", cents, Note(Pitch(midi), hz, a4).cents, 1e-6)
                }
            }
        }
    }

    @Test
    fun theSameSoundDependsOnA4() {
        fun heard(a4: Int) = Note(Pitch.nearest(440.0, a4), 440.0, a4)
        assertEquals("A♯4", heard(415).pitch.toString())
        assertEquals(1.3, heard(415).cents, 0.1)
        assertEquals(-7.9, heard(442).cents, 0.1)
        assertEquals(Tuning.LOW, heard(442).tuning)
        assertEquals("G♯4", heard(466).pitch.toString())
        assertEquals(0.6, heard(466).cents, 0.1)
    }

    @Test
    fun tuningThreshold() {
        fun at(cents: Double) = Note(Pitch(69), 440 * 2.0.pow(cents / 1200), STANDARD_A4).tuning
        assertEquals(Tuning.LOW, at(-5.1))
        assertEquals(Tuning.IN_TUNE, at(-4.9))
        assertEquals(Tuning.IN_TUNE, at(4.9))
        assertEquals(Tuning.HIGH, at(5.1))
    }
}
