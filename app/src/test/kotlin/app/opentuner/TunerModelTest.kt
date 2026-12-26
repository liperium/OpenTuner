package app.opentuner

import app.opentuner.instrument.Instrument
import app.opentuner.instrument.customSetup
import app.opentuner.music.Pitch
import app.opentuner.music.STANDARD_A4
import app.opentuner.music.Tuning
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun aNoteInTuneStaysSoUntilItIsClearlyOff() {
        fun hear(cents: Double) = model.onPitch(261.626 * 2.0.pow(cents / 1200)).let { model.inTune }
        assertFalse(hear(-6.0))
        assertTrue(hear(-4.0))
        assertTrue(hear(-6.0))
        assertFalse(hear(-8.0))
        assertFalse(hear(-6.0))
        assertTrue(hear(4.0))
        model.onPitch(null)
        assertFalse(hear(6.0))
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

    @Test
    fun everyInstrumentFollowsA4() {
        val own = customSetup("CUSTOM_1", "", listOf(40, 46, 53).map(::Pitch))
        for (a4 in listOf(415, 440, 442, 466)) {
            model.tuneTo(a4)
            for (instrument in Instrument.entries) {
                val setups = instrument.setups + listOfNotNull(own.takeIf { instrument.method.customNotes != null })
                for (setup in setups) {
                    model.choose(instrument, setup)
                    for (pitch in setup.notes.ifEmpty { (31..96).map(::Pitch) }) {
                        val label = "$instrument ${setup.id} $pitch, A4 = $a4"
                        model.onPitch(a4 * 2.0.pow((pitch.midi - 69 + 0.2) / 12))
                        assertEquals(label, pitch, model.note?.pitch)
                        assertEquals(label, 20.0, model.note!!.cents, 1e-6)
                    }
                }
            }
        }
    }

    @Test
    fun aLockedStringFollowsA4() {
        choose(Instrument.GUITAR)
        model.toggleLock(d2)
        model.tuneTo(415)
        assertEquals(d2, model.locked)
        model.onPitch(73.416 * 415 / 440)
        assertEquals(0.0, model.note!!.cents, 0.1)
    }

    @Test
    fun aNewA4ClearsTheResultsOfEveryInstrument() {
        hold(261.6)
        choose(Instrument.GUITAR, "DROP_D")
        hold(73.42)
        model.tuneTo(STANDARD_A4) // As after a rotation.
        assertEquals(mapOf(d2 to Tuning.IN_TUNE), model.marks)
        model.tuneTo(442)
        assertEquals(none, model.marks)
        assertNull(model.note)
        assertFalse(model.sounding)
        assertEquals(Instrument.GUITAR, model.instrument)
        assertEquals("DROP_D", model.setup.id)
        choose(Instrument.KALIMBA)
        assertEquals(none, model.marks)
    }
}
