package app.opentuner.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.opentuner.R
import app.opentuner.instrument.Instrument

/** The icon of the current instrument. A tap lists them all, then the settings. */
@Composable
fun InstrumentButton(
    current: Instrument, onChosen: (Instrument) -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier,
) {
    MenuButton(
        Instrument.entries, current, { stringResource(it.label) }, onChosen, modifier, icon = { it.icon },
        action = MenuAction(R.string.settings, R.drawable.ic_settings, onSettings),
    ) { open ->
        FilledTonalIconButton(onClick = open, Modifier.size(48.dp)) {
            Icon(
                painterResource(current.icon),
                contentDescription = stringResource(R.string.instrument_button, stringResource(current.label)),
                Modifier.size(28.dp),
            )
        }
    }
}
