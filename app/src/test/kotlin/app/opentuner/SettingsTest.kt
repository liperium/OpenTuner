package app.opentuner

import android.app.Application
import android.content.Context.MODE_PRIVATE
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import app.opentuner.instrument.Instrument
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsTest {
    private val preferences =
        ApplicationProvider.getApplicationContext<Application>().getSharedPreferences("test", MODE_PRIVATE)
    private val settings = Settings(preferences)

    @Test
    fun a4IsRememberedApartFromTheInstruments() {
        assertEquals(440, settings.a4)
        settings.a4 = 442
        settings.instrument = Instrument.BASS
        for (instrument in Instrument.entries) settings.saveSetup(instrument, instrument.setups.last().id)
        val reopened = Settings(preferences)
        assertEquals(442, reopened.a4)
        assertEquals(Instrument.BASS, reopened.instrument)
        for (instrument in Instrument.entries) assertEquals(instrument.setups.last(), reopened.setup(instrument))
    }

    @Test
    fun a4OutOfRangeIsIgnored() {
        settings.a4 = 442
        val key = preferences.all.entries.single { it.value == 442 }.key
        for ((saved, expected) in listOf(414 to 440, 415 to 415, 466 to 466, 467 to 440, 0 to 440)) {
            preferences.edit { putInt(key, saved) }
            assertEquals(expected, settings.a4)
        }
    }
}
