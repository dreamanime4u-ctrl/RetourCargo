package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.ListingStatus
import com.example.data.model.MatchQuality
import com.example.data.model.MoroccanCity
import com.example.data.model.ScoredTruckMatch
import com.example.data.model.SearchMode
import com.example.data.model.TruckListing
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.sample.MoroccanCitiesData
import com.example.ui.components.CargoListingThumbnailArt
import com.example.ui.components.CityDropdownField
import com.example.ui.components.DownwardDropdownPopup
import com.example.ui.components.DropdownHorizontalAlignment
import com.example.ui.components.DropdownOption
import com.example.ui.components.Elevated3DCard
import com.example.ui.components.ElevatedActionCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.OfferTruckHeroArt
import com.example.ui.components.PriceTag
import com.example.ui.components.RetourCargoCurvedEmblem
import com.example.ui.components.SampleDataDisclaimerBanner
import com.example.ui.components.SearchTruckHeroArt
import com.example.ui.components.Tactile3DIconButton
import com.example.ui.components.TactileSecondaryButton
import com.example.ui.components.TruckListingCard
import com.example.ui.components.TruckListingThumbnailArt
import com.example.ui.components.WhatsApp3DButton
import com.example.ui.components.formatFreightDate
import com.example.ui.components.formatTons
import com.example.ui.components.formatWeight
import com.example.ui.localization.AppStrings
import com.example.ui.theme.NavyBevelDark
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyGradientBottom
import com.example.ui.theme.NavyGradientMid
import com.example.ui.theme.NavyGradientTop
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDark
import com.example.ui.theme.NavyPrimaryLight
import com.example.ui.theme.NavyShadowTint
import com.example.ui.theme.OnOrangeContainer
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeBevelDark
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangeGradientBottom
import com.example.ui.theme.OrangeGradientMid
import com.example.ui.theme.OrangeGradientTop
import com.example.ui.theme.OrangeShadowTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.SurfaceBevelEdge
import com.example.ui.theme.SurfaceGradientBottom
import com.example.ui.theme.SurfaceGradientTop
import com.example.ui.viewmodel.ListingsBundle

import com.example.ads.AdMobBannerCard
import com.example.data.model.ListingCategory
import com.example.ui.components.AuthSessionErrorBanner
import com.example.ui.components.DemoListingsBannerWithToggle
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SyncErrorBanner

@Composable
fun HomeScreen(
    listingsState: UiState<ListingsBundle>,
    returnOpportunities: List<ScoredTruckMatch>,
    availableCities: List<MoroccanCity>,
    favoriteIds: Set<String>,
    unreadNotificationsCount: Int,
    activeUser: UserAccount,
    language: AppLanguage,
    strings: AppStrings,
    isOnline: Boolean,
    showDemoListings: Boolean,
    canRequestAds: Boolean,
    onRetry: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDemoListings: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit,
    onNavigateToFind: (MoroccanCity?, MoroccanCity?, SearchMode) -> Unit,
    onNavigateToPublishCargo: () -> Unit,
    onNavigateToPublishTruck: () -> Unit,
    onToggleFavorite: (String, ListingCategory) -> Unit,
    onAddCustomCity: (MoroccanCity) -> Unit,
    onCallPhone: (String) -> Unit,
    onWhatsAppPhone: (String) -> Unit = {},
    onOpenTruckDetail: (TruckListing) -> Unit,
    onOpenCargoDetail: (CargoRequest) -> Unit,
    authErrorMessage: String? = null,
    isRetryingAuth: Boolean = false,
    onRetryAuth: () -> Unit = {},
    onFallbackGoogleSignIn: (() -> Unit)? = null,
    syncErrorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var departureCity by remember { mutableStateOf<MoroccanCity?>(null) }
    var destinationCity by remember { mutableStateOf<MoroccanCity?>(null) }
    var activeOpportunityTab by remember { mutableStateOf(SearchMode.TRUCKS) }
    var routeValidationAttempted by remember { mutableStateOf(false) }
    var destinationResetWarning by remember { mutableStateOf(false) }
    var swapCount by remember { mutableStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        label = "home_swap_rotation"
    )
    val destinationOptions = remember(departureCity, availableCities) {
        MoroccanCitiesData.destinationOptionsFor(departureCity, availableCities)
    }
    val canExecuteSearch = departureCity != null &&
        destinationCity != null &&
        !MoroccanCitiesData.isSameCity(departureCity, destinationCity)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Curved Navy Header with Orange Arc, Brand Emblem, Language Pill, Notifications & Account
        item {
            HomeCurvedBrandHeader(
                language = language,
                strings = strings,
                unreadNotificationsCount = unreadNotificationsCount,
                activeUser = activeUser,
                onToggleLanguage = onToggleLanguage,
                onOpenNotifications = onOpenNotifications,
                onOpenAccount = onOpenAccount
            )
        }

        if (!isOnline) {
            item {
                OfflineStatusBanner(
                    text = strings.offlineBannerMessage,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        if (!authErrorMessage.isNullOrBlank()) {
            item {
                AuthSessionErrorBanner(
                    message = authErrorMessage,
                    retryLabel = strings.retryButton,
                    googleSignInLabel = strings.googleSignInFallbackButton,
                    isRetrying = isRetryingAuth,
                    onRetry = onRetryAuth,
                    onGoogleSignIn = onFallbackGoogleSignIn,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        if (isOnline && !syncErrorMessage.isNullOrBlank() && listingsState !is UiState.Error) {
            item {
                SyncErrorBanner(
                    message = syncErrorMessage,
                    retryLabel = strings.retryButton,
                    onRetry = onRetry,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        // 2. Two Prominent Side-by-Side 3D Action Cards ("أبحث عن شاحنة" Orange & "أوفر شاحنة" Navy)
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                val stackCards = maxWidth < 310.dp
                if (stackCards) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Hero3DActionCard(
                            title = strings.homeFindTruckButton,
                            subtitle = strings.homeFindTruckSubtitle,
                            gradientColors = listOf(OrangeGradientTop, OrangeGradientMid, OrangeGradientBottom),
                            bevelColor = OrangeBevelDark,
                            shadowColor = OrangeShadowTint,
                            testTag = "home_find_truck_3d_button",
                            onClick = { onNavigateToFind(null, null, SearchMode.TRUCKS) },
                            art = { SearchTruckHeroArt() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Hero3DActionCard(
                            title = strings.actionOfferTruckTitle,
                            subtitle = strings.actionOfferTruckSubtitle,
                            gradientColors = listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom),
                            bevelColor = NavyBevelDark,
                            shadowColor = NavyShadowTint,
                            testTag = "home_offer_truck_action",
                            onClick = onNavigateToPublishTruck,
                            art = { OfferTruckHeroArt() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Hero3DActionCard(
                            title = strings.homeFindTruckButton,
                            subtitle = strings.homeFindTruckSubtitle,
                            gradientColors = listOf(OrangeGradientTop, OrangeGradientMid, OrangeGradientBottom),
                            bevelColor = OrangeBevelDark,
                            shadowColor = OrangeShadowTint,
                            testTag = "home_find_truck_3d_button",
                            onClick = { onNavigateToFind(null, null, SearchMode.TRUCKS) },
                            art = { SearchTruckHeroArt() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Hero3DActionCard(
                            title = strings.actionOfferTruckTitle,
                            subtitle = strings.actionOfferTruckSubtitle,
                            gradientColors = listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom),
                            bevelColor = NavyBevelDark,
                            shadowColor = NavyShadowTint,
                            testTag = "home_offer_truck_action",
                            onClick = onNavigateToPublishTruck,
                            art = { OfferTruckHeroArt() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        // 3. Compact Horizontal Route Search Card with Navy 3D Pill CTA
        item {
            Elevated3DCard(
                cornerRadius = 22.dp,
                restingElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.routeSearchTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val onDeparturePicked: (MoroccanCity) -> Unit = { chosen ->
                        val wasSameAsDest = MoroccanCitiesData.isSameCity(chosen, destinationCity)
                        departureCity = chosen
                        if (wasSameAsDest) {
                            destinationCity = null
                            destinationResetWarning = true
                        } else {
                            destinationResetWarning = false
                        }
                        if (departureCity != null && destinationCity != null) {
                            routeValidationAttempted = false
                        }
                    }
                    val onDestinationPicked: (MoroccanCity) -> Unit = { chosen ->
                        destinationCity = chosen
                        destinationResetWarning = false
                        if (departureCity != null) {
                            routeValidationAttempted = false
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackCities = maxWidth < 285.dp
                        if (stackCities) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CityDropdownField(
                                    label = strings.departureCityLabel,
                                    selectedCity = departureCity,
                                    cities = availableCities,
                                    placeholder = strings.selectCityHint,
                                    language = language,
                                    dropdownTitle = strings.chooseDepartureCityTitle,
                                    searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                    emptySearchText = strings.noCitiesFoundText,
                                    leadingIconTint = NavyPrimary,
                                    compact = true,
                                    isError = routeValidationAttempted && departureCity == null,
                                    testTag = "home_departure_city_field",
                                    onCitySelected = onDeparturePicked
                                )
                                CityDropdownField(
                                    label = strings.destinationCityLabel,
                                    selectedCity = destinationCity,
                                    cities = destinationOptions,
                                    placeholder = strings.selectCityHint,
                                    language = language,
                                    dropdownTitle = strings.chooseDestinationCityTitle,
                                    searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                    emptySearchText = strings.noCitiesFoundText,
                                    leadingIconTint = OrangeAccent,
                                    compact = true,
                                    isError = (routeValidationAttempted || destinationResetWarning) && destinationCity == null,
                                    testTag = "home_destination_city_field",
                                    onCitySelected = onDestinationPicked
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CityDropdownField(
                                    label = strings.departureCityLabel,
                                    selectedCity = departureCity,
                                    cities = availableCities,
                                    placeholder = strings.selectCityHint,
                                    language = language,
                                    dropdownTitle = strings.chooseDepartureCityTitle,
                                    searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                    emptySearchText = strings.noCitiesFoundText,
                                    leadingIconTint = NavyPrimary,
                                    compact = true,
                                    isError = routeValidationAttempted && departureCity == null,
                                    testTag = "home_departure_city_field",
                                    onCitySelected = onDeparturePicked,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = {
                                        val temp = departureCity
                                        departureCity = destinationCity
                                        destinationCity = temp
                                        destinationResetWarning = false
                                        swapCount += 1
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_swap_cities_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = strings.swapCitiesDesc,
                                        tint = OrangeAccent,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .rotate(swapRotation)
                                    )
                                }

                                CityDropdownField(
                                    label = strings.destinationCityLabel,
                                    selectedCity = destinationCity,
                                    cities = destinationOptions,
                                    placeholder = strings.selectCityHint,
                                    language = language,
                                    dropdownTitle = strings.chooseDestinationCityTitle,
                                    searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                    emptySearchText = strings.noCitiesFoundText,
                                    leadingIconTint = OrangeAccent,
                                    compact = true,
                                    isError = (routeValidationAttempted || destinationResetWarning) && destinationCity == null,
                                    testTag = "home_destination_city_field",
                                    onCitySelected = onDestinationPicked,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    val routeMessage = when {
                        destinationResetWarning && destinationCity == null -> strings.destinationResetNotice
                        routeValidationAttempted && departureCity == null && destinationCity == null -> strings.errSelectBothCities
                        routeValidationAttempted && departureCity == null -> strings.errRequiredDeparture
                        routeValidationAttempted && destinationCity == null -> strings.errRequiredDestination
                        routeValidationAttempted && MoroccanCitiesData.isSameCity(departureCity, destinationCity) -> strings.errSameCities
                        else -> null
                    }
                    if (routeMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = routeMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .testTag("home_route_validation_error")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Pill3DSearchButton(
                        text = strings.searchOpportunitiesButton,
                        onClick = {
                            if (canExecuteSearch) {
                                routeValidationAttempted = false
                                destinationResetWarning = false
                                onNavigateToFind(departureCity, destinationCity, activeOpportunityTab)
                            } else {
                                routeValidationAttempted = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_submit_button")
                    )
                }
            }
        }

        // 4. "فرص النقل المتاحة" Section Header + Quick Search 3D Switcher Tabs
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = strings.availableOpportunitiesSection,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    SeeAllPill3DButton(
                        text = strings.seeAll,
                        onClick = { onNavigateToFind(null, null, activeOpportunityTab) }
                    )
                }

                // Clear Pill Switcher Tabs for Truck Offers vs Cargo Transportation Requests
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickOpportunityPillTab(
                        text = strings.quickSearchTabTrucks,
                        icon = Icons.Rounded.LocalShipping,
                        selected = activeOpportunityTab == SearchMode.TRUCKS,
                        onClick = { activeOpportunityTab = SearchMode.TRUCKS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_mode_trucks")
                    )
                    QuickOpportunityPillTab(
                        text = strings.quickSearchTabCargo,
                        icon = Icons.Rounded.Inventory2,
                        selected = activeOpportunityTab == SearchMode.CARGO_REQUESTS,
                        onClick = { activeOpportunityTab = SearchMode.CARGO_REQUESTS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_mode_cargo")
                    )
                }
            }
        }

        // 5. Two Visually Distinct Listing Types Below Search ("الشاحنات المتاحة" & "طلبات نقل البضائع")
        when (listingsState) {
            is UiState.Loading -> {
                item { LoadingStateView(message = strings.loadingMessage) }
            }
            is UiState.Error -> {
                item {
                    ErrorStateView(
                        title = strings.errorGenericTitle,
                        message = listingsState.message,
                        retryLabel = strings.retryButton,
                        onRetry = onRetry,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
            is UiState.Success -> {
                val activeTrucks = listingsState.data.trucks.filter { it.status == ListingStatus.ACTIVE }
                val activeCargo = listingsState.data.cargoRequests.filter { it.status == ListingStatus.ACTIVE }

                if (activeOpportunityTab == SearchMode.TRUCKS) {
                    if (activeTrucks.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = strings.emptySearchTitle,
                                subtitle = strings.emptySearchSubtitle,
                                actionLabel = strings.actionOfferTruckTitle,
                                onAction = onNavigateToPublishTruck,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    } else {
                        items(activeTrucks.take(3), key = { "home_truck_${it.id}" }) { truck ->
                            HomeTruckOpportunityCard(
                                listing = truck,
                                language = language,
                                strings = strings,
                                onCallClick = { onCallPhone(truck.phoneNumber) },
                                onWhatsAppClick = { onWhatsAppPhone(truck.phoneNumber) },
                                onDetailsClick = { onOpenTruckDetail(truck) },
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }

                    // Show distinct Cargo Requests preview section right below so both types remain immediately discoverable
                    if (activeCargo.isNotEmpty()) {
                        item {
                            DistinctSubgroupHeader(
                                icon = Icons.Rounded.Inventory2,
                                title = strings.cargoRequestsSection,
                                containerColor = OrangeContainer,
                                contentColor = OnOrangeContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                        }
                        items(activeCargo.take(2), key = { "home_cargo_preview_${it.id}" }) { cargo ->
                            HomeCargoOpportunityCard(
                                request = cargo,
                                language = language,
                                strings = strings,
                                onCallClick = { onCallPhone(cargo.phoneNumber) },
                                onWhatsAppClick = { onWhatsAppPhone(cargo.phoneNumber) },
                                onDetailsClick = { onOpenCargoDetail(cargo) },
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                } else {
                    // Cargo Requests Tab Selected: Direct publish shortcut + Cargo Request Cards
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                        ) {
                            TactileSecondaryButton(
                                text = strings.publishCargoShortcut,
                                icon = Icons.Rounded.AddCircleOutline,
                                onClick = onNavigateToPublishCargo,
                                minHeight = 48.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_need_cargo_action")
                            )
                        }
                    }

                    if (activeCargo.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = strings.emptySearchTitle,
                                subtitle = strings.emptySearchSubtitle,
                                actionLabel = strings.actionNeedCargoTitle,
                                onAction = onNavigateToPublishCargo,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    } else {
                        items(activeCargo.take(3), key = { "home_cargo_${it.id}" }) { cargo ->
                            HomeCargoOpportunityCard(
                                request = cargo,
                                language = language,
                                strings = strings,
                                onCallClick = { onCallPhone(cargo.phoneNumber) },
                                onWhatsAppClick = { onWhatsAppPhone(cargo.phoneNumber) },
                                onDetailsClick = { onOpenCargoDetail(cargo) },
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }

                    if (activeTrucks.isNotEmpty()) {
                        item {
                            DistinctSubgroupHeader(
                                icon = Icons.Rounded.LocalShipping,
                                title = strings.availableTrucksSection,
                                containerColor = NavyContainer,
                                contentColor = NavyPrimaryDark,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                        }
                        items(activeTrucks.take(2), key = { "home_truck_preview_${it.id}" }) { truck ->
                            HomeTruckOpportunityCard(
                                listing = truck,
                                language = language,
                                strings = strings,
                                onCallClick = { onCallPhone(truck.phoneNumber) },
                                onWhatsAppClick = { onWhatsAppPhone(truck.phoneNumber) },
                                onDetailsClick = { onOpenTruckDetail(truck) },
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }

                // Return-Trip Opportunities Bonus
                val shownTruckIds = activeTrucks.take(3).map { it.id }.toSet()
                val distinctReturnOpps = returnOpportunities
                    .filter { it.listing.id !in shownTruckIds }
                    .take(2)
                if (distinctReturnOpps.isNotEmpty()) {
                    item {
                        DistinctSubgroupHeader(
                            icon = Icons.Rounded.Autorenew,
                            title = strings.returnTripOpportunitiesSection,
                            containerColor = NavyContainer,
                            contentColor = NavyPrimaryDark,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                        )
                    }
                    items(distinctReturnOpps, key = { "return_opp_${it.listing.id}" }) { scored ->
                        TruckListingCard(
                            listing = scored.listing,
                            language = language,
                            strings = strings,
                            isFavorite = scored.listing.id in favoriteIds,
                            isOwnListing = scored.listing.ownerId.isNotBlank() && scored.listing.ownerId == activeUser.id,
                            matchQuality = MatchQuality.REVERSE_ROUTE_MATCH,
                            onToggleFavorite = { onToggleFavorite(scored.listing.id, ListingCategory.TRUCK) },
                            onCallClick = { onCallPhone(scored.listing.phoneNumber) },
                            onWhatsAppClick = { onWhatsAppPhone(scored.listing.phoneNumber) },
                            onDetailsClick = { onOpenTruckDetail(scored.listing) },
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }

                // Demo Preview Toggle & Disclaimer
                item {
                    DemoListingsBannerWithToggle(
                        bannerText = strings.sampleDataBanner,
                        toggleLabel = strings.demoPreviewToggleLabel,
                        showDemoListings = showDemoListings,
                        onToggle = onToggleDemoListings,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }

                item {
                    AdMobBannerCard(
                        disclosureLabel = strings.adDisclosureLabel,
                        canRequestAds = canRequestAds,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCurvedBrandHeader(
    language: AppLanguage,
    strings: AppStrings,
    unreadNotificationsCount: Int,
    activeUser: UserAccount,
    onToggleLanguage: (AppLanguage) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        // Curved Navy Background + Orange Curved Bottom Rim
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val w = size.width
            val h = size.height
            val curveDip = 22.dp.toPx()

            // Orange rim underneath
            val orangeArcPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveDip)
                quadraticTo(w * 0.5f, h + curveDip * 0.7f, 0f, h - curveDip)
                close()
            }
            drawPath(path = orangeArcPath, color = OrangeAccent)

            // Main navy curved backdrop slightly higher so orange rim shows cleanly at bottom
            val navyRimOffset = 4.5.dp.toPx()
            val navyPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveDip - navyRimOffset)
                quadraticTo(w * 0.5f, h + curveDip * 0.52f - navyRimOffset, 0f, h - curveDip - navyRimOffset)
                close()
            }
            drawPath(
                path = navyPath,
                brush = Brush.verticalGradient(listOf(NavyPrimaryDark, NavyPrimary, NavyPrimaryLight))
            )

            // Subtle decorative diagonal route sheen
            drawLine(
                color = Color.White.copy(alpha = 0.05f),
                start = OffsetHelper.topRight(w, h),
                end = OffsetHelper.midBottom(w, h),
                strokeWidth = w * 0.14f
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrowHeader = maxWidth < 360.dp
            var languageMenuExpanded by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Row: Emblem + Brand + Language Dropdown Pill + Bell + Profile
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrowHeader) 6.dp else 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        RetourCargoCurvedEmblem(size = if (isNarrowHeader) 44.dp else 54.dp)
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Retour",
                                        style = (if (isNarrowHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                            .copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "Cargo",
                                        style = (if (isNarrowHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                            .copy(fontWeight = FontWeight.Bold),
                                        color = OrangeAccent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = strings.brandTagline,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrowHeader) 2.dp else 6.dp)
                    ) {
                        // Language vertical dropdown selector ("العربية ▼" / "FR ▼")
                        var languageAnchorBounds by remember { mutableStateOf<Rect?>(null) }
                        Box(
                            modifier = Modifier.onGloballyPositioned {
                                languageAnchorBounds = it.boundsInWindow()
                            }
                        ) {
                            Surface(
                                onClick = { languageMenuExpanded = true },
                                shape = RoundedCornerShape(50),
                                color = NavyPrimaryDark.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_language_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.ARABIC) "العربية" else "FR",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = strings.languageSection,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            val languageOptions = remember(strings) {
                                listOf(
                                    DropdownOption(
                                        value = AppLanguage.ARABIC,
                                        label = strings.languageArabicLabel,
                                        testTag = "home_lang_arabic"
                                    ),
                                    DropdownOption(
                                        value = AppLanguage.FRENCH,
                                        label = strings.languageFrenchLabel,
                                        testTag = "home_lang_french"
                                    )
                                )
                            }
                            DownwardDropdownPopup(
                                expanded = languageMenuExpanded,
                                options = languageOptions,
                                selectedValue = language,
                                onDismissRequest = { languageMenuExpanded = false },
                                onOptionSelected = onToggleLanguage,
                                anchorBoundsInWindow = languageAnchorBounds,
                                menuTestTag = "home_language_dropdown_menu",
                                horizontalAlignment = DropdownHorizontalAlignment.AnchorEnd,
                                itemTextStyle = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.widthIn(min = 176.dp, max = 236.dp)
                            )
                        }

                        // Notifications Bell with Badge
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (isNarrowHeader) 36.dp else 40.dp)
                                .testTag("home_notifications_button")
                        ) {
                            if (unreadNotificationsCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = Color(0xFFE53935), contentColor = Color.White) {
                                            Text(unreadNotificationsCount.toString())
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = strings.notificationsTitle,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = strings.notificationsTitle,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Profile Button
                        IconButton(
                            onClick = onOpenAccount,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (isNarrowHeader) 36.dp else 40.dp)
                                .testTag("home_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = strings.navAccount,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Centered Slogans ("كل البضائع. كل الطرق." + "Toutes les marchandises. Toutes les routes.")
                Text(
                    text = if (activeUser.fullName.isNotBlank()) {
                        "${strings.welcomeGreetingPrefix} ${activeUser.fullName} — ${strings.slogan}"
                    } else {
                        "كل البضائع. كل الطرق."
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Toutes les marchandises. Toutes les routes.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OrangeAccent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private object OffsetHelper {
    fun topRight(w: Float, h: Float) = androidx.compose.ui.geometry.Offset(w * 0.85f, -h * 0.1f)
    fun midBottom(w: Float, h: Float) = androidx.compose.ui.geometry.Offset(w * 0.45f, h * 1.1f)
}

@Composable
private fun Hero3DActionCard(
    title: String,
    subtitle: String,
    gradientColors: List<Color>,
    bevelColor: Color,
    shadowColor: Color,
    testTag: String,
    onClick: () -> Unit,
    art: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedActionCard(
        onClick = onClick,
        gradientColors = gradientColors,
        bevelColor = bevelColor,
        shadowColor = shadowColor,
        contentColor = Color.White,
        cornerRadius = 20.dp,
        restingElevation = 8.dp,
        minHeight = 146.dp,
        topHighlightAlpha = 0.45f,
        borderColor = Color.White.copy(alpha = 0.28f),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            art()

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.26f),
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.96f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = bevelColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Pill3DSearchButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animSpecDp = tween<Dp>(durationMillis = 150, easing = FastOutSlowInEasing)

    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "pill_search_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 8.dp,
        animationSpec = animSpecDp,
        label = "pill_search_shadow"
    )
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .graphicsLayer { translationY = offsetY.toPx() }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = NavyShadowTint.copy(alpha = 0.42f),
                spotColor = NavyShadowTint.copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(NavyBevelDark, shape)
            .padding(bottom = if (isPressed) 0.5.dp else 2.5.dp)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom)))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SeeAllPill3DButton(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = OrangeContainer,
        border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = Modifier.defaultMinSize(minHeight = 38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = OnOrangeContainer,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = OnOrangeContainer,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun QuickOpportunityPillTab(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "quick_tab_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = when {
            isPressed -> 1.5.dp
            selected -> 6.dp
            else -> 3.dp
        },
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "quick_tab_shadow"
    )
    val shape = RoundedCornerShape(50)
    val gradient = if (selected) {
        listOf(OrangeGradientTop, OrangeGradientMid, OrangeGradientBottom)
    } else {
        listOf(Color(0xFFF6F9FF), Color(0xFFE7EFFC))
    }
    val contentColor = if (selected) Color.White else NavyPrimaryDark
    val shadowColor = if (selected) OrangeShadowTint else NavyShadowTint

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { translationY = offsetY.toPx() }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor.copy(alpha = if (selected) 0.38f else 0.18f),
                spotColor = shadowColor.copy(alpha = if (selected) 0.46f else 0.22f)
            )
            .clip(shape)
            .background(if (selected) OrangeBevelDark else SurfaceBevelEdge, shape)
            .padding(bottom = if (isPressed) 0.5.dp else 2.dp)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.28f) else NavyPrimary.copy(alpha = 0.20f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 46.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(gradient))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeTruckOpportunityCard(
    listing: TruckListing,
    language: AppLanguage,
    strings: AppStrings,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Elevated3DCard(
        onClick = onDetailsClick,
        cornerRadius = 20.dp,
        restingElevation = 5.dp,
        borderColor = NavyPrimary.copy(alpha = 0.26f),
        borderWidth = 1.2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("truck_card_${listing.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TruckListingThumbnailArt()

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = listing.departureCity.displayName(language),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = listing.destinationCity.displayName(language),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Scale,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${strings.capacityPrefix} ${formatTons(listing.availableCapacityTons, strings)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${strings.tripDatePrefix} ${formatFreightDate(listing.travelDateIso, language, strings)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = NavyPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SuccessGreenContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.availableTruckPill,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SuccessGreen,
                                maxLines = 1
                            )
                        }
                    }

                    PriceTag(
                        amountMad = listing.askingPriceMad,
                        isNegotiable = listing.isPriceNegotiable,
                        strings = strings
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TactileSecondaryButton(
                        text = strings.detailsButton,
                        onClick = onDetailsClick,
                        minHeight = 48.dp,
                        cornerRadius = 50.dp
                    )
                    NavyCall3DButton(
                        text = strings.callShortButton,
                        onClick = onCallClick,
                        modifier = Modifier.testTag("call_truck_${listing.id}")
                    )
                    WhatsApp3DButton(
                        text = strings.whatsappShortButton,
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        onClick = onWhatsAppClick,
                        minHeight = 48.dp,
                        cornerRadius = 50.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("whatsapp_truck_${listing.id}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCargoOpportunityCard(
    request: CargoRequest,
    language: AppLanguage,
    strings: AppStrings,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Elevated3DCard(
        onClick = onDetailsClick,
        cornerRadius = 20.dp,
        restingElevation = 5.dp,
        borderColor = OrangeAccent.copy(alpha = 0.55f),
        borderWidth = 1.2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("cargo_card_${request.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CargoListingThumbnailArt()

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = request.pickupCity.displayName(language),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = request.destinationCity.displayName(language),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Scale,
                            contentDescription = null,
                            tint = OnOrangeContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${strings.weightPrefix} ${formatWeight(request.weightValue, request.weightUnit, strings)} • ${strings.cargoTypeName(request.cargoType)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = NavyPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${strings.pickupDatePrefix} ${formatFreightDate(request.preferredPickupDateIso, language, strings)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = NavyPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = OrangeContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = OnOrangeContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.cargoAvailablePill,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnOrangeContainer,
                                maxLines = 1
                            )
                        }
                    }

                    PriceTag(
                        amountMad = request.budgetMad,
                        isNegotiable = request.isPriceNegotiable,
                        strings = strings
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TactileSecondaryButton(
                        text = strings.detailsButton,
                        onClick = onDetailsClick,
                        minHeight = 48.dp,
                        cornerRadius = 50.dp
                    )
                    NavyCall3DButton(
                        text = strings.callShortButton,
                        onClick = onCallClick,
                        modifier = Modifier.testTag("call_cargo_${request.id}")
                    )
                    WhatsApp3DButton(
                        text = strings.whatsappShortButton,
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        onClick = onWhatsAppClick,
                        minHeight = 48.dp,
                        cornerRadius = 50.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("whatsapp_cargo_${request.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun NavyCall3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "call_btn_offset"
    )
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { translationY = offsetY.toPx() }
            .shadow(
                elevation = if (isPressed) 1.5.dp else 5.dp,
                shape = shape,
                clip = false,
                ambientColor = NavyShadowTint.copy(alpha = 0.36f),
                spotColor = NavyShadowTint.copy(alpha = 0.44f)
            )
            .clip(shape)
            .background(NavyBevelDark, shape)
            .padding(bottom = if (isPressed) 0.5.dp else 2.dp)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
        ) {
            Row(
                modifier = Modifier
                    .background(Brush.verticalGradient(listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom)))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DistinctSubgroupHeader(
    icon: ImageVector,
    title: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = containerColor
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
