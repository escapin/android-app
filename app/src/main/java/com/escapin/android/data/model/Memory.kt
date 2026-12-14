package com.escapin.android.data.model

/** A visited place with its photos and people; [date] is ISO yyyy-MM-dd */

data class Memory(
    val id: String,
    val title: String,
    val place: String,
    val date: String,
    val withWho: List<String>,
    val description: String,
    val cover: String,
    val photos: List<String>,
    val favorite: Boolean,
)
