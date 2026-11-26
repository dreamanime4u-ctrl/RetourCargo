package com.example.data.repository

import com.example.data.local.PasswordHasher
import com.example.data.local.StoredAuthRecord
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AccountStatus
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotificationItem
import com.example.data.model.AppPreferences
import com.example.data.model.CargoRequest
import com.example.data.model.ListingCategory
import com.example.data.model.ListingReport
import com.example.data.model.ListingStatus
import com.example.data.model.MoroccanCity
import com.example.data.model.NotificationType
import com.example.data.model.ReportReason
import com.example.data.model.TransportReview
import com.example.data.model.TruckListing
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.sample.MoroccanCitiesData
import com.example.data.sample.SampleListingsData
import com.example.domain.SmartMatchingEngine
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Firebase Integration Architecture Contracts:
 * - AuthRepository -> Firebase Authentication (Phone OTP / Email+Password)
 * - FreightRepository -> Cloud Firestore collections: "truck_listings", "cargo_requests", "cities"
 * - Storage (future) -> Firebase Storage buckets: "cargo_photos/{listingId}", "truck_docs/{uid}"
 * - NotificationRepository -> Firebase Cloud Messaging (FCM) topic & token triggers
 * - TrustAndModerationRepository -> Cloud Firestore collections: "reviews", "reports"
 * - AdminModerationRepository -> Cloud Functions + Admin claims for user/listing moderation
 */

interface FreightRepository {
    val truckListings: Flow<List<TruckListing>>
    val cargoRequests: Flow<List<CargoRequest>>
    val availableCities: Flow<List<MoroccanCity>>

    suspend fun refreshListings()
    suspend fun addCustomCity(city: MoroccanCity): Result<Unit>
    suspend fun publishOrUpdateTruckListing(listing: TruckListing): Result<Unit>
    suspend fun publishOrUpdateCargoRequest(request: CargoRequest): Result<Unit>
    suspend fun updateTruckStatus(listingId: String, ownerId: String, status: ListingStatus): Result<Unit>
    suspend fun updateCargoStatus(requestId: String, ownerId: String, status: ListingStatus): Result<Unit>
    suspend fun deleteTruckListing(listingId: String, ownerId: String): Result<Unit>
    suspend fun deleteCargoRequest(requestId: String, ownerId: String): Result<Unit>
}

interface AuthRepository {
    val appPreferences: Flow<AppPreferences>

    suspend fun register(
        fullName: String,
        companyName: String,
        phoneNumber: String,
        email: String,
        password: String,
        homeCity: MoroccanCity?,
        role: UserRole
    ): Result<UserAccount>

    suspend fun login(identifier: String, password: String): Result<UserAccount>
    suspend fun updateProfile(account: UserAccount): Result<Unit>
    suspend fun updateLanguage(language: AppLanguage): Result<Unit>
    suspend fun logout(): Result<Unit>
}

interface FavoritesRepository {
    val favoriteIds: Flow<Set<String>>
    suspend fun toggleFavorite(listingId: String)
}

interface NotificationRepository {
    val notifications: Flow<List<AppNotificationItem>>
    suspend fun markAllRead(ids: Set<String>)
}

interface TrustAndModerationRepository {
    val blockedListingIds: Flow<Set<String>>
    val reports: Flow<List<ListingReport>>
    val reviews: Flow<List<TransportReview>>

    suspend fun reportListing(
        listingId: String,
        category: ListingCategory,
        reporterId: String,
        reason: ReportReason,
        notes: String,
        alsoBlock: Boolean
    ): Result<Unit>

    suspend fun blockListing(listingId: String)
    suspend fun submitReview(review: TransportReview): Result<Unit>
}

/**
 * Scalable administrative contract for future Cloud Functions / Firestore Admin Console.
 */
interface AdminModerationRepository {
    suspend fun reviewFlaggedListings(): Result<List<ListingReport>>
    suspend fun removeInappropriateListing(listingId: String, category: ListingCategory): Result<Unit>
    suspend fun suspendAccount(userId: String, reason: String): Result<Unit>
    suspend fun updateAccountStatus(userId: String, status: AccountStatus): Result<Unit>
}

class LocalPrototypeMarketplaceRepository(
    private val dataStore: UserPreferencesDataStore
) : FreightRepository,
    AuthRepository,
    FavoritesRepository,
    NotificationRepository,
    TrustAndModerationRepository {

    private val sampleTrucksFlow = MutableStateFlow(SampleListingsData.initialTruckListings())
    private val sampleCargoFlow = MutableStateFlow(SampleListingsData.initialCargoRequests())

    override val appPreferences: Flow<AppPreferences> = dataStore.appPreferencesFlow

    override val availableCities: Flow<List<MoroccanCity>> =
        dataStore.customCitiesFlow.map { custom ->
            (MoroccanCitiesData.allCities + custom).distinctBy { it.id }
        }

    override val truckListings: Flow<List<TruckListing>> =
        combine(dataStore.myTruckListingsFlow, sampleTrucksFlow) { mine, samples ->
            (mine + samples).sortedByDescending { it.createdAtMillis }
        }

    override val cargoRequests: Flow<List<CargoRequest>> =
        combine(dataStore.myCargoRequestsFlow, sampleCargoFlow) { mine, samples ->
            (mine + samples).sortedByDescending { it.createdAtMillis }
        }

    override val favoriteIds: Flow<Set<String>> = dataStore.favoriteIdsFlow
    override val blockedListingIds: Flow<Set<String>> = dataStore.blockedIdsFlow
    override val reports: Flow<List<ListingReport>> = dataStore.reportsFlow
    override val reviews: Flow<List<TransportReview>> = dataStore.reviewsFlow

    override val notifications: Flow<List<AppNotificationItem>> =
        combine(
            dataStore.myTruckListingsFlow,
            dataStore.myCargoRequestsFlow,
            truckListings,
            cargoRequests,
            dataStore.readNotificationIdsFlow
        ) { myTrucks, myCargo, allTrucks, allCargo, readIds ->
            buildList {
                // Local match alerts derived from user's own active listings
                myTrucks.filter { it.status == ListingStatus.ACTIVE }.forEach { truck ->
                    val matches = SmartMatchingEngine.findMatchingCargoForTruck(truck, allCargo)
                    if (matches.isNotEmpty()) {
                        val id = "notif_match_truck_${truck.id}_${matches.size}"
                        add(
                            AppNotificationItem(
                                id = id,
                                type = NotificationType.NEW_MATCHING_CARGO,
                                titleAr = "تطابق جديد لرحلة شاحنتك",
                                titleFr = "Nouvelles correspondances pour votre camion",
                                bodyAr = "تم العثور على ${matches.size} طلب(ات) بضاعة لمسار ${truck.departureCity.nameAr} ← ${truck.destinationCity.nameAr}.",
                                bodyFr = "${matches.size} demande(s) de fret compatible(s) pour ${truck.departureCity.nameFr} → ${truck.destinationCity.nameFr}.",
                                relatedListingId = truck.id,
                                relatedCategory = ListingCategory.TRUCK,
                                timestampMillis = truck.createdAtMillis,
                                isRead = id in readIds
                            )
                        )
                    }
                }
                myCargo.filter { it.status == ListingStatus.ACTIVE }.forEach { cargo ->
                    val matches = SmartMatchingEngine.findMatchingTrucksForCargo(cargo, allTrucks)
                    if (matches.isNotEmpty()) {
                        val id = "notif_match_cargo_${cargo.id}_${matches.size}"
                        add(
                            AppNotificationItem(
                                id = id,
                                type = NotificationType.NEW_MATCHING_TRUCK,
                                titleAr = "شاحنات مناسبة لبضاعتك",
                                titleFr = "Camions compatibles trouvés",
                                bodyAr = "تتوفر ${matches.size} شاحنة(ات) لمسار ${cargo.pickupCity.nameAr} ← ${cargo.destinationCity.nameAr}.",
                                bodyFr = "${matches.size} camion(s) disponible(s) pour ${cargo.pickupCity.nameFr} → ${cargo.destinationCity.nameFr}.",
                                relatedListingId = cargo.id,
                                relatedCategory = ListingCategory.CARGO,
                                timestampMillis = cargo.createdAtMillis,
                                isRead = id in readIds
                            )
                        )
                    }
                }
                val noticeId = "notif_fcm_architecture_notice"
                add(
                    AppNotificationItem(
                        id = noticeId,
                        type = NotificationType.ACCOUNT_NOTICE,
                        titleAr = "تنبيهات محلية (جاهز لـ FCM)",
                        titleFr = "Alertes locales (prêt pour FCM)",
                        bodyAr = "تعمل التنبيهات الفورية السحابية (Push) بعد ربط Firebase Cloud Messaging مستقبلاً.",
                        bodyFr = "Les notifications push en temps réel seront activées lors de la connexion à Firebase Cloud Messaging.",
                        timestampMillis = System.currentTimeMillis() - 86_400_000L,
                        isRead = noticeId in readIds
                    )
                )
            }
        }

    override suspend fun refreshListings() {
        delay(220)
        sampleTrucksFlow.value = SampleListingsData.initialTruckListings()
        sampleCargoFlow.value = SampleListingsData.initialCargoRequests()
    }

    override suspend fun addCustomCity(city: MoroccanCity): Result<Unit> = runCatching {
        val current = dataStore.customCitiesFlow.first()
        if (current.none { it.id == city.id }) {
            dataStore.saveCustomCities(current + city)
        }
    }

    override suspend fun publishOrUpdateTruckListing(listing: TruckListing): Result<Unit> = runCatching {
        val current = dataStore.myTruckListingsFlow.first()
        val exists = current.any { it.id == listing.id }
        val updated = if (exists) {
            current.map { existing ->
                if (existing.id == listing.id && existing.ownerId == listing.ownerId) listing else existing
            }
        } else {
            listOf(listing) + current
        }
        dataStore.saveMyTruckListings(updated)
    }

    override suspend fun publishOrUpdateCargoRequest(request: CargoRequest): Result<Unit> = runCatching {
        val current = dataStore.myCargoRequestsFlow.first()
        val exists = current.any { it.id == request.id }
        val updated = if (exists) {
            current.map { existing ->
                if (existing.id == request.id && existing.ownerId == request.ownerId) request else existing
            }
        } else {
            listOf(request) + current
        }
        dataStore.saveMyCargoRequests(updated)
    }

    override suspend fun updateTruckStatus(
        listingId: String,
        ownerId: String,
        status: ListingStatus
    ): Result<Unit> = runCatching {
        val current = dataStore.myTruckListingsFlow.first()
        val target = current.firstOrNull { it.id == listingId }
            ?: error("Listing not found")
        check(target.ownerId == ownerId) { "Unauthorized modification attempt" }
        dataStore.saveMyTruckListings(
            current.map { if (it.id == listingId) it.copy(status = status) else it }
        )
    }

    override suspend fun updateCargoStatus(
        requestId: String,
        ownerId: String,
        status: ListingStatus
    ): Result<Unit> = runCatching {
        val current = dataStore.myCargoRequestsFlow.first()
        val target = current.firstOrNull { it.id == requestId }
            ?: error("Listing not found")
        check(target.ownerId == ownerId) { "Unauthorized modification attempt" }
        dataStore.saveMyCargoRequests(
            current.map { if (it.id == requestId) it.copy(status = status) else it }
        )
    }

    override suspend fun deleteTruckListing(listingId: String, ownerId: String): Result<Unit> = runCatching {
        val current = dataStore.myTruckListingsFlow.first()
        val target = current.firstOrNull { it.id == listingId } ?: return@runCatching
        check(target.ownerId == ownerId) { "Unauthorized deletion attempt" }
        dataStore.saveMyTruckListings(current.filterNot { it.id == listingId })
    }

    override suspend fun deleteCargoRequest(requestId: String, ownerId: String): Result<Unit> = runCatching {
        val current = dataStore.myCargoRequestsFlow.first()
        val target = current.firstOrNull { it.id == requestId } ?: return@runCatching
        check(target.ownerId == ownerId) { "Unauthorized deletion attempt" }
        dataStore.saveMyCargoRequests(current.filterNot { it.id == requestId })
    }

    override suspend fun register(
        fullName: String,
        companyName: String,
        phoneNumber: String,
        email: String,
        password: String,
        homeCity: MoroccanCity?,
        role: UserRole
    ): Result<UserAccount> = runCatching {
        val existing = dataStore.registeredAccountsFlow.first()
        val cleanPhone = phoneNumber.trim()
        val cleanEmail = email.trim().lowercase()

        require(existing.none {
            it.account.phoneNumber == cleanPhone ||
                (cleanEmail.isNotEmpty() && it.account.email.equals(cleanEmail, ignoreCase = true))
        }) { "Account already exists" }

        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword(password, salt)

        val account = UserAccount(
            id = "user_${UUID.randomUUID()}",
            fullName = fullName.trim(),
            companyName = companyName.trim(),
            phoneNumber = cleanPhone,
            email = cleanEmail,
            homeCity = homeCity,
            role = role,
            isLoggedIn = true
        )

        dataStore.saveRegisteredAccounts(existing + StoredAuthRecord(account, salt, hash))
        dataStore.saveActiveUser(account)
        account
    }

    override suspend fun login(identifier: String, password: String): Result<UserAccount> = runCatching {
        val key = identifier.trim()
        val accounts = dataStore.registeredAccountsFlow.first()
        val match = accounts.firstOrNull {
            it.account.phoneNumber == key ||
                (it.account.email.isNotBlank() && it.account.email.equals(key, ignoreCase = true))
        } ?: error("Invalid credentials")

        check(PasswordHasher.verify(password, match.saltBase64, match.passwordHashBase64)) {
            "Invalid credentials"
        }
        val active = match.account.copy(isLoggedIn = true)
        dataStore.saveActiveUser(active)
        active
    }

    override suspend fun updateProfile(account: UserAccount): Result<Unit> = runCatching {
        dataStore.saveActiveUser(account)
        if (account.isLoggedIn) {
            val records = dataStore.registeredAccountsFlow.first()
            val updatedRecords = records.map { rec ->
                if (rec.account.id == account.id) rec.copy(account = account) else rec
            }
            dataStore.saveRegisteredAccounts(updatedRecords)
        }
    }

    override suspend fun updateLanguage(language: AppLanguage): Result<Unit> = runCatching {
        dataStore.setLanguage(language)
    }

    override suspend fun logout(): Result<Unit> = runCatching {
        dataStore.saveActiveUser(UserAccount(id = "guest_local", isLoggedIn = false))
    }

    override suspend fun toggleFavorite(listingId: String) {
        val current = dataStore.favoriteIdsFlow.first()
        val updated = if (listingId in current) current - listingId else current + listingId
        dataStore.setFavoriteIds(updated)
    }

    override suspend fun markAllRead(ids: Set<String>) {
        dataStore.markNotificationsRead(ids)
    }

    override suspend fun reportListing(
        listingId: String,
        category: ListingCategory,
        reporterId: String,
        reason: ReportReason,
        notes: String,
        alsoBlock: Boolean
    ): Result<Unit> = runCatching {
        val report = ListingReport(
            id = "report_${UUID.randomUUID()}",
            listingId = listingId,
            category = category,
            reporterId = reporterId,
            reason = reason,
            notes = notes.trim()
        )
        val currentReports = dataStore.reportsFlow.first()
        dataStore.saveReports(listOf(report) + currentReports)
        if (alsoBlock) {
            blockListing(listingId)
        }
    }

    override suspend fun blockListing(listingId: String) {
        val current = dataStore.blockedIdsFlow.first()
        dataStore.setBlockedIds(current + listingId)
    }

    override suspend fun submitReview(review: TransportReview): Result<Unit> = runCatching {
        val current = dataStore.reviewsFlow.first()
        dataStore.saveReviews(listOf(review) + current)
    }
}
