/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

typealias LanguageId = String
typealias Localized<T> = Map<LanguageId, T>
typealias LocalizedText = Localized<String>

@Serializable
data class Language(
    @SerialName("id")
    val id: LanguageId,
    @SerialName("locale")
    val locale: String,
    @SerialName("json_key")
    val jsonKey: String,
    @SerialName("changelog_path")
    val changelogPath: String? = null,
) {
    val heading: String get() = id.uppercase()
}

fun <T> Localized<T>.valuesFor(languages: List<Language>): List<T> =
    languages.mapNotNull { this[it.id] }

fun <T> Localized<T>.availableLanguages(languages: List<Language>): List<Language> =
    languages.filter { containsKey(it.id) }

fun LocalizedText.translationsFor(languages: List<Language>): String? =
    valuesFor(languages)
        .takeIf { it.isNotEmpty() }
        ?.joinToString("\n")
