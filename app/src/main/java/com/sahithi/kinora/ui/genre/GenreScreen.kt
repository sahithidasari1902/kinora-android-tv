package com.sahithi.kinora.ui.genre

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.sahithi.kinora.data.repo.Genre
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaRepository
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.UiState
import com.sahithi.kinora.ui.components.EmptyBox
import com.sahithi.kinora.ui.components.ErrorBox
import com.sahithi.kinora.ui.components.LoadingBox
import com.sahithi.kinora.ui.components.PosterCard
import com.sahithi.kinora.ui.components.ScreenPadding
import com.sahithi.kinora.ui.components.kinoraViewModel
import com.sahithi.kinora.ui.theme.KinoraColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GenreViewModel(private val media: MediaRepository, val genre: Genre) : ViewModel() {
    private val _items = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Loading)
    val items = _items.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch {
        _items.value = UiState.Loading
        // two pages give a fuller grid (40 titles)
        val first = media.byGenre(genre, 1)
        val second = media.byGenre(genre, 2)
        _items.value = first.fold(
            { UiState.Success((it + second.getOrDefault(emptyList())).distinctBy { m -> m.id }) },
            { UiState.Error(it.message.orEmpty()) },
        )
    }
}

@Composable
fun GenreScreen(genre: Genre, onOpen: (MediaItem) -> Unit) {
    val vm = kinoraViewModel(key = "genre-${genre.type.path}-${genre.id}") { GenreViewModel(it.media, genre) }
    val state by vm.items.collectAsState()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().background(KinoraColors.Background),
        contentPadding = PaddingValues(ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "${genre.name} ${if (genre.type == MediaType.MOVIE) "Movies" else "TV Shows"}",
                style = MaterialTheme.typography.headlineLarge, color = KinoraColors.TextPrimary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        when (val s = state) {
            UiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) { LoadingBox() }
            is UiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) { ErrorBox(s.message, onRetry = { vm.load() }) }
            is UiState.Success -> if (s.data.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { EmptyBox("No titles in this genre.") }
                else items(s.data, key = { it.id }) { item -> PosterCard(item, onClick = { onOpen(item) }) }
        }
    }
}
