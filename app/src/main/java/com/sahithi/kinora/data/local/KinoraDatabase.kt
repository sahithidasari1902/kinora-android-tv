package com.sahithi.kinora.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProfileEntity::class, WatchlistEntity::class, ProgressEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KinoraDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun progressDao(): ProgressDao

    companion object {
        fun build(context: Context): KinoraDatabase =
            Room.databaseBuilder(context, KinoraDatabase::class.java, "kinora.db").build()
    }
}
