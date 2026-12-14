package com.escapin.android.data.local

import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendActivity
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.Profile

/** Conversions between the app models and the rows of the local database */

/** Keeps [pins] in the backend order, replacing the previous ones of the same kind */
suspend fun PinDao.save(mine: Boolean, pins: List<PinDto>) =
    replace(mine, pins.mapIndexed { position, pin -> pin.toEntity(mine, position) })

suspend fun PinDao.load(mine: Boolean): List<PinDto> = pins(mine).map { it.toDto() }

internal fun PinDto.toEntity(mine: Boolean, position: Int) = PinEntity(
    id = id,
    mine = mine,
    position = position,
    owner = owner,
    title = title,
    description = description,
    place = place,
    countryCode = countryCode,
    latitude = latitude,
    longitude = longitude,
    pinDate = pinDate,
    visibility = visibility,
    favorite = favorite,
    createdAt = createdAt,
    participants = participants,
    photos = photos,
)

internal fun PinEntity.toDto() = PinDto(
    id = id,
    owner = owner,
    title = title,
    description = description,
    place = place,
    countryCode = countryCode,
    latitude = latitude,
    longitude = longitude,
    pinDate = pinDate,
    visibility = visibility,
    favorite = favorite,
    createdAt = createdAt,
    participants = participants,
    photos = photos,
)

suspend fun FriendDao.save(friends: List<Friend>, requests: List<FriendRequest>) = replace(
    friends = friends.mapIndexed { position, friend -> friend.toEntity(position) },
    requests = requests.mapIndexed { position, request -> request.toEntity(position) },
)

internal fun Friend.toEntity(position: Int) = FriendEntity(
    id = id,
    position = position,
    name = name,
    username = username,
    avatar = avatar,
    activityText = activity?.text,
    activityTime = activity?.time,
    activityPhoto = activity?.photo,
)

internal fun FriendEntity.toFriend() = Friend(
    id = id,
    name = name,
    username = username,
    avatar = avatar,
    activity = if (activityText != null && activityTime != null) {
        FriendActivity(text = activityText, time = activityTime, photo = activityPhoto)
    } else {
        null
    },
)

internal fun FriendRequest.toEntity(position: Int) = FriendRequestEntity(
    id = id,
    position = position,
    name = name,
    username = username,
    avatar = avatar,
    mutualFriends = mutualFriends,
)

internal fun FriendRequestEntity.toRequest() = FriendRequest(
    id = id,
    name = name,
    username = username,
    avatar = avatar,
    mutualFriends = mutualFriends,
)

/** Trips are left out: no endpoint gives them yet */
internal fun Profile.toEntity() = ProfileEntity(
    id = id,
    username = username,
    firstName = firstName,
    lastName = lastName,
    email = email,
    city = city,
    avatar = avatar,
    banner = banner,
    pinCount = pinCount,
    friendCount = friendCount,
    countries = countries,
)

internal fun ProfileEntity.toProfile() = Profile(
    id = id,
    username = username,
    firstName = firstName,
    lastName = lastName,
    email = email,
    city = city,
    avatar = avatar,
    banner = banner,
    pinCount = pinCount,
    friendCount = friendCount,
    countries = countries,
)
