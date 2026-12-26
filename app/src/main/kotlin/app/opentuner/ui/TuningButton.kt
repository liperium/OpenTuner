package app.opentuner.ui

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.opentuner.R
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup

/** The name of the current setup. A tap lists the others, if the instrument has any. */
@Composable
fun TuningButton(instrument: Instrument, current: Setup, onChosen: (Setup) -> Unit, modifier: Modifier = Modifier) {
    if (instrument.setups.size == 1) return SetupName(current, modifier)
    MenuButton(instrument.setups, current, { it.label }, onChosen, modifier, detail = instrument::summary) { open ->
        TextButton(
            onClick = open,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            SetupName(current)
            Icon(painterResource(R.drawable.ic_expand), contentDescription = stringResource(R.string.change_tuning))
        }
    }
}

@Composable
private fun SetupName(setup: Setup, modifier: Modifier = Modifier) =
    Text(stringResource(setup.label), modifier, style = MaterialTheme.typography.titleMedium)
