package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.ListingStatus
import com.example.data.model.MatchQuality
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.ui.localization.AppStrings
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDark
import com.example.ui.theme.OnOrangeContainer
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

fun TruckListing.displayTruckType(strings: AppStrings): String {
    return if (truckType == TruckType.OTHER && customTruckType.isNotBlank()) {
        customTruckType
    } else {
        strings.truckTypeName(truckType)
    }
}

fun CargoRequest.displayCargoType(strings: AppStrings): String {
    return if (cargoType == CargoType.OTHER && customCargoType.isNotBlank()) {
        customCargoType
    } else {
        strings.cargoTypeName(cargoType)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TruckListingCard(
    listing: TruckListing,
    language: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean = false,
    isOwnListing: Boolean = false,
    matchQuality: MatchQuality? = null,
    onToggleFavorite: () -> Unit = {},
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit = {},
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeLabel = matchQuality?.let { strings.matchQualityLabel(it) }

    Elevated3DCard(
        onClick = onDetailsClick,
        cornerRadius = 20.dp,
        restingElevation = 5.dp,
        borderWidth = if (matchQuality == MatchQuality.EXACT_MATCH) 1.5.dp else 1.2.dp,
        borderColor = if (matchQuality == MatchQuality.EXACT_MATCH) {
            SuccessGreen.copy(alpha = 0.70f)
        } else {
            NavyPrimary.copy(alpha = 0.28f)
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("truck_card_${listing.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(NavyPrimary)
        )
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(
                        text = strings.truckOfferBadge,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = NavyPrimaryDark,
                        icon = Icons.Rounded.LocalShipping
                    )
                    if (badgeLabel != null) {
                        StatusPill(
                            text = badgeLabel,
                            containerColor = when (matchQuality) {
                                MatchQuality.EXACT_MATCH -> SuccessGreenContainer
                                MatchQuality.REVERSE_ROUTE_MATCH -> OrangeContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = when (matchQuality) {
                                MatchQuality.EXACT_MATCH -> SuccessGreen
                                MatchQuality.REVERSE_ROUTE_MATCH -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            icon = Icons.Rounded.AutoAwesome
                        )
                    }
                    if (!listing.isSample) {
                        val (bg, fg) = statusColors(listing.status)
                        val statusLabel = if (isOwnListing) {
                            "${strings.myListingBadge} • ${strings.statusName(listing.status)}"
                        } else {
                            strings.statusName(listing.status)
                        }
                        StatusPill(
                            text = statusLabel,
                            containerColor = bg,
                            contentColor = fg
                        )
                    } else {
                        StatusPill(
                            text = strings.sampleBadge,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Tactile3DIconButton(
                    onClick = onToggleFavorite,
                    icon = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isFavorite) strings.favoriteRemoveDesc else strings.favoriteAddDesc,
                    iconTint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 44.dp,
                    modifier = Modifier.testTag("fav_truck_${listing.id}")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            RouteHeader(
                fromCity = listing.departureCity.displayName(language),
                toCity = listing.destinationCity.displayName(language),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriceTag(
                    amountMad = listing.askingPriceMad,
                    isNegotiable = listing.isPriceNegotiable,
                    strings = strings
                )
                SpecChip(
                    icon = Icons.Rounded.LocalShipping,
                    text = listing.displayTruckType(strings)
                )
                SpecChip(
                    icon = Icons.Rounded.Scale,
                    text = formatTons(listing.availableCapacityTons, strings),
                    highlight = true
                )
                SpecChip(
                    icon = Icons.Rounded.CalendarToday,
                    text = formatFreightDate(listing.travelDateIso, language, strings)
                )
                if (listing.departureTime.isNotBlank()) {
                    SpecChip(icon = Icons.Rounded.Schedule, text = listing.departureTime)
                }
                if (listing.availableSpaceDescription.isNotBlank()) {
                    SpecChip(
                        icon = Icons.Rounded.AspectRatio,
                        text = listing.availableSpaceDescription
                    )
                }
            }

            val acceptedLabel = buildList {
                addAll(listing.acceptedCargoTypes.take(3).map { strings.cargoTypeName(it) })
                if (CargoType.OTHER in listing.acceptedCargoTypes && listing.customAcceptedCargoType.isNotBlank()) {
                    add(listing.customAcceptedCargoType)
                }
            }.joinToString(" • ")
            if (acceptedLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${strings.acceptedCargoLabel}: $acceptedLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NavyPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listing.driverName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listing.companyName.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ListingCardActionButtons(
                detailsLabel = strings.detailsButton,
                callLabel = strings.callShortButton,
                whatsappLabel = strings.whatsappShortButton,
                callTestTag = "call_truck_${listing.id}",
                whatsappTestTag = "whatsapp_truck_${listing.id}",
                onDetailsClick = onDetailsClick,
                onCallClick = onCallClick,
                onWhatsAppClick = onWhatsAppClick
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CargoRequestCard(
    request: CargoRequest,
    language: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean = false,
    isOwnListing: Boolean = false,
    matchQuality: MatchQuality? = null,
    onToggleFavorite: () -> Unit = {},
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit = {},
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeLabel = matchQuality?.let { strings.matchQualityLabel(it) }

    Elevated3DCard(
        onClick = onDetailsClick,
        cornerRadius = 20.dp,
        restingElevation = 5.dp,
        borderWidth = if (matchQuality == MatchQuality.EXACT_MATCH) 1.5.dp else 1.2.dp,
        borderColor = if (matchQuality == MatchQuality.EXACT_MATCH) {
            SuccessGreen.copy(alpha = 0.70f)
        } else {
            OrangeAccent.copy(alpha = 0.50f)
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("cargo_card_${request.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(OrangeAccent)
        )
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(
                        text = strings.cargoRequestBadge,
                        containerColor = OrangeContainer,
                        contentColor = OnOrangeContainer,
                        icon = Icons.Rounded.Inventory2
                    )
                    if (badgeLabel != null) {
                        StatusPill(
                            text = badgeLabel,
                            containerColor = when (matchQuality) {
                                MatchQuality.EXACT_MATCH -> SuccessGreenContainer
                                MatchQuality.REVERSE_ROUTE_MATCH -> OrangeContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = when (matchQuality) {
                                MatchQuality.EXACT_MATCH -> SuccessGreen
                                MatchQuality.REVERSE_ROUTE_MATCH -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            icon = Icons.Rounded.AutoAwesome
                        )
                    }
                    if (!request.isSample) {
                        val (bg, fg) = statusColors(request.status)
                        val statusLabel = if (isOwnListing) {
                            "${strings.myListingBadge} • ${strings.statusName(request.status)}"
                        } else {
                            strings.statusName(request.status)
                        }
                        StatusPill(
                            text = statusLabel,
                            containerColor = bg,
                            contentColor = fg
                        )
                    } else {
                        StatusPill(
                            text = strings.sampleBadge,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Tactile3DIconButton(
                    onClick = onToggleFavorite,
                    icon = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isFavorite) strings.favoriteRemoveDesc else strings.favoriteAddDesc,
                    iconTint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 44.dp,
                    modifier = Modifier.testTag("fav_cargo_${request.id}")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            RouteHeader(
                fromCity = request.pickupCity.displayName(language),
                toCity = request.destinationCity.displayName(language),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriceTag(
                    amountMad = request.budgetMad,
                    isNegotiable = request.isPriceNegotiable,
                    strings = strings
                )
                SpecChip(
                    icon = Icons.Rounded.Inventory2,
                    text = request.displayCargoType(strings)
                )
                SpecChip(
                    icon = Icons.Rounded.Scale,
                    text = formatWeight(request.weightValue, request.weightUnit, strings),
                    highlight = true,
                    highlightOrange = true
                )
                SpecChip(
                    icon = Icons.Rounded.CalendarToday,
                    text = formatFreightDate(request.preferredPickupDateIso, language, strings)
                )
                if (request.preferredDeliveryDateIso.isNotBlank() &&
                    request.preferredDeliveryDateIso != request.preferredPickupDateIso
                ) {
                    SpecChip(
                        icon = Icons.Rounded.EventAvailable,
                        text = "${strings.deliveryDateLabel}: ${formatFreightDate(request.preferredDeliveryDateIso, language, strings)}"
                    )
                }
                if (request.dimensionsOrVolume.isNotBlank()) {
                    SpecChip(
                        icon = Icons.Rounded.AspectRatio,
                        text = request.dimensionsOrVolume
                    )
                }
            }

            val desc = request.cargoDescription(language)
            if (desc.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NavyPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.ownerName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = request.companyName.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ListingCardActionButtons(
                detailsLabel = strings.detailsButton,
                callLabel = strings.callShortButton,
                whatsappLabel = strings.whatsappShortButton,
                callTestTag = "call_cargo_${request.id}",
                whatsappTestTag = "whatsapp_cargo_${request.id}",
                onDetailsClick = onDetailsClick,
                onCallClick = onCallClick,
                onWhatsAppClick = onWhatsAppClick
            )
        }
    }
}

@Composable
private fun ListingCardActionButtons(
    detailsLabel: String,
    callLabel: String,
    whatsappLabel: String,
    callTestTag: String,
    whatsappTestTag: String,
    onDetailsClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compactPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        if (maxWidth >= 320.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileSecondaryButton(
                    text = detailsLabel,
                    onClick = onDetailsClick,
                    minHeight = 48.dp,
                    contentPadding = compactPadding,
                    modifier = Modifier.weight(0.9f)
                )
                Success3DButton(
                    text = callLabel,
                    icon = Icons.Rounded.Call,
                    onClick = onCallClick,
                    minHeight = 48.dp,
                    contentPadding = compactPadding,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(callTestTag)
                )
                WhatsApp3DButton(
                    text = whatsappLabel,
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    onClick = onWhatsAppClick,
                    minHeight = 48.dp,
                    contentPadding = compactPadding,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag(whatsappTestTag)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Success3DButton(
                        text = callLabel,
                        icon = Icons.Rounded.Call,
                        onClick = onCallClick,
                        minHeight = 48.dp,
                        contentPadding = compactPadding,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(callTestTag)
                    )
                    WhatsApp3DButton(
                        text = whatsappLabel,
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        onClick = onWhatsAppClick,
                        minHeight = 48.dp,
                        contentPadding = compactPadding,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag(whatsappTestTag)
                    )
                }
                TactileSecondaryButton(
                    text = detailsLabel,
                    onClick = onDetailsClick,
                    minHeight = 48.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun statusColors(status: ListingStatus): Pair<Color, Color> = when (status) {
    ListingStatus.ACTIVE -> SuccessGreenContainer to SuccessGreen
    ListingStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    ListingStatus.EXPIRED -> WarningAmberContainer to WarningAmber
    ListingStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    ListingStatus.HIDDEN -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun RouteHeader(
    fromCity: String,
    toCity: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = fromCity,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = NavyPrimaryDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = OrangeAccent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = toCity,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = NavyPrimaryDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
fun PriceTag(
    amountMad: Int?,
    isNegotiable: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val label = when {
        amountMad != null && isNegotiable -> "$amountMad ${strings.madUnit} • ${strings.negotiableLabel}"
        amountMad != null -> "$amountMad ${strings.madUnit}"
        else -> strings.negotiableLabel
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (amountMad != null) OrangeContainer else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (amountMad != null) OnOrangeContainer else NavyPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun SpecChip(
    icon: ImageVector,
    text: String,
    highlight: Boolean = false,
    highlightOrange: Boolean = false
) {
    val containerColor = when {
        highlight && highlightOrange -> OrangeContainer
        highlight -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        highlight && highlightOrange -> OnOrangeContainer
        highlight -> NavyPrimaryDark
        else -> NavyPrimary
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
                ),
                color = contentColor
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor
            )
        }
    }
}
