package app.what.foundation.theming.client

import app.what.foundation.data.settings.KeyValueStorage
import app.what.foundation.theming.model.SeasonalThemeFeed
import app.what.foundation.theming.model.SeasonalThemeJson
import app.what.foundation.theming.model.SeasonalThemeSpec
import app.what.foundation.theming.presets.BuiltinSeasonalPresets
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class SeasonalThemeAppContext(
    val appId: String,
    val versionCode: Int,
    val platform: String = "android"
)

class SeasonalThemeManager(
    private val httpClient: HttpClient,
    private val storage: KeyValueStorage,
    private val feedUrl: String = "https://raw.githubusercontent.com/whatrushki/delivery/main/themes/active.json",
    initialPresets: List<SeasonalThemeSpec> = BuiltinSeasonalPresets.defaults()
) {
    private val localPresets = LinkedHashMap<String, SeasonalThemeSpec>().apply {
        initialPresets.forEach { put(it.id, it) }
    }

    private val _activeTheme = MutableStateFlow<SeasonalThemeSpec?>(null)
    val activeTheme: StateFlow<SeasonalThemeSpec?> = _activeTheme.asStateFlow()

    fun registerPreset(preset: SeasonalThemeSpec) {
        localPresets[preset.id] = preset
    }

    /**
     * Быстро вычисляет активную тему из локальных пресетов и уже закэшированного удалённого фида (без сетевого ожидания).
     */
    fun resolveCached(appContext: SeasonalThemeAppContext): SeasonalThemeSpec? {
        val cachedPayload = storage.getString(KEY_PAYLOAD).orEmpty()
        val remoteThemes = parseThemes(cachedPayload)
        return selectActiveTheme(remoteThemes, appContext).also {
            _activeTheme.value = it
        }
    }

    /**
     * Синхронизирует удалённый Canvas-конфиг с поддержкой HTTP ETag и обновляет activeTheme.
     */
    suspend fun sync(
        appContext: SeasonalThemeAppContext,
        forceRefresh: Boolean = false
    ): SeasonalThemeSpec? {
        val cachedEtag = if (forceRefresh) "" else storage.getString(KEY_ETAG).orEmpty()
        val cachedPayload = storage.getString(KEY_PAYLOAD).orEmpty()

        val payloadText = try {
            val response: HttpResponse = httpClient.get(feedUrl) {
                if (cachedEtag.isNotBlank()) {
                    header(HttpHeaders.IfNoneMatch, cachedEtag)
                }
            }
            when {
                response.status == HttpStatusCode.NotModified && cachedPayload.isNotBlank() -> cachedPayload
                response.status.value in 200..299 -> {
                    val body = response.bodyAsText()
                    val etag = response.headers[HttpHeaders.ETag].orEmpty()
                    if (etag.isNotBlank()) storage.putString(KEY_ETAG, etag)
                    storage.putString(KEY_PAYLOAD, body)
                    body
                }
                else -> cachedPayload
            }
        } catch (_: Exception) {
            cachedPayload
        }

        val remoteThemes = parseThemes(payloadText)
        return selectActiveTheme(remoteThemes, appContext).also {
            _activeTheme.value = it
        }
    }

    private fun parseThemes(payload: String): List<SeasonalThemeSpec> {
        if (payload.isBlank()) return emptyList()
        return runCatching {
            SeasonalThemeJson.decodeFromString<SeasonalThemeFeed>(payload).themes
        }.getOrDefault(emptyList())
    }

    private fun selectActiveTheme(
        remoteThemes: List<SeasonalThemeSpec>,
        appContext: SeasonalThemeAppContext
    ): SeasonalThemeSpec? {
        val now = Clock.System.now()
        val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date

        // Удалённый конфиг с тем же id имеет приоритет и заменяет локальный пресет
        val merged = LinkedHashMap(localPresets)
        remoteThemes.forEach { merged[it.id] = it }

        return merged.values
            .filter { spec ->
                val targeting = spec.targeting
                if (targeting != null) {
                    if (targeting.appIds.isNotEmpty() && !targeting.appIds.contains(appContext.appId)) return@filter false
                    targeting.minVersionCode?.let { if (appContext.versionCode < it) return@filter false }
                    targeting.maxVersionCode?.let { if (appContext.versionCode > it) return@filter false }
                    if (targeting.platforms.isNotEmpty() && !targeting.platforms.contains(appContext.platform)) return@filter false
                }

                val hasExplicitDates = spec.startsAt != null || spec.expiresAt != null
                if (hasExplicitDates) {
                    if (spec.startsAt != null && now < spec.startsAt) return@filter false
                    if (spec.expiresAt != null && now > spec.expiresAt) return@filter false
                    true
                } else {
                    spec.recurringWindow?.matches(today) ?: true
                }
            }
            .maxByOrNull { it.priority }
    }

    private companion object {
        const val KEY_ETAG = "theming_remote_etag"
        const val KEY_PAYLOAD = "theming_remote_payload"
    }
}
