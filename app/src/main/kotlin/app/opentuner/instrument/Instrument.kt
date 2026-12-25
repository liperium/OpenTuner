package app.opentuner.instrument

import androidx.annotation.StringRes
import app.opentuner.R
import app.opentuner.music.Pitch

/** A size or tuning of an instrument. [notes] go from left to right as drawn. */
class Setup(val id: String, @param:StringRes val label: Int, val notes: List<Pitch>)

/** To add an instrument, add it here and give it a drawing in InstrumentPanel. */
enum class Instrument(
    @param:StringRes val label: Int,
    @param:StringRes val prompt: Int,
    @param:StringRes val hint: Int,
    val method: TuningMethod,
    val defaultSetup: String,
    val setups: List<Setup>,
) {
    KALIMBA(
        R.string.kalimba, R.string.pluck_tine, R.string.kalimba_hint, TineMethod,
        defaultSetup = "KEYS_21",
        setups = listOf(
            Setup("KEYS_17", R.string.keys_17, kalimba(lowest = 60)),
            Setup("KEYS_21", R.string.keys_21, kalimba(lowest = 53)),
        ),
    ),
    GUITAR(
        R.string.guitar, R.string.pluck_string, R.string.guitar_hint, StringMethod,
        defaultSetup = "D_STANDARD",
        setups = listOf(
            Setup("STANDARD", R.string.guitar_standard, strings(40, 45, 50, 55, 59, 64)),
            Setup("D_STANDARD", R.string.guitar_d_standard, strings(38, 43, 48, 53, 57, 62)),
            Setup("DROP_D", R.string.guitar_drop_d, strings(38, 45, 50, 55, 59, 64)),
            Setup("DROP_C", R.string.guitar_drop_c, strings(36, 43, 48, 53, 57, 62)),
        ),
    );

    fun setup(id: String?) =
        setups.find { it.id == id } ?: setups.first { it.id == defaultSetup }
}

private fun strings(vararg midi: Int) = midi.map(::Pitch)

/**
 * A kalimba in C going up to E6. The lowest tine is in the middle, and the scale goes up
 * alternately to the left and to the right.
 */
private fun kalimba(lowest: Int): List<Pitch> {
    val scale = (lowest..88).map(::Pitch).filter { it.degree.length == 1 }
    return scale.filterIndexed { i, _ -> i % 2 == 1 }.reversed() + scale.filterIndexed { i, _ -> i % 2 == 0 }
}
