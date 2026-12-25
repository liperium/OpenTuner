package app.opentuner.ui

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** A pop-up list with the current choice ticked. [label] gives a string resource. */
@Composable
fun <T> ChoiceMenu(
    expanded: Boolean, choices: List<T>, current: T, label: (T) -> Int, onChosen: (T) -> Unit, onDismiss: () -> Unit,
) {
    DropdownMenu(expanded, onDismiss) {
        choices.forEach { choice ->
            DropdownMenuItem(
                text = { Text(stringResource(label(choice))) },
                leadingIcon = { RadioButton(selected = choice == current, onClick = null) },
                onClick = {
                    onDismiss()
                    if (choice != current) onChosen(choice)
                },
            )
        }
    }
}
