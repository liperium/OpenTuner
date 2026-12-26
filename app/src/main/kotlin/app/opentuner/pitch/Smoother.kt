package app.opentuner.pitch

/** Gives the median of the latest tones, once enough of them agree. */
internal class Smoother {
    private val recent = ArrayDeque<Double>()
    private var lastPower = 0.0
    private var missing = 0

    fun add(tone: Tone?): Double? {
        missing = if (tone == null) missing + 1 else 0
        if (tone == null && missing <= MAX_GAP) return null

        val isPluck = tone != null && tone.power > lastPower * PLUCK_POWER_RATIO
        lastPower = tone?.power ?: 0.0
        if (tone == null || isPluck) {
            recent.clear()
            return null
        }
        recent.addLast(tone.frequency)
        if (recent.size > HISTORY) recent.removeFirst()

        val same = recent.filter { isSameNote(it, tone.frequency) }
        return if (same.size >= MIN_AGREEING) same.sorted()[same.size / 2] else null
    }

    private companion object {
        val HISTORY = Listener.steps(seconds = 0.3)
        val MIN_AGREEING = Listener.steps(seconds = 0.125)
    }
}
