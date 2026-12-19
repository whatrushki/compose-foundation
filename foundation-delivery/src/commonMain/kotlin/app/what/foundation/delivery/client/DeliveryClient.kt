package app.what.foundation.delivery.client

import app.what.foundation.data.settings.KeyValueStorage
import app.what.foundation.delivery.model.ChangelogRelease
import app.what.foundation.delivery.model.ChangelogResponse
import app.what.foundation.delivery.model.DeliveryNotification
import app.what.foundation.delivery.model.DeliveryNotificationResponse
import app.what.foundation.delivery.model.DeliveryType
import app.what.foundation.delivery.model.SurveySubmission
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json

data class DeliveryAppContext(
    val appId: String,
    val versionCode: Int,
    val institutionId: String = "",
    val platform: String = "android",
    val language: String = "ru"
)

class DeliveryClient(
    private val httpClient: HttpClient,
    private val storage: KeyValueStorage,
    private val rawBaseUrl: String = "https://raw.githubusercontent.com/whatrushki/delivery/main"
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val _notifications = MutableStateFlow<List<DeliveryNotification>>(emptyList())
    val notifications: StateFlow<List<DeliveryNotification>> = _notifications.asStateFlow()

    private val _readIds = MutableStateFlow(getReadNotificationIds())
    val readIds: StateFlow<Set<String>> = _readIds.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    suspend fun fetchActiveNotifications(
        appContext: DeliveryAppContext,
        forceRefresh: Boolean = false
    ): List<DeliveryNotification> {
        val url = "$rawBaseUrl/notifications/active.json"
        val cachedEtag = if (forceRefresh) "" else (storage.getString("delivery_notifications_etag") ?: "")
        val cachedPayload = storage.getString("delivery_notifications_payload") ?: ""

        val isRawGitHub = url.contains("raw.githubusercontent.com", ignoreCase = true)
        val responseText: String = try {
            val response: HttpResponse = httpClient.get(url) {
                // raw.githubusercontent.com rejects CORS OPTIONS preflight (403) when If-None-Match is sent from browsers.
                if (cachedEtag.isNotBlank() && !isRawGitHub) {
                    header(HttpHeaders.IfNoneMatch, cachedEtag)
                }
            }

            if (response.status == HttpStatusCode.NotModified && cachedPayload.isNotBlank()) {
                cachedPayload
            } else if (response.status.value in 200..299) {
                val text = response.bodyAsText()
                val etag = response.headers[HttpHeaders.ETag].orEmpty()
                if (etag.isNotBlank()) {
                    storage.putString("delivery_notifications_etag", etag)
                }
                storage.putString("delivery_notifications_payload", text)
                text
            } else {
                cachedPayload
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            cachedPayload
        }

        val active = filterActiveNotifications(responseText, appContext)
        updateFlows(active)
        return active
    }

    /**
     * Быстрая синхронизация из локально закэшированного payload без сети.
     */
    fun getCachedActiveNotifications(appContext: DeliveryAppContext): List<DeliveryNotification> {
        val cachedPayload = storage.getString("delivery_notifications_payload") ?: ""
        return filterActiveNotifications(cachedPayload, appContext).also(::updateFlows)
    }

    private fun filterActiveNotifications(
        responseText: String,
        appContext: DeliveryAppContext
    ): List<DeliveryNotification> {
        if (responseText.isBlank()) return emptyList()

        val parsed = try {
            json.decodeFromString<DeliveryNotificationResponse>(responseText)
        } catch (_: Exception) {
            return emptyList()
        }

        val now = Clock.System.now()
        val dismissedIds = getDismissedIds()

        return parsed.items.filter { item ->
            if (dismissedIds.contains(item.id)) return@filter false
            if (item.expiresAt < now) return@filter false
            item.startsAt?.let { if (it > now) return@filter false }

            val targeting = item.targeting ?: return@filter true
            if (targeting.appIds.isNotEmpty() && !targeting.appIds.contains(appContext.appId)) return@filter false
            targeting.minVersionCode?.let { if (appContext.versionCode < it) return@filter false }
            targeting.maxVersionCode?.let { if (appContext.versionCode > it) return@filter false }
            if (targeting.institutions.isNotEmpty() &&
                (appContext.institutionId.isBlank() || !targeting.institutions.contains(appContext.institutionId))
            ) return@filter false
            if (targeting.platforms.isNotEmpty() && !targeting.platforms.contains(appContext.platform)) return@filter false
            if (targeting.languages.isNotEmpty() && !targeting.languages.contains(appContext.language)) return@filter false

            true
        }
    }

    private fun updateFlows(active: List<DeliveryNotification>) {
        _notifications.value = active
        val read = getReadNotificationIds()
        _readIds.value = read
        _unreadCount.value = active.count { !read.contains(it.id) }
    }

    fun getDismissedIds(): Set<String> {
        val raw = storage.getString("delivery_dismissed_ids") ?: ""
        return if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun dismissNotification(id: String) {
        val updated = getDismissedIds() + id
        storage.putString("delivery_dismissed_ids", updated.joinToString(","))
        updateFlows(_notifications.value.filter { it.id != id })
    }

    fun dismissAllNotifications(ids: Collection<String>) {
        val updated = getDismissedIds() + ids
        storage.putString("delivery_dismissed_ids", updated.joinToString(","))
        updateFlows(_notifications.value.filter { !ids.contains(it.id) })
    }

    fun getReadNotificationIds(): Set<String> {
        val raw = storage.getString("delivery_read_ids") ?: ""
        return if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun markNotificationAsRead(id: String) {
        val updated = getReadNotificationIds() + id
        storage.putString("delivery_read_ids", updated.joinToString(","))
        updateFlows(_notifications.value)
    }

    fun markAllNotificationsAsRead(ids: Collection<String>) {
        val updated = getReadNotificationIds() + ids
        storage.putString("delivery_read_ids", updated.joinToString(","))
        updateFlows(_notifications.value)
    }

    /**
     * Помечает прочитанными только информационные уведомления (не опросы),
     * чтобы непройденный опрос оставался отмеченным до реальной отправки ответов.
     */
    fun markNonSurveyNotificationsAsRead(
        items: List<DeliveryNotification> = _notifications.value
    ) {
        val nonSurveyIds = items
            .filter { it.type != DeliveryType.SURVEY }
            .map { it.id }
        if (nonSurveyIds.isNotEmpty()) {
            markAllNotificationsAsRead(nonSurveyIds)
        }
    }

    fun markSurveyCompleted(id: String) {
        markNotificationAsRead(id)
        dismissNotification(id)
    }

    // ================= PUSH DELIVERY TRACKING =================

    fun getDeliveredPushIds(): Set<String> {
        val raw = storage.getString("delivery_pushed_ids") ?: ""
        return if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun markPushDelivered(id: String) {
        val updated = getDeliveredPushIds() + id
        storage.putString("delivery_pushed_ids", updated.joinToString(","))
    }

    fun getPendingPushNotifications(
        items: List<DeliveryNotification> = _notifications.value
    ): List<DeliveryNotification> {
        val pushed = getDeliveredPushIds()
        return items.filter { it.shouldSendPush && !pushed.contains(it.id) }
    }

    // ================= PROMPT SHEET & HOME BANNER =================

    fun snoozePrompt(id: String, cooldownHours: Int = 24) {
        val untilEpochMs = Clock.System.now().toEpochMilliseconds() + cooldownHours.coerceAtLeast(1) * 3_600_000L
        storage.putString("delivery_prompt_snooze_$id", untilEpochMs.toString())
    }

    fun shouldShowPrompt(item: DeliveryNotification): Boolean {
        if (!item.shouldShowPromptSheet) return false
        if (getDismissedIds().contains(item.id)) return false
        if (getReadNotificationIds().contains(item.id)) return false
        val rawUntil = storage.getString("delivery_prompt_snooze_${item.id}")?.toLongOrNull() ?: 0L
        return Clock.System.now().toEpochMilliseconds() >= rawUntil
    }

    fun getPromptCandidate(
        items: List<DeliveryNotification> = _notifications.value
    ): DeliveryNotification? = items.firstOrNull(::shouldShowPrompt)

    fun getHomeBannerCandidate(
        items: List<DeliveryNotification> = _notifications.value
    ): DeliveryNotification? = items.firstOrNull { it.homeBanner }

    // ================= CHANGELOG & SURVEY SUBMIT =================

    suspend fun fetchChangelog(appId: String = "schedule"): List<ChangelogRelease> {
        val url = "$rawBaseUrl/changelogs/$appId/releases.json"
        return try {
            val response: HttpResponse = httpClient.get(url)
            val text = response.bodyAsText()
            val parsed = json.decodeFromString<ChangelogResponse>(text)
            parsed.releases.sortedByDescending { it.versionCode }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            emptyList()
        }
    }

    suspend fun submitSurvey(
        submitUrl: String,
        submission: SurveySubmission
    ): Result<Unit> = runCatching {
        val response = httpClient.post(submitUrl) {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SurveySubmission.serializer(), submission))
        }
        if (response.status.value !in 200..299) {
            error("Failed to submit survey: HTTP ${response.status.value}")
        }
    }
}
