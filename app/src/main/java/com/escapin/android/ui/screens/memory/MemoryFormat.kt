package com.escapin.android.ui.screens.memory

import android.content.Context
import android.content.Intent
import com.escapin.android.R
import com.escapin.android.data.model.Memory
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Date and text helpers of the memory screens */

// SimpleDateFormat instead of java.time because the app supports API 24
internal fun formatMemoryDate(isoDate: String): String {
    val date = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(isoDate)
    } catch (e: ParseException) {
        null
    } ?: return isoDate

    return SimpleDateFormat("d MMMM yyyy", Locale.FRENCH).format(date)
}

fun shareMemory(context: Context, memory: Memory) {
    val text = if (memory.place.isNotBlank()) {
        context.getString(R.string.memory_share_text, memory.title, memory.place)
    } else {
        context.getString(R.string.memory_share_text_no_place, memory.title)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.memory_share)))
}

internal fun parseWithWho(text: String): List<String> {
    return text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

// Calendar uses UTC midnight milliseconds, so stay in UTC to avoid a one-day shift
private fun isoUtcFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
    isLenient = false
}

internal fun isoDateToMillis(isoDate: String): Long? {
    try {
        return isoUtcFormat().parse(isoDate)?.time

    } catch (e: ParseException) {
        return null
    }
}

internal fun millisToIsoDate(millis: Long): String = isoUtcFormat().format(Date(millis))
