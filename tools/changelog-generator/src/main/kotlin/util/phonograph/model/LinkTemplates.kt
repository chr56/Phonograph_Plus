/*
 *  Copyright (c) 2022~2026 chr_56
 */

package util.phonograph.model

fun releaseLink(githubUrl: String, version: String) =
    "$githubUrl/releases/tag/$version"

fun downloadLink(githubUrl: String, tag: String, filename: String) =
    "$githubUrl/releases/download/$tag/${filename}"

fun compareLink(githubUrl: String, fromTag: String, toTag: String): String =
    "$githubUrl/compare/$fromTag...$toTag"

fun variantDownloadLinks(config: ReleaseNoteConfig, metadata: ReleaseMetadata): List<VariantDownloadLink> {
    val channel = metadata.resolvedChannel(config)
    val tag = channel.tagFor(metadata.version)
    return config.variants.map { variant -> downloadLink(variant, config, tag, metadata, channel) }
}

private fun downloadLink(
    variant: ReleaseNoteConfig.Variant,
    config: ReleaseNoteConfig,
    tag: String,
    metadata: ReleaseMetadata,
    channel: ReleaseNoteConfig.Channel,
): VariantDownloadLink = VariantDownloadLink(
    name = variant.name,
    url = downloadLink(
        githubUrl = config.githubUrl,
        tag = tag,
        filename = assetFileName(
            pattern = config.links.downloadAssetPattern,
            version = metadata.version,
            variant = variantQualifierOf(variant, channel),
        ),
    ),
)

private fun assetFileName(pattern: String, version: String, variant: String): String =
    String.format(pattern, version, variant)

private fun variantQualifierOf(variant: ReleaseNoteConfig.Variant, channel: ReleaseNoteConfig.Channel): String =
    "${variant.target}${channel.flavor}${variant.buildType}"