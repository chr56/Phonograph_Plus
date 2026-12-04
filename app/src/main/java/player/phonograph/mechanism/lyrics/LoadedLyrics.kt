/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.mechanism.lyrics

import player.phonograph.model.lyrics.ILyrics
import android.os.Parcelable
import kotlinx.parcelize.Parcelize


@Parcelize
class LoadedLyrics(val all: List<ILyrics>, val activated: Int) : Parcelable {

    operator fun get(index: Int): ILyrics = all[index]

    fun preferred(): ILyrics? = all.getOrNull(activated)

    inline fun filter(predicate: (ILyrics) -> Boolean): List<ILyrics> = all.filter(predicate)

    inline fun indexOfFirst(predicate: (ILyrics) -> Boolean): Int = all.indexOfFirst(predicate)

    inline fun <reified L> findFirst(): L? {
        for (lyric in all) {
            if (lyric is L) return lyric
        }
        return null
    }

    companion object {
        fun withAppended(old: LoadedLyrics, newLyrics: ILyrics): LoadedLyrics =
            LoadedLyrics(old.all + listOf(newLyrics), old.activated)

        fun withActivated(old: LoadedLyrics, index: Int): LoadedLyrics =
            LoadedLyrics(old.all, index)

        fun withActivated(old: LoadedLyrics, lyrics: ILyrics): LoadedLyrics {
            var activated = old.activated
            for ((i, item) in old.all.withIndex()) {
                if (item === lyrics) activated = i
            }
            return withActivated(old, activated)
        }
    }
}