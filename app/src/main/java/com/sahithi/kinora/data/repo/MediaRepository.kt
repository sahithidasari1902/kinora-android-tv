package com.sahithi.kinora.data.repo

import com.sahithi.kinora.data.remote.TmdbApi
import com.sahithi.kinora.data.remote.TmdbClient
import retrofit2.HttpException
import java.io.IOException

/** All TMDB access goes through here; every call returns a Result with a readable error. */
class MediaRepository(private val api: TmdbApi) {

    private var genreCache: List<Genre>? = null

    suspend fun trending(window: String) = call { api.trending(window).results.orEmpty().mapNotNull { it.toMediaItem() } }
    suspend fun movies(list: String) = call { api.movieList(list).results.orEmpty().mapNotNull { it.toMediaItem(MediaType.MOVIE) } }
    suspend fun shows(list: String) = call { api.tvList(list).results.orEmpty().mapNotNull { it.toMediaItem(MediaType.TV) } }

    suspend fun genres(): Result<List<Genre>> = genreCache?.let { Result.success(it) } ?: call {
        val movie = api.movieGenres().genres.orEmpty().map { Genre(it.id, it.name ?: "Other", MediaType.MOVIE) }
        val tv = api.tvGenres().genres.orEmpty().map { Genre(it.id, it.name ?: "Other", MediaType.TV) }
        (movie + tv).also { genreCache = it }
    }

    suspend fun recommendations(type: MediaType, id: Int) =
        call { api.recommendations(type.path, id).results.orEmpty().mapNotNull { it.toMediaItem(type) } }

    suspend fun details(type: MediaType, id: Int) = call { api.details(type.path, id).toDetails(type) }

    suspend fun season(tvId: Int, season: Int) = call { api.season(tvId, season).episodes.orEmpty().map { it.toEpisode() } }

    /**
     * Search with filters. With a text query TMDB's /search is used and the
     * genre / year / rating filters are applied on the results. Without a query,
     * /discover is used so the filters run on the server.
     */
    suspend fun search(filters: SearchFilters): Result<List<MediaItem>> = call {
        val query = filters.query.trim()
        if (query.isNotEmpty()) {
            val type = filters.type?.path ?: "multi"
            api.search(type, query).results.orEmpty()
                .mapNotNull { it.toMediaItem(filters.type) }
                .filter { item -> filters.year == null || item.year == filters.year.toString() }
                .filter { item -> item.rating >= (filters.minRating ?: 0.0) }
                .filter { item ->
                    val genre = filters.genre ?: return@filter true
                    item.type == genre.type && genre.id in item.genreIds
                }
        } else {
            val types = filters.type?.let { listOf(it) } ?: listOf(MediaType.MOVIE, MediaType.TV)
            types.flatMap { t ->
                val genreId = filters.genre?.takeIf { it.type == t }?.id
                if (filters.genre != null && genreId == null) return@flatMap emptyList<MediaItem>()
                api.discover(
                    type = t.path,
                    genreId = genreId,
                    sortBy = filters.sort.apiValueFor(t),
                    movieYear = if (t == MediaType.MOVIE) filters.year else null,
                    tvYear = if (t == MediaType.TV) filters.year else null,
                    minRating = filters.minRating,
                    minVotes = if (filters.minRating != null) 50 else null,
                ).results.orEmpty().mapNotNull { it.toMediaItem(t) }
            }
        }
    }

    suspend fun byGenre(genre: Genre, page: Int = 1) = call {
        api.discover(type = genre.type.path, genreId = genre.id, page = page).results.orEmpty().mapNotNull { it.toMediaItem(genre.type) }
    }

    private suspend fun <T> call(block: suspend () -> T): Result<T> {
        if (!TmdbClient.isKeyConfigured) {
            return Result.failure(IllegalStateException("TMDB API key is missing. Add TMDB_API_KEY to local.properties and rebuild (see README)."))
        }
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                401 -> "TMDB rejected the API key (401). Check TMDB_API_KEY in local.properties."
                404 -> "This title was not found on TMDB."
                429 -> "Too many requests to TMDB. Please try again in a moment."
                else -> "TMDB server error (${e.code()}). Please try again."
            }
            Result.failure(Exception(msg))
        } catch (e: java.net.UnknownHostException) {
            Result.failure(Exception("No internet connection (can't reach TMDB). Check the network and press Retry."))
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(Exception("TMDB is taking too long to answer (slow connection). Press Retry."))
        } catch (e: IOException) {
            Result.failure(Exception("Network problem: ${e.javaClass.simpleName}. Check the connection and press Retry."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Something went wrong."))
        }
    }
}

enum class SortOption(val label: String, val apiValue: String) {
    POPULAR("Most popular", "popularity.desc"),
    RATING("Highest rated", "vote_average.desc"),
    NEWEST("Newest", "primary_release_date.desc");

    /** TV uses first_air_date instead of primary_release_date. */
    fun apiValueFor(type: MediaType) =
        if (this == NEWEST && type == MediaType.TV) "first_air_date.desc" else apiValue
}

data class SearchFilters(
    val query: String = "",
    val type: MediaType? = null,
    val genre: Genre? = null,
    val year: Int? = null,
    val minRating: Double? = null,
    val sort: SortOption = SortOption.POPULAR,
)
