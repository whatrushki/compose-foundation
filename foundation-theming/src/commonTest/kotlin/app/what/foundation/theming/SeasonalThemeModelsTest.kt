package app.what.foundation.theming

import app.what.foundation.theming.client.SeasonalThemeManager
import app.what.foundation.theming.model.MotionSpec
import app.what.foundation.theming.model.MotionWaveform
import app.what.foundation.theming.model.RecurringDateWindow
import app.what.foundation.theming.model.SeasonalThemeFeed
import app.what.foundation.theming.model.SeasonalThemeJson
import app.what.foundation.theming.model.evaluateMotion
import app.what.foundation.theming.presets.BuiltinSeasonalPresets
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeasonalThemeModelsTest {
    @Test
    fun roundTripSerializeBuiltinThemes() {
        val feed = SeasonalThemeFeed(
            schemaVersion = 1,
            updatedAt = "2026-12-18T12:00:00Z",
            themes = BuiltinSeasonalPresets.defaults()
        )
        val json = SeasonalThemeJson.encodeToString(SeasonalThemeFeed.serializer(), feed)
        val decoded = SeasonalThemeJson.decodeFromString(SeasonalThemeFeed.serializer(), json)
        assertEquals(2, decoded.themes.size)
        assertEquals("christmas_new_year", decoded.themes[0].id)
        assertEquals("halloween", decoded.themes[1].id)
        assertEquals("santa_hat", decoded.themes[0].accessories["headwear"]?.id)
        assertEquals("witch_hat", decoded.themes[1].accessories["headwear"]?.id)
    }

    @Test
    fun recurringWindowHandlesYearWrap() {
        val window = RecurringDateWindow(12, 1, 1, 10)
        assertTrue(window.matches(LocalDate(2026, 12, 1)))
        assertTrue(window.matches(LocalDate(2026, 12, 31)))
        assertTrue(window.matches(LocalDate(2027, 1, 5)))
        assertTrue(window.matches(LocalDate(2027, 1, 10)))
        assertFalse(window.matches(LocalDate(2027, 1, 11)))
        assertFalse(window.matches(LocalDate(2026, 11, 30)))
    }

    @Test
    fun pingPongMotionEvaluatesWithinBounds() {
        val motion = MotionSpec(
            waveform = MotionWaveform.PING_PONG,
            min = 10f,
            max = 50f,
            speed = 0.5f,
            holdEndsRatio = 0.1f
        )
        val atZero = evaluateMotion(0f, motion, animated = true)
        val atPeak = evaluateMotion(2.0f, motion, animated = true)
        assertTrue(atZero in 10f..50f)
        assertEquals(50f, atPeak, 0.01f)
    }

    @Test
    fun mergeThemesRespectsRevisionPrecedence() {
        val local = BuiltinSeasonalPresets.halloweenSample()
        val staleRemote = local.copy(title = "Old Remote", revision = 0)
        val mergedStale = SeasonalThemeManager.mergeThemes(mapOf(local.id to local), listOf(staleRemote))
        assertEquals(local.title, mergedStale[local.id]?.title)

        val newerRemote = local.copy(title = "New Remote", revision = local.revision + 1)
        val mergedNewer = SeasonalThemeManager.mergeThemes(mapOf(local.id to local), listOf(newerRemote))
        assertEquals("New Remote", mergedNewer[local.id]?.title)
    }

    @Test
    fun flybyAndMultiPartPropsSerializeCleanly() {
        val halloween = BuiltinSeasonalPresets.halloweenSample()
        val christmas = BuiltinSeasonalPresets.christmasNewYear()
        assertTrue(halloween.scene.layers.any { it is app.what.foundation.theming.model.ScheduledFlybyLayer })
        assertTrue(christmas.scene.layers.any { it is app.what.foundation.theming.model.ScheduledFlybyLayer })

        val encoded = SeasonalThemeJson.encodeToString(
            SeasonalThemeFeed.serializer(),
            SeasonalThemeFeed(schemaVersion = 1, updatedAt = "2026-12-19T12:00:00Z", themes = BuiltinSeasonalPresets.defaults())
        )
        val decoded = SeasonalThemeJson.decodeFromString(SeasonalThemeFeed.serializer(), encoded)
        assertEquals(2, decoded.themes.size)
        assertEquals(9, decoded.themes[0].revision)
        assertEquals(7, decoded.themes[1].revision)
    }
}
