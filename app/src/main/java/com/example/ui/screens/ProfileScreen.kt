package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.MoroccanCity
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.domain.ListingValidator
import com.example.domain.ValidationError
import com.example.ui.components.CityPickerBottomSheet
import com.example.ui.components.CitySelectorField
import com.example.ui.components.Elevated3DCard
import com.example.ui.components.Primary3DButton
import com.example.ui.components.Secondary3DButton
import com.example.ui.components.Tactile3DChip
import com.example.ui.components.TactileSecondaryButton
import com.example.ui.localization.AppStrings
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import kotlinx.coroutines.launch

private enum class AuthTab { LOGIN, REGISTER }

@Composable
fun ProfileScreen(
    activeUser: UserAccount,
    availableCities: List<MoroccanCity>,
    language: AppLanguage,
    myListingsCount: Int,
    favoritesCount: Int,
    strings: AppStrings,
    onRegister: suspend (
        fullName: String,
        companyName: String,
        phoneNumber: String,
        email: String,
        password: String,
        homeCity: MoroccanCity?,
        role: UserRole
    ) -> Result<UserAccount>,
    onLogin: suspend (identifier: String, password: String) -> Result<UserAccount>,
    onLogout: () -> Unit,
    onSaveProfile: suspend (UserAccount) -> Result<Unit>,
    onLanguageChange: (AppLanguage) -> Unit,
    onAddCustomCity: (MoroccanCity) -> Unit,
    onNavigateToMyListings: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    var authTab by remember { mutableStateOf(AuthTab.REGISTER) }
    var loginIdentifier by remember { mutableStateOf("") }
    var authPassword by remember { mutableStateOf("") }
    var authErrorText by remember { mutableStateOf<String?>(null) }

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
    var showCityPicker by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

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

            // Language Selection Card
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
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = strings.languageSection,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Tactile3DChip(
                            text = strings.languageArabicLabel,
                            selected = language == AppLanguage.ARABIC,
                            onClick = { onLanguageChange(AppLanguage.ARABIC) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lang_arabic_button")
                        )
                        Tactile3DChip(
                            text = strings.languageFrenchLabel,
                            selected = language == AppLanguage.FRENCH,
                            onClick = { onLanguageChange(AppLanguage.FRENCH) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lang_french_button")
                        )
                    }
                }
            }

            // Auth Card (when Guest) or Active Account Summary + Logout
            if (!activeUser.isLoggedIn) {
                Elevated3DCard(
                    cornerRadius = 20.dp,
                    restingElevation = 5.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.guestModeNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = authTab == AuthTab.LOGIN,
                                onClick = {
                                    authTab = AuthTab.LOGIN
                                    authErrorText = null
                                    validationErrors = emptyMap()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("auth_tab_login")
                            ) {
                                Text(strings.loginTab)
                            }
                            SegmentedButton(
                                selected = authTab == AuthTab.REGISTER,
                                onClick = {
                                    authTab = AuthTab.REGISTER
                                    authErrorText = null
                                    validationErrors = emptyMap()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("auth_tab_register")
                            ) {
                                Text(strings.registerTab)
                            }
                        }

                        if (authTab == AuthTab.LOGIN) {
                            OutlinedTextField(
                                value = loginIdentifier,
                                onValueChange = { loginIdentifier = it; authErrorText = null },
                                label = { Text(strings.loginIdentifierLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_identifier_input")
                            )
                            OutlinedTextField(
                                value = authPassword,
                                onValueChange = { authPassword = it; authErrorText = null },
                                label = { Text(strings.passwordLabel) },
                                visualTransformation = PasswordVisualTransformation(),
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )
                            authErrorText?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Secondary3DButton(
                                text = strings.loginButton,
                                icon = Icons.AutoMirrored.Rounded.Login,
                                minHeight = 50.dp,
                                onClick = {
                                    coroutineScope.launch {
                                        val res = onLogin(loginIdentifier, authPassword)
                                        if (res.isSuccess) {
                                            authPassword = ""
                                            authErrorText = null
                                            statusBanner = strings.authSuccessLogin
                                        } else {
                                            authErrorText = strings.authErrorInvalid
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_submit_button")
                            )
                        } else {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text(strings.fullNameLabel) },
                                isError = validationErrors["name"] != null,
                                supportingText = validationErrors["name"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input")
                            )
                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { phoneNumber = it },
                                label = { Text(strings.phoneNumberLabel) },
                                isError = validationErrors["phone"] != null,
                                supportingText = validationErrors["phone"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_phone_input")
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text(strings.emailOptionalLabel) },
                                isError = validationErrors["email"] != null,
                                supportingText = validationErrors["email"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = authPassword,
                                onValueChange = { authPassword = it; authErrorText = null },
                                label = { Text(strings.passwordLabel) },
                                isError = validationErrors["password"] != null,
                                supportingText = validationErrors["password"]?.let { { Text(strings.validationMessage(it) ?: "") } },
                                visualTransformation = PasswordVisualTransformation(),
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_password_input")
                            )
                            authErrorText?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Primary3DButton(
                                text = strings.registerButton,
                                icon = Icons.Rounded.PersonAdd,
                                minHeight = 50.dp,
                                onClick = {
                                    val errs = ListingValidator.validateRegistration(fullName, phoneNumber, email, authPassword)
                                    validationErrors = errs
                                    if (errs.isEmpty()) {
                                        coroutineScope.launch {
                                            val res = onRegister(fullName, companyName, phoneNumber, email, authPassword, homeCity, role)
                                            if (res.isSuccess) {
                                                authPassword = ""
                                                authErrorText = null
                                                statusBanner = strings.authSuccessRegister
                                            } else {
                                                authErrorText = strings.authErrorDuplicate
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_submit_button")
                            )
                        }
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
                        onValueChange = { fullName = it },
                        label = { Text(strings.fullNameLabel) },
                        placeholder = { Text(strings.fullNamePlaceholder) },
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
                        onValueChange = { phoneNumber = it },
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

                    CitySelectorField(
                        label = strings.homeCityLabel,
                        city = homeCity,
                        placeholder = strings.selectCityHint,
                        language = language,
                        testTag = "profile_home_city",
                        onClick = { showCityPicker = true }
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
                        minHeight = 50.dp,
                        onClick = {
                            if (phoneNumber.isNotBlank() && !ListingValidator.isValidMoroccanOrIntlPhone(phoneNumber)) {
                                validationErrors = mapOf("profilePhone" to ValidationError.INVALID_PHONE)
                                return@Secondary3DButton
                            }
                            validationErrors = emptyMap()
                            coroutineScope.launch {
                                onSaveProfile(
                                    activeUser.copy(
                                        fullName = fullName.trim(),
                                        companyName = companyName.trim(),
                                        phoneNumber = phoneNumber.trim(),
                                        email = email.trim(),
                                        homeCity = homeCity,
                                        role = role
                                    )
                                )
                                statusBanner = strings.profileSavedMessage
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    )

                    if (activeUser.isLoggedIn) {
                        TactileSecondaryButton(
                            text = strings.logoutButton,
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            isDestructive = true,
                            minHeight = 48.dp,
                            onClick = {
                                onLogout()
                                statusBanner = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("logout_button")
                        )
                    }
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

            // Honest Firebase readiness note
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.firebaseArchitectureNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCityPicker) {
        CityPickerBottomSheet(
            cities = availableCities,
            language = language,
            strings = strings,
            selectedCity = homeCity,
            allowClear = true,
            onCitySelected = { homeCity = it },
            onCustomCityAdded = onAddCustomCity,
            onDismiss = { showCityPicker = false }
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

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(strings.termsAndPrivacyTitle) },
            text = { Text(strings.termsAndPrivacyBody) },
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
            .height(56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
