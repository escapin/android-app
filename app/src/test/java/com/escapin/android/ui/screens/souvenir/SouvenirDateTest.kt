package com.escapin.android.ui.screens.souvenir

import org.junit.Assert.assertEquals
import org.junit.Test

class SouvenirDateTest {

    @Test
    fun isoDate_isFormattedInFrench() = assertEquals("12 août 2026", formatDateSouvenir("2026-08-12"))

    @Test
    fun singleDigitDay_hasNoLeadingZero() = assertEquals("1 janvier 2027", formatDateSouvenir("2027-01-01"))

    @Test
    fun invalidDate_isReturnedAsIs() = assertEquals("bientôt", formatDateSouvenir("bientôt"))

    @Test
    fun impossibleDate_isReturnedAsIs() = assertEquals("2026-02-31", formatDateSouvenir("2026-02-31"))
}
