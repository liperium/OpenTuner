package app.opentuner.pitch

import app.opentuner.instrument.ChromaticMethod
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.StringMethod
import app.opentuner.instrument.TuningMethod
import app.opentuner.music.A4_RANGE
import app.opentuner.music.Pitch
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringDetectorTest {
    private val rate = 48_000
    private val hop = 2048

    /** Levels of the note and its overtones, from a balanced string to a phone losing the lows. */
    private val timbres = mapOf(
        "balanced" to listOf(1.0, 0.6, 0.4, 0.3, 0.2, 0.1, 0.1, 0.05),
        "loud octave" to listOf(0.5, 1.0, 0.4, 0.3, 0.1, 0.1, 0.05, 0.05),
        "weak fundamental" to listOf(0.1, 0.8, 1.0, 0.6, 0.4, 0.3, 0.2, 0.1),
        "nearly pure" to listOf(1.0, 0.05),
    )

    private fun noise(level: Double, seed: Long = 1): FloatArray {
        val random = Random(seed)
        return FloatArray(rate) { (random.nextGaussian() * level).toFloat() }
    }

    /** A pluck at 0.1 s. [stiffness] sharpens the overtones, as on real strings. */
    private fun string(
        hz: Double, levels: List<Double>, stiffness: Double = 0.0, amplitude: Double = 0.05, noise: Double = 0.0005,
    ): FloatArray {
        val out = noise(noise)
        levels.forEachIndexed { index, level ->
            val n = index + 1
            val partial = hz * n * sqrt((1 + stiffness * n * n) / (1 + stiffness))
            for (i in rate / 10 until rate) {
                val t = (i - rate / 10) / rate.toDouble()
                out[i] += (amplitude * level * sin(2 * PI * partial * t + n) * exp(-(1 + 0.5 * n) * t)).toFloat()
            }
        }
        return out
    }

    private fun readings(signal: FloatArray, method: TuningMethod = StringMethod.Default): List<Double> {
        val detector = method.createDetector(rate)
        val tracker = PitchTracker()
        return (0..signal.size - detector.frameSize step hop).mapNotNull {
            tracker.add(detector.detect(signal.copyOfRange(it, it + detector.frameSize)))
        }
    }

    private fun assertReads(
        hz: Double, signal: FloatArray, tolerance: Double, label: String, method: TuningMethod = StringMethod.Default,
    ) {
        val readings = readings(signal, method)
        assertTrue("$label: no reading", readings.isNotEmpty())
        for (r in readings) {
            assertTrue("$label: read $r, expected $hz", abs(1200 * log2(r / hz)) <= tolerance)
        }
    }

    /** Every string of every instrument, with the method that hears it. */
    private val strings = Instrument.entries.filter { it.method is StringMethod }
        .flatMap { instrument -> instrument.setups.flatMap { it.notes }.map { it to instrument.method } }
        .distinct()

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
    fun everyStringIsHeardAtTheExtremesOfA4() {
        for (a4 in listOf(A4_RANGE.first, A4_RANGE.last)) {
            for ((pitch, method) in strings) {
                for (offset in listOf(-49, 0, 49)) {
                    val hz = a4 * 2.0.pow((pitch.midi - 69 + offset / 100.0) / 12)
                    for ((name, levels) in timbres) {
                        assertReads(hz, string(hz, levels), 2.0, "$pitch, $offset cents, $name, A4 = $a4", method)
                    }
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
