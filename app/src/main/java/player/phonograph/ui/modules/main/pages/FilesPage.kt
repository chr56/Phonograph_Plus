/*
 *  Copyright (c) 2022~2024 chr_56
 */

package player.phonograph.ui.modules.main.pages

import com.github.chr56.android.menu_dsl.attach
import com.github.chr56.android.menu_dsl.menuItem
import com.github.chr56.android.menu_model.MenuContext
import com.google.android.material.appbar.AppBarLayout
import player.phonograph.R
import player.phonograph.databinding.FragmentFilePageBinding
import player.phonograph.foundation.concurrent.coroutineToast
import player.phonograph.mechanism.event.EventHub
import player.phonograph.model.Song
import player.phonograph.model.file.FileItem
import player.phonograph.model.service.ShuffleMode
import player.phonograph.model.sort.SortMode
import player.phonograph.repo.loader.Songs
import player.phonograph.ui.actions.ItemActions
import player.phonograph.ui.modules.explorer.FileExplorerViewModel
import player.phonograph.ui.modules.explorer.FilesPageExplorerFragment
import player.phonograph.ui.modules.popup.ListOptionsPopup
import player.phonograph.ui.theme.getTintedDrawableOnBackground
import player.phonograph.ui.theme.textColorPrimary
import player.phonograph.ui.util.observe
import androidx.fragment.app.commitNow
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu.NONE
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FilesPage : AbsPage() {

    private var _viewBinding: FragmentFilePageBinding? = null
    private val binding get() = _viewBinding!!

    private lateinit var explorer: FilesPageExplorerFragment
    private val model: FileExplorerViewModel by viewModels({ requireActivity() })

    private lateinit var listener: MediaStoreListener
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        listener = MediaStoreListener(requireContext())
        lifecycle.addObserver(listener)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {

        explorer = FilesPageExplorerFragment()
        _viewBinding = FragmentFilePageBinding.inflate(inflater, container, false)

        childFragmentManager.commitNow {
            replace(R.id.file_explore_container, explorer, "FilesPageExplorer")
        }

        return binding.root
    }

    private var outerAppbarOffsetListener =
        AppBarLayout.OnOffsetChangedListener { _, verticalOffset ->
            binding.fileExploreContainer.setPadding(
                binding.fileExploreContainer.paddingLeft,
                binding.fileExploreContainer.paddingTop,
                binding.fileExploreContainer.paddingRight,
                mainFragment.totalAppBarScrollingRange + verticalOffset
            )
        }

    private var innerAppbarOffsetListener =
        AppBarLayout.OnOffsetChangedListener { _, verticalOffset ->
            binding.fileExploreContainer.setPadding(
                binding.fileExploreContainer.paddingLeft,
                binding.panel.totalScrollRange + verticalOffset,
                binding.fileExploreContainer.paddingRight,
                binding.fileExploreContainer.paddingBottom
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.panel.setExpanded(false)
        binding.panel.addOnOffsetChangedListener(innerAppbarOffsetListener)

        view.context.attach(binding.panelToolbar.menu) {
            menuItem(NONE, NONE, 999, getString(R.string.action_settings)) {
                icon = context.getTintedDrawableOnBackground(R.drawable.ic_tune_white_24dp)
                showAsActionFlag = MenuItem.SHOW_AS_ACTION_ALWAYS
                onClick {
                    val optionsPopup = mainFragment.popup
                    optionsPopup.onShow = ::preparePopup
                    optionsPopup.onDismiss = ::dismissPopup
                    optionsPopup.showAtLocation(
                        binding.root, Gravity.TOP or Gravity.END, 0,
                        8 + mainFragment.totalHeaderHeight + binding.panel.height
                    )
                    true
                }
            }
            configAppBarActionButton(this)
        }

        binding.panelText.setTextColor(textColorPrimary(view.context))
        binding.panelToolbar.setTitleTextColor(textColorPrimary(view.context))

        observe(viewLifecycleOwner.lifecycle, model.currentFiles, state = Lifecycle.State.STARTED) { files ->
            binding.panelText.text = headerText(resources, files.size)
        }

        mainFragment.addOnAppBarOffsetChangedListener(outerAppbarOffsetListener)
    }

    override fun onDestroyView() {

        binding.panel.removeOnOffsetChangedListener(innerAppbarOffsetListener)
        mainFragment.removeOnAppBarOffsetChangedListener(outerAppbarOffsetListener)
        super.onDestroyView()
    }

    private fun configAppBarActionButton(menuContext: MenuContext) = with(menuContext) {
        menuItem(getString(R.string.action_play)) {
            icon = context.getTintedDrawableOnBackground(R.drawable.ic_play_arrow_white_24dp)
            showAsActionFlag = MenuItem.SHOW_AS_ACTION_ALWAYS
            onClick {
                lifecycleScope.launch(Dispatchers.IO) {
                    play(menuContext.context, false)
                }
                true
            }
        }
        menuItem(getString(R.string.action_shuffle_all)) {
            icon = context.getTintedDrawableOnBackground(R.drawable.ic_shuffle_white_24dp)
            showAsActionFlag = MenuItem.SHOW_AS_ACTION_ALWAYS
            onClick {
                lifecycleScope.launch(Dispatchers.IO) {
                    play(menuContext.context, true)
                }
                true
            }
        }
        Unit
    }

    private suspend fun play(context: Context, shuffle: Boolean) {
        coroutineToast(context, R.string.state_process)
        val allSongs = collectSongs(context, model.currentFiles.value)
        val size = allSongs.size
        if (size > 0) {
            coroutineToast(
                context,
                context.resources.getQuantityString(R.plurals.item_songs, size, size)
            )
            if (shuffle) {
                ItemActions.play(context, allSongs, ShuffleMode.SHUFFLE, Random.nextInt(size))
            } else {
                ItemActions.play(context, allSongs, ShuffleMode.NONE, 0)
            }
        } else {
            coroutineToast(
                context,
                R.string.msg_empty
            )
        }
    }

    suspend fun collectSongs(context: Context, files: List<FileItem>): List<Song> =
        files.flatMap { item ->
            if (item.content is FileItem.SongContent) {
                listOf(item.content.song)
            } else {
                Songs.searchByPath(context, item.path, false)
            }
        }

    private fun headerText(resources: Resources, size: Int): CharSequence =
        resources.getQuantityString(R.plurals.item_files, size, size)

    //region Popup
    private val displayConfig: FileDisplayConfig get() = FileDisplayConfig(requireContext())

    private fun preparePopup(popup: ListOptionsPopup) {
        val config = displayConfig
        val currentSortMode = config.sortMode
        popup.sortRef = currentSortMode.sortRef
        popup.sortRefAvailable = config.availableSortRefs
        popup.allowRevert = config.allowRevertSort
        popup.revert = currentSortMode.revert

        popup.showFileOption = true
        popup.useLegacyListFiles = config.useLegacyListFile
        popup.showFilesImages = config.showFilesImages
    }

    private fun dismissPopup(popup: ListOptionsPopup) {
        val config = displayConfig
        val sortMode = SortMode(popup.sortRef, popup.revert)
        val useLegacyListFile = popup.useLegacyListFiles
        val showFilesImages = popup.showFilesImages

        val sortChanged = sortMode != config.sortMode
        if (sortChanged) {
            config.sortMode = sortMode
        }

        val sourceChanged = useLegacyListFile != config.useLegacyListFile
        if (sourceChanged) {
            config.useLegacyListFile = useLegacyListFile
            model.optionUseLegacyListFile = useLegacyListFile
        }

        if (showFilesImages != config.showFilesImages) {
            config.showFilesImages = showFilesImages
        }

        if (sortChanged || sourceChanged) {
            model.refreshFiles(popup.contentView.context)
        }
    }
    //endregion

    //region MediaStore
    private inner class MediaStoreListener(context: Context) :
            EventHub.LifeCycleEventReceiver(context, EventHub.EVENT_MUSIC_LIBRARY_CHANGED) {
        override fun onEventReceived(context: Context, intent: Intent) {
            lifecycleScope.launch {
                lifecycle.withResumed {
                    model.refreshFiles(requireContext())
                }
            }
        }

        override fun onDestroy(owner: LifecycleOwner) {
            super.onDestroy(owner)
            owner.lifecycle.removeObserver(this)
        }
    }
    //endregion
}
