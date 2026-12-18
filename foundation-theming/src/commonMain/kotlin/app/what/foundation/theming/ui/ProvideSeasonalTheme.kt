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
import app.what.foundation.theming.model.SeasonalThemeSpec

@Immutable
data class SeasonalThemeState(
    val activeTheme: SeasonalThemeSpec? = null,
    val enabled: Boolean = true,
    val animated: Boolean = true
) {
    val isVisible: Boolean get() = activeTheme != null && enabled
}

val LocalSeasonalThemeState = compositionLocalOf { SeasonalThemeState() }

@Composable
fun rememberSeasonalThemeState(): SeasonalThemeState = LocalSeasonalThemeState.current

/**
 * Единая корневая обёртка для всей экосистемы:
 * синхронизирует локальные и удалённые Canvas-конфиги и рисует активную сцену поверх приложения
 * без перехвата нажатий.
 */
@Composable
fun ProvideSeasonalTheme(
    manager: SeasonalThemeManager,
    appContext: SeasonalThemeAppContext,
    enabled: Boolean = true,
    animated: Boolean = true,
    overlayZIndex: Float = 50f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val activeTheme by manager.activeTheme.collectAsState()

    LaunchedEffect(manager, appContext) {
        manager.resolveCached(appContext)
        manager.sync(appContext)
    }

    val state = SeasonalThemeState(
        activeTheme = activeTheme,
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
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(overlayZIndex)
                )
            }
        }
    }
}
