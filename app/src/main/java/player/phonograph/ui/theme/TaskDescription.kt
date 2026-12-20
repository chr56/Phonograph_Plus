/*
 *  Copyright (c) 2024~2026 chr_56
 */

package player.phonograph.ui.theme

import player.phonograph.foundation.compat.buildTaskDescription
import util.theme.color.stripAlpha
import androidx.annotation.ColorInt
import android.app.Activity

fun updateTaskDescriptionColor(activity: Activity, @ColorInt color: Int) {
    activity.setTaskDescription(
        buildTaskDescription(stripAlpha(color), activity.title.toString())
    )
}
