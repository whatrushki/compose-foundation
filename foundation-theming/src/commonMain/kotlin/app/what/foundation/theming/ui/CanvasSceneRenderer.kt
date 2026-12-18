package app.what.foundation.theming.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import app.what.foundation.theming.model.AnchoredActorSpec
import app.what.foundation.theming.model.CanvasSceneSpec
import app.what.foundation.theming.model.CurveAttachmentSpec
import app.what.foundation.theming.model.CurvePoint
import app.what.foundation.theming.model.CurveSpec
import app.what.foundation.theming.model.LayerAnchor
import app.what.foundation.theming.model.ParticleEmitterLayer
import app.what.foundation.theming.model.ParticleSpawnMode
import app.what.foundation.theming.model.VectorCurveLayer
import app.what.foundation.theming.model.VectorShapeKind
import app.what.foundation.theming.model.VectorShapeSpec
import app.what.foundation.theming.model.evaluateMotion
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private data class GeneratedParticle(
    val baseXRatio: Float,
    val baseYRatio: Float,
    val sizeDp: Float,
    val fallSpeed: Float,
    val swayAmplitudeDp: Float,
    val swaySpeed: Float,
    val phaseOffset: Float,
    val baseAlpha: Float,
    val spinDegPerSec: Float,
    val initialAngleDeg: Float,
    val twinkleSpeed: Float,
    val paletteIndex: Int,
    val burstAngleRad: Float
)

private fun Float.lerp(to: Float, fraction: Float): Float = this + (to - this) * fraction

private fun createParticles(spec: ParticleEmitterLayer): List<GeneratedParticle> {
    val rng = Random(spec.seed)
    val paletteSize = spec.palette.size.coerceAtLeast(1)
    return List(spec.count.coerceIn(0, 200)) {
        GeneratedParticle(
            baseXRatio = rng.nextFloat(),
            baseYRatio = rng.nextFloat(),
            sizeDp = spec.sizeDp.min.lerp(spec.sizeDp.max, rng.nextFloat()),
            fallSpeed = spec.fallSpeed.min.lerp(spec.fallSpeed.max, rng.nextFloat()),
            swayAmplitudeDp = spec.swayAmplitudeDp.min.lerp(spec.swayAmplitudeDp.max, rng.nextFloat()),
            swaySpeed = spec.swaySpeed.min.lerp(spec.swaySpeed.max, rng.nextFloat()),
            phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
            baseAlpha = spec.alpha.min.lerp(spec.alpha.max, rng.nextFloat()),
            spinDegPerSec = spec.spinDegPerSec.min.lerp(spec.spinDegPerSec.max, rng.nextFloat()),
            initialAngleDeg = rng.nextFloat() * 360f,
            twinkleSpeed = spec.twinkleSpeed.min.lerp(spec.twinkleSpeed.max, rng.nextFloat()),
            paletteIndex = rng.nextInt(paletteSize),
            burstAngleRad = rng.nextFloat() * (2f * PI.toFloat())
        )
    }
}

internal fun parseSvgPathCached(svgData: String?): Path? {
    if (svgData.isNullOrBlank()) return null
    return runCatching { PathParser().parsePathString(svgData).toPath() }.getOrNull()
}

@Composable
fun CanvasSceneRenderer(
    scene: CanvasSceneSpec,
    animated: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = colorScheme.background.luminance() < 0.5f
    var elapsedSeconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animated, scene) {
        if (!animated) {
            elapsedSeconds = 0f
            return@LaunchedEffect
        }
        var startNanos = -1L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                elapsedSeconds = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    Box(modifier = modifier) {
        for (layer in scene.layers) {
            when (layer) {
                is ParticleEmitterLayer -> {
                    if (animated || !layer.requiresAnimation) {
                        ParticleEmitterCanvas(
                            layer = layer,
                            isDarkTheme = isDark,
                            animated = animated,
                            elapsedSecondsProvider = { elapsedSeconds },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                is VectorCurveLayer -> {
                    if (animated || !layer.requiresAnimation) {
                        val layerModifier = when (layer.anchor) {
                            LayerAnchor.TOP_INSET -> Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .displayCutoutPadding()
                                .statusBarsPadding()
                                .let { m -> layer.heightDp?.let { m.height(it.dp) } ?: m }
                            LayerAnchor.TOP_FULL -> Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .let { m -> layer.heightDp?.let { m.height(it.dp) } ?: m }
                            LayerAnchor.BOTTOM_INSET -> Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .let { m -> layer.heightDp?.let { m.height(it.dp) } ?: m }
                            LayerAnchor.FULL_SCREEN -> Modifier.fillMaxSize()
                        }
                        VectorCurveCanvas(
                            layer = layer,
                            isDarkTheme = isDark,
                            animated = animated,
                            elapsedSecondsProvider = { elapsedSeconds },
                            modifier = layerModifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticleEmitterCanvas(
    layer: ParticleEmitterLayer,
    isDarkTheme: Boolean,
    animated: Boolean,
    elapsedSecondsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val particles = remember(layer) { createParticles(layer) }
    val scratchPath = remember { Path() }
    val baseSvgPath = remember(layer.shape.svgPath) { parseSvgPathCached(layer.shape.svgPath) }
    val resolvedColors = remember(layer.palette, isDarkTheme) {
        layer.palette.map { it.resolve(isDarkTheme) }
    }

    Canvas(modifier = modifier) {
        val t = if (animated) elapsedSecondsProvider() else 0f
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (p in particles) {
            val (x, y, progressFade) = when (layer.spawnMode) {
                ParticleSpawnMode.TOP -> {
                    val yProg = (p.baseYRatio + t * p.fallSpeed) % 1.06f
                    val posY = (yProg - 0.03f) * h
                    val swayPx = sin((t * p.swaySpeed + p.phaseOffset).toDouble()).toFloat() * p.swayAmplitudeDp.dp.toPx()
                    val posX = (p.baseXRatio * w + swayPx).coerceIn(0f, w)
                    val fade = computeVerticalFade(posY, h, layer.edgeFadeRatio)
                    Triple(posX, posY, fade)
                }
                ParticleSpawnMode.BOTTOM -> {
                    val yProg = (p.baseYRatio + t * p.fallSpeed) % 1.06f
                    val posY = (1.03f - yProg) * h
                    val swayPx = sin((t * p.swaySpeed + p.phaseOffset).toDouble()).toFloat() * p.swayAmplitudeDp.dp.toPx()
                    val posX = (p.baseXRatio * w + swayPx).coerceIn(0f, w)
                    val fade = computeVerticalFade(posY, h, layer.edgeFadeRatio)
                    Triple(posX, posY, fade)
                }
                ParticleSpawnMode.AMBIENT -> {
                    val swayX = sin((t * p.swaySpeed + p.phaseOffset).toDouble()).toFloat() * p.swayAmplitudeDp.dp.toPx()
                    val swayY = cos((t * p.swaySpeed * 0.8f + p.phaseOffset).toDouble()).toFloat() * p.swayAmplitudeDp.dp.toPx()
                    val posX = (p.baseXRatio * w + swayX).coerceIn(0f, w)
                    val posY = (p.baseYRatio * h + swayY).coerceIn(0f, h)
                    Triple(posX, posY, 1f)
                }
                ParticleSpawnMode.BURST_CENTER -> {
                    val cycle = (p.baseYRatio + t * p.fallSpeed) % 1f
                    val maxRadius = min(w, h) * 0.52f
                    val dist = cycle * maxRadius
                    val posX = w * 0.5f + cos(p.burstAngleRad.toDouble()).toFloat() * dist
                    val posY = h * 0.45f + sin(p.burstAngleRad.toDouble()).toFloat() * dist + (cycle * cycle * 40.dp.toPx())
                    val fade = if (cycle > 0.75f) ((1f - cycle) / 0.25f).coerceIn(0f, 1f) else 1f
                    Triple(posX, posY, fade)
                }
            }

            val twinkle = if (p.twinkleSpeed > 0.001f && animated) {
                0.45f + 0.55f * sin((t * p.twinkleSpeed + p.phaseOffset).toDouble()).toFloat()
            } else 1f

            val alpha = p.baseAlpha * progressFade * twinkle * if (isDarkTheme) 1f else 0.85f
            if (alpha <= 0.02f) continue

            val color = resolvedColors[p.paletteIndex].copy(alpha = alpha)
            val sizePx = p.sizeDp.dp.toPx()
            val angleDeg = p.initialAngleDeg + p.spinDegPerSec * t

            if (layer.shape.kind == VectorShapeKind.CIRCLE && layer.radialSoftEdge) {
                val center = Offset(x, y)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to color,
                        0.5f to color.copy(alpha = alpha * 0.55f),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = sizePx
                    ),
                    radius = sizePx,
                    center = center
                )
            } else {
                withTransform({
                    translate(left = x, top = y)
                    if (angleDeg != 0f) rotate(degrees = angleDeg, pivot = Offset.Zero)
                }) {
                    drawVectorShape(
                        shape = layer.shape,
                        color = color,
                        sizeOverridePx = sizePx,
                        centered = true,
                        scratchPath = scratchPath,
                        parsedSvgPath = baseSvgPath
                    )
                }
            }
        }
    }
}

private fun computeVerticalFade(y: Float, height: Float, edgeFadeRatio: Float): Float {
    if (edgeFadeRatio <= 0f) return 1f
    val margin = height * edgeFadeRatio.coerceIn(0.01f, 0.4f)
    return when {
        y < margin -> (y / margin).coerceIn(0f, 1f)
        y > height - margin -> ((height - y) / margin).coerceIn(0f, 1f)
        else -> 1f
    }
}

@Composable
private fun VectorCurveCanvas(
    layer: VectorCurveLayer,
    isDarkTheme: Boolean,
    animated: Boolean,
    elapsedSecondsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val curvePath = remember { Path() }
    val scratchPath = remember { Path() }
    val attachmentSvgPaths = remember(layer.attachments) {
        layer.attachments.map { parseSvgPathCached(it.shape.svgPath) }
    }
    val actorSvgPaths = remember(layer.actors) {
        layer.actors.map { parseSvgPathCached(it.shape.svgPath) }
    }

    Canvas(modifier = modifier) {
        val t = if (animated) elapsedSecondsProvider() else 0f
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Render base curves
        for (curve in layer.curves) {
            buildCurvePath(curve, curvePath, w, h)
            curve.fill?.let { fillColor ->
                drawPath(path = curvePath, color = fillColor.resolve(isDarkTheme))
            }
            curve.stroke?.let { strokeSpec ->
                drawPath(
                    path = curvePath,
                    color = strokeSpec.color.resolve(isDarkTheme),
                    style = Stroke(width = strokeSpec.widthDp.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 2. Render attachments positioned/crawling along curves
        layer.attachments.forEachIndexed { idx, att ->
            val curve = layer.curves.getOrNull(att.curveIndex) ?: return@forEachIndexed
            val u = att.crawlMotion?.let { evaluateMotion(t, it, animated) } ?: att.t
            val sample = sampleCurveSegment(curve, att.segmentIndex, u.coerceIn(0f, 1f), w, h) ?: return@forEachIndexed

            val baseAngle = if (att.autoOrient) sample.tangentDeg + att.angleDeg else att.angleDeg
            val swayDeg = att.swayMotion?.let { evaluateMotion(t, it, animated) } ?: 0f
            val scale = att.scale * (att.pulseMotion?.let { evaluateMotion(t, it, animated) } ?: 1f)
            val stemPx = (att.stemMotion?.let { evaluateMotion(t, it, animated) } ?: att.stemDp).dp.toPx()
            val twinkleAlpha = att.twinkleMotion?.let { evaluateMotion(t, it, animated) } ?: 1f
            val mainColor = att.color.resolve(isDarkTheme)

            withTransform({
                translate(left = sample.position.x, top = sample.position.y)
                rotate(degrees = baseAngle + swayDeg, pivot = Offset.Zero)
                if (scale != 1f) scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                if (stemPx > 0f) {
                    val stemWidth = att.stemStroke?.widthDp?.dp?.toPx() ?: 1.dp.toPx()
                    val stemColor = att.stemStroke?.color?.resolve(isDarkTheme)
                        ?: curve.stroke?.color?.resolve(isDarkTheme)
                        ?: mainColor.copy(alpha = 0.4f)
                    drawLine(
                        color = stemColor,
                        start = Offset.Zero,
                        end = Offset(0f, stemPx),
                        strokeWidth = stemWidth,
                        cap = StrokeCap.Round
                    )
                }

                val capW = att.socketWidthDp.dp.toPx()
                val capH = att.socketHeightDp.dp.toPx()
                val shapeTopY = stemPx + if (capH > 0f) capH * 0.85f else 0f

                if (att.glowRadiusDp > 0f) {
                    val glowR = att.glowRadiusDp.dp.toPx()
                    val glowCenterY = shapeTopY + att.shape.heightDp.dp.toPx() * 0.42f
                    val glowCenter = Offset(0f, glowCenterY)
                    val glowAlpha = (if (isDarkTheme) 0.46f else 0.30f) * twinkleAlpha
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(mainColor.copy(alpha = glowAlpha), Color.Transparent),
                            center = glowCenter,
                            radius = glowR
                        ),
                        radius = glowR,
                        center = glowCenter
                    )
                }

                if (att.socketColor != null && capW > 0f && capH > 0f) {
                    drawRoundRect(
                        color = att.socketColor.resolve(isDarkTheme),
                        topLeft = Offset(-capW * 0.5f, stemPx),
                        size = Size(capW, capH),
                        cornerRadius = CornerRadius(capW * 0.25f, capW * 0.25f)
                    )
                }

                withTransform({
                    translate(left = 0f, top = shapeTopY)
                }) {
                    drawVectorShape(
                        shape = att.shape,
                        color = mainColor.copy(alpha = (mainColor.alpha * twinkleAlpha).coerceIn(0f, 1f)),
                        sizeOverridePx = null,
                        centered = att.shape.kind != VectorShapeKind.TEARDROP_BULB,
                        scratchPath = scratchPath,
                        parsedSvgPath = attachmentSvgPaths.getOrNull(idx),
                        highlightAlpha = att.highlightAlpha * twinkleAlpha
                    )
                }
            }
        }

        // 3. Render anchored/dangling actors (e.g. spiders on silk threads, swinging ornaments)
        layer.actors.forEachIndexed { idx, actor ->
            val anchorX = actor.anchorXRatio * w + actor.anchorXDp.dp.toPx()
            val anchorY = actor.anchorYRatio * h + actor.anchorYDp.dp.toPx()
            val dropPx = (actor.dropMotion?.let { evaluateMotion(t, it, animated) } ?: actor.dropDp).dp.toPx()
            val bobXPx = (actor.bobXMotion?.let { evaluateMotion(t, it, animated) } ?: actor.bobXDp).dp.toPx()
            val swayDeg = actor.swayMotion?.let { evaluateMotion(t, it, animated) } ?: 0f
            val scale = actor.scale * (actor.pulseMotion?.let { evaluateMotion(t, it, animated) } ?: 1f)
            val twinkleAlpha = actor.twinkleMotion?.let { evaluateMotion(t, it, animated) } ?: 1f
            val actorColor = actor.color.resolve(isDarkTheme)

            val swayRad = ((actor.angleDeg + swayDeg) * PI / 180.0).toFloat()
            val endX = anchorX + bobXPx + sin(swayRad.toDouble()).toFloat() * dropPx
            val endY = anchorY + cos(swayRad.toDouble()).toFloat() * dropPx

            actor.tetherStroke?.let { tether ->
                drawLine(
                    color = tether.color.resolve(isDarkTheme),
                    start = Offset(anchorX, anchorY),
                    end = Offset(endX, endY),
                    strokeWidth = tether.widthDp.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            withTransform({
                translate(left = endX, top = endY)
                rotate(degrees = actor.angleDeg + swayDeg, pivot = Offset.Zero)
                if (scale != 1f) scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                if (actor.glowRadiusDp > 0f) {
                    val glowR = actor.glowRadiusDp.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(actorColor.copy(alpha = 0.40f * twinkleAlpha), Color.Transparent),
                            center = Offset.Zero,
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset.Zero
                    )
                }
                drawVectorShape(
                    shape = actor.shape,
                    color = actorColor.copy(alpha = (actorColor.alpha * twinkleAlpha).coerceIn(0f, 1f)),
                    sizeOverridePx = null,
                    centered = true,
                    scratchPath = scratchPath,
                    parsedSvgPath = actorSvgPaths.getOrNull(idx)
                )
            }
        }
    }
}

private fun DrawScope.resolvePoint(point: CurvePoint, width: Float, height: Float): Offset =
    Offset(point.xRatio * width + point.xDp.dp.toPx(), point.yRatio * height + point.yDp.dp.toPx())

private fun DrawScope.buildCurvePath(curve: CurveSpec, outPath: Path, width: Float, height: Float) {
    outPath.reset()
    val pts = curve.points
    if (pts.isEmpty()) return

    val first = resolvePoint(pts.first(), width, height)
    outPath.moveTo(first.x, first.y)

    for (i in 1 until pts.size) {
        val p = pts[i]
        val end = resolvePoint(p, width, height)
        val hasC1 = p.cx1Ratio != null || p.cx1Dp != null || p.cy1Ratio != null || p.cy1Dp != null
        val hasC2 = p.cx2Ratio != null || p.cx2Dp != null || p.cy2Ratio != null || p.cy2Dp != null
        if (hasC1 && hasC2) {
            val c1 = Offset((p.cx1Ratio ?: 0f) * width + (p.cx1Dp ?: 0f).dp.toPx(), (p.cy1Ratio ?: 0f) * height + (p.cy1Dp ?: 0f).dp.toPx())
            val c2 = Offset((p.cx2Ratio ?: 0f) * width + (p.cx2Dp ?: 0f).dp.toPx(), (p.cy2Ratio ?: 0f) * height + (p.cy2Dp ?: 0f).dp.toPx())
            outPath.cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
        } else if (hasC1) {
            val c1 = Offset((p.cx1Ratio ?: 0f) * width + (p.cx1Dp ?: 0f).dp.toPx(), (p.cy1Ratio ?: 0f) * height + (p.cy1Dp ?: 0f).dp.toPx())
            outPath.quadraticTo(c1.x, c1.y, end.x, end.y)
        } else {
            outPath.lineTo(end.x, end.y)
        }
    }

    if (curve.closed) outPath.close()
}

private data class CurveSample(val position: Offset, val tangentDeg: Float)

private fun DrawScope.sampleCurveSegment(
    curve: CurveSpec,
    segmentIndex: Int,
    u: Float,
    width: Float,
    height: Float
): CurveSample? {
    val pts = curve.points
    if (pts.size < 2) return null
    val idx = segmentIndex.coerceIn(0, pts.size - 2)
    val p0 = resolvePoint(pts[idx], width, height)
    val pEndSpec = pts[idx + 1]
    val p2 = resolvePoint(pEndSpec, width, height)

    val hasC1 = pEndSpec.cx1Ratio != null || pEndSpec.cx1Dp != null || pEndSpec.cy1Ratio != null || pEndSpec.cy1Dp != null
    val hasC2 = pEndSpec.cx2Ratio != null || pEndSpec.cx2Dp != null || pEndSpec.cy2Ratio != null || pEndSpec.cy2Dp != null
    val inv = 1f - u

    return if (hasC1 && hasC2) {
        val c1 = Offset((pEndSpec.cx1Ratio ?: 0f) * width + (pEndSpec.cx1Dp ?: 0f).dp.toPx(), (pEndSpec.cy1Ratio ?: 0f) * height + (pEndSpec.cy1Dp ?: 0f).dp.toPx())
        val c2 = Offset((pEndSpec.cx2Ratio ?: 0f) * width + (pEndSpec.cx2Dp ?: 0f).dp.toPx(), (pEndSpec.cy2Ratio ?: 0f) * height + (pEndSpec.cy2Dp ?: 0f).dp.toPx())
        val pos = Offset(
            inv * inv * inv * p0.x + 3f * inv * inv * u * c1.x + 3f * inv * u * u * c2.x + u * u * u * p2.x,
            inv * inv * inv * p0.y + 3f * inv * inv * u * c1.y + 3f * inv * u * u * c2.y + u * u * u * p2.y
        )
        val dx = 3f * inv * inv * (c1.x - p0.x) + 6f * inv * u * (c2.x - c1.x) + 3f * u * u * (p2.x - c2.x)
        val dy = 3f * inv * inv * (c1.y - p0.y) + 6f * inv * u * (c2.y - c1.y) + 3f * u * u * (p2.y - c2.y)
        CurveSample(pos, (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat())
    } else if (hasC1) {
        val c1 = Offset((pEndSpec.cx1Ratio ?: 0f) * width + (pEndSpec.cx1Dp ?: 0f).dp.toPx(), (pEndSpec.cy1Ratio ?: 0f) * height + (pEndSpec.cy1Dp ?: 0f).dp.toPx())
        val pos = Offset(
            inv * inv * p0.x + 2f * inv * u * c1.x + u * u * p2.x,
            inv * inv * p0.y + 2f * inv * u * c1.y + u * u * p2.y
        )
        val dx = 2f * inv * (c1.x - p0.x) + 2f * u * (p2.x - c1.x)
        val dy = 2f * inv * (c1.y - p0.y) + 2f * u * (p2.y - c1.y)
        CurveSample(pos, (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat())
    } else {
        val pos = Offset(p0.x + (p2.x - p0.x) * u, p0.y + (p2.y - p0.y) * u)
        val tangent = (atan2((p2.y - p0.y).toDouble(), (p2.x - p0.x).toDouble()) * 180.0 / PI).toFloat()
        CurveSample(pos, tangent)
    }
}

internal fun DrawScope.drawVectorShape(
    shape: VectorShapeSpec,
    color: Color,
    sizeOverridePx: Float?,
    centered: Boolean,
    scratchPath: Path,
    parsedSvgPath: Path?,
    highlightAlpha: Float = 0f
) {
    val wPx = sizeOverridePx ?: shape.widthDp.dp.toPx()
    val hPx = sizeOverridePx ?: shape.heightDp.dp.toPx()

    when (shape.kind) {
        VectorShapeKind.CIRCLE -> {
            val r = wPx * 0.5f
            drawCircle(color = color, radius = r, center = if (centered) Offset.Zero else Offset(0f, r))
        }
        VectorShapeKind.OVAL -> {
            drawOval(
                color = color,
                topLeft = if (centered) Offset(-wPx * 0.5f, -hPx * 0.5f) else Offset(-wPx * 0.5f, 0f),
                size = Size(wPx, hPx)
            )
        }
        VectorShapeKind.RECT -> {
            val cr = shape.cornerRadiusDp.dp.toPx()
            drawRoundRect(
                color = color,
                topLeft = if (centered) Offset(-wPx * 0.5f, -hPx * 0.5f) else Offset(-wPx * 0.5f, 0f),
                size = Size(wPx, hPx),
                cornerRadius = CornerRadius(cr, cr)
            )
        }
        VectorShapeKind.TEARDROP_BULB -> {
            scratchPath.reset()
            scratchPath.moveTo(-wPx * 0.28f, 0f)
            scratchPath.cubicTo(-wPx * 0.62f, hPx * 0.32f, -wPx * 0.44f, hPx * 0.78f, 0f, hPx)
            scratchPath.cubicTo(wPx * 0.44f, hPx * 0.78f, wPx * 0.62f, hPx * 0.32f, wPx * 0.28f, 0f)
            scratchPath.close()
            drawPath(path = scratchPath, color = color)
            if (highlightAlpha > 0f) {
                drawOval(
                    color = Color.White.copy(alpha = highlightAlpha.coerceIn(0f, 1f)),
                    topLeft = Offset(-wPx * 0.16f, hPx * 0.24f),
                    size = Size(wPx * 0.32f, hPx * 0.42f)
                )
            }
        }
        VectorShapeKind.STAR -> {
            val points = shape.starPoints.coerceIn(3, 12)
            val outerR = wPx * 0.5f
            val innerR = outerR * shape.starInnerRatio.coerceIn(0.15f, 0.9f)
            val offsetY = if (centered) 0f else outerR
            scratchPath.reset()
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = -PI / 2.0 + i * (PI / points)
                val px = (cos(angle) * r).toFloat()
                val py = offsetY + (sin(angle) * r).toFloat()
                if (i == 0) scratchPath.moveTo(px, py) else scratchPath.lineTo(px, py)
            }
            scratchPath.close()
            drawPath(path = scratchPath, color = color)
        }
        VectorShapeKind.SVG_PATH -> {
            val basePath = parsedSvgPath ?: return
            val vbW = shape.svgViewBoxWidth.coerceAtLeast(1f)
            val vbH = shape.svgViewBoxHeight.coerceAtLeast(1f)
            val sx = wPx / vbW
            val sy = hPx / vbH
            scratchPath.reset()
            scratchPath.addPath(basePath)
            val matrix = Matrix().apply {
                if (centered) {
                    translate(-wPx * 0.5f, -hPx * 0.5f)
                } else {
                    translate(-wPx * 0.5f, 0f)
                }
                scale(sx, sy)
            }
            scratchPath.transform(matrix)
            drawPath(path = scratchPath, color = color)
        }
    }
}
