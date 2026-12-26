package app.opentuner.ui

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.opentuner.MainActivity
import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioRecord

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChoicesTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Before
    fun silentMicrophone() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(RECORD_AUDIO)
        val silence = object : ShadowAudioRecord.AudioRecordSource {
            override fun readInFloatArray(data: FloatArray, offset: Int, size: Int, blocking: Boolean): Int {
                Thread.sleep(40) // Real time, instead of flooding the main thread.
                return size
            }
        }
        ShadowAudioRecord.setSourceProvider { silence }
    }

    private fun drawing(name: String) = compose.onNodeWithContentDescription(name, substring = true)

    private fun name(instrument: Instrument) =
        ApplicationProvider.getApplicationContext<Application>().getString(instrument.label)

    private fun button(instrument: String) = compose.onNodeWithContentDescription("Instrument: $instrument")

    private fun chooseInstrument(from: String, to: String) {
        button(from).performClick()
        compose.onNodeWithText(to).performScrollTo().performClick()
    }

    private fun inApp(block: (ActivityScenario<MainActivity>) -> Unit) =
        ActivityScenario.launch(MainActivity::class.java).use(block)

    @Test
    fun setupIsChosenFromTheTopBarAndIsRemembered() {
        inApp {
            compose.onNodeWithText("21 keys").performClick()
            compose.onNodeWithText("C4–E6").performClick()
            drawing("17 keys").assertIsDisplayed()
        }
        inApp { drawing("17 keys").assertIsDisplayed() }
    }

    @Test
    fun instrumentIsChosenFromTheButtonAndIsRemembered() {
        inApp {
            chooseInstrument("Kalimba", "Guitar")
            compose.onNodeWithText("D standard").performClick()
            compose.onNodeWithText("Drop C").performScrollTo().performClick()
            drawing("Drop C").assertIsDisplayed()
        }
        inApp {
            drawing("Drop C").assertIsDisplayed()
            chooseInstrument("Guitar", "Kalimba")
            drawing("21 keys").assertIsDisplayed()
        }
    }

    @Test
    fun everyInstrumentCanBeShown() {
        inApp {
            Instrument.entries.zipWithNext { from, to ->
                chooseInstrument(name(from), name(to))
                button(name(to)).assertIsDisplayed()
            }
        }
    }

    @Test
    fun aSingleTuningHasAMenuToAddOthers() {
        inApp {
            chooseInstrument("Kalimba", "Violin")
            compose.onNodeWithText("Standard").assertIsDisplayed().performClick()
            compose.onNodeWithText("Add tuning").assertIsDisplayed()
        }
    }

    @Test
    fun chromaticShowsKeysAndNeverResults() {
        inApp { scenario ->
            chooseInstrument("Kalimba", "Chromatic")
            compose.onNodeWithText("All notes").assertIsDisplayed().assertHasNoClickAction()
            drawing("Play a note").assertIsDisplayed()
            scenario.onActivity { activity ->
                val model = ViewModelProvider(activity)[TunerModel::class.java]
                repeat(TunerModel.READINGS_TO_MARK) { model.onPitch(277.2) }
            }
            drawing("Piano keys").assertIsDisplayed()
            compose.onNodeWithContentDescription("Clear results").assertDoesNotExist()
        }
    }

    @Test
    fun chromaticHasNoTuningsToChoose() {
        inApp {
            chooseInstrument("Kalimba", "Chromatic")
            compose.onNodeWithText("All notes").assertIsDisplayed().assertHasNoClickAction()
        }
    }

    @Test
    fun resetAppearsWithResultsAndClearsThem() {
        inApp { scenario ->
            val reset = compose.onNodeWithContentDescription("Clear results")
            reset.assertDoesNotExist()
            scenario.onActivity { activity ->
                val model = ViewModelProvider(activity)[TunerModel::class.java]
                repeat(TunerModel.READINGS_TO_MARK) { model.onPitch(261.6) }
            }
            drawing("in tune: 1 of 21").assertIsDisplayed()
            reset.performClick()
            drawing("in tune: 0 of 21").assertIsDisplayed()
            reset.assertDoesNotExist()
        }
    }

    @Test
    fun tappingAStringLocksIt() {
        inApp { scenario ->
            chooseInstrument("Kalimba", "Guitar")
            drawing("D standard").performTouchInput { click(centerLeft + Offset(5f, 0f)) }
            scenario.onActivity {
                assertEquals("D2", ViewModelProvider(it)[TunerModel::class.java].locked.toString())
            }
        }
    }
}
