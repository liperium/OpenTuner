package app.opentuner.ui

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.opentuner.MainActivity
import app.opentuner.R
import app.opentuner.TunerModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioRecord

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "fr-rCA-w360dp-h640dp") // The libraries have strings for Canada, the app only for "fr".
class FrenchTest {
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

    private fun text(text: String) = compose.onNodeWithText(text)
    private fun button(description: String) = compose.onNodeWithContentDescription(description)
    private fun drawing(name: String) = compose.onNodeWithContentDescription(name, substring = true)

    private fun inApp(block: (ActivityScenario<MainActivity>) -> Unit) =
        ActivityScenario.launch(MainActivity::class.java).use(block)

    @Test
    fun theMainScreenIsInFrench() {
        inApp { scenario ->
            drawing("Pincez une lame").assertIsDisplayed()
            drawing("Kalimba, 21 touches, notes justes\u00a0: 0 sur 21").assertIsDisplayed()
            scenario.onActivity { ViewModelProvider(it)[TunerModel::class.java].onPitch(442.0) }
            drawing("A4, Trop haut").assertIsDisplayed()
        }
    }

    @Test
    fun numbersHaveADecimalComma() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val offset = context.getString(R.string.offset, 8, 442.04)
        assertEquals("+8\u00a0cents · 442,0\u00a0Hz", offset)
    }

    @Test
    fun menusAndTheEditorAreInFrench() {
        inApp {
            button("Instrument\u00a0: Kalimba").performClick()
            text("Guitare").performScrollTo().performClick()
            button("Changer d’accordage").performClick()
            text("Demi-ton plus bas").assertIsDisplayed()
            text("Ajouter un accordage").performScrollTo().performClick()
            text("6 cordes").assertIsDisplayed()
            button("Retirer la corde 6").assertExists()
            text("Enregistrer").assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp")
    fun savedTuningsSurviveAChangeOfLanguage() {
        inApp {
            button("Instrument: Kalimba").performClick()
            text("Violin").performScrollTo().performClick()
            button("Change tuning").performClick()
            text("Add tuning").performScrollTo().performClick()
            compose.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Été")
            text("Save").performClick()
        }
        RuntimeEnvironment.setQualifiers("fr-w360dp-h640dp")
        inApp { drawing("Violon, Été, notes justes").assertIsDisplayed() }
    }
}
