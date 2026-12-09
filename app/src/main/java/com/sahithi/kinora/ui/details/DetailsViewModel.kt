package com.sahithi.kinora.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sahithi.kinora.data.local.ProgressEntity
import com.sahithi.kinora.data.repo.Episode
import com.sahithi.kinora.data.repo.LibraryRepository
import com.sahithi.kinora.data.repo.MediaDetails
import com.sahithi.kinora.data.repo.MediaRepository
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsViewModel(
    private val media: MediaRepository,
    private val library: LibraryRepository,
    val type: MediaType,
    val id: Int,
) : ViewModel() {

    private val _details = MutableStateFlow<UiState<MediaDetails>>(UiState.Loading)
    val details: StateFlow<UiState<MediaDetails>> = _details.asStateFlow()

    private val _season = MutableStateFlow<Int?>(null)
    val selectedSeason: StateFlow<Int?> = _season.asStateFlow()

    private val _episodes = MutableStateFlow<UiState<List<Episode>>>(UiState.Loading)
    val episodes: StateFlow<UiState<List<Episode>>> = _episodes.asStateFlow()

    val inMyList: StateFlow<Boolean> = _details.flatMapLatest { s ->
        if (s is UiState.Success) library.isInWatchlist(s.data.item) else flowOf(false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Saved positions for this title (movie, or every episode of a show). */
    val progress: StateFlow<List<ProgressEntity>> =
        library.progressForTitle(type, id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var seasonJob: Job? = null

    init { load() }

    fun load() = viewModelScope.launch {
        _details.value = UiState.Loading
        media.details(type, id).fold(
            onSuccess = { d ->
                _details.value = UiState.Success(d)
                d.seasons.firstOrNull()?.let { selectSeason(it.number) }
            },
            onFailure = { _details.value = UiState.Error(it.message.orEmpty()) },
        )
    }

    fun selectSeason(number: Int) {
        if (_season.value == number && _episodes.value is UiState.Success) return
        _season.value = number
        seasonJob?.cancel()
        seasonJob = viewModelScope.launch {
            _episodes.value = UiState.Loading
            _episodes.value = media.season(id, number).fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
        }
    }

    fun toggleMyList() = viewModelScope.launch {
        val d = (_details.value as? UiState.Success)?.data ?: return@launch
        library.toggleWatchlist(d.item, inMyList.value)
    }
}
