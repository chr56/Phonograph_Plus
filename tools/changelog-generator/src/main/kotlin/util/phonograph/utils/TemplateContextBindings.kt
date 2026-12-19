/*
 *  Copyright (c) 2022~2026 chr_56
 */

package util.phonograph.utils

import util.phonograph.model.ReleaseNoteConfig.Channel
import util.phonograph.model.ReleaseNoteConfig.Variant

fun TemplateContext.version(version: String): TemplateContext =
    with("version" to version)

fun TemplateContext.with(channel: Channel): TemplateContext = with(
    "channel_name" to channel.name,
    "channel_flavor" to channel.flavor,
)

fun TemplateContext.with(variant: Variant): TemplateContext {
    val base = with(
        "variant_name" to variant.name,
        "build_type" to variant.buildType,
    )
    return base.with("variant_identifier" to base.render(variant.identifier))
}
