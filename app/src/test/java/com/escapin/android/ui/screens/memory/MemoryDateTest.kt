package com.escapin.android.ui.screens.memory

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoryDateTest {

    @Test
    fun isoDate_isFormattedInFrench() = assertEquals("12 août 2026", formatMemoryDate("2026-08-12"))

    @Test
    fun singleDigitDay_hasNoLeadingZero() = assertEquals("1 janvier 2027", formatMemoryDate("2027-01-01"))

    @Test
    fun invalidDate_isReturnedAsIs() = assertEquals("bientôt", formatMemoryDate("bientôt"))

    @Test
    fun impossibleDate_isReturnedAsIs() = assertEquals("2026-02-31", formatMemoryDate("2026-02-31"))
}
