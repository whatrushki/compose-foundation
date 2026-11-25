package app.what.foundation.data.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class AndroidKeyValueStorage(private val prefs: SharedPreferences) : KeyValueStorage {
    private val _changes = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 64)
    override val changes: Flow<String> = _changes.asSharedFlow()

    private val changeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != null) {
            _changes.tryEmit(key)
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(changeListener)
    }

    override fun getString(key: String, defaultValue: String?): String? =
        prefs.getString(key, defaultValue)

    override fun putString(key: String, value: String?) {
        prefs.edit {
            if (value == null) remove(key) else putString(key, value)
        }
        _changes.tryEmit(key)
    }

    override fun setOnChangeListener(listener: (key: String) -> Unit) {}
}
