/*
 *  Copyright (c) 2022~2023 chr_56
 */

package util.phonograph.output

import util.phonograph.formater.MarkdownFormater
import util.phonograph.model.GitHubLinks
import util.phonograph.model.Language
import util.phonograph.model.OutputFormat
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import util.phonograph.model.translationsFor
import util.phonograph.utils.dateString
import java.io.Writer



sealed class ReleaseMarkdown : OutputFormat, MarkdownFormater()

class GitHubReleaseMarkdown(
    private val metadata: ReleaseMetadata,
    private val config: ReleaseNoteConfig,
) : ReleaseMarkdown() {

    @Suppress("SameParameterValue")
    private fun section(note: ReleaseMetadata.Note, title: String, level: Int): String = buildString {
        appendLine(title(title, level))
        if (note.notice != null) appendLine(githubAlertBox(note.notice)).append('\n')
        if (note.highlights.isNotEmpty()) appendLine(makeUnorderedList(note.highlights)).append('\n')
        if (note.items.isNotEmpty()) appendLine(makeOrderedList(note.items)).append('\n')
    }

    private fun channelWarning(channel: ReleaseNoteConfig.Channel, languages: List<Language>): String? {
        val warning = config.channelWarningOf(channel) ?: return null
        val message = warning.message.translationsFor(languages) ?: return null
        return githubAlertBox(message, warning.alertLevel)
    }

    override fun write(target: Writer) {
        val release = GitHubLinks(config.githubUrl).release(metadata.tag(config))
        val languages = metadata.availableLanguages(config)

        // Title
        target.append(
            title(border("${release.tag} ${dateString(metadata.timestamp)}"), 2)
        )
        target.append('\n')

        // Warnings

        val contentWarning = metadata.warning?.translationsFor(languages)
        if (contentWarning != null) {
            target.append(githubAlertBox(contentWarning, "caution"))
            target.append('\n')
        }

        val warning = channelWarning(metadata.resolvedChannel(config), languages)
        if (warning != null) {
            target.append(warning)
            target.append('\n')
        }

        // Main Content
        for (language in languages) {
            target.append(section(metadata.note(language), language.heading, 3))
        }
        target.append('\n')


        // Diff Link
        target.append(
            "${config.descriptions.prefixCommitLog} ${
                release.compareFrom(metadata.previousTag(config))
            }"
        ).append('\n')
        target.append('\n')

        // Variants Description
        target.append(title(config.descriptions.variantsSection.title, 2)).append('\n')
        val signingKeyNotice = config.descriptions.signingKeyNotice
        val signingKeyNoticeText = signingKeyNotice.translationsFor(languages)
        if (signingKeyNoticeText != null) {
            target.append(githubAlertBox(signingKeyNoticeText, "important"))
        }
        target.append('\n')
        target.append(
            config.descriptions.variantsSection.body
        ).append('\n')
        target.append('\n')

        // Download Links
        val downloadLinks = release.variantDownloadLinks(config, metadata)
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

    private fun section(note: ReleaseMetadata.Note, title: String): String = buildString {
        appendLine(border(title))
        if (note.notice != null) appendLine(escapeMarkdown(note.notice)).append('\n')
        if (note.highlights.isNotEmpty()) appendLine(escapeMarkdown(makeOrderedList(note.highlights))).append('\n')
        if (note.items.isNotEmpty()) appendLine(escapeMarkdown(makeOrderedList(note.items)))
    }

    private fun channelWarning(channel: ReleaseNoteConfig.Channel, languages: List<Language>): String? {
        val warning = config.channelWarningOf(channel) ?: return null
        val message = warning.message.translationsFor(languages) ?: return null
        return buildString {
            append(escapeMarkdownV2(message)).append('\n')
        }
    }

    override fun write(target: Writer) {
        val languages = metadata.availableLanguages(config)
        // Title
        target.append(
            border(escapeMarkdown("${metadata.tag(config)} ${dateString(metadata.timestamp)}"))
        )
        target.append('\n').append('\n')
        // Warning
        val warning = channelWarning(metadata.resolvedChannel(config), languages)
        if (warning != null) {
            target.append(warning)
            target.append('\n')
        }
        // Content
        for (language in languages) {
            target.append(section(metadata.note(language), language.heading))
        }
    }
}