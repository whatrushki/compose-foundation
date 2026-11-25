package app.what.foundation.data.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import platform.Foundation.NSUserDefaults

class IosKeyValueStorage(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults
) : KeyValueStorage {
    private val _changes = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 64)
    override val changes: Flow<String> = _changes.asSharedFlow()

    override fun getString(key: String, defaultValue: String?): String? {
        val value = defaults.stringForKey(key)
        return value ?: defaultValue
    }

    override fun putString(key: String, value: String?) {
        if (value == null) defaults.removeObjectForKey(key)
        else defaults.setObject(value, forKey = key)
        _changes.tryEmit(key)
    }

    override fun setOnChangeListener(listener: (key: String) -> Unit) {}
}
