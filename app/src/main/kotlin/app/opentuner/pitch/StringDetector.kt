package app.opentuner.pitch

/**
 * Finds the note of a plucked string from how often its waveform repeats (autocorrelation).
 *
 * A string's overtones are multiples of the note and can be louder than the note itself,
 * especially for low strings through a phone microphone. They all repeat together at the
 * period of the note, so this still works when the fundamental is weak.
 *
 * On thick strings the high overtones are sharp and fade first, which would make the reading
 * start sharp and then settle. So the note is found with all of them, then measured again with
 * only the lowest ones.
 *
 * Notes below [lowestHz] are not found.
 */
class StringDetector(private val sampleRate: Int, private val lowestHz: Double) : PitchDetector {
    override val frameSize = 8192

    private val window = hannWindow(frameSize)
    private val fft = Fft(2 * frameSize)
    private val shortest = (sampleRate / MAX_HZ).toInt()
    private val longest = (sampleRate / lowestHz).toInt()

    /** Autocorrelation of the window, to undo its effect on that of the signal. */
    private val windowCorrelation = DoubleArray(longest + 2) { lag ->
        (0 until frameSize - lag).sumOf { window[it] * window[it + lag] }
    }
    private val correlation = DoubleArray(longest + 2)
    private val spectrum = DoubleArray(frameSize + 1)

    override fun detect(frame: FloatArray): Tone? {
        fft.transform(frame, window)
        for (i in spectrum.indices) spectrum[i] = fft.re[i] * fft.re[i] + fft.im[i] * fft.im[i]
        val power = correlate(HIGH_CUT_HZ)
        if (power < MIN_POWER) return null

        // Skip the peak at zero, then take the first peak about as high as the highest one:
        // later ones are multiples of the period.
        var start = 1
        while (start <= longest && correlation[start] > 0) start++
        start = maxOf(start, shortest)
        val peaks = (start..longest).filter {
            correlation[it] > correlation[it - 1] && correlation[it] >= correlation[it + 1]
        }
        val highest = peaks.maxOfOrNull { correlation[it] } ?: return null
        if (highest < MIN_CLARITY) return null
        val peak = peaks.first { correlation[it] >= highest * SAME_HEIGHT }

        correlate(sampleRate.toDouble() / peak * MEASURED_PARTIALS)
        val near = maxOf(1, peak / 30)
        val exact = (peak - near..minOf(longest, peak + near)).maxBy { correlation[it] }
        val period = vertex(exact, correlation[exact - 1], correlation[exact], correlation[exact + 1])
        return Tone(sampleRate / period, power)
    }

    /**
     * Fills [correlation] from the [spectrum] up to [highCut] Hz, scaled to 1 at lag 0, and
     * returns the mean power in that band.
     */
    private fun correlate(highCut: Double): Double {
        val low = (lowestHz * LOW_CUT_RATIO * fft.size / sampleRate).toInt()
        val high = (highCut * fft.size / sampleRate).toInt()
        for (i in 0..fft.size / 2) {
            val p = if (i in low..high) spectrum[i] else 0.0
            fft.re[i] = p
            if (i > 0) fft.re[fft.size - i] = p
        }
        fft.im.fill(0.0)
        // The spectrum is real and symmetric, so a forward transform is also the inverse.
        fft.transform()
        val total = fft.re[0]
        if (total <= 0) return 0.0
        for (lag in correlation.indices) {
            correlation[lag] = fft.re[lag] / total * windowCorrelation[0] / windowCorrelation[lag]
        }
        return total / fft.size / windowCorrelation[0]
    }

    private companion object {
        /** Above the E5 of a violin tuned well too high. */
        const val MAX_HZ = 1000.0

        /** The low cut is just under the lowest note. */
        const val LOW_CUT_RATIO = 0.94

        /** Leaves a high string at least three partials, which tell it from its octave. */
        const val HIGH_CUT_HZ = 2400.0

        /** The note and its first overtones; the half falls between two of them. */
        const val MEASURED_PARTIALS = 4.5

        /** -80 dBFS: roughly the level of a quiet room. */
        const val MIN_POWER = 1e-8
        const val MIN_CLARITY = 0.8
        const val SAME_HEIGHT = 0.95
    }
}
