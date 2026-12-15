package com.escapin.android.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.escapin.android.data.memory.PersonDto
import com.escapin.android.data.profile.MediaDto

/** Tables of the local database, [position] keeps the order of the backend lists */

/**
 * Pin as sent by the backend, kept raw since the map, the memories and the profile stats all read it.
 * [mine] tells my pins from the ones of my friends.
 */
@Entity(tableName = "pins", primaryKeys = ["id", "mine"])
data class PinEntity(
    val id: Long,
    val mine: Boolean,
    val position: Int,
    @Embedded(prefix = "owner_") val owner: PersonDto,
    val title: String,
    val description: String?,
    val place: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
    val pinDate: String,
    val visibility: String,
    val favorite: Boolean,
    val createdAt: String,
    val participants: List<PersonDto>,
    val photos: List<MediaDto>,
)

/** A friend with the avatar URL and last activity already resolved */
@Entity(tableName = "friends")
data class FriendEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val name: String,
    val username: String,
    val avatar: String?,
    val activityText: String?,
    val activityTime: Long?,
    val activityPhoto: String?,
)

@Entity(tableName = "friend_requests")
data class FriendRequestEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val name: String,
    val username: String,
    val avatar: String?,
    val mutualFriends: Int?,
)

/** Profile of the signed-in user, the table holds one row at most */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val username: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val city: String,
    val avatar: String?,
    val banner: String?,
    val pinCount: Int,
    val friendCount: Int,
    val countries: List<String>,
)
