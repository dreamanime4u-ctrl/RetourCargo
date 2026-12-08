package com.example.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListingExpiryTest {
    @Test
    fun keepsListingsVisibleThroughoutTheirSelectedDate() {
        assertTrue(ListingExpiry.isDateActive("2026-12-08", "2026-12-08"))
        assertTrue(ListingExpiry.isDateActive("2026-12-09", "2026-12-08"))
    }

    @Test
    fun expiresListingsOnlyAfterTheirSelectedDate() {
        assertFalse(ListingExpiry.isDateActive("2026-12-07", "2026-12-08"))
    }

    @Test
    fun rejectsMalformedDatesInsteadOfShowingInvalidListings() {
        assertFalse(ListingExpiry.isDateActive("08-12-2026", "2026-12-08"))
        assertFalse(ListingExpiry.isDateActive("2026-02-30", "2026-12-08"))
        assertFalse(ListingExpiry.isDateActive("", "2026-12-08"))
    }
}
