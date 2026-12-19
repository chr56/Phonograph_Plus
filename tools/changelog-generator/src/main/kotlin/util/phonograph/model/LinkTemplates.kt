/*
 *  Copyright (c) 2022~2026 chr_56
 */

package util.phonograph.model

import util.phonograph.utils.TemplateContext
import util.phonograph.utils.with
import util.phonograph.utils.version

fun releaseLink(baseUrl: String, version: String) =
    "$baseUrl/releases/tag/$version"

fun downloadLink(baseUrl: String, tag: String, filename: String) =
    "$baseUrl/releases/download/$tag/${filename}"

fun compareLink(baseUrl: String, fromTag: String, toTag: String): String =
    "$baseUrl/compare/$fromTag...$toTag"

fun variantDownloadLinks(config: ReleaseNoteConfig, metadata: ReleaseMetadata): List<VariantDownloadLink> {
    val channel = metadata.resolvedChannel(config)
    val context = TemplateContext()
        .version(metadata.version)
        .with(channel)
    val tag = context.render(channel.tagPattern)
    val links = config.links
    return config.variants.map { variant ->
        val resolved = context.with(variant)
        val filename = resolved.render(links.downloadAssetPattern)
        VariantDownloadLink(
            variant = variant.name,
            label = resolved.render(links.labelPattern),
            url = downloadLink(config.githubUrl, tag, filename),
        )
    }
}
