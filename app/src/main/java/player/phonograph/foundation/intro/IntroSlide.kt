package player.phonograph.foundation.intro

import androidx.annotation.ColorRes

interface IntroSlidePolicy {
    val isPolicyRespected: Boolean
    fun onPolicyRejected()
}

interface IntroSlideBackgroundColorHolder {
    @get:ColorRes
    val backgroundColorRes: Int
}
