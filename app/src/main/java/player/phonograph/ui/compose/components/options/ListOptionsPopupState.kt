/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.compose.components.options

import player.phonograph.model.sort.SortRef
import player.phonograph.model.ui.ItemLayoutStyle

data class ListOptionsState(
    val revert: Boolean = false,
    val sortRef: SortRef = SortRef.ID,
    val itemLayout: ItemLayoutStyle = ItemLayoutStyle.LIST,
    val gridSize: Int = 1,
    val colorFooter: Boolean = false,
    val useLegacyListFiles: Boolean = false,
    val showFileImages: Boolean = false,
)

data class ListOptionsVisibility(
    val showSortMethod: Boolean = false,
    val allowRevert: Boolean = true,
    val showSortRef: Boolean = false,
    val availableSortRefs: List<SortRef> = emptyList(),
    val showItemLayout: Boolean = false,
    val availableLayouts: List<ItemLayoutStyle> = emptyList(),
    val showGridSize: Boolean = false,
    val maxGridSize: Int = 0,
    val showColorFooter: Boolean = false,
    val colorFooterEnabled: Boolean = true,
    val showFileOptions: Boolean = false,
)

class ListOptionsOperations(
    val onRevertChange: (Boolean) -> Unit,
    val onSortRefChange: (SortRef) -> Unit,
    val onItemLayoutChange: (ItemLayoutStyle) -> Unit,
    val onGridSizeChange: (Int) -> Unit,
    val onColorFooterChange: (Boolean) -> Unit,
    val onUseLegacyListFilesChange: (Boolean) -> Unit,
    val onShowFileImagesChange: (Boolean) -> Unit,
)