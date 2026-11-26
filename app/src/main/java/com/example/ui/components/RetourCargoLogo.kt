package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OrangeAccent

/**
 * Custom RetourCargo brand emblem combining a cargo truck silhouette
 * and a curved return-direction arrow.
 */
@Composable
fun RetourCargoLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    backgroundColor: Color = NavyPrimary,
    truckColor: Color = Color.White,
    arrowColor: Color = OrangeAccent
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.74f)) {
            val w = this.size.width
            val h = this.size.height

            // Return arrow arc above the truck (pointing back)
            val strokeWidth = w * 0.10f
            val arcPath = Path().apply {
                moveTo(w * 0.84f, h * 0.34f)
                cubicTo(
                    w * 0.72f, h * 0.04f,
                    w * 0.28f, h * 0.04f,
                    w * 0.16f, h * 0.30f
                )
            }
            drawPath(
                path = arcPath,
                color = arrowColor,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            // Arrow head on the left end of the return arc
            val arrowHead = Path().apply {
                moveTo(w * 0.12f, h * 0.16f)
                lineTo(w * 0.15f, h * 0.32f)
                lineTo(w * 0.31f, h * 0.29f)
            }
            drawPath(
                path = arrowHead,
                color = arrowColor,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Cargo container box
            drawRoundRect(
                color = truckColor,
                topLeft = Offset(w * 0.10f, h * 0.40f),
                size = Size(w * 0.52f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )

            // Truck cab
            val cabPath = Path().apply {
                moveTo(w * 0.64f, h * 0.46f)
                lineTo(w * 0.80f, h * 0.46f)
                lineTo(w * 0.90f, h * 0.58f)
                lineTo(w * 0.90f, h * 0.76f)
                lineTo(w * 0.64f, h * 0.76f)
                close()
            }
            drawPath(path = cabPath, color = truckColor)

            // Cab window cut-out
            drawRoundRect(
                color = backgroundColor,
                topLeft = Offset(w * 0.69f, h * 0.51f),
                size = Size(w * 0.14f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )

            // Wheels
            val wheelRadius = w * 0.085f
            drawCircle(
                color = arrowColor,
                radius = wheelRadius,
                center = Offset(w * 0.27f, h * 0.80f)
            )
            drawCircle(
                color = arrowColor,
                radius = wheelRadius,
                center = Offset(w * 0.76f, h * 0.80f)
            )
        }
    }
}

@Composable
fun RetourCargoWordmark(
    subtitle: String? = null,
    onLightBackground: Boolean = true,
    logoSize: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RetourCargoLogoMark(
            size = logoSize,
            backgroundColor = if (onLightBackground) NavyPrimary else Color.White.copy(alpha = 0.16f)
        )
        Column {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Retour",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (onLightBackground) NavyPrimary else Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Cargo",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OrangeAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onLightBackground) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        Color.White.copy(alpha = 0.86f)
                    },
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
    }
}
