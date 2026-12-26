package app.opentuner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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

/** Lets the player edit the choices of a menu that [canEdit] tells. */
class ChoiceEditing<T>(val canEdit: (T) -> Boolean, val onEdit: (T) -> Unit)

/** A last item in a menu that does something else than choose. */
class MenuAction(@param:StringRes val label: Int, @param:DrawableRes val icon: Int, val onClick: () -> Unit)

/**
 * A pop-up list with the current choice ticked. [label] gives the name of a choice, [icon] a
 * drawable to show before it, and [detail] a smaller text to show under it.
 */
@Composable
fun <T> ChoiceMenu(
    expanded: Boolean, choices: List<T>, current: T, label: @Composable (T) -> String,
    onChosen: (T) -> Unit, onDismiss: () -> Unit,
    icon: ((T) -> Int)? = null, detail: ((T) -> String)? = null, editing: ChoiceEditing<T>? = null,
    action: MenuAction? = null,
) {
    DropdownMenu(expanded, onDismiss) {
        choices.forEach { choice ->
            val isCurrent = choice == current
            val canEdit = editing != null && editing.canEdit(choice)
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
                                editing.onEdit(choice)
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
        if (action != null) {
            // Its icon goes in line with those of the choices, which then need setting apart.
            val inLine = icon != null
            val actionIcon = @Composable { MenuIcon(action.icon) }
            if (inLine) HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(action.label)) },
                leadingIcon = actionIcon.takeIf { inLine },
                trailingIcon = actionIcon.takeIf { !inLine },
                onClick = {
                    onDismiss()
                    action.onClick()
                },
            )
        }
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
