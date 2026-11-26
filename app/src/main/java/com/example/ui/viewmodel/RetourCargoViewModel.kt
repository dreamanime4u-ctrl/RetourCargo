package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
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
import com.example.data.repository.LocalPrototypeMarketplaceRepository
import com.example.data.sample.MoroccanCitiesData
import com.example.domain.SmartMatchingEngine
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListingsBundle(
    val trucks: List<TruckListing>,
    val cargoRequests: List<CargoRequest>
)

class RetourCargoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LocalPrototypeMarketplaceRepository(
        UserPreferencesDataStore(application.applicationContext)
    )

    val appPreferences: StateFlow<AppPreferences> = repository.appPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    val availableCities: StateFlow<List<MoroccanCity>> = repository.availableCities
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MoroccanCitiesData.allCities
        )

    val favoriteIds: StateFlow<Set<String>> = repository.favoriteIds
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    val blockedIds: StateFlow<Set<String>> = repository.blockedListingIds
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    val notifications: StateFlow<List<AppNotificationItem>> = repository.notifications
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val reviews: StateFlow<List<TransportReview>> = repository.reviews
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val isRefreshing = MutableStateFlow(false)
    private val loadError = MutableStateFlow<String?>(null)

    val listingsState: StateFlow<UiState<ListingsBundle>> =
        combine(
            repository.truckListings,
            repository.cargoRequests,
            blockedIds,
            isRefreshing,
            loadError
        ) { trucks, cargo, blocked, refreshing, error ->
            val visibleTrucks = trucks.filter { it.id !in blocked }
            val visibleCargo = cargo.filter { it.id !in blocked }
            when {
                refreshing && visibleTrucks.isEmpty() && visibleCargo.isEmpty() -> UiState.Loading
                error != null -> UiState.Error(error)
                else -> UiState.Success(ListingsBundle(visibleTrucks, visibleCargo))
            }
        }
            .catch { throwable ->
                emit(UiState.Error(throwable.message ?: "Error"))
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
            repository.truckListings,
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
            repository.cargoRequests,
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
        combine(repository.truckListings, repository.cargoRequests, blockedIds) { trucks, cargo, blocked ->
            SmartMatchingEngine.findReturnTripOpportunities(trucks, cargo, blocked)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val myTruckListings: StateFlow<List<TruckListing>> =
        combine(repository.truckListings, appPreferences) { list, prefs ->
            list.filter { !it.isSample && (it.ownerId == prefs.activeUser.id || it.ownerId == "guest_local") }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val myCargoRequests: StateFlow<List<CargoRequest>> =
        combine(repository.cargoRequests, appPreferences) { list, prefs ->
            list.filter { !it.isSample && (it.ownerId == prefs.activeUser.id || it.ownerId == "guest_local") }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allTrucksSnapshot: StateFlow<List<TruckListing>> =
        combine(repository.truckListings, blockedIds) { list, blocked ->
            list.filter { it.id !in blocked }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allCargoSnapshot: StateFlow<List<CargoRequest>> =
        combine(repository.cargoRequests, blockedIds) { list, blocked ->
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
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            loadError.value = null
            runCatching {
                delay(200)
                repository.refreshListings()
            }.onFailure { err ->
                loadError.value = err.message ?: "Failed to load listings"
            }
            isRefreshing.value = false
        }
    }

    fun addCustomCity(city: MoroccanCity) {
        if (city.isCustom) {
            viewModelScope.launch { repository.addCustomCity(city) }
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
        val currentUserId = appPreferences.value.activeUser.id
        val existing = _editingTruck.value
        val listing = TruckListing(
            id = existingId ?: "truck_${UUID.randomUUID()}",
            ownerId = existing?.ownerId ?: currentUserId,
            departureCity = departureCity,
            destinationCity = destinationCity,
            travelDateIso = travelDateIso,
            truckType = truckType,
            availableCapacityTons = availableCapacityTons,
            acceptedCargoTypes = acceptedCargoTypes,
            availableSpaceDescription = availableSpaceDescription.trim(),
            askingPriceMad = askingPriceMad,
            isPriceNegotiable = isPriceNegotiable,
            additionalInfoAr = additionalInfo.trim(),
            additionalInfoFr = additionalInfo.trim(),
            driverName = driverName.trim(),
            companyName = companyName?.trim()?.takeIf { it.isNotEmpty() },
            phoneNumber = phoneNumber.trim(),
            isSample = false,
            status = existing?.status ?: ListingStatus.ACTIVE,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        return repository.publishOrUpdateTruckListing(listing).also {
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
        val currentUserId = appPreferences.value.activeUser.id
        val existing = _editingCargo.value
        val request = CargoRequest(
            id = existingId ?: "cargo_${UUID.randomUUID()}",
            ownerId = existing?.ownerId ?: currentUserId,
            pickupCity = pickupCity,
            destinationCity = destinationCity,
            cargoType = cargoType,
            cargoDescriptionAr = cargoDescription.trim(),
            cargoDescriptionFr = cargoDescription.trim(),
            weightValue = weightValue,
            weightUnit = weightUnit,
            dimensionsOrVolume = dimensionsOrVolume.trim(),
            preferredPickupDateIso = preferredPickupDateIso,
            preferredDeliveryDateIso = preferredDeliveryDateIso,
            budgetMad = budgetMad,
            isPriceNegotiable = isPriceNegotiable,
            ownerName = ownerName.trim(),
            companyName = companyName?.trim()?.takeIf { it.isNotEmpty() },
            phoneNumber = phoneNumber.trim(),
            isSample = false,
            status = existing?.status ?: ListingStatus.ACTIVE,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        return repository.publishOrUpdateCargoRequest(request).also {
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

    // Account & Auth
    suspend fun registerAccount(
        fullName: String,
        companyName: String,
        phoneNumber: String,
        email: String,
        password: String,
        homeCity: MoroccanCity?,
        role: UserRole
    ): Result<UserAccount> = repository.register(
        fullName, companyName, phoneNumber, email, password, homeCity, role
    )

    suspend fun loginAccount(identifier: String, password: String): Result<UserAccount> =
        repository.login(identifier, password)

    suspend fun saveProfile(account: UserAccount): Result<Unit> = repository.updateProfile(account)

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.updateLanguage(language) }
    }

    fun logout() {
        viewModelScope.launch { repository.logout() }
    }

    // Favorites, Notifications, Trust & Moderation
    fun toggleFavorite(listingId: String) {
        viewModelScope.launch { repository.toggleFavorite(listingId) }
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
    ): Result<Unit> = repository.reportListing(
        listingId = listingId,
        category = category,
        reporterId = appPreferences.value.activeUser.id,
        reason = reason,
        notes = notes,
        alsoBlock = alsoBlock
    )

    fun blockListing(listingId: String) {
        viewModelScope.launch { repository.blockListing(listingId) }
    }

    suspend fun submitReview(
        targetUserId: String,
        targetRole: UserRole,
        listingId: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val author = appPreferences.value.activeUser
        val review = TransportReview(
            id = "rev_${UUID.randomUUID()}",
            targetUserId = targetUserId,
            targetRole = targetRole,
            authorId = author.id,
            authorName = author.fullName.ifBlank { "RetourCargo User" },
            listingId = listingId,
            rating = rating.coerceIn(1, 5),
            comment = comment.trim()
        )
        return repository.submitReview(review)
    }

    fun reviewsForUser(userId: String): List<TransportReview> =
        reviews.value.filter { it.targetUserId == userId }

    fun matchingCargoForTruck(truck: TruckListing): List<ScoredCargoMatch> =
        SmartMatchingEngine.findMatchingCargoForTruck(truck, allCargoSnapshot.value, blockedIds.value)

    fun matchingTrucksForCargo(cargo: CargoRequest): List<ScoredTruckMatch> =
        SmartMatchingEngine.findMatchingTrucksForCargo(cargo, allTrucksSnapshot.value, blockedIds.value)
}
