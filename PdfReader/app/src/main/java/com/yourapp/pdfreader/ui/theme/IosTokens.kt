package com.yourapp.pdfreader.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Design tokens inspired by iOS 18 / Apple Books. Single source of truth for colors and shapes. */
object IosTokens {

    val LightScheme: ColorScheme = lightColorScheme(
        background = Color(0xFFF2F2F7),
        onBackground = Color(0xFF1C1C1E),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1C1C1E),
        surfaceVariant = Color(0xFFE9E9EF),
        onSurfaceVariant = Color(0xFF8E8E93),
        primary = Color(0xFF0A84FF),
        onPrimary = Color.White,
        error = Color(0xFFFF453A),
        outline = Color(0x1F000000)
    )

    val DarkScheme: ColorScheme = darkColorScheme(
        background = Color(0xFF000000),
        onBackground = Color(0xFFF2F2F7),
        surface = Color(0xFF1C1C1E),
        onSurface = Color(0xFFF2F2F7),
        surfaceVariant = Color(0xFF2C2C2E),
        onSurfaceVariant = Color(0xFF8E8E93),
        primary = Color(0xFF0A84FF),
        onPrimary = Color.White,
        error = Color(0xFFFF453A),
        outline = Color(0x33FFFFFF)
    )

    /** Pastel marks for light paper. Drawn with Multiply, so the text underneath stays dark. */
    val HighlightLight: Map<String, Color> = mapOf(
        "yellow" to Color(0xFFFFE97A),
        "green" to Color(0xFFA8EBBE),
        "blue" to Color(0xFFA9D6FF),
        "pink" to Color(0xFFFFB8D1)
    )

    /**
     * Deeper tones for dark paper. Multiply would turn pastels near-black on a dark page,
     * so these are drawn with normal source-over blending at partial alpha.
     */
    val HighlightDark: Map<String, Color> = mapOf(
        "yellow" to Color(0xFFD4AD00),
        "green" to Color(0xFF2FA35E),
        "blue" to Color(0xFF2F80E0),
        "pink" to Color(0xFFD14F87)
    )

    /**
     * Dark-mode page filter. Inverts ink and paper, then maps white to a soft charcoal
     * so pages glow less than pure white-on-black.
     * out = -0.79 * in + 0.90  (white -> ~0.11, black -> ~0.90)
     */
    val DarkPageFilter: ColorFilter = ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -0.79f, 0f, 0f, 0f, 229.5f,
                0f, -0.79f, 0f, 0f, 229.5f,
                0f, 0f, -0.79f, 0f, 229.5f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )

    val CardShape = RoundedCornerShape(20.dp)
    val ControlShape = RoundedCornerShape(16.dp)
    val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Pill = RoundedCornerShape(percent = 50)

    val Hairline: Dp = 0.5.dp

    val PressSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
