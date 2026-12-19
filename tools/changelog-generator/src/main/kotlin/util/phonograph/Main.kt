/*
 *  Copyright (c) 2023 chr_56
 */

package util.phonograph

import util.phonograph.html.updateChangelogs
import util.phonograph.model.ReleaseMetadata
import util.phonograph.model.ReleaseNoteConfig
import util.phonograph.utils.yamlParser
import kotlinx.serialization.decodeFromString
import java.io.File

fun main(args: Array<String>) {
    if (args.isEmpty()) {
        println("No Command!")
    } else {
        val command = args.first()
        val parameters = args.drop(1)
        process(command, parameters)
    }
}

fun process(command: String, parameters: List<String>) {
    if (parameters.size >= 2) {
        val rootPath = parameters[0]
        val sourcePath = parameters[1]
        println("Parse Release Metadata ...")
        val model = parseReleaseMetadataYaml(File("$rootPath/$sourcePath"))
        val config = parseReleaseNoteConfigYaml(File(rootPath, RELEASE_NOTE_CONFIG_FILE))
        println("Process ...")
        when (command) {
            CMD_GENERATE_GITHUB_RELEASE_NOTE -> generateGithubReleaseNote(model, "$rootPath/${parameters[2]}", config)
            CMD_GENERATE_ESCAPED_MARKDOWN    -> generateEscapedMarkdownReleaseNote(model, "$rootPath/${parameters[2]}", config)
            CMD_GENERATE_VERSION_JSON        -> generateVersionJson(model, "$rootPath/${parameters[2]}", config)
            CMD_GENERATE_HTML                -> generateHtml(model, config)
            CMD_GENERATE_FDROID_METADATA     -> generateFdroidMetadata(model, rootPath, config)
            CMD_REFRESH_CHANGELOGS           -> updateChangelogs(model, File(rootPath), config)
            else                             -> println("Unknown command")
        }
    } else {
        throw IllegalArgumentException("No Release Note file parameters!")
    }
}

fun parseReleaseMetadataYaml(file: File): ReleaseMetadata {
    val text = file.readText()
    val metadata = yamlParser.decodeFromString<ReleaseMetadata>(text)
    println(metadata)
    return metadata
}

fun parseReleaseNoteConfigYaml(file: File): ReleaseNoteConfig {
    val text = file.readText()
    return yamlParser.decodeFromString<ReleaseNoteConfig>(text).apply { validate() }
}

private const val RELEASE_NOTE_CONFIG_FILE = "ReleaseNote.config.yaml"

const val CMD_GENERATE_GITHUB_RELEASE_NOTE = "GenerateGithubReleaseNote"
const val CMD_GENERATE_ESCAPED_MARKDOWN = "GenerateEscapedMarkdownReleaseNote"
const val CMD_GENERATE_VERSION_JSON = "GenerateVersionJson"
const val CMD_GENERATE_HTML = "GenerateHTML"
const val CMD_GENERATE_FDROID_METADATA = "GenerateFdroidMetadata"
const val CMD_REFRESH_CHANGELOGS = "RefreshChangelogs"