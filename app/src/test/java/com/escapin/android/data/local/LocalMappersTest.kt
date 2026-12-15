package com.escapin.android.data.local

import com.escapin.android.data.memory.PersonDto
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendActivity
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.Profile
import com.escapin.android.data.profile.MediaDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** What goes into the local database must come back the same */
class LocalMappersTest {

    private val pin = PinDto(
        id = 7,
        owner = PersonDto(id = 42, username = "tamara", name = "Tamara"),
        title = "Santorin",
        description = null,
        place = "Santorin, Grèce",
        countryCode = "gr",
        latitude = 36.39,
        longitude = 25.46,
        pinDate = "2026-08-12",
        visibility = "friends",
        favorite = true,
        createdAt = "2026-08-12T18:00:00Z",
        participants = listOf(PersonDto(id = 3, username = "carine.l", name = "Carine")),
        photos = listOf(MediaDto(id = "a", kind = "pin_photo", url = "https://s3.test/1.jpg", thumbnailUrl = null)),
    )

    @Test
    fun pin_roundTrip() {
        assertEquals(pin, pin.toEntity(mine = true, position = 0).toDto())
    }

    @Test
    fun converters_roundTrip() {
        val converters = Converters()

        assertEquals(pin.participants, converters.toPeople(converters.fromPeople(pin.participants)))
        assertEquals(pin.photos, converters.toMedia(converters.fromMedia(pin.photos)))
        assertEquals(listOf("Grèce", "Portugal"), converters.toTexts(converters.fromTexts(listOf("Grèce", "Portugal"))))
    }

    @Test
    fun friend_roundTrip_withAndWithoutActivity() {
        val active = Friend("1", "Lina", "lina.b", "https://s3.test/a.jpg", FriendActivity("En-Vau", 1_000L, null))
        val quiet = Friend("2", "tom.rando", "tom.rando")

        assertEquals(active, active.toEntity(0).toFriend())
        assertEquals(quiet, quiet.toEntity(1).toFriend())
    }

    @Test
    fun request_roundTrip() {
        val request = FriendRequest("3", "Jules", "jules.surf", mutualFriends = 2)

        assertEquals(request, request.toEntity(0).toRequest())
    }

    @Test
    fun profile_roundTrip() {
        val profile = Profile(
            id = "42", username = "tamara", firstName = "Tamara", lastName = "Andorine", email = "t@escapin.be",
            city = "Bruxelles", avatar = null, banner = "https://s3.test/b.jpg", pinCount = 3, friendCount = 2,
            countries = listOf("Grèce", "Portugal"),
        )

        assertEquals(profile, profile.toEntity().toProfile())
    }

    @Test
    fun pinDaoSave_keepsBackendOrder_andReplacesOnlyTheSameKind() = runBlocking {
        val dao = FakePinDao()
        val second = pin.copy(id = 8)
        dao.save(mine = false, listOf(pin.copy(id = 99)))

        dao.save(mine = true, listOf(second, pin))
        dao.save(mine = true, listOf(pin, second))

        assertEquals(listOf(7L, 8L), dao.load(mine = true).map { it.id })
        assertEquals(listOf(99L), dao.load(mine = false).map { it.id })
    }
}
