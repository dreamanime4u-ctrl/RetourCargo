package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CargoRequest
import com.example.data.model.ListingCategory
import com.example.data.model.ListingStatus
import com.example.data.model.TruckListing
import com.example.ui.components.CargoRequestCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.Tactile3DChip
import com.example.ui.components.TactileSecondaryButton
import com.example.ui.components.TruckListingCard
import com.example.ui.localization.AppStrings

private enum class MyListingsTab { TRUCKS, CARGO }

private sealed interface DeleteTarget {
    data class Truck(val item: TruckListing) : DeleteTarget
    data class Cargo(val item: CargoRequest) : DeleteTarget
}

@Composable
fun MyListingsScreen(
    myTrucks: List<TruckListing>,
    myCargo: List<CargoRequest>,
    favoriteIds: Set<String>,
    truckMatchCounts: Map<String, Int>,
    cargoMatchCounts: Map<String, Int>,
    language: AppLanguage,
    strings: AppStrings,
    onUpdateTruckStatus: (TruckListing, ListingStatus) -> Unit,
    onUpdateCargoStatus: (CargoRequest, ListingStatus) -> Unit,
    onEditTruck: (TruckListing) -> Unit,
    onEditCargo: (CargoRequest) -> Unit,
    onDeleteTruck: (TruckListing) -> Unit,
    onDeleteCargo: (CargoRequest) -> Unit,
    onToggleFavorite: (String, ListingCategory) -> Unit,
    onCallPhone: (String) -> Unit,
    onWhatsAppPhone: (String) -> Unit = {},
    onOpenTruckDetail: (TruckListing) -> Unit,
    onOpenCargoDetail: (CargoRequest) -> Unit,
    onNavigateToPublish: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MyListingsTab.TRUCKS) }
    var selectedStatus by remember { mutableStateOf(ListingStatus.ACTIVE) }
    var pendingDelete by remember { mutableStateOf<DeleteTarget?>(null) }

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
                Text(
                    text = strings.myListingsTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.myListingsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == MyListingsTab.TRUCKS,
                        onClick = { selectedTab = MyListingsTab.TRUCKS },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("my_listings_trucks_tab")
                    ) {
                        Text(
                            text = "${strings.myTrucksTab} (${myTrucks.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedTab == MyListingsTab.CARGO,
                        onClick = { selectedTab = MyListingsTab.CARGO },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("my_listings_cargo_tab")
                    ) {
                        Text(
                            text = "${strings.myCargoTab} (${myCargo.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ListingStatus.entries.forEach { status ->
                Tactile3DChip(
                    text = strings.statusName(status),
                    selected = selectedStatus == status,
                    accentOrange = status == ListingStatus.ACTIVE,
                    onClick = { selectedStatus = status },
                    modifier = Modifier.testTag("my_listings_status_${status.key}")
                )
            }
        }

        AnimatedContent(
            targetState = selectedStatus,
            label = "my_listings_status_transition"
        ) { visibleStatus ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            if (selectedTab == MyListingsTab.TRUCKS) {
                if (myTrucks.none { it.status == visibleStatus }) {
                    item {
                        EmptyStateView(
                            title = strings.emptyMyListingsTitle,
                            subtitle = strings.emptyMyListingsSubtitle,
                            actionLabel = strings.createFirstListing,
                            onAction = onNavigateToPublish
                        )
                    }
                } else {
                    items(myTrucks.filter { it.status == visibleStatus }, key = { it.id }) { truck ->
                        val isTerminal = truck.status == ListingStatus.COMPLETED || truck.status == ListingStatus.CANCELLED || truck.status == ListingStatus.EXPIRED
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TruckListingCard(
                                listing = truck,
                                language = language,
                                strings = strings,
                                isFavorite = truck.id in favoriteIds,
                                isOwnListing = true,
                                onToggleFavorite = { onToggleFavorite(truck.id, ListingCategory.TRUCK) },
                                onCallClick = { onCallPhone(truck.phoneNumber) },
                                onWhatsAppClick = { onWhatsAppPhone(truck.phoneNumber) },
                                onDetailsClick = { onOpenTruckDetail(truck) }
                            )
                            StatusSelectorRow(
                                currentStatus = truck.status,
                                isLocked = isTerminal,
                                strings = strings,
                                onStatusSelected = { status -> onUpdateTruckStatus(truck, status) }
                            )
                            ListingManagementRow(
                                matchCount = truckMatchCounts[truck.id] ?: 0,
                                editEnabled = !isTerminal,
                                strings = strings,
                                onMatchesClick = { onOpenTruckDetail(truck) },
                                onEditClick = { onEditTruck(truck) },
                                onDeleteClick = { pendingDelete = DeleteTarget.Truck(truck) }
                            )
                        }
                    }
                }
            } else {
                if (myCargo.none { it.status == visibleStatus }) {
                    item {
                        EmptyStateView(
                            title = strings.emptyMyListingsTitle,
                            subtitle = strings.emptyMyListingsSubtitle,
                            actionLabel = strings.createFirstListing,
                            onAction = onNavigateToPublish
                        )
                    }
                } else {
                    items(myCargo.filter { it.status == visibleStatus }, key = { it.id }) { cargo ->
                        val isTerminal = cargo.status == ListingStatus.COMPLETED || cargo.status == ListingStatus.CANCELLED || cargo.status == ListingStatus.EXPIRED
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CargoRequestCard(
                                request = cargo,
                                language = language,
                                strings = strings,
                                isFavorite = cargo.id in favoriteIds,
                                isOwnListing = true,
                                onToggleFavorite = { onToggleFavorite(cargo.id, ListingCategory.CARGO) },
                                onCallClick = { onCallPhone(cargo.phoneNumber) },
                                onWhatsAppClick = { onWhatsAppPhone(cargo.phoneNumber) },
                                onDetailsClick = { onOpenCargoDetail(cargo) }
                            )
                            StatusSelectorRow(
                                currentStatus = cargo.status,
                                isLocked = isTerminal,
                                strings = strings,
                                onStatusSelected = { status -> onUpdateCargoStatus(cargo, status) }
                            )
                            ListingManagementRow(
                                matchCount = cargoMatchCounts[cargo.id] ?: 0,
                                editEnabled = !isTerminal,
                                strings = strings,
                                onMatchesClick = { onOpenCargoDetail(cargo) },
                                onEditClick = { onEditCargo(cargo) },
                                onDeleteClick = { pendingDelete = DeleteTarget.Cargo(cargo) }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (target) {
                            is DeleteTarget.Truck -> onDeleteTruck(target.item)
                            is DeleteTarget.Cargo -> onDeleteCargo(target.item)
                        }
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.confirmDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusSelectorRow(
    currentStatus: ListingStatus,
    isLocked: Boolean,
    strings: AppStrings,
    onStatusSelected: (ListingStatus) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ListingStatus.entries.forEach { status ->
                Tactile3DChip(
                    text = strings.statusName(status),
                    selected = currentStatus == status,
                    accentOrange = status == ListingStatus.ACTIVE,
                    onClick = {
                        if (!isLocked && status != currentStatus) {
                            onStatusSelected(status)
                        }
                    }
                )
            }
        }
        if (isLocked) {
            Text(
                text = strings.listingTerminalLockedNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun ListingManagementRow(
    matchCount: Int,
    editEnabled: Boolean,
    strings: AppStrings,
    onMatchesClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        if (maxWidth >= 340.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileSecondaryButton(
                    text = "${strings.findMatchesAction} ($matchCount)",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onMatchesClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1.35f)
                )
                TactileSecondaryButton(
                    text = strings.editAction,
                    icon = Icons.Rounded.Edit,
                    enabled = editEnabled,
                    onClick = onEditClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                )
                TactileSecondaryButton(
                    text = "",
                    icon = Icons.Rounded.DeleteOutline,
                    isDestructive = true,
                    onClick = onDeleteClick,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 10.dp),
                    modifier = Modifier.width(52.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileSecondaryButton(
                    text = "${strings.findMatchesAction} ($matchCount)",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onMatchesClick,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileSecondaryButton(
                        text = strings.editAction,
                        icon = Icons.Rounded.Edit,
                        enabled = editEnabled,
                        onClick = onEditClick,
                        modifier = Modifier.weight(1f)
                    )
                    TactileSecondaryButton(
                        text = "",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = onDeleteClick,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 10.dp),
                        modifier = Modifier.width(56.dp)
                    )
                }
            }
        }
    }
}
