package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ads.AdConsentManager
import com.example.auth.AuthErrorKind
import com.example.auth.GoogleLinkResult
import com.example.auth.classifyAuthFailure
import com.example.auth.ensureAnonymousSession
import com.example.auth.friendlyAuthErrorMessage
import com.example.auth.linkAnonymousWithGoogleAccount
import com.example.auth.signInWithGoogleAccount
import com.example.auth.signOutCleanly
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.CargoRequest
import com.example.data.model.ListingCategory
import com.example.data.model.TruckListing
import com.example.data.model.UserRole
import com.example.data.remote.ConnectivityObserver
import com.example.data.repository.FirestoreMarketplaceRepository
import com.example.domain.ListingValidator
import com.example.notifications.NotificationHelper
import com.example.ui.components.CargoDetailBottomSheet
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.PremiumBottomNavigationBar
import com.example.ui.components.PremiumNavigationItem
import com.example.ui.components.RetourCargoCurvedEmblem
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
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
        NotificationHelper.createChannel(this)
        AdConsentManager.gatherConsentAndInitialize(this)
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dataStore = remember(context) { UserPreferencesDataStore(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val appViewModel: RetourCargoViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val repo = FirestoreMarketplaceRepository(
                    db = db,
                    auth = Firebase.auth,
                    dataStore = dataStore
                )
                RetourCargoViewModel(
                    repository = repo,
                    auth = Firebase.auth,
                    connectivityObserver = ConnectivityObserver(appContext)
                )
            }
        }
    )

    val currentUser by appViewModel.currentFirebaseUser.collectAsStateWithLifecycle()
    val profileReadyUid by appViewModel.profileReadyUid.collectAsStateWithLifecycle()
    val isOnline by appViewModel.isOnline.collectAsStateWithLifecycle()
    val appPrefs by appViewModel.appPreferences.collectAsStateWithLifecycle()
    val currentLanguage = appPrefs.language
    val currentStrings = remember(currentLanguage) { stringsFor(currentLanguage) }

    var isInitializingGuest by remember { mutableStateOf(Firebase.auth.currentUser == null) }
    var isRetryingAuth by remember { mutableStateOf(false) }
    var authFailureThrowable by remember { mutableStateOf<Throwable?>(null) }
    var lastAuthErrorKind by remember { mutableStateOf<AuthErrorKind?>(null) }
    var retryAttempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isInitializingGuest = false
            isRetryingAuth = false
            authFailureThrowable = null
            lastAuthErrorKind = null
        }
    }

    LaunchedEffect(retryAttempt) {
        if (Firebase.auth.currentUser == null) {
            isRetryingAuth = retryAttempt > 0
            ensureAnonymousSession()
                .onSuccess {
                    authFailureThrowable = null
                    lastAuthErrorKind = null
                    appViewModel.notifyAuthUpdated()
                }
                .onFailure { err ->
                    authFailureThrowable = err
                    lastAuthErrorKind = classifyAuthFailure(err).first
                }
            isInitializingGuest = false
            isRetryingAuth = false
        } else {
            isInitializingGuest = false
            isRetryingAuth = false
        }
    }

    LaunchedEffect(isOnline, currentUser, lastAuthErrorKind) {
        if (isOnline &&
            currentUser == null &&
            lastAuthErrorKind == AuthErrorKind.NETWORK &&
            !isInitializingGuest &&
            !isRetryingAuth
        ) {
            retryAttempt += 1
        }
    }

    LaunchedEffect(profileReadyUid) {
        if (profileReadyUid != null) {
            NotificationHelper.syncCurrentFcmToken(context.applicationContext)
        }
    }

    val authErrorMessage = if (currentUser == null) {
        authFailureThrowable?.let { friendlyAuthErrorMessage(it, currentStrings) }
    } else {
        null
    }

    if (currentUser == null && isInitializingGuest) {
        RetourCargoTheme(language = currentLanguage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RetourCargoCurvedEmblem(size = 84.dp)
                    Text(
                        text = currentStrings.appName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    CircularProgressIndicator(
                        color = OrangeAccent,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("guest_loading_state")
                    )
                    Text(
                        text = currentStrings.guestLaunchInitMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        RetourCargoApp(
            viewModel = appViewModel,
            authErrorMessage = authErrorMessage,
            isRetryingAuth = isRetryingAuth,
            onRetryAuth = {
                if (!isRetryingAuth) {
                    retryAttempt += 1
                }
            },
            onLinkWithGoogle = {
                val linkRes = linkAnonymousWithGoogleAccount(context, credentialManager)
                if (linkRes == GoogleLinkResult.Linked || linkRes == GoogleLinkResult.AlreadyLinked) {
                    appViewModel.notifyAuthUpdated()
                }
                linkRes
            },
            onSwitchToGoogleAccount = {
                signInWithGoogleAccount(context, credentialManager).also { res ->
                    if (res.isSuccess) {
                        authFailureThrowable = null
                        lastAuthErrorKind = null
                        appViewModel.notifyAuthUpdated()
                    }
                }
            },
            onLogout = {
                coroutineScope.launch {
                    signOutCleanly(credentialManager) {
                        appViewModel.notifyAuthUpdated()
                        retryAttempt += 1
                    }
                }
            },
            onDeleteAccount = {
                appViewModel.deleteAccountData().also { result ->
                    if (result.isSuccess) {
                        signOutCleanly(credentialManager) {
                            appViewModel.notifyAuthUpdated()
                            retryAttempt += 1
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun RetourCargoApp(
    viewModel: RetourCargoViewModel,
    authErrorMessage: String?,
    isRetryingAuth: Boolean,
    onRetryAuth: () -> Unit,
    onLinkWithGoogle: suspend () -> GoogleLinkResult,
    onSwitchToGoogleAccount: suspend () -> Result<Unit>,
    onLogout: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>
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
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val showDemoListings by viewModel.showDemoListings.collectAsStateWithLifecycle()
    val hasMoreTrucks by viewModel.hasMoreTrucks.collectAsStateWithLifecycle()
    val hasMoreCargo by viewModel.hasMoreCargo.collectAsStateWithLifecycle()
    val syncErrorMessage by viewModel.syncErrorMessage.collectAsStateWithLifecycle()
    val canRequestAds by AdConsentManager.canRequestAds.collectAsStateWithLifecycle()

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
        // Normalize spaces and visual separators before creating the tel: URI.
        // Uri.fromParts safely encodes the phone number for Android's dialer.
        val dialablePhone = phone.trim().filter { it.isDigit() || it == '+' }
        if (dialablePhone.isBlank()) {
            showMessage(strings.dialerUnavailableError)
        } else {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.fromParts("tel", dialablePhone, null)
            }
            val launched = runCatching { context.startActivity(intent) }.isSuccess
            if (!launched) {
                showMessage(strings.dialerUnavailableError)
            }
        }
    }

    val openWhatsApp: (String) -> Unit = { phone ->
        val waDigits = ListingValidator.toWhatsAppPhoneDigits(phone)
        if (waDigits.isBlank()) {
            showMessage(strings.whatsappUnavailableError)
        } else {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits"))
            val launched = runCatching { context.startActivity(intent) }.isSuccess
            if (!launched) {
                showMessage(strings.whatsappUnavailableError)
            }
        }
    }

    val fallbackGoogleSignIn: () -> Unit = {
        coroutineScope.launch {
            onSwitchToGoogleAccount()
                .onSuccess {
                    showMessage(strings.authSuccessLogin)
                }
                .onFailure { err ->
                    val root = generateSequence(err) { it.cause }.firstOrNull { it is GetCredentialCancellationException }
                    if (root == null) {
                        showMessage("${strings.googleSignInFailedPrefix} ${err.localizedMessage.orEmpty()}")
                    }
                }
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
            BottomNavTab(ROUTE_PUBLISH, strings.navPublish, Icons.Rounded.Add, Icons.Rounded.Add),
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
                                    isPublish = tab.route == ROUTE_PUBLISH,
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
                                    isOnline = isOnline,
                                    showDemoListings = showDemoListings,
                                    canRequestAds = canRequestAds,
                                    onRetry = viewModel::refresh,
                                    onToggleLanguage = viewModel::setLanguage,
                                    onToggleDemoListings = viewModel::setShowDemoListings,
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
                                    onWhatsAppPhone = openWhatsApp,
                                    onOpenTruckDetail = { selectedTruckDetail = it },
                                    onOpenCargoDetail = { selectedCargoDetail = it },
                                    authErrorMessage = authErrorMessage,
                                    isRetryingAuth = isRetryingAuth,
                                    onRetryAuth = onRetryAuth,
                                    onFallbackGoogleSignIn = fallbackGoogleSignIn,
                                    syncErrorMessage = syncErrorMessage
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
                                    isOnline = isOnline,
                                    showDemoListings = showDemoListings,
                                    hasMoreTrucks = hasMoreTrucks,
                                    hasMoreCargo = hasMoreCargo,
                                    canRequestAds = canRequestAds,
                                    onRetry = viewModel::refresh,
                                    onModeChange = viewModel::setSearchMode,
                                    onDepartureChange = viewModel::setSearchDeparture,
                                    onDestinationChange = viewModel::setSearchDestination,
                                    onSwapCities = viewModel::swapSearchCities,
                                    onDateFilterChange = viewModel::setDateFilter,
                                    onTruckTypeChange = viewModel::setTruckTypeFilter,
                                    onCargoTypeChange = viewModel::setCargoTypeFilter,
                                    onCustomTruckTypeQueryChange = viewModel::setCustomTruckTypeQuery,
                                    onCustomCargoTypeQueryChange = viewModel::setCustomCargoTypeQuery,
                                    onMinCapacityChange = viewModel::setMinCapacityFilter,
                                    onMaxWeightChange = viewModel::setMaxWeightFilter,
                                    onPriceRangeChange = viewModel::setPriceRangeFilter,
                                    onToggleReverseReturn = viewModel::toggleIncludeReverseReturn,
                                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnlyFilter,
                                    onToggleDemoListings = viewModel::setShowDemoListings,
                                    onLoadMoreTrucks = viewModel::loadMoreTrucks,
                                    onLoadMoreCargo = viewModel::loadMoreCargo,
                                    onClearFilters = viewModel::clearSearchFilters,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddCustomCity = viewModel::addCustomCity,
                                    onCallPhone = callPhone,
                                    onWhatsAppPhone = openWhatsApp,
                                    onOpenTruckDetail = { selectedTruckDetail = it },
                                    onOpenCargoDetail = { selectedCargoDetail = it },
                                    authErrorMessage = authErrorMessage,
                                    isRetryingAuth = isRetryingAuth,
                                    onRetryAuth = onRetryAuth,
                                    onFallbackGoogleSignIn = fallbackGoogleSignIn,
                                    currentUserId = activeUser.id,
                                    syncErrorMessage = syncErrorMessage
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
                                    onNavigateToMyListings = { navigateToTab(ROUTE_MY_LISTINGS) },
                                    authErrorMessage = authErrorMessage,
                                    isRetryingAuth = isRetryingAuth,
                                    onRetryAuth = onRetryAuth,
                                    onFallbackGoogleSignIn = fallbackGoogleSignIn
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
                                    onWhatsAppPhone = openWhatsApp,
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
                                    onLogout = onLogout,
                                    onDeleteAccount = onDeleteAccount,
                                    onSaveProfile = viewModel::saveProfile,
                                    onLinkWithGoogle = onLinkWithGoogle,
                                    onSwitchToGoogleAccount = onSwitchToGoogleAccount,
                                    onLanguageChange = viewModel::setLanguage,
                                    onAddCustomCity = viewModel::addCustomCity,
                                    onNavigateToMyListings = { navigateToTab(ROUTE_MY_LISTINGS) },
                                    onNavigateToFavorites = {
                                        viewModel.openFavoritesSearch()
                                        navigateToTab(ROUTE_SEARCH)
                                    },
                                    onShowMessage = showMessage,
                                    authErrorMessage = authErrorMessage,
                                    isRetryingAuth = isRetryingAuth,
                                    onRetryAuth = onRetryAuth,
                                    onFallbackGoogleSignIn = fallbackGoogleSignIn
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
                onToggleFavorite = { viewModel.toggleFavorite(truck.id, ListingCategory.TRUCK) },
                onCallPhone = callPhone,
                onWhatsAppPhone = openWhatsApp,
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
                onToggleFavorite = { viewModel.toggleFavorite(cargo.id, ListingCategory.CARGO) },
                onCallPhone = callPhone,
                onWhatsAppPhone = openWhatsApp,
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
