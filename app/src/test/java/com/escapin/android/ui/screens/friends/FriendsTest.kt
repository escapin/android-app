package com.escapin.android.ui.screens.friends

import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendActivity
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.UserFound
import com.escapin.android.ui.screens.friends.TimeSince.Period
import org.junit.Assert.assertEquals
import org.junit.Test

class FriendsTest {

    private val now = 1_800_000_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    // timeSince: "2 h", "yesterday", "3 d"

    @Test
    fun lessThanAMinute_isNow() = assertEquals(TimeSince(Period.Now), timeSince(now - 30_000, now))

    @Test
    fun futureDate_isNow() = assertEquals(TimeSince(Period.Now), timeSince(now + hour, now))

    @Test
    fun minutes() = assertEquals(TimeSince(Period.Minutes, 45), timeSince(now - 45 * minute, now))

    @Test
    fun hours_areRoundedDown() =
        assertEquals(TimeSince(Period.Hours, 2), timeSince(now - 2 * hour - 59 * minute, now))

    @Test
    fun between24And48Hours_isYesterday() =
        assertEquals(TimeSince(Period.Yesterday), timeSince(now - 30 * hour, now))

    @Test
    fun days() = assertEquals(TimeSince(Period.Days, 3), timeSince(now - 3 * day, now))

    @Test
    fun weeks() = assertEquals(TimeSince(Period.Weeks, 2), timeSince(now - 15 * day, now))

    // sortByActivity

    @Test
    fun friends_areSortedByMostRecentActivity_andInactiveLast() {
        val inactive = Friend(id = "a", name = "A", username = "a")
        val old = Friend(id = "b", name = "B", username = "b", activity = FriendActivity("x", time = now - day))
        val recent = Friend(id = "c", name = "C", username = "c", activity = FriendActivity("x", time = now - hour))
        assertEquals(listOf(recent, old, inactive), sortByActivity(listOf(inactive, old, recent)))
    }

    // normalizeUsername

    @Test
    fun username_losesAtSignAndSpaces() = assertEquals("jules.surf", normalizeUsername("  @jules.surf "))

    @Test
    fun username_keepsItsCase() = assertEquals("Jules.Surf", normalizeUsername("Jules.Surf"))

    @Test
    fun blankUsername_isEmpty() = assertEquals("", normalizeUsername("  @ "))

    // userStatus: button of a search result

    @Test
    fun searchResult_status() {
        val friends = listOf(Friend(id = "1", name = "Lina", username = "lina.b"))
        val requests = listOf(FriendRequest(id = "3", name = "Jules", username = "jules.surf"))
        fun status(id: String) = userStatus(UserFound(id, "x", "x"), friends, requests, setOf("5"))

        assertEquals(UserStatus.Friend, status("1"))
        assertEquals(UserStatus.RequestReceived, status("3"))
        assertEquals(UserStatus.RequestSent, status("5"))
        assertEquals(UserStatus.None, status("7"))
    }
}
