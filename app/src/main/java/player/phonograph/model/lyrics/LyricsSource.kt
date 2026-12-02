/*
 * Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.model.lyrics

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

sealed interface LyricsSource : Parcelable {
    val source: String?

    @Parcelize
    data class Embedded(override val source: String) : LyricsSource

    @Parcelize
    data class ExternalPrecise(override val source: String) : LyricsSource

    @Parcelize
    data class ExternalDecorated(override val source: String) : LyricsSource

    @Parcelize
    data class ManuallyLoaded(override val source: String) : LyricsSource

    @Parcelize
    object Unknown : LyricsSource {
        override val source: String? get() = null
    }
}