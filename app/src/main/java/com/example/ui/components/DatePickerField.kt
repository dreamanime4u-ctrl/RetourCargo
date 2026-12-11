package com.example.ui.components

import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.data.model.AppLanguage
import com.example.data.model.MoroccanCity
import com.example.ui.localization.AppStrings
import com.example.ui.theme.CardShadowTint
import com.example.ui.theme.SurfaceGradientBottom
import com.example.ui.theme.SurfaceGradientTop
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun CityDropdownField(
    label: String,
    selectedCity: MoroccanCity?,
    cities: List<MoroccanCity>,
    placeholder: String,
    language: AppLanguage,
    onCitySelected: (MoroccanCity) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    dropdownTitle: String = label,
    searchPlaceholder: String = if (language == AppLanguage.ARABIC) {
        "ابحث عن مدينة بكتابة اسمها..."
    } else {
        "Rechercher une ville par son nom..."
    },
    emptySearchText: String = if (language == AppLanguage.ARABIC) {
        "لم يتم العثور على مدينة"
    } else {
        "Aucune ville trouvée"
    },
    errorText: String? = null,
    isError: Boolean = false,
    leadingIcon: ImageVector = Icons.Rounded.LocationOn,
    leadingIconTint: Color = if (selectedCity != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
    leadingContainerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
    compact: Boolean = false,
    allowClear: Boolean = false,
    clearLabel: String = "",
    onClear: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    var anchorBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    val filteredCities = remember(searchQuery, cities) {
        cities.filter { it.matchesQuery(searchQuery) }
    }

    LaunchedEffect(expanded) {
        if (!expanded) {
            searchQuery = ""
        }
    }

    LaunchedEffect(searchQuery) {
        if (expanded && filteredCities.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "city_dropdown_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 3.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "city_dropdown_shadow"
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "city_dropdown_arrow"
    )
    val shape = RoundedCornerShape(14.dp)
    val minHeight = if (compact) 64.dp else 66.dp

    val fieldWidthDp = with(density) { fieldWidthPx.toDp() }
    val popupWidth = (fieldWidthDp * 0.90f).coerceAtLeast(260.dp)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    anchorBoundsInWindow = coords.boundsInWindow()
                }
                .onSizeChanged { fieldWidthPx = it.width }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight)
                    .graphicsLayer { translationY = offsetY.toPx() }
                    .shadow(
                        elevation = shadowDp,
                        shape = shape,
                        clip = false,
                        ambientColor = CardShadowTint.copy(alpha = 0.14f),
                        spotColor = CardShadowTint.copy(alpha = 0.18f)
                    )
            ) {
                val showErrorBorder = isError || errorText != null
                Surface(
                    onClick = {
                        searchQuery = ""
                        expanded = true
                    },
                    interactionSource = interactionSource,
                    shape = shape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (expanded || showErrorBorder) 1.5.dp else 1.dp,
                        color = when {
                            showErrorBorder -> MaterialTheme.colorScheme.error
                            expanded -> MaterialTheme.colorScheme.secondary
                            selectedCity != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            else -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minHeight)
                        .testTag(testTag)
                ) {
                    if (compact) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(SurfaceGradientTop, SurfaceGradientBottom)))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    lineHeight = 17.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = null,
                                    tint = leadingIconTint,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = selectedCity?.displayName(language) ?: placeholder,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (selectedCity != null) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.5.sp
                                    ),
                                    color = if (selectedCity != null) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = if (expanded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .rotate(arrowRotation)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(SurfaceGradientTop, SurfaceGradientBottom)))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(leadingContainerColor, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = null,
                                    tint = leadingIconTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = selectedCity?.displayName(language) ?: placeholder,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (selectedCity != null) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selectedCity != null) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (allowClear && selectedCity != null && onClear != null) {
                                IconButton(
                                    onClick = {
                                        expanded = false
                                        onClear()
                                    },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("${testTag}_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = clearLabel.ifBlank { null },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (expanded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(arrowRotation)
                            )
                        }
                    }
                }
            }

            if (expanded) {
                Dialog(
                    onDismissRequest = { expanded = false },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = false
                    )
                ) {
                    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
                    SideEffect {
                        dialogWindow?.let { window ->
                            window.setDimAmount(0f)
                            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                            @Suppress("DEPRECATION")
                            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                        }
                    }

                    val keyboardController = LocalSoftwareKeyboardController.current
                    val focusRequester = remember { FocusRequester() }
                    val searchInteractionSource = remember { MutableInteractionSource() }
                    val backdropInteractionSource = remember { MutableInteractionSource() }
                    val cardInteractionSource = remember { MutableInteractionSource() }

                    LaunchedEffect(searchInteractionSource) {
                        searchInteractionSource.interactions.collect { interaction ->
                            if (interaction is PressInteraction.Release) {
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            }
                        }
                    }

                    val horizontalPaddingPx = with(density) { 10.dp.roundToPx() }
                    val verticalMarginPx = with(density) { 6.dp.roundToPx() }
                    val safeTopPx = WindowInsets.statusBars.getTop(density)
                    val safeBottomPx = maxOf(
                        WindowInsets.navigationBars.getBottom(density),
                        WindowInsets.ime.getBottom(density)
                    )
                    val anchor = anchorBoundsInWindow

                    Layout(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = backdropInteractionSource,
                                indication = null
                            ) {
                                keyboardController?.hide()
                                expanded = false
                            },
                        content = {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                shadowElevation = 10.dp,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = cardInteractionSource,
                                        indication = null
                                    ) {
                                        // Consume clicks inside the dropdown card so backdrop never dismisses
                                    }
                                    .testTag("${testTag}_menu")
                            ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Clear title identifying the target city field
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = leadingIcon,
                                        contentDescription = null,
                                        tint = leadingIconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = dropdownTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            keyboardController?.hide()
                                            expanded = false
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Real interactive search TextField inside the dropdown
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    interactionSource = searchInteractionSource,
                                    placeholder = {
                                        Text(
                                            text = searchPlaceholder,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    },
                                    trailingIcon = if (searchQuery.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    focusRequester.requestFocus()
                                                },
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .testTag("${testTag}_clear_search")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { keyboardController?.hide() }
                                    ),
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        cursorColor = MaterialTheme.colorScheme.primary,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .focusRequester(focusRequester)
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                keyboardController?.show()
                                            }
                                        }
                                        .testTag("${testTag}_search_input")
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                if (allowClear && selectedCity != null && onClear != null && clearLabel.isNotBlank() && searchQuery.isBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                keyboardController?.hide()
                                                expanded = false
                                                searchQuery = ""
                                                onClear()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("${testTag}_clear_option"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = clearLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }

                                if (filteredCities.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 22.dp)
                                            .testTag("${testTag}_empty_state"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = emptySearchText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .heightIn(max = 320.dp)
                                    ) {
                                        items(filteredCities, key = { it.id }) { city ->
                                            val isSelected = selectedCity?.id == city.id
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                                        } else {
                                                            Color.Transparent
                                                        }
                                                    )
                                                    .clickable {
                                                        keyboardController?.hide()
                                                        expanded = false
                                                        searchQuery = ""
                                                        onCitySelected(city)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                                    .testTag("${testTag}_option_${city.id}"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = if (isSelected) {
                                                        MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = city.displayName(language),
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.secondary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        maxLines = 1,
                                                        textAlign = TextAlign.End,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val region = city.regionName(language)
                                                    if (region.isNotBlank()) {
                                                        Text(
                                                            text = region,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            textAlign = TextAlign.End,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }) { measurables, constraints ->
                        val containerWidth = constraints.maxWidth
                        val containerHeight = constraints.maxHeight
                        val maxAllowedWidthPx = (containerWidth - horizontalPaddingPx * 2).coerceAtLeast(1)
                        val desiredWidthPx = with(density) { popupWidth.roundToPx() }
                            .coerceIn(1, maxAllowedWidthPx)
                        val availableBottomLimit = (containerHeight - safeBottomPx - verticalMarginPx)
                            .coerceAtLeast(safeTopPx + verticalMarginPx)
                        val spaceBelow = if (anchor != null) {
                            (availableBottomLimit - anchor.bottom.roundToInt() - verticalMarginPx).coerceAtLeast(0)
                        } else {
                            (availableBottomLimit - safeTopPx - verticalMarginPx).coerceAtLeast(0)
                        }
                        val spaceAbove = if (anchor != null) {
                            (anchor.top.roundToInt() - safeTopPx - verticalMarginPx).coerceAtLeast(0)
                        } else {
                            0
                        }
                        val minComfortableDownwardPx = with(density) { 150.dp.roundToPx() }
                        val openBelow = anchor == null ||
                            spaceBelow >= minComfortableDownwardPx ||
                            spaceBelow >= spaceAbove

                        val fallbackMinHeightPx = with(density) { 120.dp.roundToPx() }.coerceAtMost(containerHeight)
                        val availableVerticalSpacePx = if (openBelow) spaceBelow else spaceAbove
                        val maxScreenSpanPx = (availableBottomLimit - safeTopPx - verticalMarginPx)
                            .coerceAtLeast(fallbackMinHeightPx)
                        val maxDropdownHeightPx = availableVerticalSpacePx
                            .coerceAtLeast(fallbackMinHeightPx.coerceAtMost(availableVerticalSpacePx.coerceAtLeast(fallbackMinHeightPx)))
                            .coerceAtMost(maxScreenSpanPx)

                        val placeable = measurables.first().measure(
                            constraints.copy(
                                minWidth = desiredWidthPx,
                                maxWidth = desiredWidthPx,
                                minHeight = 0,
                                maxHeight = maxDropdownHeightPx
                            )
                        )

                        val maxX = (containerWidth - placeable.width - horizontalPaddingPx)
                            .coerceAtLeast(horizontalPaddingPx)
                        val rawX = if (anchor != null) {
                            if (layoutDirection == LayoutDirection.Rtl) {
                                anchor.right.roundToInt() - placeable.width
                            } else {
                                anchor.left.roundToInt()
                            }
                        } else {
                            horizontalPaddingPx
                        }
                        val x = rawX.coerceIn(horizontalPaddingPx, maxX)

                        val y = if (anchor != null) {
                            if (openBelow) {
                                (anchor.bottom.roundToInt() + verticalMarginPx)
                                    .coerceAtMost(
                                        (availableBottomLimit - placeable.height)
                                            .coerceAtLeast(safeTopPx + verticalMarginPx)
                                    )
                            } else {
                                (anchor.top.roundToInt() - placeable.height - verticalMarginPx)
                                    .coerceAtLeast(safeTopPx + verticalMarginPx)
                            }
                        } else {
                            safeTopPx + verticalMarginPx
                        }

                        layout(containerWidth, containerHeight) {
                            placeable.place(x, y)
                        }
                    }
                }
            }
        }

        if (errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
fun CitySelectorField(
    label: String,
    city: MoroccanCity?,
    placeholder: String,
    language: AppLanguage,
    errorText: String? = null,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.LocationOn,
    leadingIconTint: Color = if (city != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
    leadingContainerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
    onClear: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "city_field_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 3.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "city_field_shadow"
    )
    val shape = RoundedCornerShape(14.dp)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 66.dp)
                .graphicsLayer { translationY = offsetY.toPx() }
                .shadow(
                    elevation = shadowDp,
                    shape = shape,
                    clip = false,
                    ambientColor = CardShadowTint.copy(alpha = 0.14f),
                    spotColor = CardShadowTint.copy(alpha = 0.18f)
                )
        ) {
            Surface(
                onClick = onClick,
                interactionSource = interactionSource,
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        errorText != null -> MaterialTheme.colorScheme.error
                        city != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 66.dp)
                    .testTag(testTag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(SurfaceGradientTop, SurfaceGradientBottom)))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(leadingContainerColor, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = leadingIconTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = city?.displayName(language) ?: placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (city != null) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (city != null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (city != null && onClear != null) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreightDatePickerField(
    label: String,
    selectedDateIso: String,
    language: AppLanguage,
    strings: AppStrings,
    errorText: String? = null,
    testTag: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "date_field_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 3.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "date_field_shadow"
    )
    val shape = RoundedCornerShape(14.dp)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 66.dp)
                .graphicsLayer { translationY = offsetY.toPx() }
                .shadow(
                    elevation = shadowDp,
                    shape = shape,
                    clip = false,
                    ambientColor = CardShadowTint.copy(alpha = 0.14f),
                    spotColor = CardShadowTint.copy(alpha = 0.18f)
                )
        ) {
            Surface(
                onClick = { showPicker = true },
                interactionSource = interactionSource,
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 66.dp)
                    .testTag(testTag)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(SurfaceGradientTop, SurfaceGradientBottom)))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (label.isNotBlank()) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = if (language == AppLanguage.ARABIC) TextAlign.End else TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Clip
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                            }
                            Text(
                                text = if (selectedDateIso.isNotBlank()) {
                                    formatFreightDate(selectedDateIso, language, strings)
                                } else {
                                    strings.datePick
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = if (language == AppLanguage.ARABIC) TextAlign.End else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                softWrap = true,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
        if (errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showPicker) {
        FreightDatePickerDialog(
            strings = strings,
            onDateSelected = { iso ->
                onDateSelected(iso)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreightDatePickerDialog(
    strings: AppStrings,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        colors = DatePickerDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        onDateSelected(sdf.format(Date(millis)))
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(
                    text = strings.datePick,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    ) {
        // Keep calendar weekday columns, day numbers, and month navigation arrows strictly Left-to-Right
        // even when the rest of the app is rendered in Arabic RTL.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    selectedDayContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedDayContentColor = Color.White,
                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                    todayContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}
