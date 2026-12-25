package app.opentuner.ui

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.opentuner.MainActivity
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

    private fun inApp(block: () -> Unit) = ActivityScenario.launch(MainActivity::class.java).use { block() }

    @Test
    fun setupIsChosenByHoldingTheDrawingAndIsRemembered() {
        inApp {
            drawing("21-key").performTouchInput { longClick() }
            compose.onNodeWithText("17-key", substring = true).performClick()
            drawing("17-key").assertIsDisplayed()
        }
        inApp { drawing("17-key").assertIsDisplayed() }
    }

    @Test
    fun switchTapsToTheNextInstrumentAndHoldsForAList() {
        inApp {
            compose.onNodeWithText("Kalimba").performClick()
            drawing("D standard").performTouchInput { longClick() }
            compose.onNodeWithText("Drop C (CGCFAD)").performClick()
            drawing("Drop C").assertIsDisplayed()
        }
        inApp {
            drawing("Drop C").assertIsDisplayed()
            compose.onNodeWithText("Guitar").performTouchInput { longClick() }
            compose.onNodeWithText("Kalimba").performClick()
            drawing("21-key").assertIsDisplayed()
        }
    }

    @Test
    fun tappingAStringLocksIt() {
        inApp {
            compose.onNodeWithText("Kalimba").performClick()
            drawing("D standard").performTouchInput { click(centerLeft + Offset(5f, 0f)) }
            compose.onNodeWithText("Locked on D2", substring = true).assertIsDisplayed()
        }
    }
}
