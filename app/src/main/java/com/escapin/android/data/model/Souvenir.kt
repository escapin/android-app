package com.escapin.android.data.model
import com.escapin.android.R

/** A visited place with its photos and people; [date] is ISO yyyy-MM-dd */

data class Souvenir(
    val id: String,
    val titre: String,
    val lieu: String,
    val date: String,
    val avecQui: List<String>,
    val description: String,
    val couverture: String,
    val photos: List<String>,
    val favori: Boolean,
)

/** Fake memory for previews and demo */
val SouvenirExemple = Souvenir(
    id = "1",
    titre = "Mer remplie d’eau",
    lieu = "Santorin, Grèce",
    date = "2026-08-12",
    avecQui = listOf("Carine Lecomte"),
    description = "Une mer incroyablement bonne et chaude, avec une vue sur la caldeira qu’on n’est pas près d’oublier.",
    couverture = "android.resource://com.escapin.android/${R.drawable.santorin}",
    photos = listOf(
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
    ),
    favori = true,
)
