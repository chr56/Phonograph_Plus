/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.search.fragment

import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import player.phonograph.R
import player.phonograph.databinding.FragmentSearchBinding
import player.phonograph.databinding.PopupWindowSearchBinding
import player.phonograph.mechanism.event.EventHub
import player.phonograph.settings.Keys
import player.phonograph.settings.Settings
import player.phonograph.ui.modules.popup.OptionsPopup
import player.phonograph.ui.modules.search.SearchViewModel
import player.phonograph.ui.theme.ThemeSettingsDelegate.accentColor
import player.phonograph.ui.theme.ThemeSettingsDelegate.primaryColor
import player.phonograph.ui.theme.getTintedDrawable
import player.phonograph.ui.theme.secondaryTextColorOn
import player.phonograph.ui.theme.textColorOn
import player.phonograph.ui.util.hideKeyboard
import player.phonograph.ui.util.observe
import util.theme.view.searchview.setSearchViewContentColor
import util.theme.view.toolbar.setToolbarColor
import util.theme.view.toolbar.tintCollapseIcon
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.viewpager2.widget.ViewPager2
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo

class SearchFragment : Fragment(), SearchView.OnQueryTextListener {

    interface Host {
        fun onNavigateBack()
        fun onSearchDismissed()
    }

    companion object {
        private const val ARG_PAGE = "page"

        fun newInstance(page: String? = null): SearchFragment =
            SearchFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_PAGE, page)
                }
            }
    }

    private var _viewBinding: FragmentSearchBinding? = null
    private val binding get() = _viewBinding!!

    private val viewModel: SearchViewModel by viewModels()

    private lateinit var searchResultPageAdapter: SearchResultPageAdapter
    private lateinit var mediator: TabLayoutMediator

    private var searchView: SearchView? = null
    private var isKeyboardVisible = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        observe(Settings(requireContext())[Keys.disableRealTimeSearch].flow) { disableRealTimeSearch = it }
        lifecycle.addObserver(MediaStoreListener(requireContext()))
        viewModel.refresh(requireContext())
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _viewBinding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpToolBar()
        setUpPager()
        viewLifecycleOwner.observe(viewModel.query) { text -> searchView?.setQuery(text, false) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mediator.detach()
        popup?.dismiss()
        popup = null
        searchView = null
        _viewBinding = null
    }

    private fun setUpToolBar() {
        val primaryColor = primaryColor()
        val textColor = textColorOn(requireContext(), primaryColor)

        with(binding.toolbar) {
            requireContext().setToolbarColor(this, primaryColor)
            setNavigationIcon(requireContext().getTintedDrawable(R.drawable.ic_nav_back_white_24dp, textColor))
            setNavigationOnClickListener { navigateBack() }
            inflateMenu(R.menu.menu_search)
        }

        val searchItem = binding.toolbar.menu.findItem(R.id.search).apply {
            expandActionView()
            setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
                override fun onMenuItemActionExpand(item: MenuItem): Boolean {
                    return true
                }

                override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
                    if (isKeyboardVisible) {
                        hideSoftKeyboard()
                    } else {
                        dismissSearch()
                    }
                    return false
                }
            })
        }

        searchView = (searchItem.actionView as SearchView).apply {
            queryHint = getString(R.string.tips_search_hint)
            maxWidth = Int.MAX_VALUE
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            post {
                setOnQueryTextListener(this@SearchFragment)
            }
        }

        binding.toolbar.tintCollapseIcon(textColor)
        setSearchViewContentColor(searchView, textColor)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            isKeyboardVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime())
            windowInsets
        }
    }

    private fun setUpPager() {
        val primaryColor = primaryColor()
        val accentColor = accentColor()
        searchResultPageAdapter = SearchResultPageAdapter(this)
        with(binding) {
            with(pager) {
                adapter = searchResultPageAdapter
                orientation = ViewPager2.ORIENTATION_HORIZONTAL
                offscreenPageLimit = 1
                for (view in children) {
                    view.setOnTouchListener { view, _ ->
                        if (isKeyboardVisible) {
                            hideSoftKeyboard()
                            true
                        } else {
                            view.performClick()
                        }
                    }
                }
            }
            with(tabs) {
                tabMode = TabLayout.MODE_SCROLLABLE
                setTabTextColors(
                    secondaryTextColorOn(requireContext(), primaryColor()),
                    textColorOn(requireContext(), primaryColor)
                )
                setSelectedTabIndicatorColor(accentColor)
            }
            with(actionBarContainer) {
                setBackgroundColor(primaryColor)
            }
        }
        mediator = TabLayoutMediator(binding.tabs, binding.pager) { tab: TabLayout.Tab, i: Int ->
            tab.text = getText(SearchType.entries[i].nameRes)
        }
        mediator.attach()
        with(binding.config) {
            setImageDrawable(
                requireContext().getTintedDrawable(
                    R.drawable.ic_settings_white_24dp,
                    textColorOn(requireContext(), primaryColor)
                )
            )
            setBackgroundDrawable(null)
            setOnClickListener {
                if (popup == null) {
                    popup = SearchOptionsPopup(requireContext())
                }
                popup?.showAsDropDown(this)
            }
        }
        with(binding.pager) {
            val page = arguments?.getString(ARG_PAGE)
            if (page != null) {
                setCurrentItem(searchResultPageAdapter.lookup(page), false)
            }
        }
    }

    private fun navigateBack() {
        val host = requireActivity() as? Host
        if (host != null) {
            host.onNavigateBack()
        } else {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun dismissSearch() {
        val host = requireActivity() as? Host
        if (host != null) {
            host.onSearchDismissed()
        } else {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    override fun onQueryTextSubmit(query: String): Boolean {
        viewModel.submit(requireContext(), query)
        hideSoftKeyboard()
        return false
    }

    private var disableRealTimeSearch: Boolean = false
    override fun onQueryTextChange(newText: String): Boolean {
        if (!disableRealTimeSearch) {
            viewModel.submit(requireContext(), newText)
        }
        return false
    }

    private fun hideSoftKeyboard() {
        hideKeyboard(requireActivity())
        searchView?.clearFocus()
    }

    private inner class MediaStoreListener(context: Context) :
        EventHub.LifeCycleEventReceiver(context, EventHub.EVENT_MUSIC_LIBRARY_CHANGED) {
        override fun onEventReceived(context: Context, intent: Intent) {
            viewModel.refresh(context)
        }
    }

    private var popup: SearchOptionsPopup? = null

    inner class SearchOptionsPopup private constructor(
        private val popupBinding: PopupWindowSearchBinding,
    ) : OptionsPopup(popupBinding) {

        constructor(context: Context) : this(PopupWindowSearchBinding.inflate(LayoutInflater.from(context)))

        override fun onShow() {
            super.onShow()
            prepareColors(contentView.context)
            popupBinding.checkboxDisableRealTimeSearch.isChecked = disableRealTimeSearch
            popupBinding.checkboxDisableRealTimeSearch.buttonTintList = widgetColor
        }

        override fun dismiss() {
            super.dismiss()
            disableRealTimeSearch = popupBinding.checkboxDisableRealTimeSearch.isChecked
        }

    }
}