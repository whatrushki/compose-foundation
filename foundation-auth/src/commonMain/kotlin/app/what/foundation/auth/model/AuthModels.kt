package app.what.foundation.auth.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WhatAuthConfig(
    val serverUrl: String,
    val clientId: String,
    val redirectUri: String,
    val appName: String,
    val scope: String = "openid profile offline_access"
)

@Serializable
data class AuthProviderInfo(
    val id: String,
    val name: String,
    val type: String = "oauth",
    val enabled: Boolean = true
)

@Serializable
data class TokenBundle(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresInSec: Long = 900L,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("id_token") val idToken: String? = null,
    val issuedAtEpochSec: Long = 0L
) {
    val isExpired: Boolean
        get() = (issuedAtEpochSec + expiresInSec - 60) < (kotlinx.datetime.Clock.System.now().epochSeconds)
}

@Serializable
data class WhatAccount(
    val userId: String,
    val displayName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val telegramId: String? = null,
    val identities: List<UserIdentity> = emptyList(),
    val tokens: TokenBundle,
    val linkedProviders: List<String> = emptyList(),
    val createdAtEpochSec: Long = kotlinx.datetime.Clock.System.now().epochSeconds
) {
    val githubIdentity: UserIdentity?
        get() = identities.firstOrNull { it.provider == "github" }

    val telegramIdentity: UserIdentity?
        get() = identities.firstOrNull { it.provider == "telegram" }
}

@Serializable
data class AccountRegistry(
    val activeUserId: String? = null,
    val accounts: List<WhatAccount> = emptyList()
) {
    val activeAccount: WhatAccount?
        get() = accounts.firstOrNull { it.userId == activeUserId } ?: accounts.firstOrNull()

    fun withAccount(account: WhatAccount, makeActive: Boolean = true): AccountRegistry {
        val updatedList = accounts.filterNot { it.userId == account.userId } + account
        return AccountRegistry(
            activeUserId = if (makeActive) account.userId else (activeUserId ?: account.userId),
            accounts = updatedList
        )
    }

    fun withoutAccount(userId: String): AccountRegistry {
        val updatedList = accounts.filterNot { it.userId == userId }
        val newActive = if (activeUserId == userId) updatedList.firstOrNull()?.userId else activeUserId
        return AccountRegistry(
            activeUserId = newActive,
            accounts = updatedList
        )
    }

    fun withActive(userId: String): AccountRegistry {
        return if (accounts.any { it.userId == userId }) {
            copy(activeUserId = userId)
        } else this
    }
}

@Serializable
data class DeviceSession(
    val id: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("device_name") val deviceName: String,
    val platform: String,
    @SerialName("ip_address") val ipAddress: String? = null,
    @SerialName("last_active_at") val lastActiveAt: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("is_current") val isCurrent: Boolean = false
)

@Serializable
data class TokenResponseDto(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresIn: Long = 900L,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("id_token") val idToken: String? = null,
    val scope: String? = null,
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null
)

@Serializable
data class UserInfoResponseDto(
    val sub: String,
    val name: String,
    @SerialName("preferred_username") val preferredUsername: String? = null,
    val picture: String? = null,
    @SerialName("telegram_id") val telegramId: String? = null,
    val error: String? = null
)

@Serializable
data class SessionsResponseDto(
    val ok: Boolean = false,
    val sessions: List<DeviceSession> = emptyList(),
    val error: String? = null
)

@Serializable
sealed class AuthProvider(val id: String, val displayName: String) {
    @Serializable
    data object Telegram : AuthProvider("telegram", "Telegram")
    @Serializable
    data object Google : AuthProvider("google", "Google")
    @Serializable
    data object Vk : AuthProvider("vk", "VK ID")
    @Serializable
    data object GitHub : AuthProvider("github", "GitHub")
    @Serializable
    data class Custom(val customId: String, val customName: String) : AuthProvider(customId, customName)

    companion object {
        fun fromId(id: String): AuthProvider = when (id.lowercase()) {
            "telegram" -> Telegram
            "google" -> Google
            "vk" -> Vk
            "github" -> GitHub
            else -> Custom(id, id.uppercase())
        }
    }
}

@Serializable
data class UserIdentity(
    val provider: String,
    @SerialName("provider_user_id") val providerUserId: String,
    @SerialName("provider_username") val providerUsername: String? = null,
    @SerialName("linked_at") val linkedAt: String? = null
)

@Serializable
data class AccountSummary(
    val id: String,
    val name: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class MergeConflictDto(
    val ok: Boolean = false,
    val status: String? = null,
    @SerialName("merge_token") val mergeToken: String? = null,
    @SerialName("source_account") val sourceAccount: AccountSummary? = null,
    @SerialName("target_account") val targetAccount: AccountSummary? = null,
    val error: String? = null
)

@Serializable
data class PairingSessionResponseDto(
    val ok: Boolean = false,
    val token: String? = null,
    @SerialName("deep_link") val deepLink: String? = null,
    @SerialName("auth_url") val authUrl: String? = null,
    @SerialName("expires_in_sec") val expiresInSec: Long = 600L,
    val error: String? = null
)

@Serializable
data class PairingPollResponseDto(
    val ok: Boolean = false,
    val status: String = "pending",
    @SerialName("auth_code") val authCode: String? = null,
    val error: String? = null
)

@Serializable
data class IdentitiesResponseDto(
    val ok: Boolean = false,
    @SerialName("has_password") val hasPassword: Boolean = false,
    val identities: List<UserIdentity> = emptyList(),
    val error: String? = null
)

@Serializable
data class ProvidersResponseDto(
    val ok: Boolean = false,
    val providers: List<AuthProviderInfo> = emptyList(),
    val error: String? = null
)
