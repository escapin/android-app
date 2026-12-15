package com.escapin.android.data.local

/** Tables kept in memory, shared by the tests of the repositories that save to the local database */

class FakePinDao : PinDao {
    val rows = mutableListOf<PinEntity>()

    override suspend fun pins(mine: Boolean) = rows.filter { it.mine == mine }.sortedBy { it.position }
    override suspend fun deleteAll(mine: Boolean) {
        rows.removeAll { it.mine == mine }
    }
    override suspend fun insertAll(pins: List<PinEntity>) {
        rows += pins
    }
}

class FakeFriendDao : FriendDao {
    val friendRows = mutableListOf<FriendEntity>()
    val requestRows = mutableListOf<FriendRequestEntity>()

    override suspend fun friends() = friendRows.sortedBy { it.position }
    override suspend fun requests() = requestRows.sortedBy { it.position }
    override suspend fun deleteFriends() = friendRows.clear()
    override suspend fun deleteRequests() = requestRows.clear()
    override suspend fun insertFriends(friends: List<FriendEntity>) {
        friendRows += friends
    }
    override suspend fun insertRequests(requests: List<FriendRequestEntity>) {
        requestRows += requests
    }
}

class FakeProfileDao : ProfileDao {
    var row: ProfileEntity? = null

    override suspend fun get() = row
    override suspend fun delete() {
        row = null
    }
    override suspend fun insert(profile: ProfileEntity) {
        row = profile
    }
}
