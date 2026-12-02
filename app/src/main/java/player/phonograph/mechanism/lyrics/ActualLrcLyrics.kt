/*
 *  Copyright (c) 2022~2025 chr_56
 */

@file:Suppress("RegExpRedundantEscape")

package player.phonograph.mechanism.lyrics

import player.phonograph.App
import player.phonograph.foundation.error.warning
import player.phonograph.model.lyrics.DEFAULT_LYRICS_TITLE
import player.phonograph.model.lyrics.LrcLyrics
import player.phonograph.model.lyrics.LyricsSource
import androidx.core.util.size
import androidx.core.util.valueIterator
import android.util.SparseArray
import kotlinx.parcelize.Parcelize
import java.util.regex.Pattern

@Parcelize
data class ActualLrcLyrics(
    private val lyrics: SparseArray<String>,
    override val source: LyricsSource,
    override var title: String = DEFAULT_LYRICS_TITLE,
    override val offsetMillisecond: Long = 0,
    override val totalMillisecond: Long = -1,
) : LrcLyrics {

    override val lyricsLineCount: Int get() = lyrics.size

    override fun textualLyrics(): String {
        val stringBuilder = StringBuilder()
        for (line in lyrics.valueIterator()) {
            stringBuilder.append(line.trim()).append("\r\n")
        }
        return stringBuilder.toString()
    }

    override fun get(line: Int): String? = lyrics.valueAt(line)

    override fun getLine(timestamp: Int): Pair<String, Long> {
        val index = getLineNumber(timestamp)
        if (index < 0) return "" to -1

        val currentLine = lyrics.valueAt(index).replace(LINE_BREAK_PATTERN, "\n")
        val length: Long =
            if (index + 1 < lyrics.size) {
                lyrics.keyAt(index + 1).toLong() - lyrics.keyAt(index)
            } else {
                totalMillisecond - lyrics.keyAt(index)
            }
        return currentLine to if (length in 1..totalMillisecond) length else -1
    }

    override fun getLineNumber(timestamp: Int): Int {
        if (totalMillisecond != -1L && timestamp >= totalMillisecond) {
            warning(App.instance, TAG, ERR_MSG_TIMESTAMP_OVERFLOWED)
            return -1
        }

        val ms = timestamp + offsetMillisecond + TIME_OFFSET_MS
        return binSearch(ms, 0, lyrics.size)
    }

    private tailrec fun binSearch(time: Long, from: Int, until: Int): Int {
        if (from >= until) return from - 1
        val mid = (from + until) ushr 1
        return if (lyrics.keyAt(mid) <= time) {
            binSearch(time, mid + 1, until)
        } else {
            binSearch(time, from, mid)
        }
    }

    override fun getTimestamp(line: Int): Int = lyrics.keyAt(line)

    companion object {
        private const val TAG = "LrcLyrics"
        private const val ERR_MSG_TIMESTAMP_OVERFLOWED =
            "Timestamp is over the total lyrics length: lyrics might be mismatched, please check up."

        fun probe(raw: String): Int {
            val sequence = raw.lineSequence()
            val iterator = sequence.iterator()

            val regex = Regex(LRC_PROBE)

            var score = 0
            var confidence = 1
            while (confidence < 10 && iterator.hasNext()) {
                val line = iterator.next()
                if (line.isNotBlank()) {
                    confidence++
                    if (regex.matches(line)) score++ else score--
                }
            }
            return score
        }

        fun from(raw: String, source: LyricsSource = LyricsSource.Unknown): ActualLrcLyrics { // raw data:
            //
            val rawLines = raw.lineSequence()
            var offset: Long = 0
            var totalTime: Long = -1
            var title: String = DEFAULT_LYRICS_TITLE
            // data to Return:
            //
            val lyrics: SparseArray<String> = SparseArray()

            // Parse start
            for (line in rawLines) {
                // blank line ?
                if (line.isBlank()) {
                    continue
                }
                // parse metadata of lyric
                val attrMatcher = LRC_ATTRIBUTE_PATTERN.matcher(line)
                if (attrMatcher.find()) {
                    val attr = attrMatcher.group(1).orEmpty().trim { it <= ' ' }.lowercase()
                    val value = attrMatcher.group(2).orEmpty().trim { it <= ' ' }
                    when (attr) {
                        "offset" -> offset = value.toLongOrNull() ?: offset
                        "length" -> totalTime = value.toLongOrNull() ?: totalTime
                        "ti"     -> title = value
                        // todo: lyric: parse more attributes
                    }
                }
                // parse lyric lines
                val matcher = LRC_LINE_PATTERN.matcher(line)
                if (matcher.find()) {
                    val time: String? = matcher.group(1)
                    val text: String? = matcher.group(2)
                    var timestamp = 0

                    // Time
                    try { // todo: null safe?
                        val timeMatcher = LRC_TIME_PATTERN.matcher(time!!)
                        while (timeMatcher.find()) {
                            var m = 0
                            var s = 0f
                            try { // todo [lyric parse] fix null safe in line parse
                                m = timeMatcher.group(1)!!.toInt()
                                s = timeMatcher.group(2)!!.toFloat()
                            } catch (ex: NumberFormatException) {
                                ex.printStackTrace()
                            }
                            timestamp = ((s * LRC_SECONDS_TO_MS_MULTIPLIER).toInt() + m * LRC_MINUTES_TO_MS_MULTIPLIER)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    // Write to var
                    val existed = lyrics.get(timestamp)
                    if (existed == null) {
                        lyrics.put(timestamp, text.orEmpty())
                    } else {
                        lyrics.put(timestamp, existed + '\n' + text)
                    }
                }
            } // loop_end

            // create lyrics
            return ActualLrcLyrics(lyrics, source, title, offset, totalTime)
        }

        private val LRC_LINE_PATTERN = Pattern.compile("((?:\\[.*?\\])+)(.*)")
        private val LRC_TIME_PATTERN = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]")
        private val LRC_ATTRIBUTE_PATTERN = Pattern.compile("\\[(\\D+):(.+)\\]")
        private val LINE_BREAK_PATTERN = Regex("""\\[nNrR]""")
        private const val LRC_PROBE = """(?:\[\d+:\d+(?:\.\d+)?\])+\s*.*"""
        private const val LRC_SECONDS_TO_MS_MULTIPLIER = 1000f
        private const val LRC_MINUTES_TO_MS_MULTIPLIER = 60000
        private const val TIME_OFFSET_MS = 400
    }

}

