package app.opentuner.pitch

import app.opentuner.instrument.ChromaticMethod
import app.opentuner.music.A4_RANGE
import app.opentuner.music.Pitch
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Test

class ChromaticDetectorTest {
    /** From G1 to C7, a semitone apart. */
    private val semitones = (31..96).map(::Pitch)

    @Test
    fun chromaticReadsEverySemitoneWithinTwoCents() {
        for (pitch in semitones) {
            for (offset in listOf(-49, 0, 27)) {
                val hz = 440 * 2.0.pow((pitch.midi - 69 + offset / 100.0) / 12)
                for ((name, levels) in timbres + ("pure, as a flute" to listOf(1.0))) {
                    assertReads(hz, string(hz, levels), 2.0, "$pitch, $offset cents, $name", ChromaticMethod)
                }
            }
        }
    }

    @Test
    fun chromaticReadsItsLimitsAtTheExtremesOfA4() {
        for (a4 in listOf(A4_RANGE.first, A4_RANGE.last)) {
            for (pitch in listOf(semitones.first(), semitones.last())) {
                for (offset in listOf(-49, -10, 0, 49)) {
                    val hz = a4 * 2.0.pow((pitch.midi - 69 + offset / 100.0) / 12)
                    for ((name, levels) in timbres + ("pure, as a flute" to listOf(1.0))) {
                        assertReads(
                            hz, string(hz, levels), 2.0, "$pitch, $offset cents, $name, A4 = $a4", ChromaticMethod,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun chromaticReadsBrightStiffStrings() {
        val bright = List(16) { 1.0 / (1 + 0.15 * it) }
        for (pitch in semitones) {
            val hz = 440 * 2.0.pow((pitch.midi - 69) / 12.0)
            assertReads(hz, string(hz, bright, stiffness = 1e-4), 3.0, "$pitch, bright", ChromaticMethod)
        }
    }

    /** Rather than reading them an octave too low. */
    @Test
    fun chromaticIgnoresNotesAboveItsRange() {
        for (hz in listOf(3000.0, 3136.0, 3520.0, 4186.0, 5000.0)) {
            for ((name, levels) in timbres + ("pure" to listOf(1.0))) {
                assertEquals("$hz, $name", emptyList<Double>(), readings(string(hz, levels), ChromaticMethod))
            }
        }
        // Near the limit there may be a reading, but only a right one.
        for (hz in listOf(2650.0, 2750.0, 2800.0, 2850.0, 2900.0)) {
            for (reading in readings(string(hz, listOf(1.0)), ChromaticMethod)) assertEquals(hz, reading, 5.0)
        }
    }
}
