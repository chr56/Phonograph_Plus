/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph.model

import kotlinx.serialization.Serializable

@Serializable
data class ReleaseMetadata(
    val version: String,
    val versionCode: Int,
    val timestamp: Long,
    val channel: String,
    val warning: Warning? = null,
    val notes: Notes,
    val previousVersion: String,
    val previousChannel: String,
) {

    fun resolvedChannel(config: ReleaseNoteConfig): ReleaseNoteConfig.Channel =
        config.parseChannel(channel)

    fun tag(config: ReleaseNoteConfig): String =
        resolvedChannel(config).tagFor(version)

    fun previousTag(config: ReleaseNoteConfig): String =
        config.parseChannel(previousChannel).tagFor(previousVersion)

    fun language(lang: Language): Notes.Note = notes.language(lang)


    @Serializable
    data class Warning(
        val en: String? = null,
        val zh: String? = null,
    )

    @Serializable
    data class Notes(
        val en: Note,
        val zh: Note,
    ) {

        fun language(lang: Language): Note =
            when (lang) {
                Language.EN -> en
                Language.ZH -> zh
            }

        @Serializable
        data class Note(
            val notice: String? = null,
            val highlights: List<String> = emptyList(),
            val items: List<String> = emptyList(),
        )
    }
}