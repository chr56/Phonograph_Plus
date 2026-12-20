/*
 *  Copyright (c) 2024~2026 chr_56
 */

package player.phonograph.ui.theme

import player.phonograph.settings.Keys
import player.phonograph.settings.Settings
import androidx.annotation.ColorInt
import android.app.Activity

object SystemBarsControllerDelegate {

    fun enableEdgeToEdge(activity: Activity) {
        controller(activity).enableEdgeToEdge(activity.window, activity.window.decorView)
    }

    fun appManagedSystemBarBackgrounds(activity: Activity): Boolean =
        controller(activity).appManagedSystemBarBackgrounds

    fun updateSystemBarsColor(
        activity: Activity,
        @ColorInt statusBarColor: Int,
        @ColorInt navigationBarColor: Int,
        nightMode: Boolean = ThemeSettingsDelegate.isNightTheme(activity.resources),
    ) {
        controller(activity).updateSystemBars(
            activity.window,
            activity.window.decorView,
            statusBarColor,
            navigationBarColor,
            nightMode
        )
    }

    private var systemBarsController: SystemBarsController? = null

    private fun controller(activity: Activity): SystemBarsController {
        return systemBarsController ?: synchronized(this) {
            createSystemBarsController(
                force = Settings(activity)[Keys.forceEnableEdgeToEdge].data
            ).also { systemBarsController = it }
        }
    }
}
