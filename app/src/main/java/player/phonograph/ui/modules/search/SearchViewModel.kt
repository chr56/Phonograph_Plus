/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.search

import org.koin.core.context.GlobalContext
import player.phonograph.repo.loader.Albums
import player.phonograph.repo.loader.Artists
import player.phonograph.repo.loader.Genres
import player.phonograph.repo.loader.Playlists
import player.phonograph.repo.loader.Songs
import player.phonograph.service.queue.QueueManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.util.Log
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SearchViewModel : ViewModel() {

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _state = MutableStateFlow(SearchResultState())
    val state = _state.asStateFlow()

    private fun <T> extract(select: (SearchResultState) -> List<T>) =
        state.map { select(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val songs = extract(SearchResultState::songs)
    val artists = extract(SearchResultState::artists)
    val albums = extract(SearchResultState::albums)
    val playlists = extract(SearchResultState::playlists)
    val genres = extract(SearchResultState::genres)
    val songsInQueue = extract(SearchResultState::queueSongs)


    fun submit(context: Context, text: String) {
        if (_query.value == text) return
        _query.value = text
        _state.value = _state.value.copy(query = text)
        search(context.applicationContext, text, 450L)
    }

    fun refresh(context: Context) {
        search(context.applicationContext, query.value, 0L)
    }

    private var _job: Job? = null
    private fun search(context: Context, query: String, delay: Long) {
        _job?.cancel()
        if (query.isBlank()) {
            _state.value = SearchResultState(query = query)
            return
        }
        _job = viewModelScope.launch {
            delay(delay.milliseconds)
            _state.value = searchAll(context, query)
        }
    }

    private suspend fun searchAll(context: Context, query: String) = withContext(Dispatchers.IO) {
        val songs = searchAsync { Songs.searchByTitle(context, query) }
        val artists = searchAsync { Artists.searchByName(context, query) }
        val albums = searchAsync { Albums.searchByName(context, query) }
        val playlists = searchAsync { Playlists.searchByName(context, query) }
        val genres = searchAsync { Genres.searchByName(context, query) }
        val queueSongs = searchAsync {
            val queueManager: QueueManager = GlobalContext.get().get()
            queueManager.filter { it.title.contains(query, true) }
        }

        SearchResultState(
            query = query,
            songs = songs.await(),
            artists = artists.await(),
            albums = albums.await(),
            playlists = playlists.await(),
            genres = genres.await(),
            queueSongs = queueSongs.await(),
        )
    }

    private fun <T> CoroutineScope.searchAsync(search: suspend () -> List<T>) = async {
        try {
            search()
        } catch (e: CancellationException) {
            Log.e("SearchViewModel", "Search canceled, truncated now!", e)
            emptyList()
        } catch (e: Exception) {
            Log.e("SearchViewModel", "Search failed", e)
            emptyList()
        }
    }
}