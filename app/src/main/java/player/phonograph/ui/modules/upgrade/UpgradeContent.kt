/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.upgrade

import player.phonograph.CURRENT_RELEASE_CHANNEL
import player.phonograph.CURRENT_TARGET_VARIANT
import player.phonograph.R
import player.phonograph.foundation.dateText
import player.phonograph.mechanism.UpdateChecker.GITHUB_RELEASE_URL
import player.phonograph.mechanism.UpdateChecker.TG_CHANNEL
import player.phonograph.mechanism.UpdateChecker.canAccessGitHub
import player.phonograph.model.version.Version
import player.phonograph.model.version.VersionCatalog
import player.phonograph.settings.Keys
import player.phonograph.settings.Settings
import player.phonograph.ui.compose.components.actions.ButtonPanel
import util.theme.materials.MaterialColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.net.toUri
import android.content.Context
import android.content.Intent
import android.text.Spanned
import android.widget.Toast

@Composable
fun UpgradeDialogContent(versionCatalog: VersionCatalog, dismiss: () -> Unit) {
    val context = LocalContext.current
    var showMorePopup by remember { mutableStateOf(false) }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .pointerInput(dismiss) { detectTapGestures { dismiss() } }
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * 0.72f)
                    .pointerInput(Unit) { detectTapGestures { } },
                shape = MaterialTheme.shapes.medium,
                elevation = 24.dp,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.msg_new_version_available),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        style = MaterialTheme.typography.h6,
                    )
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        val currentChannel = remember { CURRENT_RELEASE_CHANNEL }
                        for (version in versionCatalog.versions) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                border = borderStroke(version.channel, currentChannel),
                                elevation = 2.dp,
                            ) {
                                Version(version, highlight = version.channel.equals(currentChannel, ignoreCase = true))
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val buttonStyle = MaterialTheme.typography.button.copy(color = MaterialTheme.colors.secondary)
                        TextButton(onClick = {
                            dismiss()
                            actionIgnore(context, versionCatalog)
                        }) {
                            Text(stringResource(R.string.action_ignore_for_once), style = buttonStyle)
                        }
                        TextButton(onClick = { showMorePopup = true }) {
                            Text(stringResource(R.string.action_more), style = buttonStyle)
                        }
                    }
                }
                if (showMorePopup) {
                    val dismissPopup = { showMorePopup = false }
                    Popup(
                        Alignment.Center,
                        onDismissRequest = dismissPopup,
                        properties = PopupProperties(focusable = true, scrimAlpha = 0.32f),
                    ) {
                        MorePopupContent(dismissPopup, modifier = Modifier.width(maxWidth * 2 / 3))
                    }
                }
            }
        }
    }
}

@Composable
private fun borderStroke(channel: String, currentChannel: String): BorderStroke? =
    if (channel.equals(currentChannel, ignoreCase = true)) {
        BorderStroke(1.dp, MaterialTheme.colors.secondary.copy(alpha = 0.5f))
    } else {
        null
    }

@Composable
private fun Version(version: Version, highlight: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cardWidth = maxWidth
        var showPopup: Boolean by remember { mutableStateOf(false) }
        val dismissPopup = { showPopup = false }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            VersionTitle(version, highlight)
            VersionNote(version)
            DownloadLink { showPopup = true }
        }
        if (showPopup) {
            Popup(
                Alignment.BottomEnd,
                onDismissRequest = dismissPopup,
                properties = PopupProperties(scrimAlpha = 0.32f),
            ) {
                VersionPopupContent(version, dismissPopup, Modifier.width(cardWidth))
            }
        }
    }
}

@Composable
private fun VersionTitle(version: Version, highlight: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (highlight) {
            Icon(
                Icons.Default.Star, null,
                modifier = Modifier.padding(end = 8.dp),
                tint = MaterialTheme.colors.secondary,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                version.versionName,
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.secondary
            )
            Text(
                version.channel,
                style = MaterialTheme.typography.caption,
                fontWeight = FontWeight.Medium,
                color = channelColor(version.channel)
            )
        }
        Text(
            dateText(version.date),
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .align(Alignment.Bottom)
                .alignByBaseline(),
            color = MaterialTheme.colors.onSurface.copy(alpha = 0.7f),
            style = MaterialTheme.typography.caption,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.End,
        )
    }
}

private fun channelColor(channel: String) =
    Color(channelColors.getOrDefault(channel, MaterialColor.BlueGrey._700.asColor))

private val channelColors: Map<String, Int>
    get() = mapOf(
        "stable" to MaterialColor.Blue._A200.asColor,
        "preview" to MaterialColor.DeepOrange._A200.asColor,
        "lts" to MaterialColor.Lime._A700.asColor,
    )

@Composable
private fun VersionNote(version: Version) {
    val resources = LocalResources.current
    Box(Modifier.padding(vertical = 8.dp)) {
        val note = remember { noteAnnotationString(version.releaseNote.parsed(resources)) }
        Text(note, style = MaterialTheme.typography.body2)
    }
}

@Composable
private fun ColumnScope.DownloadLink(onClick: () -> Unit) {
    Row(Modifier.align(Alignment.End)) {
        TextButton(
            onClick = onClick,
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp)
                .width(IntrinsicSize.Max),
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) {
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.action_download),
                style = MaterialTheme.typography.button.copy(color = MaterialTheme.colors.secondary)
            )
        }
    }
}

private fun noteAnnotationString(spanned: Spanned): AnnotatedString = buildAnnotatedString {
    val lines = spanned.toString().lineSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
    for ((index, line) in lines.withIndex()) {
        if (index > 0) append('\n')
        val items = line.split(Regex("\\s|:\\s"), limit = 2)
        if (items.size == 2) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(items[0])
                append(" ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                append(items[1])
            }
        } else {
            append(line)
        }
    }
}

@Composable
private fun VersionPopupContent(version: Version, dismissPopup: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    OverlayPopupContent(dismissPopup = dismissPopup, onClick = dismissPopup, modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            for (link in version.link) {
                TextButton(
                    onClick = { context.open(link.uri) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val highlight = remember(link.name) { link.name.contains(CURRENT_TARGET_VARIANT, ignoreCase = true) }
                    Icon(
                        if (highlight) Icons.Default.Star else Icons.AutoMirrored.Filled.ArrowForward,
                        null,
                        Modifier
                            .padding(end = 8.dp)
                            .align(Alignment.CenterVertically)
                    )
                    Text(
                        link.name,
                        Modifier
                            .weight(1f)
                            .align(Alignment.CenterVertically),
                        style = MaterialTheme.typography.button
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayPopupContent(
    dismissPopup: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, elevation = 2.dp) {
        Column(Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                content()
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    // .padding(horizontal = 8.dp, vertical = 6.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val buttonStyle = MaterialTheme.typography.button.copy(color = MaterialTheme.colors.secondary)
                TextButton(onClick = { dismissPopup() }) {
                    Text(stringResource(android.R.string.cancel), style = buttonStyle)
                }
                TextButton(onClick = { dismissPopup(); onClick() }) {
                    Text(stringResource(android.R.string.ok), style = buttonStyle)
                }
            }
        }
    }
}

private fun actionIgnore(context: Context, versionCatalog: VersionCatalog) {
    val current = versionCatalog.latest(CURRENT_RELEASE_CHANNEL.lowercase())
    if (current != null) {
        Settings(context)[Keys.ignoreUpgradeDate].data = current.date
        Toast.makeText(context, R.string.msg_ignored_update, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun MorePopupContent(dismissPopup: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, elevation = 2.dp) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                stringResource(R.string.action_download),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.h6,
            )
            DownloadSource("${stringResource(R.string.label_github)} (Release Page)") {
                dismissPopup()
                context.open(GITHUB_RELEASE_URL)
            }
            if (canAccessGitHub) {
                DownloadSource(stringResource(R.string.label_tg_channel)) {
                    dismissPopup()
                    context.open(TG_CHANNEL)
                }
            }
            ButtonPanel(stringResource(android.R.string.ok), dismissPopup, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DownloadSource(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_open_in_browser_white_24dp),
            contentDescription = null,
        )
    }
}

private fun Context.open(uri: String) {
    startActivity(
        Intent(Intent.ACTION_VIEW).apply {
            data = convertUri(uri).toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    )
}

private fun convertUri(uri: String): String = if (uri.matches(Regex("[a-zA-Z]*://.+"))) uri else "https://$uri"

