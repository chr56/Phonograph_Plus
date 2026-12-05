/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.mechanism.lyrics

import player.phonograph.debug
import player.phonograph.foundation.file.stripExtension
import player.phonograph.mechanism.metadata.read.JAudioTaggerExtractor
import player.phonograph.model.lyrics.ILyrics
import player.phonograph.model.lyrics.LrcLyrics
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
    suspend fun search(songFile: File, songTitle: String): LoadedLyrics {
        val embedded = withContext(Dispatchers.IO) { loadEmbedded(songFile) }
        val external = withContext(Dispatchers.IO) { loadExternal(songFile, songTitle) }

        // collect
        val all = listOfNotNull(embedded) + external
        val activated: Int = all.indexOfFirst { it is LrcLyrics }

        // end of fetching
        return LoadedLyrics(all, activated)
    }

    private fun loadEmbedded(songFile: File): ILyrics? {
        val errors = mutableListOf<Throwable>()
        val lyrics = JAudioTaggerExtractor.extractLyrics(songFile.absolutePath) { errors.add(it) }
        val errorMessages = collectErrorMessages(songFile.path, errors)
        return if (lyrics != null) {
            parse(lyrics, LyricsSource.Embedded(songFile.absolutePath))
        } else if (errorMessages != null) {
            // todo: avoid reporting error message by pretending lyrics
            ActualTextLyrics.from(errorMessages, LyricsSource.Embedded(songFile.absolutePath))
        } else {
            null
        }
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

    private fun loadExternal(songFile: File, songTitle: String): List<ILyrics> = try {
        val externalLyricsMap = searchExternalLyrics(songFile, songTitle, exactly = true, fuzzy = true)
        externalLyricsMap.mapNotNull { (file, source) -> loadExternalFile(file, source) }
    } catch (e: Exception) {
        debug {
            Log.e(TAG, "Failed to fetch lyrics:", e)
        }
        emptyList()
    }

    private fun loadExternalFile(file: File, source: LyricsSource): ILyrics? = try {
        val content = file.readText()
        if (content.isNotEmpty()) parse(content, source) else null
    } catch (e: Exception) {
        debug {
            Log.e(TAG, "Failed to load lyrics from ${file.path}:", e)
        }
        null
    }

    /**
     * Search external lyrics files associated with [songFile].
     */
    fun searchExternalLyrics(
        songFile: File,
        songTitle: String = "",
        exactly: Boolean,
        fuzzy: Boolean,
    ): Map<File, LyricsSource> {
        val results = linkedMapOf<File, LyricsSource>()
        if (exactly) {
            val filename = stripExtension(songFile.absolutePath)
            listOf(File("$filename.lrc"), File("$filename.txt"))
                .filter { it.exists() }
                .forEach { results[it] = LyricsSource.ExternalPrecise(it.absolutePath) }
        }
        if (!fuzzy) return results

        val dir = songFile.absoluteFile.parentFile ?: return results

        if (!dir.exists() || !dir.isDirectory) return results

        val fileName = stripExtension(songFile.name)
        val searchTerms = listOf(fileName, songTitle).filter { it.isNotBlank() }.distinct()
        if (searchTerms.isEmpty()) return results

        // start list file under the same dir
        val files = try {
            val list = dir.list() ?: return results
            list.filter { name ->
                if ("$fileName.lrc" == name || "$fileName.txt" == name) return@filter false
                val supportedExtension =
                    name.endsWith(".lrc", ignoreCase = true) || name.endsWith(".txt", ignoreCase = true)
                supportedExtension && searchTerms.any { stripExtension(name).contains(it, ignoreCase = true) }
            }.map { File(dir, it) }
        } catch (e: Exception) {
            Log.v(TAG, "Failed to list files: ${e.message}")
            emptyList()
        }

        if (files.isNotEmpty()) {
            debug {
                Log.v(TAG, files.fold("All lyrics found:") { acc, str -> "${str.path};$acc" })
            }
            files.forEach { results[it] = LyricsSource.ExternalDecorated(it.absolutePath) }
        }
        return results
    }

    private const val TAG = "LyricsLoader"

}
