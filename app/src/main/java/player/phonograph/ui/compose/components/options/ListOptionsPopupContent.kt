/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.compose.components.options

import player.phonograph.R
import player.phonograph.model.sort.SortRef
import player.phonograph.model.ui.ItemLayoutStyle
import player.phonograph.model.ui.ListOptionsOperations
import player.phonograph.model.ui.ListOptionsState
import player.phonograph.model.ui.ListOptionsVisibility
import player.phonograph.ui.resource.Texts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Checkbox
import androidx.compose.material.ContentAlpha
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.LocalMinimumInteractiveComponentEnforcement
import androidx.compose.material.MaterialTheme
import androidx.compose.material.RadioButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.content.res.Configuration

@Composable
fun ListOptionsPopupContent(
    state: ListOptionsState,
    visibility: ListOptionsVisibility,
    operations: ListOptionsOperations,
    modifier: Modifier = Modifier,
) {
    Compact {
        Column(modifier = modifier) {
            if (visibility.showSortMethod && visibility.allowRevert) {
                SortMethodSection(state.revert, operations.onRevertChange)
            }
            if (visibility.showSortRef && visibility.availableSortRefs.isNotEmpty()) {
                SortRefSection(state.sortRef, visibility.availableSortRefs, operations.onSortRefChange)
            }
            if (visibility.showItemLayout && visibility.availableLayouts.isNotEmpty()) {
                ItemLayoutSection(state.itemLayout, visibility.availableLayouts, operations.onItemLayoutChange)
            }
            if (visibility.showGridSize && visibility.maxGridSize > 0) {
                GridSizeSection(state.gridSize, visibility.maxGridSize, operations.onGridSizeChange)
            }
            if (visibility.showColorFooter) {
                ColoredFooterSection(state.colorFooter, visibility.colorFooterEnabled, operations.onColorFooterChange)
            }
            if (visibility.showFileOptions) {
                FileOptionsSection(
                    state.useLegacyListFiles,
                    state.showFileImages,
                    operations.onUseLegacyListFilesChange,
                    operations.onShowFileImagesChange,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colors.secondary,
        style = MaterialTheme.typography.subtitle2,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun SortMethodSection(revert: Boolean, onRevertChange: (Boolean) -> Unit) {
    SectionTitle(stringResource(R.string.label_sort_order))
    Row {
        RadioOptionRow(
            text = stringResource(R.string.sort_order_a_z),
            selected = !revert,
            onClick = { onRevertChange(false) },
            modifier = Modifier.weight(1f)
        )
        RadioOptionRow(
            text = stringResource(R.string.sort_order_z_a),
            selected = revert,
            onClick = { onRevertChange(true) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SortRefSection(selected: SortRef, available: List<SortRef>, onSortRefChange: (SortRef) -> Unit) {
    val resources = LocalResources.current
    SectionTitle(stringResource(R.string.label_sort_order))
    for (ref in available) {
        RadioOptionRow(
            text = Texts.sortRefName(resources, ref),
            selected = selected == ref,
            onClick = { onSortRefChange(ref) }
        )
    }
}

@Composable
private fun ItemLayoutSection(
    selected: ItemLayoutStyle,
    available: List<ItemLayoutStyle>,
    onItemLayoutChange: (ItemLayoutStyle) -> Unit,
) {
    val resources = LocalResources.current
    SectionTitle(stringResource(R.string.action_item_layout))
    for (layout in available) {
        RadioOptionRow(
            text = Texts.itemLayoutStyleName(resources, layout),
            selected = selected == layout,
            onClick = { onItemLayoutChange(layout) }
        )
    }
}

@Composable
private fun GridSizeSection(selected: Int, maxGridSize: Int, onGridSizeChange: (Int) -> Unit) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val titleRes = if (isLandscape) R.string.label_grid_size_land else R.string.label_grid_size
    SectionTitle(stringResource(titleRes))
    Column {
        for (i in 1..maxGridSize) {
            RadioOptionRow(
                text = i.toString(),
                selected = selected == i,
                onClick = { onGridSizeChange(i) }
            )
        }
    }
}

@Composable
private fun ColoredFooterSection(checked: Boolean, enabled: Boolean, onColorFooterChange: (Boolean) -> Unit) {
    CompactCheckBoxItem(
        name = stringResource(R.string.label_colored_footers),
        checked = checked,
        enabled = enabled,
        flip = { onColorFooterChange(!checked) }
    )
}

@Composable
private fun FileOptionsSection(
    useLegacy: Boolean,
    showImages: Boolean,
    onUseLegacyChange: (Boolean) -> Unit,
    onShowImagesChange: (Boolean) -> Unit,
) {
    CompactCheckBoxItem(
        name = stringResource(R.string.option_use_legacy_list_Files),
        checked = useLegacy,
        flip = { onUseLegacyChange(!useLegacy) }
    )
    CompactCheckBoxItem(
        name = stringResource(R.string.option_load_images_for_files),
        checked = showImages,
        flip = { onShowImagesChange(!showImages) }
    )
}

@Composable
private fun RadioOptionRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.high) {
            Text(
                text = text,
                modifier = Modifier.padding(start = 2.dp, end = 12.dp),
                style = MaterialTheme.typography.body2
            )
        }
    }
}

@Composable
private fun CompactCheckBoxItem(
    name: String,
    checked: Boolean,
    enabled: Boolean = true,
    flip: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clickable { if (enabled) flip() }
            .defaultMinSize(minHeight = 32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { flip() },
            enabled = enabled
        )
        CompositionLocalProvider(LocalContentAlpha provides if (enabled) ContentAlpha.high else ContentAlpha.disabled) {
            Text(
                text = name,
                modifier = Modifier.padding(start = 2.dp, end = 12.dp),
                style = MaterialTheme.typography.body2
            )
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun Compact(content: @Composable (() -> Unit)) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
        content()
    }
}