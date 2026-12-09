package com.sahithi.kinora.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sahithi.kinora.data.repo.Genre
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaRepository
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.SearchFilters
import com.sahithi.kinora.data.repo.SortOption
import com.sahithi.kinora.data.repo.UiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class SearchViewModel(private val media: MediaRepository) : ViewModel() {

    private val _filters = MutableStateFlow(SearchFilters())
    val filters: StateFlow<SearchFilters> = _filters.asStateFlow()

    private val _results = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Loading)
    val results: StateFlow<UiState<List<MediaItem>>> = _results.asStateFlow()

    private val _genres = MutableStateFlow<List<Genre>>(emptyList())
    val genres: StateFlow<List<Genre>> = _genres.asStateFlow()

    init {
        viewModelScope.launch { media.genres().onSuccess { _genres.value = it } }
        viewModelScope.launch {
            // Wait until typing pauses so every key press does not hit the API.
            _filters.debounce(400).collectLatest { f ->
                _results.value = UiState.Loading
                _results.value = media.search(f).fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
            }
        }
    }

    fun setQuery(q: String) = _filters.update { it.copy(query = q) }
    fun setType(t: MediaType?) = _filters.update { f -> f.copy(type = t, genre = f.genre?.takeIf { t == null || it.type == t }) }
    fun setGenre(g: Genre?) = _filters.update { it.copy(genre = g) }
    fun setYear(y: Int?) = _filters.update { it.copy(year = y) }
    fun setMinRating(r: Double?) = _filters.update { it.copy(minRating = r) }
    fun setSort(s: SortOption) = _filters.update { it.copy(sort = s) }
    fun retry() {
        viewModelScope.launch {
            _results.value = UiState.Loading
            _results.value = media.search(_filters.value).fold({ UiState.Success(it) }, { UiState.Error(it.message.orEmpty()) })
        }
    }
}
