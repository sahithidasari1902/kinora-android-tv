package com.sahithi.kinora.ui.mylist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.ui.components.EmptyBox
import com.sahithi.kinora.ui.components.PosterCard
import com.sahithi.kinora.ui.components.ScreenPadding
import com.sahithi.kinora.ui.components.Tab
import com.sahithi.kinora.ui.components.TopBar
import com.sahithi.kinora.ui.components.services
import com.sahithi.kinora.ui.theme.KinoraColors

/** The active profile's saved titles. Each profile has its own list. */
@Composable
fun MyListScreen(onTab: (Tab) -> Unit, onSwitchProfile: () -> Unit, onOpen: (MediaItem) -> Unit) {
    val saved by services().library.watchlist.collectAsState(initial = emptyList())
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().background(KinoraColors.Background),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { TopBar(Tab.MY_LIST, onTab, onSwitchProfile, horizontalPadding = 0.dp) }
        if (saved.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyBox("Your list is empty. Open any title and press \"My List\" to save it here.")
            }
        } else {
            items(saved, key = { "${it.mediaType}-${it.tmdbId}" }) { w ->
                val item = MediaItem(w.tmdbId, MediaType.from(w.mediaType) ?: MediaType.MOVIE, w.title, "", w.posterPath, w.backdropPath, 0.0, null)
                PosterCard(item, onClick = { onOpen(item) })
            }
        }
    }
}
