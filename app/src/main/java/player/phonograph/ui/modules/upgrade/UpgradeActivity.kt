/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.upgrade

import player.phonograph.foundation.compat.parcelableExtra
import player.phonograph.model.version.VersionCatalog
import player.phonograph.ui.basis.DialogActivity
import player.phonograph.ui.compose.PhonographTheme
import androidx.activity.compose.setContent
import android.content.Context
import android.content.Intent
import android.os.Bundle

class UpgradeActivity : DialogActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val versionCatalog = intent.parcelableExtra<VersionCatalog>(VERSION_CATALOG)
        if (versionCatalog == null) {
            finish()
            return
        }

        setContent {
            PhonographTheme {
                UpgradeDialogContent(versionCatalog, ::finish)
            }
        }
    }

    companion object {

        private const val VERSION_CATALOG = "VERSION_CATALOG"

        fun launchingIntent(context: Context, versionCatalog: VersionCatalog): Intent =
            Intent(context, UpgradeActivity::class.java).putExtra(VERSION_CATALOG, versionCatalog)

        fun notificationIntent(context: Context, versionCatalog: VersionCatalog): Intent =
            launchingIntent(context, versionCatalog).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

    }

}


