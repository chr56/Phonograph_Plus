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

    val notes = generateHTML(model)
    val channel = model.resolvedChannel(config)

    for ((lang, note) in notes) {
        if (channel.isPreview) {
            updatePreviewChangelog(rootDir, lang, note, config)
        } else {
            updateStableChangelog(rootDir, lang, note, config)
        }
    }

}

fun updateStableChangelog(rootDir: File, lang: Language, releaseNote: String, config: ReleaseNoteConfig) {
    updateChangelog(changelogFile(rootDir, lang, config)) { changelogHTML ->
        changelogHTML.clearPreviewChangelog()
        changelogHTML.insertLatestChangelog(releaseNote.lines())
    }
}

fun updatePreviewChangelog(rootDir: File, lang: Language, releaseNote: String, config: ReleaseNoteConfig) {
    updateChangelog(changelogFile(rootDir, lang, config)) { changelogHTML ->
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

fun changelogFile(rootDir: File, lang: Language, config: ReleaseNoteConfig): File =
    when (lang) {
        Language.EN -> File(rootDir, config.changelog.paths.en)
        Language.ZH -> File(rootDir, config.changelog.paths.zh)
    }
