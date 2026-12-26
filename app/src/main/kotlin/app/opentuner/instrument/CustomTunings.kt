package app.opentuner.instrument

import app.opentuner.music.Pitch

const val MAX_STRINGS = 10
const val MAX_NAME_LENGTH = 30

private const val CUSTOM_ID = "CUSTOM_"

/** Far longer than any tuning, so that pasting a whole book stays cheap. */
private const val MAX_TEXT_LENGTH = 10_000

/** Such as: Open Tuner: guitar “CGCGCE” [C2 G2 C3 G3 C4 E4] */
private val TUNING_TEXT = Regex("""Open Tuner:[\s\p{Z}]*(\w+)[\s\p{Z}]*“([^”]*)”[\s\p{Z}]*\[([^\]]*)\]""", RegexOption.IGNORE_CASE)
private val BLANKS = Regex("""[\p{Z}\p{Cc}]+""")
private val INVISIBLE = Regex("""[\p{Cf}\p{Cs}\p{Co}]""")
private val QUOTES = Regex("[“”]")

/** What was found in a text that should hold a tuning. */
sealed interface ReadTuning {
    data class Valid(val setup: Setup) : ReadTuning
    enum class Invalid : ReadTuning { NOT_A_TUNING, OTHER_INSTRUMENT, STRING_COUNT, OUT_OF_RANGE }
}

/** A tuning made by the player. Without a [name] it is named after its notes. */
fun customSetup(id: String, name: String, notes: List<Pitch>) =
    Setup(id, Label.Typed(clean(name).ifEmpty { noteNames(notes) }), notes)

val Setup.isCustom get() = label is Label.Typed

/** The name that the player gave, or nothing if it only repeats the notes. */
val Setup.givenName get() = (label as? Label.Typed)?.text?.takeIf { it != noteNames(notes) }.orEmpty()

/** The notes in short, such as "DADGBE". */
fun noteNames(notes: List<Pitch>) = notes.joinToString("") { it.name }

/** An id that none of the player's [setups] has. */
fun newCustomId(setups: List<Setup>) =
    generateSequence(1) { it + 1 }.map { "$CUSTOM_ID$it" }.first { id -> setups.none { it.id == id } }

/** [setup], made by the player, as a line of text to share or store. */
fun writeTuning(instrument: Instrument, setup: Setup): String {
    val name = (setup.label as Label.Typed).text
    return "Open Tuner: ${instrument.name.lowercase()} “$name” [${setup.notes.joinToString(" ")}]"
}

/** Finds a tuning of [instrument] anywhere in [text], which can come from anyone. */
fun readTuning(instrument: Instrument, text: String, id: String = ""): ReadTuning {
    val match = TUNING_TEXT.find(text.take(MAX_TEXT_LENGTH)) ?: return ReadTuning.Invalid.NOT_A_TUNING
    val (instrumentName, name, noteList) = match.destructured
    val range = instrument.method.customNotes
    if (range == null || !instrumentName.equals(instrument.name, ignoreCase = true)) {
        return ReadTuning.Invalid.OTHER_INSTRUMENT
    }
    val notes = noteList.split(BLANKS).filter { it.isNotEmpty() }
        .map { Pitch.parse(it) ?: return ReadTuning.Invalid.NOT_A_TUNING }
    return when {
        notes.size !in 1..MAX_STRINGS -> ReadTuning.Invalid.STRING_COUNT
        notes.any { it.midi !in range } -> ReadTuning.Invalid.OUT_OF_RANGE
        else -> ReadTuning.Valid(customSetup(id, name, notes))
    }
}

/** The player's [setups], one per line: the id, then the same text as when sharing. */
fun writeSetups(instrument: Instrument, setups: List<Setup>) =
    setups.joinToString("\n") { "${it.id} ${writeTuning(instrument, it)}" }

/** Reads [writeSetups] back, without the lines that are damaged. */
fun readSetups(instrument: Instrument, stored: String) = stored.lines().mapNotNull { line ->
    val id = line.substringBefore(' ')
    if (!id.startsWith(CUSTOM_ID)) return@mapNotNull null
    (readTuning(instrument, line, id) as? ReadTuning.Valid)?.setup
}.distinctBy { it.id }

/** One short line without invisible characters, nor the quotes that surround it in [writeTuning]. */
private fun clean(name: String) = name
    .replace(INVISIBLE, "").replace(BLANKS, " ").replace(QUOTES, "\"").trim()
    .take(MAX_NAME_LENGTH).dropLastWhile { it.isHighSurrogate() }.trimEnd()
