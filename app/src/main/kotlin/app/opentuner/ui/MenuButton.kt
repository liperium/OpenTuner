package app.opentuner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** A [button] that opens a [ChoiceMenu] under it. The button gets the function that opens it. */
@Composable
fun <T> MenuButton(
    choices: List<T>, current: T, label: @Composable (T) -> String, onChosen: (T) -> Unit, modifier: Modifier = Modifier,
    icon: ((T) -> Int)? = null, detail: ((T) -> String)? = null, editing: ChoiceEditing<T>? = null,
    action: MenuAction? = null,
    button: @Composable (open: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        button { open = true }
        ChoiceMenu(open, choices, current, label, onChosen, onDismiss = { open = false }, icon, detail, editing, action)
    }
}
