package com.sahithi.kinora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.sahithi.kinora.data.local.ProgressEntity
import com.sahithi.kinora.data.remote.TmdbClient
import com.sahithi.kinora.data.repo.Genre
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.PlaybackRequest
import com.sahithi.kinora.data.repo.UiState
import com.sahithi.kinora.ui.components.BackdropScrim
import com.sahithi.kinora.ui.components.BottomScrim
import com.sahithi.kinora.ui.components.ErrorBox
import com.sahithi.kinora.ui.components.FocusCard
import com.sahithi.kinora.ui.components.KinoraButton
import com.sahithi.kinora.ui.components.LoadingBox
import com.sahithi.kinora.ui.components.MediaRow
import com.sahithi.kinora.ui.components.RatingBadge
import com.sahithi.kinora.ui.components.RowTitle
import com.sahithi.kinora.ui.components.ScreenPadding
import com.sahithi.kinora.ui.components.Tab
import com.sahithi.kinora.ui.components.TopBar
import com.sahithi.kinora.ui.components.kinoraViewModel
import com.sahithi.kinora.ui.components.services
import com.sahithi.kinora.ui.theme.KinoraColors

@Composable
fun HomeScreen(
    onTab: (Tab) -> Unit,
    onSwitchProfile: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
    onGenre: (Genre) -> Unit,
) {
    val profileId = services().library.activeProfile.collectAsState().value?.id ?: 0L
    val vm = kinoraViewModel(key = "home-$profileId") { HomeViewModel(it.media, it.library) }
    val sections by vm.sections.collectAsState()
    val genres by vm.genres.collectAsState()
    val recs by vm.recommendations.collectAsState()
    val continueWatching by vm.continueWatching.collectAsState()
    val myList by vm.myList.collectAsState()

    val featured = sections.firstOrNull { it.key == "trending_week" }?.state
        .let { (it as? UiState.Success<List<MediaItem>>)?.data?.firstOrNull { item -> item.backdropPath != null } }
    val allFailed = sections.all { it.state is UiState.Error }

    LazyColumn(
        Modifier.fillMaxSize().background(KinoraColors.Background),
        contentPadding = PaddingValues(bottom = 48.dp),
    ) {
        item { TopBar(Tab.HOME, onTab, onSwitchProfile) }

        if (allFailed) {
            item {
                val msg = (sections.first().state as UiState.Error).message
                ErrorBox(msg, onRetry = vm::refresh, autoFocus = true)
            }
            return@LazyColumn
        }

        item {
            if (featured != null) FeaturedBanner(featured, onOpen, onPlay)
            else LoadingBox(Modifier.height(360.dp), "Loading featured title…")
        }

        if (continueWatching.isNotEmpty()) {
            item { ContinueWatchingRow(continueWatching, onPlay) }
        }

        items(sections, key = { it.key }) { section ->
            when (val state = section.state) {
                is UiState.Loading -> Column { RowTitle(section.title); LoadingBox(Modifier.height(120.dp)) }
                is UiState.Error -> Column {
                    RowTitle(section.title)
                    ErrorBox(state.message, onRetry = { vm.loadSection(section.key) })
                }
                is UiState.Success ->
                    if (state.data.isEmpty()) Column { RowTitle(section.title); Text("Nothing here right now.", Modifier.padding(start = ScreenPadding), color = KinoraColors.TextSecondary) }
                    else MediaRow(section.title, state.data, onOpen)
            }
        }

        item {
            when (val g = genres) {
                is UiState.Success -> GenreRow(g.data, onGenre)
                is UiState.Error -> Column { RowTitle("Genres"); ErrorBox(g.message, onRetry = vm::refresh) }
                UiState.Loading -> Column { RowTitle("Genres"); LoadingBox() }
            }
        }

        item {
            val (title, state) = recs
            when (state) {
                is UiState.Success -> MediaRow(title, state.data, onOpen)
                is UiState.Error -> Unit // recommendations are optional; hide quietly
                UiState.Loading -> Column { RowTitle(title); LoadingBox() }
            }
        }

        item {
            Column {
                RowTitle("My List")
                if (myList.isEmpty()) {
                    Text(
                        "Titles you add with \"My List\" on a details page appear here.",
                        Modifier.padding(start = ScreenPadding, top = 8.dp),
                        color = KinoraColors.TextSecondary,
                    )
                } else {
                    MediaRow("", myList.map {
                        MediaItem(it.tmdbId, MediaType.from(it.mediaType) ?: MediaType.MOVIE, it.title, "", it.posterPath, it.backdropPath, 0.0, null)
                    }, onOpen)
                }
            }
        }
    }
}

@Composable
private fun FeaturedBanner(item: MediaItem, onOpen: (MediaItem) -> Unit, onPlay: (PlaybackRequest) -> Unit) {
    val focus = remember { FocusRequester() }
    Box(Modifier.fillMaxWidth().height(380.dp)) {
        AsyncImage(
            model = item.backdropUrl, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(BackdropScrim))
        Box(Modifier.fillMaxSize().background(BottomScrim))
        Column(
            Modifier.fillMaxHeight().width(620.dp).padding(start = ScreenPadding),
            verticalArrangement = Arrangement.Center,
        ) {
            Text("FEATURED", style = MaterialTheme.typography.labelLarge, color = KinoraColors.Gold)
            Spacer(Modifier.height(6.dp))
            Text(item.title, style = MaterialTheme.typography.displayMedium, color = KinoraColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingBadge(item.rating)
                Spacer(Modifier.width(12.dp))
                Text(
                    listOfNotNull(item.year, if (item.type == MediaType.TV) "Series" else "Movie").joinToString(" • "),
                    color = KinoraColors.TextSecondary, style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(item.overview, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, color = KinoraColors.TextPrimary)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                KinoraButton(
                    "Play", icon = Icons.Filled.PlayArrow, selected = true,
                    modifier = Modifier.focusRequester(focus),
                    onClick = {
                        if (item.type == MediaType.MOVIE) {
                            onPlay(PlaybackRequest(MediaType.MOVIE, item.id, item.title, posterPath = item.posterPath, backdropPath = item.backdropPath))
                        } else onOpen(item) // shows need an episode choice first
                    },
                )
                KinoraButton("More info", icon = Icons.Filled.Info, onClick = { onOpen(item) })
            }
        }
    }
    LaunchedEffect(item.id) { runCatching { focus.requestFocus() } }
}

@Composable
private fun ContinueWatchingRow(items: List<ProgressEntity>, onPlay: (PlaybackRequest) -> Unit) {
    Column {
        RowTitle("Continue Watching")
        LazyRow(
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            items(items, key = { "${it.mediaType}-${it.tmdbId}-${it.season}-${it.episode}" }) { p ->
                Column(Modifier.width(280.dp)) {
                    FocusCard(
                        onClick = {
                            onPlay(
                                PlaybackRequest(
                                    MediaType.from(p.mediaType) ?: MediaType.MOVIE, p.tmdbId, p.title, p.subtitle,
                                    p.season, p.episode, p.posterPath, p.backdropPath,
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = TmdbClient.backdrop(p.backdropPath ?: p.posterPath), contentDescription = p.title,
                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                Modifier.align(Alignment.BottomStart).fillMaxWidth().height(5.dp)
                                    .background(KinoraColors.TextSecondary.copy(alpha = 0.4f))
                            )
                            Box(
                                Modifier.align(Alignment.BottomStart).fillMaxWidth(p.fraction).height(5.dp)
                                    .background(KinoraColors.Accent)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(p.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = KinoraColors.TextPrimary)
                    p.subtitle?.let { Text(it, maxLines = 1, style = MaterialTheme.typography.labelMedium, color = KinoraColors.TextSecondary) }
                }
            }
        }
    }
}

@Composable
private fun GenreRow(genres: List<Genre>, onGenre: (Genre) -> Unit) {
    Column {
        RowTitle("Genres")
        LazyRow(
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(genres, key = { "${it.type}-${it.id}" }) { g ->
                KinoraButton(
                    "${g.name} · ${if (g.type == MediaType.MOVIE) "Movies" else "TV"}",
                    onClick = { onGenre(g) },
                )
            }
        }
    }
}
