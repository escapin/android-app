package com.escapin.android.ui.screens.profile

import com.escapin.android.data.model.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileTest {

    // countryChips: 4 chips then "+N"

    @Test
    fun countryChips_moreThanFour_showsRemaining() {
        val chips = countryChips(listOf("Grèce", "Portugal", "Espagne", "Italie", "Croatie", "Maroc"))
        assertEquals(listOf("Grèce", "Portugal", "Espagne", "Italie"), chips.visible)
        assertEquals(2, chips.remaining)
    }

    @Test
    fun countryChips_exactlyFour_noRemaining() = assertEquals(0, countryChips(listOf("A", "B", "C", "D")).remaining)

    @Test
    fun countryChips_empty() = assertEquals(CountryChips(emptyList(), 0), countryChips(emptyList()))

    // formatMonthYear: "Août 2026"

    @Test
    fun formatMonthYear_month() = assertEquals("Août 2026", formatMonthYear("2026-08"))

    @Test
    fun formatMonthYear_fullDate() = assertEquals("Décembre 2025", formatMonthYear("2025-12-24"))

    @Test
    fun formatMonthYear_invalid_returnedAsIs() = assertEquals("bientôt", formatMonthYear("bientôt"))

    // identityLine: "@Tamara.Andorine, Bruxelles"

    @Test
    fun identityLine_withCity() = assertEquals("@Tamara.Andorine, Bruxelles", identityLine("Tamara.Andorine", "Bruxelles"))

    @Test
    fun identityLine_withoutCity() = assertEquals("@Tamara.Andorine", identityLine("Tamara.Andorine", "  "))

    // isValidUsername

    @Test
    fun username_valid() {
        assertTrue(isValidUsername("tamara.andorine"))
        assertTrue(isValidUsername("jules_surf34"))
        assertTrue(isValidUsername("abc"))
        assertTrue(isValidUsername("a".repeat(30)))
    }

    @Test
    fun username_invalid() {
        assertFalse(isValidUsername("ta"))              // too short
        assertFalse(isValidUsername("Tamara Andorine")) // space
        assertFalse(isValidUsername("tamara@"))         // forbidden character
        assertFalse(isValidUsername("a".repeat(31)))    // too long
        // Backend rules: no uppercase, no accent, no dash
        assertFalse(isValidUsername("Tamara.Andorine"))
        assertFalse(isValidUsername("inès"))
        assertFalse(isValidUsername("jules-surf"))
    }

    // isValidEmail

    @Test
    fun email_valid() = assertTrue(isValidEmail("tamara.andorine@escapin.be"))

    @Test
    fun email_invalid() {
        assertFalse(isValidEmail("tamara@"))
        assertFalse(isValidEmail("tamara.escapin.be"))
        assertFalse(isValidEmail("tamara @escapin.be"))
        assertFalse(isValidEmail("tamara@escapin"))
    }

    // fullName

    @Test
    fun fullName_skipsBlankParts() {
        val profile = Profile(id = "1", username = "t", firstName = "Tamara", lastName = "", email = "", city = "")
        assertEquals("Tamara", profile.fullName)
    }
}
