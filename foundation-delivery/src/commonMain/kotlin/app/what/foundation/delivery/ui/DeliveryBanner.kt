package app.what.foundation.delivery.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.what.foundation.delivery.model.DeliveryNotification
import app.what.foundation.delivery.model.DeliveryType
import app.what.foundation.ui.bclick

@Composable
fun DeliveryBanner(
    notification: DeliveryNotification,
    onActionClick: (String?) -> Unit,
    modifier: Modifier = Modifier,
    isRead: Boolean = true
) {
    val isSurvey = notification.type == DeliveryType.SURVEY
    val hasLink = !notification.actionUrl.isNullOrBlank()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.large)
            .background(colorScheme.surfaceContainer)
            .bclick {
                onActionClick(notification.actionUrl)
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Верхняя строка: иконка + категория в один ряд + индикатор перехода
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isSurvey) Icons.Default.DateRange else Icons.Default.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSurvey) colorScheme.primary else colorScheme.secondary
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = if (isSurvey) "ОПРОС" else "НОВОСТЬ",
                    color = if (isSurvey) colorScheme.primary else colorScheme.secondary,
                    style = typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )

                if (isSurvey && notification.survey != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "•",
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${notification.survey.questions.size} вопр.",
                        color = colorScheme.onSurfaceVariant,
                        style = typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }

                if (!isRead) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Понятный индикатор перехода
                if (isSurvey) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Пройти",
                            style = typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else if (hasLink) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = notification.actionTitle ?: "Подробнее",
                            style = typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Заголовок от самого края
            Text(
                text = notification.title,
                style = typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Описание от самого края
            Text(
                text = notification.message,
                style = typography.bodySmall,
                color = colorScheme.secondary,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
