package com.sahithi.kinora.data.repo

import com.sahithi.kinora.data.remote.CastDto
import com.sahithi.kinora.data.remote.DetailsDto
import com.sahithi.kinora.data.remote.EpisodeDto
import com.sahithi.kinora.data.remote.TmdbClient
import com.sahithi.kinora.data.remote.TmdbItemDto

enum class MediaType(val path: String) {
    MOVIE("movie"), TV("tv");

    companion object {
        fun from(value: String?): MediaType? = entries.firstOrNull { it.path == value }
    }
}

/** UI-friendly title used by every row, grid and banner. */
data class MediaItem(
    val id: Int,
    val type: MediaType,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val rating: Double,
    val year: String?,
    val genreIds: List<Int> = emptyList(),
) {
    val posterUrl get() = TmdbClient.poster(posterPath)
    val backdropUrl get() = TmdbClient.backdrop(backdropPath ?: posterPath)
}

data class Genre(val id: Int, val name: String, val type: MediaType)

data class CastMember(val name: String, val character: String?, val photoUrl: String?)

data class SeasonInfo(val number: Int, val name: String, val episodeCount: Int)

data class Episode(
    val season: Int,
    val number: Int,
    val name: String,
    val overview: String,
    val stillUrl: String?,
    val runtime: Int?,
    val airDate: String?,
)

data class MediaDetails(
    val item: MediaItem,
    val tagline: String?,
    val genres: List<String>,
    val runtimeMinutes: Int?,
    val status: String?,
    val voteCount: Int,
    val cast: List<CastMember>,
    val seasons: List<SeasonInfo>,
    val recommendations: List<MediaItem>,
)

/** Simple state holder used by every screen: loading, data, or a readable error. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

internal fun TmdbItemDto.toMediaItem(fallbackType: MediaType? = null): MediaItem? {
    val type = MediaType.from(mediaType) ?: fallbackType ?: return null // skips "person" results
    val label = title ?: name ?: return null
    return MediaItem(
        id = id,
        type = type,
        title = label,
        overview = overview.orEmpty(),
        posterPath = posterPath,
        backdropPath = backdropPath,
        rating = voteAverage ?: 0.0,
        year = (releaseDate ?: firstAirDate)?.take(4)?.takeIf { it.isNotBlank() },
        genreIds = genreIds.orEmpty(),
    )
}

internal fun DetailsDto.toDetails(type: MediaType): MediaDetails {
    val item = MediaItem(
        id = id,
        type = type,
        title = title ?: name ?: "",
        overview = overview.orEmpty(),
        posterPath = posterPath,
        backdropPath = backdropPath,
        rating = voteAverage ?: 0.0,
        year = (releaseDate ?: firstAirDate)?.take(4),
    )
    return MediaDetails(
        item = item,
        tagline = tagline?.takeIf { it.isNotBlank() },
        genres = genres.map { it.name },
        runtimeMinutes = runtime ?: episodeRunTime?.firstOrNull(),
        status = status,
        voteCount = voteCount ?: 0,
        cast = credits?.cast.orEmpty().take(20).map(CastDto::toCast),
        seasons = seasons.orEmpty()
            .filter { it.seasonNumber > 0 }
            .map { SeasonInfo(it.seasonNumber, it.name ?: "Season ${it.seasonNumber}", it.episodeCount ?: 0) },
        recommendations = recommendations?.results.orEmpty().mapNotNull { it.toMediaItem(type) },
    )
}

private fun CastDto.toCast() = CastMember(name, character, TmdbClient.profile(profilePath))

internal fun EpisodeDto.toEpisode() = Episode(
    season = seasonNumber,
    number = episodeNumber,
    name = name ?: "Episode $episodeNumber",
    overview = overview.orEmpty(),
    stillUrl = TmdbClient.still(stillPath),
    runtime = runtime,
    airDate = airDate,
)
