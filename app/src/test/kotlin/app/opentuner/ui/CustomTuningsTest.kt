package app.opentuner.ui

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class CustomTuningsTest {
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

    private fun text(text: String) = compose.onNodeWithText(text)
    private fun button(description: String) = compose.onNodeWithContentDescription(description)
    private fun drawing(name: String) = compose.onNodeWithContentDescription("$name, in tune", substring = true)
    private val nameField get() = compose.onNode(hasSetTextAction())

    private fun inApp(block: (ActivityScenario<MainActivity>) -> Unit) =
        ActivityScenario.launch(MainActivity::class.java).use(block)

    private fun chooseInstrument(from: String, to: String) {
        button("Instrument: $from").performClick()
        text(to).performScrollTo().performClick()
    }

    private fun startAdding() {
        button("Change tuning").performClick()
        text("Add tuning").performScrollTo().performClick()
    }

    private fun startEditing(tuning: String) {
        button("Change tuning").performClick()
        button("Edit $tuning").performScrollTo().performClick()
    }

    private fun paste(text: String) {
        app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("", text))
        text("Paste tuning").performScrollTo().performClick()
    }

    private fun ActivityScenario<MainActivity>.withModel(block: (TunerModel) -> Unit) =
        onActivity { block(ViewModelProvider(it)[TunerModel::class.java]) }

    private fun ActivityScenario<MainActivity>.assertNotes(expected: String) =
        withModel { assertEquals(expected, it.setup.notes.joinToString(" ")) }

    @Test
    fun aTuningIsAddedEditedAndDeleted() {
        inApp { app ->
            chooseInstrument("Kalimba", "Guitar")
            startAdding()
            button("Lower string 1").performScrollTo().performClick()
            button("Remove string 6").performScrollTo().performClick()
            button("Add a string on the left").performScrollTo().performClick()
            button("Raise string 1").performScrollTo().performClick()
            text("Save").performClick()
            drawing("Guitar, DC♯GCFA").assertIsDisplayed()
            app.assertNotes("D2 C♯2 G2 C3 F3 A3")
        }
        inApp { app ->
            drawing("Guitar, DC♯GCFA").assertIsDisplayed()
            app.withModel { model -> repeat(TunerModel.READINGS_TO_MARK) { model.onPitch(98.0) } }
            startEditing("DC♯GCFA")
            nameField.performScrollTo().performTextReplacement("Rain")
            button("Remove string 1").performScrollTo().performClick()
            text("Save").performClick()
            drawing("Guitar, Rain").assertIsDisplayed()
            app.withModel { assertEquals(0, it.marks.size) }
        }
        inApp { app ->
            drawing("Guitar, Rain").assertIsDisplayed()
            startEditing("Rain")
            text("Delete").performClick()
            drawing("Guitar, D standard").assertIsDisplayed()
            app.withModel { assertEquals(0, it.customSetups.size) }
        }
        inApp { drawing("Guitar, D standard").assertIsDisplayed() }
    }

    @Test
    fun deletingAnotherTuningKeepsTheCurrentOne() {
        inApp {
            chooseInstrument("Kalimba", "Violin")
            startAdding()
            nameField.performScrollTo().performTextReplacement("Mine")
            text("Save").performClick()
            button("Change tuning").performClick()
            text("Standard").performClick()
            startEditing("Mine")
            text("Delete").performClick()
            drawing("Violin, Standard").assertIsDisplayed()
        }
    }

    @Test
    fun cancelChangesNothing() {
        inApp { app ->
            chooseInstrument("Kalimba", "Violin")
            startAdding()
            button("Lower string 1").performClick()
            text("Cancel").performClick()
            drawing("Violin, Standard").assertIsDisplayed()
            app.withModel { assertEquals(0, it.customSetups.size) }
        }
    }

    @Test
    fun kalimbaTuningsCannotBeAdded() {
        inApp {
            button("Change tuning").performClick()
            text("17 keys").assertIsDisplayed()
            text("Add tuning").assertDoesNotExist()
        }
    }

    @Test
    fun theEditorSurvivesRotation() {
        inApp { app ->
            chooseInstrument("Kalimba", "Violin")
            startAdding()
            button("Lower string 1").performClick()
            nameField.performScrollTo().performTextReplacement("Mine")
            app.recreate()
            text("Save").performClick()
            drawing("Violin, Mine").assertIsDisplayed()
            app.assertNotes("F♯3 D4 A4 E5")
            app.withModel { it.toggleLock(it.setup.notes.first()) }
            app.recreate()
            app.withModel { assertEquals("F♯3", it.locked.toString()) }
        }
    }

    @Test
    fun aTuningIsPastedOrRejected() {
        inApp { app ->
            chooseInstrument("Kalimba", "Guitar")
            startAdding()
            paste("hello")
            text("No tuning was found in the copied text").performScrollTo().assertIsDisplayed()
            paste("Open Tuner: bass “x” [E1]")
            text("The copied tuning is for another instrument").performScrollTo().assertIsDisplayed()
            paste("Open Tuner: guitar “x” [E1]")
            text("Notes must be from A1 to E5").performScrollTo().assertIsDisplayed()
            paste("Open Tuner: guitar “x” [${"E2 ".repeat(11)}]")
            text("A tuning has 1 to 10 strings").performScrollTo().assertIsDisplayed()
            paste("Look: Open Tuner: guitar “Rain” [E2 E2 B2] !")
            text("A tuning has 1 to 10 strings").assertDoesNotExist()
            text("Save").performClick()
            drawing("Guitar, Rain").assertIsDisplayed()
            app.assertNotes("E2 E2 B2")
            // Both E strings are marked together.
            app.withModel { model -> repeat(TunerModel.READINGS_TO_MARK) { model.onPitch(82.41) } }
            compose.onNodeWithContentDescription("in tune: 2 of 3", substring = true).assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun aRejectionIsVisibleInLandscape() {
        inApp {
            chooseInstrument("Kalimba", "Guitar")
            startAdding()
            paste("hello")
            text("No tuning was found in the copied text").assertIsDisplayed()
        }
    }

    @Test
    fun anEmptyClipboardIsRejected() {
        inApp {
            chooseInstrument("Kalimba", "Violin")
            startAdding()
            text("Paste tuning").performScrollTo().performClick()
            text("No tuning was found in the copied text").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun theTuningIsSharedAsText() {
        inApp { scenario ->
            chooseInstrument("Kalimba", "Violin")
            startAdding()
            text("Share").performScrollTo().performClick()
            scenario.onActivity {
                val chooser = shadowOf(it).nextStartedActivity
                val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
                assertEquals(Intent.ACTION_SEND, send.action)
                assertEquals("text/plain", send.type)
                assertEquals("Open Tuner: violin “GDAE” [G3 D4 A4 E5]", send.getStringExtra(Intent.EXTRA_TEXT))
            }
        }
    }

    private fun checkEditorWithTenStringsThenOne() = inApp { app ->
        chooseInstrument("Kalimba", "Bass")
        startAdding()
        repeat(6) { button("Add a string on the right").performScrollTo().performClick() }
        button("Add a string on the right").assertIsNotEnabled()
        // performScrollTo only scrolls the strings sideways, not the editor.
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performTouchInput { swipeDown() }
        for (action in listOf("Raise", "Lower", "Remove")) {
            if (action == "Remove") text("10 strings").performScrollTo()
            for (i in listOf(1, 10)) button("$action string $i").performScrollTo().assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        button("Lower string 10").performScrollTo().performClick()
        text("Save").assertIsDisplayed().performClick()
        app.withModel { assertEquals(10, it.setup.notes.size) }
        startEditing("EADGGGGGGF♯")
        repeat(9) { button("Remove string 1").performScrollTo().performClick() }
        button("Remove string 1").assertIsNotEnabled()
        text("Save").performClick()
        drawing("Bass, F♯").assertIsDisplayed()
        startEditing("F♯")
        button("Lower string 1").performScrollTo()
        repeat(19) { button("Lower string 1").performClick() }
        button("Lower string 1").assertIsNotEnabled()
        text("B0").assertIsDisplayed()
    }

    @Test
    fun tenStringsAndOneFitAPhone() = checkEditorWithTenStringsThenOne()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun tenStringsAndOneFitAPhoneInLandscape() = checkEditorWithTenStringsThenOne()

    @Test
    fun thePencilIsLargeEnoughAndOnlyOnOwnTunings() {
        inApp {
            chooseInstrument("Kalimba", "Viola")
            startAdding()
            nameField.performScrollTo().performTextReplacement("A very long name of a tuning!!")
            text("Save").performClick()
            button("Change tuning").assertIsDisplayed().performClick()
            button("Edit A very long name of a tuning!!").assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            button("Edit Standard").assertDoesNotExist()
        }
    }
}
