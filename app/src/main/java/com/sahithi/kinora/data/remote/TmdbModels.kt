package com.sahithi.kinora.data.remote

import com.google.gson.annotations.SerializedName

/** Movie or TV item as returned by TMDB list endpoints (trending, popular, search, discover...). */
data class TmdbItemDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("media_type") val mediaType: String? = null,
    @SerializedName("genre_ids") val genreIds: List<Int>? = null,
)

data class PagedResponse(
    val page: Int = 1,
    val results: List<TmdbItemDto> = emptyList(),
    @SerializedName("total_pages") val totalPages: Int = 1,
)

data class GenreDto(val id: Int, val name: String)
data class GenreListResponse(val genres: List<GenreDto> = emptyList())

data class CastDto(
    val id: Int,
    val name: String,
    val character: String? = null,
    @SerializedName("profile_path") val profilePath: String? = null,
)
data class CreditsDto(val cast: List<CastDto> = emptyList())

data class SeasonSummaryDto(
    val id: Int,
    val name: String? = null,
    @SerializedName("season_number") val seasonNumber: Int,
    @SerializedName("episode_count") val episodeCount: Int? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("air_date") val airDate: String? = null,
)

/** One DTO for both /movie/{id} and /tv/{id}; unused fields stay null. */
data class DetailsDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    val tagline: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null,
    @SerializedName("vote_count") val voteCount: Int? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    val runtime: Int? = null,
    @SerializedName("episode_run_time") val episodeRunTime: List<Int>? = null,
    val status: String? = null,
    val genres: List<GenreDto> = emptyList(),
    val seasons: List<SeasonSummaryDto>? = null,
    @SerializedName("number_of_seasons") val numberOfSeasons: Int? = null,
    val credits: CreditsDto? = null,
    val recommendations: PagedResponse? = null,
)

data class EpisodeDto(
    val id: Int,
    val name: String? = null,
    val overview: String? = null,
    @SerializedName("episode_number") val episodeNumber: Int,
    @SerializedName("season_number") val seasonNumber: Int,
    @SerializedName("still_path") val stillPath: String? = null,
    @SerializedName("air_date") val airDate: String? = null,
    val runtime: Int? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null,
)

data class SeasonDetailsDto(
    val id: Int,
    val name: String? = null,
    val overview: String? = null,
    @SerializedName("season_number") val seasonNumber: Int,
    val episodes: List<EpisodeDto> = emptyList(),
)
