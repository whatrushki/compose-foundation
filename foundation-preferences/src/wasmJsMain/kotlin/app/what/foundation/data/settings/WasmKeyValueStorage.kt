package app.what.foundation.data.settings

import kotlinx.browser.localStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class WasmKeyValueStorage : KeyValueStorage {
    private val _changes = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 64)
    override val changes: Flow<String> = _changes.asSharedFlow()

    override fun getString(key: String, defaultValue: String?): String? {
        val v = localStorage.getItem(key)
        return v ?: defaultValue
    }

    override fun putString(key: String, value: String?) {
        if (value == null) localStorage.removeItem(key)
        else localStorage.setItem(key, value)
        _changes.tryEmit(key)
    }

    override fun setOnChangeListener(listener: (key: String) -> Unit) {}
}
