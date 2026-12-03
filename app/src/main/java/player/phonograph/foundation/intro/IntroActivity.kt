package player.phonograph.foundation.intro

import android.animation.ArgbEvaluator
import android.graphics.Color
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.annotation.ColorInt
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import player.phonograph.R
import kotlin.math.abs

open class IntroActivity : AppCompatActivity() {

    protected var isWizardMode: Boolean = false
        set(value) {
            field = value
            if (::previousButton.isInitialized) updateNavigation(viewPager.currentItem)
        }

    protected var isColorTransitionsEnabled: Boolean = false

    private lateinit var root: ViewGroup
    private lateinit var viewPager: ViewPager2
    private lateinit var navigation: LinearLayout
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button
    private lateinit var doneButton: Button
    private lateinit var indicator: LinearLayout
    private lateinit var adapter: IntroPagerAdapter

    private var currentPosition = 0
    private var applyingPageChange = false
    private var initialized = false
    private var forwardAuthorized = false
    private var navigationPaddingLeft = 0
    private var navigationPaddingTop = 0
    private var navigationPaddingRight = 0
    private var navigationPaddingBottom = 0
    private var pagerPaddingLeft = 0
    private var pagerPaddingTop = 0
    private var pagerPaddingRight = 0
    private var pagerPaddingBottom = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        super.onCreate(savedInstanceState)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContentView(R.layout.activity_intro)

        root = findViewById(R.id.intro_root)
        viewPager = findViewById(R.id.intro_pager)
        navigation = findViewById(R.id.intro_navigation)
        previousButton = findViewById(R.id.intro_previous)
        nextButton = findViewById(R.id.intro_next)
        doneButton = findViewById(R.id.intro_done)
        indicator = findViewById(R.id.intro_indicator)
        adapter = IntroPagerAdapter(this)
        viewPager.adapter = adapter
        installSwipeGuard()

        navigationPaddingLeft = navigation.paddingLeft
        navigationPaddingTop = navigation.paddingTop
        navigationPaddingRight = navigation.paddingRight
        navigationPaddingBottom = navigation.paddingBottom
        pagerPaddingLeft = viewPager.paddingLeft
        pagerPaddingTop = viewPager.paddingTop
        pagerPaddingRight = viewPager.paddingRight
        pagerPaddingBottom = viewPager.paddingBottom

        previousButton.setOnClickListener { moveToPreviousSlide() }
        nextButton.setOnClickListener { moveToNextSlide() }
        doneButton.setOnClickListener { finishIntro() }

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            viewPager.updatePadding(
                left = pagerPaddingLeft + safeInsets.left,
                top = pagerPaddingTop + safeInsets.top,
                right = pagerPaddingRight + safeInsets.right,
                bottom = pagerPaddingBottom,
            )
            navigation.updatePadding(
                left = navigationPaddingLeft + safeInsets.left,
                top = navigationPaddingTop,
                right = navigationPaddingRight + safeInsets.right,
                bottom = navigationPaddingBottom + safeInsets.bottom,
            )
            insets
        }

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageScrollStateChanged(state: Int) {
                if (state == ViewPager2.SCROLL_STATE_IDLE) forwardAuthorized = false
            }

            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
                if (isColorTransitionsEnabled) updateBackground(position, positionOffset)
            }

            override fun onPageSelected(position: Int) {
                if (applyingPageChange || !initialized || adapter.size == 0) return
                if (position > currentPosition && !forwardAuthorized && !canLeaveSlide(currentPosition)) {
                    applyingPageChange = true
                    viewPager.setCurrentItem(currentPosition, false)
                    applyingPageChange = false
                    return
                }
                forwardAuthorized = false
                currentPosition = position
                updateNavigation(position)
                updateBackground(position, 0f)
            }
        })

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewPager.currentItem > 0) moveToPreviousSlide() else onIntroCancelled()
            }
        })
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        currentPosition = viewPager.currentItem
        initialized = true
        updateNavigation(currentPosition)
        updateBackground(currentPosition, 0f)
    }

    protected fun addSlide(fragment: Fragment) {
        check(::adapter.isInitialized) { "addSlide must be called after super.onCreate" }
        adapter.add(fragment)
        rebuildIndicator()
        if (adapter.size == 1) updateNavigation(0)
    }

    protected open fun onIntroFinished() {
        finish()
    }

    protected open fun onIntroCancelled() {
        finish()
    }

    private fun moveToPreviousSlide() {
        if (viewPager.currentItem > 0) viewPager.currentItem -= 1
    }

    private fun moveToNextSlide() {
        if (!canLeaveSlide(viewPager.currentItem)) return
        if (viewPager.currentItem == adapter.size - 1) {
            onIntroFinished()
        } else {
            forwardAuthorized = true
            viewPager.currentItem += 1
        }
    }

    private fun finishIntro() {
        if (canLeaveSlide(viewPager.currentItem)) onIntroFinished()
    }

    private fun canLeaveSlide(position: Int): Boolean {
        val fragment = supportFragmentManager.findFragmentByTag("f$position") ?: return false
        val slide = fragment as? IntroSlidePolicy ?: return true
        if (slide.isPolicyRespected) return true
        slide.onPolicyRejected()
        return false
    }

    private fun installSwipeGuard() {
        val recyclerView = viewPager.getChildAt(0) as RecyclerView
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        recyclerView.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            private var initialX = 0f
            private var initialY = 0f
            private var blocked = false
            private var checked = false

            override fun onInterceptTouchEvent(recyclerView: RecyclerView, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = event.x
                        initialY = event.y
                        blocked = false
                        checked = false
                        forwardAuthorized = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (blocked) return true
                        val deltaX = event.x - initialX
                        val deltaY = event.y - initialY
                        val forward = if (viewPager.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
                            deltaX > 0
                        } else {
                            deltaX < 0
                        }
                        if (forward && !checked && abs(deltaX) > touchSlop && abs(deltaX) > abs(deltaY)) {
                            checked = true
                            blocked = !canLeaveSlide(currentPosition)
                            forwardAuthorized = !blocked
                        }
                    }
                }
                return blocked
            }
        })
    }

    private fun updateNavigation(position: Int) {
        if (!::previousButton.isInitialized || adapter.size == 0) return
        previousButton.visibility = if (isWizardMode && position > 0) View.VISIBLE else View.GONE
        val lastSlide = position == adapter.size - 1
        nextButton.visibility = if (lastSlide) View.GONE else View.VISIBLE
        doneButton.visibility = if (lastSlide) View.VISIBLE else View.GONE
        previousButton.isEnabled = position > 0
        rebuildIndicator(position)
    }

    private fun rebuildIndicator(selectedPosition: Int = currentPosition) {
        if (!::indicator.isInitialized) return
        indicator.removeAllViews()
        repeat(adapter.size) { position ->
            val dot = View(this).apply {
                val size = resources.getDimensionPixelSize(R.dimen.intro_indicator_size)
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = resources.getDimensionPixelSize(R.dimen.intro_indicator_spacing)
                    marginEnd = resources.getDimensionPixelSize(R.dimen.intro_indicator_spacing)
                }
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(if (position == selectedPosition) Color.WHITE else 0x66FFFFFF)
                }
            }
            indicator.addView(dot)
        }
    }

    private fun updateBackground(position: Int, offset: Float) {
        if (adapter.size == 0) return
        val current = backgroundColor(adapter.getOrNull(position)) ?: return
        val next = backgroundColor(adapter.getOrNull(position + 1)) ?: current
        @Suppress("UNCHECKED_CAST")
        val color = ArgbEvaluator().evaluate(offset, current, next) as Int
        root.setBackgroundColor(color)
    }

    @ColorInt
    private fun backgroundColor(fragment: Fragment?): Int? {
        val holder = fragment as? IntroSlideBackgroundColorHolder ?: return null
        return ContextCompat.getColor(this, holder.backgroundColorRes)
    }

    private fun IntroPagerAdapter.getOrNull(position: Int): Fragment? {
        if (position !in 0 until size) return null
        return this[position]
    }
}