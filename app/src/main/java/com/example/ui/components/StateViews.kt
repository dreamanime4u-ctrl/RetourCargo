package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.WeightUnit
import com.example.data.sample.SampleListingsData
import com.example.ui.localization.AppStrings
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LoadingStateView(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.secondary,
            strokeWidth = 3.5.dp,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Clean vector logistics illustration (no photographic images):
 * depicts location pins, dashed route curve, cargo box, and simplified truck.
 */
@Composable
fun VectorFreightEmptyIllustration(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth(0.75f)
            .height(110.dp)
    ) {
        val w = size.width
        val h = size.height

        // Dashed route arc
        val routePath = Path().apply {
            moveTo(w * 0.14f, h * 0.72f)
            cubicTo(w * 0.35f, h * 0.25f, w * 0.65f, h * 0.25f, w * 0.86f, h * 0.72f)
        }
        drawPath(
            path = routePath,
            color = OrangeAccent,
            style = Stroke(
                width = 6f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 14f))
            )
        )

        // Origin & Destination pins
        drawCircle(color = NavyPrimary, radius = 14f, center = Offset(w * 0.14f, h * 0.72f))
        drawCircle(color = Color.White, radius = 6f, center = Offset(w * 0.14f, h * 0.72f))

        drawCircle(color = SuccessGreen, radius = 14f, center = Offset(w * 0.86f, h * 0.72f))
        drawCircle(color = Color.White, radius = 6f, center = Offset(w * 0.86f, h * 0.72f))

        // Center simplified truck + cargo box
        drawRoundRect(
            color = NavyPrimary,
            topLeft = Offset(w * 0.34f, h * 0.44f),
            size = Size(w * 0.22f, h * 0.26f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = OrangeAccent,
            topLeft = Offset(w * 0.57f, h * 0.52f),
            size = Size(w * 0.10f, h * 0.18f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawCircle(color = NavyPrimary, radius = 10f, center = Offset(w * 0.41f, h * 0.73f))
        drawCircle(color = NavyPrimary, radius = 10f, center = Offset(w * 0.62f, h * 0.73f))
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Elevated3DCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        restingElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VectorFreightEmptyIllustration()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Primary3DButton(
                    text = actionLabel,
                    onClick = onAction,
                    minHeight = 50.dp,
                    modifier = Modifier.testTag("empty_state_action_button")
                )
            }
        }
    }
}

@Composable
fun ErrorStateView(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Secondary3DButton(
                text = retryLabel,
                icon = Icons.Rounded.Refresh,
                onClick = onRetry,
                minHeight = 50.dp,
                modifier = Modifier.testTag("retry_button")
            )
        }
    }
}

@Composable
fun SampleDataDisclaimerBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun OfflineStatusBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_status_banner"),
        shape = RoundedCornerShape(12.dp),
        color = com.example.ui.theme.WarningAmberContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = com.example.ui.theme.WarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = NavyPrimary
            )
        }
    }
}

@Composable
fun SyncErrorBanner(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sync_error_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = NavyPrimary,
                    containerColor = Color.White.copy(alpha = 0.88f)
                ),
                modifier = Modifier.testTag("sync_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = retryLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AuthSessionErrorBanner(
    message: String,
    retryLabel: String,
    googleSignInLabel: String,
    isRetrying: Boolean,
    onRetry: () -> Unit,
    onGoogleSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("auth_session_error_banner"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth < 300.dp && onGoogleSignIn != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Secondary3DButton(
                            text = retryLabel,
                            icon = Icons.Rounded.Refresh,
                            enabled = !isRetrying,
                            minHeight = 48.dp,
                            onClick = onRetry,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_retry_button")
                        )
                        OutlinedButton(
                            onClick = onGoogleSignIn,
                            enabled = !isRetrying,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = NavyPrimary,
                                containerColor = Color.White.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_google_fallback_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = googleSignInLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Secondary3DButton(
                            text = retryLabel,
                            icon = Icons.Rounded.Refresh,
                            enabled = !isRetrying,
                            minHeight = 48.dp,
                            onClick = onRetry,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("guest_retry_button")
                        )
                        if (onGoogleSignIn != null) {
                            OutlinedButton(
                                onClick = onGoogleSignIn,
                                enabled = !isRetrying,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = NavyPrimary,
                                    containerColor = Color.White.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guest_google_fallback_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = googleSignInLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DemoListingsBannerWithToggle(
    bannerText: String,
    toggleLabel: String,
    showDemoListings: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("demo_listings_toggle_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = toggleLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Switch(
                    checked = showDemoListings,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("demo_listings_switch")
                )
            }
            if (showDemoListings) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun LoadMoreFooterButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TactileSecondaryButton(
        text = text,
        icon = Icons.Rounded.ExpandMore,
        onClick = onClick,
        minHeight = 48.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("load_more_listings_button")
    )
}

fun formatFreightDate(
    dateIso: String,
    language: AppLanguage,
    strings: AppStrings
): String {
    if (dateIso == SampleListingsData.dateOffsetIso(0)) return strings.dateToday
    if (dateIso == SampleListingsData.dateOffsetIso(1)) return strings.dateTomorrow
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = parser.parse(dateIso) ?: return dateIso
        val locale = if (language == AppLanguage.ARABIC) Locale("ar", "MA") else Locale("fr", "MA")
        SimpleDateFormat("dd MMM yyyy", locale).format(parsed)
    }.getOrDefault(dateIso)
}

fun formatTimestampDate(millis: Long, language: AppLanguage): String {
    val locale = if (language == AppLanguage.ARABIC) Locale("ar", "MA") else Locale("fr", "MA")
    return SimpleDateFormat("dd MMM yyyy", locale).format(Date(millis))
}

fun formatTons(tons: Double, strings: AppStrings): String {
    val numberStr = if (tons % 1.0 == 0.0) {
        tons.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", tons)
    }
    return "$numberStr ${strings.tonsUnit}"
}

fun formatWeight(value: Double, unit: WeightUnit, strings: AppStrings): String {
    val numberStr = if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
    return "$numberStr ${strings.weightUnitName(unit)}"
}
