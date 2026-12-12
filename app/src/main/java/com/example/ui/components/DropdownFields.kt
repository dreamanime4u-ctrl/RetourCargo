package com.example.ui.components

import android.graphics.Rect as AndroidRect
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.CardShadowTint
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.SurfaceGradientBottom
import com.example.ui.theme.SurfaceGradientTop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class DropdownOption<T>(
    val value: T,
    val label: String,
    val testTag: String? = null
)

enum class DropdownHorizontalAlignment {
    AnchorStart,
    AnchorEnd
}

private class DownwardDropdownPositionProvider(
    private val density: Density,
    private val horizontalAlignment: DropdownHorizontalAlignment = DropdownHorizontalAlignment.AnchorStart,
    private val verticalGapDp: Dp = 4.dp,
    private val screenMarginDp: Dp = 8.dp,
    private val minDownwardSpaceDp: Dp = 96.dp
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val gapPx = with(density) { verticalGapDp.roundToPx() }
        val marginPx = with(density) { screenMarginDp.roundToPx() }
        val minDownwardPx = with(density) { minDownwardSpaceDp.roundToPx() }

        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val rawX = when (horizontalAlignment) {
            DropdownHorizontalAlignment.AnchorStart -> {
                if (layoutDirection == LayoutDirection.Rtl) {
                    anchorBounds.right - popupContentSize.width
                } else {
                    anchorBounds.left
                }
            }

            DropdownHorizontalAlignment.AnchorEnd -> {
                if (layoutDirection == LayoutDirection.Rtl) {
                    anchorBounds.left
                } else {
                    anchorBounds.right - popupContentSize.width
                }
            }
        }
        val x = rawX.coerceIn(marginPx, maxX)

        val availableBelow = (windowSize.height - anchorBounds.bottom - gapPx - marginPx).coerceAtLeast(0)
        val availableAbove = (anchorBounds.top - gapPx - marginPx).coerceAtLeast(0)

        // Always open downward directly below the field whenever space exists; only flip above if practically zero space remains below
        val openBelow = availableBelow >= popupContentSize.height ||
            availableBelow >= minDownwardPx ||
            availableBelow >= availableAbove

        val y = if (openBelow) {
            val maxDownY = (windowSize.height - popupContentSize.height - marginPx)
                .coerceAtLeast(marginPx)
            (anchorBounds.bottom + gapPx).coerceAtMost(maxDownY)
        } else {
            (anchorBounds.top - popupContentSize.height - gapPx)
                .coerceAtLeast(marginPx)
        }

        return IntOffset(x, y)
    }
}

@Composable
fun <T> DownwardDropdownPopup(
    expanded: Boolean,
    options: List<DropdownOption<T>>,
    selectedValue: T,
    onDismissRequest: () -> Unit,
    onOptionSelected: (T) -> Unit,
    anchorBoundsInWindow: Rect?,
    menuTestTag: String,
    popupTitle: String? = null,
    modifier: Modifier = Modifier,
    horizontalAlignment: DropdownHorizontalAlignment = DropdownHorizontalAlignment.AnchorStart,
    maxPreferredHeight: Dp = 300.dp,
    itemTextStyle: TextStyle? = null
) {
    if (!expanded) return

    val density = LocalDensity.current
    val hostView = LocalView.current
    val displayRect = remember { AndroidRect() }
    val windowLocation = remember { IntArray(2) }

    hostView.getWindowVisibleDisplayFrame(displayRect)
    hostView.getLocationInWindow(windowLocation)

    val safeBottomPx = maxOf(
        WindowInsets.navigationBars.getBottom(density),
        WindowInsets.ime.getBottom(density)
    )
    val hostBottomPx = if (hostView.height > 0) windowLocation[1] + hostView.height else 0
    val displayBottomPx = if (displayRect.bottom > 0) displayRect.bottom else hostBottomPx
    val insetAdjustedBottomPx = if (hostBottomPx > 0) (hostBottomPx - safeBottomPx).coerceAtLeast(0) else displayBottomPx
    val effectiveWindowBottomPx = when {
        displayBottomPx > 0 && insetAdjustedBottomPx > 0 -> minOf(displayBottomPx, insetAdjustedBottomPx)
        displayBottomPx > 0 -> displayBottomPx
        else -> insetAdjustedBottomPx
    }

    val gapPx = with(density) { 4.dp.roundToPx() }
    val bottomMarginPx = with(density) { 12.dp.roundToPx() }
    val anchorBottomPx = anchorBoundsInWindow?.bottom?.roundToInt() ?: 0
    val rawAvailableBelowPx = if (anchorBoundsInWindow != null && effectiveWindowBottomPx > 0) {
        (effectiveWindowBottomPx - bottomMarginPx - (anchorBottomPx + gapPx)).coerceAtLeast(0)
    } else {
        with(density) { maxPreferredHeight.roundToPx() }
    }

    val maxPreferredPx = with(density) { maxPreferredHeight.roundToPx() }
    val minDownwardThresholdPx = with(density) { 96.dp.roundToPx() }
    val effectiveMaxHeight = with(density) {
        if (rawAvailableBelowPx >= minDownwardThresholdPx) {
            rawAvailableBelowPx.coerceAtMost(maxPreferredPx).toDp()
        } else {
            maxPreferredHeight
        }
    }

    val positionProvider = remember(density, horizontalAlignment) {
        DownwardDropdownPositionProvider(
            density = density,
            horizontalAlignment = horizontalAlignment
        )
    }

    val resolvedTextStyle = itemTextStyle ?: MaterialTheme.typography.bodyMedium

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = modifier
                .heightIn(max = effectiveMaxHeight)
                .testTag(menuTestTag)
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(scrollState)
            ) {
                if (!popupTitle.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = popupTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                options.forEachIndexed { index, option ->
                    val isSelected = option.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                            .semantics {
                                selected = isSelected
                            }
                            .clickable {
                                onDismissRequest()
                                onOptionSelected(option.value)
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .let { base ->
                                if (option.testTag != null) base.testTag(option.testTag) else base
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = option.label,
                            style = resolvedTextStyle.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 3,
                            softWrap = true,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (index < options.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> RetourCargoDropdownField(
    label: String,
    selectedValue: T,
    options: List<DropdownOption<T>>,
    onOptionSelected: (T) -> Unit,
    leadingIcon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    isSelectedHighlight: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var anchorHeightPx by remember { mutableIntStateOf(0) }
    var anchorBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current
    val hostView = LocalView.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    val selectedLabel = options.firstOrNull { it.value == selectedValue }?.label ?: placeholder

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "dropdown_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 3.dp,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "dropdown_shadow"
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "dropdown_arrow"
    )

    val shape = RoundedCornerShape(14.dp)
    val menuWidthModifier = if (anchorWidthPx > 0) {
        Modifier.width(with(density) { anchorWidthPx.toDp() })
    } else {
        Modifier
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Clip
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .onGloballyPositioned { coordinates ->
                    anchorBoundsInWindow = coordinates.boundsInWindow()
                    anchorWidthPx = coordinates.size.width
                    anchorHeightPx = coordinates.size.height
                }
        ) {
            val safeBottomPx = maxOf(
                WindowInsets.navigationBars.getBottom(density),
                WindowInsets.ime.getBottom(density)
            )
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
                    onClick = {
                        val extraBelowPx = with(density) { 240.dp.toPx() }
                        val anchorBottom = anchorBoundsInWindow?.bottom ?: 0f
                        val availableBelow = (hostView.height - safeBottomPx) - anchorBottom
                        if (hostView.height > 0 && availableBelow < extraBelowPx && anchorWidthPx > 0) {
                            coroutineScope.launch {
                                bringIntoViewRequester.bringIntoView(
                                    Rect(
                                        left = 0f,
                                        top = 0f,
                                        right = anchorWidthPx.toFloat(),
                                        bottom = anchorHeightPx.toFloat() + extraBelowPx
                                    )
                                )
                            }
                        }
                        expanded = true
                    },
                    interactionSource = interactionSource,
                    shape = shape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (expanded || errorText != null) 1.5.dp else 1.dp,
                        color = when {
                            errorText != null -> MaterialTheme.colorScheme.error
                            expanded -> MaterialTheme.colorScheme.secondary
                            isSelectedHighlight -> MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            else -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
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
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                softWrap = true,
                                overflow = TextOverflow.Clip
                            )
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

            DownwardDropdownPopup(
                expanded = expanded,
                options = options,
                selectedValue = selectedValue,
                onDismissRequest = { expanded = false },
                onOptionSelected = onOptionSelected,
                anchorBoundsInWindow = anchorBoundsInWindow,
                menuTestTag = "${testTag}_menu",
                popupTitle = label,
                modifier = menuWidthModifier,
                horizontalAlignment = DropdownHorizontalAlignment.AnchorStart,
                maxPreferredHeight = 300.dp
            )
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
