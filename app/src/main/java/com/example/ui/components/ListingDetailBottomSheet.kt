package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.ListingCategory
import com.example.data.model.ListingStatus
import com.example.data.model.ReportReason
import com.example.data.model.ScoredCargoMatch
import com.example.data.model.ScoredTruckMatch
import com.example.data.model.TransportReview
import com.example.data.model.TruckListing
import com.example.data.model.UserRole
import com.example.ui.localization.AppStrings
import com.example.ui.theme.GreenGradientBottom
import com.example.ui.theme.GreenGradientMid
import com.example.ui.theme.GreenGradientTop
import com.example.ui.theme.GreenShadowTint
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryLight
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhatsAppGradientBottom
import com.example.ui.theme.WhatsAppGradientMid
import com.example.ui.theme.WhatsAppGradientTop
import com.example.ui.theme.WhatsAppShadowTint
import kotlinx.coroutines.launch

import com.example.data.remote.friendlyFirestoreErrorMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruckDetailBottomSheet(
    listing: TruckListing,
    matchingCargo: List<ScoredCargoMatch>,
    isFavorite: Boolean,
    reviews: List<TransportReview>,
    language: AppLanguage,
    strings: AppStrings,
    onToggleFavorite: () -> Unit,
    onCallPhone: (String) -> Unit,
    onWhatsAppPhone: (String) -> Unit = {},
    onReport: suspend (ReportReason, String, Boolean) -> Result<Unit>,
    onBlock: () -> Unit,
    onSubmitReview: suspend (Int, String) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showReportDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.detailsButton,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tactile3DIconButton(
                        onClick = onToggleFavorite,
                        icon = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isFavorite) strings.favoriteRemoveDesc else strings.favoriteAddDesc,
                        iconTint = if (isFavorite) OrangeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Tactile3DIconButton(
                        onClick = onDismiss,
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.closeButton,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Hero route card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(NavyPrimary, NavyPrimaryLight)))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = listing.departureCity.displayName(language),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = OrangeAccent
                        )
                        Text(
                            text = listing.destinationCity.displayName(language),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val priceText = when {
                        listing.askingPriceMad != null && listing.isPriceNegotiable ->
                            "${listing.askingPriceMad} ${strings.madUnit} (${strings.negotiableLabel})"
                        listing.askingPriceMad != null ->
                            "${listing.askingPriceMad} ${strings.madUnit}"
                        else -> strings.negotiableLabel
                    }
                    Text(
                        text = "${strings.priceLabel}: $priceText",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            DetailInfoRow(Icons.Rounded.LocalShipping, strings.truckTypeLabel, listing.displayTruckType(strings))
            DetailInfoRow(Icons.Rounded.Scale, strings.capacityLabel, formatTons(listing.availableCapacityTons, strings))
            DetailInfoRow(
                Icons.Rounded.Inventory2,
                strings.acceptedCargoLabel,
                listing.acceptedCargoTypes.joinToString(" • ") { strings.cargoTypeName(it) }
            )
            DetailInfoRow(Icons.Rounded.Description, strings.availableSpaceLabel, listing.availableSpaceDescription)
            DetailInfoRow(Icons.Rounded.CalendarToday, strings.travelDateLabel, formatFreightDate(listing.travelDateIso, language, strings))
            val info = listing.additionalInfo(language)
            if (info.isNotBlank()) {
                DetailInfoRow(Icons.Rounded.Description, strings.additionalInfoLabel, info)
            }
            DetailInfoRow(
                Icons.Rounded.Person,
                strings.contactLabel,
                listOfNotNull(listing.driverName, listing.companyName).joinToString(" • ")
            )
            Text(
                text = if (language == AppLanguage.ARABIC) {
                    "بيانات الاتصال مقدّمة من صاحب الإعلان."
                } else {
                    "Les coordonnées sont fournies par l’auteur de l’annonce."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DetailInfoRow(Icons.Rounded.Schedule, strings.publishedOnLabel, formatTimestampDate(listing.createdAtMillis, language))

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Success3DButton(
                    text = strings.callButton,
                    icon = Icons.Rounded.Call,
                    onClick = { onCallPhone(listing.phoneNumber) },
                    minHeight = 52.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_call_button")
                )
                WhatsApp3DButton(
                    text = strings.whatsappButton,
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    onClick = { onWhatsAppPhone(listing.phoneNumber) },
                    minHeight = 52.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_whatsapp_button")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // Smart matching cargo requests
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column {
                    Text(
                        text = strings.smartMatchesTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = strings.smartMatchesSubtitleTruck,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (matchingCargo.isEmpty()) {
                Text(
                    text = strings.noSmartMatchesYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                matchingCargo.take(3).forEach { scored ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                strings.matchQualityLabel(scored.quality)?.let { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SuccessGreen
                                    )
                                }
                                Text(
                                    text = "${scored.request.pickupCity.displayName(language)} → ${scored.request.destinationCity.displayName(language)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${scored.request.displayCargoType(strings)} • ${formatWeight(scored.request.weightValue, scored.request.weightUnit, strings)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Tactile3DIconButton(
                                    onClick = { onCallPhone(scored.request.phoneNumber) },
                                    icon = Icons.Rounded.Call,
                                    contentDescription = strings.callButton,
                                    gradientColors = listOf(GreenGradientTop, GreenGradientMid, GreenGradientBottom),
                                    shadowColor = GreenShadowTint,
                                    iconTint = Color.White,
                                    borderColor = Color.White.copy(alpha = 0.25f),
                                    size = 48.dp
                                )
                                Tactile3DIconButton(
                                    onClick = { onWhatsAppPhone(scored.request.phoneNumber) },
                                    icon = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = strings.whatsappButton,
                                    gradientColors = listOf(WhatsAppGradientTop, WhatsAppGradientMid, WhatsAppGradientBottom),
                                    shadowColor = WhatsAppShadowTint,
                                    iconTint = Color.White,
                                    borderColor = Color.White.copy(alpha = 0.25f),
                                    size = 48.dp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            TrustAndSafetySection(
                reviews = reviews,
                canReview = listing.status == ListingStatus.COMPLETED && !listing.isSample,
                strings = strings,
                onLeaveReview = { showReviewDialog = true },
                onReport = {
                    if (listing.isSample) {
                        onShowMessage(strings.sampleModerationDisabledMsg)
                    } else {
                        showReportDialog = true
                    }
                },
                onBlock = {
                    onBlock()
                    onShowMessage(strings.listingBlockedMsg)
                    onDismiss()
                }
            )
        }
    }

    if (showReportDialog) {
        ReportListingDialog(
            strings = strings,
            onSubmit = { reason, notes, alsoBlock ->
                scope.launch {
                    val res = onReport(reason, notes, alsoBlock)
                    showReportDialog = false
                    res.onSuccess {
                        onShowMessage(strings.reportSubmittedMsg)
                        if (alsoBlock) onDismiss()
                    }.onFailure { err ->
                        onShowMessage(friendlyFirestoreErrorMessage(err, strings))
                    }
                }
            },
            onDismiss = { showReportDialog = false }
        )
    }

    if (showReviewDialog) {
        SubmitReviewDialog(
            strings = strings,
            onSubmit = { stars, comment ->
                scope.launch {
                    val res = onSubmitReview(stars, comment)
                    showReviewDialog = false
                    res.onSuccess {
                        onShowMessage(strings.reviewSubmittedMsg)
                    }.onFailure { err ->
                        onShowMessage(friendlyFirestoreErrorMessage(err, strings))
                    }
                }
            },
            onDismiss = { showReviewDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CargoDetailBottomSheet(
    request: CargoRequest,
    matchingTrucks: List<ScoredTruckMatch>,
    isFavorite: Boolean,
    reviews: List<TransportReview>,
    language: AppLanguage,
    strings: AppStrings,
    onToggleFavorite: () -> Unit,
    onCallPhone: (String) -> Unit,
    onWhatsAppPhone: (String) -> Unit = {},
    onReport: suspend (ReportReason, String, Boolean) -> Result<Unit>,
    onBlock: () -> Unit,
    onSubmitReview: suspend (Int, String) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showReportDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.detailsButton,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tactile3DIconButton(
                        onClick = onToggleFavorite,
                        icon = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isFavorite) strings.favoriteRemoveDesc else strings.favoriteAddDesc,
                        iconTint = if (isFavorite) OrangeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Tactile3DIconButton(
                        onClick = onDismiss,
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.closeButton,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(NavyPrimary, NavyPrimaryLight)))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = request.pickupCity.displayName(language),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = OrangeAccent
                        )
                        Text(
                            text = request.destinationCity.displayName(language),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val budgetText = when {
                        request.budgetMad != null && request.isPriceNegotiable ->
                            "${request.budgetMad} ${strings.madUnit} (${strings.negotiableLabel})"
                        request.budgetMad != null ->
                            "${request.budgetMad} ${strings.madUnit}"
                        else -> strings.negotiableLabel
                    }
                    Text(
                        text = "${strings.budgetLabel}: $budgetText",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            DetailInfoRow(Icons.Rounded.Inventory2, strings.cargoTypeLabel, request.displayCargoType(strings))
            DetailInfoRow(Icons.Rounded.Description, strings.cargoDescriptionLabel, request.cargoDescription(language))
            DetailInfoRow(Icons.Rounded.Scale, strings.weightLabel, formatWeight(request.weightValue, request.weightUnit, strings))
            if (request.dimensionsOrVolume.isNotBlank()) {
                DetailInfoRow(Icons.Rounded.LocalShipping, strings.dimensionsLabel, request.dimensionsOrVolume)
            }
            DetailInfoRow(Icons.Rounded.CalendarToday, strings.pickupDateLabel, formatFreightDate(request.preferredPickupDateIso, language, strings))
            DetailInfoRow(Icons.Rounded.CalendarToday, strings.deliveryDateLabel, formatFreightDate(request.preferredDeliveryDateIso, language, strings))
            DetailInfoRow(
                Icons.Rounded.Person,
                strings.contactLabel,
                listOfNotNull(request.ownerName, request.companyName).joinToString(" • ")
            )
            Text(
                text = if (language == AppLanguage.ARABIC) {
                    "بيانات الاتصال مقدّمة من صاحب الإعلان."
                } else {
                    "Les coordonnées sont fournies par l’auteur de l’annonce."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DetailInfoRow(Icons.Rounded.Schedule, strings.publishedOnLabel, formatTimestampDate(request.createdAtMillis, language))

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Success3DButton(
                    text = strings.callButton,
                    icon = Icons.Rounded.Call,
                    onClick = { onCallPhone(request.phoneNumber) },
                    minHeight = 52.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_call_button")
                )
                WhatsApp3DButton(
                    text = strings.whatsappButton,
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    onClick = { onWhatsAppPhone(request.phoneNumber) },
                    minHeight = 52.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_whatsapp_button")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column {
                    Text(
                        text = strings.smartMatchesTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = strings.smartMatchesSubtitleCargo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (matchingTrucks.isEmpty()) {
                Text(
                    text = strings.noSmartMatchesYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                matchingTrucks.take(3).forEach { scored ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                strings.matchQualityLabel(scored.quality)?.let { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SuccessGreen
                                    )
                                }
                                Text(
                                    text = "${scored.listing.departureCity.displayName(language)} → ${scored.listing.destinationCity.displayName(language)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${scored.listing.displayTruckType(strings)} • ${formatTons(scored.listing.availableCapacityTons, strings)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Tactile3DIconButton(
                                    onClick = { onCallPhone(scored.listing.phoneNumber) },
                                    icon = Icons.Rounded.Call,
                                    contentDescription = strings.callButton,
                                    gradientColors = listOf(GreenGradientTop, GreenGradientMid, GreenGradientBottom),
                                    shadowColor = GreenShadowTint,
                                    iconTint = Color.White,
                                    borderColor = Color.White.copy(alpha = 0.25f),
                                    size = 48.dp
                                )
                                Tactile3DIconButton(
                                    onClick = { onWhatsAppPhone(scored.listing.phoneNumber) },
                                    icon = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = strings.whatsappButton,
                                    gradientColors = listOf(WhatsAppGradientTop, WhatsAppGradientMid, WhatsAppGradientBottom),
                                    shadowColor = WhatsAppShadowTint,
                                    iconTint = Color.White,
                                    borderColor = Color.White.copy(alpha = 0.25f),
                                    size = 48.dp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            TrustAndSafetySection(
                reviews = reviews,
                canReview = request.status == ListingStatus.COMPLETED && !request.isSample,
                strings = strings,
                onLeaveReview = { showReviewDialog = true },
                onReport = {
                    if (request.isSample) {
                        onShowMessage(strings.sampleModerationDisabledMsg)
                    } else {
                        showReportDialog = true
                    }
                },
                onBlock = {
                    onBlock()
                    onShowMessage(strings.listingBlockedMsg)
                    onDismiss()
                }
            )
        }
    }

    if (showReportDialog) {
        ReportListingDialog(
            strings = strings,
            onSubmit = { reason, notes, alsoBlock ->
                scope.launch {
                    val res = onReport(reason, notes, alsoBlock)
                    showReportDialog = false
                    res.onSuccess {
                        onShowMessage(strings.reportSubmittedMsg)
                        if (alsoBlock) onDismiss()
                    }.onFailure { err ->
                        onShowMessage(friendlyFirestoreErrorMessage(err, strings))
                    }
                }
            },
            onDismiss = { showReportDialog = false }
        )
    }

    if (showReviewDialog) {
        SubmitReviewDialog(
            strings = strings,
            onSubmit = { stars, comment ->
                scope.launch {
                    val res = onSubmitReview(stars, comment)
                    showReviewDialog = false
                    res.onSuccess {
                        onShowMessage(strings.reviewSubmittedMsg)
                    }.onFailure { err ->
                        onShowMessage(friendlyFirestoreErrorMessage(err, strings))
                    }
                }
            },
            onDismiss = { showReviewDialog = false }
        )
    }
}

@Composable
private fun TrustAndSafetySection(
    reviews: List<TransportReview>,
    canReview: Boolean,
    strings: AppStrings,
    onLeaveReview: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = strings.trustSectionTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (reviews.isEmpty()) {
            Text(
                text = strings.noReviewsYetNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            reviews.take(3).forEach { review ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                            Text("★ ${review.rating}/5", style = MaterialTheme.typography.labelLarge, color = OrangeAccent)
                        }
                        if (review.comment.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(review.comment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (canReview) {
            TactileSecondaryButton(
                text = strings.leaveReviewButton,
                icon = Icons.Rounded.Star,
                onClick = onLeaveReview,
                modifier = Modifier.fillMaxWidth()
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth < 300.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileSecondaryButton(
                        text = strings.reportListingButton,
                        icon = Icons.Rounded.Flag,
                        onClick = onReport,
                        minHeight = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_listing_button")
                    )
                    TactileSecondaryButton(
                        text = strings.blockListingButton,
                        icon = Icons.Rounded.Block,
                        isDestructive = true,
                        onClick = onBlock,
                        minHeight = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("block_listing_button")
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileSecondaryButton(
                        text = strings.reportListingButton,
                        icon = Icons.Rounded.Flag,
                        onClick = onReport,
                        minHeight = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_listing_button")
                    )
                    TactileSecondaryButton(
                        text = strings.blockListingButton,
                        icon = Icons.Rounded.Block,
                        isDestructive = true,
                        onClick = onBlock,
                        minHeight = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("block_listing_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportListingDialog(
    strings: AppStrings,
    onSubmit: (ReportReason, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedReason by remember { mutableStateOf(ReportReason.WRONG_INFO) }
    var notes by remember { mutableStateOf("") }
    var alsoBlock by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.reportDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportReason.entries.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Text(strings.reportReasonName(reason), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.reportNotesLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoBlock = !alsoBlock },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = alsoBlock, onCheckedChange = { alsoBlock = it })
                    Text(strings.alsoBlockLabel, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(selectedReason, notes, alsoBlock) }) {
                Text(strings.submitReportButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun SubmitReviewDialog(
    strings: AppStrings,
    onSubmit: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.leaveReviewButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..5).forEach { value ->
                        IconButton(onClick = { stars = value }) {
                            Icon(
                                imageVector = if (value <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$value",
                                tint = OrangeAccent
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(strings.reviewCommentLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(stars, comment) }) {
                Text(strings.submitReviewButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
