package app.opentuner

import android.content.SharedPreferences
import androidx.core.content.edit
import app.opentuner.instrument.Instrument
import app.opentuner.instrument.Setup
import app.opentuner.instrument.readSetups
import app.opentuner.instrument.writeSetups

/** Remembers the instrument, and for each one its setup and the tunings that the player made. */
class Settings(private val preferences: SharedPreferences) {
    var instrument: Instrument
        get() = preferences.getString(INSTRUMENT, null).let { saved ->
            Instrument.entries.find { it.name == saved } ?: Instrument.KALIMBA
        }
        set(value) = preferences.edit { putString(INSTRUMENT, value.name) }

    /** The saved setup, or the default one if it was deleted. */
    fun setup(instrument: Instrument): Setup {
        val id = preferences.getString(key(instrument), null)
        return customSetups(instrument).find { it.id == id } ?: instrument.setup(id)
    }

    fun saveSetup(instrument: Instrument, id: String) = preferences.edit { putString(key(instrument), id) }

    fun customSetups(instrument: Instrument) =
        readSetups(instrument, preferences.getString(customKey(instrument), null).orEmpty())

    /** Adds [setup], or replaces the one with the same id. */
    fun saveCustomSetup(instrument: Instrument, setup: Setup) {
        val saved = customSetups(instrument)
        val isNew = saved.none { it.id == setup.id }
        writeCustomSetups(instrument, if (isNew) saved + setup else saved.map { if (it.id == setup.id) setup else it })
    }

    fun deleteCustomSetup(instrument: Instrument, id: String) =
        writeCustomSetups(instrument, customSetups(instrument).filter { it.id != id })

    private fun writeCustomSetups(instrument: Instrument, setups: List<Setup>) =
        preferences.edit { putString(customKey(instrument), writeSetups(instrument, setups)) }

    private fun key(instrument: Instrument) = instrument.name.lowercase()

    /** The dot keeps it apart from every other key. */
    private fun customKey(instrument: Instrument) = "${key(instrument)}.tunings"

    private companion object {
        const val INSTRUMENT = "instrument"
    }
}
