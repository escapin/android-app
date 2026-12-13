package com.escapin.android.ui.screens.souvenir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SouvenirEditTest {

    @Test
    fun avecQui_isSplitOnCommas() =
        assertEquals(listOf("Carine Lecomte", "Jules"), parseAvecQui("Carine Lecomte, Jules"))

    @Test
    fun avecQui_ignoresSpacesAndEmptyNames() =
        assertEquals(listOf("Carine", "Jules"), parseAvecQui("  Carine ,, Jules , "))

    @Test
    fun avecQui_emptyText_givesEmptyList() = assertEquals(emptyList<String>(), parseAvecQui("   "))

    @Test
    fun date_roundTrip_keepsTheSameDay() =
        assertEquals("2026-08-12", millisToIsoDate(isoDateToMillis("2026-08-12")!!))

    @Test
    fun date_isMidnightUtc() = assertEquals(1786492800000L, isoDateToMillis("2026-08-12"))

    @Test
    fun invalidDate_givesNull() = assertNull(isoDateToMillis("bientôt"))
}
