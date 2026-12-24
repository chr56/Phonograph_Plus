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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ScrollableTabRow
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.content.Context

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
        var selected by remember { mutableStateOf(TabPage.SONG) }

        SettingsDialog(
            title = stringResource(R.string.pref_title_display_settings),
            actions = listOf(
                ActionEntry.ToolbarEntry(
                    semantic = ActionSemantics.Confirm,
                    action = {
                        for ((page, config) in configs) {
                            drafts[page]?.let { state -> apply(config, state) }
                        }
                        dismiss()
                    },
                )
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScrollableTabRow(
                    selectedTabIndex = selected.ordinal, edgePadding = 16.dp,
                ) {
                    for (page in TabPage.entries) {
                        Tab(
                            selected = selected == page,
                            onClick = { selected = page },
                            text = { Text(stringResource(page.titleRes)) },
                        )
                    }
                }

                key(selected) {
                    val config = configs[selected]
                    val state = drafts[selected]
                    if (config != null && state != null) {
                        ListOptionsPopupContent(
                            state = state,
                            visibility = visibility(config, state),
                            operations = operations(state) { drafts[selected] = it },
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
    }

    private fun state(config: DisplayConfig): ListOptionsState =
        ListOptionsState(
            revert = config.sortMode.revert,
            sortRef = config.sortMode.sortRef,
            itemLayout = config.layout,
            gridSize = config.gridSize,
            colorFooter = config.colorFooter,
            useLegacyListFiles = (config as? FileDisplayConfig)?.useLegacyListFile ?: false,
            showFileImages = (config as? FileDisplayConfig)?.showFilesImages ?: false,
        )

    private fun visibility(config: DisplayConfig, state: ListOptionsState): ListOptionsVisibility =
        ListOptionsVisibility(
            showSortMethod = config.availableSortRefs.isNotEmpty(),
            allowRevert = config.allowRevertSort,
            showSortRef = config.availableSortRefs.isNotEmpty(),
            availableSortRefs = config.availableSortRefs.toList(),
            showItemLayout = config.availableLayouts.size > 1,
            availableLayouts = config.availableLayouts.toList(),
            showGridSize = config.maxGridSize > 1,
            maxGridSize = config.maxGridSize,
            showColorFooter = config.allowColoredFooter,
            colorFooterEnabled = state.itemLayout == ItemLayoutStyle.GRID,
            showFileOptions = config is FileDisplayConfig,
        )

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