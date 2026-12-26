package app.opentuner.pitch

import app.opentuner.instrument.ChromaticMethod
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.StringMethod
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringDetectorTest {
    @Test
    fun everyStringOfEveryTuningIsWithinTwoCents() {
        for ((pitch, method) in strings) {
            for (offset in listOf(-200, -40, 0, 13, 40)) {
                val hz = 440 * 2.0.pow((pitch.midi - 69 + offset / 100.0) / 12)
                for ((name, levels) in timbres) {
                    assertReads(hz, string(hz, levels), 2.0, "$pitch, $offset cents, $name", method)
                }
            }
        }
    }

    @Test
    fun stiffStringsStayWithinTheInTuneZone() {
        for ((pitch, method) in strings) {
            val hz = 440 * 2.0.pow((pitch.midi - 69) / 12.0)
            for ((name, levels) in timbres) {
                assertReads(hz, string(hz, levels, stiffness = 5e-5), 4.0, "$pitch, $name", method)
            }
        }
    }

    /** Right after a pluck, thick strings have many sharp overtones, which then fade. */

    @Test
    fun brightPluckDoesNotReadSharpThenSettle() {
        val bright = List(16) { 1.0 / (1 + 0.15 * it) }
        for ((pitch, method) in strings) {
            val hz = 440 * 2.0.pow((pitch.midi - 69) / 12.0)
            val readings = readings(string(hz, bright, stiffness = 1e-4), method).map { 1200 * log2(it / hz) }
            assertTrue("$pitch: no reading", readings.isNotEmpty())
            assertTrue("$pitch: $readings", readings.all { abs(it) <= 3 })
        }
    }

    /** As through the raw microphone of a phone: very quiet, with more noise the lower it is. */

    @Test
    fun quietStringsAreHeardOverRumble() {
        val rumble = noise(7.5e-6)
        for (i in 1 until rumble.size) rumble[i] += rumble[i - 1] * 0.998f
        val names = timbres.keys - "nearly pure"
        for (pitch in Instrument.GUITAR.setups.flatMap { it.notes }.distinct()) {
            val hz = 440 * 2.0.pow((pitch.midi - 69) / 12.0)
            for (name in names) {
                val signal = string(hz, timbres.getValue(name), amplitude = 3e-4, noise = 0.0)
                for (i in signal.indices) signal[i] += rumble[i]
                // Later, it fades into the rumble.
                assertReads(hz, signal.copyOf(rate * 6 / 10), 10.0, "$pitch, $name")
            }
        }
        assertEquals(emptyList<Double>(), readings(rumble))
    }

    @Test
    fun quietString() =
        assertReads(73.42, string(73.42, timbres.getValue("balanced"), amplitude = 0.001, noise = 5e-5), 2.0, "quiet")

    @Test
    fun silenceAndNoiseGiveNoReading() {
        for (method in listOf(StringMethod.Default, StringMethod.Bass, ChromaticMethod)) {
            assertEquals(emptyList<Double>(), readings(FloatArray(rate), method))
            for (seed in 1L..20L) assertEquals(emptyList<Double>(), readings(noise(0.01, seed), method))
        }
    }

    /** From G1 to C7, a semitone apart. */

    /** Rather than reading them an octave too low. */
}
