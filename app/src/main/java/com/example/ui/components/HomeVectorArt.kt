package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDark
import com.example.ui.theme.NavyPrimaryLight
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeAccentDark
import com.example.ui.theme.OrangeContainer

/**
 * Curved orange return-arrow encircling a white cargo truck emblem (matching header badge).
 */
@Composable
fun RetourCargoCurvedEmblem(
    size: Dp = 66.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle outer glow ring
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = w * 0.48f,
            center = Offset(w * 0.48f, h * 0.50f)
        )

        // Orange curved return arc sweeping around the truck
        val arcPath = Path().apply {
            moveTo(w * 0.78f, h * 0.74f)
            cubicTo(
                w * 0.34f, h * 0.96f,
                w * 0.04f, h * 0.62f,
                w * 0.14f, h * 0.28f
            )
            cubicTo(
                w * 0.22f, h * 0.06f,
                w * 0.60f, h * 0.04f,
                w * 0.80f, h * 0.20f
            )
        }
        drawPath(
            path = arcPath,
            color = OrangeAccent,
            style = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Return arrowhead
        val arrowHead = Path().apply {
            moveTo(w * 0.68f, h * 0.10f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.67f, h * 0.28f)
            close()
        }
        drawPath(path = arrowHead, color = OrangeAccent)

        // Crisp white cargo box
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.22f, h * 0.32f),
            size = Size(w * 0.44f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Diagonal subtle panel lines on container
        drawLine(
            color = NavyContainer,
            start = Offset(w * 0.28f, h * 0.37f),
            end = Offset(w * 0.28f, h * 0.57f),
            strokeWidth = w * 0.025f
        )
        drawLine(
            color = NavyContainer,
            start = Offset(w * 0.38f, h * 0.37f),
            end = Offset(w * 0.38f, h * 0.57f),
            strokeWidth = w * 0.025f
        )

        // White cab with windshield
        val cabPath = Path().apply {
            moveTo(w * 0.67f, h * 0.38f)
            lineTo(w * 0.80f, h * 0.38f)
            lineTo(w * 0.89f, h * 0.49f)
            lineTo(w * 0.89f, h * 0.63f)
            lineTo(w * 0.67f, h * 0.63f)
            close()
        }
        drawPath(path = cabPath, color = Color.White)
        drawRoundRect(
            color = NavyPrimary,
            topLeft = Offset(w * 0.71f, h * 0.42f),
            size = Size(w * 0.12f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )

        // Chassis & Wheels
        drawRoundRect(
            color = NavyPrimaryDark,
            topLeft = Offset(w * 0.20f, h * 0.62f),
            size = Size(w * 0.69f, h * 0.05f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        listOf(w * 0.33f, w * 0.47f, w * 0.77f).forEach { cx ->
            drawCircle(color = NavyPrimaryDark, radius = w * 0.068f, center = Offset(cx, h * 0.68f))
            drawCircle(color = Color.White, radius = w * 0.032f, center = Offset(cx, h * 0.68f))
        }
    }
}

/**
 * Vector illustration for the Orange "أبحث عن شاحنة" action card:
 * White cargo truck + white magnifying glass.
 */
@Composable
fun SearchTruckHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 122.dp, height = 56.dp)) {
        val w = size.width
        val h = size.height

        // Magnifying glass on left
        val lensCenter = Offset(w * 0.20f, h * 0.42f)
        val lensR = h * 0.24f
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = lensR,
            center = lensCenter
        )
        drawCircle(
            color = Color.White,
            radius = lensR,
            center = lensCenter,
            style = Stroke(width = 4.5f)
        )
        drawLine(
            color = Color.White,
            start = Offset(lensCenter.x + lensR * 0.72f, lensCenter.y + lensR * 0.72f),
            end = Offset(lensCenter.x + lensR * 1.45f, lensCenter.y + lensR * 1.45f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        // Soft ground shadow under truck
        drawOval(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.34f, h * 0.80f),
            size = Size(w * 0.58f, h * 0.12f)
        )

        // White cargo trailer
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.35f, h * 0.18f),
            size = Size(w * 0.40f, h * 0.50f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = OrangeContainer.copy(alpha = 0.65f),
            topLeft = Offset(w * 0.38f, h * 0.24f),
            size = Size(w * 0.33f, h * 0.36f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Cab
        val cabPath = Path().apply {
            moveTo(w * 0.76f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.28f)
            lineTo(w * 0.94f, h * 0.45f)
            lineTo(w * 0.94f, h * 0.68f)
            lineTo(w * 0.76f, h * 0.68f)
            close()
        }
        drawPath(path = cabPath, color = Color.White)
        drawRoundRect(
            color = NavyPrimary,
            topLeft = Offset(w * 0.79f, h * 0.34f),
            size = Size(w * 0.11f, h * 0.14f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Chassis & Wheels
        drawRoundRect(
            color = NavyPrimaryDark,
            topLeft = Offset(w * 0.34f, h * 0.68f),
            size = Size(w * 0.61f, h * 0.07f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        listOf(w * 0.45f, w * 0.58f, w * 0.84f).forEach { cx ->
            drawCircle(color = NavyPrimaryDark, radius = h * 0.115f, center = Offset(cx, h * 0.76f))
            drawCircle(color = Color.White, radius = h * 0.055f, center = Offset(cx, h * 0.76f))
        }
    }
}

/**
 * Vector illustration for the Navy "أوفر شاحنة" action card:
 * Vibrant orange trailer + crisp white/navy truck cab.
 */
@Composable
fun OfferTruckHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 114.dp, height = 56.dp)) {
        val w = size.width
        val h = size.height

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(w * 0.14f, h * 0.80f),
            size = Size(w * 0.72f, h * 0.12f)
        )

        // Orange cargo container
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFB24D), OrangeAccent, OrangeAccentDark)),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.48f, h * 0.52f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Subtle vertical container ribs
        listOf(w * 0.24f, w * 0.34f, w * 0.44f, w * 0.54f).forEach { rx ->
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(rx, h * 0.22f),
                end = Offset(rx, h * 0.62f),
                strokeWidth = 2.5f
            )
        }

        // White cab with orange accent bumper
        val cabPath = Path().apply {
            moveTo(w * 0.63f, h * 0.24f)
            lineTo(w * 0.79f, h * 0.24f)
            lineTo(w * 0.87f, h * 0.44f)
            lineTo(w * 0.87f, h * 0.68f)
            lineTo(w * 0.63f, h * 0.68f)
            close()
        }
        drawPath(path = cabPath, color = Color.White)
        drawRoundRect(
            color = NavyPrimaryLight,
            topLeft = Offset(w * 0.67f, h * 0.31f),
            size = Size(w * 0.14f, h * 0.15f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = OrangeAccent,
            topLeft = Offset(w * 0.78f, h * 0.54f),
            size = Size(w * 0.08f, h * 0.06f),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Chassis & Wheels
        drawRoundRect(
            color = Color(0xFF061327),
            topLeft = Offset(w * 0.13f, h * 0.68f),
            size = Size(w * 0.75f, h * 0.07f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        listOf(w * 0.24f, w * 0.38f, w * 0.76f).forEach { cx ->
            drawCircle(color = Color(0xFF061327), radius = h * 0.12f, center = Offset(cx, h * 0.76f))
            drawCircle(color = OrangeAccent, radius = h * 0.055f, center = Offset(cx, h * 0.76f))
        }
    }
}

/**
 * Clean vector truck thumbnail on soft city skyline for Home truck listing cards.
 */
@Composable
fun TruckListingThumbnailArt(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 88.dp, height = 74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFEAF2FD), Color(0xFFD6E5FA))))
            .border(1.dp, NavyPrimary.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft city skyline silhouettes
            val skyColor = NavyPrimary.copy(alpha = 0.10f)
            drawRect(skyColor, topLeft = Offset(w * 0.08f, h * 0.24f), size = Size(w * 0.14f, h * 0.50f))
            drawRect(skyColor, topLeft = Offset(w * 0.25f, h * 0.14f), size = Size(w * 0.18f, h * 0.60f))
            drawRect(skyColor, topLeft = Offset(w * 0.48f, h * 0.28f), size = Size(w * 0.15f, h * 0.46f))
            drawRect(skyColor, topLeft = Offset(w * 0.68f, h * 0.18f), size = Size(w * 0.20f, h * 0.56f))

            // Ground road strip
            drawRect(
                color = NavyPrimary.copy(alpha = 0.12f),
                topLeft = Offset(0f, h * 0.76f),
                size = Size(w, h * 0.24f)
            )

            // Orange cargo container
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFA83A), OrangeAccent, OrangeAccentDark)),
                topLeft = Offset(w * 0.12f, h * 0.28f),
                size = Size(w * 0.48f, h * 0.40f),
                cornerRadius = CornerRadius(5f, 5f)
            )

            // Navy truck cab
            val cabPath = Path().apply {
                moveTo(w * 0.61f, h * 0.34f)
                lineTo(w * 0.78f, h * 0.34f)
                lineTo(w * 0.87f, h * 0.49f)
                lineTo(w * 0.87f, h * 0.68f)
                lineTo(w * 0.61f, h * 0.68f)
                close()
            }
            drawPath(path = cabPath, color = NavyPrimary)
            drawRoundRect(
                color = Color(0xFFCDE2FF),
                topLeft = Offset(w * 0.65f, h * 0.39f),
                size = Size(w * 0.14f, h * 0.12f),
                cornerRadius = CornerRadius(3f, 3f)
            )

            // Wheels
            listOf(w * 0.24f, w * 0.40f, w * 0.76f).forEach { cx ->
                drawCircle(color = NavyPrimaryDark, radius = h * 0.095f, center = Offset(cx, h * 0.73f))
                drawCircle(color = Color.White, radius = h * 0.042f, center = Offset(cx, h * 0.73f))
            }
        }
    }
}

/**
 * Clean vector cargo boxes thumbnail on soft warm skyline for Home cargo request cards.
 */
@Composable
fun CargoListingThumbnailArt(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 88.dp, height = 74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF7EC), OrangeContainer)))
            .border(1.dp, OrangeAccent.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft horizon
            drawRect(
                color = OrangeAccent.copy(alpha = 0.14f),
                topLeft = Offset(0f, h * 0.76f),
                size = Size(w, h * 0.24f)
            )

            // Wooden pallet base
            drawRoundRect(
                color = NavyPrimary,
                topLeft = Offset(w * 0.16f, h * 0.68f),
                size = Size(w * 0.68f, h * 0.08f),
                cornerRadius = CornerRadius(3f, 3f)
            )

            // Bottom-left box (navy)
            drawRoundRect(
                color = NavyPrimaryLight,
                topLeft = Offset(w * 0.18f, h * 0.42f),
                size = Size(w * 0.30f, h * 0.25f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Bottom-right box (orange)
            drawRoundRect(
                color = OrangeAccent,
                topLeft = Offset(w * 0.50f, h * 0.42f),
                size = Size(w * 0.30f, h * 0.25f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Top box centered
            drawRoundRect(
                color = OrangeAccentDark,
                topLeft = Offset(w * 0.32f, h * 0.18f),
                size = Size(w * 0.36f, h * 0.23f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Packing tape highlights
            drawRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.46f, h * 0.18f),
                size = Size(w * 0.08f, h * 0.10f)
            )
            drawRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.29f, h * 0.42f),
                size = Size(w * 0.08f, h * 0.10f)
            )
        }
    }
}
