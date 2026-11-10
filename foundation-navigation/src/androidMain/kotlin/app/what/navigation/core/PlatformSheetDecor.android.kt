package app.what.navigation.core

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import android.view.ViewParent
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

@Composable
actual fun PlatformSheetDecor() {
    val view = LocalView.current
    SideEffect {
        var current: Any? = view
        var window: Window? = null
        while (current != null) {
            if (current is DialogWindowProvider) {
                window = current.window
                break
            }
            current = (current as? ViewParent)?.parent
        }
        if (window == null) {
            var context = view.context
            while (context is ContextWrapper) {
                if (context is Activity) {
                    window = context.window
                    break
                }
                context = context.baseContext
            }
        }
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
        }
    }
}
