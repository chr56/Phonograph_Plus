package player.phonograph.ui.modules.auxiliary

import player.phonograph.ui.modules.main.MainActivity
import player.phonograph.ui.modules.panel.AbsSlidingMusicPanelActivity
import androidx.lifecycle.lifecycleScope
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.launch

/**
 * Intermedia activity for asking to expand the Sliding Music Panel
 */
@SuppressLint("CustomSplashScreen") // thank you, but this is not a real launching splash screen
class NotificationSplashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        OnActivityResumedCallback(taskId).registerSelf(application)

        if (isTaskRoot) {
            startActivity(MainActivity.launchingIntent(this))
        }

        finish()
    }

    private class OnActivityResumedCallback(private val taskId: Int) : Application.ActivityLifecycleCallbacks {

        private val handler = Handler(Looper.getMainLooper())
        private lateinit var application: Application

        private val timeoutRunnable = Runnable { unregisterSelf() }

        fun registerSelf(application: Application) {
            this.application = application
            application.registerActivityLifecycleCallbacks(this)
            handler.postDelayed(timeoutRunnable, CALLBACK_TIMEOUT_MS)
        }

        private fun unregisterSelf() {
            handler.removeCallbacks(timeoutRunnable)
            application.unregisterActivityLifecycleCallbacks(this)
        }

        override fun onActivityResumed(activity: Activity) {
            if (activity is NotificationSplashActivity) return
            if (activity.taskId != taskId) return

            unregisterSelf()

            if (activity is AbsSlidingMusicPanelActivity) {
                activity.lifecycleScope.launch {
                    activity.panelViewModel.expandPanel()
                }
            }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}
        override fun onActivityStopped(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}

        private companion object {
            const val CALLBACK_TIMEOUT_MS = 5_000L
        }
    }

    companion object {
        fun launchingIntent(context: Context, flags: Int): Intent =
            Intent(context, NotificationSplashActivity::class.java).apply {
                this.flags = flags
            }
    }
}
