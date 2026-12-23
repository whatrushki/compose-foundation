package app.what.foundation.data.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap

class JvmKeyValueStorage(
    appName: String = "app_preferences",
    private val file: File = File(System.getProperty("user.home"), ".$appName/preferences.json")
) : KeyValueStorage {
    constructor(file: File) : this(appName = file.nameWithoutExtension, file = file)
    private val map = ConcurrentHashMap<String, String>()
    private val _changes = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 64)
    override val changes: Flow<String> = _changes.asSharedFlow()
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val persistLock = Any()

    init {
        try {
            file.parentFile?.mkdirs()
            if (file.exists()) {
                val content = file.readText()
                val loaded = json.decodeFromString<Map<String, String>>(content)
                map.putAll(loaded)
            }
        } catch (e: Exception) {
            System.err.println("[JvmKeyValueStorage] Failed to load ${file.absolutePath}: ${e.message}")
        }
    }

    private fun persist() {
        synchronized(persistLock) {
            try {
                val parent = file.parentFile
                parent?.mkdirs()
                val text = json.encodeToString(map.toMap())
                val targetPath = file.toPath()
                val tempPath = Files.createTempFile(parent?.toPath(), file.name, ".tmp")
                try {
                    Files.writeString(tempPath, text)
                    try {
                        Files.move(
                            tempPath,
                            targetPath,
                            StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE
                        )
                    } catch (_: AtomicMoveNotSupportedException) {
                        Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING)
                    }
                } catch (e: Exception) {
                    runCatching { Files.deleteIfExists(tempPath) }
                    throw e
                }
            } catch (e: Exception) {
                System.err.println("[JvmKeyValueStorage] Failed to persist ${file.absolutePath}: ${e.message}")
            }
        }
    }

    override fun getString(key: String, defaultValue: String?): String? {
        return map[key] ?: defaultValue
    }

    override fun putString(key: String, value: String?) {
        if (value == null) {
            map.remove(key)
        } else {
            map[key] = value
        }
        persist()
        _changes.tryEmit(key)
    }

    override fun setOnChangeListener(listener: (key: String) -> Unit) {}
}
