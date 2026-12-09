package com.sahithi.kinora.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sahithi.kinora.data.local.ProgressEntity
import com.sahithi.kinora.data.local.WatchlistEntity
import com.sahithi.kinora.data.repo.Genre
import com.sahithi.kinora.data.repo.LibraryRepository
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaRepository
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeSection(val key: String, val title: String, val state: UiState<List<MediaItem>> = UiState.Loading)

class HomeViewModel(
    private val media: MediaRepository,
    private val library: LibraryRepository,
) : ViewModel() {

    /** Each home row loads on its own, so one failing row never blanks the whole screen. */
    private class RowSpec(val key: String, val title: String, val load: suspend () -> Result<List<MediaItem>>)

    private val specs: List<RowSpec> = listOf(
        RowSpec("trending_day", "Trending Today") { media.trending("day") },
        RowSpec("trending_week", "Trending This Week") { media.trending("week") },
        RowSpec("latest", "Latest Movies") { media.movies("now_playing") },
        RowSpec("popular_movies", "Popular Movies") { media.movies("popular") },
        RowSpec("popular_tv", "Popular TV Shows") { media.shows("popular") },
        RowSpec("ongoing", "Ongoing Shows") { media.shows("on_the_air") },
        RowSpec("airing_today", "Airing Today") { media.shows("airing_today") },
        RowSpec("upcoming", "Upcoming Movies") { media.movies("upcoming") },
        RowSpec("top_rated", "Top Rated Movies") { media.movies("top_rated") },
        RowSpec("top_rated_tv", "Top Rated TV Shows") { media.shows("top_rated") },
    )

    private val _sections = MutableStateFlow(specs.map { HomeSection(it.key, it.title) })
    val sections: StateFlow<List<HomeSection>> = _sections.asStateFlow()

    private val _genres = MutableStateFlow<UiState<List<Genre>>>(UiState.Loading)
    val genres: StateFlow<UiState<List<Genre>>> = _genres.asStateFlow()

    private val _recommendations = MutableStateFlow<Pair<String, UiState<List<MediaItem>>>>("Recommended for You" to UiState.Loading)
    val recommendations = _recommendations.asStateFlow()

    val continueWatching: StateFlow<List<ProgressEntity>> =
        library.continueWatching.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myList: StateFlow<List<WatchlistEntity>> =
        library.watchlist.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { refresh() }

    fun refresh() {
        specs.forEach { loadSection(it.key) }
        viewModelScope.launch {
            _genres.value = UiState.Loading
            _genres.value = media.genres().fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
        }
        loadRecommendations()
    }

    fun loadSection(key: String) {
        val spec = specs.first { it.key == key }
        setSection(key, UiState.Loading)
        viewModelScope.launch {
            val result = spec.load()
            setSection(key, result.fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) }))
        }
    }

    /** "Because you watched X" when there is history, otherwise picks based on My List or trending. */
    private fun loadRecommendations() = viewModelScope.launch {
        _recommendations.value = "Recommended for You" to UiState.Loading
        val latest = library.latestWatched()
        val saved = myList.value.firstOrNull()
        val (seedType, seedId, label) = when {
            latest != null -> Triple(MediaType.from(latest.mediaType) ?: MediaType.MOVIE, latest.tmdbId, "Because you watched ${latest.title}")
            saved != null -> Triple(MediaType.from(saved.mediaType) ?: MediaType.MOVIE, saved.tmdbId, "Because you saved ${saved.title}")
            else -> {
                val seed = media.trending("week").getOrNull()?.firstOrNull()
                if (seed == null) {
                    _recommendations.value = "Recommended for You" to UiState.Error("No recommendations yet.")
                    return@launch
                }
                Triple(seed.type, seed.id, "Recommended for You")
            }
        }
        val result = media.recommendations(seedType, seedId)
        _recommendations.value = label to result.fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
    }

    private fun setSection(key: String, state: UiState<List<MediaItem>>) =
        _sections.update { list -> list.map { if (it.key == key) it.copy(state = state) else it } }
}
