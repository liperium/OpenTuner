package app.opentuner.instrument

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.opentuner.R
import app.opentuner.music.Pitch

/** A size or tuning of an instrument. [notes] go from left to right as drawn; none means any note. */
data class Setup(val id: String, val label: Label, val notes: List<Pitch>) {
    constructor(id: String, @StringRes label: Int, notes: List<Pitch>) : this(id, Label.Resource(label), notes)
}

/** How an instrument is drawn. */
enum class Look { TINES, FRETTED, FRETLESS, KEYS }

/** To add a string instrument, add it here with an icon. The defaults suit a plucked one with frets. */
enum class Instrument(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val setups: List<Setup>,
    val defaultSetup: String = setups.first().id,
    val look: Look = Look.FRETTED,
    val method: TuningMethod = StringMethod.Default,
    @param:StringRes val prompt: Int = R.string.pluck_string,
) {
    KALIMBA(
        R.string.kalimba, R.drawable.ic_kalimba,
        setups = listOf(
            Setup("KEYS_17", R.string.keys_17, kalimba(lowest = 60)),
            Setup("KEYS_21", R.string.keys_21, kalimba(lowest = 53)),
        ),
        defaultSetup = "KEYS_21",
        look = Look.TINES,
        method = TineMethod,
        prompt = R.string.pluck_tine,
    ),
    GUITAR(
        R.string.guitar, R.drawable.ic_guitar,
        setups = listOf(
            Setup("STANDARD", R.string.standard, strings(40, 45, 50, 55, 59, 64)),
            Setup("HALF_STEP_DOWN", R.string.half_step_down, strings(39, 44, 49, 54, 58, 63)),
            Setup("D_STANDARD", R.string.d_standard, strings(38, 43, 48, 53, 57, 62)),
            Setup("DROP_D", R.string.drop_d, strings(38, 45, 50, 55, 59, 64)),
            Setup("DROP_C", R.string.drop_c, strings(36, 43, 48, 53, 57, 62)),
            Setup("DADGAD", R.string.dadgad, strings(38, 45, 50, 55, 57, 62)),
            Setup("OPEN_G", R.string.open_g, strings(38, 43, 50, 55, 59, 62)),
            Setup("OPEN_D", R.string.open_d, strings(38, 45, 50, 54, 57, 62)),
        ),
        defaultSetup = "D_STANDARD",
    ),
    BASS(
        R.string.bass, R.drawable.ic_bass,
        setups = listOf(
            Setup("STANDARD", R.string.standard, strings(28, 33, 38, 43)),
            Setup("DROP_D", R.string.drop_d, strings(26, 33, 38, 43)),
            Setup("D_STANDARD", R.string.d_standard, strings(26, 31, 36, 41)),
            Setup("STRINGS_5", R.string.strings_5, strings(23, 28, 33, 38, 43)),
        ),
        method = StringMethod.Bass,
    ),
    UKULELE(
        R.string.ukulele, R.drawable.ic_ukulele,
        setups = listOf(
            Setup("HIGH_G", R.string.high_g, strings(67, 60, 64, 69)),
            Setup("LOW_G", R.string.low_g, strings(55, 60, 64, 69)),
            Setup("D_TUNING", R.string.d_tuning, strings(69, 62, 66, 71)),
            Setup("BARITONE", R.string.baritone, strings(50, 55, 59, 64)),
        ),
    ),
    VIOLIN(
        R.string.violin, R.drawable.ic_violin,
        setups = listOf(Setup("STANDARD", R.string.standard, strings(55, 62, 69, 76))),
        look = Look.FRETLESS,
        prompt = R.string.play_string,
    ),
    VIOLA(
        R.string.viola, R.drawable.ic_viola,
        setups = listOf(Setup("STANDARD", R.string.standard, strings(48, 55, 62, 69))),
        look = Look.FRETLESS,
        prompt = R.string.play_string,
    ),
    CELLO(
        R.string.cello, R.drawable.ic_cello,
        setups = listOf(Setup("STANDARD", R.string.standard, strings(36, 43, 50, 57))),
        look = Look.FRETLESS,
        prompt = R.string.play_string,
    ),
    BANJO(
        R.string.banjo, R.drawable.ic_banjo,
        setups = listOf(
            Setup("OPEN_G", R.string.open_g, strings(67, 50, 55, 59, 62)),
            Setup("DOUBLE_C", R.string.double_c, strings(67, 48, 55, 60, 62)),
            Setup("OPEN_D", R.string.open_d, strings(66, 50, 54, 57, 62)),
        ),
    ),
    MANDOLIN(
        R.string.mandolin, R.drawable.ic_mandolin,
        setups = listOf(Setup("STANDARD", R.string.standard, strings(55, 62, 69, 76))),
    ),
    CHROMATIC(
        R.string.chromatic, R.drawable.ic_chromatic,
        setups = listOf(Setup("ALL", R.string.all_notes, notes = emptyList())),
        look = Look.KEYS,
        method = ChromaticMethod,
        prompt = R.string.play_note,
    );

    fun setup(id: String?) =
        setups.find { it.id == id } ?: setups.first { it.id == defaultSetup }

    /** The notes of [setup] in short: "DADGBE", or "F3–E6" for the many tines of a kalimba. */
    fun summary(setup: Setup) = when (look) {
        Look.TINES -> setup.notes.sortedBy { it.midi }.let { "${it.first()}–${it.last()}" }
        Look.FRETTED, Look.FRETLESS, Look.KEYS -> noteNames(setup.notes)
    }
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
