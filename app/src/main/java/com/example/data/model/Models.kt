package com.example.data.model

import java.text.Normalizer

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    FRENCH("fr");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ARABIC
    }
}

enum class UserRole {
    CARGO_OWNER,
    DRIVER,
    BOTH
}

enum class AccountStatus {
    ACTIVE,
    SUSPENDED
}

enum class WeightUnit(val key: String) {
    TONS("tons"),
    KG("kg");

    companion object {
        fun fromKey(key: String?): WeightUnit =
            entries.firstOrNull { it.key == key } ?: TONS
    }
}

enum class TruckType(val key: String) {
    SMALL_DELIVERY("small_delivery"),
    MEDIUM_TRUCK("medium_truck"),
    LARGE_TRUCK("large_truck"),
    SEMI_TRAILER("semi_trailer"),
    REFRIGERATED("refrigerated"),
    FLATBED("flatbed"),
    OTHER("other");

    companion object {
        fun fromKey(key: String?): TruckType =
            entries.firstOrNull { it.key == key } ?: MEDIUM_TRUCK
    }
}

enum class CargoType(val key: String) {
    PALLETS("pallets"),
    FOOD_PRODUCTS("food"),
    AGRICULTURAL("agricultural"),
    CONSTRUCTION("construction"),
    FURNITURE("furniture"),
    TEXTILES("textiles"),
    INDUSTRIAL("industrial"),
    GENERAL("general"),
    OTHER("other");

    companion object {
        fun fromKey(key: String?): CargoType =
            entries.firstOrNull { it.key == key } ?: GENERAL
    }
}

enum class ListingStatus(val key: String) {
    ACTIVE("active"),
    COMPLETED("completed"),
    EXPIRED("expired"),
    CANCELLED("cancelled"),
    HIDDEN("hidden");

    companion object {
        fun fromKey(key: String?): ListingStatus =
            entries.firstOrNull { it.key == key } ?: ACTIVE
    }
}

enum class ListingCategory(val key: String) {
    TRUCK("truck"),
    CARGO("cargo")
}

data class MoroccanCity(
    val id: String,
    val nameAr: String,
    val nameFr: String,
    val regionAr: String = "",
    val regionFr: String = "",
    val isCustom: Boolean = false
) {
    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.FRENCH -> nameFr
    }

    fun regionName(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> regionAr
        AppLanguage.FRENCH -> regionFr
    }

    fun matchesQuery(query: String): Boolean {
        val raw = query.trim()
        if (raw.isEmpty()) return true
        val normQuery = normalizeForSearch(raw)
        return normalizeForSearch(nameFr).contains(normQuery) ||
            normalizeForSearch(nameAr).contains(normQuery)
    }

    private fun normalizeForSearch(input: String): String {
        val stripped = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
        return buildString(stripped.length) {
            for (ch in stripped.lowercase()) {
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                    'ى' -> append('ي')
                    'ة' -> append('ه')
                    'ؤ' -> append('و')
                    'ئ' -> append('ي')
                    '\u0640' -> Unit // tatweel
                    else -> append(ch)
                }
            }
        }
    }

    companion object {
        fun custom(name: String): MoroccanCity {
            val trimmed = name.trim()
            return MoroccanCity(
                id = "custom_${trimmed.lowercase().replace("\\s+".toRegex(), "_")}",
                nameAr = trimmed,
                nameFr = trimmed,
                regionAr = "",
                regionFr = "",
                isCustom = true
            )
        }
    }
}

data class TruckListing(
    val id: String,
    val ownerId: String = "sample_owner",
    val departureCity: MoroccanCity,
    val destinationCity: MoroccanCity,
    val travelDateIso: String,
    val truckType: TruckType,
    val availableCapacityTons: Double,
    val acceptedCargoTypes: Set<CargoType>,
    val availableSpaceDescription: String,
    val askingPriceMad: Int?,
    val isPriceNegotiable: Boolean = true,
    val additionalInfoAr: String = "",
    val additionalInfoFr: String = "",
    val driverName: String,
    val companyName: String? = null,
    val phoneNumber: String,
    val isSample: Boolean = true,
    val status: ListingStatus = ListingStatus.ACTIVE,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val customTruckType: String = "",
    val customAcceptedCargoType: String = "",
    val departureTime: String = "",
    val verified: Boolean = false,
    val reportCount: Int = 0,
    val deviceId: String = ""
) {
    fun additionalInfo(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> additionalInfoAr
        AppLanguage.FRENCH -> additionalInfoFr
    }
}

data class CargoRequest(
    val id: String,
    val ownerId: String = "sample_owner",
    val pickupCity: MoroccanCity,
    val destinationCity: MoroccanCity,
    val cargoType: CargoType,
    val cargoDescriptionAr: String,
    val cargoDescriptionFr: String,
    val weightValue: Double,
    val weightUnit: WeightUnit = WeightUnit.TONS,
    val dimensionsOrVolume: String = "",
    val preferredPickupDateIso: String,
    val preferredDeliveryDateIso: String,
    val budgetMad: Int?,
    val isPriceNegotiable: Boolean = true,
    val ownerName: String,
    val companyName: String? = null,
    val phoneNumber: String,
    val isSample: Boolean = true,
    val status: ListingStatus = ListingStatus.ACTIVE,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val customCargoType: String = "",
    val verified: Boolean = false,
    val reportCount: Int = 0,
    val deviceId: String = ""
) {
    val weightInTons: Double
        get() = when (weightUnit) {
            WeightUnit.TONS -> weightValue
            WeightUnit.KG -> weightValue / 1000.0
        }

    fun cargoDescription(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> cargoDescriptionAr
        AppLanguage.FRENCH -> cargoDescriptionFr
    }
}

data class UserAccount(
    val id: String = "guest_local",
    val fullName: String = "",
    val companyName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val homeCity: MoroccanCity? = null,
    val role: UserRole = UserRole.BOTH,
    val status: AccountStatus = AccountStatus.ACTIVE,
    val isLoggedIn: Boolean = false,
    val isAnonymous: Boolean = false,
    val isPhoneVerified: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val verifiedPhones: List<String> = emptyList()
)

data class AppPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val activeUser: UserAccount = UserAccount()
)

enum class SearchMode {
    TRUCKS,
    CARGO_REQUESTS
}

enum class DateFilterOption {
    ANY,
    TODAY,
    TOMORROW,
    SPECIFIC
}

data class SearchFilter(
    val mode: SearchMode = SearchMode.TRUCKS,
    val departureCity: MoroccanCity? = null,
    val destinationCity: MoroccanCity? = null,
    val dateFilter: DateFilterOption = DateFilterOption.ANY,
    val specificDateIso: String? = null,
    val truckType: TruckType? = null,
    val cargoType: CargoType? = null,
    val customTruckTypeQuery: String = "",
    val customCargoTypeQuery: String = "",
    val minCapacityTons: Double? = null,
    val maxWeightTons: Double? = null,
    val minPriceMad: Int? = null,
    val maxPriceMad: Int? = null,
    val includeReverseReturn: Boolean = true,
    val favoritesOnly: Boolean = false
)

enum class MatchQuality {
    EXACT_MATCH,
    REVERSE_ROUTE_MATCH,
    PARTIAL_MATCH,
    GENERAL
}

data class ScoredTruckMatch(
    val listing: TruckListing,
    val score: Int,
    val quality: MatchQuality
)

data class ScoredCargoMatch(
    val request: CargoRequest,
    val score: Int,
    val quality: MatchQuality
)

enum class NotificationType {
    NEW_MATCHING_TRUCK,
    NEW_MATCHING_CARGO,
    LISTING_UPDATE,
    ACCOUNT_NOTICE
}

data class AppNotificationItem(
    val id: String,
    val type: NotificationType,
    val titleAr: String,
    val titleFr: String,
    val bodyAr: String,
    val bodyFr: String,
    val relatedListingId: String? = null,
    val relatedCategory: ListingCategory? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
) {
    fun title(language: AppLanguage): String = if (language == AppLanguage.ARABIC) titleAr else titleFr
    fun body(language: AppLanguage): String = if (language == AppLanguage.ARABIC) bodyAr else bodyFr
}

enum class ReportReason(val key: String) {
    MISLEADING("misleading"),
    SPAM("spam"),
    SUSPICIOUS_CONTACT("suspicious_contact"),
    INAPPROPRIATE("inappropriate")
}

data class ListingReport(
    val id: String,
    val listingId: String,
    val category: ListingCategory,
    val reporterId: String,
    val reason: ReportReason,
    val notes: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val deviceId: String = ""
)

data class TransportReview(
    val id: String,
    val targetUserId: String,
    val targetRole: UserRole,
    val authorId: String,
    val authorName: String,
    val listingId: String,
    val rating: Int,
    val comment: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
