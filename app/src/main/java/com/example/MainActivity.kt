package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.CargoRequest
import com.example.data.model.ListingCategory
import com.example.data.model.TruckListing
import com.example.data.model.UserRole
import com.example.ui.components.CargoDetailBottomSheet
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.PremiumBottomNavigationBar
import com.example.ui.components.PremiumNavigationItem
import com.example.ui.components.TruckDetailBottomSheet
import com.example.ui.localization.stringsFor
import com.example.ui.screens.FindScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyListingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.RetourCargoTheme
import com.example.ui.viewmodel.RetourCargoViewModel
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SEARCH = "search"
const val ROUTE_PUBLISH = "publish"
const val ROUTE_MY_LISTINGS = "my_listings"
const val ROUTE_ACCOUNT = "account"

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RetourCargoApp()
        }
    }
}

@Composable
fun RetourCargoApp(
    viewModel: RetourCargoViewModel = viewModel()
) {
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val availableCities by viewModel.availableCities.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val listingsState by viewModel.listingsState.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val filteredTrucks by viewModel.filteredTrucks.collectAsStateWithLifecycle()
    val filteredCargo by viewModel.filteredCargo.collectAsStateWithLifecycle()
    val returnOpportunities by viewModel.returnTripOpportunities.collectAsStateWithLifecycle()
    val myTrucks by viewModel.myTruckListings.collectAsStateWithLifecycle()
    val myCargo by viewModel.myCargoRequests.collectAsStateWithLifecycle()
    val allTrucks by viewModel.allTrucksSnapshot.collectAsStateWithLifecycle()
    val allCargo by viewModel.allCargoSnapshot.collectAsStateWithLifecycle()
    val preferredPublishIsCargo by viewModel.preferredPublishTabIsCargo.collectAsStateWithLifecycle()
    val editingTruck by viewModel.editingTruck.collectAsStateWithLifecycle()
    val editingCargo by viewModel.editingCargo.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()

    val language = appPrefs.language
    val activeUser = appPrefs.activeUser
    val strings = remember(language) { stringsFor(language) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedTruckDetail by remember { mutableStateOf<TruckListing?>(null) }
    var selectedCargoDetail by remember { mutableStateOf<CargoRequest?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val showMessage: (String) -> Unit = { msg ->
        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val callPhone: (String) -> Unit = { phone ->
        val cleanPhone = phone.trim()
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            showMessage(strings.dialerUnavailableError)
        }
    }

    val truckMatchCounts = remember(myTrucks, allCargo) {
        myTrucks.associate { truck -> truck.id to viewModel.matchingCargoForTruck(truck).size }
    }
    val cargoMatchCounts = remember(myCargo, allTrucks) {
        myCargo.associate { cargo -> cargo.id to viewModel.matchingTrucksForCargo(cargo).size }
    }

    val myTotalCount = myTrucks.size + myCargo.size
    val unreadNotifsCount = notifications.count { !it.isRead }

    RetourCargoTheme(language = language) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        val tabs = listOf(
            BottomNavTab(ROUTE_HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            BottomNavTab(ROUTE_SEARCH, strings.navSearch, Icons.Rounded.Search, Icons.Outlined.Search),
            BottomNavTab(ROUTE_PUBLISH, strings.navPublish, Icons.Rounded.AddBox, Icons.Outlined.AddBox),
            BottomNavTab(
                ROUTE_MY_LISTINGS,
                strings.navMyListings,
                Icons.Rounded.Inventory2,
                Icons.Outlined.Inventory2,
                badgeCount = myTotalCount
            ),
            BottomNavTab(ROUTE_ACCOUNT, strings.navAccount, Icons.Rounded.Person, Icons.Outlined.Person)
        )

        val navigateToTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        PremiumBottomNavigationBar {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                PremiumNavigationItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    label = tab.label,
                                    selectedIcon = tab.selectedIcon,
                                    unselectedIcon = tab.unselectedIcon,
                                    badgeCount = tab.badgeCount,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    if (useNavRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        if (tab.badgeCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                                        Text(tab.badgeCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = OrangeAccent,
                                        indicatorColor = OrangeAccent
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    listingsState = listingsState,
                                    returnOpportunities = returnOpportunities,
                                    availableCities = availableCities,
                                    favoriteIds = favoriteIds,
                                    unreadNotificationsCount = unreadNotifsCount,
                                    activeUser = activeUser,
                                    language = language,
                                    strings = strings,
                                    onRetry = viewModel::refresh,
                                    onToggleLanguage = viewModel::setLanguage,
                                    onOpenNotifications = { showNotificationsSheet = true },
                                    onOpenAccount = { navigateToTab(ROUTE_ACCOUNT) },
                                    onNavigateToFind = { dep, dest, mode ->
                                        viewModel.applyQuickSearch(dep, dest, mode)
                                        navigateToTab(ROUTE_SEARCH)
                                    },
                                    onNavigateToPublishCargo = {
                                        viewModel.setPublishIntent(isCargoRequest = true)
                                        navigateToTab(ROUTE_PUBLISH)
                                    },
                                    onNavigateToPublishTruck = {
                                        viewModel.setPublishIntent(isCargoRequest = false)
                                        navigateToTab(ROUTE_PUBLISH)
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddCustomCity = viewModel::addCustomCity,
                                    onCallPhone = callPhone,
                                    onOpenTruckDetail = { selectedTruckDetail = it },
                                    onOpenCargoDetail = { selectedCargoDetail = it }
                                )
                            }
                            composable(ROUTE_SEARCH) {
                                FindScreen(
                                    listingsState = listingsState,
                                    availableCities = availableCities,
                                    favoriteIds = favoriteIds,
                                    filter = searchFilter,
                                    filteredTrucks = filteredTrucks,
                                    filteredCargo = filteredCargo,
                                    language = language,
                                    strings = strings,
                                    onRetry = viewModel::refresh,
                                    onModeChange = viewModel::setSearchMode,
                                    onDepartureChange = viewModel::setSearchDeparture,
                                    onDestinationChange = viewModel::setSearchDestination,
                                    onSwapCities = viewModel::swapSearchCities,
                                    onDateFilterChange = viewModel::setDateFilter,
                                    onTruckTypeChange = viewModel::setTruckTypeFilter,
                                    onCargoTypeChange = viewModel::setCargoTypeFilter,
                                    onMinCapacityChange = viewModel::setMinCapacityFilter,
                                    onMaxWeightChange = viewModel::setMaxWeightFilter,
                                    onPriceRangeChange = viewModel::setPriceRangeFilter,
                                    onToggleReverseReturn = viewModel::toggleIncludeReverseReturn,
                                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnlyFilter,
                                    onClearFilters = viewModel::clearSearchFilters,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddCustomCity = viewModel::addCustomCity,
                                    onCallPhone = callPhone,
                                    onOpenTruckDetail = { selectedTruckDetail = it },
                                    onOpenCargoDetail = { selectedCargoDetail = it }
                                )
                            }
                            composable(ROUTE_PUBLISH) {
                                PublishScreen(
                                    activeUser = activeUser,
                                    availableCities = availableCities,
                                    language = language,
                                    preferredIsCargo = preferredPublishIsCargo,
                                    editingTruck = editingTruck,
                                    editingCargo = editingCargo,
                                    strings = strings,
                                    onAddCustomCity = viewModel::addCustomCity,
                                    onCancelEdit = {
                                        viewModel.clearEditingState()
                                        navigateToTab(ROUTE_MY_LISTINGS)
                                    },
                                    onPublishOrUpdateTruck = viewModel::publishOrUpdateTruck,
                                    onPublishOrUpdateCargo = viewModel::publishOrUpdateCargo,
                                    onNavigateToMyListings = { navigateToTab(ROUTE_MY_LISTINGS) }
                                )
                            }
                            composable(ROUTE_MY_LISTINGS) {
                                MyListingsScreen(
                                    myTrucks = myTrucks,
                                    myCargo = myCargo,
                                    favoriteIds = favoriteIds,
                                    truckMatchCounts = truckMatchCounts,
                                    cargoMatchCounts = cargoMatchCounts,
                                    language = language,
                                    strings = strings,
                                    onUpdateTruckStatus = viewModel::updateTruckStatus,
                                    onUpdateCargoStatus = viewModel::updateCargoStatus,
                                    onEditTruck = { truck ->
                                        viewModel.startEditingTruck(truck)
                                        navigateToTab(ROUTE_PUBLISH)
                                    },
                                    onEditCargo = { cargo ->
                                        viewModel.startEditingCargo(cargo)
                                        navigateToTab(ROUTE_PUBLISH)
                                    },
                                    onDeleteTruck = viewModel::deleteTruckListing,
                                    onDeleteCargo = viewModel::deleteCargoRequest,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onCallPhone = callPhone,
                                    onOpenTruckDetail = { selectedTruckDetail = it },
                                    onOpenCargoDetail = { selectedCargoDetail = it },
                                    onNavigateToPublish = { navigateToTab(ROUTE_PUBLISH) }
                                )
                            }
                            composable(ROUTE_ACCOUNT) {
                                ProfileScreen(
                                    activeUser = activeUser,
                                    availableCities = availableCities,
                                    language = language,
                                    myListingsCount = myTotalCount,
                                    favoritesCount = favoriteIds.size,
                                    strings = strings,
                                    onRegister = viewModel::registerAccount,
                                    onLogin = viewModel::loginAccount,
                                    onLogout = viewModel::logout,
                                    onSaveProfile = viewModel::saveProfile,
                                    onLanguageChange = viewModel::setLanguage,
                                    onAddCustomCity = viewModel::addCustomCity,
                                    onNavigateToMyListings = { navigateToTab(ROUTE_MY_LISTINGS) },
                                    onNavigateToFavorites = {
                                        viewModel.openFavoritesSearch()
                                        navigateToTab(ROUTE_SEARCH)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showNotificationsSheet) {
            NotificationsBottomSheet(
                notifications = notifications,
                language = language,
                strings = strings,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onDismiss = { showNotificationsSheet = false }
            )
        }

        selectedTruckDetail?.let { truck ->
            TruckDetailBottomSheet(
                listing = truck,
                matchingCargo = viewModel.matchingCargoForTruck(truck),
                isFavorite = truck.id in favoriteIds,
                reviews = reviews.filter { it.targetUserId == truck.ownerId },
                language = language,
                strings = strings,
                onToggleFavorite = { viewModel.toggleFavorite(truck.id) },
                onCallPhone = callPhone,
                onReport = { reason, notes, alsoBlock ->
                    viewModel.reportListing(truck.id, ListingCategory.TRUCK, reason, notes, alsoBlock)
                },
                onBlock = { viewModel.blockListing(truck.id) },
                onSubmitReview = { rating, comment ->
                    viewModel.submitReview(truck.ownerId, UserRole.DRIVER, truck.id, rating, comment)
                },
                onShowMessage = showMessage,
                onDismiss = { selectedTruckDetail = null }
            )
        }

        selectedCargoDetail?.let { cargo ->
            CargoDetailBottomSheet(
                request = cargo,
                matchingTrucks = viewModel.matchingTrucksForCargo(cargo),
                isFavorite = cargo.id in favoriteIds,
                reviews = reviews.filter { it.targetUserId == cargo.ownerId },
                language = language,
                strings = strings,
                onToggleFavorite = { viewModel.toggleFavorite(cargo.id) },
                onCallPhone = callPhone,
                onReport = { reason, notes, alsoBlock ->
                    viewModel.reportListing(cargo.id, ListingCategory.CARGO, reason, notes, alsoBlock)
                },
                onBlock = { viewModel.blockListing(cargo.id) },
                onSubmitReview = { rating, comment ->
                    viewModel.submitReview(cargo.ownerId, UserRole.CARGO_OWNER, cargo.id, rating, comment)
                },
                onShowMessage = showMessage,
                onDismiss = { selectedCargoDetail = null }
            )
        }
    }
}
