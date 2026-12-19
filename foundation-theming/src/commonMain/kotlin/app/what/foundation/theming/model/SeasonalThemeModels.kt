package app.what.foundation.theming.model

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

val SeasonalThemeJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    classDiscriminator = "layer_type"
}

@Serializable
data class SeasonalThemeFeed(
    @SerialName("schema_version") val schemaVersion: Int = 1,
    @SerialName("updated_at") val updatedAt: String? = null,
    val themes: List<SeasonalThemeSpec> = emptyList()
)

@Serializable
data class ThemeTargeting(
    @SerialName("app_ids") val appIds: List<String> = emptyList(),
    @SerialName("min_version_code") val minVersionCode: Int? = null,
    @SerialName("max_version_code") val maxVersionCode: Int? = null,
    val platforms: List<String> = emptyList()
)

@Serializable
data class RecurringDateWindow(
    @SerialName("start_month") val startMonth: Int,
    @SerialName("start_day") val startDay: Int,
    @SerialName("end_month") val endMonth: Int,
    @SerialName("end_day") val endDay: Int
) {
    fun matches(date: LocalDate): Boolean {
        val current = date.monthNumber * 100 + date.dayOfMonth
        val start = startMonth * 100 + startDay
        val end = endMonth * 100 + endDay
        return if (start <= end) {
            current in start..end
        } else {
            current >= start || current <= end
        }
    }
}

@Serializable
data class AccessoryPartSpec(
    val shape: VectorShapeSpec,
    val color: ThemeColorSpec,
    val stroke: StrokeSpec? = null
)

@Serializable
data class ThemeAccessorySpec(
    val id: String,
    @SerialName("offset_x_ratio") val offsetXRatio: Float = 0f,
    @SerialName("offset_y_ratio") val offsetYRatio: Float = 0f,
    @SerialName("width_ratio") val widthRatio: Float = 1f,
    @SerialName("height_ratio") val heightRatio: Float = 1f,
    @SerialName("angle_deg") val angleDeg: Float = 0f,
    val parts: List<AccessoryPartSpec> = emptyList()
)

object ThemeAccessorySlots {
    const val HEADWEAR = "headwear"
}

@Serializable
data class SeasonalThemeSpec(
    val id: String,
    val title: String,
    val priority: Int = 0,
    val revision: Int = 0,
    @SerialName("starts_at") val startsAt: Instant? = null,
    @SerialName("expires_at") val expiresAt: Instant? = null,
    @SerialName("recurring_window") val recurringWindow: RecurringDateWindow? = null,
    val targeting: ThemeTargeting? = null,
    val scene: CanvasSceneSpec = CanvasSceneSpec(),
    val accessories: Map<String, ThemeAccessorySpec> = emptyMap()
)

@Serializable
data class CanvasSceneSpec(
    val layers: List<SceneLayerSpec> = emptyList()
)

@Serializable
data class ThemeColorSpec(
    val light: String,
    val dark: String,
    val alpha: Float = 1f
) {
    fun resolve(isDarkTheme: Boolean): Color {
        val hex = if (isDarkTheme) dark else light
        return parseHexColor(hex).let { base ->
            if (alpha < 0.999f) base.copy(alpha = (base.alpha * alpha).coerceIn(0f, 1f)) else base
        }
    }
}

fun parseHexColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    val value = clean.toLongOrNull(16) ?: return Color.White
    return when (clean.length) {
        6 -> Color((0xFF000000L or value).toInt())
        8 -> Color(value.toInt())
        else -> Color.White
    }
}

@Serializable
enum class MotionWaveform {
    @SerialName("sine") SINE,
    @SerialName("ping_pong") PING_PONG,
    @SerialName("loop") LOOP,
    @SerialName("pulse") PULSE,
    @SerialName("blink") BLINK
}

@Serializable
data class MotionSpec(
    val waveform: MotionWaveform = MotionWaveform.SINE,
    val min: Float = 0f,
    val max: Float = 1f,
    val speed: Float = 1f,
    val phase: Float = 0f,
    @SerialName("hold_ends_ratio") val holdEndsRatio: Float = 0f
)

fun evaluateMotion(elapsedSeconds: Float, motion: MotionSpec, animated: Boolean): Float {
    if (!animated) {
        return when (motion.waveform) {
            MotionWaveform.SINE, MotionWaveform.PULSE, MotionWaveform.BLINK -> (motion.min + motion.max) * 0.5f
            MotionWaveform.PING_PONG, MotionWaveform.LOOP -> motion.min
        }
    }

    val raw = when (motion.waveform) {
        MotionWaveform.SINE -> {
            0.5f + 0.5f * sin((elapsedSeconds * motion.speed + motion.phase).toDouble()).toFloat()
        }
        MotionWaveform.PULSE -> {
            val s = 0.5f + 0.5f * sin((elapsedSeconds * motion.speed + motion.phase).toDouble()).toFloat()
            s * s
        }
        MotionWaveform.BLINK -> {
            val cycle = (elapsedSeconds * motion.speed + motion.phase) % 1f
            val normalized = if (cycle < 0f) cycle + 1f else cycle
            if (normalized < 0.5f) 1f else 0f
        }
        MotionWaveform.LOOP -> {
            val cycle = (elapsedSeconds * motion.speed + motion.phase) % 1f
            if (cycle < 0f) cycle + 1f else cycle
        }
        MotionWaveform.PING_PONG -> {
            val cycle = (elapsedSeconds * motion.speed + motion.phase) % 2f
            val pos = if (cycle < 0f) cycle + 2f else cycle
            val linear = if (pos <= 1f) pos else 2f - pos
            val hold = motion.holdEndsRatio.coerceIn(0f, 0.45f)
            if (hold <= 0f) {
                // Smooth ease-in-out
                linear * linear * (3f - 2f * linear)
            } else {
                val mapped = ((linear - hold) / (1f - 2f * hold)).coerceIn(0f, 1f)
                mapped * mapped * (3f - 2f * mapped)
            }
        }
    }
    return motion.min + (motion.max - motion.min) * raw
}

@Serializable
enum class LayerPlane {
    @SerialName("background") BACKGROUND,
    @SerialName("foreground") FOREGROUND
}

@Serializable
enum class LayerAnchor {
    @SerialName("top_inset") TOP_INSET,
    @SerialName("top_full") TOP_FULL,
    @SerialName("bottom_inset") BOTTOM_INSET,
    @SerialName("bottom_full") BOTTOM_FULL,
    @SerialName("full_screen") FULL_SCREEN
}

@Serializable
enum class VectorShapeKind {
    @SerialName("circle") CIRCLE,
    @SerialName("oval") OVAL,
    @SerialName("rect") RECT,
    @SerialName("teardrop_bulb") TEARDROP_BULB,
    @SerialName("star") STAR,
    @SerialName("svg_path") SVG_PATH
}

@Serializable
data class VectorShapeSpec(
    val kind: VectorShapeKind = VectorShapeKind.CIRCLE,
    @SerialName("width_dp") val widthDp: Float = 8f,
    @SerialName("height_dp") val heightDp: Float = 8f,
    @SerialName("corner_radius_dp") val cornerRadiusDp: Float = 2f,
    @SerialName("star_points") val starPoints: Int = 5,
    @SerialName("star_inner_ratio") val starInnerRatio: Float = 0.45f,
    @SerialName("svg_path") val svgPath: String? = null,
    @SerialName("svg_viewbox_width") val svgViewBoxWidth: Float = 24f,
    @SerialName("svg_viewbox_height") val svgViewBoxHeight: Float = 24f
)

@Serializable
data class StrokeSpec(
    val color: ThemeColorSpec,
    @SerialName("width_dp") val widthDp: Float = 1.25f
)

@Serializable
data class CurvePoint(
    @SerialName("x_ratio") val xRatio: Float = 0f,
    @SerialName("x_dp") val xDp: Float = 0f,
    @SerialName("y_ratio") val yRatio: Float = 0f,
    @SerialName("y_dp") val yDp: Float = 0f,
    @SerialName("cx1_ratio") val cx1Ratio: Float? = null,
    @SerialName("cx1_dp") val cx1Dp: Float? = null,
    @SerialName("cy1_ratio") val cy1Ratio: Float? = null,
    @SerialName("cy1_dp") val cy1Dp: Float? = null,
    @SerialName("cx2_ratio") val cx2Ratio: Float? = null,
    @SerialName("cx2_dp") val cx2Dp: Float? = null,
    @SerialName("cy2_ratio") val cy2Ratio: Float? = null,
    @SerialName("cy2_dp") val cy2Dp: Float? = null
)

@Serializable
data class CurveSpec(
    val points: List<CurvePoint> = emptyList(),
    val closed: Boolean = false,
    val stroke: StrokeSpec? = null,
    val fill: ThemeColorSpec? = null
)

@Serializable
data class PropPartSpec(
    val shape: VectorShapeSpec,
    val color: ThemeColorSpec,
    val stroke: StrokeSpec? = null,
    @SerialName("twinkle_motion") val twinkleMotion: MotionSpec? = null,
    @SerialName("glow_radius_dp") val glowRadiusDp: Float = 0f
)

@Serializable
data class CurveAttachmentSpec(
    @SerialName("curve_index") val curveIndex: Int = 0,
    @SerialName("segment_index") val segmentIndex: Int = 0,
    @SerialName("t") val t: Float = 0.5f,
    @SerialName("crawl_motion") val crawlMotion: MotionSpec? = null,
    @SerialName("auto_orient") val autoOrient: Boolean = false,
    @SerialName("stem_dp") val stemDp: Float = 0f,
    @SerialName("stem_motion") val stemMotion: MotionSpec? = null,
    @SerialName("stem_stroke") val stemStroke: StrokeSpec? = null,
    @SerialName("socket_color") val socketColor: ThemeColorSpec? = null,
    @SerialName("socket_width_dp") val socketWidthDp: Float = 0f,
    @SerialName("socket_height_dp") val socketHeightDp: Float = 0f,
    @SerialName("angle_deg") val angleDeg: Float = 0f,
    @SerialName("sway_motion") val swayMotion: MotionSpec? = null,
    val scale: Float = 1f,
    @SerialName("pulse_motion") val pulseMotion: MotionSpec? = null,
    val shape: VectorShapeSpec,
    val color: ThemeColorSpec,
    val parts: List<PropPartSpec> = emptyList(),
    @SerialName("highlight_alpha") val highlightAlpha: Float = 0f,
    @SerialName("glow_radius_dp") val glowRadiusDp: Float = 0f,
    @SerialName("twinkle_motion") val twinkleMotion: MotionSpec? = null
)

@Serializable
data class AnchoredActorSpec(
    @SerialName("anchor_x_ratio") val anchorXRatio: Float = 0.5f,
    @SerialName("anchor_x_dp") val anchorXDp: Float = 0f,
    @SerialName("anchor_y_ratio") val anchorYRatio: Float = 0f,
    @SerialName("anchor_y_dp") val anchorYDp: Float = 0f,
    @SerialName("tether_stroke") val tetherStroke: StrokeSpec? = null,
    @SerialName("drop_dp") val dropDp: Float = 0f,
    @SerialName("drop_motion") val dropMotion: MotionSpec? = null,
    @SerialName("bob_x_dp") val bobXDp: Float = 0f,
    @SerialName("bob_x_motion") val bobXMotion: MotionSpec? = null,
    @SerialName("angle_deg") val angleDeg: Float = 0f,
    @SerialName("sway_motion") val swayMotion: MotionSpec? = null,
    val scale: Float = 1f,
    @SerialName("pulse_motion") val pulseMotion: MotionSpec? = null,
    val shape: VectorShapeSpec,
    val color: ThemeColorSpec,
    val parts: List<PropPartSpec> = emptyList(),
    @SerialName("glow_radius_dp") val glowRadiusDp: Float = 0f,
    @SerialName("twinkle_motion") val twinkleMotion: MotionSpec? = null
)

@Serializable
data class FlybyMemberSpec(
    @SerialName("lag_t") val lagT: Float = 0f,
    @SerialName("offset_x_dp") val offsetXDp: Float = 0f,
    @SerialName("offset_y_dp") val offsetYDp: Float = 0f,
    val scale: Float = 1f,
    @SerialName("flap_speed") val flapSpeed: Float = 0f,
    @SerialName("bob_dp") val bobDp: Float = 2f,
    @SerialName("bob_speed") val bobSpeed: Float = 4f,
    val phase: Float = 0f
)

@Serializable
data class FloatRangeSpec(
    val min: Float,
    val max: Float
)

@Serializable
enum class ParticleSpawnMode {
    @SerialName("top") TOP,
    @SerialName("bottom") BOTTOM,
    @SerialName("ambient") AMBIENT,
    @SerialName("burst_center") BURST_CENTER
}

@Serializable
data class AmbientOrbSpec(
    @SerialName("x_ratio") val xRatio: Float = 0.5f,
    @SerialName("y_ratio") val yRatio: Float = 0.1f,
    @SerialName("radius_ratio") val radiusRatio: Float = 0.65f,
    val color: ThemeColorSpec,
    @SerialName("drift_x_ratio") val driftXRatio: Float = 0.04f,
    @SerialName("drift_y_ratio") val driftYRatio: Float = 0.02f,
    @SerialName("drift_speed") val driftSpeed: Float = 0.22f,
    @SerialName("pulse_min") val pulseMin: Float = 0.72f,
    @SerialName("pulse_max") val pulseMax: Float = 1.0f,
    @SerialName("pulse_speed") val pulseSpeed: Float = 0.35f,
    val phase: Float = 0f
)

@Serializable
sealed interface SceneLayerSpec {
    val plane: LayerPlane
}

@Serializable
@SerialName("ambient_glow")
data class AmbientGlowLayer(
    val id: String,
    override val plane: LayerPlane = LayerPlane.BACKGROUND,
    @SerialName("requires_animation") val requiresAnimation: Boolean = false,
    val orbs: List<AmbientOrbSpec> = emptyList()
) : SceneLayerSpec

@Serializable
@SerialName("flyby")
data class ScheduledFlybyLayer(
    val id: String,
    override val plane: LayerPlane = LayerPlane.BACKGROUND,
    val anchor: LayerAnchor = LayerAnchor.FULL_SCREEN,
    @SerialName("height_dp") val heightDp: Float? = null,
    @SerialName("requires_animation") val requiresAnimation: Boolean = true,
    val path: CurveSpec? = null,
    @SerialName("randomize_per_cycle") val randomizePerCycle: Boolean = false,
    val seed: Long = 2026L,
    @SerialName("y_min_ratio") val yMinRatio: Float = 0.10f,
    @SerialName("y_max_ratio") val yMaxRatio: Float = 0.78f,
    @SerialName("max_slope_ratio") val maxSlopeRatio: Float = 0.22f,
    @SerialName("arc_amplitude_ratio") val arcAmplitudeRatio: Float = 0.12f,
    @SerialName("allow_reverse") val allowReverse: Boolean = true,
    @SerialName("min_gap_seconds") val minGapSeconds: Float = 10f,
    @SerialName("max_gap_seconds") val maxGapSeconds: Float = 24f,
    @SerialName("period_seconds") val periodSeconds: Float = 20f,
    @SerialName("duration_seconds") val durationSeconds: Float = 4.8f,
    @SerialName("initial_delay_seconds") val initialDelaySeconds: Float = 1.2f,
    @SerialName("auto_orient") val autoOrient: Boolean = false,
    @SerialName("auto_flip_x") val autoFlipX: Boolean = false,
    @SerialName("bank_amplitude_deg") val bankAmplitudeDeg: Float = 3f,
    val members: List<FlybyMemberSpec> = listOf(FlybyMemberSpec()),
    val shape: VectorShapeSpec? = null,
    val color: ThemeColorSpec? = null,
    val parts: List<PropPartSpec> = emptyList(),
    @SerialName("glow_radius_dp") val glowRadiusDp: Float = 0f,
    @SerialName("trail_count") val trailCount: Int = 0,
    @SerialName("trail_color") val trailColor: ThemeColorSpec? = null,
    @SerialName("trail_spacing") val trailSpacing: Float = 0.025f
) : SceneLayerSpec

@Serializable
@SerialName("vector_curve")
data class VectorCurveLayer(
    val id: String,
    override val plane: LayerPlane = LayerPlane.FOREGROUND,
    val anchor: LayerAnchor = LayerAnchor.TOP_INSET,
    @SerialName("height_dp") val heightDp: Float? = null,
    @SerialName("tile_width_dp") val tileWidthDp: Float? = null,
    @SerialName("requires_animation") val requiresAnimation: Boolean = false,
    val curves: List<CurveSpec> = emptyList(),
    val attachments: List<CurveAttachmentSpec> = emptyList(),
    val actors: List<AnchoredActorSpec> = emptyList()
) : SceneLayerSpec

@Serializable
@SerialName("particle_emitter")
data class ParticleEmitterLayer(
    val id: String,
    override val plane: LayerPlane = LayerPlane.FOREGROUND,
    val count: Int = 30,
    val seed: Long = 2026L,
    @SerialName("requires_animation") val requiresAnimation: Boolean = true,
    @SerialName("spawn_mode") val spawnMode: ParticleSpawnMode = ParticleSpawnMode.TOP,
    val shape: VectorShapeSpec = VectorShapeSpec(kind = VectorShapeKind.CIRCLE, widthDp = 4f, heightDp = 4f),
    @SerialName("radial_soft_edge") val radialSoftEdge: Boolean = false,
    @SerialName("size_dp") val sizeDp: FloatRangeSpec = FloatRangeSpec(2f, 5f),
    val alpha: FloatRangeSpec = FloatRangeSpec(0.3f, 0.8f),
    @SerialName("fall_speed") val fallSpeed: FloatRangeSpec = FloatRangeSpec(0.02f, 0.05f),
    @SerialName("sway_amplitude_dp") val swayAmplitudeDp: FloatRangeSpec = FloatRangeSpec(4f, 12f),
    @SerialName("sway_speed") val swaySpeed: FloatRangeSpec = FloatRangeSpec(0.3f, 0.9f),
    @SerialName("spin_deg_per_sec") val spinDegPerSec: FloatRangeSpec = FloatRangeSpec(0f, 0f),
    @SerialName("twinkle_speed") val twinkleSpeed: FloatRangeSpec = FloatRangeSpec(0f, 0f),
    @SerialName("edge_fade_ratio") val edgeFadeRatio: Float = 0.08f,
    val palette: List<ThemeColorSpec> = listOf(ThemeColorSpec(light = "#7CB9E8", dark = "#FFFFFF"))
) : SceneLayerSpec
