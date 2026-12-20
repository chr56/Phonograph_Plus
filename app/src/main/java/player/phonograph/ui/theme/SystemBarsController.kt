/*
 *  Copyright (c) 2024~2026 chr_56
 */

@file:SuppressLint("ObsoleteSdkInt")

package player.phonograph.ui.theme

import util.theme.color.isColorLight
import androidx.annotation.ColorInt
import androidx.annotation.RequiresApi
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Build.VERSION.SDK_INT
import android.view.View
import android.view.Window
import android.view.WindowManager

/////////////////////////////////////////////////


interface SystemBarsController {
    /**
     * SystemBar backgrounds should be drawn by app itself.
     */
    val appManagedSystemBarBackgrounds: Boolean  get() = false

    /**
     * set up windows and cutoff behavior to enable Edge-To-Edge.
     */
    fun enableEdgeToEdge(window: Window, view: View)

    /**
     * Update system-bars behaviors and colors
     * @param statusBarColor new status bar color to be applied
     * @param navigationBarColor new navigation bar color to be applied
     * @param nightMode current night mode (dark color scheme)
     */
    fun updateSystemBars(
        window: Window, view: View,
        @ColorInt statusBarColor: Int, @ColorInt navigationBarColor: Int, nightMode: Boolean,
    )

}

fun createSystemBarsController(force: Boolean): SystemBarsController {
    if (SDK_INT < 21) return SystemBarsControllerBase()

    val controller = when {
        SDK_INT >= 30 -> SystemBarsControllerApi30()
        SDK_INT >= 29 -> SystemBarsControllerApi29()
        SDK_INT >= 28 -> SystemBarsControllerApi28()
        SDK_INT >= 26 -> SystemBarsControllerApi26()
        SDK_INT >= 23 -> SystemBarsControllerApi23()
        else          -> SystemBarsControllerApi21()
    }

    return if (force || SDK_INT >= 35) {
        SystemBarsControllerEdgeToEdge(controller)
    } else {
        controller
    }
}

open class SystemBarsControllerBase : SystemBarsController {
    override fun enableEdgeToEdge(window: Window, view: View) {}

    override fun updateSystemBars(
        window: Window, view: View,
        statusBarColor: Int, navigationBarColor: Int, nightMode: Boolean,
    ) {
    }


    /**
     * Make window fit system windows, so that it can draw behind system-bars, enable edge to edge.
     */
    protected fun stretchToEdge(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    /**
     * determine to enable light foreground by color and nightMode
     */
    protected fun shouldEnableLightForeground(@ColorInt color: Int, nightMode: Boolean): Boolean =
        if (Color.alpha(color) <= 80) { // translucent: base on background
            !nightMode
        } else { // colored
            isColorLight(color)
        }
}

@RequiresApi(21)
open class SystemBarsControllerApi21 : SystemBarsControllerBase() {
    override fun enableEdgeToEdge(window: Window, view: View) {
        stretchToEdge(window)
    }

    @Suppress("DEPRECATION")
    override fun updateSystemBars(
        window: Window,
        view: View,
        statusBarColor: Int,
        navigationBarColor: Int,
        nightMode: Boolean,
    ) {
        window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
    }
}

@RequiresApi(23)
open class SystemBarsControllerApi23 : SystemBarsControllerApi21() {
    override fun enableEdgeToEdge(window: Window, view: View) {
        stretchToEdge(window)
    }

    @Suppress("DEPRECATION")
    override fun updateSystemBars(
        window: Window, view: View,
        statusBarColor: Int, navigationBarColor: Int,
        nightMode: Boolean,
    ) {
        window.statusBarColor = statusBarColor
        window.navigationBarColor = if (nightMode) darkSystemBarScrim else navigationBarColorLight
        WindowInsetsControllerCompat(window, view).run {
            isAppearanceLightStatusBars = shouldEnableLightForeground(statusBarColor, nightMode)
        }
    }

}

@RequiresApi(26)
open class SystemBarsControllerApi26 : SystemBarsControllerApi23() {

    @Suppress("DEPRECATION")
    override fun updateSystemBars(
        window: Window, view: View,
        statusBarColor: Int, navigationBarColor: Int,
        nightMode: Boolean,
    ) {
        window.statusBarColor = statusBarColor
        window.navigationBarColor = navigationBarColor
        WindowInsetsControllerCompat(window, view).run {
            isAppearanceLightStatusBars = shouldEnableLightForeground(statusBarColor, nightMode)
            isAppearanceLightNavigationBars = shouldEnableLightForeground(navigationBarColor, nightMode)
        }
    }
}

@RequiresApi(28)
open class SystemBarsControllerApi28 : SystemBarsControllerApi26() {
    override fun enableEdgeToEdge(window: Window, view: View) {
        stretchToEdge(window)
        window.attributes.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}

@RequiresApi(29)
open class SystemBarsControllerApi29 : SystemBarsControllerApi28() {

    @Suppress("DEPRECATION")
    override fun updateSystemBars(
        window: Window, view: View,
        statusBarColor: Int, navigationBarColor: Int,
        nightMode: Boolean,
    ) {
        window.statusBarColor = statusBarColor
        window.navigationBarColor = navigationBarColor

        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false

        WindowInsetsControllerCompat(window, view).run {
            isAppearanceLightStatusBars = shouldEnableLightForeground(statusBarColor, nightMode)
            isAppearanceLightNavigationBars = shouldEnableLightForeground(navigationBarColor, nightMode)
        }
    }

}

@RequiresApi(30)
open class SystemBarsControllerApi30 : SystemBarsControllerApi29() {
    override fun enableEdgeToEdge(window: Window, view: View) {
        stretchToEdge(window)
        window.attributes.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
}

@RequiresApi(21)
open class SystemBarsControllerEdgeToEdge(
    private val delegate: SystemBarsController,
) : SystemBarsControllerBase() {
    override val appManagedSystemBarBackgrounds = true

    @Suppress("DEPRECATION")
    override fun enableEdgeToEdge(window: Window, view: View) {
        delegate.enableEdgeToEdge(window, view)

        // Keep a dark scrim where the system only supports white icons.
        window.statusBarColor = if (SDK_INT >= 23) Color.TRANSPARENT else darkSystemBarScrim
        window.navigationBarColor = if (SDK_INT >= 26) Color.TRANSPARENT else darkSystemBarScrim

        if (SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
    }

    override fun updateSystemBars(
        window: Window, view: View,
        statusBarColor: Int, navigationBarColor: Int,
        nightMode: Boolean,
    ) {
        WindowInsetsControllerCompat(window, view).run {
            isAppearanceLightStatusBars = shouldEnableLightForeground(statusBarColor, nightMode)
            isAppearanceLightNavigationBars = shouldEnableLightForeground(navigationBarColor, nightMode)
        }
    }
}
