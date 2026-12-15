/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.upgrade

import player.phonograph.foundation.compat.parcelable
import player.phonograph.model.version.VersionCatalog
import player.phonograph.ui.compose.ComposeViewDialogFragment
import androidx.compose.runtime.Composable
import android.os.Bundle

class UpgradeInfoDialog : ComposeViewDialogFragment() {

    private lateinit var versionCatalog: VersionCatalog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        versionCatalog = requireArguments().parcelable(VERSION_CATALOG)
            ?: throw IllegalStateException("VersionCatalog non-exist")
    }

    @Composable
    override fun Content() {
        UpgradeDialogContent(versionCatalog, ::dismiss)
    }

    companion object {

        private const val VERSION_CATALOG = "VERSION_CATALOG"
        fun create(versionCatalog: VersionCatalog): UpgradeInfoDialog =
            UpgradeInfoDialog().apply {
                arguments = Bundle().also {
                    it.putParcelable(VERSION_CATALOG, versionCatalog)
                }
            }

    }

}