package app.what.foundation.delivery.account.client

import app.what.foundation.delivery.account.model.*
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json

class AccountBridgeClient(
    private val httpClient: HttpClient,
    private val baseUrl: String = "https://what-assistant.whatrushki-tech.workers.dev"
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun getBindingStatus(appUserId: String): Result<TelegramBindingState> = runCatching {
        val response = httpClient.get("$baseUrl/api/auth/telegram/status") {
            parameter("app_user_id", appUserId)
        }
        val text = response.bodyAsText()
        val parsed = json.decodeFromString<TelegramStatusApiResponse>(text)
        if (!parsed.ok) {
            error(parsed.error ?: "Failed to fetch status")
        }

        TelegramBindingState(
            isLinked = parsed.linked,
            username = parsed.binding?.telegramUsername,
            firstName = parsed.binding?.telegramFirstName,
            linkedAt = parsed.binding?.linkedAt,
            isLoading = false
        )
    }

    suspend fun generateDeepLink(appUserId: String, appId: String = "schedule"): Result<String> = runCatching {
        val response = httpClient.post("$baseUrl/api/auth/telegram/generate-link") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(GenerateLinkApiRequest.serializer(), GenerateLinkApiRequest(appUserId, appId)))
        }
        val text = response.bodyAsText()
        val parsed = json.decodeFromString<GenerateLinkApiResponse>(text)
        if (!parsed.ok || parsed.deepLink.isNullOrBlank()) {
            error(parsed.error ?: "Failed to generate Telegram deep link")
        }
        parsed.deepLink
    }

    suspend fun unlink(appUserId: String): Result<Boolean> = runCatching {
        val response = httpClient.post("$baseUrl/api/auth/telegram/unlink") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(UnlinkApiRequest.serializer(), UnlinkApiRequest(appUserId)))
        }
        val text = response.bodyAsText()
        val parsed = json.decodeFromString<UnlinkApiResponse>(text)
        if (!parsed.ok) {
            error(parsed.error ?: "Failed to unlink Telegram")
        }
        parsed.unlinked
    }

    suspend fun getUserTickets(appUserId: String): Result<List<TicketSummary>> = runCatching {
        val response = httpClient.get("$baseUrl/api/feedbacks/user") {
            parameter("app_user_id", appUserId)
        }
        val text = response.bodyAsText()
        val parsed = json.decodeFromString<UserTicketsApiResponse>(text)
        if (!parsed.ok) {
            error(parsed.error ?: "Failed to load user tickets")
        }
        parsed.tickets
    }

    suspend fun getTicketThread(ticketId: String): Result<Pair<TicketSummary?, List<TicketMessageItem>>> = runCatching {
        val response = httpClient.get("$baseUrl/api/feedbacks/$ticketId/messages")
        val text = response.bodyAsText()
        val parsed = json.decodeFromString<TicketMessagesApiResponse>(text)
        if (!parsed.ok) {
            error(parsed.error ?: "Failed to load ticket thread")
        }
        Pair(parsed.ticket, parsed.messages)
    }

    suspend fun sendTicketReply(ticketId: String, appUserId: String, messageText: String): Result<TicketMessageItem> = runCatching {
        val response = httpClient.post("$baseUrl/api/feedbacks/$ticketId/messages") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(PostTicketMessageRequest.serializer(), PostTicketMessageRequest(appUserId, messageText)))
        }
        val text = response.bodyAsText()
        val parsed = json.decodeFromString<PostTicketMessageResponse>(text)
        if (!parsed.ok || parsed.message == null) {
            error(parsed.error ?: "Failed to send reply")
        }
        parsed.message
    }
}
