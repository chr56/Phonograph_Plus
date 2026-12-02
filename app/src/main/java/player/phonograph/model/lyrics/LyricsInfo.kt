/*
 *  Copyright (c) 2022~2023 chr_56
 */

package player.phonograph.model.lyrics

import android.os.Parcelable
import kotlinx.parcelize.Parcelize


@Parcelize
data class LyricsInfo(
    private val lyricsList: List<ILyrics>,
    private val activatedLyricsNumber: Int,
) : Parcelable, List<ILyrics> by lyricsList {


    fun firstLrcLyrics(): LrcLyrics? = findFirst<LrcLyrics>()
    fun firstTextLyrics(): TextLyrics? = findFirst<TextLyrics>()
    fun allLyricsFrom(source: LyricsSource): List<ILyrics> = lyricsList.filter { it.source == source }
    fun firstLyricsFrom(source: LyricsSource): ILyrics? = allLyricsFrom(source).firstOrNull()
    fun availableSources(): Set<LyricsSource> = lyricsList.map { it.source }.toSet()
    val activatedLyrics: ILyrics? get() = lyricsList.getOrNull(activatedLyricsNumber)

    fun isActive(index: Int) = index == activatedLyricsNumber

    private inline fun <reified L> findFirst(): L? {
        for (lyric in lyricsList) {
            if (lyric is L) return lyric
        }
        return null
    }

    companion object {

        fun withAppended(old: LyricsInfo, newLyrics: ILyrics): LyricsInfo =
            LyricsInfo(
                old.lyricsList + listOf(newLyrics),
                old.activatedLyricsNumber
            )

        fun withActivated(old: LyricsInfo, index: Int): LyricsInfo =
            LyricsInfo(
                old.lyricsList,
                index
            )

        fun withActivated(old: LyricsInfo, lyrics: ILyrics): LyricsInfo? {
            var index = -1
            for ((i, l) in old.lyricsList.withIndex()) {
                if (l === lyrics) index = i
            }
            return if (index > -1) withActivated(old, index) else null
        }
    }
}