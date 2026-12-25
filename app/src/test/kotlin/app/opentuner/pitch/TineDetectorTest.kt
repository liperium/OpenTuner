package app.opentuner.pitch

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TineDetectorTest {
    private val rate = 48_000
    private val hop = 2048
    private val frameSize = TineDetector(rate).frameSize

    private fun noise(size: Int, level: Double, seed: Long = 1): FloatArray {
        val random = Random(seed)
        return FloatArray(size) { (random.nextGaussian() * level).toFloat() }
    }

    /** A pluck at 0.1 s: a slowly fading fundamental and a fast-fading inharmonic overtone. */
    private fun tine(
        hz: Double, overtoneRatio: Double, overtoneLevel: Double = 0.8, amplitude: Double = 0.05,
        noise: Double = 0.0005,
    ): FloatArray {
        val out = noise(rate, noise)
        for (i in rate / 10 until rate) {
            val t = (i - rate / 10) / rate.toDouble()
            val v = sin(2 * PI * hz * t) * exp(-3 * t) +
                overtoneLevel * sin(2 * PI * hz * overtoneRatio * t) * exp(-20 * t)
            out[i] += (amplitude * v).toFloat()
        }
        return out
    }

    /** Runs the same loop as AudioInput and returns every reading that would be displayed. */
    private fun readings(signal: FloatArray): List<Double> {
        val detector = TineDetector(rate)
        val tracker = PitchTracker()
        return (0..signal.size - frameSize step hop).mapNotNull {
            tracker.add(detector.detect(signal.copyOfRange(it, it + frameSize)))
        }
    }

    private fun cents(a: Double, b: Double) = 1200 * log2(a / b)

    private fun assertReads(expected: Double, signal: FloatArray, label: String) {
        val readings = readings(signal)
        assertTrue("$label: no reading", readings.isNotEmpty())
        for (r in readings) {
            assertTrue("$label: read $r, expected $expected", abs(cents(r, expected)) <= 2)
        }
    }

    @Test
    fun everyDisplayedReadingIsWithinTwoCents() {
        for (midi in 53..88) { // F3 to E6
            for (offset in listOf(-40, -13, 0, 7, 40)) {
                val hz = 440 * 2.0.pow((midi - 69 + offset / 100.0) / 12)
                for (ratio in listOf(5.0, 5.4, 5.9, 6.5, 7.0)) {
                    assertReads(hz, tine(hz, ratio), "midi $midi, $offset cents, overtone x$ratio")
                }
            }
        }
    }

    @Test
    fun overtoneLouderThanFundamental() {
        for (hz in listOf(174.61, 246.94, 293.66, 440.0, 1046.5 / 2)) {
            assertReads(hz, tine(hz, 5.6, overtoneLevel = 4.0), "$hz Hz")
        }
    }

    @Test
    fun quietNote() = assertReads(523.25, tine(523.25, 6.0, amplitude = 0.002, noise = 5e-5), "quiet")

    @Test
    fun highNoteWhileALowOneStillRings() {
        val signal = tine(1318.5, 6.0)
        for (i in signal.indices) {
            val t = i / rate.toDouble()
            signal[i] += (0.01 * sin(2 * PI * 261.6 * t) * exp(-3 * t)).toFloat()
        }
        // Before the pluck the low note is rightly shown, so only look at the end.
        val last = readings(signal).last()
        assertEquals(0.0, cents(last, 1318.5), 2.0)
    }

    @Test
    fun silenceAndNoiseGiveNoReading() {
        assertEquals(emptyList<Double>(), readings(FloatArray(rate)))
        for (seed in 1L..20L) {
            assertEquals(emptyList<Double>(), readings(noise(rate, 0.01, seed)))
        }
    }

    @Test
    fun steadyToneIsAccurate() {
        val signal = FloatArray(frameSize) { (0.1 * sin(2 * PI * 440 * it / rate)).toFloat() }
        val tone = TineDetector(rate).detect(signal)
        assertNotNull(tone)
        assertEquals(440.0, tone!!.frequency, 0.05)
        assertEquals(0.01, tone.power, 0.001)
    }
}
