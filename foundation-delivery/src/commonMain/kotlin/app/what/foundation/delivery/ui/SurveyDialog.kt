package app.what.foundation.delivery.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.what.foundation.delivery.client.DeliveryClient
import app.what.foundation.delivery.model.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun SurveyDialog(
    survey: DeliverySurvey,
    deliveryClient: DeliveryClient,
    userId: String,
    appId: String = "app.what.schedule",
    appVersion: String = "",
    institution: String = "",
    onDismiss: () -> Unit,
    onSubmitSuccess: () -> Unit = onDismiss,
    modifier: Modifier = Modifier
) {
    if (survey.questions.isEmpty()) {
        onDismiss()
        return
    }

    val answers = remember { mutableStateMapOf<String, Any>() }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { survey.questions.size })
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header: Title and Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSuccess) "Спасибо за участие!" else "Опрос пользователей",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!isSuccess) {
                            Text(
                                text = "Вопрос ${pagerState.currentPage + 1} из ${survey.questions.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isSuccess) {
                    // Success View
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Ответ успешно отправлен",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ваш фидбек поможет сделать приложение удобнее для всех студентов и преподавателей.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                onSubmitSuccess()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Отлично", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                } else {
                    // Pager with Questions
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 280.dp, max = 460.dp),
                        userScrollEnabled = !isSubmitting
                    ) { page ->
                        val question = survey.questions[page]
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val scale = 1f - (0.08f * pageOffset.absoluteValue).coerceIn(0f, 0.15f)
                        val alpha = 1f - (0.4f * pageOffset.absoluteValue).coerceIn(0f, 0.5f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                        ) {
                            QuestionPageContent(
                                question = question,
                                currentAnswer = answers[question.id],
                                onAnswerChanged = { newAns ->
                                    if (newAns == null) {
                                        answers.remove(question.id)
                                    } else {
                                        answers[question.id] = newAns
                                    }
                                }
                            )
                        }
                    }

                    errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Bottom Navigation Bar
                    val currentQuestion = survey.questions[pagerState.currentPage]
                    val isCurrentAnswered = remember(currentQuestion, answers[currentQuestion.id]) {
                        if (!currentQuestion.required) true
                        else {
                            val ans = answers[currentQuestion.id]
                            when (ans) {
                                null -> false
                                is String -> ans.isNotBlank()
                                is List<*> -> ans.isNotEmpty()
                                is Number -> true
                                else -> true
                            }
                        }
                    }
                    val isLastPage = pagerState.currentPage == survey.questions.size - 1

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Back Button
                        if (pagerState.currentPage > 0) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                enabled = !isSubmitting,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Назад",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(48.dp))
                        }

                        // Dot/Pill Indicators (Onboarding style)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(survey.questions.size) { index ->
                                val isCurrent = pagerState.currentPage == index
                                val isAnswered = answers[survey.questions[index].id] != null
                                val width by animateDpAsState(if (isCurrent) 22.dp else 7.dp)
                                val color by animateColorAsState(
                                    if (isCurrent) MaterialTheme.colorScheme.primary
                                    else if (isAnswered) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )

                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(width)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }

                        // Next or Submit Button
                        AnimatedContent(targetState = isLastPage, label = "SurveyActionBtn") { last ->
                            if (last) {
                                Button(
                                    onClick = {
                                        if (isCurrentAnswered && !isSubmitting) {
                                            isSubmitting = true
                                            errorMessage = null
                                            scope.launch {
                                                val answerSubmissions = survey.questions.mapNotNull { q ->
                                                    val rawVal = answers[q.id] ?: return@mapNotNull null
                                                    val strVal = when (rawVal) {
                                                        is List<*> -> rawVal.filterNotNull().joinToString(", ")
                                                        else -> rawVal.toString()
                                                    }
                                                    SurveyAnswerSubmission(
                                                        questionId = q.id,
                                                        value = strVal
                                                    )
                                                }

                                                val submission = SurveySubmission(
                                                    surveyId = survey.surveyId,
                                                    userId = userId,
                                                    appId = appId,
                                                    appVersion = appVersion,
                                                    institution = institution,
                                                    answers = answerSubmissions
                                                )

                                                val submitUrl = survey.submitUrl
                                                    ?: "https://what-assistant.whatrushki-tech.workers.dev/api/surveys/submit"

                                                val res = deliveryClient.submitSurvey(submitUrl, submission)
                                                isSubmitting = false
                                                res.fold(
                                                    onSuccess = { isSuccess = true },
                                                    onFailure = { err ->
                                                        errorMessage = err.message ?: "Ошибка отправки ответов"
                                                    }
                                                )
                                            }
                                        }
                                    },
                                    enabled = isCurrentAnswered && !isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Text("Отправить", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                FilledIconButton(
                                    onClick = {
                                        if (isCurrentAnswered) {
                                            scope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                            }
                                        }
                                    },
                                    enabled = isCurrentAnswered && !isSubmitting,
                                    modifier = Modifier.size(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Далее"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionPageContent(
    question: SurveyQuestion,
    currentAnswer: Any?,
    onAnswerChanged: (Any?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        // Question Title
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = question.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (question.required) {
                Text(
                    text = " *",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        when (question.type) {
            SurveyQuestionType.RATING -> {
                RatingQuestionView(
                    selectedRating = (currentAnswer as? Number)?.toInt() ?: (currentAnswer as? String)?.toIntOrNull(),
                    onRatingSelected = { onAnswerChanged(it) }
                )
            }
            SurveyQuestionType.SINGLE_CHOICE -> {
                SingleChoiceQuestionView(
                    options = question.options,
                    selectedOption = currentAnswer as? String,
                    onOptionSelected = { onAnswerChanged(it) }
                )
            }
            SurveyQuestionType.MULTI_CHOICE -> {
                @Suppress("UNCHECKED_CAST")
                val selectedList = (currentAnswer as? List<String>) ?: emptyList()
                MultiChoiceQuestionView(
                    options = question.options,
                    selectedOptions = selectedList,
                    onOptionsChanged = { onAnswerChanged(it) }
                )
            }
            SurveyQuestionType.TEXT -> {
                TextQuestionView(
                    text = currentAnswer as? String ?: "",
                    onTextChanged = { onAnswerChanged(it.takeIf { s -> s.isNotBlank() } ?: "") }
                )
            }
        }
    }
}

@Composable
private fun RatingQuestionView(
    selectedRating: Int?,
    onRatingSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (rating in 1..5) {
                val isSelected = selectedRating == rating
                val bgColor by animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
                val contentColor by animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    onClick = { onRatingSelected(rating) },
                    shape = RoundedCornerShape(16.dp),
                    color = bgColor,
                    border = BorderStroke(
                        1.5.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = rating.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "1 — Плохо",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "5 — Отлично",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SingleChoiceQuestionView(
    options: List<String>,
    selectedOption: String?,
    onOptionSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { option ->
            val isSelected = selectedOption == option
            Surface(
                onClick = { onOptionSelected(option) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.5.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiChoiceQuestionView(
    options: List<String>,
    selectedOptions: List<String>,
    onOptionsChanged: (List<String>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { option ->
            val isSelected = selectedOptions.contains(option)
            Surface(
                onClick = {
                    val updated = if (isSelected) selectedOptions - option else selectedOptions + option
                    onOptionsChanged(updated)
                },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.5.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun TextQuestionView(
    text: String,
    onTextChanged: (String) -> Unit
) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChanged,
        placeholder = {
            Text(
                text = "Напишите ваши впечатления или предложения...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        },
        minLines = 4,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}
