package app.opentuner.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import app.opentuner.R
import app.opentuner.TunerModel
import app.opentuner.instrument.Look
import app.opentuner.music.Tuning

/**
 * The drawing of the instrument with its results. Tapping a note locks onto it if the instrument
 * allows that.
 */
@Composable
fun InstrumentPanel(model: TunerModel, modifier: Modifier) {
    val instrument = model.instrument
    val notes = model.setup.notes
    val description = if (notes.isEmpty()) stringResource(R.string.keys_description) else stringResource(
        R.string.drawing_description,
        stringResource(instrument.label),
        stringResource(model.setup.label),
        notes.count { model.marks[it] == Tuning.IN_TUNE },
        notes.size,
    )
    val lockActions = if (!instrument.method.canLock) emptyList() else notes.map {
        CustomAccessibilityAction(stringResource(R.string.lock_action, it.toString())) {
            model.toggleLock(it)
            true
        }
    }
    val lockOnTap = if (!instrument.method.canLock) Modifier else Modifier.pointerInput(notes) {
        detectTapGestures {
            // Every drawing gives every note a column of the same width.
            val column = (it.x / size.width * notes.size).toInt().coerceIn(notes.indices)
            model.toggleLock(notes[column])
        }
    }
    val drawing = modifier.then(lockOnTap).semantics {
        contentDescription = description
        customActions = lockActions
    }
    val playing = model.note.takeIf { model.sounding }
    when (instrument.look) {
        Look.TINES -> KalimbaDrawing(notes, model.marks, playing, drawing)
        Look.FRETTED, Look.FRETLESS -> StringsDrawing(
            notes, frets = instrument.look == Look.FRETTED, model.marks, playing, model.locked, drawing,
        )
        Look.KEYS -> KeysDrawing(playing, drawing)
    }
}
