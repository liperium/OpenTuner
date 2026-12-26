package app.opentuner.pitch

/**
 * Keeps only the peaks of a power spectrum that stand out from the noise around them, so that a
 * quiet note can be heard over the hiss and rumble of a phone's microphone.
 */
class NoiseFilter(size: Int) {
    private val original = DoubleArray(size)
    private val nearby = DoubleArray(2 * REACH + 1)

    /** Clears the bins of [spectrum] up to [last] that are not part of such a peak. */
    fun apply(spectrum: DoubleArray, last: Int) {
        spectrum.copyInto(original)
        spectrum.fill(0.0, 0, last + 1)
        for (i in 1..minOf(last, original.size - 2)) {
            if (original[i] <= original[i - 1] || original[i] < original[i + 1]) continue
            val from = maxOf(0, i - REACH)
            val to = minOf(original.size, i + REACH + 1)
            original.copyInto(nearby, 0, from, to)
            nearby.sort(0, to - from)
            // Not the median: the overtones of a low bass note fill more than half of the bins.
            val noise = nearby[(to - from) / 4]
            if (original[i] <= noise * MIN_PEAK_TO_NOISE) continue
            val start = maxOf(0, i - PEAK)
            original.copyInto(spectrum, start, start, minOf(last, i + PEAK) + 1)
        }
    }

    private companion object {
        /** Bins on each side to compare with: about 60 Hz. */
        const val REACH = 20

        /** Bins on each side that belong to a peak, given the Hann window and the padding. */
        const val PEAK = 4

        /** 19 dB above the lower quartile: noise alone rarely gets there. */
        const val MIN_PEAK_TO_NOISE = 80.0
    }
}
