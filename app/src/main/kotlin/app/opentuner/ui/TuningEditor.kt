package app.opentuner.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import app.opentuner.R
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.MAX_NAME_LENGTH
import app.opentuner.instrument.MAX_STRINGS
import app.opentuner.instrument.ReadTuning
import app.opentuner.instrument.Setup
import app.opentuner.instrument.customSetup
import app.opentuner.instrument.givenName
import app.opentuner.instrument.noteNames
import app.opentuner.instrument.readTuning
import app.opentuner.instrument.writeTuning
import app.opentuner.music.Pitch

/**
 * Makes a tuning for [instrument] whose notes can be in [range], starting from the notes of [start].
 * With [onDelete], [start] itself is edited. [onSave] gets a setup with the [id].
 */
@Composable
fun TuningEditor(
    instrument: Instrument, range: IntRange, id: String, start: Setup,
    onSave: (Setup) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(if (onDelete == null) "" else start.givenName) }
    // Numbers, because a Pitch cannot be saved over a rotation.
    var midi by rememberSaveable { mutableStateOf(start.notes.map { it.midi }) }
    var problem by rememberSaveable { mutableStateOf<ReadTuning.Invalid?>(null) }
    val notes = midi.map(::Pitch)
    fun edited() = customSetup(id, name, notes)

    fun paste() {
        when (val read = readTuning(instrument, context.clipboardText())) {
            is ReadTuning.Valid -> {
                name = read.setup.givenName
                midi = read.setup.notes.map { it.midi }
                problem = null
            }
            is ReadTuning.Invalid -> problem = read
        }
    }

    val scroll = rememberScrollState()
    // The message is at the end, which is out of sight in landscape.
    LaunchedEffect(problem) { if (problem != null) scroll.animateScrollTo(scroll.maxValue) }
    AlertDialog(
        onDismiss,
        confirmButton = { TextButton({ onSave(edited()) }) { Text(stringResource(R.string.save)) } },
        // Wider than usual, to show more strings at once.
        modifier = Modifier.safeDrawingPadding().padding(16.dp),
        // A tap beside the dialog must not lose the changes.
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
        title = { Text(stringResource(if (onDelete == null) R.string.add_tuning else R.string.edit_tuning)) },
        text = {
            Column(Modifier.verticalScroll(scroll), Arrangement.spacedBy(8.dp)) {
                StringsEditor(notes, range) { changed ->
                    midi = changed.map { it.midi }
                    problem = null
                }
                OutlinedTextField(
                    name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.tuning_name)) },
                    placeholder = { Text(noteNames(notes)) },
                    singleLine = true,
                )
                Row {
                    TextButton(::paste) { Text(stringResource(R.string.paste_tuning)) }
                    TextButton({ context.share(writeTuning(instrument, edited())) }) {
                        Text(stringResource(R.string.share))
                    }
                }
                problem?.let {
                    Text(
                        message(it, range),
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            if (onDelete != null) TextButton(onDelete) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
            TextButton(onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun message(problem: ReadTuning.Invalid, range: IntRange) = when (problem) {
    ReadTuning.Invalid.NOT_A_TUNING -> stringResource(R.string.paste_not_a_tuning)
    ReadTuning.Invalid.OTHER_INSTRUMENT -> stringResource(R.string.paste_other_instrument)
    ReadTuning.Invalid.STRING_COUNT -> stringResource(R.string.paste_string_count, MAX_STRINGS)
    ReadTuning.Invalid.OUT_OF_RANGE ->
        stringResource(R.string.paste_out_of_range, Pitch(range.first).toString(), Pitch(range.last).toString())
}

private fun Context.clipboardText() =
    getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString().orEmpty()

private fun Context.share(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
