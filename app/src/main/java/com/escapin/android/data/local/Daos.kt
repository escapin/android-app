package com.escapin.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/** Reads and writes of the local tables, each save replaces the whole list in one transaction */

@Dao
interface PinDao {
    @Query("SELECT * FROM pins WHERE mine = :mine ORDER BY position")
    suspend fun pins(mine: Boolean): List<PinEntity>

    @Query("DELETE FROM pins WHERE mine = :mine")
    suspend fun deleteAll(mine: Boolean)

    @Insert
    suspend fun insertAll(pins: List<PinEntity>)

    @Transaction
    suspend fun replace(mine: Boolean, pins: List<PinEntity>) {
        deleteAll(mine)
        insertAll(pins)
    }
}

@Dao
interface FriendDao {
    @Query("SELECT * FROM friends ORDER BY position")
    suspend fun friends(): List<FriendEntity>

    @Query("SELECT * FROM friend_requests ORDER BY position")
    suspend fun requests(): List<FriendRequestEntity>

    @Query("DELETE FROM friends")
    suspend fun deleteFriends()

    @Query("DELETE FROM friend_requests")
    suspend fun deleteRequests()

    @Insert
    suspend fun insertFriends(friends: List<FriendEntity>)

    @Insert
    suspend fun insertRequests(requests: List<FriendRequestEntity>)

    @Transaction
    suspend fun replace(friends: List<FriendEntity>, requests: List<FriendRequestEntity>) {
        deleteFriends()
        deleteRequests()
        insertFriends(friends)
        insertRequests(requests)
    }
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile LIMIT 1")
    suspend fun get(): ProfileEntity?

    @Query("DELETE FROM profile")
    suspend fun delete()

    @Insert
    suspend fun insert(profile: ProfileEntity)

    @Transaction
    suspend fun replace(profile: ProfileEntity) {
        delete()
        insert(profile)
    }
}
