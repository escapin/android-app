package com.escapin.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Local Room database that keeps the last data loaded from the backend, to show it without network */

@Database(
    entities = [PinEntity::class, FriendEntity::class, FriendRequestEntity::class, ProfileEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pinDao(): PinDao
    abstract fun friendDao(): FriendDao
    abstract fun profileDao(): ProfileDao

    /** Empties every table, so another account never sees this data */
    suspend fun clear() = withContext(Dispatchers.IO) { clearAllTables() }

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "escapin.db")
                // Only a copy of the backend: a new version can drop it, the next load fills it again
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
