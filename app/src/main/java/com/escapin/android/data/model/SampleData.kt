package com.escapin.android.data.model

import com.escapin.android.R

/** Fake data for previews and demo */

private const val HOUR = 60 * 60 * 1000L

private const val DAY = 24 * HOUR

// Computed once at launch so relative times look the same on any day
private val now = System.currentTimeMillis()

val SampleFriends = listOf(
    Friend(
        id = "lina",
        name = "Lina",
        username = "lina.b",
        activity = FriendActivity(
            text = "Calanque d’En-Vau",
            time = now - 2 * HOUR,
            photo = "https://picsum.photos/seed/envau/200/200",
        ),
    ),
    Friend(
        id = "tom",
        name = "Tom",
        username = "tom.rando",
        activity = FriendActivity(
            text = "Lisbonne",
            time = now - 30 * HOUR,
            photo = "https://picsum.photos/seed/lisbonne/200/200",
        ),
    ),
    Friend(
        id = "sarah",
        name = "Sarah",
        username = "sarah.k",
        activity = FriendActivity(
            text = "Lac de Braies",
            time = now - 3 * DAY,
            photo = "https://picsum.photos/seed/braies/200/200",
        ),
    ),
    Friend(id = "carine", name = "Carine Lecomte", username = "carine.l"),
)

val SampleRequests = listOf(
    FriendRequest(id = "jules", name = "Jules Martin", username = "jules.surf", mutualFriends = 3),
    FriendRequest(id = "ines", name = "Inès Morel", username = "ines.voyage", mutualFriends = 1),
)

private val santoriniPhoto = "android.resource://com.escapin.android/${R.drawable.santorin}"

val SampleProfile = Profile(
    // Id chosen so the avatar gets the yellow background of the mockup
    id = "tamara.andorine",
    username = "Tamara.Andorine",
    firstName = "Tamara",
    lastName = "Andorine",
    email = "tamara.andorine@escapin.be",
    city = "Bruxelles",
    avatar = null,
    banner = "https://picsum.photos/seed/escapin-banniere/1200/600",
    pinCount = 39,
    friendCount = 24,
    countries = listOf("Grèce", "Portugal", "Espagne", "Italie", "Croatie", "Maroc", "France", "Islande", "Norvège"),
    trips = listOf(
        Trip(id = "v1", title = "Grèce - Cyclades", month = "2026-08", pinCount = 12, photo = santoriniPhoto),
        Trip(id = "v2", title = "Portugal - Lisbonne", month = "2026-05", pinCount = 8, photo = santoriniPhoto),
        Trip(id = "v3", title = "Espagne - Séville", month = "2026-03", pinCount = 6, photo = santoriniPhoto),
        Trip(id = "v4", title = "Italie - Dolomites", month = "2025-09", pinCount = 13, photo = santoriniPhoto),
    ),
)

/** Fake memory for previews and demo */
val SampleMemory = Memory(
    id = "1",
    title = "Mer remplie d’eau",
    place = "Santorin, Grèce",
    date = "2026-08-12",
    withWho = listOf("Carine Lecomte"),
    description = "Une mer incroyablement bonne et chaude, avec une vue sur la caldeira qu’on n’est pas près d’oublier.",
    cover = "android.resource://com.escapin.android/${R.drawable.santorin}",
    photos = listOf(
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
    ),
    favorite = true,
)
