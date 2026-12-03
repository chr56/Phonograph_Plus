package player.phonograph.foundation.intro

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class IntroPagerAdapter(
    activity: FragmentActivity,
) : FragmentStateAdapter(activity) {

    private val slides = mutableListOf<Fragment>()

    val size: Int get() = slides.size

    operator fun get(position: Int): Fragment = slides[position]

    fun add(fragment: Fragment) {
        slides += fragment
        notifyItemInserted(slides.lastIndex)
    }

    override fun getItemCount(): Int = slides.size

    override fun createFragment(position: Int): Fragment = slides[position]
}
