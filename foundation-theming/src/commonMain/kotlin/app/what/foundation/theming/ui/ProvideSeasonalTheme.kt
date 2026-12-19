package app.what.foundation.theming.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import app.what.foundation.theming.client.SeasonalThemeAppContext
import app.what.foundation.theming.client.SeasonalThemeManager
import app.what.foundation.theming.model.LayerPlane
import app.what.foundation.theming.model.SeasonalThemeSpec
import kotlinx.coroutines.CancellationException

@Immutable
data class SeasonalThemeState(
    val activeTheme: SeasonalThemeSpec? = null,
    val availableThemes: List<SeasonalThemeSpec> = emptyList(),
    val enabled: Boolean = true,
    val animated: Boolean = true
) {
    val isVisible: Boolean get() = activeTheme != null && enabled
}

val LocalSeasonalThemeState = compositionLocalOf { SeasonalThemeState() }

@Composable
fun rememberSeasonalThemeState(): SeasonalThemeState = LocalSeasonalThemeState.current

/**
 * Фоновые слои активной сезонной темы (`LayerPlane.BACKGROUND`) —
 * размещаются прямо над системным фоном приложения и строго ПОД карточками, кнопками и текстом.
 */
@Composable
fun SeasonalThemeBackground(modifier: Modifier = Modifier) {
    val state = rememberSeasonalThemeState()
    val theme = state.activeTheme ?: return
    if (!state.enabled) return
    if (theme.scene.layers.none { it.plane == LayerPlane.BACKGROUND }) return
    CanvasSceneRenderer(
        scene = theme.scene,
        animated = state.animated,
        planeFilter = LayerPlane.BACKGROUND,
        modifier = modifier.fillMaxSize()
    )
}

/**
 * Единая корневая обёртка для всей экосистемы:
 * синхронизирует локальные и удалённые Canvas-конфиги и рисует активные foreground-слои поверх приложения
 * без перехвата нажатий.
 */
@Composable
fun ProvideSeasonalTheme(
    manager: SeasonalThemeManager,
    appContext: SeasonalThemeAppContext,
    enabled: Boolean = true,
    animated: Boolean = true,
    overrideThemeId: String? = null,
    overlayZIndex: Float = 50f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val activeTheme by manager.activeTheme.collectAsState()
    val availableThemes by manager.availableThemes.collectAsState()

    LaunchedEffect(manager, appContext, overrideThemeId) {
        try {
            manager.setThemeOverride(overrideThemeId, appContext)
            manager.resolveCached(appContext)
            manager.sync(appContext)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
        }
    }

    val state = SeasonalThemeState(
        activeTheme = activeTheme,
        availableThemes = availableThemes,
        enabled = enabled,
        animated = animated
    )

    CompositionLocalProvider(LocalSeasonalThemeState provides state) {
        Box(modifier = modifier.fillMaxSize()) {
            content()

            val theme = activeTheme
            if (theme != null && enabled) {
                CanvasSceneRenderer(
                    scene = theme.scene,
                    animated = animated,
                    planeFilter = LayerPlane.FOREGROUND,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(overlayZIndex)
                )
            }
        }
    }
}
