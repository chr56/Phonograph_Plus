/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.setting.dialog

import player.phonograph.R
import player.phonograph.model.menu.ActionEntry
import player.phonograph.model.sort.SortMode
import player.phonograph.model.ui.DisplayConfig
import player.phonograph.model.ui.ItemLayoutStyle
import player.phonograph.model.ui.ListOptionsOperations
import player.phonograph.model.ui.ListOptionsState
import player.phonograph.model.ui.ListOptionsVisibility
import player.phonograph.ui.compose.components.options.ListOptionsPopupContent
import player.phonograph.ui.modules.main.pages.AlbumPageDisplayConfig
import player.phonograph.ui.modules.main.pages.ArtistPageDisplayConfig
import player.phonograph.ui.modules.main.pages.FileDisplayConfig
import player.phonograph.ui.modules.main.pages.FolderPageDisplayConfig
import player.phonograph.ui.modules.main.pages.GenrePageDisplayConfig
import player.phonograph.ui.modules.main.pages.PageDisplayConfig
import player.phonograph.ui.modules.main.pages.PlaylistPageDisplayConfig
import player.phonograph.ui.modules.main.pages.SongPageDisplayConfig
import player.phonograph.ui.resource.ActionSemantics
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ScrollableTabRow
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.content.Context
import kotlinx.coroutines.launch

class DisplaySettingsDialog : AbsSettingsDialog() {

    private enum class TabPage(
        @StringRes val titleRes: Int,
        private val factory: (Context) -> PageDisplayConfig,
    ) {
        SONG(R.string.label_songs, { SongPageDisplayConfig(it) }),
        ALBUM(R.string.label_albums, { AlbumPageDisplayConfig(it) }),
        ARTIST(R.string.label_artists, { ArtistPageDisplayConfig(it) }),
        PLAYLIST(R.string.label_playlists, { PlaylistPageDisplayConfig(it) }),
        GENRE(R.string.label_genres, { GenrePageDisplayConfig(it) }),
        FOLDER(R.string.label_folders, { FolderPageDisplayConfig(it) }),
        FILE(R.string.label_files, { FileDisplayConfig(it) });

        fun displayConfig(context: Context): PageDisplayConfig = factory(context)
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current

        val configs = remember {
            TabPage.entries.associateWith { it.displayConfig(context) }
        }
        val drafts = remember {
            mutableStateMapOf<TabPage, ListOptionsState>().apply {
                for ((page, config) in configs) {
                    put(page, state(config))
                }
            }
        }

        SettingsDialog(
            title = stringResource(R.string.pref_title_display_settings),
            actions = listOf(
                ActionEntry.ToolbarEntry(
                    semantic = ActionSemantics.Confirm,
                    action = {
                        for ((page, config) in configs) {
                            apply(config, drafts.getValue(page))
                        }
                        dismiss()
                    },
                )
            ),
        ) {
            val pagerState = rememberPagerState { TabPage.entries.size }
            val scope = rememberCoroutineScope()

            Column(modifier = Modifier.fillMaxWidth()) {
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage, edgePadding = 16.dp,
                ) {
                    for (page in TabPage.entries) {
                        Tab(
                            selected = pagerState.currentPage == page.ordinal,
                            onClick = { scope.launch { pagerState.animateScrollToPage(page.ordinal) } },
                            text = { Text(stringResource(page.titleRes)) },
                        )
                    }
                }

                HorizontalPager(state = pagerState) { index ->
                    val page = TabPage.entries[index]
                    val config = configs.getValue(page)
                    val state = drafts.getValue(page)
                    ListOptionsPopupContent(
                        state = state,
                        visibility = visibility(config, state),
                        operations = operations(state) { drafts[page] = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    private fun state(config: DisplayConfig): ListOptionsState {
        val sortMode = config.sortMode
        val fileConfig = config as? FileDisplayConfig
        return ListOptionsState(
            revert = sortMode.revert,
            sortRef = sortMode.sortRef,
            itemLayout = config.layout,
            gridSize = config.gridSize,
            colorFooter = config.colorFooter,
            useLegacyListFiles = fileConfig?.useLegacyListFile ?: false,
            showFileImages = fileConfig?.showFilesImages ?: false,
        )
    }

    private fun visibility(config: DisplayConfig, state: ListOptionsState): ListOptionsVisibility {
        val sortRefs = config.availableSortRefs
        val layouts = config.availableLayouts
        val maxGridSize = config.maxGridSize
        return ListOptionsVisibility(
            showSortMethod = sortRefs.isNotEmpty(),
            allowRevert = config.allowRevertSort,
            showSortRef = sortRefs.size > 1,
            availableSortRefs = sortRefs.toList(),
            showItemLayout = layouts.size > 1,
            availableLayouts = layouts.toList(),
            showGridSize = maxGridSize > 1,
            maxGridSize = maxGridSize,
            showColorFooter = config.allowColoredFooter,
            colorFooterEnabled = state.itemLayout == ItemLayoutStyle.GRID,
            showFileOptions = config is FileDisplayConfig,
        )
    }

    private fun operations(state: ListOptionsState, update: (ListOptionsState) -> Unit) = ListOptionsOperations(
        onRevertChange = { update(state.copy(revert = it)) },
        onSortRefChange = { update(state.copy(sortRef = it)) },
        onItemLayoutChange = { update(state.copy(itemLayout = it)) },
        onGridSizeChange = { update(state.copy(gridSize = it)) },
        onColorFooterChange = { update(state.copy(colorFooter = it)) },
        onUseLegacyListFilesChange = { update(state.copy(useLegacyListFiles = it)) },
        onShowFileImagesChange = { update(state.copy(showFileImages = it)) },
    )

    private fun apply(config: DisplayConfig, state: ListOptionsState) {
        val selectedSortMode = SortMode(state.sortRef, state.revert)
        if (selectedSortMode != config.sortMode) config.sortMode = selectedSortMode

        if (state.itemLayout in config.availableLayouts && state.itemLayout != config.layout) {
            config.layout = state.itemLayout
        }

        if (state.gridSize in 1..config.maxGridSize && state.gridSize != config.gridSize) {
            config.gridSize = state.gridSize
        }

        if (config.allowColoredFooter && state.colorFooter != config.colorFooter) {
            config.colorFooter = state.colorFooter
        }

        if (config is FileDisplayConfig) {
            if (state.useLegacyListFiles != config.useLegacyListFile) {
                config.useLegacyListFile = state.useLegacyListFiles
            }
            if (state.showFileImages != config.showFilesImages) {
                config.showFilesImages = state.showFileImages
            }
        }
    }
}