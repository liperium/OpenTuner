package app.opentuner

import app.opentuner.instrument.Instrument
import app.opentuner.music.Pitch
import app.opentuner.music.Tuning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TunerModelTest {
    private val none = emptyMap<Pitch, Tuning>()
    private val c4 = Pitch(60)
    private val d2 = Pitch(38)
    private val model = TunerModel()

    private fun hold(frequency: Double, readings: Int = TunerModel.READINGS_TO_MARK) =
        repeat(readings) { model.onPitch(frequency) }

    private fun choose(instrument: Instrument, setup: String? = null) =
        model.choose(instrument, instrument.setup(setup))

    @Test
    fun heldNoteMarksItsTineWithTheLatestResult() {
        hold(255.0)
        assertEquals(mapOf(c4 to Tuning.LOW), model.marks)
        model.onPitch(261.6)
        assertEquals(mapOf(c4 to Tuning.IN_TUNE), model.marks)
    }

    @Test
    fun briefSoundsDoNotChangeMarks() {
        hold(261.6)
        model.onPitch(null)
        hold(255.0, TunerModel.READINGS_TO_MARK - 1)
        model.onPitch(null)
        model.onPitch(255.0)
        assertEquals(mapOf(c4 to Tuning.IN_TUNE), model.marks)
    }

    @Test
    fun kalimbaIsChromaticButOnlyMarksItsTines() {
        hold(277.2)
        assertEquals("C♯4", model.note?.pitch.toString())
        choose(Instrument.KALIMBA, "KEYS_17")
        hold(174.6) // F3, only on 21 keys
        assertEquals(none, model.marks)
    }

    @Test
    fun looseGuitarStringIsComparedWithItsTarget() {
        choose(Instrument.GUITAR)
        hold(65.41) // C2 on the D2 string
        assertEquals(d2, model.note?.pitch)
        assertEquals(-200.0, model.note!!.cents, 1.0)
        assertEquals(mapOf(d2 to Tuning.LOW), model.marks)
    }

    @Test
    fun lockedStringIsTheTargetUntilUnlocked() {
        choose(Instrument.GUITAR)
        model.toggleLock(d2)
        choose(Instrument.GUITAR) // As after a rotation.
        model.onPitch(98.0)
        assertEquals(d2, model.note?.pitch)
        model.toggleLock(d2)
        model.onPitch(98.0)
        assertEquals("G2", model.note?.pitch.toString())
    }

    @Test
    fun soundsFarFromEveryStringAreIgnored() {
        choose(Instrument.GUITAR)
        model.onPitch(900.0)
        assertFalse(model.sounding)
    }

    @Test
    fun lowBassStringIsMarked() {
        choose(Instrument.BASS, "STRINGS_5")
        hold(30.87)
        assertEquals(mapOf(Pitch(23) to Tuning.IN_TUNE), model.marks)
    }

    @Test
    fun highGOfAUkuleleIsFoundOutOfOrder() {
        choose(Instrument.UKULELE)
        hold(392.0)
        assertEquals(mapOf(Pitch(67) to Tuning.IN_TUNE), model.marks)
    }

    @Test
    fun chromaticNamesAnyNoteWithoutMarkingIt() {
        choose(Instrument.CHROMATIC)
        hold(1108.7)
        assertEquals("C♯6", model.note?.pitch.toString())
        assertEquals(Tuning.IN_TUNE, model.note?.tuning)
        assertEquals(none, model.marks)
    }

    @Test
    fun marksArePerInstrumentAndClearedByANewTuning() {
        hold(261.6)
        choose(Instrument.GUITAR)
        hold(73.42)
        assertEquals(mapOf(d2 to Tuning.IN_TUNE), model.marks)
        choose(Instrument.KALIMBA)
        assertEquals(mapOf(c4 to Tuning.IN_TUNE), model.marks)
        choose(Instrument.GUITAR)
        choose(Instrument.GUITAR, "DROP_D")
        assertEquals(none, model.marks)
    }
}
