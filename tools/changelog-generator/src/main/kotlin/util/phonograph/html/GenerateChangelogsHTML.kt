/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph.html

import util.phonograph.formater.html
import util.phonograph.model.Language
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import util.phonograph.utils.dateString

fun generateHTML(note: ReleaseMetadata, config: ReleaseNoteConfig): Map<Language, String> =
    buildMap {
        for (language in note.availableLanguages(config)) {
            if (language.changelogPath.isNullOrBlank()) continue
            put(
                language,
                generateHTMLImpl(note.version, note.timestamp, note.note(language)).joinToString("\n")
            )
        }
    }

fun generateHTMLNoteMinify(releaseMetadata: ReleaseMetadata, lang: Language): String =
    html {
        ordered(releaseMetadata.note(lang).items)
    }.map { it.trimStart() }.reduce { acc, s -> "$acc$s" }.replace("\n", "\\n")

private fun generateHTMLImpl(
    version: String,
    timestamp: Long,
    note: ReleaseMetadata.Note,
) = html {
    line(htmlHeader(version, timestamp))
    if (note.notice != null) {
        div {
            for (line in note.notice.lines()) {
                line(line)
            }
        }
    }
    div {
        ordered(note.items)
    }
}

private fun htmlHeader(version: String, timestamp: Long) =
    "<h4><b>$version</b> ${dateString(timestamp)}</h4>"