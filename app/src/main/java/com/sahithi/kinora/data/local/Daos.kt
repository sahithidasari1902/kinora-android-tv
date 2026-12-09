package com.sahithi.kinora.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun get(id: Long): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(profile: ProfileEntity): Long

    @Delete
    suspend fun delete(profile: ProfileEntity)
}

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist WHERE profileId = :profileId ORDER BY addedAt DESC")
    fun observe(profileId: Long): Flow<List<WatchlistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE profileId = :profileId AND mediaType = :type AND tmdbId = :id)")
    fun observeContains(profileId: Long, type: String, id: Int): Flow<Boolean>

    @Upsert
    suspend fun upsert(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE profileId = :profileId AND mediaType = :type AND tmdbId = :id")
    suspend fun remove(profileId: Long, type: String, id: Int)
}

@Dao
interface ProgressDao {
    /** Started but not finished items, newest first. */
    @Query(
        """SELECT * FROM progress WHERE profileId = :profileId
           AND positionMs > 5000 AND (durationMs = 0 OR positionMs < durationMs * 0.95)
           ORDER BY updatedAt DESC LIMIT 20"""
    )
    fun observeContinueWatching(profileId: Long): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress WHERE profileId = :profileId AND mediaType = :type AND tmdbId = :id AND season = :season AND episode = :episode")
    suspend fun get(profileId: Long, type: String, id: Int, season: Int, episode: Int): ProgressEntity?

    @Query("SELECT * FROM progress WHERE profileId = :profileId AND mediaType = :type AND tmdbId = :id")
    fun observeForTitle(profileId: Long, type: String, id: Int): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress WHERE profileId = :profileId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun latest(profileId: Long): ProgressEntity?

    @Upsert
    suspend fun upsert(progress: ProgressEntity)
}
