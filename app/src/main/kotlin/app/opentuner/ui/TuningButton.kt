package app.opentuner.ui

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.opentuner.R
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Label
import app.opentuner.instrument.Setup
import app.opentuner.instrument.isCustom
import app.opentuner.instrument.newCustomId

/**
 * The name of the current setup. A tap lists the others, if the instrument has any, and lets the
 * player add tunings and edit the [custom] ones, if the instrument allows it.
 */
@Composable
fun TuningButton(
    instrument: Instrument, custom: List<Setup>, current: Setup, onChosen: (Setup) -> Unit,
    onSaved: (Setup) -> Unit, onDeleted: (Setup) -> Unit, modifier: Modifier = Modifier,
) {
    val range = instrument.method.customNotes
    if (range == null && instrument.setups.size == 1) return SetupName(current, modifier)
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    val own = if (range == null) null else OwnChoices(
        R.string.add_tuning, onAdd = { editedId = newCustomId(custom) }, Setup::isCustom, onEdit = { editedId = it.id },
    )
    MenuButton(
        instrument.setups + custom, current, { it.name() }, onChosen, modifier, detail = instrument::summary, own = own,
    ) { open ->
        TextButton(
            onClick = open,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            SetupName(current, Modifier.weight(1f, fill = false))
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
private fun SetupName(setup: Setup, modifier: Modifier = Modifier) = Text(
    setup.name(), modifier, maxLines = 1, overflow = TextOverflow.Ellipsis,
    style = MaterialTheme.typography.titleMedium,
)
