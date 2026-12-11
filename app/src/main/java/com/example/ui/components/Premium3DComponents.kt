package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardShadowTint
import com.example.ui.theme.GreenBevelDark
import com.example.ui.theme.GreenGradientBottom
import com.example.ui.theme.GreenGradientMid
import com.example.ui.theme.GreenGradientTop
import com.example.ui.theme.GreenShadowTint
import com.example.ui.theme.NavyBevelDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyGradientBottom
import com.example.ui.theme.NavyGradientMid
import com.example.ui.theme.NavyGradientTop
import com.example.ui.theme.NavyShadowTint
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeAccentDark
import com.example.ui.theme.OrangeBevelDark
import com.example.ui.theme.OrangeGradientBottom
import com.example.ui.theme.OrangeGradientMid
import com.example.ui.theme.OrangeGradientTop
import com.example.ui.theme.OrangeShadowTint
import com.example.ui.theme.SurfaceBevelEdge
import com.example.ui.theme.SurfaceGradientBottom
import com.example.ui.theme.SurfaceGradientTop
import com.example.ui.theme.WhatsAppBevelDark
import com.example.ui.theme.WhatsAppGradientBottom
import com.example.ui.theme.WhatsAppGradientMid
import com.example.ui.theme.WhatsAppGradientTop
import com.example.ui.theme.WhatsAppShadowTint

private const val PRESS_ANIM_MS = 150

/**
 * Core tactile 3D surface container with multi-layer soft shadow, subtle bottom bevel lip,
 * vertical gradient body, bright upper-edge highlight, and smooth 150ms press feedback.
 */
@Composable
private fun Tactile3DButtonBase(
    onClick: () -> Unit,
    gradientColors: List<Color>,
    bevelColor: Color,
    shadowColor: Color,
    contentColor: Color,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    restingElevation: Dp = 8.dp,
    restingBevel: Dp = 2.5.dp,
    minHeight: Dp = 48.dp,
    topHighlightAlpha: Float = 0.34f,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animSpecDp = tween<Dp>(durationMillis = PRESS_ANIM_MS, easing = FastOutSlowInEasing)
    val animSpecFloat = tween<Float>(durationMillis = PRESS_ANIM_MS, easing = FastOutSlowInEasing)

    val activePressed = isPressed && enabled
    val translationYDp by animateDpAsState(
        targetValue = if (activePressed) 2.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "btn_press_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = when {
            !enabled -> 1.dp
            activePressed -> 2.dp
            else -> restingElevation
        },
        animationSpec = animSpecDp,
        label = "btn_shadow"
    )
    val bevelDp by animateDpAsState(
        targetValue = when {
            !enabled -> 1.dp
            activePressed -> 0.5.dp
            else -> restingBevel
        },
        animationSpec = animSpecDp,
        label = "btn_bevel"
    )
    val scale by animateFloatAsState(
        targetValue = if (activePressed) 0.985f else 1f,
        animationSpec = animSpecFloat,
        label = "btn_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val effectiveColors = if (enabled) {
        gradientColors
    } else {
        gradientColors.map { it.copy(alpha = 0.55f) }
    }
    val effectiveShadow = shadowColor.copy(alpha = if (enabled) 0.42f else 0.14f)
    val effectiveBevel = if (enabled) bevelColor else bevelColor.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .graphicsLayer {
                translationY = translationYDp.toPx()
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = effectiveShadow,
                spotColor = effectiveShadow
            )
            .clip(shape)
            .background(color = effectiveBevel, shape = shape)
            .padding(bottom = bevelDp)
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            contentColor = contentColor,
            border = borderColor?.let { BorderStroke(1.dp, it) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight - restingBevel)
                    .background(Brush.verticalGradient(effectiveColors))
            ) {
                // Subtle upper-edge highlight reflection
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = topHighlightAlpha * 0.35f),
                                    Color.White.copy(alpha = topHighlightAlpha),
                                    Color.White.copy(alpha = topHighlightAlpha * 0.35f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

/**
 * Rich orange gradient 3D primary CTA button with brighter upper edge,
 * soft dark-orange shadow underneath, white icon & crisp label.
 */
@Composable
fun Primary3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 50.dp,
    cornerRadius: Dp = 16.dp
) {
    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = listOf(OrangeGradientTop, OrangeGradientMid, OrangeGradientBottom),
        bevelColor = OrangeBevelDark,
        shadowColor = OrangeShadowTint,
        contentColor = Color.White,
        enabled = enabled,
        cornerRadius = cornerRadius,
        restingElevation = 8.dp,
        restingBevel = 2.5.dp,
        minHeight = minHeight,
        topHighlightAlpha = 0.42f,
        borderColor = Color.White.copy(alpha = 0.22f),
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Deep navy-blue gradient 3D secondary CTA button with subtle blue top highlight,
 * soft navy shadow underneath, and crisp white icon & text.
 */
@Composable
fun Secondary3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 54.dp,
    cornerRadius: Dp = 16.dp
) {
    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom),
        bevelColor = NavyBevelDark,
        shadowColor = NavyShadowTint,
        contentColor = Color.White,
        enabled = enabled,
        cornerRadius = cornerRadius,
        restingElevation = 8.dp,
        restingBevel = 2.5.dp,
        minHeight = minHeight,
        topHighlightAlpha = 0.28f,
        borderColor = Color.White.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Prominent deep-blue 3D Search CTA with soft outer shadow, subtle inner upper highlight,
 * raised appearance, and smooth pressed animation.
 */
@Composable
fun Search3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Search,
    enabled: Boolean = true
) {
    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom),
        bevelColor = NavyBevelDark,
        shadowColor = NavyShadowTint,
        contentColor = Color.White,
        enabled = enabled,
        cornerRadius = 16.dp,
        restingElevation = 9.dp,
        restingBevel = 2.5.dp,
        minHeight = 50.dp,
        topHighlightAlpha = 0.34f,
        borderColor = Color.White.copy(alpha = 0.18f),
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Deep-blue 3D button for direct phone calls, consistent with the app's call-action color.
 */
@Composable
fun BlueCall3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    cornerRadius: Dp = 13.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
) {
    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom),
        bevelColor = NavyBevelDark,
        shadowColor = NavyShadowTint,
        contentColor = Color.White,
        enabled = enabled,
        cornerRadius = cornerRadius,
        restingElevation = 6.dp,
        restingBevel = 2.dp,
        minHeight = minHeight,
        topHighlightAlpha = 0.32f,
        borderColor = Color.White.copy(alpha = 0.2f),
        contentPadding = contentPadding,
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            if (text.isNotBlank()) Spacer(modifier = Modifier.width(6.dp))
        }
        if (text.isNotBlank()) {
            Text(text = text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Emerald green 3D button used for direct call actions on listings and details.
 */
@Composable
fun Success3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    cornerRadius: Dp = 13.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
) {
    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = listOf(GreenGradientTop, GreenGradientMid, GreenGradientBottom),
        bevelColor = GreenBevelDark,
        shadowColor = GreenShadowTint,
        contentColor = Color.White,
        enabled = enabled,
        cornerRadius = cornerRadius,
        restingElevation = 6.dp,
        restingBevel = 2.dp,
        minHeight = minHeight,
        topHighlightAlpha = 0.32f,
        borderColor = Color.White.copy(alpha = 0.2f),
        contentPadding = contentPadding,
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * WhatsApp green 3D button used for direct WhatsApp contact actions on listings and details.
 */
@Composable
fun WhatsApp3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    cornerRadius: Dp = 13.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
) {
    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = listOf(WhatsAppGradientTop, WhatsAppGradientMid, WhatsAppGradientBottom),
        bevelColor = WhatsAppBevelDark,
        shadowColor = WhatsAppShadowTint,
        contentColor = Color.White,
        enabled = enabled,
        cornerRadius = cornerRadius,
        restingElevation = 6.dp,
        restingBevel = 2.dp,
        minHeight = minHeight,
        topHighlightAlpha = 0.34f,
        borderColor = Color.White.copy(alpha = 0.22f),
        contentPadding = contentPadding,
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            if (text.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
        if (text.isNotBlank()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Soft elevated pearl-white 3D button for secondary actions (Details, Edit, Matches, Delete, Logout).
 */
@Composable
fun TactileSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    cornerRadius: Dp = 13.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
) {
    val contentTint = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val borderTint = if (isDestructive) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.32f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    val gradient = if (isDestructive) {
        listOf(Color(0xFFFFF8F8), Color(0xFFFFEFEF))
    } else {
        listOf(SurfaceGradientTop, SurfaceGradientBottom)
    }
    val bevel = if (isDestructive) Color(0xFFE8C2C2) else SurfaceBevelEdge
    val shadow = if (isDestructive) MaterialTheme.colorScheme.error else CardShadowTint

    Tactile3DButtonBase(
        onClick = onClick,
        gradientColors = gradient,
        bevelColor = bevel,
        shadowColor = shadow,
        contentColor = contentTint,
        enabled = enabled,
        cornerRadius = cornerRadius,
        restingElevation = 4.dp,
        restingBevel = 1.5.dp,
        minHeight = minHeight,
        topHighlightAlpha = 0.85f,
        borderColor = borderTint,
        contentPadding = contentPadding,
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = text.ifBlank { null },
                tint = contentTint,
                modifier = Modifier.size(17.dp)
            )
            if (text.isNotBlank()) {
                Spacer(modifier = Modifier.width(5.dp))
            }
        }
        if (text.isNotBlank()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Elevated interactive 3D card for prominent actions and tactile callouts.
 * Features multi-layer soft shadows, vertical gradient surface, subtle upper-edge highlight,
 * and smooth 150ms press-down animation.
 */
@Composable
fun ElevatedActionCard(
    onClick: () -> Unit,
    gradientColors: List<Color>,
    bevelColor: Color,
    shadowColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    restingElevation: Dp = 7.dp,
    minHeight: Dp = 140.dp,
    topHighlightAlpha: Float = 0.40f,
    borderColor: Color = Color.White.copy(alpha = 0.22f),
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animSpecDp = tween<Dp>(durationMillis = PRESS_ANIM_MS, easing = FastOutSlowInEasing)
    val animSpecFloat = tween<Float>(durationMillis = PRESS_ANIM_MS, easing = FastOutSlowInEasing)

    val translationYDp by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "action_card_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 2.dp else restingElevation,
        animationSpec = animSpecDp,
        label = "action_card_shadow"
    )
    val bevelDp by animateDpAsState(
        targetValue = if (isPressed) 0.5.dp else 2.dp,
        animationSpec = animSpecDp,
        label = "action_card_bevel"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = animSpecFloat,
        label = "action_card_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .graphicsLayer {
                translationY = translationYDp.toPx()
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor.copy(alpha = 0.34f),
                spotColor = shadowColor.copy(alpha = 0.42f)
            )
            .clip(shape)
            .background(bevelColor, shape)
            .padding(bottom = bevelDp)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = topHighlightAlpha * 0.35f),
                                    Color.White.copy(alpha = topHighlightAlpha),
                                    Color.White.copy(alpha = topHighlightAlpha * 0.35f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = content
                )
            }
        }
    }
}

/**
 * Standard elevated 3D container card with soft shadow, subtle surface highlight,
 * crisp outline separation, and optional click press-down feedback.
 */
@Composable
fun Elevated3DCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 20.dp,
    restingElevation: Dp = 5.dp,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f),
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animSpecDp = tween<Dp>(durationMillis = PRESS_ANIM_MS, easing = FastOutSlowInEasing)

    val translationYDp by animateDpAsState(
        targetValue = if (onClick != null && isPressed) 1.5.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "card_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (onClick != null && isPressed) 2.dp else restingElevation,
        animationSpec = animSpecDp,
        label = "card_shadow"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = translationYDp.toPx()
            }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = CardShadowTint.copy(alpha = 0.18f),
                spotColor = CardShadowTint.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(SurfaceBevelEdge.copy(alpha = 0.6f), shape)
            .padding(bottom = 1.5.dp)
    ) {
        if (onClick != null) {
            Surface(
                onClick = onClick,
                interactionSource = interactionSource,
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(SurfaceGradientTop, SurfaceGradientBottom)))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.TopCenter)
                            .background(Color.White.copy(alpha = 0.9f))
                    )
                    Column(modifier = Modifier.fillMaxWidth(), content = content)
                }
            }
        } else {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(SurfaceGradientTop, SurfaceGradientBottom)))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.TopCenter)
                            .background(Color.White.copy(alpha = 0.9f))
                    )
                    Column(modifier = Modifier.fillMaxWidth(), content = content)
                }
            }
        }
    }
}

/**
 * Tactile 3D icon button for swap actions, favorites, header icons, and filter toggles.
 * Enforces 48dp minimum touch target size.
 */
@Composable
fun Tactile3DIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(SurfaceGradientTop, SurfaceGradientBottom),
    shadowColor: Color = CardShadowTint,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f),
    shape: Shape = CircleShape,
    size: Dp = 48.dp,
    badgeCount: Int = 0,
    iconModifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animSpecDp = tween<Dp>(durationMillis = 140, easing = FastOutSlowInEasing)

    val translationYDp by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "icon_btn_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 5.dp,
        animationSpec = animSpecDp,
        label = "icon_btn_shadow"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer { translationY = translationYDp.toPx() }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor.copy(alpha = 0.30f),
                spotColor = shadowColor.copy(alpha = 0.36f)
            )
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                if (badgeCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = OrangeAccent, contentColor = Color.White) {
                                Text(badgeCount.toString())
                            }
                        }
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            tint = iconTint,
                            modifier = iconModifier.size(22.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = iconTint,
                        modifier = iconModifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Subtle tactile 3D chip for filters, statuses, and options.
 */
@Composable
fun Tactile3DChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color? = null,
    accentOrange: Boolean = false,
    allowTextWrap: Boolean = false,
    compactText: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animSpecDp = tween<Dp>(durationMillis = 140, easing = FastOutSlowInEasing)

    val translationYDp by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "chip_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            selected -> 4.dp
            else -> 2.dp
        },
        animationSpec = animSpecDp,
        label = "chip_shadow"
    )

    val gradient = when {
        selected && accentOrange -> listOf(OrangeGradientTop, OrangeGradientBottom)
        selected -> listOf(NavyGradientTop, NavyGradientMid)
        else -> listOf(SurfaceGradientTop, SurfaceGradientBottom)
    }
    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    val border = if (selected) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    val shadowColor = when {
        selected && accentOrange -> OrangeShadowTint
        selected -> NavyShadowTint
        else -> CardShadowTint
    }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .graphicsLayer { translationY = translationYDp.toPx() }
            .shadow(
                elevation = shadowDp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor.copy(alpha = if (selected) 0.35f else 0.14f),
                spotColor = shadowColor.copy(alpha = if (selected) 0.42f else 0.18f)
            )
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            border = border
        ) {
            Row(
                modifier = (if (compactText) Modifier.fillMaxWidth() else Modifier)
                    .background(Brush.verticalGradient(gradient))
                    .padding(horizontal = if (compactText) 6.dp else 11.dp, vertical = if (compactText) 7.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactText) 4.dp else 6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (selected) textColor else (leadingIconTint ?: textColor),
                        modifier = Modifier.size(if (compactText) 17.dp else 16.dp)
                    )
                }
                Text(
                    text = text,
                    modifier = if (compactText) Modifier.weight(1f) else Modifier,
                    style = (if (compactText) MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp) else MaterialTheme.typography.labelLarge).copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = if (allowTextWrap) 2 else 1,
                    softWrap = allowTextWrap,
                    overflow = if (allowTextWrap) TextOverflow.Clip else TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Elevated bottom navigation bar container that handles system navigation bar insets safely.
 */
@Composable
fun PremiumBottomNavigationBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Tactile 3D segmented tab for switching between truck offers and cargo requests.
 */
@Composable
fun Tactile3DSegmentTab(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentOrange: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animSpecDp = tween<Dp>(durationMillis = 140, easing = FastOutSlowInEasing)

    val translationYDp by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 0.dp,
        animationSpec = animSpecDp,
        label = "seg_tab_offset"
    )
    val shadowDp by animateDpAsState(
        targetValue = when {
            isPressed && selected -> 1.5.dp
            selected -> 5.dp
            else -> 0.dp
        },
        animationSpec = animSpecDp,
        label = "seg_tab_shadow"
    )

    val gradient = when {
        selected && accentOrange -> listOf(OrangeGradientTop, OrangeGradientMid, OrangeGradientBottom)
        selected -> listOf(NavyGradientTop, NavyGradientMid, NavyGradientBottom)
        else -> listOf(Color.Transparent, Color.Transparent)
    }
    val shadowColor = if (accentOrange) OrangeShadowTint else NavyShadowTint
    val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { translationY = translationYDp.toPx() }
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = shadowDp,
                        shape = shape,
                        clip = false,
                        ambientColor = shadowColor.copy(alpha = 0.35f),
                        spotColor = shadowColor.copy(alpha = 0.42f)
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            border = if (selected) BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)) else null,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(gradient))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Premium 3D bottom navigation item.
 * Selected state becomes more prominent with an elevated orange highlight pill,
 * subtle top-edge light reflection, white icon, and crisp label.
 */
@Composable
fun PremiumNavigationItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animSpecDp = tween<Dp>(durationMillis = 160, easing = FastOutSlowInEasing)
    val animSpecFloat = tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)

    val pillElevation by animateDpAsState(
        targetValue = when {
            selected && isPressed -> 2.dp
            selected -> 6.dp
            else -> 0.dp
        },
        animationSpec = animSpecDp,
        label = "nav_pill_elevation"
    )
    val translationYDp by animateDpAsState(
        targetValue = when {
            isPressed -> 1.5.dp
            selected -> (-1.5).dp
            else -> 0.dp
        },
        animationSpec = animSpecDp,
        label = "nav_item_offset"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = animSpecFloat,
        label = "nav_icon_scale"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) OrangeAccent else MaterialTheme.colorScheme.primary,
        animationSpec = tween(durationMillis = 160),
        label = "nav_label_color"
    )

    val pillShape = RoundedCornerShape(14.dp)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
            .graphicsLayer { translationY = translationYDp.toPx() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .width(54.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(
                                    elevation = pillElevation,
                                    shape = pillShape,
                                    clip = false,
                                    ambientColor = OrangeShadowTint.copy(alpha = 0.45f),
                                    spotColor = OrangeShadowTint.copy(alpha = 0.55f)
                                )
                                .clip(pillShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(OrangeGradientTop, OrangeGradientMid, OrangeGradientBottom)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.28f), pillShape)
                        } else {
                            Modifier
                                .clip(pillShape)
                                .background(Color.Transparent)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val iconTint = if (selected) Color.White else MaterialTheme.colorScheme.primary
                val iconVector = if (selected) selectedIcon else unselectedIcon

                if (badgeCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = if (selected) MaterialTheme.colorScheme.primary else OrangeAccent,
                                contentColor = Color.White
                            ) {
                                Text(badgeCount.toString())
                            }
                        }
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    }
                } else {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Box(
                modifier = Modifier
                    .width(if (selected) 36.dp else 0.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) OrangeAccent else Color.Transparent)
            )
        }
    }
}
