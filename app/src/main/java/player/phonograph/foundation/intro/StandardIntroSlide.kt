package player.phonograph.foundation.intro

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import player.phonograph.R

class StandardIntroSlide : Fragment(), IntroSlideBackgroundColorHolder {

    override val backgroundColorRes: Int get() = requireArguments().getInt(BACKGROUND)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_standard_intro, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val arguments = requireArguments()
        val title = view.findViewById<TextView>(R.id.intro_slide_title)
        val titleRes = arguments.getInt(TITLE)
        if (titleRes == 0) title.visibility = View.GONE else title.setText(titleRes)
        view.findViewById<TextView>(R.id.intro_slide_description).setText(arguments.getInt(DESCRIPTION))
        view.findViewById<ImageView>(R.id.intro_slide_image).setImageResource(arguments.getInt(IMAGE))
    }

    companion object {
        private const val TITLE = "title"
        private const val DESCRIPTION = "description"
        private const val IMAGE = "image"
        private const val BACKGROUND = "background"

        fun newInstance(
            @StringRes title: Int = 0,
            @StringRes description: Int,
            @DrawableRes image: Int,
            @ColorRes background: Int,
        ): StandardIntroSlide = StandardIntroSlide().apply {
            arguments = Bundle().apply {
                putInt(TITLE, title)
                putInt(DESCRIPTION, description)
                putInt(IMAGE, image)
                putInt(BACKGROUND, background)
            }
        }
    }
}