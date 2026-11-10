package app.what.foundation.auth.client

import app.what.foundation.auth.data.AuthPreferences
import app.what.foundation.auth.model.*
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.parameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.what.foundation.auth.sso.NoOpSsoBridge
import app.what.foundation.auth.sso.SsoSystemAccount
import app.what.foundation.auth.sso.WhatSsoBridge
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class WhatAuthManager(
    val config: WhatAuthConfig,
    private val httpClient: HttpClient,
    private val prefs: AuthPreferences,
    private val ssoBridge: WhatSsoBridge = NoOpSsoBridge
) {
    // Secondary constructor for backwards compatibility
    constructor(
        httpClient: HttpClient,
        prefs: AuthPreferences,
        baseUrl: String = "https://what-id.whatrushki-tech.workers.dev",
        ssoBridge: WhatSsoBridge = NoOpSsoBridge,
        clientId: String = "what-schedule",
        redirectUri: String = "app.what.auth://callback",
        appName: String = "WHAT App"
    ) : this(
        config = WhatAuthConfig(
            serverUrl = baseUrl,
            clientId = clientId,
            redirectUri = redirectUri,
            appName = appName
        ),
        httpClient = httpClient,
        prefs = prefs,
        ssoBridge = ssoBridge
    )

    val baseUrl: String
        get() = config.serverUrl

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Pending PKCE code verifier for in-flight authorization
    private var pendingCodeVerifier: String? = null

    val registryFlow: StateFlow<AccountRegistry> = prefs.accounts.observe()
        .map { it ?: AccountRegistry() }
        .stateIn(scope, SharingStarted.Eagerly, prefs.getRegistry())

    val activeAccountFlow: StateFlow<WhatAccount?> = registryFlow
        .map { it.activeAccount }
        .stateIn(scope, SharingStarted.Eagerly, prefs.getActiveAccount())

    val activeAccount: WhatAccount?
        get() = prefs.getActiveAccount()

    fun getDeviceId(): String {
        var id = prefs.deviceId.get() ?: ""
        if (id.isBlank()) {
            id = "dev_${Clock.System.now().toEpochMilliseconds()}_${(1000..9999).random()}"
            prefs.deviceId.set(id)
        }
        return id
    }

    fun getDeviceName(): String {
        val stored = prefs.deviceName.get() ?: ""
        return if (stored.isNotBlank()) stored else config.appName
    }

    suspend fun getAvailableProviders(): Result<List<AuthProviderInfo>> = runCatching {
        val response = httpClient.get("$baseUrl/api/auth/providers")
        val text = response.bodyAsText()
        val dto = json.decodeFromString<ProvidersResponseDto>(text)
        dto.providers
    }

    fun startAuthorizeFlow(
        clientId: String = config.clientId,
        redirectUri: String = config.redirectUri,
        deviceName: String = getDeviceName(),
        provider: String? = null,
        userId: String? = null
    ): String {
        val verifier = PkceUtils.generateCodeVerifier()
        pendingCodeVerifier = verifier
        val challenge = PkceUtils.generateCodeChallenge(verifier)
        val devId = getDeviceId()

        return buildString {
            append("$baseUrl/oauth/authorize")
            append("?client_id=").append(clientId)
            append("&redirect_uri=").append(redirectUri)
            append("&response_type=code")
            append("&scope=").append(config.scope)
            append("&code_challenge=").append(challenge)
            append("&code_challenge_method=S256")
            append("&device_id=").append(devId)
            append("&device_name=").append(deviceName)
            if (provider != null) {
                append("&provider=").append(provider)
            }
            if (userId != null) {
                append("&user_id=").append(userId)
            }
        }
    }

    suspend fun handleAuthCallback(
        code: String,
        redirectUri: String = config.redirectUri,
        clientId: String = config.clientId
    ): Result<WhatAccount> = runCatching {
        val verifier = pendingCodeVerifier ?: "pairing_flow"
        pendingCodeVerifier = null

        val response = httpClient.submitForm(
            url = "$baseUrl/oauth/token",
            formParameters = parameters {
                append("grant_type", "authorization_code")
                append("code", code)
                append("code_verifier", verifier)
                append("client_id", clientId)
                append("redirect_uri", redirectUri)
            }
        )

        val text = response.bodyAsText()
        val tokenDto = json.decodeFromString<TokenResponseDto>(text)

        if (tokenDto.error != null || tokenDto.accessToken.isNullOrBlank() || tokenDto.refreshToken.isNullOrBlank()) {
            error(tokenDto.errorDescription ?: tokenDto.error ?: "Token exchange failed")
        }

        val tokenBundle = TokenBundle(
            accessToken = tokenDto.accessToken,
            tokenType = tokenDto.tokenType,
            expiresInSec = tokenDto.expiresIn,
            refreshToken = tokenDto.refreshToken,
            idToken = tokenDto.idToken,
            issuedAtEpochSec = Clock.System.now().epochSeconds
        )

        // Fetch User Info
        val userProfile = fetchUserInfo(tokenBundle.accessToken).getOrThrow()

        // Fetch all linked identities immediately during login
        val serverIdentities = runCatching {
            val response = httpClient.get("$baseUrl/api/auth/identities") {
                header("Authorization", "Bearer ${tokenBundle.accessToken}")
            }
            val text = response.bodyAsText()
            json.decodeFromString<IdentitiesResponseDto>(text).identities
        }.getOrDefault(emptyList())

        val allProviders = (serverIdentities.map { it.provider } + listOfNotNull(
            if (!userProfile.telegramId.isNullOrBlank()) "telegram" else null
        )).distinct()

        val account = WhatAccount(
            userId = userProfile.sub,
            displayName = userProfile.name,
            username = userProfile.preferredUsername,
            avatarUrl = userProfile.picture,
            telegramId = userProfile.telegramId,
            tokens = tokenBundle,
            linkedProviders = allProviders,
            identities = serverIdentities
        )

        prefs.saveAccount(account, makeActive = true)
        ssoBridge.saveAccountToSystem(account)
        account
    }

    suspend fun getValidAccessToken(userId: String? = null): Result<String> = runCatching {
        val targetId = userId ?: prefs.getActiveAccount()?.userId ?: error("No active account")
        val account = prefs.getRegistry().accounts.firstOrNull { it.userId == targetId }
            ?: error("Account not found: $targetId")

        if (!account.tokens.isExpired) {
            return@runCatching account.tokens.accessToken
        }

        // Silent refresh with Token Rotation
        val refreshedAccount = refreshAccountTokens(account).getOrThrow()
        refreshedAccount.tokens.accessToken
    }

    private suspend fun refreshAccountTokens(account: WhatAccount): Result<WhatAccount> = runCatching {
        val response = httpClient.submitForm(
            url = "$baseUrl/oauth/token",
            formParameters = parameters {
                append("grant_type", "refresh_token")
                append("refresh_token", account.tokens.refreshToken)
            }
        )

        val text = response.bodyAsText()
        val tokenDto = json.decodeFromString<TokenResponseDto>(text)

        if (tokenDto.error != null || tokenDto.accessToken.isNullOrBlank() || tokenDto.refreshToken.isNullOrBlank()) {
            error("Refresh token error: ${tokenDto.errorDescription ?: tokenDto.error}")
        }

        val updatedTokens = TokenBundle(
            accessToken = tokenDto.accessToken,
            tokenType = tokenDto.tokenType,
            expiresInSec = tokenDto.expiresIn,
            refreshToken = tokenDto.refreshToken,
            idToken = tokenDto.idToken ?: account.tokens.idToken,
            issuedAtEpochSec = Clock.System.now().epochSeconds
        )

        val updatedAccount = account.copy(tokens = updatedTokens)
        prefs.saveAccount(updatedAccount, makeActive = (prefs.getActiveAccount()?.userId == account.userId))
        ssoBridge.saveAccountToSystem(updatedAccount)
        updatedAccount
    }

    suspend fun fetchUserInfo(accessToken: String): Result<UserInfoResponseDto> = runCatching {
        val response = httpClient.get("$baseUrl/oauth/userinfo") {
            header("Authorization", "Bearer $accessToken")
        }
        val text = response.bodyAsText()
        json.decodeFromString<UserInfoResponseDto>(text)
    }

    fun switchTo(userId: String) {
        prefs.setActiveAccount(userId)
    }

    fun removeAccount(userId: String) {
        scope.launch {
            logout(userId, removeFromSystem = false)
        }
    }

    fun removeAccountFromDevice(userId: String) {
        scope.launch {
            logout(userId, removeFromSystem = true)
        }
    }

    suspend fun logout(userId: String? = null, removeFromSystem: Boolean = false) {
        val targetId = userId ?: activeAccount?.userId
        if (targetId != null) {
            runCatching {
                val token = getValidAccessToken(targetId).getOrNull()
                if (token != null) {
                    httpClient.post("$baseUrl/api/sessions/logout") {
                        header("Authorization", "Bearer $token")
                    }
                }
            }
            prefs.removeAccount(targetId)
            if (removeFromSystem) {
                ssoBridge.removeAccountFromSystem(targetId)
            }
        }
    }

    fun logoutAll(removeFromSystem: Boolean = false) {
        scope.launch {
            val accounts = prefs.getRegistry().accounts
            accounts.forEach { acc ->
                runCatching {
                    val token = getValidAccessToken(acc.userId).getOrNull()
                    if (token != null) {
                        httpClient.post("$baseUrl/api/sessions/logout") {
                            header("Authorization", "Bearer $token")
                        }
                    }
                }
                if (removeFromSystem) {
                    ssoBridge.removeAccountFromSystem(acc.userId)
                }
            }
            prefs.clearAll()
        }
    }

    suspend fun getAvailableSystemAccounts(): List<SsoSystemAccount> {
        return ssoBridge.getSystemAccounts()
    }

    suspend fun getActiveSessions(): Result<List<DeviceSession>> = runCatching {
        val token = getValidAccessToken().getOrThrow()
        val response = httpClient.get("$baseUrl/api/sessions") {
            header("Authorization", "Bearer $token")
        }
        val text = response.bodyAsText()
        val res = json.decodeFromString<SessionsResponseDto>(text)
        if (!res.ok) error(res.error ?: "Failed to fetch sessions")
        res.sessions
    }

    suspend fun revokeSession(sessionId: String): Result<Boolean> = runCatching {
        val token = getValidAccessToken().getOrThrow()
        val response = httpClient.post("$baseUrl/api/sessions/revoke") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("{\"session_id\":\"$sessionId\"}")
        }
        response.status.value in 200..299
    }

    suspend fun revokeOtherSessions(): Result<Boolean> = runCatching {
        val token = getValidAccessToken().getOrThrow()
        val response = httpClient.post("$baseUrl/api/sessions/revoke-others") {
            header("Authorization", "Bearer $token")
        }
        response.status.value in 200..299
    }

    suspend fun initiateTelegramPairing(userId: String? = null): Result<PairingSessionResponseDto> = runCatching {
        val devId = getDeviceId()
        val devName = getDeviceName()
        val response = httpClient.post("$baseUrl/api/auth/telegram/session") {
            contentType(ContentType.Application.Json)
            setBody("{\"device_id\":\"$devId\",\"device_name\":\"$devName\"${if (userId != null) ",\"user_id\":\"$userId\"" else ""}}")
        }
        val text = response.bodyAsText()
        json.decodeFromString<PairingSessionResponseDto>(text)
    }

    suspend fun pollTelegramPairing(token: String): Result<PairingPollResponseDto> = runCatching {
        val response = httpClient.get("$baseUrl/api/auth/telegram/poll?token=$token")
        val text = response.bodyAsText()
        json.decodeFromString<PairingPollResponseDto>(text)
    }

    suspend fun initiateGitHubPairing(userId: String? = null): Result<PairingSessionResponseDto> = runCatching {
        val devId = getDeviceId()
        val devName = getDeviceName()
        val response = httpClient.post("$baseUrl/api/auth/github/session") {
            contentType(ContentType.Application.Json)
            setBody("{\"device_id\":\"$devId\",\"device_name\":\"$devName\"${if (userId != null) ",\"user_id\":\"$userId\"" else ""}}")
        }
        val text = response.bodyAsText()
        json.decodeFromString<PairingSessionResponseDto>(text)
    }

    suspend fun pollGitHubPairing(token: String): Result<PairingPollResponseDto> = runCatching {
        val response = httpClient.get("$baseUrl/api/auth/github/poll?token=$token")
        val text = response.bodyAsText()
        json.decodeFromString<PairingPollResponseDto>(text)
    }

    suspend fun fetchIdentities(): Result<IdentitiesResponseDto> = runCatching {
        val token = getValidAccessToken().getOrThrow()
        val response = httpClient.get("$baseUrl/api/auth/identities") {
            header("Authorization", "Bearer $token")
        }
        val text = response.bodyAsText()
        val res = json.decodeFromString<IdentitiesResponseDto>(text)
        if (res.ok) {
            val providers = res.identities.map { it.provider }.distinct()
            activeAccount?.let { acc ->
                val updated = acc.copy(
                    linkedProviders = providers,
                    identities = res.identities
                )
                prefs.saveAccount(updated, makeActive = true)
                ssoBridge.saveAccountToSystem(updated)
            }
        }
        res
    }

    /**
     * Updates profile display name and/or username, saving locally and syncing remotely.
     */
    suspend fun updateProfile(displayName: String, username: String?): Result<WhatAccount> = runCatching {
        val acc = activeAccount ?: error("No active account")
        val cleanName = displayName.trim().ifBlank { acc.displayName }
        val cleanUsername = username?.trim()?.removePrefix("@")?.ifBlank { null }

        // Attempt remote update on server (if endpoint supported)
        runCatching {
            val token = getValidAccessToken().getOrNull()
            if (token != null) {
                httpClient.post("$baseUrl/api/user/profile") {
                    header("Authorization", "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(buildString {
                        append("{\"display_name\":")
                        append(json.encodeToString(cleanName))
                        if (cleanUsername != null) {
                            append(",\"username\":")
                            append(json.encodeToString(cleanUsername))
                        }
                        append("}")
                    })
                }
            }
        }

        val updated = acc.copy(
            displayName = cleanName,
            username = cleanUsername ?: acc.username
        )
        prefs.saveAccount(updated, makeActive = true)
        ssoBridge.saveAccountToSystem(updated)
        updated
    }

    suspend fun unlinkIdentity(provider: String): Result<Boolean> = runCatching {
        val token = getValidAccessToken().getOrThrow()
        val response = httpClient.post("$baseUrl/api/auth/identities/unlink") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("{\"provider\":\"$provider\"}")
        }
        val success = response.status.value in 200..299
        if (success) {
            activeAccount?.let { acc ->
                val updated = acc.linkedProviders.filterNot { it == provider }
                prefs.saveAccount(acc.copy(linkedProviders = updated), makeActive = true)
            }
        }
        success
    }

    suspend fun executeAccountMerge(mergeToken: String, strategy: String = "full_merge"): Result<Boolean> = runCatching {
        val response = httpClient.post("$baseUrl/api/auth/merge") {
            contentType(ContentType.Application.Json)
            setBody("{\"merge_token\":\"$mergeToken\",\"strategy\":\"$strategy\"}")
        }
        response.status.value in 200..299
    }

    /**
     * Authenticates into this application using a saved system SSO account.
     */
    suspend fun loginWithSystemAccount(
        systemAccount: SsoSystemAccount,
        clientId: String = config.clientId
    ): Result<WhatAccount> = runCatching {
        val refreshToken = systemAccount.refreshToken
        if (refreshToken.isNullOrBlank()) error("No refresh token in system account")

        val account = tryExchangeSsoToken(systemAccount, refreshToken, clientId).getOrElse {
            WhatAccount(
                userId = systemAccount.userId,
                displayName = systemAccount.displayName ?: systemAccount.username ?: systemAccount.userId,
                username = systemAccount.username,
                avatarUrl = systemAccount.avatarUrl,
                telegramId = systemAccount.telegramId,
                tokens = TokenBundle(
                    accessToken = "",
                    tokenType = "Bearer",
                    expiresInSec = 0,
                    refreshToken = refreshToken,
                    idToken = systemAccount.idToken,
                    issuedAtEpochSec = Clock.System.now().epochSeconds
                ),
                linkedProviders = if (!systemAccount.telegramId.isNullOrBlank()) listOf("telegram") else emptyList()
            )
        }

        prefs.saveAccount(account, makeActive = true)
        ssoBridge.saveAccountToSystem(account)
        account
    }

    /**
     * Checks if a local session exists. If not, checks system SSO accounts and seamlessly logs in.
     * Also keeps the system account synced with latest local credentials.
     */
    suspend fun checkAndSyncSso(clientId: String = config.clientId): Result<WhatAccount?> = runCatching {
        val current = prefs.getActiveAccount()
        if (current != null) {
            ssoBridge.saveAccountToSystem(current)
            return@runCatching current
        }

        val systemAccounts = ssoBridge.getSystemAccounts()
        if (systemAccounts.isEmpty()) {
            return@runCatching null
        }

        val targetSystemAccount = systemAccounts.first()
        loginWithSystemAccount(targetSystemAccount, clientId).getOrThrow()
    }

    private suspend fun tryExchangeSsoToken(
        systemAccount: SsoSystemAccount,
        refreshToken: String,
        clientId: String
    ): Result<WhatAccount> = runCatching {
        val devId = getDeviceId()
        val devName = getDeviceName()

        val response = httpClient.submitForm(
            url = "$baseUrl/oauth/token",
            formParameters = parameters {
                append("grant_type", "refresh_token")
                append("refresh_token", refreshToken)
                append("client_id", clientId)
                append("device_id", devId)
                append("device_name", devName)
            }
        )

        val text = response.bodyAsText()
        val tokenDto = json.decodeFromString<TokenResponseDto>(text)

        if (tokenDto.error != null || tokenDto.accessToken.isNullOrBlank() || tokenDto.refreshToken.isNullOrBlank()) {
            error("SSO Token exchange failed: ${tokenDto.errorDescription ?: tokenDto.error}")
        }

        val tokenBundle = TokenBundle(
            accessToken = tokenDto.accessToken,
            tokenType = tokenDto.tokenType,
            expiresInSec = tokenDto.expiresIn,
            refreshToken = tokenDto.refreshToken,
            idToken = tokenDto.idToken ?: systemAccount.idToken,
            issuedAtEpochSec = Clock.System.now().epochSeconds
        )

        val userProfile = fetchUserInfo(tokenBundle.accessToken).getOrNull()

        val serverIdentities = if (tokenBundle.accessToken.isNotBlank()) {
            runCatching {
                val response = httpClient.get("$baseUrl/api/auth/identities") {
                    header("Authorization", "Bearer ${tokenBundle.accessToken}")
                }
                val text = response.bodyAsText()
                json.decodeFromString<IdentitiesResponseDto>(text).identities
            }.getOrDefault(emptyList())
        } else emptyList()

        val allProviders = (serverIdentities.map { it.provider } + listOfNotNull(
            if (!systemAccount.telegramId.isNullOrBlank() || !userProfile?.telegramId.isNullOrBlank()) "telegram" else null
        )).distinct()

        WhatAccount(
            userId = userProfile?.sub ?: systemAccount.userId,
            displayName = userProfile?.name ?: systemAccount.displayName ?: systemAccount.username ?: systemAccount.userId,
            username = userProfile?.preferredUsername ?: systemAccount.username,
            avatarUrl = userProfile?.picture ?: systemAccount.avatarUrl,
            telegramId = userProfile?.telegramId ?: systemAccount.telegramId,
            tokens = tokenBundle,
            linkedProviders = allProviders,
            identities = serverIdentities
        )
    }
}
