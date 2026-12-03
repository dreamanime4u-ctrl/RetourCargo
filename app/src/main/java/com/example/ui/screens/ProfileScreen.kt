package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.auth.GoogleLinkResult
import com.example.data.model.AccountStatus
import com.example.data.model.AppLanguage
import com.example.data.model.MoroccanCity
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.remote.friendlyFirestoreErrorMessage
import com.example.domain.ListingValidator
import com.example.domain.ValidationError
import com.example.notifications.NotificationHelper
import com.example.ui.components.AuthSessionErrorBanner
import com.example.ui.components.CityDropdownField
import com.example.ui.components.DropdownOption
import com.example.ui.components.Elevated3DCard
import com.example.ui.components.RetourCargoDropdownField
import com.example.ui.components.Secondary3DButton
import com.example.ui.components.StatusPill
import com.example.ui.components.TactileSecondaryButton
import com.example.ui.localization.AppStrings
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    activeUser: UserAccount,
    availableCities: List<MoroccanCity>,
    language: AppLanguage,
    myListingsCount: Int,
    favoritesCount: Int,
    strings: AppStrings,
    onLogout: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>,
    onSaveProfile: suspend (UserAccount) -> Result<Unit>,
    onLinkWithGoogle: suspend () -> GoogleLinkResult = { GoogleLinkResult.Cancelled },
    onSwitchToGoogleAccount: suspend () -> Result<Unit> = { Result.success(Unit) },
    onLanguageChange: (AppLanguage) -> Unit,
    onAddCustomCity: (MoroccanCity) -> Unit,
    onNavigateToMyListings: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onShowMessage: (String) -> Unit,
    authErrorMessage: String? = null,
    isRetryingAuth: Boolean = false,
    onRetryAuth: () -> Unit = {},
    onFallbackGoogleSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var fullName by remember { mutableStateOf(activeUser.fullName) }
    var companyName by remember { mutableStateOf(activeUser.companyName) }
    var phoneNumber by remember { mutableStateOf(activeUser.phoneNumber) }
    var email by remember { mutableStateOf(activeUser.email) }
    var homeCity by remember { mutableStateOf<MoroccanCity?>(activeUser.homeCity) }
    var role by remember { mutableStateOf(activeUser.role) }

    LaunchedEffect(activeUser) {
        fullName = activeUser.fullName
        companyName = activeUser.companyName
        phoneNumber = activeUser.phoneNumber
        email = activeUser.email
        homeCity = activeUser.homeCity
        role = activeUser.role
    }

    var validationErrors by remember { mutableStateOf<Map<String, ValidationError>>(emptyMap()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var isLinkingGoogle by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showAccountCollisionDialog by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (hasNotificationPermission) {
            coroutineScope.launch {
                NotificationHelper.syncCurrentFcmToken(context.applicationContext)
            }
        }
    }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = strings.accountTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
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
            AnimatedVisibility(visible = statusBanner != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuccessGreenContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                        Text(
                            text = statusBanner ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            color = SuccessGreen
                        )
                    }
                }
            }

            AnimatedVisibility(visible = errorBanner != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = errorBanner ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Guest Session or Verified Google Account Summary Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                                imageVector = if (activeUser.isAnonymous) {
                                    Icons.Rounded.AccountCircle
                                } else {
                                    Icons.Rounded.VerifiedUser
                                },
                                contentDescription = null,
                                tint = if (activeUser.isAnonymous) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    SuccessGreen
                                }
                            )
                            Text(
                                text = if (activeUser.isAnonymous) {
                                    strings.guestSessionBadge
                                } else {
                                    strings.verifiedGoogleBadge
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val isSuspended = activeUser.status == AccountStatus.SUSPENDED
                        StatusPill(
                            text = if (isSuspended) strings.accountStatusSuspended else strings.accountStatusActive,
                            containerColor = if (isSuspended) WarningAmberContainer else SuccessGreenContainer,
                            contentColor = if (isSuspended) WarningAmber else SuccessGreen
                        )
                    }
                    if (activeUser.isAnonymous) {
                        Text(
                            text = strings.guestSessionSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.phoneVerificationOptionalNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Secondary3DButton(
                            text = when {
                                isLinkingGoogle -> strings.googleSignInInProgress
                                !activeUser.isLoggedIn -> strings.googleSignInFallbackButton
                                else -> strings.linkGoogleAccountButton
                            },
                            icon = Icons.Rounded.VerifiedUser,
                            enabled = !isLinkingGoogle,
                            minHeight = 50.dp,
                            onClick = {
                                statusBanner = null
                                errorBanner = null
                                isLinkingGoogle = true
                                coroutineScope.launch {
                                    if (!activeUser.isLoggedIn) {
                                        val res = onSwitchToGoogleAccount()
                                        isLinkingGoogle = false
                                        res.onSuccess {
                                            statusBanner = strings.authSuccessLogin
                                        }.onFailure { err ->
                                            if (err !is GetCredentialCancellationException) {
                                                errorBanner = "${strings.googleSignInFailedPrefix} ${err.localizedMessage.orEmpty()}"
                                            }
                                        }
                                    } else {
                                        val result = onLinkWithGoogle()
                                        isLinkingGoogle = false
                                        when (result) {
                                            GoogleLinkResult.Linked,
                                            GoogleLinkResult.AlreadyLinked -> {
                                                statusBanner = strings.linkGoogleSuccess
                                            }
                                            GoogleLinkResult.Cancelled -> Unit
                                            is GoogleLinkResult.Collision -> {
                                                showAccountCollisionDialog = true
                                            }
                                            is GoogleLinkResult.Error -> {
                                                errorBanner = "${strings.googleSignInFailedPrefix} ${result.message}"
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_link_google_button")
                        )
                    } else if (activeUser.email.isNotBlank()) {
                        Text(
                            text = activeUser.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Language Selection Card (Vertical Dropdown)
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val languageOptions = remember(strings) {
                        listOf(
                            DropdownOption(
                                value = AppLanguage.ARABIC,
                                label = strings.languageArabicLabel,
                                testTag = "lang_arabic_button"
                            ),
                            DropdownOption(
                                value = AppLanguage.FRENCH,
                                label = strings.languageFrenchLabel,
                                testTag = "lang_french_button"
                            )
                        )
                    }
                    RetourCargoDropdownField(
                        label = strings.languageSection,
                        selectedValue = language,
                        options = languageOptions,
                        onOptionSelected = onLanguageChange,
                        leadingIcon = Icons.Rounded.Translate,
                        testTag = "profile_language_dropdown"
                    )
                }
            }

            // Push Notification Permission Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasNotificationPermission) SuccessGreen else MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = strings.notificationsPermissionTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (hasNotificationPermission) {
                        Text(
                            text = strings.notificationsPermissionEnabled,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SuccessGreen
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Secondary3DButton(
                            text = strings.notificationsPermissionRequest,
                            icon = Icons.Rounded.NotificationsActive,
                            minHeight = 48.dp,
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_notifications_permission_button")
                        )
                    }
                }
            }

            // Personal Profile & Role Management Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.personalInfoSection,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; validationErrors = validationErrors - "name" },
                        label = { Text(strings.fullNameLabel) },
                        placeholder = { Text(strings.fullNamePlaceholder) },
                        isError = validationErrors["name"] != null,
                        supportingText = validationErrors["name"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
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
                        onValueChange = { phoneNumber = it; validationErrors = validationErrors - "profilePhone" },
                        label = { Text(strings.phoneNumberLabel) },
                        placeholder = { Text(strings.phonePlaceholder) },
                        isError = validationErrors["profilePhone"] != null,
                        supportingText = validationErrors["profilePhone"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; validationErrors = validationErrors - "email" },
                        label = { Text(strings.emailOptionalLabel) },
                        isError = validationErrors["email"] != null,
                        supportingText = validationErrors["email"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    CityDropdownField(
                        label = strings.homeCityLabel,
                        selectedCity = homeCity,
                        cities = availableCities,
                        placeholder = strings.selectCityHint,
                        language = language,
                        dropdownTitle = strings.chooseHomeCityTitle,
                        searchPlaceholder = strings.cityDropdownSearchPlaceholder,
                        emptySearchText = strings.noCitiesFoundText,
                        allowClear = true,
                        clearLabel = strings.clearCitySelection,
                        onClear = { homeCity = null },
                        testTag = "profile_home_city",
                        onCitySelected = { chosen ->
                            homeCity = chosen
                            onAddCustomCity(chosen)
                        }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = strings.roleManagementSection,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    UserRole.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { role = option }
                                .padding(vertical = 4.dp)
                                .testTag("profile_role_${option.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = role == option, onClick = { role = option })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = strings.roleName(option), style = MaterialTheme.typography.bodyLarge)
                                if (option == UserRole.BOTH) {
                                    Text(
                                        text = strings.roleBothDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Secondary3DButton(
                        text = strings.saveProfileButton,
                        icon = Icons.Rounded.Save,
                        enabled = !isSavingProfile,
                        minHeight = 50.dp,
                        onClick = {
                            statusBanner = null
                            errorBanner = null
                            val errs = ListingValidator.validateProfileUpdate(fullName, phoneNumber, email)
                            validationErrors = errs
                            if (errs.isEmpty()) {
                                isSavingProfile = true
                                coroutineScope.launch {
                                    val res = onSaveProfile(
                                        activeUser.copy(
                                            fullName = fullName.trim(),
                                            companyName = companyName.trim(),
                                            phoneNumber = phoneNumber.trim(),
                                            email = email.trim(),
                                            homeCity = homeCity,
                                            role = role
                                        )
                                    )
                                    isSavingProfile = false
                                    res.onSuccess {
                                        statusBanner = strings.profileSavedMessage
                                    }.onFailure { err ->
                                        errorBanner = friendlyFirestoreErrorMessage(err, strings)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    )

                    if (!activeUser.isAnonymous) {
                        TactileSecondaryButton(
                            text = strings.logoutButton,
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            isDestructive = true,
                            minHeight = 48.dp,
                            onClick = {
                                statusBanner = null
                                errorBanner = null
                                onLogout()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("logout_button")
                        )
                    }

                    TactileSecondaryButton(
                        text = strings.deleteAccountButton,
                        icon = Icons.Rounded.DeleteForever,
                        isDestructive = true,
                        enabled = !isDeletingAccount,
                        minHeight = 48.dp,
                        onClick = { showDeleteAccountDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_button")
                    )
                }
            }

            // Shortcuts & Support Card
            Elevated3DCard(
                cornerRadius = 20.dp,
                restingElevation = 5.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileActionRow(
                        icon = Icons.Rounded.Bookmark,
                        title = "${strings.favoritesShortcutTitle} ($favoritesCount)",
                        onClick = onNavigateToFavorites,
                        testTag = "profile_favorites_link"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileActionRow(
                        icon = Icons.Rounded.Inventory2,
                        title = "${strings.myPublishedSummary} ($myListingsCount)",
                        onClick = onNavigateToMyListings,
                        testTag = "profile_my_listings_link"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileActionRow(
                        icon = Icons.Rounded.HelpOutline,
                        title = strings.helpAndSupportTitle,
                        onClick = { showHelpDialog = true },
                        testTag = "profile_help_button"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileActionRow(
                        icon = Icons.Rounded.Policy,
                        title = strings.termsAndPrivacyTitle,
                        onClick = { showTermsDialog = true },
                        testTag = "profile_terms_button"
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            title = { Text(strings.deleteAccountConfirmTitle) },
            text = { Text(strings.deleteAccountConfirmMessage) },
            confirmButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = {
                        isDeletingAccount = true
                        coroutineScope.launch {
                            val res = onDeleteAccount()
                            isDeletingAccount = false
                            showDeleteAccountDialog = false
                            res.onSuccess {
                                onShowMessage(strings.deleteAccountSuccess)
                            }.onFailure { err ->
                                errorBanner = friendlyFirestoreErrorMessage(err, strings)
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.confirmDelete)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = { showDeleteAccountDialog = false }
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(strings.helpAndSupportTitle) },
            text = { Text(strings.helpAndSupportBody) },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text(strings.closeButton) }
            }
        )
    }

    if (showAccountCollisionDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLinkingGoogle) showAccountCollisionDialog = false },
            title = { Text(strings.googleSignInTitle) },
            text = { Text(strings.linkGoogleCollisionError) },
            confirmButton = {
                TextButton(
                    enabled = !isLinkingGoogle,
                    onClick = {
                        isLinkingGoogle = true
                        coroutineScope.launch {
                            val res = onSwitchToGoogleAccount()
                            isLinkingGoogle = false
                            showAccountCollisionDialog = false
                            res.onFailure { err ->
                                if (err !is GetCredentialCancellationException) {
                                    errorBanner = "${strings.googleSignInFailedPrefix} ${err.localizedMessage.orEmpty()}"
                                }
                            }
                        }
                    }
                ) {
                    Text(strings.switchToGoogleAccountButton)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isLinkingGoogle,
                    onClick = { showAccountCollisionDialog = false }
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(strings.termsAndPrivacyTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.termsAndPrivacyBody)
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://dreamanime4u-ctrl.github.io/RetourCargo/privacy-policy.html")
                                    )
                                )
                            }
                        }
                    ) {
                        Text(strings.privacyPolicyLinkLabel)
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://dreamanime4u-ctrl.github.io/RetourCargo/delete-account.html")
                                    )
                                )
                            }
                        }
                    ) {
                        Text(strings.accountDeletionLinkLabel)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text(strings.closeButton) }
            }
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
