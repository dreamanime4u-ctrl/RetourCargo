package com.example.data.repository

import android.content.Context
import com.example.R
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
import com.example.data.remote.FirestoreMappers
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.sample.MoroccanCitiesData
import com.example.domain.InputSanitizer
import com.example.domain.SmartMatchingEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID


private fun todayInMorocco(): LocalDate = LocalDate.now(ZoneId.of("Africa/Casablanca"))

private fun TruckListing.hasExpiredTravelDate(today: LocalDate = todayInMorocco()): Boolean =
    runCatching { LocalDate.parse(travelDateIso).isBefore(today) }.getOrDefault(false)

private fun CargoRequest.hasExpiredDeliveryDate(today: LocalDate = todayInMorocco()): Boolean {
    val expiryDate = preferredDeliveryDateIso.ifBlank { preferredPickupDateIso }
    return runCatching { LocalDate.parse(expiryDate).isBefore(today) }.getOrDefault(false)
}

interface FreightRepository {
    val activeTruckListings: Flow<List<TruckListing>>
    val activeCargoRequests: Flow<List<CargoRequest>>
    val myTruckListings: Flow<List<TruckListing>>
    val myCargoRequests: Flow<List<CargoRequest>>
    val availableCities: Flow<List<MoroccanCity>>
    val hasMoreTrucks: StateFlow<Boolean>
    val hasMoreCargo: StateFlow<Boolean>

    fun loadMoreTrucks()
    fun loadMoreCargo()
    suspend fun refreshListings(): Result<Unit>
    suspend fun addCustomCity(city: MoroccanCity): Result<Unit>
    suspend fun publishOrUpdateTruckListing(listing: TruckListing, isEdit: Boolean = false): Result<Unit>
    suspend fun publishOrUpdateCargoRequest(request: CargoRequest, isEdit: Boolean = false): Result<Unit>
    suspend fun updateTruckStatus(listingId: String, ownerId: String, status: ListingStatus): Result<Unit>
    suspend fun updateCargoStatus(requestId: String, ownerId: String, status: ListingStatus): Result<Unit>
    suspend fun deleteTruckListing(listingId: String, ownerId: String): Result<Unit>
    suspend fun deleteCargoRequest(requestId: String, ownerId: String): Result<Unit>
}

interface AuthRepository {
    val languageFlow: Flow<AppLanguage>
    val appPreferences: Flow<AppPreferences>
    val showDemoListings: Flow<Boolean>

    suspend fun ensureUserProfile(): Result<UserAccount>
    suspend fun updateProfile(account: UserAccount): Result<Unit>
    suspend fun updateLanguage(language: AppLanguage): Result<Unit>
    suspend fun setShowDemoListings(enabled: Boolean)
    suspend fun deleteAccountData(): Result<Unit>
}

interface FavoritesRepository {
    val favoriteIds: Flow<Set<String>>
    suspend fun toggleFavorite(listingId: String, category: ListingCategory): Result<Unit>
}

interface NotificationRepository {
    val notifications: Flow<List<AppNotificationItem>>
    suspend fun markAllRead(ids: Set<String>): Result<Unit>
}

interface TrustAndModerationRepository {
    val blockedListingIds: Flow<Set<String>>
    val reports: Flow<List<ListingReport>>
    val reviews: Flow<List<TransportReview>>

    suspend fun reportListing(
        listingId: String,
        category: ListingCategory,
        reason: ReportReason,
        notes: String,
        alsoBlock: Boolean
    ): Result<Unit>

    suspend fun blockListing(listingId: String): Result<Unit>
    suspend fun submitReview(review: TransportReview): Result<Unit>
}

interface MarketplaceRepository :
    FreightRepository,
    AuthRepository,
    FavoritesRepository,
    NotificationRepository,
    TrustAndModerationRepository

@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreMarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val dataStore: UserPreferencesDataStore
) : MarketplaceRepository {

    constructor(context: Context, dataStore: UserPreferencesDataStore) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        dataStore = dataStore
    )

    companion object {
        private const val PAGE_SIZE = 20L
    }

    private val _truckPageLimit = MutableStateFlow(PAGE_SIZE)
    private val _cargoPageLimit = MutableStateFlow(PAGE_SIZE)

    private val _hasMoreTrucks = MutableStateFlow(false)
    override val hasMoreTrucks: StateFlow<Boolean> = _hasMoreTrucks.asStateFlow()

    private val _hasMoreCargo = MutableStateFlow(false)
    override val hasMoreCargo: StateFlow<Boolean> = _hasMoreCargo.asStateFlow()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Authenticated Firebase session required before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    override val languageFlow: Flow<AppLanguage> = dataStore.languageFlow
    override val showDemoListings: Flow<Boolean> = dataStore.showDemoListingsFlow

    override val appPreferences: Flow<AppPreferences> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        val userDocFlow = db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                val fbUser = auth.currentUser
                val isAnon = fbUser?.isAnonymous == true
                val phoneVerified = !fbUser?.phoneNumber.isNullOrBlank()
                FirestoreMappers.docToUserAccount(
                    doc = snapshot,
                    isAnonymous = isAnon,
                    isPhoneVerified = phoneVerified
                ) ?: fallbackAccountFromFirebaseAuth()
            }
            .logFirestoreErrors(OperationType.GET, path, uid)

        emitAll(
            combine(dataStore.languageFlow, userDocFlow) { lang, user ->
                AppPreferences(language = lang, activeUser = user)
            }
        )
    }

    private fun fallbackAccountFromFirebaseAuth(): UserAccount {
        val fbUser = auth.currentUser
        return UserAccount(
            id = fbUser?.uid ?: "",
            fullName = fbUser?.displayName ?: "",
            companyName = "",
            phoneNumber = fbUser?.phoneNumber ?: "",
            email = fbUser?.email ?: "",
            homeCity = null,
            role = UserRole.BOTH,
            status = AccountStatus.ACTIVE,
            isLoggedIn = fbUser != null,
            isAnonymous = fbUser?.isAnonymous == true,
            isPhoneVerified = !fbUser?.phoneNumber.isNullOrBlank()
        )
    }

    override val availableCities: Flow<List<MoroccanCity>> = flow {
        val uid = requireUserId()
        val customCitiesFlow = db.collection("cities")
            .whereEqualTo("custom", true)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { FirestoreMappers.docToCustomCity(it) } }
            .logFirestoreErrors(OperationType.LIST, "cities", uid)
        emitAll(
            customCitiesFlow.map { custom ->
                (MoroccanCitiesData.allCities + custom).distinctBy { it.id }
            }
        )
    }

    override val activeTruckListings: Flow<List<TruckListing>> = flow {
        val uid = requireUserId()
        emitAll(
            _truckPageLimit.flatMapLatest { limitCount ->
                db.collection("truck_listings")
                    .whereEqualTo("status", ListingStatus.ACTIVE.key)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(limitCount)
                    .snapshots()
                    .map { snap ->
                        val today = todayInMorocco()
                        val list = snap.documents.mapNotNull { FirestoreMappers.docToTruckListing(it) }
                            .filterNot { it.hasExpiredTravelDate(today) }
                        _hasMoreTrucks.value = snap.size().toLong() >= limitCount
                        list
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                            handleFirestoreError(firestoreError, OperationType.LIST, "truck_listings")
                            val fallbackLimit = maxOf(limitCount, 100L)
                            emitAll(
                                db.collection("truck_listings")
                                    .whereEqualTo("status", ListingStatus.ACTIVE.key)
                                    .limit(fallbackLimit)
                                    .snapshots()
                                    .map { snap ->
                                        val list = snap.documents
                                            .mapNotNull { FirestoreMappers.docToTruckListing(it) }
                                            .filterNot { it.hasExpiredTravelDate() }
                                            .sortedByDescending { it.createdAtMillis }
                                        _hasMoreTrucks.value = snap.size().toLong() >= fallbackLimit
                                        list
                                    }
                            )
                        } else {
                            throw error
                        }
                    }
                    .logFirestoreErrors(OperationType.LIST, "truck_listings", uid)
            }
        )
    }

    override val activeCargoRequests: Flow<List<CargoRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            _cargoPageLimit.flatMapLatest { limitCount ->
                db.collection("cargo_requests")
                    .whereEqualTo("status", ListingStatus.ACTIVE.key)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(limitCount)
                    .snapshots()
                    .map { snap ->
                        val today = todayInMorocco()
                        val list = snap.documents.mapNotNull { FirestoreMappers.docToCargoRequest(it) }
                            .filterNot { it.hasExpiredDeliveryDate(today) }
                        _hasMoreCargo.value = snap.size().toLong() >= limitCount
                        list
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                            handleFirestoreError(firestoreError, OperationType.LIST, "cargo_requests")
                            val fallbackLimit = maxOf(limitCount, 100L)
                            emitAll(
                                db.collection("cargo_requests")
                                    .whereEqualTo("status", ListingStatus.ACTIVE.key)
                                    .limit(fallbackLimit)
                                    .snapshots()
                                    .map { snap ->
                                        val list = snap.documents
                                            .mapNotNull { FirestoreMappers.docToCargoRequest(it) }
                                            .filterNot { it.hasExpiredDeliveryDate() }
                                            .sortedByDescending { it.createdAtMillis }
                                        _hasMoreCargo.value = snap.size().toLong() >= fallbackLimit
                                        list
                                    }
                            )
                        } else {
                            throw error
                        }
                    }
                    .logFirestoreErrors(OperationType.LIST, "cargo_requests", uid)
            }
        )
    }

    override val myTruckListings: Flow<List<TruckListing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("truck_listings")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { FirestoreMappers.docToTruckListing(it) }
                        .sortedByDescending { it.createdAtMillis }
                }
                .logFirestoreErrors(OperationType.LIST, "truck_listings", uid)
        )
    }

    override val myCargoRequests: Flow<List<CargoRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("cargo_requests")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { FirestoreMappers.docToCargoRequest(it) }
                        .sortedByDescending { it.createdAtMillis }
                }
                .logFirestoreErrors(OperationType.LIST, "cargo_requests", uid)
        )
    }

    override val favoriteIds: Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    override val blockedListingIds: Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/blocked_users"
        emitAll(
            db.collection("users").document(uid).collection("blocked_users")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    override val notifications: Flow<List<AppNotificationItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { FirestoreMappers.docToNotification(it) } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    override val reviews: Flow<List<TransportReview>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reviews")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { FirestoreMappers.docToReview(it) }
                        .sortedByDescending { it.createdAtMillis }
                }
                .logFirestoreErrors(OperationType.LIST, "reviews", uid)
        )
    }

    override val reports: Flow<List<ListingReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", uid)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { FirestoreMappers.docToReport(it) } }
                .logFirestoreErrors(OperationType.LIST, "reports", uid)
        )
    }

    override fun loadMoreTrucks() {
        _truckPageLimit.value = (_truckPageLimit.value + PAGE_SIZE).coerceAtMost(200L)
    }

    override fun loadMoreCargo() {
        _cargoPageLimit.value = (_cargoPageLimit.value + PAGE_SIZE).coerceAtMost(200L)
    }

    private suspend fun fetchActiveCollectionFromServer(
        collectionName: String,
        limitCount: Long
    ) {
        try {
            db.collection(collectionName)
                .whereEqualTo("status", ListingStatus.ACTIVE.key)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .get(Source.SERVER)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                handleFirestoreError(firestoreError, OperationType.LIST, collectionName)
                db.collection(collectionName)
                    .whereEqualTo("status", ListingStatus.ACTIVE.key)
                    .limit(maxOf(limitCount, 100L))
                    .get(Source.SERVER)
                    .await()
            } else {
                throw e
            }
        }
    }

    override suspend fun refreshListings(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Authenticated Firebase session required before accessing Firestore."))
        return try {
            coroutineScope {
                val trucksJob = async {
                    fetchActiveCollectionFromServer("truck_listings", _truckPageLimit.value)
                }
                val cargoJob = async {
                    fetchActiveCollectionFromServer("cargo_requests", _cargoPageLimit.value)
                }
                trucksJob.await()
                cargoJob.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "truck_listings,cargo_requests/$uid")
            Result.failure(e)
        }
    }

    override suspend fun ensureUserProfile(): Result<UserAccount> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val fbUser = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val uid = fbUser.uid
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = FirestoreMappers.docToUserAccount(
                    doc = snap,
                    isAnonymous = fbUser.isAnonymous,
                    isPhoneVerified = !fbUser.phoneNumber.isNullOrBlank()
                ) ?: fallbackAccountFromFirebaseAuth()
                Result.success(existing)
            } else {
                val initial = UserAccount(
                    id = uid,
                    fullName = InputSanitizer.sanitizeSingleLine(fbUser.displayName, 100),
                    companyName = "",
                    phoneNumber = InputSanitizer.sanitizePhone(fbUser.phoneNumber, 25),
                    email = InputSanitizer.sanitizeEmail(fbUser.email, 160),
                    homeCity = null,
                    role = UserRole.BOTH,
                    status = AccountStatus.ACTIVE,
                    isLoggedIn = true,
                    isAnonymous = fbUser.isAnonymous,
                    isPhoneVerified = !fbUser.phoneNumber.isNullOrBlank()
                )
                ref.set(FirestoreMappers.userProfileToCreateMap(initial)).await()
                Result.success(initial)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(account: UserAccount): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(FirestoreMappers.userProfileToCreateMap(account.copy(id = uid))).await()
            } else {
                ref.update(FirestoreMappers.userProfileToUpdateMap(account.copy(id = uid))).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateLanguage(language: AppLanguage): Result<Unit> = runCatching {
        dataStore.setLanguage(language)
    }

    override suspend fun setShowDemoListings(enabled: Boolean) {
        dataStore.setShowDemoListings(enabled)
    }

    override suspend fun addCustomCity(city: MoroccanCity): Result<Unit> {
        var docPath = "cities/${city.id}"
        return try {
            val uid = requireUserId()
            val safeId = InputSanitizer.sanitizeSingleLine(city.id, 80)
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            require(InputSanitizer.isValidDocumentId(safeId)) { "Invalid city ID" }
            val ref = db.collection("cities").document(safeId)
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(FirestoreMappers.customCityToCreateMap(city.copy(id = safeId), uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun publishOrUpdateTruckListing(listing: TruckListing, isEdit: Boolean): Result<Unit> {
        var docPath = "truck_listings/${listing.id}"
        return try {
            val uid = requireUserId()
            val docId = listing.id.takeIf { InputSanitizer.isValidDocumentId(it) }
                ?: "truck_${UUID.randomUUID()}"
            val ref = db.collection("truck_listings").document(docId)
            docPath = ref.path
            if (isEdit) {
                val snap = ref.get().await()
                check(snap.exists()) { "Listing not found for update." }
                check(snap.getString("ownerId") == uid) { "Only the owner can edit this listing." }
                ref.update(FirestoreMappers.truckToUpdateMap(listing)).await()
            } else {
                val createdListing = listing.copy(id = docId, ownerId = uid, isSample = false, deviceId = dataStore.getOrCreateDeviceId(), verified = false, reportCount = 0)
                val payload = FirestoreMappers.truckToCreateMap(createdListing, uid).toMutableMap().apply {
                    remove("createdAt")
                    remove("updatedAt")
                }
                FirebaseFunctions.getInstance()
                    .getHttpsCallable("publishListingWithAntiAbuse")
                    .call(mapOf("category" to "truck", "listingId" to docId, "listingData" to payload))
                    .await()
                notifyOwnerAboutImmediateCargoMatches(uid, createdListing)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun publishOrUpdateCargoRequest(request: CargoRequest, isEdit: Boolean): Result<Unit> {
        var docPath = "cargo_requests/${request.id}"
        return try {
            val uid = requireUserId()
            val docId = request.id.takeIf { InputSanitizer.isValidDocumentId(it) }
                ?: "cargo_${UUID.randomUUID()}"
            val ref = db.collection("cargo_requests").document(docId)
            docPath = ref.path
            if (isEdit) {
                val snap = ref.get().await()
                check(snap.exists()) { "Cargo request not found for update." }
                check(snap.getString("ownerId") == uid) { "Only the owner can edit this request." }
                ref.update(FirestoreMappers.cargoToUpdateMap(request)).await()
            } else {
                val createdCargo = request.copy(id = docId, ownerId = uid, isSample = false, deviceId = dataStore.getOrCreateDeviceId(), verified = false, reportCount = 0)
                val payload = FirestoreMappers.cargoToCreateMap(createdCargo, uid).toMutableMap().apply {
                    remove("createdAt")
                    remove("updatedAt")
                }
                FirebaseFunctions.getInstance()
                    .getHttpsCallable("publishListingWithAntiAbuse")
                    .call(mapOf("category" to "cargo", "listingId" to docId, "listingData" to payload))
                    .await()
                notifyOwnerAboutImmediateTruckMatches(uid, createdCargo)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun notifyOwnerAboutImmediateCargoMatches(uid: String, truck: TruckListing) {
        runCatching {
            val activeCargo = db.collection("cargo_requests")
                .whereEqualTo("status", ListingStatus.ACTIVE.key)
                .limit(30)
                .get()
                .await()
                .documents
                .mapNotNull { FirestoreMappers.docToCargoRequest(it) }
            val matches = SmartMatchingEngine.findMatchingCargoForTruck(truck, activeCargo)
            if (matches.isNotEmpty()) {
                val item = AppNotificationItem(
                    id = "notif_truck_${truck.id}",
                    type = NotificationType.NEW_MATCHING_CARGO,
                    titleAr = "تطابق جديد لرحلة شاحنتك",
                    titleFr = "Correspondances trouvées pour votre camion",
                    bodyAr = "تم العثور على ${matches.size} طلب(ات) بضاعة مناسبة لمسار ${truck.departureCity.nameAr} ← ${truck.destinationCity.nameAr}.",
                    bodyFr = "${matches.size} demande(s) de fret compatible(s) pour ${truck.departureCity.nameFr} → ${truck.destinationCity.nameFr}.",
                    relatedListingId = truck.id,
                    relatedCategory = ListingCategory.TRUCK,
                    isRead = false
                )
                db.collection("users").document(uid)
                    .collection("notifications").document(item.id)
                    .set(FirestoreMappers.notificationToCreateMap(item))
                    .await()
            }
        }
    }

    private suspend fun notifyOwnerAboutImmediateTruckMatches(uid: String, cargo: CargoRequest) {
        runCatching {
            val activeTrucks = db.collection("truck_listings")
                .whereEqualTo("status", ListingStatus.ACTIVE.key)
                .limit(30)
                .get()
                .await()
                .documents
                .mapNotNull { FirestoreMappers.docToTruckListing(it) }
            val matches = SmartMatchingEngine.findMatchingTrucksForCargo(cargo, activeTrucks)
            if (matches.isNotEmpty()) {
                val item = AppNotificationItem(
                    id = "notif_cargo_${cargo.id}",
                    type = NotificationType.NEW_MATCHING_TRUCK,
                    titleAr = "شاحنات متاحة لطلبك",
                    titleFr = "Camions compatibles trouvés",
                    bodyAr = "تتوفر ${matches.size} شاحنة(ات) لمسار ${cargo.pickupCity.nameAr} ← ${cargo.destinationCity.nameAr}.",
                    bodyFr = "${matches.size} camion(s) disponible(s) pour ${cargo.pickupCity.nameFr} → ${cargo.destinationCity.nameFr}.",
                    relatedListingId = cargo.id,
                    relatedCategory = ListingCategory.CARGO,
                    isRead = false
                )
                db.collection("users").document(uid)
                    .collection("notifications").document(item.id)
                    .set(FirestoreMappers.notificationToCreateMap(item))
                    .await()
            }
        }
    }

    override suspend fun updateTruckStatus(
        listingId: String,
        ownerId: String,
        status: ListingStatus
    ): Result<Unit> {
        val docPath = "truck_listings/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "Unauthorized modification attempt" }
            val ref = db.collection("truck_listings").document(listingId)
            ref.update(
                mapOf(
                    "status" to status.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateCargoStatus(
        requestId: String,
        ownerId: String,
        status: ListingStatus
    ): Result<Unit> {
        val docPath = "cargo_requests/$requestId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "Unauthorized modification attempt" }
            val ref = db.collection("cargo_requests").document(requestId)
            ref.update(
                mapOf(
                    "status" to status.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTruckListing(listingId: String, ownerId: String): Result<Unit> {
        val docPath = "truck_listings/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "Unauthorized deletion attempt" }
            db.collection("truck_listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteCargoRequest(requestId: String, ownerId: String): Result<Unit> {
        val docPath = "cargo_requests/$requestId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "Unauthorized deletion attempt" }
            db.collection("cargo_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleFavorite(listingId: String, category: ListingCategory): Result<Unit> {
        var docPath = "users/unauthenticated/favorites/$listingId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(listingId)) { "Invalid listing ID" }
            val ref = db.collection("users").document(uid).collection("favorites").document(listingId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "listingId" to listingId,
                        "category" to category.key,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun markAllRead(ids: Set<String>): Result<Unit> {
        var docPath = "users/unauthenticated/notifications"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("notifications")
            docPath = col.path
            ids.filter { InputSanitizer.isValidDocumentId(it) }.forEach { notifId ->
                col.document(notifId).update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun reportListing(
        listingId: String,
        category: ListingCategory,
        reason: ReportReason,
        notes: String,
        alsoBlock: Boolean
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            require(!listingId.startsWith("sample_")) { "Sample preview listings cannot be reported." }
            val reportId = "rep_${UUID.randomUUID()}"
            val ref = db.collection("reports").document(reportId)
            docPath = ref.path
            val report = ListingReport(
                id = reportId,
                listingId = listingId,
                category = category,
                reporterId = uid,
                reason = reason,
                notes = InputSanitizer.sanitizeMultiline(notes, 600),
                deviceId = dataStore.getOrCreateDeviceId()
            )
            ref.set(FirestoreMappers.reportToCreateMap(report, uid)).await()
            if (alsoBlock) {
                blockListing(listingId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun blockListing(listingId: String): Result<Unit> {
        var docPath = "users/unauthenticated/blocked_users/$listingId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(listingId)) { "Invalid target ID" }
            val ref = db.collection("users").document(uid)
                .collection("blocked_users").document(listingId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "targetId" to listingId,
                    "targetType" to "listing",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun submitReview(review: TransportReview): Result<Unit> {
        var docPath = "reviews"
        return try {
            val uid = requireUserId()
            require(!review.listingId.startsWith("sample_")) { "Sample preview listings cannot be reviewed." }
            require(review.targetUserId != uid) { "Cannot review your own listing." }
            val revId = "rev_${UUID.randomUUID()}"
            val ref = db.collection("reviews").document(revId)
            docPath = ref.path
            val profile = runCatching {
                db.collection("users").document(uid).get().await()
                    .let { FirestoreMappers.docToUserAccount(it) }
            }.getOrNull()
            val authorName = profile?.fullName?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.displayName
                ?: "RetourCargo User"
            ref.set(FirestoreMappers.reviewToCreateMap(review, uid, authorName)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAccountData(): Result<Unit> {
        return try {
            requireUserId()
            FirebaseFunctions.getInstance()
                .getHttpsCallable("deleteUserAccountCascade")
                .call()
                .await()
            dataStore.clearAll()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
