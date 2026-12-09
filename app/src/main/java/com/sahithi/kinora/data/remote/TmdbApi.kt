package com.sahithi.kinora.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {
    @GET("trending/all/{window}")
    suspend fun trending(@Path("window") window: String): PagedResponse

    /** list = now_playing | popular | top_rated | upcoming */
    @GET("movie/{list}")
    suspend fun movieList(@Path("list") list: String, @Query("page") page: Int = 1): PagedResponse

    /** list = popular | top_rated | on_the_air | airing_today */
    @GET("tv/{list}")
    suspend fun tvList(@Path("list") list: String, @Query("page") page: Int = 1): PagedResponse

    @GET("genre/movie/list")
    suspend fun movieGenres(): GenreListResponse

    @GET("genre/tv/list")
    suspend fun tvGenres(): GenreListResponse

    @GET("search/{type}")
    suspend fun search(
        @Path("type") type: String, // multi | movie | tv
        @Query("query") query: String,
        @Query("page") page: Int = 1,
    ): PagedResponse

    @GET("discover/{type}")
    suspend fun discover(
        @Path("type") type: String, // movie | tv
        @Query("with_genres") genreId: Int? = null,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("primary_release_year") movieYear: Int? = null,
        @Query("first_air_date_year") tvYear: Int? = null,
        @Query("vote_average.gte") minRating: Double? = null,
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("page") page: Int = 1,
    ): PagedResponse

    @GET("{type}/{id}")
    suspend fun details(
        @Path("type") type: String,
        @Path("id") id: Int,
        @Query("append_to_response") append: String = "credits,recommendations",
    ): DetailsDto

    @GET("{type}/{id}/recommendations")
    suspend fun recommendations(@Path("type") type: String, @Path("id") id: Int): PagedResponse

    @GET("tv/{id}/season/{season}")
    suspend fun season(@Path("id") tvId: Int, @Path("season") season: Int): SeasonDetailsDto
}
