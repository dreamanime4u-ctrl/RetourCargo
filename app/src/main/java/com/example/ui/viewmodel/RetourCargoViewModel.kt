package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.authStateFlow
import com.example.auth.ensureAnonymousSession
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotificationItem
import com.example.data.model.AppPreferences
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.DateFilterOption
import com.example.data.model.ListingCategory
import com.example.data.model.ListingStatus
import com.example.data.model.MoroccanCity
import com.example.data.model.ReportReason
import com.example.data.model.ScoredCargoMatch
import com.example.data.model.ScoredTruckMatch
import com.example.data.model.SearchFilter
import com.example.data.model.SearchMode
import com.example.data.model.TransportReview
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.model.WeightUnit
import com.example.data.remote.ConnectivityObserver
import com.example.data.remote.friendlyFirestoreErrorMessage
import com.example.data.repository.FirestoreMarketplaceRepository
import com.example.data.sample.MoroccanCitiesData
import com.example.data.sample.SampleListingsData
import com.example.domain.InputSanitizer
import com.example.domain.ListingValidator
import com.example.domain.SmartMatchingEngine
import com.example.ui.localization.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ListingsBundle(
    val trucks: List<TruckListing>,
    val cargoRequests: List<CargoRequest>
)

@OptIn(ExperimentalCoroutinesApi::class)
class RetourCargoViewModel(
    private val repository: FirestoreMarketplaceRepository,
    private val auth: FirebaseAuth = Firebase.auth,
    connectivityObserver: ConnectivityObserver,
    private val ensureSession: suspend () -> Result<FirebaseUser> = { ensureAnonymousSession(auth) }
) : ViewModel() {

    private val sampleTrucks: List<TruckListing> = SampleListingsData.initialTruckListings()
    private val sampleCargo: List<CargoRequest> = SampleListingsData.initialCargoRequests()

    private fun <T> Flow<T>.rethrowOnlyPureCancellation(
        fallback: T,
        onError: ((Throwable) -> Unit)? = null
    ): Flow<T> = catch { throwable ->
        val firestoreError = generateSequence(throwable) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && throwable is CancellationException) throw throwable
        onError?.invoke(firestoreError ?: throwable)
        emit(fallback)
    }

    private val _authTrigger = MutableStateFlow(0)

    val currentFirebaseUser: StateFlow<FirebaseUser?> =
        combine(auth.authStateFlow(), _authTrigger) { user, _ -> user ?: auth.currentUser }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = auth.currentUser
            )

    private val _profileReadyUid = MutableStateFlow<String?>(null)
    val profileReadyUid: StateFlow<String?> = _profileReadyUid.asStateFlow()

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeIsOnline()
        .catch { emit(true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    val showDemoListings: StateFlow<Boolean> = repository.showDemoListings
        .catch { emit(true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    private val activeUserFlow: Flow<UserAccount> = currentFirebaseUser.flatMapLatest { fbUser ->
        if (fbUser == null) {
            flowOf(UserAccount(id = "", isLoggedIn = false, isAnonymous = true))
        } else {
            repository.appPreferences
                .map { it.activeUser }
                .rethrowOnlyPureCancellation(
                    UserAccount(
                        id = fbUser.uid,
                        isLoggedIn = true,
                        isAnonymous = fbUser.isAnonymous,
                        isPhoneVerified = !fbUser.phoneNumber.isNullOrBlank()
                    )
                )
        }
    }

    val appPreferences: StateFlow<AppPreferences> = combine(
        repository.languageFlow.catch { emit(AppLanguage.ARABIC) },
        activeUserFlow
    ) { lang, user ->
        AppPreferences(language = lang, activeUser = user)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppPreferences(
            activeUser = auth.currentUser?.let {
                UserAccount(
                    id = it.uid,
                    isLoggedIn = true,
                    isAnonymous = it.isAnonymous,
                    isPhoneVerified = !it.phoneNumber.isNullOrBlank()
                )
            } ?: UserAccount(id = "", isLoggedIn = false, isAnonymous = true)
        )
    )

    val availableCities: StateFlow<List<MoroccanCity>> = currentFirebaseUser
        .flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(MoroccanCitiesData.allCities)
            } else {
                repository.availableCities.rethrowOnlyPureCancellation(MoroccanCitiesData.allCities)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MoroccanCitiesData.allCities
        )

    val favoriteIds: StateFlow<Set<String>> = currentFirebaseUser
        .flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(emptySet())
            } else {
                repository.favoriteIds.rethrowOnlyPureCancellation(emptySet())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    val blockedIds: StateFlow<Set<String>> = currentFirebaseUser
        .flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(emptySet())
            } else {
                repository.blockedListingIds.rethrowOnlyPureCancellation(emptySet())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    val notifications: StateFlow<List<AppNotificationItem>> = currentFirebaseUser
        .flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(emptyList())
            } else {
                repository.notifications.rethrowOnlyPureCancellation(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val reviews: StateFlow<List<TransportReview>> = currentFirebaseUser
        .flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(emptyList())
            } else {
                repository.reviews.rethrowOnlyPureCancellation(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val hasMoreTrucks: StateFlow<Boolean> = repository.hasMoreTrucks
    val hasMoreCargo: StateFlow<Boolean> = repository.hasMoreCargo

    private val isRefreshing = MutableStateFlow(false)
    private val loadError = MutableStateFlow<String?>(null)

    private val liveTrucksFlow: Flow<List<TruckListing>> = currentFirebaseUser.flatMapLatest { fbUser ->
        if (fbUser == null) {
            flowOf(emptyList())
        } else {
            repository.activeTruckListings
                .rethrowOnlyPureCancellation(emptyList()) { err ->
                    loadError.value = friendlyFirestoreErrorMessage(err, stringsFor(appPreferences.value.language))
                }
        }
    }

    private val liveCargoFlow: Flow<List<CargoRequest>> = currentFirebaseUser.flatMapLatest { fbUser ->
        if (fbUser == null) {
            flowOf(emptyList())
        } else {
            repository.activeCargoRequests
                .rethrowOnlyPureCancellation(emptyList()) { err ->
                    loadError.value = friendlyFirestoreErrorMessage(err, stringsFor(appPreferences.value.language))
                }
        }
    }

    private val combinedTrucksFlow: Flow<List<TruckListing>> =
        combine(liveTrucksFlow, showDemoListings) { live, showDemo ->
            if (showDemo) (live + sampleTrucks).distinctBy { it.id } else live
        }

    private val combinedCargoFlow: Flow<List<CargoRequest>> =
        combine(liveCargoFlow, showDemoListings) { live, showDemo ->
            if (showDemo) (live + sampleCargo).distinctBy { it.id } else live
        }

    val listingsState: StateFlow<UiState<ListingsBundle>> =
        combine(
            combinedTrucksFlow,
            combinedCargoFlow,
            blockedIds,
            isRefreshing,
            loadError
        ) { trucks, cargo, blocked, refreshing, error ->
            val visibleTrucks = trucks.filter { it.id !in blocked }
            val visibleCargo = cargo.filter { it.id !in blocked }
            when {
                refreshing && visibleTrucks.isEmpty() && visibleCargo.isEmpty() -> UiState.Loading
                error != null && visibleTrucks.isEmpty() && visibleCargo.isEmpty() -> UiState.Error(error)
                else -> UiState.Success(ListingsBundle(visibleTrucks, visibleCargo))
            }
        }
            .catch { throwable ->
                val firestoreError = generateSequence(throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && throwable is CancellationException) throw throwable
                emit(
                    UiState.Error(
                        friendlyFirestoreErrorMessage(
                            firestoreError ?: throwable,
                            stringsFor(appPreferences.value.language)
                        )
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = UiState.Loading
            )

    private val _searchFilter = MutableStateFlow(SearchFilter())
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    val filteredTrucks: StateFlow<List<ScoredTruckMatch>> =
        combine(
            combinedTrucksFlow,
            _searchFilter,
            favoriteIds,
            blockedIds
        ) { trucks, filter, favs, blocked ->
            SmartMatchingEngine.filterAndScoreTrucks(trucks, filter, favs, blocked)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredCargo: StateFlow<List<ScoredCargoMatch>> =
        combine(
            combinedCargoFlow,
            _searchFilter,
            favoriteIds,
            blockedIds
        ) { cargo, filter, favs, blocked ->
            SmartMatchingEngine.filterAndScoreCargo(cargo, filter, favs, blocked)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val returnTripOpportunities: StateFlow<List<ScoredTruckMatch>> =
        combine(combinedTrucksFlow, combinedCargoFlow, blockedIds) { trucks, cargo, blocked ->
            SmartMatchingEngine.findReturnTripOpportunities(trucks, cargo, blocked)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Strictly owned by current authenticated UID — never sample listings
    val myTruckListings: StateFlow<List<TruckListing>> =
        currentFirebaseUser.flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(emptyList())
            } else {
                repository.myTruckListings.rethrowOnlyPureCancellation(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val myCargoRequests: StateFlow<List<CargoRequest>> =
        currentFirebaseUser.flatMapLatest { fbUser ->
            if (fbUser == null) {
                flowOf(emptyList())
            } else {
                repository.myCargoRequests.rethrowOnlyPureCancellation(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allTrucksSnapshot: StateFlow<List<TruckListing>> =
        combine(combinedTrucksFlow, blockedIds) { list, blocked ->
            list.filter { it.id !in blocked }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allCargoSnapshot: StateFlow<List<CargoRequest>> =
        combine(combinedCargoFlow, blockedIds) { list, blocked ->
            list.filter { it.id !in blocked }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _preferredPublishTab = MutableStateFlow<Boolean?>(null)
    val preferredPublishTabIsCargo: StateFlow<Boolean?> = _preferredPublishTab.asStateFlow()

    private val _editingTruck = MutableStateFlow<TruckListing?>(null)
    val editingTruck: StateFlow<TruckListing?> = _editingTruck.asStateFlow()

    private val _editingCargo = MutableStateFlow<CargoRequest?>(null)
    val editingCargo: StateFlow<CargoRequest?> = _editingCargo.asStateFlow()

    init {
        viewModelScope.launch {
            currentFirebaseUser
                .map { it?.uid }
                .distinctUntilChanged()
                .collect { uid ->
                    if (uid != null) {
                        val profileResult = repository.ensureUserProfile()
                        if (profileResult.isSuccess) {
                            _profileReadyUid.value = uid
                        }
                        refresh()
                    } else {
                        _profileReadyUid.value = null
                        isRefreshing.value = false
                        loadError.value = null
                    }
                }
        }
    }

    fun notifyAuthUpdated() {
        _authTrigger.value += 1
    }

    private suspend fun ensureReadyForWrite(): Result<String> {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            if (_profileReadyUid.value != currentUser.uid) {
                val profileRes = repository.ensureUserProfile()
                if (profileRes.isSuccess) {
                    _profileReadyUid.value = currentUser.uid
                }
            }
            return Result.success(currentUser.uid)
        }
        val sessionRes = ensureSession()
        val user = sessionRes.getOrElse { return Result.failure(it) }
        _authTrigger.value += 1
        val profileRes = repository.ensureUserProfile()
        if (profileRes.isSuccess) {
            _profileReadyUid.value = user.uid
        }
        return Result.success(user.uid)
    }

    fun refresh() {
        viewModelScope.launch {
            if (auth.currentUser == null) return@launch
            isRefreshing.value = true
            loadError.value = null
            runCatching {
                repository.refreshListings()
            }.onFailure { err ->
                loadError.value = friendlyFirestoreErrorMessage(err, stringsFor(appPreferences.value.language))
            }
            isRefreshing.value = false
        }
    }

    fun loadMoreTrucks() = repository.loadMoreTrucks()

    fun loadMoreCargo() = repository.loadMoreCargo()

    fun setShowDemoListings(enabled: Boolean) {
        viewModelScope.launch { repository.setShowDemoListings(enabled) }
    }

    fun addCustomCity(city: MoroccanCity) {
        if (city.isCustom) {
            viewModelScope.launch {
                ensureReadyForWrite().onSuccess {
                    repository.addCustomCity(city)
                }
            }
        }
    }

    fun setPublishIntent(isCargoRequest: Boolean) {
        _editingTruck.value = null
        _editingCargo.value = null
        _preferredPublishTab.value = isCargoRequest
    }

    fun startEditingTruck(truck: TruckListing) {
        _editingCargo.value = null
        _editingTruck.value = truck
        _preferredPublishTab.value = false
    }

    fun startEditingCargo(cargo: CargoRequest) {
        _editingTruck.value = null
        _editingCargo.value = cargo
        _preferredPublishTab.value = true
    }

    fun clearEditingState() {
        _editingTruck.value = null
        _editingCargo.value = null
        _preferredPublishTab.value = null
    }

    // Search filters
    fun setSearchMode(mode: SearchMode) {
        _searchFilter.update { it.copy(mode = mode) }
    }

    fun setSearchDeparture(city: MoroccanCity?) {
        _searchFilter.update { current ->
            val resetDest = if (MoroccanCitiesData.isSameCity(city, current.destinationCity)) {
                null
            } else {
                current.destinationCity
            }
            current.copy(departureCity = city, destinationCity = resetDest)
        }
    }

    fun setSearchDestination(city: MoroccanCity?) {
        _searchFilter.update { current ->
            if (MoroccanCitiesData.isSameCity(city, current.departureCity)) {
                current
            } else {
                current.copy(destinationCity = city)
            }
        }
    }

    fun swapSearchCities() {
        _searchFilter.update { it.copy(departureCity = it.destinationCity, destinationCity = it.departureCity) }
    }

    fun applyQuickSearch(departure: MoroccanCity?, destination: MoroccanCity?, mode: SearchMode = SearchMode.TRUCKS) {
        _searchFilter.update {
            it.copy(mode = mode, departureCity = departure, destinationCity = destination, favoritesOnly = false)
        }
    }

    fun openFavoritesSearch() {
        _searchFilter.update { SearchFilter(mode = SearchMode.TRUCKS, favoritesOnly = true) }
    }

    fun setDateFilter(option: DateFilterOption, specificDateIso: String? = null) {
        _searchFilter.update {
            it.copy(dateFilter = option, specificDateIso = if (option == DateFilterOption.SPECIFIC) specificDateIso else null)
        }
    }

    fun setTruckTypeFilter(type: TruckType?) {
        _searchFilter.update { it.copy(truckType = type) }
    }

    fun setCargoTypeFilter(type: CargoType?) {
        _searchFilter.update { it.copy(cargoType = type) }
    }

    fun setMinCapacityFilter(tons: Double?) {
        _searchFilter.update { it.copy(minCapacityTons = tons) }
    }

    fun setMaxWeightFilter(tons: Double?) {
        _searchFilter.update { it.copy(maxWeightTons = tons) }
    }

    fun setPriceRangeFilter(minPrice: Int?, maxPrice: Int?) {
        _searchFilter.update { it.copy(minPriceMad = minPrice, maxPriceMad = maxPrice) }
    }

    fun toggleIncludeReverseReturn() {
        _searchFilter.update { it.copy(includeReverseReturn = !it.includeReverseReturn) }
    }

    fun toggleFavoritesOnlyFilter() {
        _searchFilter.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun clearSearchFilters() {
        _searchFilter.update { SearchFilter(mode = it.mode) }
    }

    // Publishing & Editing
    suspend fun publishOrUpdateTruck(
        existingId: String?,
        departureCity: MoroccanCity,
        destinationCity: MoroccanCity,
        travelDateIso: String,
        truckType: TruckType,
        availableCapacityTons: Double,
        acceptedCargoTypes: Set<CargoType>,
        availableSpaceDescription: String,
        askingPriceMad: Int?,
        isPriceNegotiable: Boolean,
        additionalInfo: String,
        driverName: String,
        companyName: String?,
        phoneNumber: String
    ): Result<Unit> {
        val uid = ensureReadyForWrite().getOrElse { return Result.failure(it) }
        val existing = _editingTruck.value
        val isEdit = existingId != null && existing != null
        val cleanInfo = InputSanitizer.sanitizeMultiline(additionalInfo, ListingValidator.MAX_DESCRIPTION_LEN)
        val listing = TruckListing(
            id = existingId ?: "truck_${UUID.randomUUID()}",
            ownerId = existing?.ownerId ?: uid,
            departureCity = departureCity,
            destinationCity = destinationCity,
            travelDateIso = travelDateIso,
            truckType = truckType,
            availableCapacityTons = availableCapacityTons,
            acceptedCargoTypes = acceptedCargoTypes,
            availableSpaceDescription = InputSanitizer.sanitizeSingleLine(availableSpaceDescription, ListingValidator.MAX_SPACE_LEN),
            askingPriceMad = askingPriceMad,
            isPriceNegotiable = isPriceNegotiable,
            additionalInfoAr = cleanInfo,
            additionalInfoFr = cleanInfo,
            driverName = InputSanitizer.sanitizeSingleLine(driverName, ListingValidator.MAX_NAME_LEN),
            companyName = companyName?.let { InputSanitizer.sanitizeSingleLine(it, ListingValidator.MAX_COMPANY_LEN) }
                ?.takeIf { it.isNotEmpty() },
            phoneNumber = InputSanitizer.sanitizePhone(phoneNumber),
            isSample = false,
            status = existing?.status ?: ListingStatus.ACTIVE,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        return repository.publishOrUpdateTruckListing(listing, isEdit = isEdit).also {
            if (it.isSuccess) clearEditingState()
        }
    }

    suspend fun publishOrUpdateCargo(
        existingId: String?,
        pickupCity: MoroccanCity,
        destinationCity: MoroccanCity,
        cargoType: CargoType,
        cargoDescription: String,
        weightValue: Double,
        weightUnit: WeightUnit,
        dimensionsOrVolume: String,
        preferredPickupDateIso: String,
        preferredDeliveryDateIso: String,
        budgetMad: Int?,
        isPriceNegotiable: Boolean,
        ownerName: String,
        companyName: String?,
        phoneNumber: String
    ): Result<Unit> {
        val uid = ensureReadyForWrite().getOrElse { return Result.failure(it) }
        val existing = _editingCargo.value
        val isEdit = existingId != null && existing != null
        val cleanDesc = InputSanitizer.sanitizeMultiline(cargoDescription, ListingValidator.MAX_DESCRIPTION_LEN)
        val request = CargoRequest(
            id = existingId ?: "cargo_${UUID.randomUUID()}",
            ownerId = existing?.ownerId ?: uid,
            pickupCity = pickupCity,
            destinationCity = destinationCity,
            cargoType = cargoType,
            cargoDescriptionAr = cleanDesc,
            cargoDescriptionFr = cleanDesc,
            weightValue = weightValue,
            weightUnit = weightUnit,
            dimensionsOrVolume = InputSanitizer.sanitizeSingleLine(dimensionsOrVolume, ListingValidator.MAX_SPACE_LEN),
            preferredPickupDateIso = preferredPickupDateIso,
            preferredDeliveryDateIso = preferredDeliveryDateIso,
            budgetMad = budgetMad,
            isPriceNegotiable = isPriceNegotiable,
            ownerName = InputSanitizer.sanitizeSingleLine(ownerName, ListingValidator.MAX_NAME_LEN),
            companyName = companyName?.let { InputSanitizer.sanitizeSingleLine(it, ListingValidator.MAX_COMPANY_LEN) }
                ?.takeIf { it.isNotEmpty() },
            phoneNumber = InputSanitizer.sanitizePhone(phoneNumber),
            isSample = false,
            status = existing?.status ?: ListingStatus.ACTIVE,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        return repository.publishOrUpdateCargoRequest(request, isEdit = isEdit).also {
            if (it.isSuccess) clearEditingState()
        }
    }

    fun updateTruckStatus(listing: TruckListing, newStatus: ListingStatus) {
        viewModelScope.launch {
            repository.updateTruckStatus(listing.id, listing.ownerId, newStatus)
        }
    }

    fun updateCargoStatus(request: CargoRequest, newStatus: ListingStatus) {
        viewModelScope.launch {
            repository.updateCargoStatus(request.id, request.ownerId, newStatus)
        }
    }

    fun deleteTruckListing(listing: TruckListing) {
        viewModelScope.launch {
            repository.deleteTruckListing(listing.id, listing.ownerId)
        }
    }

    fun deleteCargoRequest(request: CargoRequest) {
        viewModelScope.launch {
            repository.deleteCargoRequest(request.id, request.ownerId)
        }
    }

    // Account & Preferences
    suspend fun saveProfile(account: UserAccount): Result<Unit> {
        val uid = ensureReadyForWrite().getOrElse { return Result.failure(it) }
        return repository.updateProfile(account.copy(id = uid))
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.updateLanguage(language) }
    }

    suspend fun deleteAccountData(): Result<Unit> = repository.deleteAccountData()

    // Favorites, Notifications, Trust & Moderation
    fun toggleFavorite(listingId: String, category: ListingCategory) {
        viewModelScope.launch {
            ensureReadyForWrite().onSuccess {
                repository.toggleFavorite(listingId, category)
            }
        }
    }

    fun markAllNotificationsRead() {
        val ids = notifications.value.map { it.id }.toSet()
        viewModelScope.launch { repository.markAllRead(ids) }
    }

    suspend fun reportListing(
        listingId: String,
        category: ListingCategory,
        reason: ReportReason,
        notes: String,
        alsoBlock: Boolean
    ): Result<Unit> {
        ensureReadyForWrite().getOrElse { return Result.failure(it) }
        return repository.reportListing(
            listingId = listingId,
            category = category,
            reason = reason,
            notes = notes,
            alsoBlock = alsoBlock
        )
    }

    fun blockListing(listingId: String) {
        viewModelScope.launch {
            ensureReadyForWrite().onSuccess {
                repository.blockListing(listingId)
            }
        }
    }

    suspend fun submitReview(
        targetUserId: String,
        targetRole: UserRole,
        listingId: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val uid = ensureReadyForWrite().getOrElse { return Result.failure(it) }
        val author = appPreferences.value.activeUser
        val review = TransportReview(
            id = "rev_${UUID.randomUUID()}",
            targetUserId = targetUserId,
            targetRole = targetRole,
            authorId = uid,
            authorName = author.fullName.ifBlank { "RetourCargo User" },
            listingId = listingId,
            rating = rating.coerceIn(1, 5),
            comment = InputSanitizer.sanitizeMultiline(comment, 800)
        )
        return repository.submitReview(review)
    }

    fun matchingCargoForTruck(truck: TruckListing): List<ScoredCargoMatch> =
        SmartMatchingEngine.findMatchingCargoForTruck(truck, allCargoSnapshot.value, blockedIds.value)

    fun matchingTrucksForCargo(cargo: CargoRequest): List<ScoredTruckMatch> =
        SmartMatchingEngine.findMatchingTrucksForCargo(cargo, allTrucksSnapshot.value, blockedIds.value)
}
