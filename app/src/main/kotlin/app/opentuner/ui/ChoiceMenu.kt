package app.opentuner.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.opentuner.R

/** Lets the player add choices to a menu, and edit those that [canEdit] tells. */
class OwnChoices<T>(
    @param:StringRes val addLabel: Int, val onAdd: () -> Unit, val canEdit: (T) -> Boolean, val onEdit: (T) -> Unit,
)

/**
 * A pop-up list with the current choice ticked. [label] gives the name of a choice, [icon] a
 * drawable to show before it, and [detail] a smaller text to show under it.
 */
@Composable
fun <T> ChoiceMenu(
    expanded: Boolean, choices: List<T>, current: T, label: @Composable (T) -> String,
    onChosen: (T) -> Unit, onDismiss: () -> Unit,
    icon: ((T) -> Int)? = null, detail: ((T) -> String)? = null, own: OwnChoices<T>? = null,
) {
    DropdownMenu(expanded, onDismiss) {
        choices.forEach { choice ->
            val isCurrent = choice == current
            val canEdit = own != null && own.canEdit(choice)
            DropdownMenuItem(
                text = { MenuText(label(choice), detail?.invoke(choice)) },
                modifier = Modifier.semantics { selected = isCurrent },
                leadingIcon = icon?.let { { MenuIcon(it(choice)) } },
                trailingIcon = if (isCurrent || canEdit) {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isCurrent) MenuIcon(R.drawable.ic_check)
                            if (canEdit) EditButton(label(choice)) {
                                onDismiss()
                                own.onEdit(choice)
                            }
                        }
                    }
                } else null,
                onClick = {
                    onDismiss()
                    if (!isCurrent) onChosen(choice)
                },
            )
        }
        if (own != null) DropdownMenuItem(
            text = { Text(stringResource(own.addLabel)) },
            trailingIcon = { MenuIcon(R.drawable.ic_add) },
            onClick = {
                onDismiss()
                own.onAdd()
            },
        )
    }
}

@Composable
private fun EditButton(name: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp)) {
        Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_choice, name))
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
