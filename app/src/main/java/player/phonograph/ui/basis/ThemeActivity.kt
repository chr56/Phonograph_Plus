/*
 * Copyright (c) 2022~2024 chr_56 & Abou Zeid (kabouzeid) (original author)
 */

package player.phonograph.ui.basis

import player.phonograph.R
import player.phonograph.ui.theme.SystemBarsControllerDelegate
import player.phonograph.ui.theme.ThemeSettingsDelegate
import player.phonograph.ui.theme.updateTaskDescriptionColor
import player.phonograph.ui.views.StatusBarView
import util.theme.color.darkenColor
import androidx.annotation.ColorInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * An abstract class providing material activity (no toolbar)
 * @author Karim Abou Zeid (kabouzeid)
 */
abstract class ThemeActivity : MultiLanguageActivity() {
    private var createTime: Long = -1

    private var statusBarView: StatusBarView? = null
    private var appManagedSystemBarBackgrounds = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        createTime = System.currentTimeMillis()

        // theme
        setTheme(ThemeSettingsDelegate.styleRes())

        SystemBarsControllerDelegate.enableEdgeToEdge(this)
        appManagedSystemBarBackgrounds = SystemBarsControllerDelegate.appManagedSystemBarBackgrounds(this)

        updateTaskDescriptionColor(this, color = darkenColor(ThemeSettingsDelegate.primaryColor()))

        observeTheme()
    }

    override fun onContentChanged() {
        super.onContentChanged()

        statusBarView = findViewById(R.id.status_bar)
    }

    /**
     * Call for theme colors are changes
     */
    protected fun updateSystemBarsColor(@ColorInt statusBarColor: Int, @ColorInt navigationBarColor: Int) {
        SystemBarsControllerDelegate.updateSystemBarsColor(
            this, statusBarColor, navigationBarColor,
        )

        if (appManagedSystemBarBackgrounds) {
            onSystemBarsColorChanged(statusBarColor, navigationBarColor)
        }
    }

    protected open fun onSystemBarsColorChanged(@ColorInt statusBarColor: Int, @ColorInt navigationBarColor: Int) {
        statusBarView?.setBackgroundColor(statusBarColor)
    }

    private fun observeTheme() {
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.CREATED) {
                ThemeSettingsDelegate.styleRes.distinctUntilChanged().drop(1).collect { id ->
                    setTheme(id)
                    requireRecreate()
                }
            }
        }
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.CREATED) {
                ThemeSettingsDelegate.primaryColor.distinctUntilChanged().drop(1).collect { id ->
                    delay(500)
                    requireRecreate()
                }
            }
        }
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.CREATED) {
                ThemeSettingsDelegate.accentColor.distinctUntilChanged().drop(1).collect { id ->
                    delay(500)
                    requireRecreate()
                }
            }
        }
        lifecycleScope.launch(Dispatchers.IO) {
            recreateEffect.collect {
                lifecycle.withResumed {
                    Handler(Looper.getMainLooper()).post { recreate() }
                }
            }
        }
    }

    private val recreateEffect: MutableSharedFlow<Unit> = MutableSharedFlow()
    protected suspend fun requireRecreate() {
        recreateEffect.emit(Unit)
    }

}
