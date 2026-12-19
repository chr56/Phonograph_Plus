/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph.html

import util.phonograph.model.Language
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import kotlin.collections.iterator
import java.io.File

fun updateChangelogs(model: ReleaseMetadata, rootDir: File, config: ReleaseNoteConfig) {
    require(rootDir.exists() && rootDir.isDirectory)

    val notes = generateHTML(model, config)
    val channel = model.resolvedChannel(config)

    for ((lang, note) in notes) {
        if (channel.isPreview) {
            updatePreviewChangelog(rootDir, lang, note)
        } else {
            updateStableChangelog(rootDir, lang, note)
        }
    }

}

fun updateStableChangelog(rootDir: File, lang: Language, releaseNote: String) {
    updateChangelog(changelogFile(rootDir, lang)) { changelogHTML ->
        changelogHTML.clearPreviewChangelog()
        changelogHTML.insertLatestChangelog(releaseNote.lines())
    }
}

fun updatePreviewChangelog(rootDir: File, lang: Language, releaseNote: String) {
    updateChangelog(changelogFile(rootDir, lang)) { changelogHTML ->
        changelogHTML.insertPreviewChangelog(releaseNote.lines())
    }
}

private inline fun updateChangelog(file: File, block: (ChangelogsHTML) -> Unit) {
    require(file.exists() && file.isFile)
    val fullChangelog = file.readText()
    val html = ChangelogsHTML.parse(fullChangelog)
    block(html)
    file.outputStream().use { fileOutputStream ->
        fileOutputStream.writer().use {
            it.write(html.output())
            it.flush()
        }
    }
}

fun changelogFile(rootDir: File, lang: Language): File =
    File(rootDir, requireNotNull(lang.changelogPath))
