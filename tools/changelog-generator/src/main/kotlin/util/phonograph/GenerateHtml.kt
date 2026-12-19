/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph

import util.phonograph.html.generateHTML
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig

fun generateHtml(model: ReleaseMetadata, config: ReleaseNoteConfig) {
    val html = generateHTML(model, config)
    for ((lang, text) in html) {
        println("Language ${lang.id}(${lang.locale}):")
        println(text)
    }
}