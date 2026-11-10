package app.what.foundation.auth.sso

import app.what.foundation.auth.model.WhatAccount

data class SsoSystemAccount(
    val userId: String,
    val username: String?,
    val displayName: String?,
    val avatarUrl: String?,
    val telegramId: String?,
    val refreshToken: String?,
    val idToken: String?
)

interface WhatSsoBridge {
    suspend fun getSystemAccounts(): List<SsoSystemAccount>
    suspend fun saveAccountToSystem(account: WhatAccount)
    suspend fun removeAccountFromSystem(userId: String)
    suspend fun getAuthToken(account: SsoSystemAccount, clientId: String): Result<String>
}

object NoOpSsoBridge : WhatSsoBridge {
    override suspend fun getSystemAccounts(): List<SsoSystemAccount> = emptyList()
    override suspend fun saveAccountToSystem(account: WhatAccount) {}
    override suspend fun removeAccountFromSystem(userId: String) {}
    override suspend fun getAuthToken(account: SsoSystemAccount, clientId: String): Result<String> =
        Result.failure(UnsupportedOperationException("SSO not supported on this platform"))
}
