package app.what.foundation.theming.presets

import app.what.foundation.theming.model.AccessoryPartSpec
import app.what.foundation.theming.model.AnchoredActorSpec
import app.what.foundation.theming.model.CanvasSceneSpec
import app.what.foundation.theming.model.CurveAttachmentSpec
import app.what.foundation.theming.model.CurvePoint
import app.what.foundation.theming.model.CurveSpec
import app.what.foundation.theming.model.FloatRangeSpec
import app.what.foundation.theming.model.LayerAnchor
import app.what.foundation.theming.model.MotionSpec
import app.what.foundation.theming.model.MotionWaveform
import app.what.foundation.theming.model.ParticleEmitterLayer
import app.what.foundation.theming.model.ParticleSpawnMode
import app.what.foundation.theming.model.RecurringDateWindow
import app.what.foundation.theming.model.SeasonalThemeSpec
import app.what.foundation.theming.model.StrokeSpec
import app.what.foundation.theming.model.ThemeAccessorySlots
import app.what.foundation.theming.model.ThemeAccessorySpec
import app.what.foundation.theming.model.ThemeColorSpec
import app.what.foundation.theming.model.VectorCurveLayer
import app.what.foundation.theming.model.VectorShapeKind
import app.what.foundation.theming.model.VectorShapeSpec

object BuiltinSeasonalPresets {

    private val GARLAND_BULB_PALETTE = listOf(
        ThemeColorSpec(light = "#FFC857", dark = "#FFC857"),
        ThemeColorSpec(light = "#FF6B6B", dark = "#FF6B6B"),
        ThemeColorSpec(light = "#52D196", dark = "#52D196"),
        ThemeColorSpec(light = "#64B5F6", dark = "#64B5F6"),
        ThemeColorSpec(light = "#FF9F68", dark = "#FF9F68")
    )

    fun christmasNewYear(): SeasonalThemeSpec {
        val spans = listOf(
            Triple(0.00f, 0.19f, 6.0f),
            Triple(0.19f, 0.41f, 9.0f),
            Triple(0.41f, 0.60f, 5.5f),
            Triple(0.60f, 0.82f, 8.5f),
            Triple(0.82f, 1.00f, 6.5f)
        )

        val wirePoints = buildList {
            add(CurvePoint(xRatio = 0f, yDp = 1f))
            for ((startX, endX, sagDp) in spans) {
                add(
                    CurvePoint(
                        xRatio = endX,
                        yDp = 1f,
                        cx1Ratio = (startX + endX) * 0.5f,
                        cy1Dp = 1f + sagDp * 2f
                    )
                )
            }
        }

        val patterns = listOf(
            listOf(Triple(0.22f, -44f, 2.2f) to 0.92f, Triple(0.54f, 26f, 3.6f) to 1.12f, Triple(0.84f, 52f, 1.8f) to 0.86f),
            listOf(Triple(0.18f, -58f, 3.2f) to 1.04f, Triple(0.47f, -16f, 2.0f) to 0.88f, Triple(0.76f, 38f, 3.8f) to 1.15f),
            listOf(Triple(0.20f, 46f, 2.4f) to 0.94f, Triple(0.55f, -32f, 3.5f) to 1.08f, Triple(0.85f, 60f, 1.9f) to 0.84f),
            listOf(Triple(0.17f, -52f, 2.8f) to 1.10f, Triple(0.49f, 22f, 1.7f) to 0.86f, Triple(0.80f, -38f, 3.6f) to 1.02f),
            listOf(Triple(0.20f, 54f, 2.1f) to 0.90f, Triple(0.52f, -24f, 3.4f) to 1.14f, Triple(0.82f, 44f, 2.0f) to 0.92f)
        )

        var idx = 0
        val attachments = buildList {
            patterns.forEachIndexed { spanIdx, spanPattern ->
                spanPattern.forEach { (triplet, scale) ->
                    val (tOnSpan, angleDeg, stemDp) = triplet
                    val color = GARLAND_BULB_PALETTE[(idx + spanIdx) % GARLAND_BULB_PALETTE.size]
                    val phase = idx * 1.27f
                    add(
                        CurveAttachmentSpec(
                            curveIndex = 0,
                            segmentIndex = spanIdx,
                            t = tOnSpan,
                            stemDp = stemDp,
                            socketColor = ThemeColorSpec(light = "#2B303A", dark = "#2B303A", alpha = 0.88f),
                            socketWidthDp = 2.8f,
                            socketHeightDp = 2.0f,
                            angleDeg = angleDeg,
                            swayMotion = MotionSpec(
                                waveform = MotionWaveform.SINE,
                                min = -3.5f,
                                max = 3.5f,
                                speed = 1.15f,
                                phase = phase
                            ),
                            scale = scale,
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.TEARDROP_BULB,
                                widthDp = 4.6f,
                                heightDp = 6.8f
                            ),
                            color = color,
                            highlightAlpha = 0.60f,
                            glowRadiusDp = 10.5f,
                            twinkleMotion = MotionSpec(
                                waveform = MotionWaveform.SINE,
                                min = 0.52f,
                                max = 1.0f,
                                speed = 1.6f + (idx % 4) * 0.45f,
                                phase = phase
                            )
                        )
                    )
                    idx++
                }
            }
        }

        val snowLayer = ParticleEmitterLayer(
            id = "snowfall",
            count = 34,
            seed = 20261201L,
            requiresAnimation = true,
            spawnMode = ParticleSpawnMode.TOP,
            shape = VectorShapeSpec(kind = VectorShapeKind.CIRCLE, widthDp = 4f, heightDp = 4f),
            radialSoftEdge = true,
            sizeDp = FloatRangeSpec(1.6f, 4.0f),
            alpha = FloatRangeSpec(0.28f, 0.72f),
            fallSpeed = FloatRangeSpec(0.016f, 0.044f),
            swayAmplitudeDp = FloatRangeSpec(5f, 14f),
            swaySpeed = FloatRangeSpec(0.35f, 0.90f),
            edgeFadeRatio = 0.08f,
            palette = listOf(ThemeColorSpec(light = "#7CB9E8", dark = "#FFFFFF"))
        )

        val garlandLayer = VectorCurveLayer(
            id = "top_garland",
            anchor = LayerAnchor.TOP_INSET,
            heightDp = 30f,
            requiresAnimation = false,
            curves = listOf(
                CurveSpec(
                    points = wirePoints,
                    stroke = StrokeSpec(
                        color = ThemeColorSpec(light = "#1C1B1F", dark = "#FFFFFF", alpha = 0.24f),
                        widthDp = 1.25f
                    )
                )
            ),
            attachments = attachments
        )

        return SeasonalThemeSpec(
            id = "christmas_new_year",
            title = "Новогоднее оформление",
            priority = 10,
            recurringWindow = RecurringDateWindow(
                startMonth = 12,
                startDay = 1,
                endMonth = 1,
                endDay = 10
            ),
            scene = CanvasSceneSpec(layers = listOf(snowLayer, garlandLayer)),
            accessories = mapOf(
                ThemeAccessorySlots.HEADWEAR to ThemeAccessorySpec(
                    id = "santa_hat",
                    offsetXRatio = -0.06f,
                    offsetYRatio = 0.08f,
                    widthRatio = 1f,
                    heightRatio = 1f,
                    angleDeg = -8f,
                    parts = listOf(
                        // Красный колпак с хвостиком назад (влево)
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 4.5,10.5 C 7,6.5 10.5,4 14,4 C 17.5,4 20.2,11 21,18 L 8,18 C 8.5,14 9.5,12 10.5,10.5 C 8.5,10 6.5,10.5 4.5,10.5 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#DC2626", dark = "#EF4444")
                        ),
                        // Меховой отворот
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 8.5,17 H 20.5 A 2.25,2.25 0 0 1 20.5,21.5 H 8.5 A 2.25,2.25 0 0 1 8.5,17 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#E2E8F0", dark = "#FFFFFF")
                        ),
                        // Помпон на кончике колпака
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 1.9,11 A 2.6,2.6 0 1 0 7.1,11 A 2.6,2.6 0 1 0 1.9,11 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#E2E8F0", dark = "#FFFFFF")
                        )
                    )
                )
            )
        )
    }

    /**
     * Пример готового пресета для Хэллоуина (можно включить локально или выложить JSON на CDN):
     * паутина в углу, паук ползающий по нити паутины и второй паук, свисающий сверху на паутинке.
     */
    fun halloweenSample(): SeasonalThemeSpec {
        val spiderSvg =
            "M12,8 C10,8 9,9.5 9,11 C9,12.5 10,14 12,14 C14,14 15,12.5 15,11 C15,9.5 14,8 12,8 Z " +
                "M12,14 C9.5,14 8,16.2 8,18.5 C8,20.8 9.8,22 12,22 C14.2,22 16,20.8 16,18.5 C16,16.2 14.5,14 12,14 Z " +
                "M9,10 L4,6 M9,12 L3,12 M9,14 L4,18 M10,16 L5,21 " +
                "M15,10 L20,6 M15,12 L21,12 M15,14 L20,18 M14,16 L19,21"

        val webLayer = VectorCurveLayer(
            id = "halloween_cobweb",
            anchor = LayerAnchor.TOP_INSET,
            heightDp = 110f,
            curves = listOf(
                // Радиальные нити паутины от правого верхнего угла
                CurveSpec(
                    points = listOf(
                        CurvePoint(xRatio = 1f, yDp = 0f),
                        CurvePoint(xRatio = 0.72f, yDp = 85f, cx1Ratio = 0.88f, cy1Dp = 32f)
                    ),
                    stroke = StrokeSpec(ThemeColorSpec("#6B7280", "#E5E7EB", 0.25f), 0.9f)
                ),
                CurveSpec(
                    points = listOf(
                        CurvePoint(xRatio = 1f, yDp = 0f),
                        CurvePoint(xRatio = 0.84f, yDp = 96f)
                    ),
                    stroke = StrokeSpec(ThemeColorSpec("#6B7280", "#E5E7EB", 0.22f), 0.85f)
                )
            ),
            attachments = listOf(
                // Паук бегает туда-сюда вдоль первой нити паутины
                CurveAttachmentSpec(
                    curveIndex = 0,
                    segmentIndex = 0,
                    t = 0.35f,
                    crawlMotion = MotionSpec(
                        waveform = MotionWaveform.PING_PONG,
                        min = 0.18f,
                        max = 0.88f,
                        speed = 0.28f,
                        holdEndsRatio = 0.12f
                    ),
                    autoOrient = true,
                    shape = VectorShapeSpec(
                        kind = VectorShapeKind.SVG_PATH,
                        widthDp = 18f,
                        heightDp = 18f,
                        svgPath = spiderSvg,
                        svgViewBoxWidth = 24f,
                        svgViewBoxHeight = 24f
                    ),
                    color = ThemeColorSpec("#1F2937", "#F3F4F6", 0.9f)
                )
            ),
            actors = listOf(
                // Паук свисает сверху на паутинке и слегка раскачивается
                AnchoredActorSpec(
                    anchorXRatio = 0.14f,
                    anchorYDp = 0f,
                    tetherStroke = StrokeSpec(ThemeColorSpec("#6B7280", "#E5E7EB", 0.35f), 0.9f),
                    dropMotion = MotionSpec(
                        waveform = MotionWaveform.PING_PONG,
                        min = 16f,
                        max = 64f,
                        speed = 0.22f,
                        holdEndsRatio = 0.18f
                    ),
                    swayMotion = MotionSpec(
                        waveform = MotionWaveform.SINE,
                        min = -8f,
                        max = 8f,
                        speed = 1.4f
                    ),
                    shape = VectorShapeSpec(
                        kind = VectorShapeKind.SVG_PATH,
                        widthDp = 16f,
                        heightDp = 16f,
                        svgPath = spiderSvg,
                        svgViewBoxWidth = 24f,
                        svgViewBoxHeight = 24f
                    ),
                    color = ThemeColorSpec("#1F2937", "#FB923C", 0.92f)
                )
            )
        )

        return SeasonalThemeSpec(
            id = "halloween",
            title = "Хэллоуинское оформление",
            priority = 10,
            recurringWindow = RecurringDateWindow(
                startMonth = 10,
                startDay = 25,
                endMonth = 11,
                endDay = 3
            ),
            scene = CanvasSceneSpec(layers = listOf(webLayer)),
            accessories = mapOf(
                ThemeAccessorySlots.HEADWEAR to ThemeAccessorySpec(
                    id = "witch_hat",
                    offsetXRatio = 0f,
                    offsetYRatio = 0.06f,
                    widthRatio = 1f,
                    heightRatio = 1f,
                    angleDeg = -4f,
                    parts = listOf(
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 7.5,18.5 C 9,12 10.5,7 9,3.5 C 12.5,5.5 16,11.5 17.5,18.5 Z M 3,19 Q 12.5,16.5 22,19 Q 12.5,21.5 3,19 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#312E81", dark = "#5B21B6")
                        ),
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 8.1,16.3 L 16.9,16.3 L 17.3,18.3 L 7.7,18.3 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#EA580C", dark = "#FB923C")
                        )
                    )
                )
            )
        )
    }

    fun defaults(): List<SeasonalThemeSpec> = listOf(christmasNewYear(), halloweenSample())
}
