/*
 *  Copyright (c) 2022~2023 chr_56
 */

package player.phonograph.mechanism.lyrics

import player.phonograph.debug
import player.phonograph.foundation.file.stripExtension
import player.phonograph.mechanism.metadata.read.JAudioTaggerExtractor
import player.phonograph.model.lyrics.ILyrics
import player.phonograph.model.lyrics.LrcLyrics
import player.phonograph.model.lyrics.LyricsInfo
import player.phonograph.model.lyrics.LyricsSource
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LyricsLoader {

    /**
     * Parse raw lyrics content into ILyrics
     */
    fun parse(raw: String, lyricsSource: LyricsSource): ILyrics =
        if (ActualLrcLyrics.probe(raw) > 0) {
            ActualLrcLyrics.from(raw, lyricsSource)
        } else {
            ActualTextLyrics.from(raw, lyricsSource)
        }

    /**
     * Search lyrics for [songFile]
     */
    suspend fun search(songFile: File, songTitle: String): LyricsInfo {
        // embedded
        val embedded = withContext(Dispatchers.IO) {
            val errors = mutableListOf<Throwable>()
            val lyrics = JAudioTaggerExtractor.extractLyrics(songFile.absolutePath) { errors.add(it) }
            val errorMessages = collectErrorMessages(songFile.path, errors)
            if (lyrics != null) {
                parse(lyrics, LyricsSource.Embedded(songFile.absolutePath))
            } else if (errorMessages != null) {
                // todo: avoid reporting error message by pretending lyrics
                ActualTextLyrics.from(errorMessages, LyricsSource.Embedded(songFile.absolutePath))
            } else {
                null
            }
        }

        // external
        val externalPrecise = withContext(Dispatchers.IO) {
            trySearch {
                searchExternalPreciseLyricsFiles(songFile).mapNotNull { file ->
                    val content = file.readText()
                    if (content.isNotEmpty()) parse(content, LyricsSource.ExternalPrecise(file.absolutePath)) else null
                }
            }
        }
        val externalVague = withContext(Dispatchers.IO) {
            trySearch {
                searchExternalVagueLyricsFiles(songFile, songTitle).mapNotNull { file ->
                    val content = file.readText()
                    if (content.isNotEmpty()) parse(content, LyricsSource.ExternalDecorated(file.absolutePath)) else null
                }
            }
        }

        // collect
        val all = listOfNotNull(embedded) + externalPrecise + externalVague
        val activated: Int = all.indexOfFirst { it is LrcLyrics }

        // end of fetching
        return LyricsInfo(all, activated)
    }

    private fun collectErrorMessages(path: String, errors: List<Throwable>): String? {
        if (errors.isNotEmpty()) {
            var result = "Failed to extract lyrics from ${path}:"
            for (error in errors) {
                val message = "\n${error.javaClass.simpleName}: ${error.message}"
                Log.i(TAG, message)
                Log.v(TAG, Log.getStackTraceString(error))
                result += message
            }
            return result
        }
        return null
    }

    private fun <T> trySearch(block: () -> List<T>): List<T> =
        try {
            block()
        } catch (e: Exception) {
            debug {
                Log.e(TAG, "Failed to fetch lyrics", e)
            }
            emptyList()
        }

    /**
     * search lyrics files associated with [songFile] precisely
     */
    fun searchExternalPreciseLyricsFiles(songFile: File): List<File> {
        val filename = stripExtension(songFile.absolutePath)
        val lrc = File("$filename.lrc").takeIf { it.exists() }
        val txt = File("$filename.txt").takeIf { it.exists() }
        return listOfNotNull(lrc, txt)
    }

    /**
     * search lyrics files associated with [songFile] vaguely
     */
    fun searchExternalVagueLyricsFiles(songFile: File, songTitle: String): List<File> {
        val dir = songFile.absoluteFile.parentFile ?: return emptyList()

        if (!dir.exists() || !dir.isDirectory) return emptyList()

        val fileName = stripExtension(songFile.name)
        val eFileName = Regex.escape(fileName)
        val eSongName = Regex.escape(songTitle)

        // vague pattern
        val vagueRegex =
            Regex(""".*[-;]?($eFileName|$eSongName)[-;]?.*\.(lrc|txt)""", RegexOption.IGNORE_CASE)

        // start list file under the same dir
        val files = try {
            val list = dir.list() ?: return emptyList()
            list.filter { name ->
                when {
                    "$fileName.lrc" == name  -> false
                    "$fileName.txt" == name  -> false
                    vagueRegex.matches(name) -> true
                    else                     -> false
                }
            }.map { File(dir, it) }
        } catch (e: Exception) {
            Log.v(TAG, "Failed to list files: ${e.message}")
            emptyList()
        }

        return if (files.isNotEmpty()) {
            debug {
                Log.v(TAG, files.fold("All lyrics found:") { acc, str -> "${str.path};$acc" })
            }
            files
        } else {
            emptyList()
        }
    }

    private const val TAG = "LyricsLoader"

}
