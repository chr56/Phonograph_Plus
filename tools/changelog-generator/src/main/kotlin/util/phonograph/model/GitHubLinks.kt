/*
 *  Copyright (c) 2022~2026 chr_56
 */

package util.phonograph.model

import util.phonograph.utils.TemplateContext
import util.phonograph.utils.version
import util.phonograph.utils.with

class GitHubLinks(private val baseUrl: String) {

    fun commit(hash: String): String = "$baseUrl/commit/$hash"

    fun compare(from: String, to: String): String = "$baseUrl/compare/$from...$to"

    fun release(tag: String): Release = Release(tag)

    inner class Release(val tag: String) {
        val url: String get() = "$baseUrl/releases/tag/$tag"

        fun compareFrom(previousTag: String): String =
            compare(previousTag, tag)

        fun download(filename: String): String =
            "$baseUrl/releases/download/$tag/$filename"

        fun variantDownloadLinks(
            config: ReleaseNoteConfig,
            metadata: ReleaseMetadata,
        ): List<VariantDownloadLink> {
            val channel = metadata.resolvedChannel(config)
            val context = TemplateContext()
                .version(metadata.version)
                .with(channel)
            val links = config.links
            return config.variants.map { variant ->
                val resolved = context.with(variant)
                val filename = resolved.render(links.downloadAssetPattern)
                VariantDownloadLink(
                    variant = variant.name,
                    label = resolved.render(links.labelPattern),
                    url = download(filename),
                )
            }
        }
    }
}

