package app.opentuner.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import app.opentuner.R
import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup
import app.opentuner.music.Tuning

/**
 * The drawing of the instrument with its results. Holding it opens the choice of setups, and
 * tapping a note locks onto it if the instrument allows that.
 */
@Composable
fun InstrumentPanel(model: TunerModel, onSetupChosen: (Setup) -> Unit, modifier: Modifier) {
    val instrument = model.instrument
    val notes = model.setup.notes
    val canLock = instrument.method.canLock
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    var menuAt by remember { mutableStateOf(IntOffset.Zero) }

    val tuned = notes.count { model.marks[it] == Tuning.IN_TUNE }
    val setupName = stringResource(model.setup.label)
    val description = stringResource(R.string.drawing_description, setupName, tuned, notes.size)
    val changeLabel = stringResource(R.string.change_setup)
    val lockActions = if (!canLock) emptyList() else notes.map {
        CustomAccessibilityAction(stringResource(R.string.lock_action, it.toString())) {
            model.toggleLock(it)
            true
        }
    }
    val gestures = Modifier
        .pointerInput(notes) {
            detectTapGestures(
                onLongPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuAt = it.round()
                    menuOpen = true
                },
                onTap = {
                    // Both drawings give every note a column of the same width.
                    val column = (it.x / size.width * notes.size).toInt().coerceIn(notes.indices)
                    if (canLock) model.toggleLock(notes[column])
                },
            )
        }
        .semantics {
            contentDescription = description
            customActions = lockActions
            onLongClick(changeLabel) {
                menuAt = IntOffset.Zero
                menuOpen = true
                true
            }
        }

    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val drawing = Modifier.fillMaxSize().then(gestures)
            val playing = model.note.takeIf { model.sounding }
            when (instrument) {
                Instrument.KALIMBA -> KalimbaDrawing(notes, model.marks, playing, drawing)
                Instrument.GUITAR -> GuitarDrawing(notes, model.marks, playing, model.locked, drawing)
            }
            // A point-sized anchor, so that the menu opens under the finger.
            Box(Modifier.offset { menuAt }) {
                ChoiceMenu(
                    menuOpen, instrument.setups, model.setup, { it.label }, onSetupChosen,
                    onDismiss = { menuOpen = false },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.setup_summary, setupName, tuned, notes.size),
                    color = muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    model.locked?.let { stringResource(R.string.locked_hint, it.toString()) }
                        ?: stringResource(instrument.hint),
                    color = muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = model::resetMarks, enabled = model.marks.isNotEmpty()) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}
