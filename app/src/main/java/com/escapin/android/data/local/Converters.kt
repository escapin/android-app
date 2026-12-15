package com.escapin.android.data.local

import androidx.room.TypeConverter
import com.escapin.android.data.memory.PersonDto
import com.escapin.android.data.profile.MediaDto
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Stores the list columns as JSON text, SQLite has no list type */

internal class Converters {
    @TypeConverter
    fun fromPeople(value: List<PersonDto>): String = json.encodeToString(people, value)

    @TypeConverter
    fun toPeople(value: String): List<PersonDto> = json.decodeFromString(people, value)

    @TypeConverter
    fun fromMedia(value: List<MediaDto>): String = json.encodeToString(media, value)

    @TypeConverter
    fun toMedia(value: String): List<MediaDto> = json.decodeFromString(media, value)

    @TypeConverter
    fun fromTexts(value: List<String>): String = json.encodeToString(texts, value)

    @TypeConverter
    fun toTexts(value: String): List<String> = json.decodeFromString(texts, value)
}

// Outside the class: Room's code generator cannot read the serializer() functions added by the compiler
private val json = Json { ignoreUnknownKeys = true }
private val people: KSerializer<List<PersonDto>> = ListSerializer(PersonDto.serializer())
private val media: KSerializer<List<MediaDto>> = ListSerializer(MediaDto.serializer())
private val texts: KSerializer<List<String>> = ListSerializer(String.serializer())
