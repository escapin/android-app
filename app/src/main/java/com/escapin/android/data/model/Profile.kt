package com.escapin.android.data.model

/** Profile of the signed-in user, backend mapping: firstName = name, lastName = surname, city = homeCity */

data class Profile(
    val id: String,
    val username: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val city: String,
    val avatar: String? = null,
    val banner: String? = null,
    val pinCount: Int = 0,
    val friendCount: Int = 0,
    val countries: List<String> = emptyList(),
    val trips: List<Trip> = emptyList(),
) {
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")

    /** False hides the stats card */
    val hasStats: Boolean get() = pinCount > 0 || countries.isNotEmpty() || friendCount > 0
}

/** A trip of the profile list, [month] is ISO yyyy-MM */
data class Trip(
    val id: String,
    val title: String,
    val month: String,
    val pinCount: Int,
    val photo: String,
)

