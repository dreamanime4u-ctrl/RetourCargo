package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.example.auth.AuthDiagnosticException
import com.example.auth.AuthErrorKind
import com.example.auth.classifyAuthFailure
import com.example.auth.friendlyAuthErrorMessage
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.WeightUnit
import com.example.data.remote.OperationType
import com.example.data.remote.buildFirestoreDiagnosticJson
import com.example.data.remote.friendlyFirestoreErrorMessage
import com.example.data.sample.MoroccanCitiesData
import com.example.data.sample.SampleListingsData
import com.example.ui.components.AuthSessionErrorBanner
import com.example.ui.components.CargoRequestCard
import com.example.ui.components.TruckDetailBottomSheet
import com.example.ui.components.TruckListingCard
import com.example.ui.localization.stringsFor
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.theme.RetourCargoTheme
import com.example.ui.viewmodel.ListingsBundle
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestFlowRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val stringsFr = stringsFor(AppLanguage.FRENCH)

    @Test
    fun truckAndCargoCardsDisplayPhoneAndTriggerCallAndWhatsApp() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val agadir = MoroccanCitiesData.findById("agadir")!!
        val truck = TruckListing(
            id = "t_ui_1",
            ownerId = "guest_1",
            departureCity = casa,
            destinationCity = agadir,
            travelDateIso = SampleListingsData.dateOffsetIso(0),
            truckType = TruckType.SEMI_TRAILER,
            availableCapacityTons = 15.0,
            acceptedCargoTypes = setOf(CargoType.PALLETS),
            availableSpaceDescription = "8m libre",
            askingPriceMad = 3200,
            isPriceNegotiable = true,
            additionalInfoAr = "",
            additionalInfoFr = "",
            driverName = "Rachid Amrani",
            companyName = "Atlas Fret",
            phoneNumber = "+212612345678",
            isSample = false
        )
        val cargo = CargoRequest(
            id = "c_ui_1",
            ownerId = "guest_2",
            pickupCity = agadir,
            destinationCity = casa,
            cargoType = CargoType.FOOD_PRODUCTS,
            cargoDescriptionAr = "",
            cargoDescriptionFr = "Agrumes emballés",
            weightValue = 6.0,
            weightUnit = WeightUnit.TONS,
            dimensionsOrVolume = "10 palettes",
            preferredPickupDateIso = SampleListingsData.dateOffsetIso(0),
            preferredDeliveryDateIso = SampleListingsData.dateOffsetIso(1),
            budgetMad = 2800,
            isPriceNegotiable = true,
            ownerName = "Salma Tazi",
            companyName = null,
            phoneNumber = "+212700112233",
            isSample = false
        )

        var calledTruck = false
        var whatsAppTruck = false
        var calledCargo = false
        var whatsAppCargo = false

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    TruckListingCard(
                        listing = truck,
                        language = AppLanguage.FRENCH,
                        strings = stringsFr,
                        onCallClick = { calledTruck = true },
                        onWhatsAppClick = { whatsAppTruck = true },
                        onDetailsClick = {}
                    )
                    CargoRequestCard(
                        request = cargo,
                        language = AppLanguage.FRENCH,
                        strings = stringsFr,
                        onCallClick = { calledCargo = true },
                        onWhatsAppClick = { whatsAppCargo = true },
                        onDetailsClick = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Rachid Amrani", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Atlas Fret • +212612345678", useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("+212612345678", useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithTag("call_truck_t_ui_1", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("whatsapp_truck_t_ui_1", useUnmergedTree = true)
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("Salma Tazi", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("+212700112233", useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithTag("call_cargo_c_ui_1", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("whatsapp_cargo_c_ui_1", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertTrue(calledTruck)
        assertTrue(whatsAppTruck)
        assertTrue(calledCargo)
        assertTrue(whatsAppCargo)
    }

    @Test
    fun truckDetailBottomSheetDisplaysPhoneAndCallsWhatsAppHandlers() {
        val truck = SampleListingsData.initialTruckListings().first()
        var calledPhone: String? = null
        var whatsAppPhone: String? = null

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                TruckDetailBottomSheet(
                    listing = truck,
                    matchingCargo = emptyList(),
                    isFavorite = false,
                    reviews = emptyList(),
                    language = AppLanguage.FRENCH,
                    strings = stringsFr,
                    onToggleFavorite = {},
                    onCallPhone = { calledPhone = it },
                    onWhatsAppPhone = { whatsAppPhone = it },
                    onReport = { _, _, _ -> Result.success(Unit) },
                    onBlock = {},
                    onSubmitReview = { _, _ -> Result.success(Unit) },
                    onShowMessage = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(truck.phoneNumber).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_call_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("detail_whatsapp_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(truck.phoneNumber, calledPhone)
        assertEquals(truck.phoneNumber, whatsAppPhone)
    }

    @Test
    fun publishScreenRequiresContactNameAndValidMoroccanPhoneForGuestUser() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val agadir = MoroccanCitiesData.findById("agadir")!!
        val guestUser = UserAccount(
            id = "anon_1",
            fullName = "",
            phoneNumber = "",
            homeCity = casa,
            isLoggedIn = true,
            isAnonymous = true
        )
        val existingDraft = SampleListingsData.initialTruckListings().first().copy(
            id = "draft_1",
            departureCity = casa,
            destinationCity = agadir,
            driverName = "",
            phoneNumber = "12345"
        )
        var submittedPhone: String? = null
        var submittedName: String? = null

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                PublishScreen(
                    activeUser = guestUser,
                    availableCities = listOf(casa, agadir),
                    language = AppLanguage.FRENCH,
                    preferredIsCargo = false,
                    editingTruck = existingDraft,
                    editingCargo = null,
                    strings = stringsFr,
                    onAddCustomCity = {},
                    onCancelEdit = {},
                    onPublishOrUpdateTruck = { _, _, _, _, _, _, _, _, _, _, _, driverName, _, phone, _ ->
                        submittedName = driverName
                        submittedPhone = phone
                        Result.success(Unit)
                    },
                    onPublishOrUpdateCargo = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        Result.success(Unit)
                    },
                    onNavigateToMyListings = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Try submitting with blank name and invalid phone -> blocked with inline errors
        composeRule.onNodeWithTag("publish_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNull(submittedPhone)
        composeRule.onNodeWithText(stringsFr.errRequiredName).assertIsDisplayed()
        composeRule.onNodeWithText(stringsFr.errInvalidPhone).assertIsDisplayed()
    }

    @Test
    fun publishScreenSubmitsWhenGuestEntersValidNameAndMoroccanPhone() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val agadir = MoroccanCitiesData.findById("agadir")!!
        val guestUser = UserAccount(
            id = "anon_2",
            fullName = "",
            phoneNumber = "",
            homeCity = casa,
            isLoggedIn = true,
            isAnonymous = true
        )
        val blankContactDraft = SampleListingsData.initialTruckListings().first().copy(
            id = "draft_2",
            departureCity = casa,
            destinationCity = agadir,
            driverName = "",
            phoneNumber = ""
        )
        var submittedPhone: String? = null
        var submittedName: String? = null

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                PublishScreen(
                    activeUser = guestUser,
                    availableCities = listOf(casa, agadir),
                    language = AppLanguage.FRENCH,
                    preferredIsCargo = false,
                    editingTruck = blankContactDraft,
                    editingCargo = null,
                    strings = stringsFr,
                    onAddCustomCity = {},
                    onCancelEdit = {},
                    onPublishOrUpdateTruck = { _, _, _, _, _, _, _, _, _, _, _, driverName, _, phone, _ ->
                        submittedName = driverName
                        submittedPhone = phone
                        Result.success(Unit)
                    },
                    onPublishOrUpdateCargo = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        Result.success(Unit)
                    },
                    onNavigateToMyListings = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("publish_name_input").performScrollTo().performTextInput("Karim Mansouri")
        composeRule.onNodeWithTag("publish_phone_input").performScrollTo().performTextInput("+212612345678")
        composeRule.onNodeWithTag("publish_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Karim Mansouri", submittedName)
        assertEquals("+212612345678", submittedPhone)
    }

    @Test
    fun profileScreenShowsGuestLinkingModeAndGoogleVerifiedModeCorrectly() {
        val guestUser = UserAccount(
            id = "anon_profile",
            isLoggedIn = true,
            isAnonymous = true
        )

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                ProfileScreen(
                    activeUser = guestUser,
                    availableCities = MoroccanCitiesData.allCities,
                    language = AppLanguage.FRENCH,
                    myListingsCount = 0,
                    favoritesCount = 0,
                    strings = stringsFr,
                    onLogout = {},
                    onDeleteAccount = { Result.success(Unit) },
                    onSaveProfile = { Result.success(Unit) },
                    onLanguageChange = {},
                    onAddCustomCity = {},
                    onNavigateToMyListings = {},
                    onNavigateToFavorites = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(stringsFr.guestSessionBadge).assertIsDisplayed()
        composeRule.onNodeWithTag("profile_link_google_button").assertIsDisplayed()
        composeRule.onNodeWithTag("logout_button").assertDoesNotExist()
    }

    @Test
    fun profileScreenShowsGoogleVerifiedBadgeAndLogoutForLinkedUsers() {
        val googleUser = UserAccount(
            id = "google_profile",
            fullName = "Nadia Fassi",
            email = "nadia@example.com",
            isLoggedIn = true,
            isAnonymous = false
        )

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                ProfileScreen(
                    activeUser = googleUser,
                    availableCities = MoroccanCitiesData.allCities,
                    language = AppLanguage.FRENCH,
                    myListingsCount = 2,
                    favoritesCount = 1,
                    strings = stringsFr,
                    onLogout = {},
                    onDeleteAccount = { Result.success(Unit) },
                    onSaveProfile = { Result.success(Unit) },
                    onLanguageChange = {},
                    onAddCustomCity = {},
                    onNavigateToMyListings = {},
                    onNavigateToFavorites = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(stringsFr.verifiedGoogleBadge).assertIsDisplayed()
        composeRule.onAllNodesWithText("nadia@example.com").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_link_google_button").assertDoesNotExist()
        composeRule.onNodeWithTag("logout_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun firestoreDiagnosticJsonExcludesPiiAndCapturesCodeAndOperation() {
        val json = buildFirestoreDiagnosticJson(
            errorMessage = "PERMISSION_DENIED",
            errorCode = "PERMISSION_DENIED",
            operationType = OperationType.CREATE,
            path = "truck_listings/t_123",
            uid = "anon_uid_1",
            isAnonymous = true,
            providerIds = listOf("firebase")
        )
        assertTrue(json.contains("\"errorCode\":\"PERMISSION_DENIED\""))
        assertTrue(json.contains("\"operationType\":\"create\""))
        assertTrue(json.contains("\"path\":\"truck_listings\\/t_123\"") || json.contains("\"path\":\"truck_listings/t_123\""))
        assertTrue(json.contains("\"isAnonymous\":true"))
        assertFalse(json.contains("email", ignoreCase = true))
        assertFalse(json.contains("emailVerified", ignoreCase = true))
    }

    @Test
    fun authSessionErrorBannerTriggersRetryAndGoogleFallback() {
        var retried = false
        var googleClicked = false

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                AuthSessionErrorBanner(
                    message = stringsFr.authErrorAnonymousDisabled,
                    retryLabel = stringsFr.retryButton,
                    googleSignInLabel = stringsFr.googleSignInFallbackButton,
                    isRetrying = false,
                    onRetry = { retried = true },
                    onGoogleSignIn = { googleClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("auth_session_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText(stringsFr.authErrorAnonymousDisabled).assertIsDisplayed()
        composeRule.onNodeWithTag("guest_retry_button").performClick()
        composeRule.onNodeWithTag("guest_google_fallback_button").performClick()
        composeRule.waitForIdle()

        assertTrue(retried)
        assertTrue(googleClicked)
    }

    @Test
    fun homeScreenRemainsBrowsableWhenOfflineAndAnonymousSessionUnavailable() {
        val sampleBundle = ListingsBundle(
            trucks = SampleListingsData.initialTruckListings(),
            cargoRequests = SampleListingsData.initialCargoRequests()
        )
        val unauthenticatedUser = UserAccount(id = "", isLoggedIn = false, isAnonymous = true)
        var retriedAuth = false
        var fallbackGoogle = false

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                HomeScreen(
                    listingsState = UiState.Success(sampleBundle),
                    returnOpportunities = emptyList(),
                    availableCities = MoroccanCitiesData.allCities,
                    favoriteIds = emptySet(),
                    unreadNotificationsCount = 0,
                    activeUser = unauthenticatedUser,
                    language = AppLanguage.FRENCH,
                    strings = stringsFr,
                    isOnline = false,
                    showDemoListings = true,
                    canRequestAds = false,
                    onRetry = {},
                    onToggleLanguage = {},
                    onToggleDemoListings = {},
                    onOpenNotifications = {},
                    onOpenAccount = {},
                    onNavigateToFind = { _, _, _ -> },
                    onNavigateToPublishCargo = {},
                    onNavigateToPublishTruck = {},
                    onToggleFavorite = { _, _ -> },
                    onAddCustomCity = {},
                    onCallPhone = {},
                    onWhatsAppPhone = {},
                    onOpenTruckDetail = {},
                    onOpenCargoDetail = {},
                    authErrorMessage = stringsFr.authErrorAnonymousDisabled,
                    isRetryingAuth = false,
                    onRetryAuth = { retriedAuth = true },
                    onFallbackGoogleSignIn = { fallbackGoogle = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("offline_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_session_error_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("guest_retry_button").performClick()
        composeRule.onNodeWithTag("guest_google_fallback_button").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_find_truck_3d_button").assertIsDisplayed()

        assertTrue(retriedAuth)
        assertTrue(fallbackGoogle)
    }

    @Test
    fun authErrorClassificationAndBilingualMessagesIdentifyRootCauseClearly() {
        val ar = stringsFor(AppLanguage.ARABIC)
        val fr = stringsFor(AppLanguage.FRENCH)

        val adminRestricted = FirebaseAuthException(
            "ERROR_ADMIN_RESTRICTED_OPERATION",
            "This operation is restricted to administrators only."
        )
        val (adminKind, adminCode) = classifyAuthFailure(adminRestricted)
        assertEquals(AuthErrorKind.ANONYMOUS_DISABLED, adminKind)
        assertEquals("ADMIN_ONLY_OPERATION", adminCode)

        val adminMsgAr = friendlyAuthErrorMessage(adminRestricted, ar)
        val adminMsgFr = friendlyAuthErrorMessage(adminRestricted, fr)
        assertTrue(adminMsgAr.contains("signInAnonymously") && adminMsgAr.contains("ADMIN_ONLY_OPERATION"))
        assertTrue(adminMsgFr.contains("signInAnonymously") && adminMsgFr.contains("ADMIN_ONLY_OPERATION"))

        val networkError = FirebaseNetworkException("A network error has occurred")
        val (netKind, netCode) = classifyAuthFailure(networkError)
        assertEquals(AuthErrorKind.NETWORK, netKind)
        assertEquals("NETWORK_ERROR", netCode)
        assertTrue(friendlyAuthErrorMessage(networkError, ar).contains("NETWORK_ERROR"))
        assertTrue(friendlyAuthErrorMessage(networkError, fr).contains("NETWORK_ERROR"))

        val rateLimitError = FirebaseTooManyRequestsException("Too many requests")
        val (rateKind, rateCode) = classifyAuthFailure(rateLimitError)
        assertEquals(AuthErrorKind.RATE_LIMITED, rateKind)
        assertEquals("TOO_MANY_REQUESTS", rateCode)
        assertTrue(friendlyAuthErrorMessage(rateLimitError, ar).contains("TOO_MANY_REQUESTS"))

        val unknownDiag = AuthDiagnosticException(
            operation = "linkWithCredential",
            errorCode = "INTERNAL_ERROR",
            kind = AuthErrorKind.UNKNOWN
        )
        val unknownMsg = friendlyAuthErrorMessage(unknownDiag, ar)
        assertTrue(unknownMsg.contains("linkWithCredential") && unknownMsg.contains("INTERNAL_ERROR"))

        assertEquals(
            adminMsgAr,
            friendlyFirestoreErrorMessage(
                AuthDiagnosticException("signInAnonymously", "ADMIN_ONLY_OPERATION", AuthErrorKind.ANONYMOUS_DISABLED),
                ar
            )
        )
        val unauthenticated = FirebaseFirestoreException(
            "Missing session",
            FirebaseFirestoreException.Code.UNAUTHENTICATED
        )
        assertEquals(ar.guestLaunchRetryMessage, friendlyFirestoreErrorMessage(unauthenticated, ar))
    }

    @Test
    fun profileScreenTriggersGoogleSwitchWhenNoGuestSessionExists() {
        val unauthenticatedUser = UserAccount(id = "", isLoggedIn = false, isAnonymous = true)
        var switchCalled = false
        var linkCalled = false

        composeRule.setContent {
            RetourCargoTheme(language = AppLanguage.FRENCH) {
                ProfileScreen(
                    activeUser = unauthenticatedUser,
                    availableCities = MoroccanCitiesData.allCities,
                    language = AppLanguage.FRENCH,
                    myListingsCount = 0,
                    favoritesCount = 0,
                    strings = stringsFr,
                    onLogout = {},
                    onDeleteAccount = { Result.success(Unit) },
                    onSaveProfile = { Result.success(Unit) },
                    onLinkWithGoogle = {
                        linkCalled = true
                        com.example.auth.GoogleLinkResult.Linked
                    },
                    onSwitchToGoogleAccount = {
                        switchCalled = true
                        Result.success(Unit)
                    },
                    onLanguageChange = {},
                    onAddCustomCity = {},
                    onNavigateToMyListings = {},
                    onNavigateToFavorites = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(stringsFr.googleSignInFallbackButton, useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("profile_link_google_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(switchCalled)
        assertFalse(linkCalled)
    }
}
