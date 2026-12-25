package app.opentuner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.opentuner.R
import app.opentuner.instrument.Instrument

/** Shows the current instrument. A tap goes to the next one, and holding lists them all. */
@Composable
fun InstrumentSwitch(current: Instrument, onChosen: (Instrument) -> Unit, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    val all = Instrument.entries
    val colors = MaterialTheme.colorScheme
    Box(modifier) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(colors.secondaryContainer)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.next_instrument),
                    onLongClickLabel = stringResource(R.string.list_instruments),
                    onLongClick = { menuOpen = true },
                    onClick = { onChosen(all[(current.ordinal + 1) % all.size]) },
                )
                .heightIn(min = 48.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(current.label),
                color = colors.onSecondaryContainer,
                style = MaterialTheme.typography.titleMedium,
            )
            Icon(painterResource(R.drawable.ic_swap), contentDescription = null, tint = colors.onSecondaryContainer)
        }
        ChoiceMenu(menuOpen, all, current, { it.label }, onChosen, onDismiss = { menuOpen = false })
    }
}
