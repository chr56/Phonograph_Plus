/*
 * Copyright (c) 2022~2025 chr_56
 */

package player.phonograph.model.lyrics

import android.os.Parcelable

interface ILyrics : Parcelable {
    val title: String
    val source: LyricsSource

    /**
     * Presentable text including all lines for the lyrics
     */
    fun textualLyrics(): String


    /**
     * The number of lines
     */
    val lyricsLineCount: Int

    /**
     * Get one line of lyrics by line number
     * @return lyric line
     */
    operator fun get(line: Int): String?
}

interface ISyncLyrics : ILyrics {

    /**
     * total duration in millisecond
     */
    val totalMillisecond: Long

    /**
     * offset in millisecond
     */
    val offsetMillisecond: Long


    /**
     * Get one line of lyrics by given timestamp
     * @param timestamp timestamp in millisecond
     * @return nearliest line of lyrics and duration in millisecond
     */
    fun getLine(timestamp: Int): Pair<String, Long>

    /**
     * Search line number by timeStamp
     * @param timestamp timestamp in millisecond
     * @return nearliest line number
     */
    fun getLineNumber(timestamp: Int): Int

    /**
     * Get timestamp in millisecond by line number
     * @param line line number
     * @return timestamp in millisecond
     */
    fun getTimestamp(line: Int): Int

}

interface TextLyrics : ILyrics, AbsLyrics

interface LrcLyrics : ILyrics, ISyncLyrics, AbsLyrics


const val DEFAULT_LYRICS_TITLE = "Lyrics"


// todo: never exposure container arrays
// todo: retire AbsLyrics (need to be refactored entirely)
sealed interface AbsLyrics : ILyrics {

    val lyricsLineArray: Array<String>
    val lyricsTimeArray: IntArray

    companion object {
        const val DEFAULT_TITLE = "Lyrics"
    }
}