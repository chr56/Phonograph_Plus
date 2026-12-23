/*
 *  Copyright (c) 2022~2025 chr_56
 */

package player.phonograph.ui.modules.main.pages

import player.phonograph.R
import player.phonograph.model.Song
import player.phonograph.model.ui.DisplayConfig
import player.phonograph.repo.loader.Songs
import player.phonograph.settings.Keys
import player.phonograph.settings.Settings
import player.phonograph.ui.adapter.DisplayAdapter
import player.phonograph.ui.adapter.DisplayOptions
import player.phonograph.ui.adapter.SongDisplayPresenter
import androidx.fragment.app.viewModels
import android.content.Context
import kotlinx.coroutines.CoroutineScope

class SongPage : AbsDisplayPage<Song, DisplayAdapter<Song>>() {

    private val _viewModel: SongPageViewModel by viewModels()
    override val viewModel: AbsDisplayPageViewModel<Song> get() = _viewModel


    class SongPageViewModel : AbsDisplayPageViewModel<Song>() {
        override suspend fun loadDataSetImpl(context: Context, scope: CoroutineScope): Collection<Song> {
            return Songs.all(context, Settings(context)[Keys.songSortMode].read())
        }

        override suspend fun collectAllSongs(context: Context): List<Song> = dataset.value.toList()

        override val headerTextRes: Int get() = R.plurals.item_songs
    }


    override val displayConfig: DisplayConfig get() = SongPageDisplayConfig(requireContext())

    override fun createAdapter(): DisplayAdapter<Song> {
        return DisplayAdapter(
            requireActivity(),
            SongDisplayPresenter(),
            DisplayOptions(
                displayConfig.layout,
                displayConfig.sortMode,
                displayConfig.colorFooter
            )
        )
    }

    override fun updateDisplayedItems(items: List<Song>) {
        adapter.dataset = items
    }
}