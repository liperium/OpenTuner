package app.opentuner.recording

import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import app.opentuner.music.Note
import app.opentuner.music.Pitch
import app.opentuner.pitch.Listener
import app.opentuner.pitch.Listener.Companion.SAMPLE_RATE
import app.opentuner.pitch.Listener.Companion.STEP
import app.opentuner.pitch.hearAll
import javazoom.jl.decoder.Bitstream
import javazoom.jl.decoder.Decoder
import javazoom.jl.decoder.SampleBuffer
import kotlin.math.pow

/** A [pitch] that sounds clearly during [seconds], from just after the pluck until it fades. */
class PlayedNote(val pitch: Pitch, val seconds: ClosedFloatingPointRange<Double>)

infix fun String.at(seconds: ClosedFloatingPointRange<Double>) =
    PlayedNote(requireNotNull(Pitch.parse(this)) { "$this is not a note" }, seconds)

/** What the tuner shows for one frame of sound, with its [middle] in seconds. */
class Reading(val middle: Double, val note: Note?, val inTune: Boolean)

/**
 * The file [name].mp3 of the test resources, made by tools/add-recording.sh, which also gives the
 * [gain] in dB. Set [chromatic] to false if notes are out of the range of the chromatic tuner.
 */
class Recording(
    val name: String,
    val instrument: Instrument,
    private val setup: String,
    private val gain: Int,
    val notes: List<PlayedNote>,
    val chromatic: Boolean = true,
) {
    init {
        require(instrument.setups.any { it.id == setup }) { "$instrument has no setup $setup" }
    }

    override fun toString() = name

    /** Plays the recording to the tuner set to [instrument]. */
    fun readings(instrument: Instrument): List<Reading> {
        val listener = Listener(instrument.method::createDetector)
        val model = TunerModel()
        model.choose(instrument, instrument.setup(setup))
        return listener.hearAll(decode()).mapIndexed { i, heard ->
            model.onPitch(heard.steady)
            Reading((i * STEP + listener.frame.size / 2.0) / SAMPLE_RATE, model.note.takeIf { model.sounding }, model.inTune)
        }
    }

    /** The samples at the level that the microphone gave. */
    private fun decode(): FloatArray {
        val stream = checkNotNull(javaClass.getResourceAsStream("/recordings/$name.mp3")) { "No $name.mp3" }
        val scale = (10.0.pow(-gain / 20.0) / -Short.MIN_VALUE.toDouble()).toFloat()
        val sound = ArrayList<Float>()
        stream.use {
            val bitstream = Bitstream(it)
            val decoder = Decoder()
            while (true) {
                val header = bitstream.readFrame() ?: break
                val samples = decoder.decodeFrame(header, bitstream) as SampleBuffer
                check(samples.sampleFrequency == SAMPLE_RATE && samples.channelCount == 1) {
                    "$name.mp3 is not 48 kHz mono; use tools/add-recording.sh"
                }
                for (i in 0 until samples.bufferLength) sound += samples.buffer[i] * scale
                bitstream.closeFrame()
            }
        }
        return sound.toFloatArray()
    }
}
