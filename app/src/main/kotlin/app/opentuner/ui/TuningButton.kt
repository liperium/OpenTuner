package app.opentuner.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.opentuner.R
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Label
import app.opentuner.instrument.Setup
import app.opentuner.instrument.isCustom
import app.opentuner.instrument.newCustomId
import app.opentuner.music.STANDARD_A4

/**
 * The name of the current setup, over [a4] when it is not the usual one. A tap lists the others, if
 * the instrument has any, and lets the player add tunings and edit the [custom] ones, if the
 * instrument allows it.
 */
@Composable
fun TuningButton(
    instrument: Instrument, custom: List<Setup>, current: Setup, a4: Int, onChosen: (Setup) -> Unit,
    onSaved: (Setup) -> Unit, onDeleted: (Setup) -> Unit, modifier: Modifier = Modifier,
) {
    val range = instrument.method.customNotes
    if (range == null && instrument.setups.size == 1) return SetupName(current, a4, modifier)
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    val add = MenuAction(R.string.add_tuning, R.drawable.ic_add) { editedId = newCustomId(custom) }
    MenuButton(
        instrument.setups + custom, current, { it.name() }, onChosen, modifier, detail = instrument::summary,
        editing = ChoiceEditing(Setup::isCustom) { editedId = it.id }, action = add.takeIf { range != null },
    ) { open ->
        TextButton(
            onClick = open,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            // Less than usual above and below, so that a second line does not make the bar taller.
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) {
            SetupName(current, a4, Modifier.weight(1f, fill = false))
            Icon(painterResource(R.drawable.ic_expand), contentDescription = stringResource(R.string.change_tuning))
        }
    }
    val id = editedId
    if (range != null && id != null) {
        val edited = custom.find { it.id == id }
        val close = { editedId = null }
        TuningEditor(
            instrument, range, id, start = edited ?: current,
            onSave = { close(); onSaved(it) },
            onDelete = edited?.let { { close(); onDeleted(it) } },
            onDismiss = close,
        )
    }
}

@Composable
fun Setup.name() = when (val label = label) {
    is Label.Resource -> stringResource(label.id)
    is Label.Typed -> label.text
}

@Composable
private fun SetupName(setup: Setup, a4: Int, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            setup.name(), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        if (a4 != STANDARD_A4) Text(
            stringResource(R.string.a4_value, a4), maxLines = 1,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
