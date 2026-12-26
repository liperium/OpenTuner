package app.opentuner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.lifecycle.ViewModel
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup
import app.opentuner.music.Note
import app.opentuner.music.Pitch
import app.opentuner.music.STANDARD_A4
import app.opentuner.music.Tuning
import app.opentuner.pitch.Listener

/** What the tuner screen shows. Survives rotation. */
class TunerModel : ViewModel() {
    var instrument by mutableStateOf(Instrument.KALIMBA)
        private set
    var setup by mutableStateOf(instrument.setup(null))
        private set

    /** The frequency of A4 that every note is compared with, in Hz. */
    var a4 by mutableIntStateOf(STANDARD_A4)
        private set

    /** The tunings that the player made for the current instrument. */
    var customSetups by mutableStateOf(emptyList<Setup>())

    /** The note the player chose to tune, if any. */
    var locked by mutableStateOf<Pitch?>(null)
        private set

    /** The last note heard; kept after it fades. */
    var note by mutableStateOf<Note?>(null)
        private set
    var sounding by mutableStateOf(false)
        private set
    val inTune get() = sounding && note?.tuning == Tuning.IN_TUNE
    var micFailed by mutableStateOf(false)

    /** Consecutive readings of the current pitch. */
    private var held = 0

    private val marksByInstrument = Instrument.entries.associateWith { mutableStateMapOf<Pitch, Tuning>() }
    private val currentMarks: SnapshotStateMap<Pitch, Tuning> get() = marksByInstrument.getValue(instrument)

    /** The last result for each tine or string of the current instrument. */
    val marks: Map<Pitch, Tuning> get() = currentMarks

    fun choose(instrument: Instrument, setup: Setup) {
        // Also called when the activity is recreated, which must not lose the lock.
        if (instrument == this.instrument && setup == this.setup) return
        // The same tine or string may now have another note, so old results mean nothing.
        if (instrument == this.instrument) resetMarks()
        this.instrument = instrument
        this.setup = setup
        locked = null
        clearNote()
    }

    fun tuneTo(a4: Int) {
        // Also called when the activity is recreated, which must not lose the results.
        if (a4 == this.a4) return
        this.a4 = a4
        marksByInstrument.values.forEach { it.clear() }
        clearNote()
    }

    /** Locks onto [pitch], or unlocks it if it was already locked. */
    fun toggleLock(pitch: Pitch) {
        locked = pitch.takeIf { it != locked }
        clearNote()
    }

    fun onPitch(frequency: Double?) {
        val target = frequency?.let { locked ?: instrument.method.target(it, setup.notes, a4) }
        if (frequency == null || target == null) {
            sounding = false
            held = 0
            return
        }
        val isSame = held > 0 && target == note?.pitch
        val heard = Note(target, frequency, a4, wasInTune = isSame && inTune)
        held = if (isSame) held + 1 else 1
        note = heard
        sounding = true
        if (held >= READINGS_TO_MARK && target in setup.notes) currentMarks[target] = heard.tuning
    }

    fun resetMarks() = currentMarks.clear()

    private fun clearNote() {
        note = null
        sounding = false
        held = 0
    }

    companion object {
        /** Long enough that voices and knocks do not leave marks. */
        val READINGS_TO_MARK = Listener.steps(seconds = 0.25)
    }
}
