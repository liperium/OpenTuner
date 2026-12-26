package app.opentuner

import android.Manifest.permission.RECORD_AUDIO
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.opentuner.audio.AudioInput
import app.opentuner.audio.Recorder
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup
import app.opentuner.ui.PermissionScreen
import app.opentuner.ui.TunerScreen
import app.opentuner.ui.TunerTheme

class MainActivity : ComponentActivity() {
    private val model: TunerModel by viewModels()
    private val recorder by lazy { Recorder(applicationContext, model) }
    private val audio by lazy {
        AudioInput(this, onPitch = model::onPitch, onError = { model.micFailed = true }, recorder.onFrame)
    }
    private val micRequest = registerForActivityResult(RequestPermission()) { if (it) listen() }
    private val settings by lazy { Settings(getPreferences(MODE_PRIVATE)) }
    private var micAllowed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        model.tuneTo(settings.a4)
        showSaved(settings.instrument)
        micAllowed = hasMic()
        setContent {
            TunerTheme {
                if (micAllowed) {
                    Box {
                        TunerScreen(model, ::chooseInstrument, ::chooseSetup, ::saveTuning, ::deleteTuning, ::tuneTo)
                        // Below the top bar.
                        recorder.Button(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(16.dp, 68.dp))
                    }
                } else {
                    PermissionScreen(::askForMic)
                }
            }
        }
        if (!micAllowed && savedInstanceState == null) micRequest.launch(RECORD_AUDIO)
    }

    override fun onStart() {
        super.onStart()
        if (hasMic()) listen()
    }

    override fun onStop() {
        recorder.stop()
        audio.stop()
        model.onPitch(null)
        super.onStop()
    }

    private fun chooseInstrument(instrument: Instrument) {
        settings.instrument = instrument
        showSaved(instrument)
        // Each instrument is heard with its own method.
        audio.stop()
        listen()
    }

    private fun chooseSetup(setup: Setup) {
        settings.saveSetup(model.instrument, setup.id)
        model.choose(model.instrument, setup)
    }

    private fun saveTuning(setup: Setup) {
        settings.saveCustomSetup(model.instrument, setup)
        settings.saveSetup(model.instrument, setup.id)
        showSaved(model.instrument)
    }

    private fun deleteTuning(setup: Setup) {
        settings.deleteCustomSetup(model.instrument, setup.id)
        showSaved(model.instrument)
    }

    private fun tuneTo(a4: Int) {
        settings.a4 = a4
        model.tuneTo(a4)
    }

    private fun showSaved(instrument: Instrument) {
        model.customSetups = settings.customSetups(instrument)
        model.choose(instrument, settings.setup(instrument))
    }

    private fun hasMic() = checkSelfPermission(RECORD_AUDIO) == PERMISSION_GRANTED

    private fun listen() {
        micAllowed = true
        model.micFailed = false
        audio.start(model.instrument.method::createDetector)
    }

    /** After a permanent refusal Android ignores requests, so open the app's settings. */
    private fun askForMic() {
        if (shouldShowRequestPermissionRationale(RECORD_AUDIO)) {
            micRequest.launch(RECORD_AUDIO)
        } else {
            startActivity(
                Intent(
                    AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null),
                ),
            )
        }
    }
}
