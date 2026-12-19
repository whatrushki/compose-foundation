package app.what.foundation.delivery.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val qCount = notification.survey?.questions?.size ?: 0
    val badgeText = if (isSurvey) {
        if (qCount > 0) "Короткий опрос · $qCount вопр." else "Короткий опрос"
    } else {
        "Объявление"
    }

    val primaryText = notification.prompt?.actionTitle?.takeIf { it.isNotBlank() }
        ?: notification.actionTitle?.takeIf { it.isNotBlank() }
        ?: if (isSurvey) "Пройти опрос" else "Открыть"
    val laterText = notification.prompt?.laterTitle?.takeIf { it.isNotBlank() } ?: "Напомнить позже"
    val dismissText = notification.prompt?.dismissTitle?.takeIf { it.isNotBlank() } ?: "Не показывать"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(shapes.medium)
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSurvey) Icons.Rounded.Poll else Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary
                    )
                }
                Gap(5)
                Text(
                    text = notification.title,
                    style = typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    color = colorScheme.onSurface
                )
            }
        }

        if (notification.message.isNotBlank()) {
            Gap(14)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.medium)
                    .background(colorScheme.surfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = notification.message,
                    style = typography.bodyMedium,
                    lineHeight = 20.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        Gap(18)

        Button(
            onClick = onPrimaryAction,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = primaryText,
                style = typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Gap(8)
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        Gap(6)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onLater,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Text(
                    text = laterText,
                    style = typography.labelLarge,
                    color = colorScheme.primary
                )
            }

            if (notification.dismissible) {
                TextButton(
                    onClick = onDismissForever,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Text(
                        text = dismissText,
                        style = typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
