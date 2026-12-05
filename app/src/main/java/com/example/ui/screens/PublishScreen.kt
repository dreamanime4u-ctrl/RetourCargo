package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.SwapVert
import com.example.data.remote.friendlyFirestoreErrorMessage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppFeatureFlags
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.MoroccanCity
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.model.WeightUnit
import com.example.data.sample.MoroccanCitiesData
import com.example.data.sample.SampleListingsData
import com.example.domain.ListingValidator
import com.example.domain.ValidationError
import com.example.ui.components.AuthSessionErrorBanner
import com.example.ui.components.PhoneVerificationSection
import com.example.ui.components.normalizeMoroccanPhoneNumber
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.ui.components.CityDropdownField
import com.example.ui.components.DropdownOption
import com.example.ui.components.Elevated3DCard
import com.example.ui.components.FreightDatePickerField
import com.example.ui.components.Primary3DButton
import com.example.ui.components.RetourCargoDropdownField
import com.example.ui.components.Tactile3DChip
import com.example.ui.components.Tactile3DIconButton
import com.example.ui.components.TactileSecondaryButton
import com.example.ui.localization.AppStrings
import com.example.ui.theme.OrangeGradientBottom
import com.example.ui.theme.OrangeGradientMid
import com.example.ui.theme.OrangeGradientTop
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.OrangeShadowTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import kotlinx.coroutines.launch

private fun normalizeAcceptedCargoTypes(types: Set<CargoType>): Set<CargoType> =
    when {
        CargoType.PALLETS in types -> setOf(CargoType.PALLETS) + (types - CargoType.GENERAL)
        CargoType.GENERAL in types -> types - CargoType.PALLETS
        else -> types
    }

private fun updateAcceptedCargoTypes(
    current: Set<CargoType>,
    selectedType: CargoType,
    wasSelected: Boolean
): Set<CargoType> {
    val updated = if (wasSelected) current - selectedType else current + selectedType
    return when {
        !wasSelected && selectedType == CargoType.PALLETS -> updated - CargoType.GENERAL
        !wasSelected && selectedType == CargoType.GENERAL -> updated - CargoType.PALLETS
        else -> updated
    }
}

private enum class PublishMode { DRIVER_TRUCK, CARGO_OWNER }

@Composable
private fun PublishSectionHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = BrandOrange,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishScreen(
    activeUser: UserAccount,
    availableCities: List<MoroccanCity>,
    language: AppLanguage,
    preferredIsCargo: Boolean?,
    editingTruck: TruckListing?,
    editingCargo: CargoRequest?,
    strings: AppStrings,
    onAddCustomCity: (MoroccanCity) -> Unit,
    onCancelEdit: () -> Unit,
    onPublishOrUpdateTruck: suspend (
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
        phoneNumber: String,
        customTruckType: String,
        customAcceptedCargoType: String,
        departureTime: String
    ) -> Result<Unit>,
    onPublishOrUpdateCargo: suspend (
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
        phoneNumber: String,
        customCargoType: String
    ) -> Result<Unit>,
    onNavigateToMyListings: () -> Unit,
    authErrorMessage: String? = null,
    isRetryingAuth: Boolean = false,
    onRetryAuth: () -> Unit = {},
    onFallbackGoogleSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val isEditing = editingTruck != null || editingCargo != null

    var mode by remember(preferredIsCargo, editingTruck, editingCargo, activeUser.role) {
        mutableStateOf(
            when {
                editingCargo != null -> PublishMode.CARGO_OWNER
                editingTruck != null -> PublishMode.DRIVER_TRUCK
                preferredIsCargo == true -> PublishMode.CARGO_OWNER
                preferredIsCargo == false -> PublishMode.DRIVER_TRUCK
                activeUser.role == UserRole.CARGO_OWNER -> PublishMode.CARGO_OWNER
                else -> PublishMode.DRIVER_TRUCK
            }
        )
    }

    var departureCity by remember(editingTruck, editingCargo) {
        mutableStateOf(editingTruck?.departureCity ?: editingCargo?.pickupCity ?: activeUser.homeCity)
    }
    var destinationCity by remember(editingTruck, editingCargo) {
        mutableStateOf(editingTruck?.destinationCity ?: editingCargo?.destinationCity)
    }
    var destinationResetWarning by remember { mutableStateOf(false) }
    val destinationOptions = remember(departureCity, availableCities) {
        MoroccanCitiesData.destinationOptionsFor(departureCity, availableCities)
    }

    // Dates
    var travelOrPickupDateIso by remember(editingTruck, editingCargo) {
        mutableStateOf(
            editingTruck?.travelDateIso
                ?: editingCargo?.preferredPickupDateIso
                ?: SampleListingsData.dateOffsetIso(0)
        )
    }
    var deliveryDateIso by remember(editingCargo) {
        mutableStateOf(editingCargo?.preferredDeliveryDateIso ?: SampleListingsData.dateOffsetIso(1))
    }

    // Truck fields
    var truckType by remember(editingTruck) {
        mutableStateOf(editingTruck?.truckType ?: TruckType.MEDIUM_TRUCK)
    }
    var customTruckTypeText by remember(editingTruck) {
        mutableStateOf(editingTruck?.customTruckType ?: "")
    }
    var capacityText by remember(editingTruck) {
        mutableStateOf(editingTruck?.availableCapacityTons?.toString() ?: "")
    }
    var acceptedCargoTypes by remember(editingTruck) {
        mutableStateOf(editingTruck?.acceptedCargoTypes?.let(::normalizeAcceptedCargoTypes) ?: setOf(CargoType.PALLETS))
    }
    var customAcceptedCargoTypeText by remember(editingTruck) {
        mutableStateOf(editingTruck?.customAcceptedCargoType ?: "")
    }
    var departureTimeText by remember(editingTruck) {
        mutableStateOf(editingTruck?.departureTime ?: "")
    }
    var availableSpaceText by remember(editingTruck) {
        mutableStateOf(editingTruck?.availableSpaceDescription ?: "")
    }
    var additionalInfoText by remember(editingTruck) {
        mutableStateOf(editingTruck?.additionalInfo(language) ?: "")
    }

    // Cargo fields
    var cargoType by remember(editingCargo) {
        mutableStateOf(editingCargo?.cargoType ?: CargoType.PALLETS)
    }
    var customCargoTypeText by remember(editingCargo) {
        mutableStateOf(editingCargo?.customCargoType ?: "")
    }
    var cargoDescriptionText by remember(editingCargo) {
        mutableStateOf(editingCargo?.cargoDescription(language) ?: "")
    }
    var weightUnit by remember(editingCargo) {
        mutableStateOf(editingCargo?.weightUnit ?: WeightUnit.TONS)
    }
    var weightText by remember(editingCargo) {
        mutableStateOf(editingCargo?.weightValue?.toString() ?: "")
    }
    var dimensionsText by remember(editingCargo) {
        mutableStateOf(editingCargo?.dimensionsOrVolume ?: "")
    }

    // Price & Contact
    var priceOrBudgetText by remember(editingTruck, editingCargo) {
        mutableStateOf((editingTruck?.askingPriceMad ?: editingCargo?.budgetMad)?.toString() ?: "")
    }
    var isNegotiable by remember(editingTruck, editingCargo) {
        mutableStateOf(editingTruck?.isPriceNegotiable ?: editingCargo?.isPriceNegotiable ?: true)
    }
    var contactName by remember(editingTruck, editingCargo) {
        mutableStateOf(editingTruck?.driverName ?: editingCargo?.ownerName ?: activeUser.fullName)
    }
    var companyName by remember(editingTruck, editingCargo) {
        mutableStateOf(editingTruck?.companyName ?: editingCargo?.companyName ?: activeUser.companyName)
    }
    var phoneNumber by remember(editingTruck, editingCargo) {
        mutableStateOf(
            (editingTruck?.phoneNumber ?: editingCargo?.phoneNumber ?: activeUser.phoneNumber)
                .let { saved ->
                    val digits = saved.filter(Char::isDigit)
                    when {
                        digits.startsWith("00212") && digits.length == 14 -> "0${digits.drop(5)}"
                        digits.startsWith("212") && digits.length == 12 -> "0${digits.drop(3)}"
                        digits.length == 10 && digits.startsWith("0") -> digits
                        else -> digits.take(10)
                    }
                }
        )
    }
    val signedInPhone = remember { runCatching { Firebase.auth.currentUser?.phoneNumber }.getOrNull().orEmpty() }
    var verifiedPhoneNumber by remember { mutableStateOf(signedInPhone) }
    val phoneIsVerified = normalizeMoroccanPhoneNumber(phoneNumber) != null &&
        normalizeMoroccanPhoneNumber(phoneNumber) == normalizeMoroccanPhoneNumber(verifiedPhoneNumber)

    LaunchedEffect(activeUser) {
        if (!isEditing) {
            if (contactName.isBlank() && activeUser.fullName.isNotBlank()) contactName = activeUser.fullName
            if (companyName.isBlank() && activeUser.companyName.isNotBlank()) companyName = activeUser.companyName
            if (phoneNumber.isBlank() && activeUser.phoneNumber.isNotBlank()) phoneNumber = activeUser.phoneNumber
            if (departureCity == null && activeUser.homeCity != null) departureCity = activeUser.homeCity
        }
    }

    var errors by remember { mutableStateOf<Map<String, ValidationError>>(emptyMap()) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var submitErrorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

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
                        text = if (isEditing) strings.editListingTitle else strings.publishTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isEditing) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = onCancelEdit) {
                            Text(strings.cancelEditButton, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Text(
                    text = strings.publishSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!isEditing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val modeShape = RoundedCornerShape(16.dp)
                        Surface(
                            onClick = {
                                mode = PublishMode.DRIVER_TRUCK
                                errors = emptyMap()
                                successMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .shadow(7.dp, modeShape)
                                .clip(modeShape)
                                .background(
                                    Brush.verticalGradient(
                                        if (mode == PublishMode.DRIVER_TRUCK)
                                            listOf(Color(0xFF398BFA), Color(0xFF0756C9), Color(0xFF063D91))
                                        else
                                            listOf(Color(0xFFFFFFFF), Color(0xFFEAF2FF), Color(0xFFDCE9FC))
                                    )
                                )
                                .testTag("publish_mode_driver"),
                            shape = modeShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (mode == PublishMode.DRIVER_TRUCK) Color(0xFF8FC2FF) else Color(0xFFCBD9EC)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = if (mode == PublishMode.DRIVER_TRUCK) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = strings.roleTruckOffer,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (mode == PublishMode.DRIVER_TRUCK) Color.White else MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                mode = PublishMode.CARGO_OWNER
                                errors = emptyMap()
                                successMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .shadow(7.dp, modeShape)
                                .clip(modeShape)
                                .background(
                                    Brush.verticalGradient(
                                        if (mode == PublishMode.CARGO_OWNER)
                                            listOf(Color(0xFF398BFA), Color(0xFF0756C9), Color(0xFF063D91))
                                        else
                                            listOf(Color(0xFFFFFFFF), Color(0xFFEAF2FF), Color(0xFFDCE9FC))
                                    )
                                )
                                .testTag("publish_mode_cargo"),
                            shape = modeShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (mode == PublishMode.CARGO_OWNER) Color(0xFF8FC2FF) else Color(0xFFCBD9EC)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = if (mode == PublishMode.CARGO_OWNER) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = strings.roleCargoRequest,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (mode == PublishMode.CARGO_OWNER) Color.White else MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!authErrorMessage.isNullOrBlank()) {
                AuthSessionErrorBanner(
                    message = authErrorMessage,
                    retryLabel = strings.retryButton,
                    googleSignInLabel = strings.googleSignInFallbackButton,
                    isRetrying = isRetryingAuth,
                    onRetry = onRetryAuth,
                    onGoogleSignIn = onFallbackGoogleSignIn
                )
            }
            AnimatedVisibility(visible = submitErrorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = submitErrorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            AnimatedVisibility(visible = successMessage != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SuccessGreenContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                            Text(
                                text = successMessage ?: "",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SuccessGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        TactileSecondaryButton(
                            text = strings.viewMyListings,
                            onClick = onNavigateToMyListings,
                            minHeight = 48.dp,
                            modifier = Modifier.testTag("publish_view_my_listings_button")
                        )
                    }
                }
            }

            // Route & Dates Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PublishSectionHeading(
                        title = if (language == AppLanguage.ARABIC) "1. المسار والموعد" else "1. Route & date"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CityDropdownField(
                                label = if (mode == PublishMode.DRIVER_TRUCK) strings.currentCityLabel else strings.pickupCityLabel,
                                selectedCity = departureCity,
                                cities = availableCities,
                                placeholder = if (language == AppLanguage.ARABIC) "اختر مدينة الانطلاق" else strings.selectCityHint,
                                language = language,
                                compact = true,
                                dropdownTitle = if (mode == PublishMode.DRIVER_TRUCK) strings.chooseDepartureCityTitle else strings.pickupCityLabel,
                                searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                emptySearchText = strings.noCitiesFoundText,
                                errorText = strings.validationMessage(errors["departure"]),
                                testTag = "publish_departure_city",
                                modifier = Modifier.weight(1f),
                                onCitySelected = { chosen ->
                                    val sameAsDest = MoroccanCitiesData.isSameCity(chosen, destinationCity)
                                    departureCity = chosen
                                    if (sameAsDest) {
                                        destinationCity = null
                                        destinationResetWarning = true
                                    } else {
                                        destinationResetWarning = false
                                    }
                                    errors = errors - "departure"
                                }
                            )
                            Tactile3DIconButton(
                                onClick = {
                                    val temp = departureCity
                                    departureCity = destinationCity
                                    destinationCity = temp
                                    destinationResetWarning = false
                                },
                                icon = Icons.Rounded.SwapVert,
                                contentDescription = strings.swapCitiesDesc,
                                gradientColors = listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface),
                                shadowColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                                iconTint = MaterialTheme.colorScheme.primary,
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                size = 36.dp,
                                modifier = Modifier.testTag("publish_swap_cities_button")
                            )
                            CityDropdownField(
                                label = strings.destinationCityLabel,
                                selectedCity = destinationCity,
                                cities = destinationOptions,
                                placeholder = if (language == AppLanguage.ARABIC) "اختر مدينة الوصول" else strings.selectCityHint,
                                language = language,
                                compact = true,
                                dropdownTitle = strings.chooseDestinationCityTitle,
                                searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                                emptySearchText = strings.noCitiesFoundText,
                                errorText = if (destinationResetWarning && destinationCity == null) {
                                    strings.destinationResetNotice
                                } else {
                                    strings.validationMessage(errors["destination"])
                                },
                                testTag = "publish_destination_city",
                                modifier = Modifier.weight(1f),
                                onCitySelected = { chosen ->
                                    destinationCity = chosen
                                    destinationResetWarning = false
                                    errors = errors - "destination"
                                }
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val todayIso = SampleListingsData.dateOffsetIso(0)
                        val tomorrowIso = SampleListingsData.dateOffsetIso(1)
                        Tactile3DChip(
                            text = if (language == AppLanguage.ARABIC) "اليوم" else "Today",
                            selected = travelOrPickupDateIso == todayIso,
                            onClick = {
                                travelOrPickupDateIso = todayIso
                                errors = errors - "date" - "pickupDate"
                            }
                        )
                        Tactile3DChip(
                            text = if (language == AppLanguage.ARABIC) "غداً" else "Tomorrow",
                            selected = travelOrPickupDateIso == tomorrowIso,
                            onClick = {
                                travelOrPickupDateIso = tomorrowIso
                                errors = errors - "date" - "pickupDate"
                            }
                        )
                    }

                    FreightDatePickerField(
                        label = if (travelOrPickupDateIso == SampleListingsData.dateOffsetIso(0) || travelOrPickupDateIso == SampleListingsData.dateOffsetIso(1)) {
                            if (mode == PublishMode.DRIVER_TRUCK) strings.travelDateLabel else strings.pickupDateLabel
                        } else {
                            if (language == AppLanguage.ARABIC) "تاريخ آخر" else "Another date"
                        },
                        selectedDateIso = travelOrPickupDateIso,
                        language = language,
                        strings = strings,
                        errorText = strings.validationMessage(errors["date"] ?: errors["pickupDate"]),
                        testTag = "publish_date_field",
                        onDateSelected = {
                            travelOrPickupDateIso = it
                            errors = errors - "date" - "pickupDate"
                        }
                    )

                    if (mode == PublishMode.DRIVER_TRUCK) {
                        OutlinedTextField(
                            value = departureTimeText,
                            onValueChange = { departureTimeText = it.filter { ch -> ch.isDigit() || ch == ':' }.take(5) },
                            label = { Text(if (language == AppLanguage.ARABIC) "وقت الانطلاق (اختياري)" else "Departure time (optional)") },
                            placeholder = { Text("08:30") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("publish_departure_time_input")
                        )
                    }

                    if (mode == PublishMode.CARGO_OWNER) {
                        FreightDatePickerField(
                            label = strings.deliveryDateLabel,
                            selectedDateIso = deliveryDateIso,
                            language = language,
                            strings = strings,
                            errorText = strings.validationMessage(errors["deliveryDate"]),
                            testTag = "publish_delivery_date_field",
                            onDateSelected = {
                                deliveryDateIso = it
                                errors = errors - "deliveryDate"
                            }
                        )
                    }
                }
            }

            // Specs Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PublishSectionHeading(
                        title = when (language) {
                            AppLanguage.ARABIC -> if (mode == PublishMode.DRIVER_TRUCK) {
                                "2. معلومات حول الشاحنة"
                            } else {
                                "2. معلومات حول البضاعة"
                            }
                            else -> if (mode == PublishMode.DRIVER_TRUCK) {
                                "2. Truck information"
                            } else {
                                "2. Cargo information"
                            }
                        }
                    )
                    if (mode == PublishMode.DRIVER_TRUCK) {
                        val truckOptions = remember(language, strings) {
                            TruckType.entries.map { DropdownOption(it, strings.truckTypeName(it)) }
                        }
                        RetourCargoDropdownField(
                            label = strings.truckTypeLabel,
                            selectedValue = truckType,
                            options = truckOptions,
                            onOptionSelected = {
                                truckType = it
                                errors = errors - "customTruckType"
                            },
                            leadingIcon = Icons.Rounded.LocalShipping,
                            testTag = "publish_truck_type_dropdown"
                        )

                        AnimatedVisibility(visible = truckType == TruckType.OTHER) {
                            OutlinedTextField(
                                value = customTruckTypeText,
                                onValueChange = {
                                    customTruckTypeText = it
                                    errors = errors - "customTruckType"
                                },
                                label = { Text(strings.customTruckTypeInputLabel) },
                                placeholder = { Text(strings.customTruckTypePlaceholder) },
                                isError = errors["customTruckType"] != null,
                                supportingText = errors["customTruckType"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("publish_custom_truck_type_input")
                            )
                        }

                        Text(
                            text = if (language == AppLanguage.ARABIC) "سعة الشاحنة (طن)" else "Truck capacity (tons)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("5", "10", "12", "20", "30").forEach { tons ->
                                Tactile3DChip(
                                    text = tons,
                                    selected = capacityText.replace(",", ".").toDoubleOrNull() == tons.toDouble(),
                                    onClick = {
                                        capacityText = tons
                                        errors = errors - "capacity"
                                    }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = capacityText,
                            onValueChange = {
                                capacityText = it
                                errors = errors - "capacity"
                            },
                            label = { Text(strings.availableCapacityInputLabel) },
                            suffix = { Text(strings.tonsUnit) },
                            isError = errors["capacity"] != null,
                            supportingText = errors["capacity"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_capacity_input")
                        )

                        Text(
                            text = strings.acceptedCargoTypesLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CargoType.entries.forEach { cType ->
                                val selected = cType in acceptedCargoTypes
                                Tactile3DChip(
                                    text = strings.cargoTypeName(cType),
                                    selected = selected,
                                    onClick = {
                                        acceptedCargoTypes = updateAcceptedCargoTypes(
                                            current = acceptedCargoTypes,
                                            selectedType = cType,
                                            wasSelected = selected
                                        )
                                        errors = errors - "acceptedCargo"
                                    }
                                )
                            }
                        }
                        AnimatedVisibility(visible = CargoType.OTHER in acceptedCargoTypes) {
                            OutlinedTextField(
                                value = customAcceptedCargoTypeText,
                                onValueChange = {
                                    customAcceptedCargoTypeText = it
                                    errors = errors - "customAcceptedCargoType"
                                },
                                label = { Text(if (language == AppLanguage.ARABIC) "نوع البضاعة الأخرى ووصفها" else "Other accepted cargo and description") },
                                placeholder = { Text(if (language == AppLanguage.ARABIC) "اكتب نوع البضاعة التي تقبل نقلها مع وصف مختصر" else "Describe the other cargo you can carry") },
                                isError = errors["customAcceptedCargoType"] != null,
                                supportingText = errors["customAcceptedCargoType"]?.let { { Text(strings.validationMessage(it) ?: if (language == AppLanguage.ARABIC) "هذا الحقل مطلوب" else "This field is required") } },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("publish_custom_accepted_cargo_input")
                            )
                        }
                        errors["acceptedCargo"]?.let { err ->
                            Text(
                                text = strings.validationMessage(err) ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedTextField(
                            value = availableSpaceText,
                            onValueChange = {
                                availableSpaceText = it
                                errors = errors - "space"
                            },
                            label = { Text(if (language == AppLanguage.ARABIC) "المساحة المتاحة (اختياري)" else "Available space (optional)") },
                            placeholder = { Text(strings.availableSpacePlaceholder) },
                            isError = errors["space"] != null,
                            supportingText = errors["space"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_space_input")
                        )

                    } else {
                        val cargoOptions = remember(language, strings) {
                            CargoType.entries.map { DropdownOption(it, strings.cargoTypeName(it)) }
                        }
                        RetourCargoDropdownField(
                            label = strings.cargoTypeLabel,
                            selectedValue = cargoType,
                            options = cargoOptions,
                            onOptionSelected = {
                                cargoType = it
                                errors = errors - "customCargoType"
                            },
                            leadingIcon = Icons.Rounded.Inventory2,
                            testTag = "publish_cargo_type_dropdown"
                        )

                        AnimatedVisibility(visible = cargoType == CargoType.OTHER) {
                            OutlinedTextField(
                                value = customCargoTypeText,
                                onValueChange = {
                                    customCargoTypeText = it
                                    errors = errors - "customCargoType"
                                },
                                label = { Text(strings.customCargoTypeInputLabel) },
                                placeholder = { Text(strings.customCargoTypePlaceholder) },
                                isError = errors["customCargoType"] != null,
                                supportingText = errors["customCargoType"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("publish_custom_cargo_type_input")
                            )
                        }

                        OutlinedTextField(
                            value = cargoDescriptionText,
                            onValueChange = {
                                cargoDescriptionText = it
                                errors = errors - "description"
                            },
                            label = {
                                Text(
                                    when (language) {
                                        AppLanguage.ARABIC -> "وصف البضاعة (اختياري)"
                                        AppLanguage.FRENCH -> "Description de la marchandise (facultatif)"
                                        else -> "Cargo description (optional)"
                                    }
                                )
                            },
                            placeholder = { Text(strings.cargoDescriptionExample(cargoType)) },
                            isError = errors["description"] != null,
                            supportingText = errors["description"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_description_input")
                        )

                        // Weight + Unit Toggle (KG or Tons)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.weightUnitLabel,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Tactile3DChip(
                                text = strings.tonsUnit,
                                selected = weightUnit == WeightUnit.TONS,
                                onClick = { weightUnit = WeightUnit.TONS },
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Tactile3DChip(
                                text = strings.kgUnit,
                                selected = weightUnit == WeightUnit.KG,
                                onClick = { weightUnit = WeightUnit.KG },
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }

                        OutlinedTextField(
                            value = weightText,
                            onValueChange = {
                                weightText = it
                                errors = errors - "weight"
                            },
                            label = { Text(strings.cargoWeightInputLabel) },
                            suffix = { Text(strings.weightUnitName(weightUnit)) },
                            isError = errors["weight"] != null,
                            supportingText = errors["weight"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_weight_input")
                        )

                        OutlinedTextField(
                            value = dimensionsText,
                            onValueChange = { dimensionsText = it },
                            label = { Text(strings.dimensionsOptionalLabel) },
                            placeholder = { Text(strings.dimensionsPlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_dimensions_input")
                        )
                    }

                }
            }

            // Price & Notes Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PublishSectionHeading(
                        title = if (language == AppLanguage.ARABIC) "3. السعر والملاحظات" else "3. Price & notes"
                    )
                    // Optional notes / loading conditions
                    if (mode == PublishMode.DRIVER_TRUCK) {
                        OutlinedTextField(
                            value = additionalInfoText,
                            onValueChange = { additionalInfoText = it },
                            label = { Text(strings.additionalInfoInputLabel) },
                            placeholder = { Text(strings.additionalInfoPlaceholder) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Price / Budget + Negotiable Switch
                    OutlinedTextField(
                        value = priceOrBudgetText,
                        onValueChange = {
                            priceOrBudgetText = it.filter { ch -> ch.isDigit() }
                            errors = errors - "price"
                        },
                        label = {
                            Text(
                                if (mode == PublishMode.DRIVER_TRUCK) strings.priceOptionalLabel else strings.budgetOptionalLabel
                            )
                        },
                        suffix = { Text(strings.madUnit) },
                        isError = errors["price"] != null,
                        supportingText = errors["price"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_price_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.negotiableSwitchLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = isNegotiable,
                            onCheckedChange = {
                                isNegotiable = it
                                errors = errors - "price"
                            },
                            modifier = Modifier.testTag("publish_negotiable_switch")
                        )
                    }
                }
            }

            // Contact Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PublishSectionHeading(
                        title = if (language == AppLanguage.ARABIC) "4. معلومات التواصل" else "4. Contact information"
                    )
                    Text(
                        text = strings.contactLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.mandatoryContactHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = {
                            contactName = it
                            errors = errors - "name"
                        },
                        label = { Text(strings.contactNameLabel) },
                        isError = errors["name"] != null,
                        supportingText = errors["name"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_name_input")
                    )
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text(strings.companyOptionalLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it.filter(Char::isDigit).take(10)
                            errors = errors - "phone"
                        },
                        label = { Text(if (language == AppLanguage.ARABIC) "رقم الهاتف المغربي" else "Moroccan phone number") },
                        placeholder = { Text("06XXXXXXXX أو 07XXXXXXXX") },
                        isError = errors["phone"] != null,
                        supportingText = errors["phone"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_phone_input")
                    )
                    if (AppFeatureFlags.REQUIRE_PHONE_VERIFICATION) {
                    PhoneVerificationSection(
                        phoneNumber = phoneNumber,
                        language = language,
                        onVerified = { verified ->
                            verifiedPhoneNumber = verified
                        },
                        modifier = Modifier.testTag("publish_phone_verification")
                    )
                    }
                }
            }

        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.ARABIC) "اختر المسار · اليوم" else "Choose route · Today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            val btnLabel = when {
                mode == PublishMode.DRIVER_TRUCK && editingTruck != null -> strings.updateTruckButton
                mode == PublishMode.DRIVER_TRUCK -> strings.publishTruckButton
                editingCargo != null -> strings.updateCargoButton
                else -> strings.publishCargoButton
            }
            Primary3DButton(
                text = btnLabel,
                icon = Icons.Rounded.Publish,
                enabled = !isSubmitting,
                onClick = {
                    successMessage = null
                    submitErrorMessage = null
                    if (mode == PublishMode.DRIVER_TRUCK) {
                        val validation = ListingValidator.validateTruckListing(
                            departureCity = departureCity,
                            destinationCity = destinationCity,
                            travelDateIso = travelOrPickupDateIso,
                            capacityText = capacityText,
                            acceptedCargoTypes = acceptedCargoTypes,
                            availableSpace = availableSpaceText,
                            priceText = priceOrBudgetText,
                            isNegotiable = isNegotiable,
                            contactName = contactName,
                            phoneNumber = phoneNumber,
                            truckType = truckType,
                            customTruckType = customTruckTypeText
                        )
                        val truckErrors = validation.toMutableMap()
                        if (!ListingValidator.isValidPublishPhone(phoneNumber)) {
                            truckErrors["phone"] = ValidationError.INVALID_PHONE
                        }
                        if (CargoType.OTHER in acceptedCargoTypes && customAcceptedCargoTypeText.isBlank()) {
                            truckErrors["customAcceptedCargoType"] = ValidationError.REQUIRED_CUSTOM_CARGO_TYPE
                        }
                        errors = truckErrors
                        if (truckErrors.isEmpty()) {
                            if (AppFeatureFlags.REQUIRE_PHONE_VERIFICATION && !phoneIsVerified) {
                                submitErrorMessage = if (language == AppLanguage.ARABIC) {
                                    "يجب توثيق رقم الهاتف برسالة SMS قبل نشر الإعلان أو تعديله."
                                } else {
                                    "Verify this phone number by SMS before publishing or editing."
                                }
                            } else {
                            isSubmitting = true
                            coroutineScope.launch {
                                val res = onPublishOrUpdateTruck(
                                    editingTruck?.id,
                                    departureCity!!,
                                    destinationCity!!,
                                    travelOrPickupDateIso,
                                    truckType,
                                    capacityText.replace(",", ".").toDouble(),
                                    acceptedCargoTypes,
                                    availableSpaceText,
                                    priceOrBudgetText.toIntOrNull(),
                                    isNegotiable,
                                    additionalInfoText,
                                    contactName,
                                    companyName,
                                    normalizeMoroccanPhoneNumber(phoneNumber) ?: phoneNumber,
                                    if (truckType == TruckType.OTHER) customTruckTypeText else "",
                                    if (CargoType.OTHER in acceptedCargoTypes) customAcceptedCargoTypeText else "",
                                    departureTimeText
                                )
                                isSubmitting = false
                                res.onSuccess {
                                    successMessage = if (editingTruck != null) {
                                        strings.updateSuccessMsg
                                    } else {
                                        strings.publishSuccessTruck
                                    }
                                    if (editingTruck == null) {
                                        destinationCity = null
                                        capacityText = ""
                                        availableSpaceText = ""
                                        additionalInfoText = ""
                                        priceOrBudgetText = ""
                                        customTruckTypeText = ""
                                        customAcceptedCargoTypeText = ""
                                        departureTimeText = ""
                                    }
                                }.onFailure { err ->
                                    submitErrorMessage = friendlyFirestoreErrorMessage(err, strings)
                                }
                            }
                            }
                        }
                    } else {
                        val validation = ListingValidator.validateCargoRequest(
                            pickupCity = departureCity,
                            destinationCity = destinationCity,
                            cargoDescription = cargoDescriptionText,
                            weightText = weightText,
                            weightUnit = weightUnit,
                            pickupDateIso = travelOrPickupDateIso,
                            deliveryDateIso = deliveryDateIso,
                            budgetText = priceOrBudgetText,
                            isNegotiable = isNegotiable,
                            contactName = contactName,
                            phoneNumber = phoneNumber,
                            cargoType = cargoType,
                            customCargoType = customCargoTypeText
                        )
                        val cargoErrors = validation.toMutableMap()
                        if (!ListingValidator.isValidPublishPhone(phoneNumber)) {
                            cargoErrors["phone"] = ValidationError.INVALID_PHONE
                        }
                        errors = cargoErrors
                        if (cargoErrors.isEmpty()) {
                            if (AppFeatureFlags.REQUIRE_PHONE_VERIFICATION && !phoneIsVerified) {
                                submitErrorMessage = if (language == AppLanguage.ARABIC) {
                                    "يجب توثيق رقم الهاتف قبل نشر الإعلان أو تعديله."
                                } else {
                                    "Verify this phone number before publishing or editing."
                                }
                            } else {
                            isSubmitting = true
                            coroutineScope.launch {
                                val res = onPublishOrUpdateCargo(
                                    editingCargo?.id,
                                    departureCity!!,
                                    destinationCity!!,
                                    cargoType,
                                    cargoDescriptionText,
                                    weightText.replace(",", ".").toDouble(),
                                    weightUnit,
                                    dimensionsText,
                                    travelOrPickupDateIso,
                                    deliveryDateIso,
                                    priceOrBudgetText.toIntOrNull(),
                                    isNegotiable,
                                    contactName,
                                    companyName,
                                    normalizeMoroccanPhoneNumber(phoneNumber) ?: phoneNumber,
                                    if (cargoType == CargoType.OTHER) customCargoTypeText else ""
                                )
                                isSubmitting = false
                                res.onSuccess {
                                    successMessage = if (editingCargo != null) {
                                        strings.updateSuccessMsg
                                    } else {
                                        strings.publishSuccessCargo
                                    }
                                    if (editingCargo == null) {
                                        destinationCity = null
                                        cargoDescriptionText = ""
                                        weightText = ""
                                        dimensionsText = ""
                                        priceOrBudgetText = ""
                                        customCargoTypeText = ""
                                    }
                                }.onFailure { err ->
                                    submitErrorMessage = friendlyFirestoreErrorMessage(err, strings)
                                }
                            }
                            }
                        }
                    }
                },
                minHeight = 48.dp,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_submit_button")
            )
            }
        }
    }
}
