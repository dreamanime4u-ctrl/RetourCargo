package com.example.ui.localization

import androidx.compose.runtime.Immutable
import com.example.data.model.CargoType
import com.example.data.model.ListingStatus
import com.example.data.model.MatchQuality
import com.example.data.model.ReportReason
import com.example.data.model.TruckType
import com.example.data.model.UserRole
import com.example.data.model.WeightUnit
import com.example.domain.ValidationError

@Immutable
interface AppStrings {
    val appName: String
    val slogan: String
    val brandTagline: String
    // Bottom Nav
    val navHome: String
    val navSearch: String
    val navPublish: String
    val navMyListings: String
    val navAccount: String
    // Home Screen
    val welcomeGreetingPrefix: String
    val welcomeGuest: String
    val homeHeadline: String
    val homeSupportingText: String
    val homeFindTruckButton: String
    val homeFindTruckSubtitle: String
    val homePublishAnyButton: String
    val driverRoleTag: String
    val cargoRoleTag: String
    val actionNeedCargoTitle: String
    val actionNeedCargoSubtitle: String
    val actionOfferTruckTitle: String
    val actionOfferTruckSubtitle: String
    val routeSearchTitle: String
    val searchModeTrucksShort: String
    val searchModeCargoShort: String
    val quickSearchTabTrucks: String
    val quickSearchTabCargo: String
    val departureCityLabel: String
    val destinationCityLabel: String
    val selectCityHint: String
    val swapCitiesDesc: String
    val searchButton: String
    val searchOpportunitiesButton: String
    val availableOpportunitiesSection: String
    val availableTrucksSection: String
    val cargoRequestsSection: String
    val recentOpportunitiesSection: String
    val returnTripOpportunitiesSection: String
    val truckOfferBadge: String
    val cargoRequestBadge: String
    val availableTruckPill: String
    val cargoAvailablePill: String
    val capacityPrefix: String
    val weightPrefix: String
    val tripDatePrefix: String
    val pickupDatePrefix: String
    val callShortButton: String
    val publishCargoShortcut: String
    val seeAll: String
    val sampleDataBanner: String
    // Search & Matching
    val searchScreenTitle: String
    val modeTrucks: String
    val modeCargoRequests: String
    val filtersTitle: String
    val clearFilters: String
    val dateFilterLabel: String
    val dateAny: String
    val dateToday: String
    val dateTomorrow: String
    val datePick: String
    val truckTypeLabel: String
    val cargoTypeLabel: String
    val customTruckTypeSearchLabel: String
    val customTruckTypeSearchPlaceholder: String
    val customCargoTypeSearchLabel: String
    val customCargoTypeSearchPlaceholder: String
    val allTypes: String
    val minCapacityLabel: String
    val maxWeightLabel: String
    val minPriceLabel: String
    val maxPriceLabel: String
    val includeReverseReturnLabel: String
    val favoritesOnlyLabel: String
    val tonsUnit: String
    val kgUnit: String
    val madUnit: String
    val negotiableLabel: String
    val resultsCountFormat: String
    val emptySearchTitle: String
    val emptySearchSubtitle: String
    val resetAndShowAll: String
    // Match Badges
    val matchExact: String
    val matchReverseReturn: String
    val matchPartial: String
    val smartMatchesTitle: String
    val smartMatchesSubtitleTruck: String
    val smartMatchesSubtitleCargo: String
    val noSmartMatchesYet: String
    // Listing Cards & Details
    val sampleBadge: String
    val myListingBadge: String
    val statusActive: String
    val statusCompleted: String
    val statusExpired: String
    val statusCancelled: String
    val statusHidden: String
    val callButton: String
    val whatsappButton: String
    val whatsappShortButton: String
    val detailsButton: String
    val favoriteAddDesc: String
    val favoriteRemoveDesc: String
    val capacityLabel: String
    val weightLabel: String
    val dimensionsLabel: String
    val cargoDescriptionLabel: String
    val acceptedCargoLabel: String
    val availableSpaceLabel: String
    val additionalInfoLabel: String
    val pickupDateLabel: String
    val deliveryDateLabel: String
    val travelDateLabel: String
    val publishedOnLabel: String
    val priceLabel: String
    val budgetLabel: String
    val contactLabel: String
    val directPhoneLabel: String
    val closeButton: String
    val dialerUnavailableError: String
    val whatsappUnavailableError: String
    // Trust, Report, Block & Reviews
    val trustSectionTitle: String
    val noReviewsYetNote: String
    val leaveReviewButton: String
    val reviewCommentLabel: String
    val submitReviewButton: String
    val reviewSubmittedMsg: String
    val reportListingButton: String
    val blockListingButton: String
    val reportDialogTitle: String
    val reportNotesLabel: String
    val alsoBlockLabel: String
    val submitReportButton: String
    val reportSubmittedMsg: String
    val listingBlockedMsg: String
    // City Picker
    val cityPickerTitle: String
    val citySearchPlaceholder: String
    val cityDropdownSearchPlaceholder: String
    val noCitiesFoundText: String
    val chooseDepartureCityTitle: String
    val chooseDestinationCityTitle: String
    val chooseHomeCityTitle: String
    val useCustomCityPrefix: String
    val addCustomCityButton: String
    val popularCitiesLabel: String
    val allCitiesLabel: String
    val clearCitySelection: String
    // Publish & Edit Screen
    val publishTitle: String
    val editListingTitle: String
    val publishSubtitle: String
    val cancelEditButton: String
    val roleTruckOffer: String
    val roleCargoRequest: String
    val currentCityLabel: String
    val pickupCityLabel: String
    val cargoDescriptionInputLabel: String
    val cargoDescriptionPlaceholder: String
    val weightUnitLabel: String
    val cargoWeightInputLabel: String
    val dimensionsOptionalLabel: String
    val dimensionsPlaceholder: String
    val availableCapacityInputLabel: String
    val acceptedCargoTypesLabel: String
    val availableSpaceInputLabel: String
    val availableSpacePlaceholder: String
    val customTruckTypeInputLabel: String
    val customTruckTypePlaceholder: String
    val customCargoTypeInputLabel: String
    val customCargoTypePlaceholder: String
    val additionalInfoInputLabel: String
    val additionalInfoPlaceholder: String
    val priceOptionalLabel: String
    val budgetOptionalLabel: String
    val negotiableSwitchLabel: String
    val contactNameLabel: String
    val companyOptionalLabel: String
    val phoneNumberLabel: String
    val phonePlaceholder: String
    val mandatoryContactHint: String
    val phoneVerificationOptionalNote: String
    val publishTruckButton: String
    val updateTruckButton: String
    val publishCargoButton: String
    val updateCargoButton: String
    val publishSuccessTruck: String
    val publishSuccessCargo: String
    val updateSuccessMsg: String
    val viewMyListings: String
    // My Listings Screen
    val myListingsTitle: String
    val myListingsSubtitle: String
    val myTrucksTab: String
    val myCargoTab: String
    val emptyMyListingsTitle: String
    val emptyMyListingsSubtitle: String
    val createFirstListing: String
    val editAction: String
    val deleteAction: String
    val changeStatusLabel: String
    val deleteConfirmTitle: String
    val deleteConfirmMessage: String
    val confirmDelete: String
    val cancel: String
    val findMatchesAction: String
    // Notifications Sheet
    val notificationsTitle: String
    val markAllRead: String
    val noNotificationsYet: String
    val notificationsBackendNote: String
    // Account & Auth Screen
    val accountTitle: String
    val guestModeNotice: String
    val loginTab: String
    val registerTab: String
    val emailOptionalLabel: String
    val passwordLabel: String
    val loginIdentifierLabel: String
    val loginButton: String
    val registerButton: String
    val logoutButton: String
    val authSuccessLogin: String
    val authSuccessRegister: String
    val authErrorInvalid: String
    val authErrorDuplicate: String
    val personalInfoSection: String
    val fullNameLabel: String
    val fullNamePlaceholder: String
    val homeCityLabel: String
    val saveProfileButton: String
    val profileSavedMessage: String
    val roleManagementSection: String
    val roleCargoOwnerOnly: String
    val roleDriverOnly: String
    val roleBoth: String
    val roleBothDesc: String
    val languageSection: String
    val languageArabicLabel: String
    val languageFrenchLabel: String
    val favoritesShortcutTitle: String
    val myPublishedSummary: String
    val helpAndSupportTitle: String
    val helpAndSupportBody: String
    val termsAndPrivacyTitle: String
    val termsAndPrivacyBody: String
    val privacyPolicyLinkLabel: String
    val accountDeletionLinkLabel: String
    val googleSignInTitle: String
    val googleSignInSubtitle: String
    val googleSignInButton: String
    val googleSignInInProgress: String
    val googleSignInFailedPrefix: String
    val verifiedGoogleBadge: String
    val guestSessionBadge: String
    val guestSessionSubtitle: String
    val linkGoogleAccountButton: String
    val linkGoogleSuccess: String
    val linkGoogleCollisionError: String
    val switchToGoogleAccountButton: String
    val guestLaunchInitMessage: String
    val guestLaunchRetryMessage: String
    val authErrorAnonymousDisabled: String
    val authErrorNetwork: String
    val authErrorRateLimited: String
    val authErrorGenericFormat: String
    val googleSignInFallbackButton: String
    val offlineBannerMessage: String
    val cloudQuotaExceededError: String
    val cloudPermissionDeniedError: String
    val cloudSyncFailedError: String
    val loadMoreButton: String
    val demoPreviewToggleLabel: String
    val sampleModerationDisabledMsg: String
    val listingTerminalLockedNote: String
    val accountStatusActive: String
    val accountStatusSuspended: String
    val notificationsPermissionTitle: String
    val notificationsPermissionEnabled: String
    val notificationsPermissionRequest: String
    val deleteAccountButton: String
    val deleteAccountConfirmTitle: String
    val deleteAccountConfirmMessage: String
    val deleteAccountSuccess: String
    val adDisclosureLabel: String
    val firebaseArchitectureNote: String
    // Common states
    val loadingMessage: String
    val errorGenericTitle: String
    val retryButton: String
    // Validation Errors
    val errRequiredDeparture: String
    val errRequiredDestination: String
    val errSelectBothCities: String
    val destinationResetNotice: String
    val errSameCities: String
    val errRequiredDate: String
    val errDeliveryBeforePickup: String
    val errInvalidCapacity: String
    val errInvalidWeight: String
    val errRequiredCargoDescription: String
    val errRequiredAcceptedCargo: String
    val errRequiredAvailableSpace: String
    val errInvalidPrice: String
    val errRequiredName: String
    val errInvalidPhone: String
    val errInvalidEmail: String
    val errRequiredCustomTruckType: String
    val errRequiredCustomCargoType: String
    // Enum labels
    val truckTypeLabels: Map<TruckType, String>
    val cargoTypeLabels: Map<CargoType, String>
    val reportReasonLabels: Map<ReportReason, String>

    fun truckTypeName(type: TruckType): String = truckTypeLabels[type] ?: type.name
    fun cargoTypeName(type: CargoType): String = cargoTypeLabels[type] ?: type.name
    fun reportReasonName(reason: ReportReason): String = reportReasonLabels[reason] ?: reason.name
    fun cargoDescriptionExample(type: CargoType): String = cargoDescriptionPlaceholder

    fun weightUnitName(unit: WeightUnit): String = when (unit) {
        WeightUnit.TONS -> tonsUnit
        WeightUnit.KG -> kgUnit
    }

    fun statusName(status: ListingStatus): String = when (status) {
        ListingStatus.ACTIVE -> statusActive
        ListingStatus.COMPLETED -> statusCompleted
        ListingStatus.EXPIRED -> statusExpired
        ListingStatus.CANCELLED -> statusCancelled
        ListingStatus.HIDDEN -> statusHidden
    }

    fun matchQualityLabel(quality: MatchQuality): String? = when (quality) {
        MatchQuality.EXACT_MATCH -> matchExact
        MatchQuality.REVERSE_ROUTE_MATCH -> matchReverseReturn
        MatchQuality.PARTIAL_MATCH -> matchPartial
        MatchQuality.GENERAL -> null
    }

    fun roleName(role: UserRole): String = when (role) {
        UserRole.CARGO_OWNER -> roleCargoOwnerOnly
        UserRole.DRIVER -> roleDriverOnly
        UserRole.BOTH -> roleBoth
    }

    fun validationMessage(error: ValidationError?): String? = when (error) {
        null -> null
        ValidationError.REQUIRED_DEPARTURE_CITY -> errRequiredDeparture
        ValidationError.REQUIRED_DESTINATION_CITY -> errRequiredDestination
        ValidationError.SAME_DEPARTURE_AND_DESTINATION -> errSameCities
        ValidationError.REQUIRED_DATE -> errRequiredDate
        ValidationError.DELIVERY_BEFORE_PICKUP -> errDeliveryBeforePickup
        ValidationError.INVALID_CAPACITY_TONS -> errInvalidCapacity
        ValidationError.INVALID_WEIGHT -> errInvalidWeight
        ValidationError.REQUIRED_CARGO_DESCRIPTION -> errRequiredCargoDescription
        ValidationError.REQUIRED_ACCEPTED_CARGO_TYPES -> errRequiredAcceptedCargo
        ValidationError.REQUIRED_AVAILABLE_SPACE -> errRequiredAvailableSpace
        ValidationError.INVALID_PRICE -> errInvalidPrice
        ValidationError.REQUIRED_NAME -> errRequiredName
        ValidationError.INVALID_PHONE -> errInvalidPhone
        ValidationError.INVALID_EMAIL -> errInvalidEmail
        ValidationError.REQUIRED_CUSTOM_TRUCK_TYPE -> errRequiredCustomTruckType
        ValidationError.REQUIRED_CUSTOM_CARGO_TYPE -> errRequiredCustomCargoType
    }
}

fun stringsFor(language: com.example.data.model.AppLanguage): AppStrings = when (language) {
    com.example.data.model.AppLanguage.ARABIC -> ArabicStrings
    com.example.data.model.AppLanguage.FRENCH -> FrenchStrings
}
