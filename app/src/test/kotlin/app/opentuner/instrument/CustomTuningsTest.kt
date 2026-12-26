package app.opentuner.instrument

import app.opentuner.instrument.ReadTuning.Invalid
import app.opentuner.instrument.ReadTuning.Valid
import app.opentuner.music.Pitch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CustomTuningsTest {
    private val guitar = Instrument.GUITAR
    private val notes = listOf(36, 43, 48, 55, 60, 64).map(::Pitch)

    private fun read(text: String, instrument: Instrument = guitar) = readTuning(instrument, text)

    private fun name(setup: Setup) = (setup.label as Label.Typed).text

    @Test
    fun sharedTextIsReadable() {
        val setup = customSetup("", "", notes)
        assertEquals("Open Tuner: guitar “CGCGCE” [C2 G2 C3 G3 C4 E4]", writeTuning(guitar, setup))
        assertEquals("", setup.givenName)
    }

    @Test
    fun sharedTextIsReadBack() {
        for (name in listOf("", "Rain", "Rain [2] “loud” \"x\"", "Pluie d'été 🎸", "🎸".repeat(40), "a".repeat(29) + "🎸")) {
            val setup = customSetup("", name, notes)
            assertEquals(Valid(setup), read(writeTuning(guitar, setup)))
        }
        for (instrument in Instrument.entries.filter { it.method.customNotes != null }) {
            for (built in instrument.setups) {
                val setup = customSetup("", "", built.notes)
                assertEquals(Valid(setup), read(writeTuning(instrument, setup), instrument))
            }
        }
    }

    @Test
    fun sharedTextIsTheSameInEveryLanguage() {
        val setup = customSetup("", "Été", listOf(55, 62).map(::Pitch))
        val phone = Locale.getDefault()
        try {
            // Turkish has another lower case for I, and Arabic can have other digits.
            for (language in listOf("en", "fr-CA", "fr-FR", "tr", "ar-EG-u-nu-arab")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals("Open Tuner: violin “Été” [G3 D4]", writeTuning(Instrument.VIOLIN, setup))
                assertEquals(Valid(setup), read("Open Tuner: VIOLIN “Été” [G3 D4]", Instrument.VIOLIN))
            }
        } finally {
            Locale.setDefault(phone)
        }
    }

    @Test
    fun surroundingTextAndSpacesAreTolerated() {
        val text = "Try this!\n> open tuner:\n Guitar  “Rain”\u00a0[ C2 G2\n\tF#3  ]\nSee you"
        assertEquals(Valid(customSetup("", "Rain", listOf(36, 43, 54).map(::Pitch))), read(text))
    }

    @Test
    fun invalidTextIsRejected() {
        for (text in listOf(
            "", "C2 G2", "Open Tuner: guitar “x”", "Open Tuner: guitar “x” [C2 H2]", "Open Tuner: guitar “x” [C2 -5]",
            "Open Tuner: guitar “x” [C2, G2]", "Open Tuner: guitar “x” [C99999999999]", "Open Tuner: guitar “x [C2",
        )) assertEquals(text, Invalid.NOT_A_TUNING, read(text))
        assertEquals(Invalid.OTHER_INSTRUMENT, read("Open Tuner: bass “x” [E1 A1 D2 G2]"))
        assertEquals(Invalid.OTHER_INSTRUMENT, read("Open Tuner: kalimba “x” [C4]", Instrument.KALIMBA))
    }

    @Test
    fun stringsAreLimited() {
        fun count(n: Int) = read("Open Tuner: guitar “x” [${"E2 ".repeat(n)}]")
        assertEquals(Invalid.STRING_COUNT, count(0))
        assertTrue(count(1) is Valid)
        assertTrue(count(10) is Valid)
        assertEquals(Invalid.STRING_COUNT, count(11))
    }

    @Test
    fun notesAreLimitedByTheTuningMethod() {
        fun note(note: String, instrument: Instrument) =
            read("Open Tuner: ${instrument.name} “x” [$note]", instrument)
        assertTrue(note("A1", guitar) is Valid)
        assertTrue(note("E5", guitar) is Valid)
        assertEquals(Invalid.OUT_OF_RANGE, note("G♯1", guitar))
        assertEquals(Invalid.OUT_OF_RANGE, note("F5", guitar))
        assertTrue(note("B0", Instrument.BASS) is Valid)
        assertEquals(Invalid.OUT_OF_RANGE, note("A♯0", Instrument.BASS))
        assertNull(Instrument.KALIMBA.method.customNotes)
    }

    @Test
    fun hostileNamesAreCleaned() {
        assertEquals("a b c", name(customSetup("", " a\n\r\u0000b\u2028\u202E\u200B c\uD83C ", notes)))
        assertEquals("x".repeat(MAX_NAME_LENGTH), name(customSetup("", "x".repeat(5000), notes)))
        assertEquals("CGCGCE", name(customSetup("", "\n\u200B\t", notes)))
        val read = read("Open Tuner: guitar “a\nCUSTOM_1 b” [C2]") as Valid
        assertEquals("a CUSTOM_1 b", name(read.setup))
    }

    @Test
    fun hugeTextsAreRejectedQuickly() {
        for (part in listOf("Open Tuner: guitar “", "Open Tuner: guitar “x” [", "C2 ", " ", "[")) {
            assertEquals(Invalid.NOT_A_TUNING, read(part.repeat(200_000)))
        }
        assertEquals(Invalid.NOT_A_TUNING, read("Open Tuner: guitar “x” [${"C2 ".repeat(500_000)}]"))
    }

    @Test
    fun storedSetupsAreReadBackInOrder() {
        val setups = listOf(customSetup("CUSTOM_2", "Rain\nSnow", notes), customSetup("CUSTOM_1", "", notes.take(1)))
        assertEquals(setups, readSetups(guitar, writeSetups(guitar, setups)))
        assertEquals(emptyList<Setup>(), readSetups(guitar, writeSetups(guitar, emptyList())))
    }

    @Test
    fun damagedStoredSetupsAreSkipped() {
        val good = customSetup("CUSTOM_3", "", notes)
        val line = writeSetups(guitar, listOf(good))
        val stored = listOf(
            "CUSTOM_1", "CUSTOM_2 Open Tuner: guitar “x” [C9]", "", line.replace("CUSTOM_3", "STANDARD"), line,
            line.replace("G2", "A2"), line.dropLast(1).replace("_3", "_4"), "\u0000",
        ).joinToString("\n")
        assertEquals(listOf(good), readSetups(guitar, stored))
    }

    @Test
    fun newIdsAreFree() {
        assertEquals("CUSTOM_1", newCustomId(emptyList()))
        assertEquals("CUSTOM_2", newCustomId(listOf(customSetup("CUSTOM_3", "", notes), customSetup("CUSTOM_1", "", notes))))
        assertFalse(Instrument.entries.any { instrument -> instrument.setups.any { it.id.startsWith("CUSTOM") } })
    }
}
