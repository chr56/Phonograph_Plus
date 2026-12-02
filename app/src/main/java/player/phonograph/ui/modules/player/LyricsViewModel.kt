/*
 *  Copyright (c) 2022~2023 chr_56
 */

package player.phonograph.ui.modules.player

import player.phonograph.foundation.permission.StoragePermissionChecker
import player.phonograph.mechanism.lyrics.LyricsLoader
import player.phonograph.model.Song
import player.phonograph.model.lyrics.ILyrics
import player.phonograph.model.lyrics.LYRICS_ALIGN_CENTER
import player.phonograph.model.lyrics.LyricsInfo
import player.phonograph.model.lyrics.LyricsSource
import player.phonograph.settings.Keys
import player.phonograph.settings.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class LyricsViewModel : ViewModel() {

    private var _lyricsInfo: MutableStateFlow<LyricsInfo?> = MutableStateFlow(null)
    val lyricsInfo get() = _lyricsInfo.asStateFlow()

    val hasLyrics get() = !_lyricsInfo.value.isNullOrEmpty()

    private suspend fun replace(lyricsInfo: LyricsInfo?) {
        _lyricsInfo.emit(lyricsInfo)
    }

    private suspend fun activate(lyrics: ILyrics) {
        val existed = this@LyricsViewModel.lyricsInfo.value
        val info = if (existed != null) LyricsInfo.withActivated(existed, lyrics) else LyricsInfo(listOf(lyrics), 0)
        _lyricsInfo.emit(info)
    }

    private suspend fun activate(position: Int) {
        val existed = this@LyricsViewModel.lyricsInfo.value
        if (existed != null)
            _lyricsInfo.emit(LyricsInfo.withActivated(existed, position))
    }

    private suspend fun append(lyrics: ILyrics) {
        delay(1000)
        val existed = this@LyricsViewModel.lyricsInfo.value
        val info = if (existed != null) LyricsInfo.withAppended(existed, lyrics) else LyricsInfo(listOf(lyrics), 0)
        _lyricsInfo.emit(info)
    }

    private var loadLyricsJob: Job? = null
    /**
     * start load all possible lyrics for [song]
     */
    fun loadLyricsFor(context: Context, song: Song) {
        // cancel old song's lyrics after switching
        loadLyricsJob?.cancel()
        // load new lyrics
        loadLyricsJob = viewModelScope.launch {
            val enableLyrics = Settings(context)[Keys.enableLyrics].read()
            if (enableLyrics) {
                if (StoragePermissionChecker.hasStorageReadPermission(context)) {
                    replace(LyricsLoader.search(File(song.data), song.title))
                }
            }
        }
    }

    /**
     * replace current activated lyrics with [lyrics]
     */
    suspend fun activateLyrics(lyrics: ILyrics) {
        activate(lyrics)
    }

    /**
     * replace current activated lyrics with the [position]th one
     */
    suspend fun activateLyrics(position: Int) {
        activate(position)
    }

    /**
     * append a new lyrics from [uri] to current
     */
    suspend fun appendLyricsFrom(context: Context, uri: Uri) {
        val lyrics = context.contentResolver.openInputStream(uri)?.use { inputStream ->
            inputStream.reader().use {
                LyricsLoader.parse(it.readText(), LyricsSource.ManuallyLoaded(uri.toString()))
            }
        }
        if (lyrics != null) append(lyrics)
    }

    private var _requireLyricsFollowing: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val requireLyricsFollowing get() = _requireLyricsFollowing.asStateFlow()

    fun updateRequireLyricsFollowing(newState: Boolean) {
        _requireLyricsFollowing.update { newState }
    }

    private var _showSynchronizedLyrics: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val showSynchronizedLyrics get() = _showSynchronizedLyrics.asStateFlow()

    private var _coverLyricsSize: MutableStateFlow<Float> = MutableStateFlow(22f)
    val coverLyricsSize get() = _coverLyricsSize.asStateFlow()
    private var _coverLyricsAlign: MutableStateFlow<String> = MutableStateFlow(LYRICS_ALIGN_CENTER)
    val coverLyricsAlign get() = _coverLyricsAlign.asStateFlow()

    private var watchJob: Job? = null
    fun observeSettings(context: Context) {
        watchJob?.cancel()
        watchJob = viewModelScope.launch {
            val applicationContext = context.applicationContext
            viewModelScope.launch(Dispatchers.IO) {
                Settings(applicationContext)[Keys.synchronizedLyricsShow].flow.collect {
                    _showSynchronizedLyrics.value = it
                }
            }
            viewModelScope.launch(Dispatchers.IO) {
                Settings(applicationContext)[Keys.coverLyricsSize].flow.collect {
                    _coverLyricsSize.value = it
                }
            }
            viewModelScope.launch(Dispatchers.IO) {
                Settings(applicationContext)[Keys.coverLyricsAlign].flow.collect {
                    _coverLyricsAlign.value = it
                }
            }
        }
    }

    fun stopObservingSettings() {
        watchJob?.cancel()
        watchJob = null
    }

}