package app.what.foundation.delivery.account.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TelegramBindingDto(
    @SerialName("app_user_id") val appUserId: String = "",
    @SerialName("telegram_chat_id") val telegramChatId: Long = 0L,
    @SerialName("telegram_username") val telegramUsername: String? = null,
    @SerialName("telegram_first_name") val telegramFirstName: String? = null,
    @SerialName("app_id") val appId: String = "schedule",
    @SerialName("linked_at") val linkedAt: String = ""
)

@Serializable
data class TelegramStatusApiResponse(
    val ok: Boolean = false,
    val linked: Boolean = false,
    val binding: TelegramBindingDto? = null,
    val error: String? = null
)

@Serializable
data class GenerateLinkApiResponse(
    val ok: Boolean = false,
    @SerialName("deep_link") val deepLink: String? = null,
    val token: String? = null,
    @SerialName("expires_in_sec") val expiresInSec: Long? = null,
    val error: String? = null
)

@Serializable
data class GenerateLinkApiRequest(
    @SerialName("app_user_id") val appUserId: String,
    @SerialName("app_id") val appId: String = "schedule"
)

@Serializable
data class UnlinkApiRequest(
    @SerialName("app_user_id") val appUserId: String
)

@Serializable
data class UnlinkApiResponse(
    val ok: Boolean = false,
    val unlinked: Boolean = false,
    val error: String? = null
)

@Serializable
data class TicketSummary(
    val id: String,
    val type: String = "feature",
    val title: String,
    val description: String = "",
    val status: String = "new",
    @SerialName("device_info") val deviceInfo: String? = null,
    @SerialName("app_version") val appVersion: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class UserTicketsApiResponse(
    val ok: Boolean = false,
    val tickets: List<TicketSummary> = emptyList(),
    val error: String? = null
)

@Serializable
data class TicketMessageItem(
    val id: Long = 0L,
    @SerialName("ticket_id") val ticketId: String,
    @SerialName("sender_type") val senderType: String, // 'user' | 'admin' | 'bot'
    @SerialName("sender_id") val senderId: String = "",
    @SerialName("sender_name") val senderName: String = "",
    val text: String,
    @SerialName("attachments_json") val attachmentsJson: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class TicketMessagesApiResponse(
    val ok: Boolean = false,
    val ticket: TicketSummary? = null,
    val messages: List<TicketMessageItem> = emptyList(),
    val error: String? = null
)

@Serializable
data class PostTicketMessageRequest(
    @SerialName("app_user_id") val appUserId: String,
    val text: String
)

@Serializable
data class PostTicketMessageResponse(
    val ok: Boolean = false,
    val message: TicketMessageItem? = null,
    val error: String? = null
)

data class TelegramBindingState(
    val isLinked: Boolean = false,
    val username: String? = null,
    val firstName: String? = null,
    val linkedAt: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
