package app.opentuner

import android.content.SharedPreferences
import androidx.core.content.edit
import app.opentuner.instrument.Instrument

/** Remembers the instrument, and the setup of each instrument. */
class Settings(private val preferences: SharedPreferences) {
    var instrument: Instrument
        get() = preferences.getString(INSTRUMENT, null).let { saved ->
            Instrument.entries.find { it.name == saved } ?: Instrument.KALIMBA
        }
        set(value) = preferences.edit { putString(INSTRUMENT, value.name) }

    fun setup(instrument: Instrument) = instrument.setup(preferences.getString(key(instrument), null))

    fun saveSetup(instrument: Instrument, id: String) = preferences.edit { putString(key(instrument), id) }

    private fun key(instrument: Instrument) = instrument.name.lowercase()

    private companion object {
        const val INSTRUMENT = "instrument"
    }
}
