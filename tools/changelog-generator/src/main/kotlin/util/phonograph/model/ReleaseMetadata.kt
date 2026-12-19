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
    val warning: LocalizedText? = null,
    val notes: Localized<Note>,
    val previousVersion: String,
    val previousChannel: String,
) {

    fun resolvedChannel(config: ReleaseNoteConfig): ReleaseNoteConfig.Channel =
        config.parseChannel(channel)

    fun tag(config: ReleaseNoteConfig): String =
        resolvedChannel(config).tagFor(version)

    fun previousTag(config: ReleaseNoteConfig): String =
        config.parseChannel(previousChannel).tagFor(previousVersion)

    fun availableLanguages(config: ReleaseNoteConfig): List<Language> =
        notes.availableLanguages(config.languages)

    fun note(language: Language): Note = notes.getValue(language.id)

    @Serializable
    data class Note(
        val notice: String? = null,
        val highlights: List<String> = emptyList(),
        val items: List<String> = emptyList(),
    )
}