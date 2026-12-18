/*
 *  Copyright (c) 2022~2023 chr_56
 */

package util.phonograph.output

import util.phonograph.html.generateHTMLNoteMinify
import util.phonograph.model.Language
import util.phonograph.model.OutputFormat
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import util.phonograph.model.VersionJson
import util.phonograph.model.releaseLink
import util.phonograph.model.variantDownloadLinks
import util.phonograph.utils.jsonParser
import java.io.File
import java.io.Writer

class VersionJsonOutput(
    versionJsonFile: File,
    private val metadata: ReleaseMetadata,
    private val config: ReleaseNoteConfig,
) : OutputFormat {

    private val versionJson: VersionJson = jsonParser.decodeFromString(versionJsonFile.readText())

    private fun ReleaseMetadata.toVersionJsonItem(): VersionJson.Item =
        VersionJson.Item(
            channel = resolvedChannel(config).flavor.lowercase(),
            versionName = version,
            versionCode = versionCode,
            date = timestamp,
            link = links(),
            releaseNote = VersionJson.Item.ReleaseNote(
                zh = generateHTMLNoteMinify(this, Language.ZH),
                en = generateHTMLNoteMinify(this, Language.EN),
            )
        )

    private fun ReleaseMetadata.links(): List<VersionJson.Item.Link> {
        val releaseLink =
            VersionJson.Item.Link(
                name = config.links.labelRelease,
                url = releaseLink(config.githubUrl, tag(config)),
            )
        val variantLinks = variantDownloadLinks(config, this).map { link ->
            VersionJson.Item.Link(
                name = String.format(config.links.labelPattern, link.name),
                url = link.url,
            )
        }
        return listOf(releaseLink) + variantLinks
    }

    private fun updateVersionJson(oldVersionJson: VersionJson): VersionJson {
        // new item
        val newVersionJsonItem = metadata.toVersionJsonItem()

        // with old items
        val allItems = mutableListOf(newVersionJsonItem).also { it.addAll(oldVersionJson.versions) }

        // process
        val items =
            allItems
                .distinctBy { it.date } // distinct by time
                .groupBy { it.channel } // group by channel
                .flatMap { (_, g) ->
                    g.sortedByDescending { it.date }
                        .take(config.maxKeptItemCount)
                }.sortedByDescending { it.date } // sort by time

        // create new
        return VersionJson(items)
    }


    override fun write(target: Writer) {
        val updatedVersionJson = updateVersionJson(versionJson)
        val string = jsonParser.encodeToString(updatedVersionJson)
        target.write(string)
    }


}