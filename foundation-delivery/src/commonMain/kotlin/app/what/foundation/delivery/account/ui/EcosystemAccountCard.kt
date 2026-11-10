package app.what.foundation.delivery.account.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.what.foundation.delivery.account.client.AccountBridgeClient
import app.what.foundation.delivery.account.model.TelegramBindingState
import app.what.foundation.ui.Gap
import app.what.foundation.ui.icons.WHATIcons
import app.what.foundation.ui.icons.filled.Telegram
import kotlinx.coroutines.launch

@Composable
fun EcosystemAccountCard(
    modifier: Modifier = Modifier,
    client: AccountBridgeClient,
    appUserId: String,
    appId: String = "schedule",
    onOpenUrl: ((String) -> Unit)? = null,
    onStatusChanged: ((TelegramBindingState) -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val openLinkAction = onOpenUrl ?: { url -> uriHandler.openUri(url) }

    var state by remember { mutableStateOf(TelegramBindingState(isLoading = true)) }
    var isOperating by remember { mutableStateOf(false) }
    var showUnlinkConfirm by remember { mutableStateOf(false) }

    val refreshStatus: () -> Unit = {
        if (appUserId.isNotBlank()) {
            coroutineScope.launch {
                state = state.copy(isLoading = true, errorMessage = null)
                client.getBindingStatus(appUserId)
                    .onSuccess {
                        state = it
                        onStatusChanged?.invoke(it)
                    }
                    .onFailure { err ->
                        state = state.copy(isLoading = false, errorMessage = err.message)
                    }
            }
        }
    }

    LaunchedEffect(appUserId) {
        refreshStatus()
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Icon + Titles + Refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF229ED9).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = WHATIcons.Telegram,
                        contentDescription = "Telegram",
                        tint = Color(0xFF229ED9),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Gap(12.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Telegram-аккаунт",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Экосистема WHAT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = refreshStatus,
                    enabled = !state.isLoading && !isOperating
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Обновить",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Gap(12.dp)

            // Status Badge and Description
            if (state.isLinked) {
                val displayName = state.username?.let { "@$it" }
                    ?: state.firstName
                    ?: "Привязан"

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF4CAF50).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(16.dp)
                        )
                        Gap(8.dp)
                        Text(
                            text = "Привязан: $displayName",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                Gap(8.dp)

                Text(
                    text = "Ответы разработчиков на тикеты и уведомления о статусах ваших обращений приходят прямо в личный чат Telegram.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                Gap(12.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { showUnlinkConfirm = true },
                        enabled = !isOperating,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Gap(6.dp)
                        Text(text = "Отвязать", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Text(
                    text = "Привяжите ваш Telegram-аккаунт к WHAT Schedule, чтобы моментально получать ответы команды на ваши баг-репорты и предложения прямо в мессенджере.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                Gap(14.dp)

                Button(
                    onClick = {
                        coroutineScope.launch {
                            isOperating = true
                            client.generateDeepLink(appUserId, appId)
                                .onSuccess { deepLink ->
                                    isOperating = false
                                    openLinkAction(deepLink)
                                }
                                .onFailure {
                                    isOperating = false
                                    state = state.copy(errorMessage = it.message)
                                }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isOperating && appUserId.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF229ED9),
                        contentColor = Color.White
                    )
                ) {
                    if (isOperating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = WHATIcons.Telegram,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Gap(8.dp)
                        Text(
                            text = "Привязать Telegram",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Error message if any
            AnimatedVisibility(
                visible = !state.errorMessage.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column {
                    Gap(8.dp)
                    Text(
                        text = state.errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    // Unlink Confirmation Dialog
    if (showUnlinkConfirm) {
        AlertDialog(
            onDismissRequest = { showUnlinkConfirm = false },
            title = {
                Text(text = "Отвязать Telegram-аккаунт?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(text = "Вы больше не будете получать сообщения от разработчиков и уведомления об исправлении багов в Telegram. Вы сможете снова привязать аккаунт в любое время.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnlinkConfirm = false
                        coroutineScope.launch {
                            isOperating = true
                            client.unlink(appUserId)
                                .onSuccess {
                                    isOperating = false
                                    refreshStatus()
                                }
                                .onFailure {
                                    isOperating = false
                                    state = state.copy(errorMessage = it.message)
                                }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(text = "Отвязать", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlinkConfirm = false }) {
                    Text(text = "Отмена")
                }
            }
        )
    }
}
