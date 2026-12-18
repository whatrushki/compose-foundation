package app.what.navigation.core

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.what.foundation.ui.PlatformBackHandler
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Управляемая KMP-шторка без Material3 ModalBottomSheet:
 * - жёстко прибита к низу экрана (offsetY >= 0, нельзя «оторвать от пола» вверх);
 * - внешний statusBarsPadding не меняет высоту контента при драге (нет цикла скачков);
 * - корректная координация NestedScroll со внутренним списком.
 */
@Composable
internal fun WhatBottomSheet(
    visible: Boolean,
    cancellable: Boolean,
    onDismissFinished: () -> Unit,
    registerAnimateClose: ((() -> Unit)?) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (!visible) return
    WhatBottomSheetContent(
        cancellable = cancellable,
        onDismissFinished = onDismissFinished,
        registerAnimateClose = registerAnimateClose,
        modifier = modifier,
        content = content
    )
}

@Composable
private fun WhatBottomSheetContent(
    cancellable: Boolean,
    onDismissFinished: () -> Unit,
    registerAnimateClose: ((() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val visible = true

    val scope = rememberCoroutineScope()
    var sheetHeightPx by remember { mutableFloatStateOf(1200f) }
    var isClosing by remember { mutableStateOf(false) }
    val offsetY = remember { Animatable(1200f) }
    var hasAnimatedOpen by remember { mutableStateOf(false) }

    fun dismissSmoothly() {
        if (isClosing) return
        isClosing = true
        scope.launch {
            val target = sheetHeightPx.coerceAtLeast(300f)
            offsetY.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 210)
            )
            onDismissFinished()
        }
    }

    fun settleOrDismiss(velocityY: Float = 0f) {
        if (isClosing) return
        val dismissThreshold = (sheetHeightPx * 0.28f).coerceIn(120f, 360f)
        val shouldDismiss = cancellable && (offsetY.value > dismissThreshold || velocityY > 950f)
        if (shouldDismiss) {
            dismissSmoothly()
        } else {
            scope.launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    LaunchedEffect(visible) {
        isClosing = false
        if (!hasAnimatedOpen) {
            offsetY.snapTo(sheetHeightPx.coerceAtLeast(400f))
            hasAnimatedOpen = true
        }
        offsetY.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    DisposableEffect(Unit) {
        registerAnimateClose { dismissSmoothly() }
        onDispose { registerAnimateClose(null) }
    }

    PlatformBackHandler(enabled = visible) {
        if (cancellable) dismissSmoothly()
    }

    val nestedScrollConnection = remember(cancellable) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f && offsetY.value > 0f && !isClosing) {
                    val newOffset = (offsetY.value + delta).coerceAtLeast(0f)
                    val consumedY = newOffset - offsetY.value
                    scope.launch { offsetY.snapTo(newOffset) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!cancellable || isClosing) return Offset.Zero
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    val newOffset = (offsetY.value + available.y).coerceAtLeast(0f)
                    scope.launch { offsetY.snapTo(newOffset) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offsetY.value > 0f) {
                    settleOrDismiss(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (offsetY.value > 0f) {
                    settleOrDismiss(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val progress = (1f - (offsetY.value / sheetHeightPx.coerceAtLeast(1f))).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(98f)
    ) {
        // Затемнение фона
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (cancellable) dismissSmoothly()
                }
        )

        // Внешняя зона безопасного отступа сверху — не меняет высоту шторки при драге
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = colorScheme.surfaceContainerLow,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (size.height > 0) sheetHeightPx = size.height.toFloat()
                    }
                    .offset { IntOffset(0, offsetY.value.roundToInt().coerceAtLeast(0)) }
                    .nestedScroll(nestedScrollConnection)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Ручка для перетягивания
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(cancellable) {
                                detectVerticalDragGestures(
                                    onDragEnd = { settleOrDismiss() },
                                    onDragCancel = { settleOrDismiss() },
                                    onVerticalDrag = { _, dragAmount ->
                                        if (!isClosing && (cancellable || dragAmount < 0f)) {
                                            val target = (offsetY.value + dragAmount).coerceAtLeast(0f)
                                            scope.launch { offsetY.snapTo(target) }
                                        }
                                    }
                                )
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        content = content
                    )
                }
            }
        }
    }
}
