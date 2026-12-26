package app.opentuner.ui

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.opentuner.MainActivity
import app.opentuner.TunerModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioRecord
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class SettingsDialogTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun silentMicrophone() {
        shadowOf(app).grantPermissions(RECORD_AUDIO)
        val silence = object : ShadowAudioRecord.AudioRecordSource {
            override fun readInFloatArray(data: FloatArray, offset: Int, size: Int, blocking: Boolean): Int {
                Thread.sleep(40) // Real time, instead of flooding the main thread.
                return size
            }
        }
        ShadowAudioRecord.setSourceProvider { silence }
    }

    private val hasProgress = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
    private fun text(text: String) = compose.onNodeWithText(text)
    private fun button(description: String) = compose.onNodeWithContentDescription(description)
    private fun inDialog(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    private fun inApp(block: (ActivityScenario<MainActivity>) -> Unit) =
        ActivityScenario.launch(MainActivity::class.java).use(block)

    private fun openSettings(instrument: String = "Kalimba") {
        button("Instrument: $instrument").performClick()
        text("Settings").performScrollTo().performClick()
    }

    private fun ActivityScenario<MainActivity>.withModel(block: (TunerModel) -> Unit) =
        onActivity { block(ViewModelProvider(it)[TunerModel::class.java]) }

    @Test
    fun a4IsChangedShownAndRemembered() {
        inApp { app ->
            text("A4 = 440 Hz").assertDoesNotExist()
            app.withModel { model -> repeat(TunerModel.READINGS_TO_MARK) { model.onPitch(261.6) } }
            openSettings()
            inDialog("A4 = 440 Hz").assertIsDisplayed()
            repeat(2) { button("Raise A4").performClick() }
            app.recreate()
            inDialog("A4 = 442 Hz").assertIsDisplayed()
            text("Close").performClick()
            text("A4 = 442 Hz").assertIsDisplayed()
            compose.onNodeWithContentDescription("in tune: 0 of 21", substring = true).assertIsDisplayed()
        }
        inApp { app ->
            text("A4 = 442 Hz").assertIsDisplayed()
            app.withModel { assertEquals(442, it.a4) }
            button("Instrument: Kalimba").performClick()
            text("Bass").performScrollTo().performClick()
            text("A4 = 442 Hz").assertIsDisplayed()
            openSettings("Bass")
            text("Back to 440 Hz").performClick().assertIsNotEnabled()
            text("Close").performClick()
            text("A4 = 440 Hz").assertDoesNotExist()
        }
        inApp { app -> app.withModel { assertEquals(440, it.a4) } }
    }

    private fun checkLimits() = inApp { app ->
        openSettings()
        for ((end, step) in listOf(415 to "Lower A4", 466 to "Raise A4")) {
            val slider = compose.onNode(hasProgress and hasAnyAncestor(isDialog()))
            slider.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(end.toFloat()) }
            app.withModel { assertEquals(end, it.a4) }
            button(step).performScrollTo().assertIsDisplayed().assertIsNotEnabled()
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        // Past the end, because the slider ignores the start of a move.
        compose.onNode(hasProgress and hasAnyAncestor(isDialog())).performScrollTo()
            .performTouchInput { swipeLeft(endX = left - 100f) }
        app.withModel { assertEquals(415, it.a4) }
        repeat(2) { button("Raise A4").performClick() }
        button("Lower A4").performClick()
        inDialog("A4 = 416 Hz").assertIsDisplayed()
        text("Source code").performScrollTo().assertIsDisplayed()
        text("Close").assertIsDisplayed()
    }

    @Test
    fun a4StopsAtItsLimits() = checkLimits()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun a4StopsAtItsLimitsInLandscape() = checkLimits()

    @Test
    fun aboutNamesTheVersionAndOpensTheSource() {
        inApp { scenario ->
            openSettings()
            val version = app.packageManager.getPackageInfo(app.packageName, 0).versionName
            text("Version $version, MIT license").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Sound is never saved or sent", substring = true).performScrollTo().assertIsDisplayed()
            text("Source code").performScrollTo().performClick()
            scenario.onActivity {
                val view = shadowOf(it).nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, view.action)
                assertEquals("https://github.com/liperium/OpenTuner", view.dataString)
            }
        }
    }

    @Test
    fun withoutABrowserTheAddressIsShown() {
        inApp {
            openSettings()
            shadowOf(app).checkActivities(true)
            text("Source code").performScrollTo().performClick()
            text("Settings").assertIsDisplayed()
            assertEquals("https://github.com/liperium/OpenTuner", ShadowToast.getTextOfLatestToast())
        }
    }
}
