package app.opentuner.audio

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.opentuner.MainActivity
import app.opentuner.Settings
import app.opentuner.TunerModel
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.StringMethod
import app.opentuner.music.Pitch
import app.opentuner.pitch.Listener
import app.opentuner.pitch.Listener.Companion.SAMPLE_RATE
import app.opentuner.pitch.Listener.Companion.STEP
import app.opentuner.pitch.hearAll
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class RecorderTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val folder = File(app.filesDir, "recordings")
    private val language = Locale.getDefault()
    @Volatile private var played = 0

    /** An F3 whose level never repeats, so that a piece of it is found in one place only. */
    private fun sample(i: Int): Float {
        val t = i / SAMPLE_RATE.toDouble()
        return ((0.05 + i * 1e-8) * (1..4).sumOf { sin(2 * PI * 174.6 * it * t) / it }).toFloat()
    }

    @Before
    fun playF3() {
        Locale.setDefault(Locale.FRANCE) // Numbers must still have points.
        shadowOf(app).grantPermissions(RECORD_AUDIO)
        ShadowAudioRecord.setSourceProvider {
            object : ShadowAudioRecord.AudioRecordSource {
                override fun readInFloatArray(data: FloatArray, offset: Int, size: Int, blocking: Boolean): Int {
                    Thread.sleep(20)
                    for (i in 0 until size) data[offset + i] = sample(played + i)
                    played += size
                    return size
                }
            }
        }
    }

    @After
    fun resetLanguage() = Locale.setDefault(language)

    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(20_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun ActivityScenario<MainActivity>.model(): TunerModel {
        lateinit var model: TunerModel
        onActivity { model = ViewModelProvider(it)[TunerModel::class.java] }
        return model
    }

    private fun waitForReadings(model: TunerModel) {
        waitFor { model.sounding }
        val from = played
        waitFor { played > from + 20 * STEP }
    }

    private fun wav() = folder.listFiles().orEmpty().single { it.extension == "wav" }.readBytes().let { bytes ->
        ByteBuffer.wrap(bytes, 44, bytes.size - 44).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            .let { floats -> FloatArray(floats.remaining()).also { floats.get(it) } }
    }

    private fun log() = folder.listFiles().orEmpty().single { it.extension == "tsv" }.readLines()

    private fun record(whileRecording: (ActivityScenario<MainActivity>, TunerModel) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { Settings(it.getPreferences(0)).instrument = Instrument.GUITAR }
            scenario.recreate()
            val model = scenario.model()
            waitFor { model.instrument == Instrument.GUITAR && model.sounding }
            compose.onNodeWithText("● REC").performClick()
            whileRecording(scenario, model)
        }
    }

    @Test
    fun savesWhatWasHeardAndWhatWasShown() {
        record { _, model ->
            waitForReadings(model)
            model.toggleLock(Pitch(53))
            waitForReadings(model)
            compose.onNodeWithText("■", substring = true).performClick()
        }
        val sound = wav()
        val first = (0..played - sound.size).single { sample(it) == sound[0] && sample(it + 1) == sound[1] }
        assertArrayEquals(FloatArray(sound.size) { sample(first + it) }, sound, 0f)

        val log = log()
        assertTrue("$log", "# instrument: GUITAR" in log && "# tuning: D_STANDARD D2 G2 C3 F3 A3 D4" in log)
        assertTrue("$log", "# microphone: speech recognition" in log && "# A4: 440" in log && "# locked: no" in log)
        val table = log.dropWhile { it.startsWith("#") }.map { it.split("\t") }
        val rows = table.drop(1).map { table.first().zip(it).toMap() }

        // The detector finds the same again in the file.
        val listener = Listener(StringMethod.Default::createDetector)
        val again = listener.hearAll(sound).mapIndexed { i, heard ->
            val time = (i * STEP + listener.frame.size / 2.0) / SAMPLE_RATE
            "%.3f %.3f".format(Locale.ROOT, time, heard.tone!!.frequency)
        }
        assertEquals(again, rows.map { "${it["time_s"]} ${it["detected_hz"]}" })

        val shown = rows.last()
        assertEquals(listOf("F3", "yes", "yes"), listOf("note", "sounding", "green").map(shown::get))
        assertEquals(174.6, shown.getValue("steady_hz").toDouble(), 0.05)
        assertEquals(1, rows.count { it.getValue("event").contains("locked F3") })
    }

    @Test
    fun savesWhenTheAppIsLeft() {
        record { scenario, model ->
            waitForReadings(model)
            scenario.moveToState(Lifecycle.State.CREATED)
        }
        assertTrue(wav().size >= 20 * STEP)
        assertTrue(log().size > 20)
    }
}
