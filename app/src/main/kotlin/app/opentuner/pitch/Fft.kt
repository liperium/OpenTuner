package app.opentuner.pitch

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin

/** In-place radix-2 FFT of [re] and [im]. [size] must be a power of two. */
class Fft(val size: Int) {
    val re = DoubleArray(size)
    val im = DoubleArray(size)
    private val cosTable = DoubleArray(size / 2) { cos(2 * PI * it / size) }
    private val sinTable = DoubleArray(size / 2) { -sin(2 * PI * it / size) }

    /** Loads [frame] times [window], padded with zeros, and transforms it. */
    fun transform(frame: FloatArray, window: DoubleArray) {
        require(frame.size == window.size)
        for (i in frame.indices) re[i] = frame[i] * window[i]
        re.fill(0.0, frame.size)
        im.fill(0.0)
        transform()
    }

    fun transform() {
        var j = 0
        for (i in 1 until size) {
            var bit = size shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                re[i] = re[j].also { re[j] = re[i] }
                im[i] = im[j].also { im[j] = im[i] }
            }
        }
        var half = 1
        while (half < size) {
            val step = size / (2 * half)
            for (start in 0 until size step 2 * half) {
                for (k in 0 until half) {
                    val wr = cosTable[k * step]
                    val wi = sinTable[k * step]
                    val a = start + k
                    val b = a + half
                    val tr = re[b] * wr - im[b] * wi
                    val ti = re[b] * wi + im[b] * wr
                    re[b] = re[a] - tr
                    im[b] = im[a] - ti
                    re[a] += tr
                    im[a] += ti
                }
            }
            half *= 2
        }
    }
}

fun hannWindow(size: Int) = DoubleArray(size) { 0.5 - 0.5 * cos(2 * PI * it / size) }

/** Position of the top of the parabola through three points around index [i]. */
fun vertex(i: Int, before: Double, at: Double, after: Double): Double {
    val curvature = before - 2 * at + after
    return if (curvature == 0.0) i.toDouble() else i + 0.5 * (before - after) / curvature
}

/** Natural logarithm that stays finite at zero. */
fun safeLn(x: Double) = ln(x + 1e-30)
