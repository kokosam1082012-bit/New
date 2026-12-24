@file:OptIn(ExperimentalTextApi::class)

package com.midnightlock.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.midnightlock.app.R
import java.util.Locale

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    onPrimary = Color.White,
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1B1D2D),
    background = Color(0xFF10111B),
    onBackground = Color(0xFFEDEBFA),
    surface = Color(0xFF1B1D2D),
    onSurface = Color(0xFFEDEBFA),
    surfaceVariant = Color(0xFF26293D),
    onSurfaceVariant = Color(0xFFB9B7CC),
    error = Color(0xFFFF6B6B),
    outline = Color(0xFF3A3D57)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6D3FE0),
    onPrimary = Color.White,
    secondary = Color(0xFF5B3FB5),
    onSecondary = Color.White,
    background = Color(0xFFF7F5FF),
    onBackground = Color(0xFF1B1D2D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1D2D),
    surfaceVariant = Color(0xFFEBE7FA),
    onSurfaceVariant = Color(0xFF4A4A63),
    error = Color(0xFFB3261E),
    outline = Color(0xFFC9C3E3)
)

private fun variableFamily(res: Int): FontFamily = FontFamily(
    listOf(400, 500, 600, 700).map { w ->
        Font(
            resId = res,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w))
        )
    }
)

private fun typographyFor(f: FontFamily): Typography {
    val b = Typography()
    fun TextStyle.withFamily() = copy(fontFamily = f)
    return Typography(
        displayLarge = b.displayLarge.withFamily(),
        displayMedium = b.displayMedium.withFamily(),
        displaySmall = b.displaySmall.withFamily(),
        headlineLarge = b.headlineLarge.withFamily(),
        headlineMedium = b.headlineMedium.withFamily(),
        headlineSmall = b.headlineSmall.withFamily(),
        titleLarge = b.titleLarge.withFamily(),
        titleMedium = b.titleMedium.withFamily(),
        titleSmall = b.titleSmall.withFamily(),
        bodyLarge = b.bodyLarge.withFamily(),
        bodyMedium = b.bodyMedium.withFamily(),
        bodySmall = b.bodySmall.withFamily(),
        labelLarge = b.labelLarge.withFamily(),
        labelMedium = b.labelMedium.withFamily(),
        labelSmall = b.labelSmall.withFamily()
    )
}

/** Cairo for Arabic UI, Plus Jakarta Sans for everything else. Both are bundled (SIL OFL). */
@Composable
fun MidnightTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val arabic = Locale.getDefault().language == "ar"
    val typography = remember(arabic) {
        typographyFor(variableFamily(if (arabic) R.font.cairo else R.font.plus_jakarta_sans))
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = typography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
