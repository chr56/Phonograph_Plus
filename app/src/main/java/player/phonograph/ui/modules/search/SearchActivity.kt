/*
 *  Copyright (c) 2022~2023 chr_56
 */

package player.phonograph.ui.modules.search

import lib.activityresultcontract.registerActivityResultLauncherDelegate
import lib.storage.launcher.CreateFileStorageAccessDelegate
import lib.storage.launcher.ICreateFileStorageAccessible
import lib.storage.launcher.IOpenDirStorageAccessible
import lib.storage.launcher.IOpenFileStorageAccessible
import lib.storage.launcher.OpenDirStorageAccessDelegate
import lib.storage.launcher.OpenFileStorageAccessDelegate
import player.phonograph.R
import player.phonograph.databinding.ActivitySearchBinding
import player.phonograph.ui.modules.panel.AbsSlidingMusicPanelActivity
import player.phonograph.ui.modules.search.fragment.SearchFragment
import player.phonograph.ui.theme.ThemeSettingsDelegate.primaryColor
import util.theme.color.darkenColor
import androidx.fragment.app.commit
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View

class SearchActivity : AbsSlidingMusicPanelActivity(), SearchFragment.Host,
                       ICreateFileStorageAccessible, IOpenFileStorageAccessible, IOpenDirStorageAccessible {

    companion object {
        private const val EXTRA_PAGE = "page"
        fun launchingIntent(context: Context, page: String? = null): Intent =
            Intent(context, SearchActivity::class.java).apply {
                this.putExtra(EXTRA_PAGE, page)
            }
    }

    override val createFileStorageAccessDelegate: CreateFileStorageAccessDelegate = CreateFileStorageAccessDelegate()
    override val openFileStorageAccessDelegate: OpenFileStorageAccessDelegate = OpenFileStorageAccessDelegate()
    override val openDirStorageAccessDelegate: OpenDirStorageAccessDelegate = OpenDirStorageAccessDelegate()

    override fun onCreate(savedInstanceState: Bundle?) {
        registerActivityResultLauncherDelegate(
            createFileStorageAccessDelegate,
            openFileStorageAccessDelegate,
            openDirStorageAccessDelegate,
        )

        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                add(
                    R.id.fragment_container,
                    SearchFragment.newInstance(intent.getStringExtra(EXTRA_PAGE))
                )
            }
        }

        updateSystemBarsColor(darkenColor(primaryColor()), Color.TRANSPARENT)
    }

    override fun createContentView(): View = wrapSlidingMusicPanel(ActivitySearchBinding.inflate(layoutInflater).root)

    override fun onNavigateBack() {
        if (!isTaskRoot) onBackPressedDispatcher.onBackPressed()
    }

    override fun onSearchDismissed() {
        onBackPressedDispatcher.onBackPressed()
    }
}
