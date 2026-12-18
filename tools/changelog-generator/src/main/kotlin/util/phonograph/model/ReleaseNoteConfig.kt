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
    @SerialName("github_url")
    val githubUrl: String,
    @SerialName("channels")
    val channels: List<Channel>,
    @SerialName("variants")
    val variants: List<Variant>,
    @SerialName("changelog")
    val changelog: Changelog,
    @SerialName("links")
    val links: Links,
    @SerialName("descriptions")
    val descriptions: Descriptions,
) {

    fun parseChannel(name: String): Channel =
        channels.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: throw IllegalStateException("Channel $name not registered!")


    fun channelWarningOf(channel: Channel): ChannelWarning? =
        descriptions.channelWarnings.firstOrNull { it.channel.equals(channel.name, ignoreCase = true) }

    @Serializable
    data class Channel(
        @SerialName("name")
        val name: String,
        @SerialName("tag_pattern")
        val tagPattern: String,
        @SerialName("flavor")
        val flavor: String,
        @SerialName("is_preview")
        val isPreview: Boolean = false,
    ) {

        fun tagFor(version: String): String = String.format(tagPattern, version)

    }

    @Serializable
    data class Variant(
        @SerialName("name")
        val name: String,
        @SerialName("target")
        val target: String,
        @SerialName("build_type")
        val buildType: String,
    )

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
        @SerialName("download_asset_pattern")
        val downloadAssetPattern: String,
        @SerialName("label_release")
        val labelRelease: String,
        @SerialName("label_pattern")
        val labelPattern: String,
    )

    @Serializable
    data class Descriptions(
        @SerialName("channel_warning")
        val channelWarnings: List<ChannelWarning>,
        @SerialName("signing_key_notice")
        val signingKeyNotice: LocalizedText,
        @SerialName("variants_section")
        val variantsSection: VariantsSection,
        @SerialName("overflow_message")
        val overflowMessage: String,
        @SerialName("prefix_commit_log")
        val prefixCommitLog: String,
        @SerialName("prefix_download_links")
        val prefixDownloadLinks: String,
    )

    @Serializable
    data class ChannelWarning(
        @SerialName("channel")
        val channel: String,
        @SerialName("alert_level")
        val alertLevel: String = "warning",
        @SerialName("message")
        val message: LocalizedText,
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
    )
}
