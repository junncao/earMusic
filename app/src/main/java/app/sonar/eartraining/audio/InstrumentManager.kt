package app.sonar.eartraining.audio

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global manager for instrument type selection.
 * Uses SharedPreferences for persistence.
 */
object InstrumentManager {

    private const val PREFS_NAME = "instrument_prefs"
    private const val INSTRUMENT_TYPE_KEY = "instrument_type"

    private val _currentType = MutableStateFlow(InstrumentType.PIANO)
    val currentType: StateFlow<InstrumentType> = _currentType.asStateFlow()

    private var prefs: SharedPreferences? = null

    /**
     * Initialize with a Context.
     */
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedOrdinal = prefs?.getInt(INSTRUMENT_TYPE_KEY, InstrumentType.PIANO.ordinal)
            ?: InstrumentType.PIANO.ordinal
        val type = InstrumentType.entries.getOrNull(storedOrdinal) ?: InstrumentType.PIANO
        _currentType.value = type
    }

    /**
     * Set instrument type.
     */
    fun setInstrumentType(type: InstrumentType) {
        _currentType.value = type
        prefs?.edit()?.putInt(INSTRUMENT_TYPE_KEY, type.ordinal)?.apply()
    }
}
