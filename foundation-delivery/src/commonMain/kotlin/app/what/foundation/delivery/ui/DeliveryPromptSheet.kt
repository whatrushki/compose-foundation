package app.what.foundation.delivery.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.what.foundation.delivery.model.DeliveryNotification
import app.what.foundation.delivery.model.DeliveryType
import app.what.foundation.ui.Gap

/**
 * Компактная шторка-приглашение для прохождения опроса или прочтения важного анонса при запуске приложения.
 */
@Composable
fun DeliveryPromptSheet(
    notification: DeliveryNotification,
    onPrimaryAction: () -> Unit,
    onLater: () -> Unit,
    onDismissForever: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSurvey = notification.type == DeliveryType.SURVEY && notification.survey != null
    val primaryText = notification.prompt?.actionTitle?.takeIf { it.isNotBlank() }
        ?: notification.actionTitle?.takeIf { it.isNotBlank() }
        ?: if (isSurvey) "Пройти опрос" else "Открыть"
    val laterText = notification.prompt?.laterTitle?.takeIf { it.isNotBlank() } ?: "Позже"
    val dismissText = notification.prompt?.dismissTitle?.takeIf { it.isNotBlank() } ?: "Не показывать"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSurvey) Icons.Default.DateRange else Icons.Default.Notifications,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSurvey) {
                        val qCount = notification.survey?.questions?.size ?: 0
                        if (qCount > 0) "ОПРОС • $qCount вопр." else "ОПРОС"
                    } else {
                        "ВАЖНОЕ ОБНОВЛЕНИЕ"
                    },
                    style = typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary
                )
                Gap(2)
                Text(
                    text = notification.title,
                    style = typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
            }
        }

        Gap(12)

        Text(
            text = notification.message,
            style = typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )

        Gap(20)

        Button(
            onClick = onPrimaryAction,
            shape = shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(primaryText, fontWeight = FontWeight.SemiBold)
            Gap(6)
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        Gap(8)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onLater,
                shape = shapes.large,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Text(laterText)
            }

            if (notification.dismissible) {
                TextButton(
                    onClick = onDismissForever,
                    shape = shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Text(dismissText, color = colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
