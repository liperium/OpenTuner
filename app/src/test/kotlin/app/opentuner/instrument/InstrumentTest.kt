package app.opentuner.instrument

import app.opentuner.music.Pitch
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
    }

    @Test
    fun guitarStartsInDStandard() = assertEquals("D_STANDARD", Instrument.GUITAR.setup(null).id)

    @Test
    fun guitarAimsForTheNearestString() {
        val strings = notes(Instrument.GUITAR, "D_STANDARD")
        // E2 is two semitones above the low D string, not a note of its own.
        assertEquals(Pitch(38), StringMethod.target(82.4, strings))
        assertNull(StringMethod.target(880.0, strings))
    }
}
