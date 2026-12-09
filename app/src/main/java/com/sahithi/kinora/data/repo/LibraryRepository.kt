package com.sahithi.kinora.data.repo

import com.sahithi.kinora.data.local.KinoraDatabase
import com.sahithi.kinora.data.local.ProfileEntity
import com.sahithi.kinora.data.local.ProgressEntity
import com.sahithi.kinora.data.local.WatchlistEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Local data that belongs to profiles: the profiles themselves, each profile's
 * My List, and each profile's viewing progress. Nothing here needs an account.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRepository(private val db: KinoraDatabase) {

    private val _activeProfile = MutableStateFlow<ProfileEntity?>(null)
    /** The profile picked on the "Who's watching?" screen for this launch. */
    val activeProfile: StateFlow<ProfileEntity?> = _activeProfile.asStateFlow()

    val profiles: Flow<List<ProfileEntity>> = db.profileDao().observeAll()

    fun selectProfile(profile: ProfileEntity) { _activeProfile.value = profile }

    suspend fun createProfile(name: String, colorIndex: Int): Long =
        db.profileDao().insert(ProfileEntity(name = name.trim(), colorIndex = colorIndex))

    suspend fun deleteProfile(profile: ProfileEntity) {
        db.profileDao().delete(profile) // watchlist + progress are removed by CASCADE
        if (_activeProfile.value?.id == profile.id) _activeProfile.value = null
    }

    private fun requireProfileId(): Long? = _activeProfile.value?.id

    // ---------- My List ----------
    val watchlist: Flow<List<WatchlistEntity>> =
        activeProfile.flatMapLatest { p -> p?.let { db.watchlistDao().observe(it.id) } ?: flowOf(emptyList()) }

    fun isInWatchlist(item: MediaItem): Flow<Boolean> =
        activeProfile.flatMapLatest { p ->
            p?.let { db.watchlistDao().observeContains(it.id, item.type.path, item.id) } ?: flowOf(false)
        }

    suspend fun toggleWatchlist(item: MediaItem, currentlySaved: Boolean) {
        val pid = requireProfileId() ?: return
        if (currentlySaved) {
            db.watchlistDao().remove(pid, item.type.path, item.id)
        } else {
            db.watchlistDao().upsert(
                WatchlistEntity(pid, item.type.path, item.id, item.title, item.posterPath, item.backdropPath)
            )
        }
    }

    // ---------- Viewing progress ----------
    val continueWatching: Flow<List<ProgressEntity>> =
        activeProfile.flatMapLatest { p -> p?.let { db.progressDao().observeContinueWatching(it.id) } ?: flowOf(emptyList()) }

    fun progressForTitle(type: MediaType, id: Int): Flow<List<ProgressEntity>> =
        activeProfile.flatMapLatest { p ->
            p?.let { db.progressDao().observeForTitle(it.id, type.path, id) } ?: flowOf(emptyList())
        }

    suspend fun savedPosition(request: PlaybackRequest): Long {
        val pid = requireProfileId() ?: return 0
        return db.progressDao().get(pid, request.type.path, request.tmdbId, request.season, request.episode)?.positionMs ?: 0
    }

    suspend fun saveProgress(request: PlaybackRequest, positionMs: Long, durationMs: Long) {
        val pid = requireProfileId() ?: return
        db.progressDao().upsert(
            ProgressEntity(
                profileId = pid,
                mediaType = request.type.path,
                tmdbId = request.tmdbId,
                season = request.season,
                episode = request.episode,
                title = request.title,
                subtitle = request.subtitle,
                posterPath = request.posterPath,
                backdropPath = request.backdropPath,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        )
    }

    suspend fun latestWatched(): ProgressEntity? = requireProfileId()?.let { db.progressDao().latest(it) }
}

/** Everything the player needs to know about what it is playing. */
data class PlaybackRequest(
    val type: MediaType,
    val tmdbId: Int,
    val title: String,
    val subtitle: String? = null,
    val season: Int = 0,
    val episode: Int = 0,
    val posterPath: String? = null,
    val backdropPath: String? = null,
)
