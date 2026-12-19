package app.what.foundation.theming.presets

import app.what.foundation.theming.model.AccessoryPartSpec
import app.what.foundation.theming.model.AmbientGlowLayer
import app.what.foundation.theming.model.AmbientOrbSpec
import app.what.foundation.theming.model.AnchoredActorSpec
import app.what.foundation.theming.model.CanvasSceneSpec
import app.what.foundation.theming.model.CurveAttachmentSpec
import app.what.foundation.theming.model.CurvePoint
import app.what.foundation.theming.model.CurveSpec
import app.what.foundation.theming.model.FloatRangeSpec
import app.what.foundation.theming.model.FlybyMemberSpec
import app.what.foundation.theming.model.LayerAnchor
import app.what.foundation.theming.model.LayerPlane
import app.what.foundation.theming.model.MotionSpec
import app.what.foundation.theming.model.MotionWaveform
import app.what.foundation.theming.model.ParticleEmitterLayer
import app.what.foundation.theming.model.ParticleSpawnMode
import app.what.foundation.theming.model.RecurringDateWindow
import app.what.foundation.theming.model.ScheduledFlybyLayer
import app.what.foundation.theming.model.SeasonalThemeSpec
import app.what.foundation.theming.model.StrokeSpec
import app.what.foundation.theming.model.ThemeAccessorySlots
import app.what.foundation.theming.model.ThemeAccessorySpec
import app.what.foundation.theming.model.ThemeColorSpec
import app.what.foundation.theming.model.VectorCurveLayer
import app.what.foundation.theming.model.VectorShapeKind
import app.what.foundation.theming.model.VectorShapeSpec

object BuiltinSeasonalPresets {

    private val NEW_YEAR_BULB_PALETTE = listOf(
        ThemeColorSpec(light = "#FFC857", dark = "#FFC857"),
        ThemeColorSpec(light = "#FF6B6B", dark = "#FF6B6B"),
        ThemeColorSpec(light = "#52D196", dark = "#52D196"),
        ThemeColorSpec(light = "#64B5F6", dark = "#64B5F6"),
        ThemeColorSpec(light = "#FF9F68", dark = "#FF9F68")
    )

    /**
     * Общий проверенный генератор верхней гирлянды (1-в-1 из v1.6.0):
     * 5 неравномерных провисов, 15 каплевидных лампочек под разными углами и мягкий ореол.
     */
    private fun buildTopGarlandLayer(
        id: String,
        palette: List<ThemeColorSpec>,
        wireLight: String = "#1C1B1F",
        wireDark: String = "#FFFFFF"
    ): VectorCurveLayer {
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
                    val color = palette[(idx + spanIdx) % palette.size]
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

        return VectorCurveLayer(
            id = id,
            plane = LayerPlane.FOREGROUND,
            anchor = LayerAnchor.TOP_INSET,
            heightDp = 30f,
            requiresAnimation = false,
            curves = listOf(
                CurveSpec(
                    points = wirePoints,
                    stroke = StrokeSpec(
                        color = ThemeColorSpec(light = wireLight, dark = wireDark, alpha = 0.24f),
                        widthDp = 1.25f
                    )
                )
            ),
            attachments = attachments
        )
    }

    /**
     * Новый год (гибрид):
     * - Foreground: оригинальные гирлянда и снегопад 1-в-1 из v1.6.0.
     * - Background (строго ПОД карточками): мягкое северное/тёплое сияние и редкая падающая звезда
     *   с рандомной траекторией на каждый пролёт.
     * - Человечек: новогодний колпак.
     */
    fun christmasNewYear(): SeasonalThemeSpec {
        val ambientGlow = AmbientGlowLayer(
            id = "winter_aurora_glow",
            plane = LayerPlane.BACKGROUND,
            orbs = listOf(
                AmbientOrbSpec(
                    xRatio = 0.22f,
                    yRatio = 0.06f,
                    radiusRatio = 0.85f,
                    color = ThemeColorSpec(light = "#7DD3FC", dark = "#38BDF8", alpha = 0.13f),
                    driftXRatio = 0.08f,
                    driftYRatio = 0.03f,
                    driftSpeed = 0.16f,
                    phase = 0.0f
                ),
                AmbientOrbSpec(
                    xRatio = 0.82f,
                    yRatio = 0.14f,
                    radiusRatio = 0.72f,
                    color = ThemeColorSpec(light = "#FCD34D", dark = "#F59E0B", alpha = 0.08f),
                    driftXRatio = 0.06f,
                    driftYRatio = 0.02f,
                    driftSpeed = 0.12f,
                    phase = 2.1f
                ),
                AmbientOrbSpec(
                    xRatio = 0.55f,
                    yRatio = 0.92f,
                    radiusRatio = 0.78f,
                    color = ThemeColorSpec(light = "#A5B4FC", dark = "#6366F1", alpha = 0.10f),
                    driftXRatio = 0.07f,
                    driftYRatio = 0.02f,
                    driftSpeed = 0.14f,
                    phase = 4.2f
                )
            )
        )

        // Ненавязчивый мягкий метеор/искра (только свет и шлейф, без полигональной звезды) строго ПОД карточками
        val shootingStar = ScheduledFlybyLayer(
            id = "winter_shooting_star",
            plane = LayerPlane.BACKGROUND,
            anchor = LayerAnchor.FULL_SCREEN,
            randomizePerCycle = true,
            seed = 20261225L,
            yMinRatio = 0.05f,
            yMaxRatio = 0.28f,
            maxSlopeRatio = -0.34f, // всегда падает плавно вниз по диагонали
            arcAmplitudeRatio = 0.04f,
            allowReverse = true,
            minGapSeconds = 10f,
            maxGapSeconds = 22f,
            durationSeconds = 1.65f,
            initialDelaySeconds = 2.8f,
            autoOrient = false,
            bankAmplitudeDeg = 0f,
            members = listOf(FlybyMemberSpec(lagT = 0f, scale = 1f, bobDp = 0f, bobSpeed = 0f)),
            shape = VectorShapeSpec(kind = VectorShapeKind.CIRCLE, widthDp = 3.2f, heightDp = 3.2f),
            color = ThemeColorSpec(light = "#38BDF8", dark = "#FFFBEB", alpha = 0.90f),
            glowRadiusDp = 12f,
            trailCount = 12,
            trailColor = ThemeColorSpec(light = "#7DD3FC", dark = "#BAE6FD", alpha = 0.72f),
            trailSpacing = 0.011f
        )

        // Точная копия оригинального снегопада из v1.6.0
        val snowLayer = ParticleEmitterLayer(
            id = "snowfall",
            plane = LayerPlane.FOREGROUND,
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

        val garlandLayer = buildTopGarlandLayer(
            id = "top_garland",
            palette = NEW_YEAR_BULB_PALETTE
        )

        return SeasonalThemeSpec(
            id = "christmas_new_year",
            title = "Новогоднее оформление",
            priority = 10,
            revision = 7,
            recurringWindow = RecurringDateWindow(
                startMonth = 12,
                startDay = 1,
                endMonth = 1,
                endDay = 10
            ),
            scene = CanvasSceneSpec(layers = listOf(ambientGlow, shootingStar, snowLayer, garlandLayer)),
            accessories = mapOf(
                ThemeAccessorySlots.HEADWEAR to ThemeAccessorySpec(
                    id = "santa_hat",
                    offsetXRatio = 0f,
                    offsetYRatio = 0f,
                    widthRatio = 1f,
                    heightRatio = 1f,
                    angleDeg = 0f,
                    parts = listOf(
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 3.6,12.8 C 6.2,7.2 9.4,4.2 13.0,4.2 C 16.6,4.2 18.6,12.0 19.2,20.8 L 5.2,20.8 C 6.2,16.4 7.6,13.6 8.8,12.4 C 6.8,11.8 5.0,12.2 3.6,12.8 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#DC2626", dark = "#EF4444")
                        ),
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 5.6,19.6 H 18.4 A 2.1,2.1 0 0 1 18.4,23.8 H 5.6 A 2.1,2.1 0 0 1 5.6,19.6 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#F1F5F9", dark = "#FFFFFF")
                        ),
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 1.0,13.2 A 2.4,2.4 0 1 0 5.8,13.2 A 2.4,2.4 0 1 0 1.0,13.2 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#F1F5F9", dark = "#FFFFFF")
                        )
                    )
                )
            )
        )
    }

    /**
     * Хэллоуин (гибрид в единой системе с Новым годом):
     * - Foreground: атмосферная янтарно-фиолетовая гирлянда (та же форма, что новогодняя),
     *   мягкий падающий пепел/угольки, тончайшая паутинка в правом верхнем углу и один паучок с краю.
     * - Background (строго ПОД карточками): мягкое фиолетово-тыквенное свечение и редкий клин
     *   силуэтных летучих мышей с новой траекторией и направлением на каждый пролёт.
     * - Человечек: ведьмина шляпа.
     */
    fun halloweenSample(): SeasonalThemeSpec {
        val spiderSvg =
            "M 12,10.8 C 8.8,10.8 7.3,13.0 7.3,15.8 C 7.3,18.7 9.4,20.8 12,20.8 C 14.6,20.8 16.7,18.7 16.7,15.8 C 16.7,13.0 15.2,10.8 12,10.8 Z " +
                "M 12,7.4 C 10.1,7.4 9.0,8.7 9.0,10.2 C 9.0,11.6 10.1,12.5 12,12.5 C 13.9,12.5 15.0,11.6 15.0,10.2 C 15.0,8.7 13.9,7.4 12,7.4 Z " +
                "M 9.9,9.6 L 6.0,5.2 L 3.4,1.6 L 4.6,0.9 L 7.3,4.4 L 10.7,8.8 Z " +
                "M 8.9,11.4 L 3.8,8.3 L 0.9,11.8 L 2.0,12.8 L 4.6,10.0 L 8.9,12.6 Z " +
                "M 8.2,13.7 L 3.2,13.5 L 1.0,18.0 L 2.2,18.7 L 4.3,14.9 L 8.4,14.9 Z " +
                "M 9.4,16.1 L 5.6,18.6 L 4.4,22.8 L 5.7,23.2 L 6.9,19.4 L 10.2,17.0 Z " +
                "M 14.1,9.6 L 18.0,5.2 L 20.6,1.6 L 19.4,0.9 L 16.7,4.4 L 13.3,8.8 Z " +
                "M 15.1,11.4 L 20.2,8.3 L 23.1,11.8 L 22.0,12.8 L 19.4,10.0 L 15.1,12.6 Z " +
                "M 15.8,13.7 L 20.8,13.5 L 23.0,18.0 L 21.8,18.7 L 19.7,14.9 L 15.6,14.9 Z " +
                "M 14.6,16.1 L 18.4,18.6 L 19.6,22.8 L 18.3,23.2 L 17.1,19.4 L 13.8,17.0 Z"

        val batSvg =
            "M 12,11.0 L 10.7,8.1 L 9.8,10.1 " +
                "C 7.8,8.6 4.4,7.8 1.0,9.2 " +
                "C 2.7,10.6 3.5,12.4 3.2,14.6 " +
                "C 5.0,13.2 6.8,13.3 8.0,14.8 " +
                "C 9.1,13.5 10.5,13.5 11.4,15.2 " +
                "L 12.0,16.5 L 12.6,15.2 " +
                "C 13.5,13.5 14.9,13.5 16.0,14.8 " +
                "C 17.2,13.3 19.0,13.2 20.8,14.6 " +
                "C 20.5,12.4 21.3,10.6 23.0,9.2 " +
                "C 19.6,7.8 16.2,8.6 14.2,10.1 " +
                "L 13.3,8.1 Z"

        val ambientGlow = AmbientGlowLayer(
            id = "halloween_twilight_glow",
            plane = LayerPlane.BACKGROUND,
            orbs = listOf(
                AmbientOrbSpec(
                    xRatio = 0.78f,
                    yRatio = 0.08f,
                    radiusRatio = 0.88f,
                    color = ThemeColorSpec(light = "#C4B5FD", dark = "#7C3AED", alpha = 0.16f),
                    driftXRatio = 0.07f,
                    driftYRatio = 0.03f,
                    driftSpeed = 0.15f,
                    phase = 0.4f
                ),
                AmbientOrbSpec(
                    xRatio = 0.16f,
                    yRatio = 0.88f,
                    radiusRatio = 0.76f,
                    color = ThemeColorSpec(light = "#FDBA74", dark = "#EA580C", alpha = 0.11f),
                    driftXRatio = 0.06f,
                    driftYRatio = 0.02f,
                    driftSpeed = 0.18f,
                    phase = 2.6f
                )
            )
        )

        // Стая летучих мышей строго ПОД карточками, гладкая единая дуга с новым направлением и паузой каждый цикл
        val batFlockBg = ScheduledFlybyLayer(
            id = "halloween_bat_flock_bg",
            plane = LayerPlane.BACKGROUND,
            anchor = LayerAnchor.FULL_SCREEN,
            randomizePerCycle = true,
            seed = 20261031L,
            yMinRatio = 0.14f,
            yMaxRatio = 0.74f,
            maxSlopeRatio = 0.18f,
            arcAmplitudeRatio = 0.08f,
            allowReverse = true,
            minGapSeconds = 7f,
            maxGapSeconds = 15f,
            durationSeconds = 6.2f,
            initialDelaySeconds = 1.2f,
            autoOrient = false,
            autoFlipX = true,
            bankAmplitudeDeg = 2.5f,
            members = listOf(
                FlybyMemberSpec(lagT = 0.000f, offsetYDp = 0f, scale = 1.15f, flapSpeed = 10.5f, bobDp = 2.8f, bobSpeed = 4.2f, phase = 0.0f),
                FlybyMemberSpec(lagT = 0.056f, offsetYDp = -20f, scale = 0.94f, flapSpeed = 12.0f, bobDp = 2.4f, bobSpeed = 4.7f, phase = 1.2f),
                FlybyMemberSpec(lagT = 0.064f, offsetYDp = 21f, scale = 0.88f, flapSpeed = 9.8f, bobDp = 2.6f, bobSpeed = 3.9f, phase = 2.4f),
                FlybyMemberSpec(lagT = 0.118f, offsetYDp = -36f, scale = 0.78f, flapSpeed = 12.8f, bobDp = 2.0f, bobSpeed = 5.0f, phase = 3.1f),
                FlybyMemberSpec(lagT = 0.126f, offsetYDp = 38f, scale = 0.74f, flapSpeed = 11.2f, bobDp = 2.0f, bobSpeed = 4.4f, phase = 4.0f)
            ),
            shape = VectorShapeSpec(VectorShapeKind.SVG_PATH, 30f, 30f, svgPath = batSvg),
            color = ThemeColorSpec(light = "#4338CA", dark = "#CBD5E1", alpha = 0.34f),
            glowRadiusDp = 12f
        )

        // Спокойные угольки/пепел в ритме снегопада
        val embersLayer = ParticleEmitterLayer(
            id = "halloween_embers",
            plane = LayerPlane.FOREGROUND,
            count = 20,
            seed = 20261031L,
            requiresAnimation = true,
            spawnMode = ParticleSpawnMode.BOTTOM,
            shape = VectorShapeSpec(kind = VectorShapeKind.CIRCLE, widthDp = 3.2f, heightDp = 3.2f),
            radialSoftEdge = true,
            sizeDp = FloatRangeSpec(1.4f, 3.2f),
            alpha = FloatRangeSpec(0.20f, 0.50f),
            fallSpeed = FloatRangeSpec(0.012f, 0.030f),
            swayAmplitudeDp = FloatRangeSpec(5f, 14f),
            swaySpeed = FloatRangeSpec(0.32f, 0.78f),
            twinkleSpeed = FloatRangeSpec(0.8f, 1.8f),
            edgeFadeRatio = 0.10f,
            palette = listOf(
                ThemeColorSpec(light = "#F97316", dark = "#FB923C"),
                ThemeColorSpec(light = "#9333EA", dark = "#C084FC")
            )
        )

        // Собственный минималистичный верх для Хэллоуина (БЕЗ новогодней гирлянды!):
        // две тончайшие угловые паутинки и пара аккуратных паучков строго в чистых боковых отступах.
        val webSilk = ThemeColorSpec("#4B5563", "#CBD5E1", 0.28f)
        val webRingSilk = ThemeColorSpec("#6B7280", "#CBD5E1", 0.18f)
        val cornerDecor = VectorCurveLayer(
            id = "top_halloween_web_spider",
            plane = LayerPlane.FOREGROUND,
            anchor = LayerAnchor.TOP_INSET,
            heightDp = 96f,
            curves = listOf(
                // Правая угловая паутина (4 луча + 2 кольца)
                CurveSpec(
                    points = listOf(CurvePoint(1f, 0f, 0f, 0f), CurvePoint(0.72f, 0f, 0f, 14f)),
                    stroke = StrokeSpec(webSilk, 0.75f)
                ),
                CurveSpec(
                    points = listOf(CurvePoint(1f, 0f, 0f, 0f), CurvePoint(0.78f, 0f, 0f, 44f)),
                    stroke = StrokeSpec(webSilk, 0.75f)
                ),
                CurveSpec(
                    points = listOf(CurvePoint(1f, 0f, 0f, 0f), CurvePoint(0.88f, 0f, 0f, 68f)),
                    stroke = StrokeSpec(webSilk, 0.75f)
                ),
                CurveSpec(
                    points = listOf(CurvePoint(1f, 0f, 0f, 0f), CurvePoint(0.97f, 0f, 0f, 80f)),
                    stroke = StrokeSpec(webSilk, 0.7f)
                ),
                CurveSpec(
                    points = listOf(
                        CurvePoint(0.89f, 0f, 0f, 6f),
                        CurvePoint(0.91f, 0f, 0f, 20f, cx1Ratio = 0.91f, cy1Dp = 12f),
                        CurvePoint(0.95f, 0f, 0f, 30f, cx1Ratio = 0.94f, cy1Dp = 24f),
                        CurvePoint(0.99f, 0f, 0f, 35f, cx1Ratio = 0.98f, cy1Dp = 32f)
                    ),
                    stroke = StrokeSpec(webRingSilk, 0.65f)
                ),
                CurveSpec(
                    points = listOf(
                        CurvePoint(0.78f, 0f, 0f, 11f),
                        CurvePoint(0.83f, 0f, 0f, 35f, cx1Ratio = 0.83f, cy1Dp = 22f),
                        CurvePoint(0.91f, 0f, 0f, 54f, cx1Ratio = 0.89f, cy1Dp = 44f),
                        CurvePoint(0.98f, 0f, 0f, 62f, cx1Ratio = 0.96f, cy1Dp = 57f)
                    ),
                    stroke = StrokeSpec(webRingSilk, 0.65f)
                ),
                // Лёгкая ответная паутинка в левом верхнем углу
                CurveSpec(
                    points = listOf(CurvePoint(0f, 0f, 0f, 0f), CurvePoint(0.18f, 0f, 0f, 14f)),
                    stroke = StrokeSpec(webSilk, 0.7f)
                ),
                CurveSpec(
                    points = listOf(CurvePoint(0f, 0f, 0f, 0f), CurvePoint(0.11f, 0f, 0f, 38f)),
                    stroke = StrokeSpec(webSilk, 0.7f)
                ),
                CurveSpec(
                    points = listOf(
                        CurvePoint(0.12f, 0f, 0f, 9f),
                        CurvePoint(0.07f, 0f, 0f, 24f, cx1Ratio = 0.08f, cy1Dp = 15f)
                    ),
                    stroke = StrokeSpec(webRingSilk, 0.65f)
                )
            ),
            actors = listOf(
                // Левый паучок в чистом внешнем отступе
                AnchoredActorSpec(
                    anchorXRatio = 0.042f,
                    anchorYDp = 0f,
                    tetherStroke = StrokeSpec(ThemeColorSpec("#4B5563", "#E2E8F0", 0.30f), 0.7f),
                    dropMotion = MotionSpec(
                        waveform = MotionWaveform.PING_PONG,
                        min = 24f,
                        max = 64f,
                        speed = 0.14f,
                        holdEndsRatio = 0.28f
                    ),
                    swayMotion = MotionSpec(
                        waveform = MotionWaveform.SINE,
                        min = -4f,
                        max = 4f,
                        speed = 0.95f
                    ),
                    shape = VectorShapeSpec(VectorShapeKind.SVG_PATH, 15f, 15f, svgPath = spiderSvg),
                    color = ThemeColorSpec("#1F2937", "#FB923C", 0.92f),
                    glowRadiusDp = 7f
                ),
                // Второй паучок на правом краю с другой фазой
                AnchoredActorSpec(
                    anchorXRatio = 0.952f,
                    anchorYDp = 0f,
                    tetherStroke = StrokeSpec(ThemeColorSpec("#4B5563", "#E2E8F0", 0.28f), 0.7f),
                    dropMotion = MotionSpec(
                        waveform = MotionWaveform.PING_PONG,
                        min = 38f,
                        max = 82f,
                        speed = 0.11f,
                        phase = 1.4f,
                        holdEndsRatio = 0.22f
                    ),
                    swayMotion = MotionSpec(
                        waveform = MotionWaveform.SINE,
                        min = -3.5f,
                        max = 3.5f,
                        speed = 0.85f,
                        phase = 0.6f
                    ),
                    shape = VectorShapeSpec(VectorShapeKind.SVG_PATH, 15f, 15f, svgPath = spiderSvg),
                    color = ThemeColorSpec("#1F2937", "#E2E8F0", 0.90f),
                    glowRadiusDp = 6f
                )
            )
        )

        return SeasonalThemeSpec(
            id = "halloween",
            title = "Хэллоуинское оформление",
            priority = 10,
            revision = 7,
            recurringWindow = RecurringDateWindow(
                startMonth = 10,
                startDay = 25,
                endMonth = 11,
                endDay = 3
            ),
            scene = CanvasSceneSpec(layers = listOf(ambientGlow, batFlockBg, embersLayer, cornerDecor)),
            accessories = mapOf(
                ThemeAccessorySlots.HEADWEAR to ThemeAccessorySpec(
                    id = "witch_hat",
                    offsetXRatio = 0f,
                    offsetYRatio = 0f,
                    widthRatio = 1f,
                    heightRatio = 1f,
                    angleDeg = 0f,
                    parts = listOf(
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 6.0,21.4 C 7.2,13.6 7.0,7.2 3.4,3.4 C 9.2,4.4 15.2,10.6 18.0,21.4 Z " +
                                    "M 1.0,21.6 Q 12.0,19.0 23.0,21.6 Q 12.0,24.2 1.0,21.6 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#312E81", dark = "#6D28D9")
                        ),
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 6.5,18.2 L 17.5,18.2 L 18.1,20.4 L 5.9,20.4 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#EA580C", dark = "#FB923C")
                        ),
                        AccessoryPartSpec(
                            shape = VectorShapeSpec(
                                kind = VectorShapeKind.SVG_PATH,
                                widthDp = 24f,
                                heightDp = 24f,
                                svgPath = "M 10.6,18.0 H 13.8 V 20.6 H 10.6 Z",
                                svgViewBoxWidth = 24f,
                                svgViewBoxHeight = 24f
                            ),
                            color = ThemeColorSpec(light = "#D97706", dark = "#FBBF24")
                        )
                    )
                )
            )
        )
    }

    fun defaults(): List<SeasonalThemeSpec> = listOf(christmasNewYear(), halloweenSample())
}
