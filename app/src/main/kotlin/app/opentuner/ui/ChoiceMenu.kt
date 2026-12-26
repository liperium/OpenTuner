package app.opentuner.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.opentuner.R

/**
 * A pop-up list with the current choice ticked. [label] gives a string resource, [icon] a
 * drawable to show before it, and [detail] a smaller text to show under it.
 */
@Composable
fun <T> ChoiceMenu(
    expanded: Boolean, choices: List<T>, current: T, label: (T) -> Int, onChosen: (T) -> Unit, onDismiss: () -> Unit,
    icon: ((T) -> Int)? = null, detail: ((T) -> String)? = null,
) {
    DropdownMenu(expanded, onDismiss) {
        choices.forEach { choice ->
            val isCurrent = choice == current
            DropdownMenuItem(
                text = { MenuText(stringResource(label(choice)), detail?.invoke(choice)) },
                modifier = Modifier.semantics { selected = isCurrent },
                leadingIcon = icon?.let { { MenuIcon(it(choice)) } },
                trailingIcon = if (isCurrent) { { MenuIcon(R.drawable.ic_check) } } else null,
                onClick = {
                    onDismiss()
                    if (!isCurrent) onChosen(choice)
                },
            )
        }
    }
}

@Composable
private fun MenuText(name: String, detail: String?) {
    Column {
        Text(name)
        // Some tunings are named after their notes.
        if (detail != null && detail != name) {
            Text(
                detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** An icon that only repeats what the item already says. */
@Composable
private fun MenuIcon(drawable: Int) = Icon(painterResource(drawable), contentDescription = null)
