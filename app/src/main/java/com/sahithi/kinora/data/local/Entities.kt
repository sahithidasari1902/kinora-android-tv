package com.sahithi.kinora.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A title saved to "My List" by one profile. */
@Entity(
    tableName = "watchlist",
    primaryKeys = ["profileId", "mediaType", "tmdbId"],
    foreignKeys = [ForeignKey(
        entity = ProfileEntity::class,
        parentColumns = ["id"], childColumns = ["profileId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("profileId")],
)
data class WatchlistEntity(
    val profileId: Long,
    val mediaType: String, // "movie" or "tv"
    val tmdbId: Int,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val addedAt: Long = System.currentTimeMillis(),
)

/**
 * Viewing progress of one profile for one playable item.
 * For movies season = episode = 0. For TV each episode has its own row.
 */
@Entity(
    tableName = "progress",
    primaryKeys = ["profileId", "mediaType", "tmdbId", "season", "episode"],
    foreignKeys = [ForeignKey(
        entity = ProfileEntity::class,
        parentColumns = ["id"], childColumns = ["profileId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("profileId")],
)
data class ProgressEntity(
    val profileId: Long,
    val mediaType: String,
    val tmdbId: Int,
    val season: Int = 0,
    val episode: Int = 0,
    val title: String,
    val subtitle: String? = null,
    val posterPath: String?,
    val backdropPath: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val fraction: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}
