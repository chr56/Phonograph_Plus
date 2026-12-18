/*
 *  Copyright (c) 2022~2023 chr_56
 */

package util.phonograph.output

import util.phonograph.formater.MarkdownFormater
import util.phonograph.model.OutputFormat
import util.phonograph.model.ReleaseChannel
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import util.phonograph.model.TargetVariant
import util.phonograph.model.constants.compareLink
import util.phonograph.model.constants.downloadLink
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

    private fun previewWarning(channel: ReleaseChannel): String? =
        when (channel) {
            ReleaseChannel.PREVIEW -> githubAlertBox(
                "${config.descriptions.versionWarningMessages.preview.en}\n${config.descriptions.versionWarningMessages.preview.zh}", AlertType.Important
            )

            ReleaseChannel.EAP     -> githubAlertBox(
                "${config.descriptions.versionWarningMessages.eap.en}\n${config.descriptions.versionWarningMessages.eap.zh}", AlertType.Warning
            )

            else                   -> null
        }

    override fun write(target: Writer) {

        // Title
        target.append(
            title(border("v${metadata.version} ${dateString(metadata.timestamp)}"), 2)
        )
        target.append('\n')

        // Warnings

        val contentWarning = contentWarning()
        if (contentWarning != null) {
            target.append(githubAlertBox(contentWarning, AlertType.Caution))
            target.append('\n')
        }

        val warning = previewWarning(metadata.channel)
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
            "${config.descriptions.commitLogPrefix} ${compareLink(config.links, metadata.previousTag, metadata.tag)}"
        ).append('\n')
        target.append('\n')

        // Variants Description
        target.append(title(config.descriptions.variantsSection.title, 2)).append('\n')
        val signingKeyNotice = config.descriptions.signingKeyNotice
        target.append(githubAlertBox("${signingKeyNotice.en}\n${signingKeyNotice.zh}", AlertType.Important))
        target.append('\n')
        target.append(
            config.descriptions.variantsSection.body
        ).append('\n')
        target.append('\n')

        // Download Links
        val downloadLinkModern =
            downloadLink(config.links, metadata.tag, metadata.version, metadata.variant(TargetVariant.MODERN))
        val downloadLinkLegacy =
            downloadLink(config.links, metadata.tag, metadata.version, metadata.variant(TargetVariant.LEGACY))
        val downloadLinkTransition =
            downloadLink(config.links, metadata.tag, metadata.version, metadata.intermediateVariant())

        target.append(
            String.format(
                config.descriptions.variantsSection.downloadLinksTemplate,
                downloadLinkModern,
                downloadLinkLegacy,
                downloadLinkTransition,
            )
        )
        target.append('\n')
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

    private fun previewWarning(channel: ReleaseChannel): String? =
        when (channel) {
            ReleaseChannel.PREVIEW -> buildString {
                append(escapeMarkdownV2(config.descriptions.versionWarningMessages.preview.en)).append('\n')
                append(escapeMarkdownV2(config.descriptions.versionWarningMessages.preview.zh)).append('\n')
            }

            ReleaseChannel.EAP     -> buildString {
                append(escapeMarkdownV2(config.descriptions.versionWarningMessages.eap.en)).append('\n')
                append(escapeMarkdownV2(config.descriptions.versionWarningMessages.eap.zh)).append('\n')
            }

            else                   -> null
        }

    override fun write(target: Writer) {
        // Title
        target.append(
            border(escapeMarkdown("${(metadata.tag)} ${dateString(metadata.timestamp)}"))
        )
        target.append('\n').append('\n')
        // Warning
        val warning = previewWarning(metadata.channel)
        if (warning != null) {
            target.append(warning)
            target.append('\n')
        }
        // Content
        target.append(section(metadata.notes.en, "EN"))
        target.append(section(metadata.notes.zh, "ZH"))
    }
}