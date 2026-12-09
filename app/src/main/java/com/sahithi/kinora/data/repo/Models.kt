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
    /** Full release date (movies) or first air date (TV), e.g. "12 Mar 2025". */
    val releaseDate: String? = null,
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
        releaseDate = formatTmdbDate(releaseDate ?: firstAirDate),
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
    airDate = formatTmdbDate(airDate),
)

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * Turns a TMDB date ("2025-03-12") into a readable one ("12 Mar 2025").
 * Returns null for blank input and the original text if it is not in yyyy-MM-dd form.
 * Written by hand (no java.time) so it works on minSdk 24.
 */
fun formatTmdbDate(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    val parts = value.split("-")
    if (parts.size != 3) return value
    val year = parts[0].toIntOrNull()
    val month = parts[1].toIntOrNull()
    val day = parts[2].toIntOrNull()
    if (year == null || month == null || day == null || month !in 1..12 || day !in 1..31) return value
    return "$day ${MONTHS[month - 1]} $year"
}
