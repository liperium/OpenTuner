package app.opentuner.pitch

/**
 * The last settled note, until another one is played or it has been silent for a while.
 *
 * The overtones of a string can outlast it over the noise, and then look like another note. But they
 * are softer than the string was, nothing was plucked, and they fade soon.
 */
internal class RingingNote {
    var frequency: Double? = null
        private set
    private var loudest = 0.0
    private var quietest = 0.0
    private var silent = 0
    private var overtonesInARow = 0

    /** Returns [tone], or if it is only an overtone of this note, what it tells about the note itself. */
    fun recognise(tone: Tone?): Tone? {
        silent = if (tone == null) silent + 1 else 0
        if (silent >= FORGET_AFTER) frequency = null
        if (tone == null) return null
        if (tone.power > quietest * PLUCK_POWER_RATIO) frequency = null

        val overtone = overtoneIn(tone)
        overtonesInARow = if (overtone == null) 0 else overtonesInARow + 1
        if (overtonesInARow > MAX_OVERTONES) frequency = null
        return if (overtone == null || frequency == null) tone else Tone(tone.frequency / overtone, tone.power)
    }

    fun remember(settled: Double, power: Double) {
        val isNew = frequency?.let { !isSameNote(it, settled) } ?: true
        frequency = settled
        loudest = if (isNew) power else maxOf(loudest, power)
        quietest = if (isNew) power else minOf(quietest, power)
    }

    private fun overtoneIn(tone: Tone): Double? {
        val note = frequency ?: return null
        if (tone.power * FADED_POWER_RATIO >= loudest) return null
        return OVERTONES.find { isSameNote(note * it, tone.frequency) }
    }

    private companion object {
        const val FADED_POWER_RATIO = 2.0

        /** Steps without any tone. */
        val FORGET_AFTER = Listener.steps(seconds = 0.25)

        /** Steps. An octave that lasts longer is a note, sung or blown. */
        val MAX_OVERTONES = Listener.steps(seconds = 1.5)

        /** What a detector finds, relative to the note, when few of its overtones are left. */
        val OVERTONES = listOf(2.0, 3.0, 4.0, 1 / 2.0, 1 / 3.0, 2 / 3.0)
    }
}
