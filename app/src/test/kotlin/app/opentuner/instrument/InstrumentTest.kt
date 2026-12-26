package app.opentuner.instrument

import app.opentuner.music.Pitch
import app.opentuner.music.STANDARD_A4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstrumentTest {
    private fun notes(instrument: Instrument, setup: String?) = instrument.setup(setup).notes

    private fun layout(instrument: Instrument, setup: String) = notes(instrument, setup).joinToString(" ")

    @Test
    fun kalimbaLayouts() {
        assertEquals("D6 B5 G5 E5 C5 A4 F4 D4 C4 E4 G4 B4 D5 F5 A5 C6 E6", layout(Instrument.KALIMBA, "KEYS_17"))
        assertEquals(
            "D6 B5 G5 E5 C5 A4 F4 D4 B3 G3 F3 A3 C4 E4 G4 B4 D5 F5 A5 C6 E6",
            layout(Instrument.KALIMBA, "KEYS_21"),
        )
    }

    @Test
    fun guitarTunings() {
        assertEquals("E2 A2 D3 G3 B3 E4", layout(Instrument.GUITAR, "STANDARD"))
        assertEquals("D2 G2 C3 F3 A3 D4", layout(Instrument.GUITAR, "D_STANDARD"))
        assertEquals("D2 A2 D3 G3 B3 E4", layout(Instrument.GUITAR, "DROP_D"))
        assertEquals("C2 G2 C3 F3 A3 D4", layout(Instrument.GUITAR, "DROP_C"))
        assertEquals("D♯2 G♯2 C♯3 F♯3 A♯3 D♯4", layout(Instrument.GUITAR, "HALF_STEP_DOWN"))
        assertEquals("D2 A2 D3 G3 A3 D4", layout(Instrument.GUITAR, "DADGAD"))
        assertEquals("D2 G2 D3 G3 B3 D4", layout(Instrument.GUITAR, "OPEN_G"))
        assertEquals("D2 A2 D3 F♯3 A3 D4", layout(Instrument.GUITAR, "OPEN_D"))
    }

    @Test
    fun bassTunings() {
        assertEquals("E1 A1 D2 G2", layout(Instrument.BASS, "STANDARD"))
        assertEquals("D1 A1 D2 G2", layout(Instrument.BASS, "DROP_D"))
        assertEquals("D1 G1 C2 F2", layout(Instrument.BASS, "D_STANDARD"))
        assertEquals("B0 E1 A1 D2 G2", layout(Instrument.BASS, "STRINGS_5"))
    }

    @Test
    fun ukuleleTunings() {
        assertEquals("G4 C4 E4 A4", layout(Instrument.UKULELE, "HIGH_G"))
        assertEquals("G3 C4 E4 A4", layout(Instrument.UKULELE, "LOW_G"))
        assertEquals("A4 D4 F♯4 B4", layout(Instrument.UKULELE, "D_TUNING"))
        assertEquals("D3 G3 B3 E4", layout(Instrument.UKULELE, "BARITONE"))
    }

    @Test
    fun banjoTunings() {
        assertEquals("G4 D3 G3 B3 D4", layout(Instrument.BANJO, "OPEN_G"))
        assertEquals("G4 C3 G3 C4 D4", layout(Instrument.BANJO, "DOUBLE_C"))
        assertEquals("F♯4 D3 F♯3 A3 D4", layout(Instrument.BANJO, "OPEN_D"))
    }

    @Test
    fun instrumentsTunedInFifths() {
        assertEquals("G3 D4 A4 E5", layout(Instrument.VIOLIN, "STANDARD"))
        assertEquals("C3 G3 D4 A4", layout(Instrument.VIOLA, "STANDARD"))
        assertEquals("C2 G2 D3 A3", layout(Instrument.CELLO, "STANDARD"))
        assertEquals("G3 D4 A4 E5", layout(Instrument.MANDOLIN, "STANDARD"))
    }

    @Test
    fun summariesNameTheNotes() {
        assertEquals("F3–E6", Instrument.KALIMBA.run { summary(setup("KEYS_21")) })
        assertEquals("DADF♯AD", Instrument.GUITAR.run { summary(setup("OPEN_D")) })
        assertEquals("", Instrument.CHROMATIC.run { summary(setup(null)) })
    }

    /** Setups are saved by id, and marks and locks are kept by note. */
    @Test
    fun idsAndNotesAreUnique() {
        for (instrument in Instrument.entries) {
            val ids = instrument.setups.map { it.id }
            assertEquals("$instrument", ids.distinct(), ids)
            for (setup in instrument.setups) {
                assertEquals("$instrument ${setup.id}", setup.notes.distinct(), setup.notes)
            }
        }
    }

    @Test
    fun guitarStartsInDStandard() = assertEquals("D_STANDARD", Instrument.GUITAR.setup(null).id)

    @Test
    fun guitarAimsForTheNearestString() {
        val strings = notes(Instrument.GUITAR, "D_STANDARD")
        // E2 is two semitones above the low D string, not a note of its own.
        assertEquals(Pitch(38), StringMethod.Default.target(82.4, strings, STANDARD_A4))
        assertNull(StringMethod.Default.target(880.0, strings, STANDARD_A4))
    }
}
