/*
 *  Copyright (c) 2022~2023 chr_56
 */

package util.phonograph.output

import util.phonograph.formater.MarkdownFormater
import util.phonograph.model.OutputFormat
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import util.phonograph.model.compareLink
import util.phonograph.model.variantDownloadLinks
import util.phonograph.utils.dateString
import java.io.Writer



sealed class ReleaseMarkdown : OutputFormat, MarkdownFormater()

class GitHubReleaseMarkdown(
    private val metadata: ReleaseMetadata,
    private val config: ReleaseNoteConfig,
) : ReleaseMarkdown() {

    @Suppress("SameParameterValue")
    private fun section(note: ReleaseMetadata.Notes.Note, title: String, level: Int): String = buildString {
        appendLine(title(title, level))
        if (note.notice != null) appendLine(githubAlertBox(note.notice)).append('\n')
        if (note.highlights.isNotEmpty()) appendLine(makeUnorderedList(note.highlights)).append('\n')
        if (note.items.isNotEmpty()) appendLine(makeOrderedList(note.items)).append('\n')
    }

    private fun contentWarning(): String? {
        val warning = metadata.warning
        return if (warning != null) {
            listOf(warning.en, warning.zh).joinToString("\n")
        } else {
            null
        }
    }

    private fun channelWarning(channel: ReleaseNoteConfig.Channel): String? {
        val warning = config.channelWarningOf(channel) ?: return null
        return githubAlertBox("${warning.message.en}\n${warning.message.zh}", warning.alertLevel)
    }

    override fun write(target: Writer) {

        // Title
        target.append(
            title(border("${metadata.tag(config)} ${dateString(metadata.timestamp)}"), 2)
        )
        target.append('\n')

        // Warnings

        val contentWarning = contentWarning()
        if (contentWarning != null) {
            target.append(githubAlertBox(contentWarning, "caution"))
            target.append('\n')
        }

        val warning = channelWarning(metadata.resolvedChannel(config))
        if (warning != null) {
            target.append(warning)
            target.append('\n')
        }

        // Main Content
        target.append(section(metadata.notes.en, "EN", 3))
        target.append(section(metadata.notes.zh, "ZH", 3))
        target.append('\n')


        // Diff Link
        target.append(
            "${config.descriptions.prefixCommitLog} ${
                compareLink(
                    config.githubUrl,
                    metadata.previousTag(config),
                    metadata.tag(config)
                )
            }"
        ).append('\n')
        target.append('\n')

        // Variants Description
        target.append(title(config.descriptions.variantsSection.title, 2)).append('\n')
        val signingKeyNotice = config.descriptions.signingKeyNotice
        target.append(githubAlertBox("${signingKeyNotice.en}\n${signingKeyNotice.zh}", "important"))
        target.append('\n')
        target.append(
            config.descriptions.variantsSection.body
        ).append('\n')
        target.append('\n')

        // Download Links
        val downloadLinks = variantDownloadLinks(config, metadata)
        if (downloadLinks.isNotEmpty()) {
            target.append(config.descriptions.prefixDownloadLinks)
            target.append(downloadLinks.joinToString(" | ") { "[${it.variant}](${it.url})" })
            target.append('\n')
        }
    }
}

class EscapedMarkdown(
    private val metadata: ReleaseMetadata,
    private val config: ReleaseNoteConfig,
) : ReleaseMarkdown() {

    override fun border(text: String): String = "*$text*"

    private fun section(note: ReleaseMetadata.Notes.Note, title: String): String = buildString {
        appendLine(border(title))
        if (note.notice != null) appendLine(escapeMarkdown(note.notice)).append('\n')
        if (note.highlights.isNotEmpty()) appendLine(escapeMarkdown(makeOrderedList(note.highlights))).append('\n')
        if (note.items.isNotEmpty()) appendLine(escapeMarkdown(makeOrderedList(note.items)))
    }

    private fun channelWarning(channel: ReleaseNoteConfig.Channel): String? {
        val warning = config.channelWarningOf(channel) ?: return null
        return buildString {
            append(escapeMarkdownV2(warning.message.en)).append('\n')
            append(escapeMarkdownV2(warning.message.zh)).append('\n')
        }
    }

    override fun write(target: Writer) {
        // Title
        target.append(
            border(escapeMarkdown("${metadata.tag(config)} ${dateString(metadata.timestamp)}"))
        )
        target.append('\n').append('\n')
        // Warning
        val warning = channelWarning(metadata.resolvedChannel(config))
        if (warning != null) {
            target.append(warning)
            target.append('\n')
        }
        // Content
        target.append(section(metadata.notes.en, "EN"))
        target.append(section(metadata.notes.zh, "ZH"))
    }
}