package app.what.foundation.delivery.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.what.foundation.delivery.client.DeliveryClient
import app.what.foundation.delivery.model.*
import app.what.foundation.ui.Gap
import app.what.foundation.ui.bclick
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        SurveyContent(
            survey = survey,
            deliveryClient = deliveryClient,
            userId = userId,
            appId = appId,
            appVersion = appVersion,
            institution = institution,
            onDismiss = onDismiss,
            onSubmitSuccess = onSubmitSuccess,
            modifier = modifier
        )
    }
}

@Composable
fun SurveyContent(
    survey: DeliverySurvey,
    deliveryClient: DeliveryClient,
    userId: String,
    appId: String = "app.what.schedule",
    appVersion: String = "",
    institution: String = "",
    onDismiss: () -> Unit,
    onSubmitSuccess: () -> Unit = onDismiss,
    inBottomSheet: Boolean = false,
    onSubmitted: (() -> Unit)? = null,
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

    // Валидация текущего шага
    val currentQ = survey.questions[pagerState.currentPage]
    val canProceed: Boolean = if (currentQ.required) {
        when (currentQ.type) {
            SurveyQuestionType.RATING -> answers[currentQ.id] != null
            SurveyQuestionType.SINGLE_CHOICE -> answers[currentQ.id] != null
            SurveyQuestionType.MULTI_CHOICE -> {
                val list = answers[currentQ.id] as? List<*>
                list != null && list.isNotEmpty()
            }
            SurveyQuestionType.TEXT -> {
                val str = answers[currentQ.id] as? String
                str != null && str.isNotBlank()
            }
        }
    } else {
        true
    }

    val containerModifier = if (inBottomSheet) {
        modifier
            .fillMaxWidth()
            .heightIn(min = 380.dp, max = 560.dp)
    } else {
        modifier.fillMaxSize()
    }

    Surface(
        modifier = containerModifier,
        color = if (inBottomSheet) Color.Transparent else MaterialTheme.colorScheme.surface
    ) {
        if (isSuccess) {
            SurveySuccessView(
                inBottomSheet = inBottomSheet,
                onFinish = onSubmitSuccess
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Верхняя панель (Header)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (inBottomSheet) it else it.statusBarsPadding() }
                        .padding(
                            horizontal = 16.dp,
                            vertical = if (inBottomSheet) 4.dp else 10.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            } else {
                                onDismiss()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (inBottomSheet && pagerState.currentPage == 0) {
                                Icons.Default.Close
                            } else {
                                Icons.AutoMirrored.Filled.ArrowBack
                            },
                            contentDescription = if (inBottomSheet && pagerState.currentPage == 0) "Закрыть" else "Назад",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Gap(4)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Опрос",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${survey.questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Ошибка отправки, если возникла
                if (errorMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }

                // 2. Слайдер вопросов. Скролл разблокирован, если вопрос не обязательный или ответ уже дан!
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    userScrollEnabled = !currentQ.required || canProceed
                ) { page ->
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val scale = 1f - (0.06f * pageOffset.absoluteValue).coerceIn(0f, 0.12f)
                    val alpha = 1f - (0.4f * pageOffset.absoluteValue).coerceIn(0f, 0.4f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            }
                    ) {
                        val question = survey.questions[page]
                        QuestionPageView(
                            question = question,
                            page = page,
                            currentAnswer = answers[question.id],
                            onAnswerChange = { newAns ->
                                answers[question.id] = newAns
                                errorMessage = null
                            }
                        )
                    }
                }

                // 3. Навигация в стиле OnboardingNavigation (пилюли слева, круглая кнопка справа)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 24.dp,
                            vertical = if (inBottomSheet) 14.dp else 20.dp
                        )
                        .let { if (inBottomSheet) it else it.navigationBarsPadding() },
                    contentAlignment = Alignment.Center
                ) {
                    // Индикаторы страниц
                    Row(
                        Modifier.align(Alignment.CenterStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(survey.questions.size) { iteration ->
                            val color = if (pagerState.currentPage == iteration)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

                            val width by animateDpAsState(
                                if (pagerState.currentPage == iteration) 28.dp else 8.dp
                            )

                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }

                    // Кнопка действия справа
                    val isLastPage = pagerState.currentPage == survey.questions.size - 1
                    Box(Modifier.align(Alignment.CenterEnd)) {
                        AnimatedContent(targetState = isLastPage, label = "SurveyNavButton") { last ->
                            if (last) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSubmitting = true
                                            errorMessage = null
                                            try {
                                                val submissions = survey.questions.map { q ->
                                                    val rawVal = answers[q.id]
                                                    val valStr = when {
                                                        rawVal == null -> ""
                                                        rawVal is List<*> -> rawVal.filterNotNull().joinToString(",")
                                                        else -> rawVal.toString()
                                                    }
                                                    SurveyAnswerSubmission(
                                                        questionId = q.id,
                                                        value = valStr
                                                    )
                                                }

                                                val submission = SurveySubmission(
                                                    surveyId = survey.surveyId,
                                                    userId = userId,
                                                    appId = appId,
                                                    appVersion = appVersion,
                                                    institution = institution,
                                                    answers = submissions
                                                )

                                                val result = deliveryClient.submitSurvey(survey.submitUrl.orEmpty(), submission)
                                                if (result.isSuccess) {
                                                    onSubmitted?.invoke()
                                                    isSuccess = true
                                                } else {
                                                    errorMessage = "Не удалось отправить опрос. Попробуйте позже."
                                                }
                                            } catch (e: Exception) {
                                                errorMessage = "Ошибка: ${e.message}"
                                            } finally {
                                                isSubmitting = false
                                            }
                                        }
                                    },
                                    enabled = canProceed && !isSubmitting,
                                    modifier = Modifier.height(52.dp),
                                    shape = CircleShape
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Отправить", fontWeight = FontWeight.Bold)
                                        Gap(8)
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
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                        }
                                    },
                                    enabled = canProceed,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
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
private fun QuestionPageView(
    question: SurveyQuestion,
    page: Int,
    currentAnswer: Any?,
    onAnswerChange: (Any) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Вопрос ${page + 1}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Gap(6)

        Text(
            text = question.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (question.required) {
            Gap(4)
            Text(
                text = "Обязательно для ответа",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }

        Gap(24)

        when (question.type) {
            SurveyQuestionType.RATING -> {
                RatingCardsSection(
                    selectedRating = currentAnswer as? Int,
                    onSelect = onAnswerChange
                )
            }
            SurveyQuestionType.SINGLE_CHOICE -> {
                SingleChoiceTilesSection(
                    options = question.options,
                    selectedOption = currentAnswer as? String,
                    onSelect = onAnswerChange
                )
            }
            SurveyQuestionType.MULTI_CHOICE -> {
                @Suppress("UNCHECKED_CAST")
                val selectedList = (currentAnswer as? List<String>) ?: emptyList()
                MultiChoiceTilesSection(
                    options = question.options,
                    selectedOptions = selectedList,
                    onToggle = { opt ->
                        val updated = if (selectedList.contains(opt)) {
                            selectedList - opt
                        } else {
                            selectedList + opt
                        }
                        onAnswerChange(updated)
                    }
                )
            }
            SurveyQuestionType.TEXT -> {
                TextSection(
                    text = (currentAnswer as? String).orEmpty(),
                    onTextChange = onAnswerChange
                )
            }
        }
    }
}

/**
 * Варианты одиночного выбора: аккуратные карточки с radio button слева,
 * без правых галочек, без пожирнения шрифта, с clip перед bclick
 */
@Composable
private fun SingleChoiceTilesSection(
    options: List<String>,
    selectedOption: String?,
    onSelect: (String) -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { option ->
            val isSelected = selectedOption == option
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        shape = shape
                    )
                    .bclick { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary)
                            )
                        }
                    }

                    Gap(14)

                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Варианты множественного выбора: карточки с checkbox слева,
 * без правых галочек, без пожирнения шрифта, с clip перед bclick
 */
@Composable
private fun MultiChoiceTilesSection(
    options: List<String>,
    selectedOptions: List<String>,
    onToggle: (String) -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { option ->
            val isSelected = selectedOptions.contains(option)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        shape = shape
                    )
                    .bclick { onToggle(option) }
                    .padding(horizontal = 16.dp, vertical = 15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(
                                width = 2.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Gap(14)

                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Рейтинг 1-5 с фирменными каомодзи, clip перед bclick для аккуратного hover
 */
@Composable
private fun RatingCardsSection(
    selectedRating: Int?,
    onSelect: (Int) -> Unit
) {
    val moods = listOf(
        1 to "(｡•́︿•̀｡)",
        2 to "(•́_•̀)",
        3 to "(・_・)",
        4 to "(˶ᵔ ᵕ ᵔ˶)",
        5 to "(˶ˆᗜˆ˵)"
    )
    val cardShape = RoundedCornerShape(18.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            moods.forEach { (r, kaomoji) ->
                val isSelected = selectedRating == r
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp)
                        .clip(cardShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            shape = cardShape
                        )
                        .bclick { onSelect(r) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = r.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Gap(2)
                        Text(
                            text = kaomoji,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Gap(12)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "1 — Совсем плохо",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "5 — Отлично!",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Текстовый вопрос
 */
@Composable
private fun TextSection(
    text: String,
    onTextChange: (String) -> Unit
) {
    TextField(
        value = text,
        onValueChange = onTextChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp),
        placeholder = {
            Text(
                text = "Напишите ваши впечатления или предложения...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        },
        shape = RoundedCornerShape(20.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

/**
 * Экран успешного завершения опроса с фирменным каомодзи WHAT
 */
@Composable
private fun SurveySuccessView(
    inBottomSheet: Boolean = false,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .let { if (inBottomSheet) it.fillMaxWidth() else it.fillMaxSize().statusBarsPadding().navigationBarsPadding() }
            .padding(if (inBottomSheet) 24.dp else 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "(˶ˆᗜˆ˵) ✨",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Gap(20)

        Text(
            text = "Спасибо за отзыв!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Gap(8)

        Text(
            text = "Твой фидбек делает WHAT ещё лучше и удобнее.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Gap(36)

        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape
        ) {
            Text("Отлично", fontWeight = FontWeight.Bold)
        }
    }
}
