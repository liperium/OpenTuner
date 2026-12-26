package app.opentuner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.opentuner.R
import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Look
import app.opentuner.instrument.Setup
import app.opentuner.music.Tuning
import kotlin.math.roundToInt

@Composable
fun TunerScreen(
    model: TunerModel, onInstrumentChosen: (Instrument) -> Unit, onSetupChosen: (Setup) -> Unit,
    onTuningSaved: (Setup) -> Unit, onTuningDeleted: (Setup) -> Unit, onA4Changed: (Int) -> Unit,
) {
    val inTune = model.sounding && model.note?.tuning == Tuning.IN_TUNE
    val background by animateColorAsState(
        if (inTune) LocalTuningColors.current.inTuneBackground else MaterialTheme.colorScheme.surface,
        tween(300),
        label = "background",
    )
    // The green is not a colour of the theme, so the colour on it has to be told.
    Surface(Modifier.fillMaxSize(), color = background, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(
            Modifier.safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(model, onInstrumentChosen, onSetupChosen, onTuningSaved, onTuningDeleted, onA4Changed)
            Halves(model, Modifier.weight(1f))
        }
    }
}

/** The reading and the instrument, side by side in landscape. */
@Composable
private fun Halves(model: TunerModel, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        if (maxWidth > maxHeight) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Reading(model, Modifier.weight(1f).fillMaxSize())
                InstrumentPanel(model, Modifier.weight(1f).fillMaxSize())
            }
        } else {
            Column {
                Reading(model, Modifier.weight(0.55f).fillMaxWidth())
                InstrumentPanel(model, Modifier.weight(0.45f).fillMaxWidth())
            }
        }
    }
}

/** The dial with the note inside it, and the verdict underneath. */
@Composable
private fun Reading(model: TunerModel, modifier: Modifier) {
    val note = model.note
    val accent = if (note != null && model.sounding) {
        LocalTuningColors.current.of(note.tuning)
    } else {
        MaterialTheme.colorScheme.outline
    }
    val verdict = when {
        model.micFailed -> stringResource(R.string.mic_error)
        note == null -> stringResource(model.instrument.prompt)
        else -> stringResource(note.tuning.label)
    }
    val spoken = if (note == null || model.micFailed) {
        verdict
    } else {
        "${note.pitch}, $verdict"
    }

    BoxWithConstraints(
        modifier.clearAndSetSemantics {
            contentDescription = spoken
            liveRegion = LiveRegionMode.Polite
        },
        contentAlignment = Alignment.Center,
    ) {
        val dialWidth = minOf(maxWidth, (maxHeight - 88.dp) * DIAL_ASPECT, 480.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(dialWidth, dialWidth / DIAL_ASPECT),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Dial(note?.cents, accent, Modifier.fillMaxSize())
                val pitch = note?.pitch ?: model.locked
                if (pitch != null) {
                    val color = with(MaterialTheme.colorScheme) { if (model.sounding) onSurface else outline }
                    NoteName(pitch, dialWidth * 0.27f, color, engraved = model.instrument.look == Look.TINES)
                }
            }
            Text(
                verdict,
                color = if (note == null) MaterialTheme.colorScheme.onSurface else accent,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                note?.let { stringResource(R.string.offset, it.cents.roundToInt(), it.frequency) }.orEmpty(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private val Tuning.label
    get() = when (this) {
        Tuning.LOW -> R.string.too_low
        Tuning.IN_TUNE -> R.string.in_tune
        Tuning.HIGH -> R.string.too_high
    }

@Composable
fun PermissionScreen(onAllow: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.mic_needed),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onAllow) { Text(stringResource(R.string.allow_mic)) }
        }
    }
}
