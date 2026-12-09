package com.sahithi.kinora.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.sahithi.kinora.data.local.ProgressEntity
import com.sahithi.kinora.data.repo.CastMember
import com.sahithi.kinora.data.repo.Episode
import com.sahithi.kinora.data.repo.MediaDetails
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.PlaybackRequest
import com.sahithi.kinora.data.repo.UiState
import com.sahithi.kinora.ui.components.BackdropScrim
import com.sahithi.kinora.ui.components.BottomScrim
import com.sahithi.kinora.ui.components.EmptyBox
import com.sahithi.kinora.ui.components.ErrorBox
import com.sahithi.kinora.ui.components.FocusCard
import com.sahithi.kinora.ui.components.KinoraButton
import com.sahithi.kinora.ui.components.LoadingBox
import com.sahithi.kinora.ui.components.MediaRow
import com.sahithi.kinora.ui.components.RatingBadge
import com.sahithi.kinora.ui.components.RowTitle
import com.sahithi.kinora.ui.components.ScreenPadding
import com.sahithi.kinora.ui.components.kinoraViewModel
import com.sahithi.kinora.ui.theme.KinoraColors

@Composable
fun DetailsScreen(
    type: MediaType,
    id: Int,
    onOpen: (MediaItem) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val vm = kinoraViewModel(key = "details-${type.path}-$id") { DetailsViewModel(it.media, it.library, type, id) }
    val details by vm.details.collectAsState()
    val episodes by vm.episodes.collectAsState()
    val season by vm.selectedSeason.collectAsState()
    val inMyList by vm.inMyList.collectAsState()
    val progress by vm.progress.collectAsState()

    Box(Modifier.fillMaxSize().background(KinoraColors.Background)) {
        when (val state = details) {
            UiState.Loading -> LoadingBox(Modifier.align(Alignment.Center), "Loading details…")
            is UiState.Error -> ErrorBox(state.message, onRetry = { vm.load() }, modifier = Modifier.align(Alignment.Center), autoFocus = true)
            is UiState.Success -> DetailsContent(
                d = state.data,
                episodes = episodes,
                selectedSeason = season,
                inMyList = inMyList,
                progress = progress,
                onSeason = vm::selectSeason,
                onToggleList = { vm.toggleMyList() },
                onOpen = onOpen,
                onPlay = onPlay,
                onRetryEpisodes = { season?.let { vm.selectSeason(it) } },
            )
        }
    }
}

@Composable
private fun DetailsContent(
    d: MediaDetails,
    episodes: UiState<List<Episode>>,
    selectedSeason: Int?,
    inMyList: Boolean,
    progress: List<ProgressEntity>,
    onSeason: (Int) -> Unit,
    onToggleList: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
    onRetryEpisodes: () -> Unit,
) {
    val item = d.item
    val playFocus = remember { FocusRequester() }

    fun requestFor(ep: Episode?) = PlaybackRequest(
        type = item.type, tmdbId = item.id, title = item.title,
        subtitle = ep?.let { "S${it.season} E${it.number} · ${it.name}" },
        season = ep?.season ?: 0, episode = ep?.number ?: 0,
        posterPath = item.posterPath, backdropPath = item.backdropPath,
    )

    // Resume target: last watched episode (TV) or the movie itself.
    val latest = progress.maxByOrNull { it.updatedAt }
    val firstEpisode = (episodes as? UiState.Success<List<Episode>>)?.data?.firstOrNull()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 48.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(460.dp)) {
                AsyncImage(item.backdropUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(BackdropScrim))
                Box(Modifier.fillMaxSize().background(BottomScrim))
                Column(Modifier.width(700.dp).padding(start = ScreenPadding, top = 48.dp)) {
                    Text(item.title, style = MaterialTheme.typography.displayMedium, color = KinoraColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    d.tagline?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, style = MaterialTheme.typography.titleMedium, color = KinoraColors.Gold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RatingBadge(item.rating)
                        Text(
                            listOfNotNull(
                                item.year,
                                d.runtimeMinutes?.takeIf { it > 0 }?.let { "${it / 60}h ${it % 60}m".removePrefix("0h ") },
                                if (item.type == MediaType.TV) "${d.seasons.size} season(s)" else null,
                                d.status,
                                "${d.voteCount} votes",
                            ).joinToString(" • "),
                            color = KinoraColors.TextSecondary, style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    d.releaseDate?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            (if (item.type == MediaType.TV) "First aired " else "Released ") + it,
                            color = KinoraColors.TextSecondary, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (d.genres.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(d.genres.joinToString(" · "), color = KinoraColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        item.overview.ifBlank { "No synopsis available." }, maxLines = 5, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge, color = KinoraColors.TextPrimary,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val (label, request) = when {
                            item.type == MediaType.MOVIE && latest != null && latest.fraction < 0.95f -> "Resume" to requestFor(null)
                            item.type == MediaType.MOVIE -> "Play" to requestFor(null)
                            latest != null -> "Resume S${latest.season} E${latest.episode}" to PlaybackRequest(
                                item.type, item.id, item.title, latest.subtitle, latest.season, latest.episode, item.posterPath, item.backdropPath,
                            )
                            firstEpisode != null -> "Play S${firstEpisode.season} E${firstEpisode.number}" to requestFor(firstEpisode)
                            else -> "Play" to requestFor(null)
                        }
                        KinoraButton(label, icon = Icons.Filled.PlayArrow, selected = true, onClick = { onPlay(request) }, modifier = Modifier.focusRequester(playFocus))
                        KinoraButton(
                            if (inMyList) "In My List" else "My List",
                            icon = if (inMyList) Icons.Filled.Check else Icons.Filled.Add,
                            onClick = onToggleList,
                        )
                    }
                }
            }
            LaunchedEffect(item.id) { runCatching { playFocus.requestFocus() } }
        }

        if (item.type == MediaType.TV && d.seasons.isNotEmpty()) {
            item {
              Column {
                RowTitle("Seasons")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(d.seasons, key = { it.number }) { s ->
                        KinoraButton("${s.name} (${s.episodeCount})", onClick = { onSeason(s.number) }, selected = s.number == selectedSeason)
                    }
                }
              }
            }
            item {
              Column {
                RowTitle("Episodes")
                when (episodes) {
                    UiState.Loading -> LoadingBox()
                    is UiState.Error -> ErrorBox(episodes.message, onRetry = onRetryEpisodes)
                    is UiState.Success -> if (episodes.data.isEmpty()) EmptyBox("No episodes listed for this season yet.") else
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            items(episodes.data, key = { "${it.season}-${it.number}" }) { ep ->
                                val p = progress.firstOrNull { it.season == ep.season && it.episode == ep.number }
                                EpisodeCard(ep, p?.fraction ?: 0f) { onPlay(requestFor(ep)) }
                            }
                        }
                }
              }
            }
        }

        if (d.cast.isNotEmpty()) item { CastRow(d.cast) }

        if (d.recommendations.isNotEmpty()) item { MediaRow("More Like This", d.recommendations, onOpen) }
    }
}

@Composable
private fun EpisodeCard(ep: Episode, fraction: Float, onClick: () -> Unit) {
    Column(Modifier.width(300.dp)) {
        FocusCard(onClick = onClick, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            Box(Modifier.fillMaxSize().background(KinoraColors.SurfaceHigh)) {
                if (ep.stillUrl != null) AsyncImage(ep.stillUrl, ep.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (fraction > 0f) {
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(5.dp).background(KinoraColors.TextSecondary.copy(alpha = 0.4f)))
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(fraction).height(5.dp).background(KinoraColors.Accent))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("E${ep.number} · ${ep.name}", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = KinoraColors.TextPrimary)
        Text(
            listOfNotNull(ep.airDate, ep.runtime?.let { "$it min" }).joinToString(" • "),
            style = MaterialTheme.typography.labelMedium, color = KinoraColors.TextSecondary,
        )
        Text(ep.overview, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium, color = KinoraColors.TextSecondary)
    }
}

@Composable
private fun CastRow(cast: List<CastMember>) {
    Column {
        RowTitle("Cast")
        LazyRow(
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(cast) { c ->
                Column(Modifier.width(120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    FocusCard(onClick = {}, modifier = Modifier.size(100.dp).clip(CircleShape)) {
                        Box(Modifier.fillMaxSize().background(KinoraColors.SurfaceHigh), contentAlignment = Alignment.Center) {
                            if (c.photoUrl != null) AsyncImage(c.photoUrl, c.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Text(c.name.take(1), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = KinoraColors.TextPrimary)
                    c.character?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium, color = KinoraColors.TextSecondary) }
                }
            }
        }
    }
}
