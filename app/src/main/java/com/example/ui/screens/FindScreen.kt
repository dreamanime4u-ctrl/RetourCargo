package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.DateFilterOption
import com.example.data.model.MoroccanCity
import com.example.data.model.ScoredCargoMatch
import com.example.data.model.ScoredTruckMatch
import com.example.data.model.SearchFilter
import com.example.data.model.SearchMode
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UiState
import com.example.data.sample.MoroccanCitiesData
import com.example.ui.components.CargoRequestCard
import com.example.ui.components.CityDropdownField
import com.example.ui.components.DropdownOption
import com.example.ui.components.Elevated3DCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FreightDatePickerDialog
import com.example.ui.components.LoadingStateView
import com.example.ui.components.Primary3DButton
import com.example.ui.components.RetourCargoDropdownField
import com.example.ui.components.Tactile3DChip
import com.example.ui.components.Tactile3DIconButton
import com.example.ui.components.TactileSecondaryButton
import com.example.ui.components.TruckListingCard
import com.example.ui.components.formatFreightDate
import com.example.ui.localization.AppStrings
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyShadowTint
import com.example.ui.theme.OrangeGradientBottom
import com.example.ui.theme.OrangeGradientMid
import com.example.ui.theme.OrangeGradientTop
import com.example.ui.theme.OrangeShadowTint
import com.example.ui.viewmodel.ListingsBundle

import com.example.ads.AdMobBannerCard
import com.example.data.model.ListingCategory
import com.example.ui.components.AuthSessionErrorBanner
import com.example.ui.components.DemoListingsBannerWithToggle
import com.example.ui.components.LoadMoreFooterButton
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SyncErrorBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FindScreen(
    listingsState: UiState<ListingsBundle>,
    availableCities: List<MoroccanCity>,
    favoriteIds: Set<String>,
    filter: SearchFilter,
    filteredTrucks: List<ScoredTruckMatch>,
    filteredCargo: List<ScoredCargoMatch>,
    language: AppLanguage,
    strings: AppStrings,
    isOnline: Boolean,
    showDemoListings: Boolean,
    hasMoreTrucks: Boolean,
    hasMoreCargo: Boolean,
    canRequestAds: Boolean,
    onRetry: () -> Unit,
    onModeChange: (SearchMode) -> Unit,
    onDepartureChange: (MoroccanCity?) -> Unit,
    onDestinationChange: (MoroccanCity?) -> Unit,
    onSwapCities: () -> Unit,
    onDateFilterChange: (DateFilterOption, String?) -> Unit,
    onTruckTypeChange: (TruckType?) -> Unit,
    onCargoTypeChange: (CargoType?) -> Unit,
    onCustomTruckTypeQueryChange: (String) -> Unit,
    onCustomCargoTypeQueryChange: (String) -> Unit,
    onMinCapacityChange: (Double?) -> Unit,
    onMaxWeightChange: (Double?) -> Unit,
    onPriceRangeChange: (Int?, Int?) -> Unit,
    onToggleReverseReturn: () -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleDemoListings: (Boolean) -> Unit,
    onLoadMoreTrucks: () -> Unit,
    onLoadMoreCargo: () -> Unit,
    onClearFilters: () -> Unit,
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
    currentUserId: String = "",
    syncErrorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var sortByLowestPrice by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(true) }
    var routeValidationAttempted by remember { mutableStateOf(false) }
    var destinationResetWarning by remember { mutableStateOf(false) }
    var swapCount by remember { mutableStateOf(0) }
    val destinationOptions = remember(filter.departureCity, availableCities) {
        MoroccanCitiesData.destinationOptionsFor(filter.departureCity, availableCities)
    }
    val swapRotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        label = "find_swap_rotation"
    )
    var tonnageInput by remember(filter.mode) {
        mutableStateOf(
            if (filter.mode == SearchMode.TRUCKS) {
                filter.minCapacityTons?.toString() ?: ""
            } else {
                filter.maxWeightTons?.toString() ?: ""
            }
        )
    }
    var minPriceInput by remember { mutableStateOf(filter.minPriceMad?.toString() ?: "") }
    var maxPriceInput by remember { mutableStateOf(filter.maxPriceMad?.toString() ?: "") }

    val visibleTrucks = remember(filteredTrucks, sortByLowestPrice) {
        if (sortByLowestPrice) filteredTrucks.sortedBy { it.listing.askingPriceMad ?: Int.MAX_VALUE } else filteredTrucks
    }
    val visibleCargo = remember(filteredCargo, sortByLowestPrice) {
        if (sortByLowestPrice) filteredCargo.sortedBy { it.request.budgetMad ?: Int.MAX_VALUE } else filteredCargo
    }

    val hasAnyFilter = filter.departureCity != null ||
        filter.destinationCity != null ||
        filter.dateFilter != DateFilterOption.ANY ||
        filter.truckType != null ||
        filter.cargoType != null ||
        filter.customTruckTypeQuery.isNotBlank() ||
        filter.customCargoTypeQuery.isNotBlank() ||
        filter.minCapacityTons != null ||
        filter.maxWeightTons != null ||
        filter.minPriceMad != null ||
        filter.maxPriceMad != null ||
        filter.favoritesOnly

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.searchScreenTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Tactile3DIconButton(
                        onClick = { filtersExpanded = !filtersExpanded },
                        icon = Icons.Rounded.FilterList,
                        contentDescription = strings.filtersTitle,
                        iconTint = if (filtersExpanded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("toggle_filters_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = filter.mode == SearchMode.TRUCKS,
                        onClick = { onModeChange(SearchMode.TRUCKS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primary,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = MaterialTheme.colorScheme.surface,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeBorderColor = MaterialTheme.colorScheme.primary,
                            inactiveBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        icon = {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("search_mode_trucks")
                    ) {
                        Text(
                            text = strings.modeTrucks,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = filter.mode == SearchMode.CARGO_REQUESTS,
                        onClick = { onModeChange(SearchMode.CARGO_REQUESTS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surface,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeBorderColor = MaterialTheme.colorScheme.secondary,
                            inactiveBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        icon = {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("search_mode_cargo")
                    ) {
                        Text(
                            text = strings.modeCargoRequests,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isOnline) {
                item {
                    OfflineStatusBanner(text = strings.offlineBannerMessage)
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
                        onGoogleSignIn = onFallbackGoogleSignIn
                    )
                }
            }
            if (isOnline && !syncErrorMessage.isNullOrBlank() && listingsState !is UiState.Error) {
                item {
                    SyncErrorBanner(
                        message = syncErrorMessage,
                        retryLabel = strings.retryButton,
                        onRetry = onRetry
                    )
                }
            }
            item {
                AnimatedVisibility(visible = filtersExpanded) {
                    Elevated3DCard(
                        cornerRadius = 18.dp,
                        restingElevation = 5.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.filtersTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasAnyFilter) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TactileSecondaryButton(
                                        text = strings.clearFilters,
                                        icon = Icons.Rounded.Clear,
                                        onClick = {
                                            tonnageInput = ""
                                            minPriceInput = ""
                                            maxPriceInput = ""
                                            onClearFilters()
                                        },
                                        minHeight = 40.dp,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.testTag("clear_all_filters_button")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CityDropdownField(
                                        label = strings.departureCityLabel,
                                        selectedCity = filter.departureCity,
                                        cities = availableCities,
                                        placeholder = strings.selectCityHint,
                                        language = language,
                                        dropdownTitle = strings.chooseDepartureCityTitle,
                                        searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                        emptySearchText = strings.noCitiesFoundText,
                                        errorText = if (routeValidationAttempted && filter.departureCity == null) {
                                            strings.errRequiredDeparture
                                        } else {
                                            null
                                        },
                                        allowClear = true,
                                        clearLabel = strings.clearCitySelection,
                                        onClear = {
                                            destinationResetWarning = false
                                            onDepartureChange(null)
                                        },
                                        testTag = "find_departure_city",
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                        onCitySelected = { chosen ->
                                            val sameAsDest = MoroccanCitiesData.isSameCity(chosen, filter.destinationCity)
                                            onDepartureChange(chosen)
                                            destinationResetWarning = sameAsDest
                                            if (filter.destinationCity != null && !sameAsDest) {
                                                routeValidationAttempted = false
                                            }
                                        }
                                    )
                                    CityDropdownField(
                                        label = strings.destinationCityLabel,
                                        selectedCity = filter.destinationCity,
                                        cities = destinationOptions,
                                        placeholder = strings.selectCityHint,
                                        language = language,
                                        dropdownTitle = strings.chooseDestinationCityTitle,
                                        searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                        emptySearchText = strings.noCitiesFoundText,
                                        errorText = when {
                                            destinationResetWarning && filter.destinationCity == null -> strings.destinationResetNotice
                                            routeValidationAttempted && filter.destinationCity == null -> strings.errRequiredDestination
                                            else -> null
                                        },
                                        allowClear = true,
                                        clearLabel = strings.clearCitySelection,
                                        onClear = {
                                            destinationResetWarning = false
                                            onDestinationChange(null)
                                        },
                                        testTag = "find_destination_city",
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                        onCitySelected = { chosen ->
                                            destinationResetWarning = false
                                            onDestinationChange(chosen)
                                            if (filter.departureCity != null) {
                                                routeValidationAttempted = false
                                            }
                                        }
                                    )
                                }
                                Tactile3DIconButton(
                                    onClick = {
                                        swapCount += 1
                                        destinationResetWarning = false
                                        onSwapCities()
                                    },
                                    icon = Icons.Rounded.SwapVert,
                                    contentDescription = strings.swapCitiesDesc,
                                    gradientColors = listOf(Color(0xFFF3F5F8), Color(0xFFE5E9EF), Color(0xFFD8DEE7)),
                                    shadowColor = NavyShadowTint,
                                    iconTint = NavyPrimary,
                                    borderColor = Color.White.copy(alpha = 0.25f),
                                    size = 48.dp,
                                    iconModifier = Modifier.rotate(swapRotation),
                                    modifier = Modifier.testTag("find_swap_cities_button")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Primary3DButton(
                                text = strings.searchButton,
                                icon = Icons.Rounded.Search,
                                minHeight = 46.dp,
                                onClick = {
                                    val canSearch = filter.departureCity != null &&
                                        filter.destinationCity != null &&
                                        !MoroccanCitiesData.isSameCity(filter.departureCity, filter.destinationCity)
                                    if (canSearch) {
                                        routeValidationAttempted = false
                                        destinationResetWarning = false
                                        filtersExpanded = false
                                    } else {
                                        routeValidationAttempted = true
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("find_route_search_button")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Reverse-route & Favorites toggles (wrapped cleanly so nothing clips on edges)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Tactile3DChip(
                                    text = strings.includeReverseReturnLabel,
                                    selected = filter.includeReverseReturn,
                                    accentOrange = false,
                                    onClick = onToggleReverseReturn
                                )
                                Tactile3DChip(
                                    text = strings.favoritesOnlyLabel,
                                    selected = filter.favoritesOnly,
                                    leadingIcon = Icons.Rounded.Bookmark,
                                    accentOrange = true,
                                    onClick = onToggleFavoritesOnly,
                                    modifier = Modifier.testTag("filter_favorites_only")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Date Filter Chips (wrapped cleanly for all screen widths)
                            Text(
                                text = strings.dateFilterLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Tactile3DChip(
                                    text = strings.dateAny,
                                    selected = filter.dateFilter == DateFilterOption.ANY,
                                    onClick = { onDateFilterChange(DateFilterOption.ANY, null) }
                                )
                                Tactile3DChip(
                                    text = strings.dateToday,
                                    selected = filter.dateFilter == DateFilterOption.TODAY,
                                    onClick = { onDateFilterChange(DateFilterOption.TODAY, null) }
                                )
                                Tactile3DChip(
                                    text = strings.dateTomorrow,
                                    selected = filter.dateFilter == DateFilterOption.TOMORROW,
                                    onClick = { onDateFilterChange(DateFilterOption.TOMORROW, null) }
                                )
                                val specificLabel = if (filter.dateFilter == DateFilterOption.SPECIFIC &&
                                    !filter.specificDateIso.isNullOrBlank()
                                ) {
                                    formatFreightDate(filter.specificDateIso, language, strings)
                                } else {
                                    strings.datePick
                                }
                                Tactile3DChip(
                                    text = specificLabel,
                                    selected = filter.dateFilter == DateFilterOption.SPECIFIC,
                                    onClick = { showDatePicker = true }
                                )
                            }

                            // Truck type vertical dropdown (in Trucks mode)
                            if (filter.mode == SearchMode.TRUCKS) {
                                Spacer(modifier = Modifier.height(12.dp))
                                val truckOptions = remember(language, strings) {
                                    listOf(DropdownOption<TruckType?>(null, strings.allTypes)) +
                                        TruckType.entries.map { DropdownOption<TruckType?>(it, strings.truckTypeName(it)) }
                                }
                                RetourCargoDropdownField(
                                    label = strings.truckTypeLabel,
                                    selectedValue = filter.truckType,
                                    options = truckOptions,
                                    onOptionSelected = { onTruckTypeChange(it) },
                                    leadingIcon = Icons.Rounded.LocalShipping,
                                    testTag = "find_truck_type_dropdown",
                                    isSelectedHighlight = filter.truckType != null
                                )

                                if (filter.truckType == TruckType.OTHER) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = filter.customTruckTypeQuery,
                                        onValueChange = onCustomTruckTypeQueryChange,
                                        label = { Text(strings.customTruckTypeSearchLabel) },
                                        placeholder = { Text(strings.customTruckTypeSearchPlaceholder) },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("find_custom_truck_type_input")
                                    )
                                }
                            }

                            // Cargo type vertical dropdown (works for BOTH trucks' accepted cargo and cargo requests)
                            Spacer(modifier = Modifier.height(10.dp))
                            val cargoOptions = remember(language, strings) {
                                listOf(DropdownOption<CargoType?>(null, strings.allTypes)) +
                                    CargoType.entries.map { DropdownOption<CargoType?>(it, strings.cargoTypeName(it)) }
                            }
                            RetourCargoDropdownField(
                                label = strings.cargoTypeLabel,
                                selectedValue = filter.cargoType,
                                options = cargoOptions,
                                onOptionSelected = { onCargoTypeChange(it) },
                                leadingIcon = Icons.Rounded.Inventory2,
                                testTag = "find_cargo_type_dropdown",
                                isSelectedHighlight = filter.cargoType != null
                            )

                            if (filter.mode == SearchMode.CARGO_REQUESTS && filter.cargoType == CargoType.OTHER) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = filter.customCargoTypeQuery,
                                    onValueChange = onCustomCargoTypeQueryChange,
                                    label = { Text(strings.customCargoTypeSearchLabel) },
                                    placeholder = { Text(strings.customCargoTypeSearchPlaceholder) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("find_custom_cargo_type_input")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Capacity / Weight numeric filter
                            OutlinedTextField(
                                value = tonnageInput,
                                onValueChange = { raw ->
                                    tonnageInput = raw
                                    val parsed = raw.replace(",", ".").toDoubleOrNull()
                                    if (filter.mode == SearchMode.TRUCKS) {
                                        onMinCapacityChange(parsed)
                                    } else {
                                        onMaxWeightChange(parsed)
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (filter.mode == SearchMode.TRUCKS) {
                                            strings.minCapacityLabel
                                        } else {
                                            strings.maxWeightLabel
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                suffix = { Text(strings.tonsUnit) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("find_tonnage_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Price range inputs (responsive side-by-side or stacked on narrow screens)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 280.dp) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = minPriceInput,
                                            onValueChange = { raw ->
                                                val clean = raw.filter { it.isDigit() }
                                                minPriceInput = clean
                                                onPriceRangeChange(clean.toIntOrNull(), maxPriceInput.toIntOrNull())
                                            },
                                            label = { Text(strings.minPriceLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            suffix = { Text(strings.madUnit) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = maxPriceInput,
                                            onValueChange = { raw ->
                                                val clean = raw.filter { it.isDigit() }
                                                maxPriceInput = clean
                                                onPriceRangeChange(minPriceInput.toIntOrNull(), clean.toIntOrNull())
                                            },
                                            label = { Text(strings.maxPriceLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            suffix = { Text(strings.madUnit) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = minPriceInput,
                                            onValueChange = { raw ->
                                                val clean = raw.filter { it.isDigit() }
                                                minPriceInput = clean
                                                onPriceRangeChange(clean.toIntOrNull(), maxPriceInput.toIntOrNull())
                                            },
                                            label = { Text(strings.minPriceLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            suffix = { Text(strings.madUnit) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = maxPriceInput,
                                            onValueChange = { raw ->
                                                val clean = raw.filter { it.isDigit() }
                                                maxPriceInput = clean
                                                onPriceRangeChange(minPriceInput.toIntOrNull(), clean.toIntOrNull())
                                            },
                                            label = { Text(strings.maxPriceLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            suffix = { Text(strings.madUnit) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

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
                            onRetry = onRetry
                        )
                    }
                }
                is UiState.Success -> {
                    val resultCount = if (filter.mode == SearchMode.TRUCKS) filteredTrucks.size else filteredCargo.size
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.resultsCountFormat} $resultCount",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                            )
                            TactileSecondaryButton(
                                text = if (sortByLowestPrice) {
                                    if (language == AppLanguage.ARABIC) "الأقل سعراً" else "Lowest price"
                                } else {
                                    if (language == AppLanguage.ARABIC) "الأنسب" else "Recommended"
                                },
                                onClick = { sortByLowestPrice = !sortByLowestPrice },
                                minHeight = 38.dp,
                                cornerRadius = 10.dp,
                                modifier = Modifier.testTag("find_sort_results_button")
                            )
                        }
                    }

                    if (filter.mode == SearchMode.TRUCKS) {
                        if (visibleTrucks.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = strings.emptySearchTitle,
                                    subtitle = strings.emptySearchSubtitle,
                                    actionLabel = strings.resetAndShowAll,
                                    onAction = {
                                        tonnageInput = ""
                                        minPriceInput = ""
                                        maxPriceInput = ""
                                        onClearFilters()
                                    }
                                )
                            }
                        } else {
                            items(visibleTrucks, key = { it.listing.id }) { scored ->
                                TruckListingCard(
                                    listing = scored.listing,
                                    language = language,
                                    strings = strings,
                                    isFavorite = scored.listing.id in favoriteIds,
                                    isOwnListing = scored.listing.ownerId.isNotBlank() && scored.listing.ownerId == currentUserId,
                                    matchQuality = scored.quality,
                                    onToggleFavorite = { onToggleFavorite(scored.listing.id, ListingCategory.TRUCK) },
                                    onCallClick = { onCallPhone(scored.listing.phoneNumber) },
                                    onWhatsAppClick = { onWhatsAppPhone(scored.listing.phoneNumber) },
                                    onDetailsClick = { onOpenTruckDetail(scored.listing) }
                                )
                            }
                            if (hasMoreTrucks) {
                                item {
                                    LoadMoreFooterButton(
                                        text = strings.loadMoreButton,
                                        onClick = onLoadMoreTrucks
                                    )
                                }
                            }
                        }
                    } else {
                        if (visibleCargo.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = strings.emptySearchTitle,
                                    subtitle = strings.emptySearchSubtitle,
                                    actionLabel = strings.resetAndShowAll,
                                    onAction = {
                                        tonnageInput = ""
                                        minPriceInput = ""
                                        maxPriceInput = ""
                                        onClearFilters()
                                    }
                                )
                            }
                        } else {
                            items(visibleCargo, key = { it.request.id }) { scored ->
                                CargoRequestCard(
                                    request = scored.request,
                                    language = language,
                                    strings = strings,
                                    isFavorite = scored.request.id in favoriteIds,
                                    isOwnListing = scored.request.ownerId.isNotBlank() && scored.request.ownerId == currentUserId,
                                    matchQuality = scored.quality,
                                    onToggleFavorite = { onToggleFavorite(scored.request.id, ListingCategory.CARGO) },
                                    onCallClick = { onCallPhone(scored.request.phoneNumber) },
                                    onWhatsAppClick = { onWhatsAppPhone(scored.request.phoneNumber) },
                                    onDetailsClick = { onOpenCargoDetail(scored.request) }
                                )
                            }
                            if (hasMoreCargo) {
                                item {
                                    LoadMoreFooterButton(
                                        text = strings.loadMoreButton,
                                        onClick = onLoadMoreCargo
                                    )
                                }
                            }
                        }
                    }

                    item {
                        DemoListingsBannerWithToggle(
                            bannerText = strings.sampleDataBanner,
                            toggleLabel = strings.demoPreviewToggleLabel,
                            showDemoListings = showDemoListings,
                            onToggle = onToggleDemoListings
                        )
                    }

                    item {
                        AdMobBannerCard(
                            disclosureLabel = strings.adDisclosureLabel,
                            canRequestAds = canRequestAds
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        FreightDatePickerDialog(
            strings = strings,
            onDateSelected = { iso ->
                onDateFilterChange(DateFilterOption.SPECIFIC, iso)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}
