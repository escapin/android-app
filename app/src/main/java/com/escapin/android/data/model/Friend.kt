package com.escapin.android.data.model

/** A friend as shown on the Friends page; [username] has no @ prefix */

data class Friend(
    val id: String,
    val name: String,
    val username: String,
    val avatar: String? = null,
    val activity: FriendActivity? = null,
)

/** Last activity of a friend; [time] is epoch milliseconds */
data class FriendActivity(
    val text: String,
    val time: Long,
    val photo: String? = null,
)

/** A received friend request, waiting for an answer */
data class FriendRequest(
    val id: String,
    val name: String,
    val username: String,
    val avatar: String? = null,
    val mutualFriends: Int? = null,
)

/** When a request is accepted, the person becomes a friend with no activity yet */
fun FriendRequest.toFriend(): Friend = Friend(id = id, name = name, username = username, avatar = avatar)

/** User found by the username search */
data class UserFound(
    val id: String,
    val name: String,
    val username: String,
    val avatar: String? = null,
)

/** Profile of another user, the backend gives no email, city or stats here */
data class PublicProfile(
    val username: String,
    val firstName: String = "",
    val lastName: String = "",
    val avatar: String? = null,
    val banner: String? = null,
) {
    /** First and last name, or the username when both are empty */
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { username }
}

