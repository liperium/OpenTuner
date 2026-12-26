package app.opentuner.instrument

import androidx.annotation.StringRes

/** The name of a [Setup]: one of the app's, or one that the player gave. */
sealed interface Label {
    data class Resource(@param:StringRes val id: Int) : Label
    data class Typed(val text: String) : Label
}
