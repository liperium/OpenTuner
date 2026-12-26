package app.opentuner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.opentuner.R
import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup

/** The instrument, its tuning, A4 when it is not the usual one, and a way to clear the results once there are some. */
@Composable
fun TopBar(
    model: TunerModel, onInstrumentChosen: (Instrument) -> Unit, onSetupChosen: (Setup) -> Unit,
    onTuningSaved: (Setup) -> Unit, onTuningDeleted: (Setup) -> Unit, onA4Changed: (Int) -> Unit,
) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        InstrumentButton(
            model.instrument, onInstrumentChosen, { settingsOpen = true }, Modifier.align(Alignment.CenterStart),
        )
        TuningButton(
            model.instrument, model.customSetups, model.setup, model.a4, onSetupChosen, onTuningSaved, onTuningDeleted,
            // Keeps a long name clear of the buttons at both ends.
            Modifier.align(Alignment.Center).padding(horizontal = 56.dp),
        )
        if (model.marks.isNotEmpty()) {
            IconButton(onClick = model::resetMarks, Modifier.align(Alignment.CenterEnd).size(48.dp)) {
                Icon(painterResource(R.drawable.ic_reset), contentDescription = stringResource(R.string.reset))
            }
        }
    }
    if (settingsOpen) SettingsDialog(model.a4, onA4Changed, onDismiss = { settingsOpen = false })
}
