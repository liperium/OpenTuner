package app.opentuner.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.opentuner.R
import app.opentuner.instrument.MAX_STRINGS
import app.opentuner.music.Pitch

/** The strings side by side as drawn, each with its own buttons, and a button at each end to add one. */
@Composable
fun StringsEditor(notes: List<Pitch>, range: IntRange, onChange: (List<Pitch>) -> Unit) {
    // The drawing of the instrument is not mirrored either.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.Center) {
                notes.forEachIndexed { i, note ->
                    StringEditor(
                        number = i + 1, note, range,
                        onChange = { changed -> onChange(notes.toMutableList().also { it[i] = changed }) },
                        onRemove = { onChange(notes.filterIndexed { other, _ -> other != i }) }.takeIf { notes.size > 1 },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                val canAdd = notes.size < MAX_STRINGS
                EditorButton(R.drawable.ic_add, stringResource(R.string.add_left_string), canAdd) {
                    onChange(notes.take(1) + notes)
                }
                Text(pluralStringResource(R.plurals.string_count, notes.size, notes.size))
                EditorButton(R.drawable.ic_add, stringResource(R.string.add_right_string), canAdd) {
                    onChange(notes + notes.takeLast(1))
                }
            }
        }
    }
}

/** Without [onRemove], this is the only string left. */
@Composable
private fun StringEditor(number: Int, note: Pitch, range: IntRange, onChange: (Pitch) -> Unit, onRemove: (() -> Unit)?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        EditorButton(
            R.drawable.ic_expand, stringResource(R.string.raise_string, number), note.midi < range.last,
            turned = 180f,
        ) { onChange(Pitch(note.midi + 1)) }
        Text(
            note.toString(),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium,
        )
        EditorButton(
            R.drawable.ic_expand, stringResource(R.string.lower_string, number), note.midi > range.first,
        ) { onChange(Pitch(note.midi - 1)) }
        EditorButton(
            R.drawable.ic_close, stringResource(R.string.remove_string, number), onRemove != null,
        ) { onRemove?.invoke() }
    }
}

/** An icon that changes a value by one step. */
@Composable
fun EditorButton(
    icon: Int, description: String, enabled: Boolean, turned: Float = 0f, onClick: () -> Unit,
) {
    IconButton(onClick, Modifier.size(48.dp), enabled) {
        Icon(painterResource(icon), description, Modifier.rotate(turned))
    }
}
