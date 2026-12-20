package com.matrixbladerunner.apex.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Brand color tokens aligned with the Matrix BladeRunner Apex cyber-noir visual system.
 */
object ApexBrandPalette {
    val ObsidianDeep = Color(0xFF080E1A)
    val SteelSurface = Color(0xFF101C2E)
    val ElectricCyan = Color(0xFF00E5FF)
    val EmeraldPulse = Color(0xFF10F2A2)
    val TitaniumGold = Color(0xFFF5C451)
    val SignalWhite = Color(0xFFEAF3FF)
}

/**
 * Original Jetpack Compose Canvas emblem matching the Matrix BladeRunner Apex launcher mark:
 * stacked isometric prism folder + USB-C connector + upward gold-tipped apex chevron.
 */
@Composable
fun ApexBrandLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    showContainer: Boolean = true,
    contentDescriptionText: String = "Matrix BladeRunner Apex logo"
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f

        val cyanEmeraldBrush = Brush.linearGradient(
            colors = listOf(ApexBrandPalette.ElectricCyan, ApexBrandPalette.EmeraldPulse),
            start = Offset(cx - s * 0.35f, cy + s * 0.35f),
            end = Offset(cx + s * 0.35f, cy - s * 0.35f)
        )

        if (showContainer) {
            val radius = s * 0.24f
            drawRoundRect(
                color = ApexBrandPalette.ObsidianDeep,
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                cornerRadius = CornerRadius(radius, radius)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        ApexBrandPalette.ElectricCyan.copy(alpha = 0.72f),
                        ApexBrandPalette.EmeraldPulse.copy(alpha = 0.55f)
                    )
                ),
                topLeft = Offset(s * 0.03f, s * 0.03f),
                size = Size(w - s * 0.06f, h - s * 0.06f),
                cornerRadius = CornerRadius(radius * 0.9f, radius * 0.9f),
                style = Stroke(width = s * 0.032f)
            )
        }

        val strokeW = (s * 0.055f).coerceAtLeast(1.6f)

        // Stacked lower prism folder layer
        val baseLayer = Path().apply {
            moveTo(cx - s * 0.28f, cy + s * 0.14f)
            lineTo(cx, cy + s * 0.30f)
            lineTo(cx + s * 0.28f, cy + s * 0.14f)
        }
        drawPath(
            path = baseLayer,
            brush = cyanEmeraldBrush,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Upper prism folder tray
        val topLayer = Path().apply {
            moveTo(cx - s * 0.28f, cy + s * 0.02f)
            lineTo(cx, cy + s * 0.18f)
            lineTo(cx + s * 0.28f, cy + s * 0.02f)
            lineTo(cx + s * 0.12f, cy - s * 0.08f)
            moveTo(cx - s * 0.28f, cy + s * 0.02f)
            lineTo(cx - s * 0.28f, cy - s * 0.10f)
            lineTo(cx - s * 0.14f, cy - s * 0.10f)
            lineTo(cx - s * 0.08f, cy - s * 0.03f)
        }
        drawPath(
            path = topLayer,
            brush = cyanEmeraldBrush,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Vertical USB head connector silhouette
        val usbHeadW = s * 0.13f
        val usbHeadH = s * 0.14f
        drawRoundRect(
            color = ApexBrandPalette.EmeraldPulse,
            topLeft = Offset(cx - usbHeadW / 2f, cy - s * 0.34f),
            size = Size(usbHeadW, usbHeadH),
            cornerRadius = CornerRadius(s * 0.025f, s * 0.025f),
            style = Stroke(width = strokeW * 0.85f)
        )
        drawLine(
            color = ApexBrandPalette.ElectricCyan,
            start = Offset(cx, cy - s * 0.20f),
            end = Offset(cx, cy + s * 0.04f),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )

        // Upward titanium gold-tipped Apex chevron arrow
        val apexArrow = Path().apply {
            moveTo(cx - s * 0.02f, cy + s * 0.02f)
            lineTo(cx + s * 0.25f, cy - s * 0.25f)
        }
        drawPath(
            path = apexArrow,
            color = ApexBrandPalette.EmeraldPulse,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        val tipPath = Path().apply {
            moveTo(cx + s * 0.13f, cy - s * 0.25f)
            lineTo(cx + s * 0.26f, cy - s * 0.26f)
            lineTo(cx + s * 0.25f, cy - s * 0.13f)
        }
        drawPath(
            path = tipPath,
            color = ApexBrandPalette.EmeraldPulse,
            style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val goldCore = Path().apply {
            moveTo(cx - s * 0.06f, cy - s * 0.01f)
            lineTo(cx, cy + s * 0.06f)
            lineTo(cx + s * 0.07f, cy - s * 0.02f)
        }
        drawPath(
            path = goldCore,
            color = ApexBrandPalette.TitaniumGold,
            style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
