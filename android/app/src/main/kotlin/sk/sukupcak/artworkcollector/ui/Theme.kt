package sk.sukupcak.artworkcollector.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp
import sk.sukupcak.artworkcollector.R

/** The colors of the design's Icon page. The app is always dark. */
private val Colors = darkColorScheme(
    primary = Color(0xFFDDE4FF),
    onPrimary = Color(0xFF0F1320),
    secondary = Color(0xFFB9C8FF),
    onSecondary = Color(0xFF0F1320),
    secondaryContainer = Color(0xFF272C3D),
    onSecondaryContainer = Color(0xFFC9D5FF),
    background = Color(0xFF0A0B0E),
    onBackground = Color(0xFFECEEF3),
    surface = Color(0xFF0A0B0E),
    onSurface = Color(0xFFECEEF3),
    surfaceVariant = Color(0xFF272C3D),
    onSurfaceVariant = Color(0xFFA3A9B6),
    surfaceContainerLowest = Color(0xFF0A0B0E),
    surfaceContainerLow = Color(0xFF111318),
    surfaceContainer = Color(0xFF16181E),
    surfaceContainerHigh = Color(0xFF1E2129),
    surfaceContainerHighest = Color(0xFF282C36),
    inverseSurface = Color(0xFFECEEF3),
    inverseOnSurface = Color(0xFF16181E),
    inversePrimary = Color(0xFF3F4F87),
    outline = Color(0xFF5B6170),
    outlineVariant = Color(0xFF2A2D35),
)

/** Longer texts, a little quieter than titles. */
val SoftText = Color(0xFFC9CED8)

/** Text over a painting or on black. */
val OnPictureText = Color(0xFFD2D6DE)

/** Behind buttons and titles that lie over a painting. */
val PictureBar = Color(0x99000000)

/** Behind the small signs on a painting in a grid. */
val PictureBadge = Color(0xC70A0B0E)

@OptIn(ExperimentalTextApi::class)
private fun figtree(weight: Int) =
    Font(R.font.figtree, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

private val Figtree = FontFamily(figtree(400), figtree(500), figtree(600))
val Mono = FontFamily(Font(R.font.jetbrains_mono))

private fun style(size: Int, line: Int, weight: Int = 400) =
    TextStyle(fontFamily = Figtree, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight))

private val Type = Typography(
    headlineMedium = style(28, 36, 600),
    headlineSmall = style(24, 32, 600),
    titleLarge = style(22, 28, 600),
    titleMedium = style(16, 24, 600),
    titleSmall = style(14, 20, 600),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(13, 18),
    labelLarge = style(14, 20, 600),
    labelMedium = style(13, 16, 600),
    labelSmall = style(13, 16, 600),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Colors, typography = Type, motionScheme = MotionScheme.standard(), content = content)
