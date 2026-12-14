package com.escapin.android.ui.screens.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoryEditTest {

    @Test
    fun withWho_isSplitOnCommas() =
        assertEquals(listOf("Carine Lecomte", "Jules"), parseWithWho("Carine Lecomte, Jules"))

    @Test
    fun withWho_ignoresSpacesAndEmptyNames() =
        assertEquals(listOf("Carine", "Jules"), parseWithWho("  Carine ,, Jules , "))

    @Test
    fun withWho_emptyText_givesEmptyList() = assertEquals(emptyList<String>(), parseWithWho("   "))

    @Test
    fun date_roundTrip_keepsTheSameDay() =
        assertEquals("2026-08-12", millisToIsoDate(isoDateToMillis("2026-08-12")!!))

    @Test
    fun date_isMidnightUtc() = assertEquals(1786492800000L, isoDateToMillis("2026-08-12"))

    @Test
    fun invalidDate_givesNull() = assertNull(isoDateToMillis("bientôt"))
}
