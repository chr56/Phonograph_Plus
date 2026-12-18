/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReleaseNoteConfig(
    @SerialName("max_kept_item_count")
    val maxKeptItemCount: Int,
    @SerialName("changelog")
    val changelog: Changelog,
    @SerialName("links")
    val links: Links,
    @SerialName("descriptions")
    val descriptions: Descriptions,
) {

    @Serializable
    data class Changelog(
        @SerialName("paths")
        val paths: ChangelogPaths,
    )

    @Serializable
    data class ChangelogPaths(
        @SerialName("en")
        val en: String,
        @SerialName("zh")
        val zh: String,
    )

    @Serializable
    data class Links(
        @SerialName("github_repository_url")
        val githubRepositoryUrl: String,
        @SerialName("download_asset_pattern")
        val downloadAssetPattern: String,
        @SerialName("labels")
        val labels: LinkLabels,
    )

    @Serializable
    data class LinkLabels(
        @SerialName("release")
        val release: String,
        @SerialName("modern")
        val modern: String,
        @SerialName("modernIntermediate")
        val modernIntermediate: String,
        @SerialName("legacy")
        val legacy: String,
    )

    @Serializable
    data class Descriptions(
        @SerialName("overflow_message")
        val overflowMessage: String,
        @SerialName("commit_log_prefix")
        val commitLogPrefix: String,
        @SerialName("version_warning_messages")
        val versionWarningMessages: VersionWarningMessages,
        @SerialName("signing_key_notice")
        val signingKeyNotice: LocalizedText,
        @SerialName("variants_section")
        val variantsSection: VariantsSection,
    )

    @Serializable
    data class VersionWarningMessages(
        @SerialName("preview")
        val preview: LocalizedText,
        @SerialName("eap")
        val eap: LocalizedText,
    )

    @Serializable
    data class LocalizedText(
        @SerialName("en")
        val en: String,
        @SerialName("zh")
        val zh: String,
    )

    @Serializable
    data class VariantsSection(
        @SerialName("title")
        val title: String,
        @SerialName("body")
        val body: String,
        @SerialName("download_links_template")
        val downloadLinksTemplate: String,
    )
}
