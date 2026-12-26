package app.opentuner.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.opentuner.R
import app.opentuner.music.A4_RANGE
import app.opentuner.music.STANDARD_A4
import kotlin.math.roundToInt

private const val SOURCE_URL = "https://github.com/liperium/OpenTuner"

/** The frequency of A4, applied at once, and what the app is. */
@Composable
fun SettingsDialog(a4: Int, onA4Changed: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismiss,
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                A4Editor(a4, onA4Changed)
                HorizontalDivider()
                About()
            }
        },
    )
}

@Composable
private fun A4Editor(a4: Int, onChange: (Int) -> Unit) {
    val value = stringResource(R.string.a4_value, a4)
    val slider = remember {
        SliderState(a4.toFloat(), trackRange = A4_RANGE.first.toFloat()..A4_RANGE.last.toFloat())
    }
    slider.value = a4.toFloat()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            EditorButton(R.drawable.ic_remove, stringResource(R.string.lower_a4), a4 > A4_RANGE.first) {
                onChange(a4 - 1)
            }
            Text(
                value,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge,
            )
            EditorButton(R.drawable.ic_add, stringResource(R.string.raise_a4), a4 < A4_RANGE.last) {
                onChange(a4 + 1)
            }
        }
        Slider(
            slider,
            onValueChange = { onChange(it.roundToInt()) },
            Modifier.semantics { contentDescription = value },
        )
        TextButton({ onChange(STANDARD_A4) }, enabled = a4 != STANDARD_A4) {
            Text(stringResource(R.string.reset_a4, STANDARD_A4))
        }
    }
}

@Composable
private fun About() {
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    Text(
        stringResource(R.string.about),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.titleMedium,
    )
    Text(stringResource(R.string.version_and_license, version))
    Text(stringResource(R.string.mic_needed))
    // Moved so that its text, not its edge, is in line with the rest.
    TextButton({ context.browse(SOURCE_URL) }, Modifier.offset(x = (-12).dp)) {
        Text(stringResource(R.string.source_code))
    }
}

private fun Context.browse(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // Without a browser, the player can still read the address.
        Toast.makeText(this, url, Toast.LENGTH_LONG).show()
    }
}
