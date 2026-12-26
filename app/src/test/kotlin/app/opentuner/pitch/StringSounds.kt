package app.opentuner.pitch

import app.opentuner.instrument.Instrument
import app.opentuner.instrument.StringMethod
import app.opentuner.instrument.TuningMethod
import app.opentuner.pitch.Listener.Companion.SAMPLE_RATE
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log2
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertTrue

internal val rate = SAMPLE_RATE

/** Levels of the note and its overtones, from a balanced string to a phone losing the lows. */
internal val timbres = mapOf(
    "balanced" to listOf(1.0, 0.6, 0.4, 0.3, 0.2, 0.1, 0.1, 0.05),
    "loud octave" to listOf(0.5, 1.0, 0.4, 0.3, 0.1, 0.1, 0.05, 0.05),
    "weak fundamental" to listOf(0.1, 0.8, 1.0, 0.6, 0.4, 0.3, 0.2, 0.1),
    "nearly pure" to listOf(1.0, 0.05),
)

internal fun noise(level: Double, seed: Long = 1): FloatArray {
    val random = Random(seed)
    return FloatArray(rate) { (random.nextGaussian() * level).toFloat() }
}

/** A pluck at 0.1 s. [stiffness] sharpens the overtones, as on real strings. */
internal fun string(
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

internal fun readings(signal: FloatArray, method: TuningMethod = StringMethod.Default): List<Double> =
    Listener(method::createDetector).hearAll(signal).mapNotNull { it.steady }

internal fun assertReads(
    hz: Double, signal: FloatArray, tolerance: Double, label: String, method: TuningMethod = StringMethod.Default,
) {
    val readings = readings(signal, method)
    assertTrue("$label: no reading", readings.isNotEmpty())
    for (r in readings) {
        assertTrue("$label: read $r, expected $hz", abs(1200 * log2(r / hz)) <= tolerance)
    }
}

/** Every string of every instrument, with the method that hears it. */
internal val strings = Instrument.entries.filter { it.method is StringMethod }
    .flatMap { instrument -> instrument.setups.flatMap { it.notes }.map { it to instrument.method } }
    .distinct()
