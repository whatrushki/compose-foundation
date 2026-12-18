package app.what.foundation.theming.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme.colorScheme
import app.what.foundation.theming.model.ThemeAccessorySlots
import app.what.foundation.theming.model.ThemeAccessorySpec
import app.what.foundation.theming.model.VectorShapeKind

/**
 * Универсальный контейнер для элементов UI (иконок, аватарок, персонажей),
 * поверх которых активная сезонная тема может размещать декоративные аксессуары
 * (например, головной убор в слоте [ThemeAccessorySlots.HEADWEAR]).
 */
@Composable
fun ThemedBoxWithAccessory(
    slot: String = ThemeAccessorySlots.HEADWEAR,
    anchorXRatio: Float = 0.5f,
    anchorYRatio: Float = 0f,
    baseSize: Dp = 8.dp,
    defaultAngleDeg: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val themeState = rememberSeasonalThemeState()
    val accessory = if (themeState.isVisible) {
        themeState.activeTheme?.accessories?.get(slot)
    } else {
        null
    }

    Box(modifier = modifier) {
        content()

        if (accessory != null && accessory.parts.isNotEmpty()) {
            ThemeAccessoryOverlayCanvas(
                accessory = accessory,
                anchorXRatio = anchorXRatio,
                anchorYRatio = anchorYRatio,
                baseSize = baseSize,
                defaultAngleDeg = defaultAngleDeg,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun ThemeAccessoryOverlayCanvas(
    accessory: ThemeAccessorySpec,
    anchorXRatio: Float,
    anchorYRatio: Float,
    baseSize: Dp,
    defaultAngleDeg: Float,
    modifier: Modifier = Modifier
) {
    val isDark = colorScheme.background.luminance() < 0.5f
    val parsedPaths = remember(accessory) {
        accessory.parts.map { part ->
            if (part.shape.kind == VectorShapeKind.SVG_PATH) parseSvgPathCached(part.shape.svgPath) else null
        }
    }
    val scratchPath = remember { Path() }

    Canvas(modifier = modifier) {
        val accW = (baseSize * accessory.widthRatio).toPx().coerceAtLeast(1f)
        val accH = (baseSize * accessory.heightRatio).toPx().coerceAtLeast(1f)
        val targetWdp = (accW / density)
        val targetHdp = (accH / density)

        val anchorX = size.width * anchorXRatio + accessory.offsetXRatio * accW
        val anchorY = size.height * anchorYRatio + accessory.offsetYRatio * accH
        val totalAngle = defaultAngleDeg + accessory.angleDeg

        withTransform({
            rotate(degrees = totalAngle, pivot = Offset(anchorX, anchorY))
            translate(left = anchorX, top = anchorY - accH)
        }) {
            accessory.parts.forEachIndexed { index, part ->
                val resolvedShape = part.shape.copy(widthDp = targetWdp, heightDp = targetHdp)
                drawVectorShape(
                    shape = resolvedShape,
                    color = part.color.resolve(isDark),
                    sizeOverridePx = null,
                    centered = false,
                    scratchPath = scratchPath,
                    parsedSvgPath = parsedPaths.getOrNull(index)
                )
                part.stroke?.let { stroke ->
                    drawPath(
                        path = scratchPath,
                        color = stroke.color.resolve(isDark),
                        style = Stroke(width = stroke.widthDp.dp.toPx())
                    )
                }
            }
        }
    }
}
