
package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotificationItem
import com.example.data.model.AppPreferences
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.ListingCategory
import com.example.data.model.ListingReport
import com.example.data.model.ListingStatus
import com.example.data.model.MoroccanCity
import com.example.data.model.ReportReason
import com.example.data.model.TransportReview
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.WeightUnit
import com.example.data.repository.MarketplaceRepository
import com.example.data.sample.MoroccanCitiesData
import com.example.data.sample.SampleListingsData
import com.example.ui.components.CargoRequestCard
import com.example.ui.components.TruckListingCard
import com.example.ui.localization.stringsFor
import com.example.ui.theme.RetourCargoTheme
import com.example.ui.viewmodel.AuthSessionSnapshot
import com.example.ui.viewmodel.ListingsBundle
import com.example.ui.viewmodel.RetourCargoViewModel
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrossDeviceSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dataStoreDisablesDemoListingsByDefault() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = UserPreferencesDataStore(context)

        assertFalse(dataStore.showDemoListingsFlow.first())
    }

    @Test
    fun viewModelShowsOtherUsersRealListingsWithoutDemoDataByDefault() = runTest(testDispatcher) {
        val repo = FakeSyncMarketplaceRepository()

        val phone2Session = MutableStateFlow<AuthSessionSnapshot?>(
            AuthSessionSnapshot(
                uid = "phone2_uid",
                isAnonymous = true,
                isPhoneVerified = false
            )
        )

        val onlineFlow = MutableStateFlow(true)

        val vm = RetourCargoViewModel(
            repository = repo,
            auth = null,
            onlineFlow = onlineFlow,
            sessionFlow = phone2Session,
            ensureSession = { Result.success(phone2Session.value!!) }
        )

        val casa = MoroccanCitiesData.findById("casablanca")!!
        val tangier = MoroccanCitiesData.findById("tangier")!!

        val brotherTruck = TruckListing(
            id = "brother_truck_001",
            ownerId = "phone1_brother_uid",
            departureCity = casa,
            destinationCity = tangier,
            travelDateIso = SampleListingsData.dateOffsetIso(0),
            truckType = TruckType.LARGE_TRUCK,
            availableCapacityTons = 20.0,
            acceptedCargoTypes = setOf(CargoType.PALLETS),
            availableSpaceDescription = "Full trailer",
            askingPriceMad = 4500,
            isPriceNegotiable = true,
            additionalInfoAr = "",
            additionalInfoFr = "",
            driverName = "Brother Driver",
            companyName = null,
            phoneNumber = "+212611223344",
            isSample = false,
            status = ListingStatus.ACTIVE,
            createdAtMillis = 5_000_000L
        )

        repo.trucksFeed.value = listOf(brotherTruck)
        advanceUntilIdle()

        assertFalse(vm.showDemoListings.value)

        val state = vm.listingsState.first {
            it is UiState.Success
        } as UiState.Success<ListingsBundle>

        assertEquals(
            listOf("brother_truck_001"),
            state.data.trucks.map { it.id }
        )

        assertTrue(state.data.trucks.none { it.isSample })
        assertTrue(state.data.cargoRequests.isEmpty())
        assertNull(vm.syncErrorMessage.value)
    }

    @Test
    fun viewModelSurfacesIndexErrorAndRecoversOnRefresh() = runTest(testDispatcher) {
        val repo = FakeSyncMarketplaceRepository(
            failFirstActiveTruckStream = true
        )

        val phone2Session = MutableStateFlow<AuthSessionSnapshot?>(
            AuthSessionSnapshot(
                uid = "phone2_uid",
                isAnonymous = true,
                isPhoneVerified = false
            )
        )

        val onlineFlow = MutableStateFlow(true)

        val vm = RetourCargoViewModel(
            repository = repo,
            auth = null,
            onlineFlow = onlineFlow,
            sessionFlow = phone2Session,
            ensureSession = { Result.success(phone2Session.value!!) }
        )

        advanceUntilIdle()

        val errState = vm.listingsState.first {
            it is UiState.Error
        } as UiState.Error

        assertTrue(errState.message.contains("FAILED_PRECONDITION"))
        assertTrue(
            vm.syncErrorMessage.value?.contains("FAILED_PRECONDITION") == true
        )

        // Simulate recovery and retry.
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val rabat = MoroccanCitiesData.findById("rabat")!!

        repo.failFirstActiveTruckStream = false

        repo.trucksFeed.value = listOf(
            TruckListing(
                id = "recovered_truck_1",
                ownerId = "phone1_brother_uid",
                departureCity = casa,
                destinationCity = rabat,
                travelDateIso = SampleListingsData.dateOffsetIso(0),
                truckType = TruckType.MEDIUM_TRUCK,
                availableCapacityTons = 10.0,
                acceptedCargoTypes = setOf(CargoType.GENERAL),
                availableSpaceDescription = "10T",
                askingPriceMad = 2200,
                isPriceNegotiable = true,
                additionalInfoAr = "",
                additionalInfoFr = "",
                driverName = "Brother Driver",
                companyName = null,
                phoneNumber = "+212611223344",
                isSample = false,
                status = ListingStatus.ACTIVE,
                createdAtMillis = 9_000_000L
            )
        )

        vm.refresh()
        advanceUntilIdle()

        val recoveredState = vm.listingsState.first {
            it is UiState.Success &&
                it.data.trucks.any { truck ->
                    truck.id == "recovered_truck_1"
                }
        } as UiState.Success<ListingsBundle>

        assertEquals(
            listOf("recovered_truck_1"),
            recoveredState.data.trucks.map { it.id }
        )

        assertNull(vm.syncErrorMessage.value)
    }

    @Test
    fun cardsShowMyListingBadgeOnlyWhenIsOwnListingIsTrue() {
        val stringsFr = stringsFor(AppLanguage.FRENCH)

        val casa = MoroccanCitiesData.findById("casablanca")!!
        val agadir = MoroccanCitiesData.findById("agadir")!!

        val otherTruck = TruckListing(
            id = "other_truck",
            ownerId = "brother_uid",
            departureCity = casa,
            destinationCity = agadir,
            travelDateIso = SampleListingsData.dateOffsetIso(0),
            truckType = TruckType.SEMI_TRAILER,
            availableCapacityTons = 18.0,
            acceptedCargoTypes = setOf(CargoType.PALLETS),
            availableSpaceDescription = "Full",
            askingPriceMad = 3000,
            isPriceNegotiable = true,
            additionalInfoAr = "",
            additionalInfoFr = "",
            driverName = "Brother",
            companyName = null,
            phoneNumber = "+212611223344",
            isSample = false,
            status = ListingStatus.ACTIVE
        )

        val ownCargo = CargoRequest(
            id = "own_cargo",
            ownerId = "my_uid",
            pickupCity = agadir,
            destinationCity = casa,
            cargoType = CargoType.PALLETS,
            cargoDescriptionAr = "بضائع",
            cargoDescriptionFr = "Palettes",
            weightValue = 5.0,
            weightUnit = WeightUnit.TONS,
            dimensionsOrVolume = "8 palettes",
            preferredPickupDateIso = SampleListingsData.dateOffsetIso(0),
            preferredDeliveryDateIso = SampleListingsData.dateOffsetIso(1),
            budgetMad = 2500,
            isPriceNegotiable = true,
            ownerName = "Me",
            companyName = null,
            phoneNumber = "+212600001122",
            isSample = false,
            status = ListingStatus.ACTIVE
        )

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    )
                ) {
                    Box(
                        modifier = Modifier.testTag("truck_card_other_truck")
                    ) {
                        TruckListingCard(
                            listing = otherTruck,
                            language = AppLanguage.FRENCH,
                            strings = stringsFr,
                            isOwnListing = false,
                            onCallClick = {},
                            onDetailsClick = {}
                        )
                    }

                    Box(
                        modifier = Modifier.testTag("cargo_card_own_cargo")
                    ) {
                        CargoRequestCard(
                            request = ownCargo,
                            language = AppLanguage.FRENCH,
                            strings = stringsFr,
                            isOwnListing = true,
                            onCallClick = {},
                            onDetailsClick = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        val activeStatusText = stringsFr.statusActive
        val ownListingStatusText =
            "${stringsFr.myListingBadge} • ${stringsFr.statusActive}"

        composeRule.onNodeWithText(
            activeStatusText,
            useUnmergedTree = true
        ).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(
            ownListingStatusText,
            useUnmergedTree = true
        ).performScrollTo().assertIsDisplayed()

        // The other user's truck must not show the "My listing" badge.
        assertEquals(
            0,
            composeRule.onAllNodes(
                hasText(ownListingStatusText) and
                    hasAnyAncestor(
                        hasTestTag("truck_card_other_truck")
                    ),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )

        // The own cargo card must not show the standalone active status.
        assertEquals(
            0,
            composeRule.onAllNodes(
                hasText(activeStatusText) and
                    hasAnyAncestor(
                        hasTestTag("cargo_card_own_cargo")
                    ),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )
    }

    private class FakeSyncMarketplaceRepository(
        var failFirstActiveTruckStream: Boolean = false
    ) : MarketplaceRepository {

        val trucksFeed = MutableStateFlow<List<TruckListing>>(emptyList())
        val cargoFeed = MutableStateFlow<List<CargoRequest>>(emptyList())

        private val demoPref = MutableStateFlow(false)
        private val langPref = MutableStateFlow(AppLanguage.FRENCH)

        private val _hasMoreTrucks = MutableStateFlow(false)
        private val _hasMoreCargo = MutableStateFlow(false)

        private var truckSubscriptionCount = 0

        override val activeTruckListings: Flow<List<TruckListing>> = flow {
            truckSubscriptionCount += 1

            if (
                failFirstActiveTruckStream &&
                truckSubscriptionCount == 1
            ) {
                throw FirebaseFirestoreException(
                    "The query requires an index",
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION
                )
            }

            trucksFeed.collect {
                emit(it)
            }
        }

        override val activeCargoRequests: Flow<List<CargoRequest>> = cargoFeed

        override val myTruckListings: Flow<List<TruckListing>> =
            trucksFeed.map { list ->
                list.filter { it.ownerId == "phone2_uid" }
            }

        override val myCargoRequests: Flow<List<CargoRequest>> =
            cargoFeed.map { list ->
                list.filter { it.ownerId == "phone2_uid" }
            }

        override val availableCities: Flow<List<MoroccanCity>> =
            flowOf(MoroccanCitiesData.allCities)

        override val hasMoreTrucks: StateFlow<Boolean> =
            _hasMoreTrucks.asStateFlow()

        override val hasMoreCargo: StateFlow<Boolean> =
            _hasMoreCargo.asStateFlow()

        override fun loadMoreTrucks() {}

        override fun loadMoreCargo() {}

        override suspend fun refreshListings(): Result<Unit> {
            return if (failFirstActiveTruckStream) {
                Result.failure(
                    FirebaseFirestoreException(
                        "The query requires an index",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION
                    )
                )
            } else {
                Result.success(Unit)
            }
        }

        override suspend fun addCustomCity(
            city: MoroccanCity
        ): Result<Unit> = Result.success(Unit)

        override suspend fun publishOrUpdateTruckListing(
            listing: TruckListing,
            isEdit: Boolean
        ): Result<Unit> = Result.success(Unit)

        override suspend fun publishOrUpdateCargoRequest(
            request: CargoRequest,
            isEdit: Boolean
        ): Result<Unit> = Result.success(Unit)

        override suspend fun updateTruckStatus(
            listingId: String,
            ownerId: String,
            status: ListingStatus
        ): Result<Unit> = Result.success(Unit)

        override suspend fun updateCargoStatus(
            requestId: String,
            ownerId: String,
            status: ListingStatus
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteTruckListing(
            listingId: String,
            ownerId: String
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteCargoRequest(
            requestId: String,
            ownerId: String
        ): Result<Unit> = Result.success(Unit)

        override val languageFlow: Flow<AppLanguage> = langPref

        override val appPreferences: Flow<AppPreferences> =
            langPref.map {
                AppPreferences(
                    language = it,
                    activeUser = UserAccount(
                        id = "phone2_uid",
                        isLoggedIn = true,
                        isAnonymous = true
                    )
                )
            }

        override val showDemoListings: Flow<Boolean> = demoPref

        override suspend fun ensureUserProfile(): Result<UserAccount> =
            Result.success(
                UserAccount(
                    id = "phone2_uid",
                    isLoggedIn = true,
                    isAnonymous = true
                )
            )

        override suspend fun updateProfile(
            account: UserAccount
        ): Result<Unit> = Result.success(Unit)

        override suspend fun updateLanguage(
            language: AppLanguage
        ): Result<Unit> {
            langPref.value = language
            return Result.success(Unit)
        }

        override suspend fun setShowDemoListings(enabled: Boolean) {
            demoPref.value = enabled
        }

        override suspend fun deleteAccountData(): Result<Unit> =
            Result.success(Unit)

        override val favoriteIds: Flow<Set<String>> =
            flowOf(emptySet())

        override suspend fun toggleFavorite(
            listingId: String,
            category: ListingCategory
        ): Result<Unit> = Result.success(Unit)

        override val notifications: Flow<List<AppNotificationItem>> =
            flowOf(emptyList())

        override suspend fun markAllRead(ids: Set<String>): Result<Unit> =
            Result.success(Unit)

        override val blockedListingIds: Flow<Set<String>> =
            flowOf(emptySet())

        override val reports: Flow<List<ListingReport>> =
            flowOf(emptyList())

        override val reviews: Flow<List<TransportReview>> =
            flowOf(emptyList())

        override suspend fun reportListing(
            listingId: String,
            category: ListingCategory,
            reason: ReportReason,
            notes: String,
            alsoBlock: Boolean
        ): Result<Unit> = Result.success(Unit)

        override suspend fun blockListing(
            listingId: String
        ): Result<Unit> = Result.success(Unit)

        override suspend fun submitReview(
            review: TransportReview
        ): Result<Unit> = Result.success(Unit)
    }
}
