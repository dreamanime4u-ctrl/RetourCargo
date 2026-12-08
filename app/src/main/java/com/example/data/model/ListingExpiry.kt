package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Date-only expiry rules for public marketplace listings.
 * A listing remains visible throughout its selected date and expires the next local day.
 */
object ListingExpiry {
    private fun formatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getDefault()
        }

    fun isDateActive(dateIso: String, todayIso: String = formatter().format(Date())): Boolean {
        if (!dateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return false
        val parsed = runCatching { formatter().parse(dateIso) }.getOrNull() ?: return false
        val normalized = formatter().format(parsed)
        return normalized == dateIso && dateIso >= todayIso
    }

    fun isTruckDateActive(travelDateIso: String, todayIso: String = formatter().format(Date())): Boolean =
        isDateActive(travelDateIso, todayIso)

    fun isCargoPickupDateActive(pickupDateIso: String, todayIso: String = formatter().format(Date())): Boolean =
        isDateActive(pickupDateIso, todayIso)
}
