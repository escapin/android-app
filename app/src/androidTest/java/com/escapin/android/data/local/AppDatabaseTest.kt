package com.escapin.android.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.escapin.android.data.memory.PersonDto
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendActivity
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.Profile
import com.escapin.android.data.profile.MediaDto
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real SQLite on the phone, kept in memory: checks the queries, the converters and the transactions */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {
    private lateinit var db: AppDatabase

    @Before
    fun open() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun close() = db.close()

    private fun pin(id: Long) = PinDto(
        id = id,
        owner = PersonDto(id = 42, username = "tamara", name = "Tamara"),
        title = "Pin $id",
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
    fun pins_comeBackInOrder_andEachKindIsReplacedAlone() = runBlocking {
        val dao = db.pinDao()
        dao.save(mine = false, listOf(pin(99)))
        dao.save(mine = true, listOf(pin(1), pin(2)))

        dao.save(mine = true, listOf(pin(3), pin(1)))

        assertEquals(listOf(pin(3), pin(1)), dao.load(mine = true))
        assertEquals(listOf(pin(99)), dao.load(mine = false))
    }

    @Test
    fun friendsAndRequests_comeBackTheSame() = runBlocking {
        val dao = db.friendDao()
        val friends = listOf(
            Friend("1", "Lina", "lina.b", "https://s3.test/a.jpg", FriendActivity("En-Vau", 1_000L, null)),
            Friend("2", "tom.rando", "tom.rando"),
        )
        val requests = listOf(FriendRequest("3", "Jules", "jules.surf"))
        dao.save(listOf(Friend("9", "Old", "old")), emptyList())

        dao.save(friends, requests)

        assertEquals(friends, dao.friends().map { it.toFriend() })
        assertEquals(requests, dao.requests().map { it.toRequest() })
    }

    @Test
    fun profile_keepsOneRow() = runBlocking {
        val dao = db.profileDao()
        val profile = Profile(
            id = "42", username = "tamara", firstName = "Tamara", lastName = "Andorine", email = "t@escapin.be",
            city = "Bruxelles", pinCount = 3, countries = listOf("Grèce", "Portugal"),
        )
        dao.replace(profile.copy(id = "1", username = "other").toEntity())

        dao.replace(profile.toEntity())

        assertEquals(profile, dao.get()?.toProfile())
    }

    @Test
    fun clear_emptiesEveryTable() = runBlocking {
        db.pinDao().save(mine = true, listOf(pin(1)))
        db.friendDao().save(listOf(Friend("2", "tom", "tom")), emptyList())
        db.profileDao().replace(Profile("42", "t", "", "", "", "").toEntity())

        db.clear()

        assertEquals(emptyList<PinDto>(), db.pinDao().load(mine = true))
        assertEquals(emptyList<FriendEntity>(), db.friendDao().friends())
        assertNull(db.profileDao().get())
    }
}
