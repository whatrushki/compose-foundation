package app.what.foundation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.what.foundation.services.AppLogger.Companion.Auditor
import app.what.foundation.ui.Gap
import app.what.foundation.ui.applyIf
import app.what.foundation.ui.bclick
import app.what.foundation.ui.controllers.rememberDialogController
import app.what.foundation.ui.useState
import app.what.foundation.utils.LogCat
import app.what.foundation.utils.LogScope
import app.what.foundation.utils.buildTag
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import kotlinx.datetime.Clock
import app.what.foundation.utils.saveImageToDevice
import coil3.compose.SubcomposeAsyncImageContent
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade

@Composable
fun AsyncImageWithFallback(
    url: String?,
    modifier: Modifier = Modifier,
    headers: Map<String, String> = emptyMap(),
    enableDetailView: Boolean = false
) {
    if (url.isNullOrBlank()) {
        Box(modifier = modifier.background(colorScheme.surfaceContainerHigh))
        return
    }

    val dialog = rememberDialogController()
    val context = LocalPlatformContext.current
    
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(url)
            .apply {
                if (headers.isNotEmpty()) {
                    httpHeaders(NetworkHeaders.Builder().apply {
                        headers.forEach { (k, v) -> add(k, v) }
                    }.build())
                }
            }
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    ) {
        val state by painter.state.collectAsState()
        
        when (state) {
            is AsyncImagePainter.State.Success -> {
                SubcomposeAsyncImageContent(
                    modifier = Modifier.applyIf(enableDetailView) {
                        bclick {
                            dialog.open(full = true) {
                                FullScreenImageViewer(
                                    url = url,
                                    onDismiss = { dialog.close() }
                                )
                            }
                        }
                    }
                )
            }
            
            is AsyncImagePainter.State.Loading -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxSize())
            }
            
            else -> {
                (state as? AsyncImagePainter.State.Error)?.let {
                    Auditor.err(
                        buildTag(LogScope.UI, LogCat.NET, "img"),
                        "Image loading error for url: $url",
                        it.result.throwable
                    )
                }
                
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colorScheme.surfaceContainerHigh)
                )
            }
        }
    }
}

@Composable
private fun FullScreenImageViewer(
    url: String?,
    onDismiss: () -> Unit
) {
    val context = LocalPlatformContext.current
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .bclick { onDismiss() }
    ) {
        ZoomableBox(
            modifier = Modifier
                .fillMaxSize()
                .bclick(enabled = false) { /* пустой обработчик */ }
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
            }
        }
        
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .padding(horizontal = 12.dp)
                .systemBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .bclick {
                        url?.let {
                            val id = kotlin.random.Random.nextInt(100000, 999999)
                            saveImageToDevice(
                                it,
                                "image_$id.jpg",
                                context
                            )
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Загрузить",
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                
                Gap(4)
                
                Text(
                    text = "Загрузить",
                    color = colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .bclick(block = onDismiss)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Закрыть",
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ZoomableBox(
    modifier: Modifier = Modifier,
    minScale: Float = 1f,
    maxScale: Float = 5f,
    content: @Composable ZoomableBoxScope.() -> Unit
) {
    var scale by useState(1f)
    var offsetX by useState(0f)
    var offsetY by useState(0f)
    var size by useState(IntSize.Zero)
    
    Box(
        modifier = modifier
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val oldScale = scale
                    scale = (scale * zoom).coerceIn(minScale, maxScale)
                    
                    // Центрирование зума
                    val scaleRatio = scale / oldScale
                    offsetX = offsetX * scaleRatio + pan.x
                    offsetY = offsetY * scaleRatio + pan.y

                    val extraX = ((size.width * (scale - 1f)).coerceAtLeast(0f)) / 2f
                    val extraY = ((size.height * (scale - 1f)).coerceAtLeast(0f)) / 2f

                    offsetX = offsetX.coerceIn(-extraX, extraX)
                    offsetY = offsetY.coerceIn(-extraY, extraY)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = if (scale == 1f) 2.5f else 1f
                        offsetY = 0f
                        offsetX = 0f
                    }
                )
            }
    ) {
        val scope = ZoomableBoxScopeImpl(scale, offsetX, offsetY)
        scope.content()
    }
}

interface ZoomableBoxScope {
    val scale: Float
    val offsetX: Float
    val offsetY: Float
}

private data class ZoomableBoxScopeImpl(
    override val scale: Float,
    override val offsetX: Float,
    override val offsetY: Float
) : ZoomableBoxScope
