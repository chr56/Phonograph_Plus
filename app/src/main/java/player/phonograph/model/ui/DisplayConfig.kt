/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.model.ui

import player.phonograph.model.sort.SortMode
import player.phonograph.model.sort.SortRef

interface DisplayConfig {

    var sortMode: SortMode
    val availableSortRefs: Array<SortRef>
    val allowRevertSort: Boolean

    var layout: ItemLayoutStyle
    val availableLayouts: Array<ItemLayoutStyle>

    var gridSize: Int
    val maxGridSize: Int

    var colorFooter: Boolean
    val allowColoredFooter: Boolean

}