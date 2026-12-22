package io.github.michalsukupcak.artworkcollector.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.michalsukupcak.artworkcollector.R

/** The Lumen look: near-black, periwinkle accents, Figtree. */
private val Lumen = darkColorScheme(
    primary = Color(0xFFDDE4FF),
    onPrimary = Color(0xFF0F1320),
    primaryContainer = Color(0xFFDDE4FF),
    onPrimaryContainer = Color(0xFF0F1320),
    secondary = Color(0xFFB9C8FF),
    onSecondary = Color(0xFF0F1320),
    secondaryContainer = Color(0xFF272C3D),
    onSecondaryContainer = Color(0xFFC9D5FF),
    tertiary = Color(0xFFB9C8FF),
    background = Color(0xFF0A0B0E),
    onBackground = Color(0xFFECEEF3),
    surface = Color(0xFF0A0B0E),
    onSurface = Color(0xFFECEEF3),
    onSurfaceVariant = Color(0xFFA3A9B6),
    surfaceContainerLowest = Color(0xFF07080A),
    surfaceContainerLow = Color(0xFF111318),
    surfaceContainer = Color(0xFF16181E),
    surfaceContainerHigh = Color(0xFF1E2129),
    surfaceContainerHighest = Color(0xFF282C36),
    surfaceVariant = Color(0xFF1E2129),
    outline = Color(0xFF5B6170),
    outlineVariant = Color(0xFF2A2D35),
)

@OptIn(ExperimentalTextApi::class)
private val Figtree = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map {
        Font(R.font.figtree, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    },
)

private val Type = Typography().run {
    fun TextStyle.fig(weight: FontWeight? = null) = copy(fontFamily = Figtree, fontWeight = weight ?: fontWeight)
    Typography(
        displayLarge.fig(), displayMedium.fig(), displaySmall.fig(FontWeight.SemiBold),
        headlineLarge.fig(FontWeight.SemiBold), headlineMedium.fig(FontWeight.SemiBold), headlineSmall.fig(FontWeight.SemiBold),
        titleLarge.fig(FontWeight.SemiBold), titleMedium.fig(FontWeight.SemiBold), titleSmall.fig(FontWeight.SemiBold),
        bodyLarge.fig(), bodyMedium.fig(), bodySmall.fig(),
        labelLarge.fig(FontWeight.SemiBold), labelMedium.fig(FontWeight.SemiBold), labelSmall.fig(FontWeight.SemiBold),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LumenTheme(content: @Composable () -> Unit) =
    MaterialExpressiveTheme(Lumen, MotionScheme.expressive(), typography = Type, content = content)
