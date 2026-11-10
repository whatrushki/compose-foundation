package app.what.foundation.auth.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.what.foundation.auth.client.WhatAuthManager
import app.what.foundation.auth.model.DeviceSession
import app.what.foundation.auth.model.UserIdentity
import app.what.foundation.auth.sso.SsoSystemAccount
import app.what.foundation.ui.Gap
import app.what.foundation.ui.animations.LiquidBackground
import app.what.foundation.ui.bclick
import app.what.foundation.ui.controllers.rememberDialogController
import app.what.foundation.ui.icons.WHATIcons
import app.what.foundation.ui.icons.filled.Github
import app.what.foundation.ui.icons.filled.Telegram
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private fun generateAccountGradient(identifier: String): Pair<Color, Color> {
    var hash = 0L
    for (char in identifier) {
        hash = (hash * 31L + char.code.toLong()) and 0xFFFFFFFFL
    }
    val hue1 = (hash % 360).toFloat()
    val hue2 = ((hue1 + 38f) % 360f)

    val c1 = hslToColor(hue1, 0.68f, 0.50f)
    val c2 = hslToColor(hue2, 0.74f, 0.42f)
    return Pair(c1, c2)
}

private fun hslToColor(hue: Float, saturation: Float, lightness: Float): Color {
    val c = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
    val x = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
    val m = lightness - c / 2f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r1 + m, g1 + m, b1 + m, 1f)
}

private data class AvailableAccountItem(
    val userId: String,
    val displayName: String,
    val username: String?,
    val localAccount: app.what.foundation.auth.model.WhatAccount? = null,
    val systemAccount: SsoSystemAccount? = null
)

@Composable
private fun LiquidGradientAvatar(
    identifier: String,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp
) {
    val (base1, base2) = remember(identifier) { generateAccountGradient(identifier) }
    val layers = remember(identifier, base1, base2) {
        val hash = identifier.hashCode()
        val hue3 = ((hash.ushr(8) % 360 + 360) % 360).toFloat()
        val base3 = hslToColor(hue3, 0.70f, 0.45f)
        listOf(
            base1 to base2,
            base2 to base3,
            base3 to base1
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(base1),
        contentAlignment = Alignment.Center
    ) {
        LiquidBackground(
            layers = layers,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private val TelegramBlue = Color(0xFF2AABEE)

private enum class SheetScreen {
    Main,
    Devices
}

sealed interface PairingProgressState {
    data object Idle : PairingProgressState
    data class Waiting(
        val provider: String, // "telegram" or "github"
        val token: String,
        val launchUri: String,
        val isLinking: Boolean
    ) : PairingProgressState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatAccountChooserSheet(
    modifier: Modifier = Modifier,
    authManager: WhatAuthManager,
    onAddNewAccount: (() -> Unit)? = null,
    onSignInWithProvider: ((provider: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val dialogController = rememberDialogController()

    val registry by authManager.registryFlow.collectAsState()
    val activeAccount by authManager.activeAccountFlow.collectAsState()

    var currentScreen by remember { mutableStateOf(SheetScreen.Main) }

    var sessionsList by remember { mutableStateOf<List<DeviceSession>>(emptyList()) }
    var isLoadingSessions by remember { mutableStateOf(false) }

    var identities by remember(activeAccount?.userId, activeAccount?.identities) {
        mutableStateOf<List<UserIdentity>>(activeAccount?.identities ?: emptyList())
    }
    var isLoadingIdentities by remember { mutableStateOf(false) }

    var pairingState by remember { mutableStateOf<PairingProgressState>(PairingProgressState.Idle) }
    var pairingError by remember { mutableStateOf<String?>(null) }
    var isStartingPairing by remember { mutableStateOf(false) }

    var providerToUnlink by remember { mutableStateOf<String?>(null) }
    var isUnlinking by remember { mutableStateOf(false) }

    var systemAccounts by remember { mutableStateOf<List<SsoSystemAccount>>(emptyList()) }

    LaunchedEffect(activeAccount) {
        if (activeAccount == null) {
            try {
                systemAccounts = authManager.getAvailableSystemAccounts()
            } catch (_: Exception) {}
        }
    }

    // Fetch linked identities whenever active account changes or pairing finishes
    val refreshIdentities: () -> Unit = {
        if (activeAccount != null) {
            isLoadingIdentities = true
            coroutineScope.launch {
                authManager.fetchIdentities()
                    .onSuccess { res ->
                        identities = res.identities
                        isLoadingIdentities = false
                    }
                    .onFailure {
                        isLoadingIdentities = false
                    }
            }
        }
    }

    val loadSessions: () -> Unit = {
        isLoadingSessions = true
        coroutineScope.launch {
            authManager.getActiveSessions()
                .onSuccess {
                    sessionsList = it
                    isLoadingSessions = false
                }
                .onFailure {
                    isLoadingSessions = false
                }
        }
    }

    LaunchedEffect(activeAccount?.userId, activeAccount?.tokens?.accessToken) {
        refreshIdentities()
    }

    // Direct Telegram auth handler (launches Telegram app directly without browser)
    fun startTelegramAuth(isLinking: Boolean) {
        isStartingPairing = true
        pairingError = null
        coroutineScope.launch {
            val targetUserId = if (isLinking) activeAccount?.userId else null
            authManager.initiateTelegramPairing(userId = targetUserId)
                .onSuccess { session ->
                    isStartingPairing = false
                    val token = session.token ?: ""
                    val cleanStart = if (token.startsWith("auth_")) token else "auth_$token"
                    val deepLink = session.deepLink ?: "https://t.me/whatrushki_bot?start=$cleanStart"
                    val botDomain = session.deepLink?.substringAfter("t.me/")?.substringBefore("?")?.ifBlank { null } ?: "whatrushki_bot"
                    val tgUri = "tg://resolve?domain=$botDomain&start=$cleanStart"

                    // Try launching Telegram app directly; fallback to https deep link
                    try {
                        uriHandler.openUri(tgUri)
                    } catch (_: Exception) {
                        uriHandler.openUri(deepLink)
                    }

                    pairingState = PairingProgressState.Waiting(
                        provider = "telegram",
                        token = token,
                        launchUri = tgUri,
                        isLinking = isLinking
                    )
                }
                .onFailure { err ->
                    isStartingPairing = false
                    pairingError = err.message ?: "Не удалось начать авторизацию в Telegram"
                }
        }
    }

    // Direct GitHub OAuth flow (Google/standard SSO style: 1 hop App -> GitHub -> App)
    fun startGitHubAuth(isLinking: Boolean) {
        pairingError = null
        val targetUserId = if (isLinking) activeAccount?.userId else null
        val url = authManager.startAuthorizeFlow(
            provider = "github",
            userId = targetUserId
        )
        try {
            uriHandler.openUri(url)
        } catch (e: Exception) {
            pairingError = "Не удалось открыть браузер: ${e.message}"
        }
    }

    // Background polling while in Telegram waiting state
    LaunchedEffect(pairingState) {
        val currentWaiting = pairingState as? PairingProgressState.Waiting ?: return@LaunchedEffect
        while (isActive) {
            delay(1500L)
            val pollRes = authManager.pollTelegramPairing(currentWaiting.token)

            pollRes.onSuccess { poll ->
                if (poll.status == "confirmed") {
                    if (currentWaiting.isLinking) {
                        // Linked to current account
                        refreshIdentities()
                        pairingState = PairingProgressState.Idle
                    } else {
                        // New login / exchange code
                        val code = poll.authCode
                        if (!code.isNullOrBlank()) {
                            authManager.handleAuthCallback(code)
                                .onSuccess {
                                    refreshIdentities()
                                    pairingState = PairingProgressState.Idle
                                }
                                .onFailure { err ->
                                    pairingError = err.message ?: "Ошибка получения токена"
                                    pairingState = PairingProgressState.Idle
                                }
                        } else {
                            pairingState = PairingProgressState.Idle
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 24.dp)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val currentWaiting = pairingState as? PairingProgressState.Waiting

        if (currentWaiting != null) {
            // ==========================================
            // СОСТОЯНИЕ ОЖИДАНИЯ АВТОРИЗАЦИИ (TELEGRAM / GITHUB)
            // ==========================================
            Gap(16.dp)

            Surface(
                shape = CircleShape,
                color = if (currentWaiting.provider == "telegram") MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (currentWaiting.provider == "telegram") WHATIcons.Telegram else WHATIcons.Github,
                        contentDescription = null,
                        tint = if (currentWaiting.provider == "telegram") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Gap(14.dp)

            Text(
                text = if (currentWaiting.provider == "telegram") "Подтвердите вход в Telegram"
                else "Авторизация через GitHub",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Gap(6.dp)

            Text(
                text = if (currentWaiting.provider == "telegram") {
                    "Откройте @whatrushki_bot и нажмите кнопку «Подтвердить вход». Авторизация завершится автоматически."
                } else {
                    "Завершите авторизацию в окне браузера. После подтверждения приложение продолжит работу."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Gap(20.dp)

            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary
            )

            Gap(24.dp)

            Button(
                onClick = {
                    try {
                        uriHandler.openUri(currentWaiting.launchUri)
                    } catch (_: Exception) {}
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (currentWaiting.provider == "telegram") "Открыть Telegram снова" else "Открыть браузер",
                    fontWeight = FontWeight.SemiBold
                )
            }

            Gap(10.dp)

            OutlinedButton(
                onClick = { pairingState = PairingProgressState.Idle },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(text = "Отмена", color = MaterialTheme.colorScheme.onSurface)
            }

            Gap(16.dp)
        } else if (currentScreen == SheetScreen.Devices) {
            // ==========================================
            // ЭКРАН УПРАВЛЕНИЯ УСТРОЙСТВАМИ (ВСТРОЕННЫЙ В SHEET)
            // ==========================================
            Gap(8.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Устройства и сессии",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Активные входы в ваш аккаунт WHAT ID",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                IconButton(onClick = { loadSessions() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Обновить",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Gap(16.dp)

            val currentDeviceName = authManager.getDeviceName()

            if (isLoadingSessions) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        // Текущее устройство
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Devices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Gap(12.dp)

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentDeviceName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Текущая сессия",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Другие устройства
                        val otherSessions = sessionsList.filterNot { it.isCurrent }
                        if (otherSessions.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                            )

                            otherSessions.forEachIndexed { idx, s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Devices,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Gap(12.dp)

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.deviceName.ifBlank { "Устройство" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = s.lastActiveAt.take(10).ifBlank { "Активно" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                authManager.revokeSession(s.id)
                                                sessionsList = sessionsList.filterNot { it.id == s.id }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = "Завершить",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (idx < otherSessions.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                        modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val otherSessions = sessionsList.filterNot { it.isCurrent }
                if (otherSessions.isNotEmpty()) {
                    Gap(8.dp)
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                authManager.revokeOtherSessions()
                                loadSessions()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Завершить другие сеансы",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Gap(16.dp)

            Button(
                onClick = { currentScreen = SheetScreen.Main },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text(text = "Вернуться в профиль", fontWeight = FontWeight.SemiBold)
            }

            Gap(8.dp)
        } else if (activeAccount == null) {
            // ==========================================
            // НЕ АВТОРИЗОВАН (ГОСТЬ / СОХРАНЁННЫЙ АККАУНТ)
            // ==========================================
            Gap(12.dp)

            val availableAccounts = remember(systemAccounts, registry.accounts) {
                val result = mutableListOf<AvailableAccountItem>()
                val seenIds = mutableSetOf<String>()

                for (acc in registry.accounts) {
                    seenIds.add(acc.userId)
                    result.add(
                        AvailableAccountItem(
                            userId = acc.userId,
                            displayName = acc.displayName,
                            username = acc.username,
                            localAccount = acc
                        )
                    )
                }

                for (sys in systemAccounts) {
                    if (sys.userId !in seenIds) {
                        seenIds.add(sys.userId)
                        result.add(
                            AvailableAccountItem(
                                userId = sys.userId,
                                displayName = sys.displayName ?: sys.username ?: "Пользователь",
                                username = sys.username,
                                systemAccount = sys
                            )
                        )
                    }
                }
                result
            }

            if (availableAccounts.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableAccounts.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bclick {
                                    coroutineScope.launch {
                                        isStartingPairing = true
                                        if (item.localAccount != null) {
                                            authManager.switchTo(item.userId)
                                            refreshIdentities()
                                            isStartingPairing = false
                                        } else if (item.systemAccount != null) {
                                            authManager.loginWithSystemAccount(item.systemAccount)
                                                .onSuccess {
                                                    refreshIdentities()
                                                    isStartingPairing = false
                                                }
                                                .onFailure {
                                                    isStartingPairing = false
                                                    pairingError = it.message ?: "Ошибка восстановления сессии"
                                                }
                                        }
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGradientAvatar(
                                identifier = item.userId,
                                size = 48.dp
                            )

                            Gap(14.dp)

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.username.isNullOrBlank()) {
                                    Text(
                                        text = "@${item.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        if (idx < availableAccounts.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f),
                                modifier = Modifier.padding(start = 62.dp, end = 4.dp)
                            )
                        }
                    }
                }

                Gap(16.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Text(
                        text = "или другой способ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }

                Gap(16.dp)
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Gap(12.dp)

                Text(
                    text = "WHAT ID",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Gap(2.dp)

                Text(
                    text = "Единый профиль экосистемы",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                )

                Gap(20.dp)
            }

            if (pairingError != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pairingError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Gap(16.dp)
            }

            // 1. Основной вход: Telegram
            Button(
                onClick = { startTelegramAuth(isLinking = false) },
                enabled = !isStartingPairing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = WHATIcons.Telegram,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Gap(10.dp)
                Text(
                    text = "Войти через Telegram",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Gap(10.dp)

            // 2. Вход через GitHub
            FilledTonalButton(
                onClick = { startGitHubAuth(isLinking = false) },
                enabled = !isStartingPairing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = WHATIcons.Github,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                Gap(10.dp)
                Text(
                    text = "Войти через GitHub",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Gap(12.dp)

            // 3. Другие способы входа (OAuth веб / почта)
            TextButton(
                onClick = {
                    if (onAddNewAccount != null) {
                        onAddNewAccount()
                    } else {
                        val url = authManager.startAuthorizeFlow()
                        try {
                            uriHandler.openUri(url)
                        } catch (_: Exception) {}
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = "Другие способы входа (почта или логин)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            // ==========================================
            // АВТОРИЗОВАН
            // ==========================================
            Gap(8.dp)

            // Центрированный заголовок профиля с анимированным градиентным аватаром
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidGradientAvatar(
                    identifier = activeAccount?.userId ?: "default",
                    size = 92.dp
                )

                Gap(14.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = activeAccount?.displayName ?: "WHAT ID",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Gap(4.dp)

                    IconButton(
                        onClick = {
                            dialogController.open {
                                EditProfileDialogContent(
                                    activeAccount = activeAccount,
                                    authManager = authManager,
                                    onClose = dialogController::close
                                )
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Редактировать профиль",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Gap(2.dp)

                Text(
                    text = if (!activeAccount?.username.isNullOrBlank()) "@${activeAccount?.username}" else "Логин не задан",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (pairingError != null) {
                Gap(10.dp)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pairingError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Gap(14.dp)

            // Блок «Привязанные сервисы»
            val cachedProviders = activeAccount?.linkedProviders ?: emptyList()
            val allIdentities = if (identities.isNotEmpty()) identities else (activeAccount?.identities ?: emptyList())
            val tgIdentity = allIdentities.firstOrNull { it.provider == "telegram" }
            val ghIdentity = allIdentities.firstOrNull { it.provider == "github" }
            val isTgLinked = "telegram" in cachedProviders || tgIdentity != null || activeAccount?.telegramId != null
            val isGhLinked = "github" in cachedProviders || ghIdentity != null
            val totalLinkedCount = (if (isTgLinked) 1 else 0) + (if (isGhLinked) 1 else 0)

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "Привязанные сервисы",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    // 1. Telegram Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = WHATIcons.Telegram,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Gap(14.dp)

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Telegram",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val tgHandle = tgIdentity?.providerUsername ?: if (isTgLinked) "Подключен" else "Не привязан"
                            Text(
                                text = if (isTgLinked && !tgHandle.startsWith("@") && tgHandle != "Подключен" && tgHandle != "Не привязан") "@$tgHandle" else tgHandle,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (isTgLinked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (!isTgLinked) {
                            FilledTonalButton(
                                onClick = { startTelegramAuth(isLinking = true) },
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(text = "Привязать", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            TextButton(
                                onClick = { providerToUnlink = "telegram" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Отвязать",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                    )

                    // 2. GitHub Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = WHATIcons.Github,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Gap(14.dp)

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val ghHandle = ghIdentity?.providerUsername ?: if (isGhLinked) "Подключен" else "Не привязан"
                            Text(
                                text = if (isGhLinked && !ghHandle.startsWith("@") && ghHandle != "Подключен" && ghHandle != "Не привязан") "@$ghHandle" else ghHandle,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (isGhLinked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (!isGhLinked) {
                            FilledTonalButton(
                                onClick = { startGitHubAuth(isLinking = true) },
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(text = "Привязать", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            TextButton(
                                onClick = { providerToUnlink = "github" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Отвязать",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            Gap(12.dp)

            // Блок «Устройства и сессии» (клик открывает встроенный подэкран)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bclick {
                            currentScreen = SheetScreen.Devices
                            loadSessions()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Gap(14.dp)

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Устройства и сессии",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val devName = authManager.getDeviceName()
                        Text(
                            text = devName,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Список других подключенных аккаунтов (если их > 1)
            val otherAccounts = registry.accounts.filter { it.userId != activeAccount?.userId }
            if (otherAccounts.isNotEmpty()) {
                Gap(12.dp)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "Другие аккаунты",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )

                        otherAccounts.forEachIndexed { idx, acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bclick { authManager.switchTo(acc.userId) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGradientAvatar(
                                    identifier = acc.userId,
                                    size = 36.dp
                                )

                                Gap(12.dp)

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!acc.username.isNullOrBlank()) {
                                        Text(
                                            text = "@${acc.username}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Text(
                                    text = "Выбрать",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (idx < otherAccounts.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                    modifier = Modifier.padding(start = 64.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Gap(12.dp)

            // Добавить ещё один аккаунт
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bclick(block = onAddNewAccount)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Gap(12.dp)
                    Text(
                        text = "Добавить другой аккаунт",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Gap(16.dp)

            // Выйти из приложения (завершает только эту локальную сессию, сохраняя аккаунт на устройстве)
            TextButton(
                onClick = {
                    activeAccount?.let { acc ->
                        coroutineScope.launch {
                            authManager.logout(acc.userId, removeFromSystem = false)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Gap(8.dp)
                Text(
                    text = "Выйти из сессии",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Диалог подтверждения отвязки провайдера
        if (providerToUnlink != null) {
            val prov = providerToUnlink!!
            val providerName = if (prov == "telegram") "Telegram" else "GitHub"
            AlertDialog(
                onDismissRequest = {
                    if (!isUnlinking) providerToUnlink = null
                },
                title = {
                    Text(text = "Отвязать $providerName?", fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        text = "Вы больше не сможете использовать $providerName для входа в этот аккаунт WHAT ID.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            isUnlinking = true
                            coroutineScope.launch {
                                authManager.unlinkIdentity(prov)
                                    .onSuccess {
                                        refreshIdentities()
                                        providerToUnlink = null
                                        isUnlinking = false
                                    }
                                    .onFailure { err ->
                                        pairingError = err.message ?: "Не удалось отвязать $providerName"
                                        providerToUnlink = null
                                        isUnlinking = false
                                    }
                            }
                        },
                        enabled = !isUnlinking,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(text = "Отвязать")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { providerToUnlink = null },
                        enabled = !isUnlinking
                    ) {
                        Text(text = "Отмена")
                    }
                }
            )
        }

    }
}

@Composable
private fun EditProfileDialogContent(
    activeAccount: app.what.foundation.auth.model.WhatAccount?,
    authManager: WhatAuthManager,
    onClose: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var currentDisplayName by remember { mutableStateOf(activeAccount?.displayName ?: "") }
    var currentUsername by remember { mutableStateOf(activeAccount?.username ?: "") }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val cleanUser = currentUsername.trim().removePrefix("@")
    val isUsernameValid = cleanUser.isEmpty() || cleanUser.matches(Regex("^[a-zA-Z0-9_]{3,20}$"))
    val isFormValid = currentDisplayName.isNotBlank() && isUsernameValid

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar: Title & Close Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Профиль",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Закрыть",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Gap(20.dp)

        // Live preview Liquid Avatar
        LiquidGradientAvatar(
            identifier = cleanUser.ifBlank { activeAccount?.userId ?: "what" },
            size = 80.dp
        )

        Gap(20.dp)

        // Display Name input
        TextField(
            value = currentDisplayName,
            onValueChange = {
                currentDisplayName = it
                saveError = null
            },
            label = { Text("Имя") },
            placeholder = { Text("Ваше имя или псевдоним") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Gap(12.dp)

        // Username input
        TextField(
            value = currentUsername,
            onValueChange = {
                currentUsername = it.removePrefix("@")
                saveError = null
            },
            label = { Text("Логин") },
            prefix = { Text("@") },
            placeholder = { Text("username") },
            supportingText = {
                if (!isUsernameValid) {
                    Text("От 3 до 20 латинских символов, цифр или _", color = MaterialTheme.colorScheme.error)
                } else {
                    Text("Уникальный идентификатор в экосистеме WHAT", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            isError = !isUsernameValid,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (saveError != null) {
            Gap(12.dp)
            Text(
                text = saveError ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Gap(24.dp)

        // Full-width Action Button
        Button(
            onClick = {
                isSaving = true
                saveError = null
                coroutineScope.launch {
                    authManager.updateProfile(
                        displayName = currentDisplayName.trim(),
                        username = cleanUser.ifBlank { null }
                    ).onSuccess {
                        isSaving = false
                        onClose()
                    }.onFailure { err ->
                        isSaving = false
                        saveError = err.message ?: "Не удалось сохранить изменения"
                    }
                }
            },
            enabled = !isSaving && isFormValid,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = "Сохранить",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
