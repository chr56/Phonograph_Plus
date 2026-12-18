/*
 *  Copyright (c) 2022~2025 chr_56
 */

package util.phonograph.model.constants

import util.phonograph.model.ReleaseNoteConfig

fun releaseLink(links: ReleaseNoteConfig.Links, version: String) =
    "${links.githubRepositoryUrl}/releases/tag/$version"

fun downloadLink(links: ReleaseNoteConfig.Links, tag: String, version: String, variant: String) =
    "${links.githubRepositoryUrl}/releases/download/$tag/${String.format(links.downloadAssetPattern, version, variant)}"

fun compareLink(links: ReleaseNoteConfig.Links, fromTag: String, toTag: String): String =
    "${links.githubRepositoryUrl}/compare/$fromTag...$toTag"
