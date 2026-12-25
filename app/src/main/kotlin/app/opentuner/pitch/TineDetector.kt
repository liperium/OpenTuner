package app.opentuner.pitch

/**
 * Finds the fundamental of a kalimba tine in one frame of audio.
 *
 * A tine sounds as a nearly pure fundamental plus an inharmonic overtone about 5 to 7 times
 * higher that fades quickly. So the strongest spectral peak is the note, unless it is that
 * overtone.
 */
class TineDetector(private val sampleRate: Int) : PitchDetector {
    override val frameSize = FRAME_SIZE

    private val window = hannWindow(FRAME_SIZE)
    private val fft = Fft(FFT_SIZE)
    private val power = DoubleArray(FFT_SIZE / 2)

    private val minBin = bin(MIN_HZ)
    private val maxBin = bin(MAX_HZ)
    private val sorted = DoubleArray(maxBin - minBin + 1)

    override fun detect(frame: FloatArray): Tone? {
        computeSpectrum(frame)

        val strongest = strongestPeak(minBin, maxBin) ?: return null
        power.copyInto(sorted, 0, minBin, maxBin + 1)
        sorted.sort()
        val threshold = maxOf(MIN_POWER, sorted[sorted.size / 2] * MIN_PEAK_TO_NOISE)
        if (power[strongest] < threshold) return null

        val peak = fundamentalBelow(strongest, threshold) ?: strongest
        val exact = vertex(peak, safeLn(power[peak - 1]), safeLn(power[peak]), safeLn(power[peak + 1]))
        return Tone(exact * sampleRate / FFT_SIZE, power[peak])
    }

    /** If [peak] looks like a tine's overtone, returns the peak of its fundamental. */
    private fun fundamentalBelow(peak: Int, threshold: Double): Int? {
        val from = maxOf(minBin, (peak / MAX_OVERTONE_RATIO).toInt())
        val to = (peak / MIN_OVERTONE_RATIO).toInt()
        if (to <= from) return null
        val candidate = strongestPeak(from, to) ?: return null
        // Most tines are tuned below HIGHEST_TINE_HZ. Under it, a lower peak is more likely
        // another tine still ringing, so ask for stronger evidence.
        val ratio = if (peak > bin(HIGHEST_TINE_HZ)) 0.001 else 0.1
        return candidate.takeIf { power[it] >= maxOf(threshold, power[peak] * ratio) }
    }

    private fun strongestPeak(from: Int, to: Int): Int? {
        var best: Int? = null
        for (i in from..to) {
            val p = power[i]
            if (p > power[i - 1] && p >= power[i + 1] && (best == null || p > power[best])) best = i
        }
        return best
    }

    private fun bin(hz: Double) = (hz * FFT_SIZE / sampleRate).toInt()

    private fun computeSpectrum(frame: FloatArray) {
        fft.transform(frame, window)
        // A Hann-windowed sine of amplitude A peaks at A * FRAME_SIZE / 4.
        val scale = 16.0 / (FRAME_SIZE.toDouble() * FRAME_SIZE)
        for (i in power.indices) power[i] = (fft.re[i] * fft.re[i] + fft.im[i] * fft.im[i]) * scale
    }

    private companion object {
        const val FRAME_SIZE = 8192
        const val FFT_SIZE = 2 * FRAME_SIZE
        const val MIN_HZ = 100.0
        const val MAX_HZ = 3000.0
        const val HIGHEST_TINE_HZ = 1400.0
        const val MIN_OVERTONE_RATIO = 4.5
        const val MAX_OVERTONE_RATIO = 7.2
        /** -80 dBFS: roughly the level of a quiet room. */
        const val MIN_POWER = 1e-8
        /** 25 dB above the median of the band; plain noise peaks near 12 dB. */
        const val MIN_PEAK_TO_NOISE = 316.0
    }
}
