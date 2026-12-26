package app.opentuner.audio

import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup
import app.opentuner.music.Pitch
import app.opentuner.music.Tuning
import app.opentuner.pitch.Listener.Companion.SAMPLE_RATE
import app.opentuner.pitch.Listener.Companion.STEP
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.log10

/** One recording: the sound, and for each frame what was detected and what the [model] showed. */
class Take(private val model: TunerModel) {
    private val sound = ArrayList<FloatArray>()
    private val rows = ArrayList<String>()
    private var samples = 0
    private var start: State? = null
    private var last: State? = null

    var source = 0
        private set
    val seconds get() = samples.toDouble() / SAMPLE_RATE

    /** What the player can change, or change by playing, while recording. */
    private class State(model: TunerModel) {
        val instrument: Instrument = model.instrument
        val setup: Setup = model.setup
        val a4 = model.a4
        val locked = model.locked
        val marks: Map<Pitch, Tuning> = model.marks.toMap()

        val tuning get() = "${setup.id} ${setup.notes.joinToString(" ")}".trim()

        fun changesFrom(old: State) = buildList {
            if (instrument != old.instrument) add("instrument $instrument")
            if (setup != old.setup) add("tuning $tuning")
            if (a4 != old.a4) add("A4 $a4")
            if (locked != old.locked) add(if (locked == null) "unlocked" else "locked $locked")
            if (instrument == old.instrument) {
                for ((pitch, tuning) in marks) if (old.marks[pitch] != tuning) add("marked $pitch $tuning")
                if (marks.isEmpty() && old.marks.isNotEmpty()) add("marks cleared")
            }
        }
    }

    fun add(frame: Frame) {
        // The first frame is kept whole, so that detecting again in the file gives the same readings.
        val new = if (sound.isEmpty()) frame.sound else frame.sound.copyOfRange(frame.sound.size - STEP, frame.sound.size)
        sound += new
        samples += new.size
        source = frame.source

        val state = State(model)
        if (start == null) start = state
        val events = last?.let(state::changesFrom).orEmpty()
        last = state
        val note = model.note
        rows += listOf(
            number(3, (samples - frame.sound.size / 2.0) / SAMPLE_RATE),
            number(1, decibels(new.sumOf { it.toDouble() * it } / new.size)),
            number(3, frame.heard.tone?.frequency),
            number(1, frame.heard.tone?.let { decibels(it.power) }),
            number(3, frame.heard.steady),
            note?.pitch?.toString().orEmpty(),
            number(1, note?.cents),
            if (model.sounding) "yes" else "no",
            if (model.inTune) "yes" else "no",
            events.joinToString(", "),
        ).joinToString("\t")
    }

    /** The settings at the start, then a table of the readings. */
    fun log(about: Map<String, String>): String {
        val start = checkNotNull(start)
        val settings = about + mapOf(
            "instrument" to "${start.instrument}",
            "tuning" to start.tuning,
            "A4" to "${start.a4}",
            "locked" to "${start.locked ?: "no"}",
            "time" to "the middle of the ${sound.first().size} samples that were listened to",
        )
        return (settings.map { (name, value) -> "# $name: $value" } + COLUMNS.joinToString("\t") + rows)
            .joinToString("\n", postfix = "\n")
    }

    /** The samples as they came, in 32-bit floats. */
    fun wav(): ByteArray {
        val data = samples * Float.SIZE_BYTES
        return ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()).putInt(36 + data).put("WAVEfmt ".toByteArray()).putInt(16)
            putShort(3).putShort(1).putInt(SAMPLE_RATE).putInt(SAMPLE_RATE * Float.SIZE_BYTES)
            putShort(4).putShort(32).put("data".toByteArray()).putInt(data)
            for (part in sound) for (sample in part) putFloat(sample)
        }.array()
    }

    private fun decibels(power: Double) = 10 * log10(power + 1e-20)

    /** With a point in every language. */
    private fun number(digits: Int, value: Double?) = value?.let { "%.${digits}f".format(Locale.ROOT, it) }.orEmpty()

    private companion object {
        val COLUMNS = listOf(
            "time_s", "level_db", "detected_hz", "detected_db", "steady_hz", "note", "cents", "sounding", "green", "event",
        )
    }
}
