package com.sustainablesolution360.jobradar.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sustainablesolution360.jobradar.data.ThemeMode

// Brand: the navy of the website, a calm paper background, and colour used only where it means
// something — green for a strong CV match, amber/red for deadlines that are close.
private val Navy = Color(0xFF1B4A8A)
private val NavyDeep = Color(0xFF0E2A52)
private val Ink = Color(0xFF0F172A)
private val InkSoft = Color(0xFF5B6576)
private val Paper = Color(0xFFF6F7F9)
private val Line = Color(0xFFE3E7ED)

@Immutable
data class Signals(
    val match: Color, val matchTint: Color,
    val alert: Color, val alertTint: Color,
    val danger: Color, val dangerTint: Color,
    val line: Color, val inkSoft: Color,
    val hero: Color, val onHero: Color,
)

private val LightSignals = Signals(
    match = Color(0xFF15803D), matchTint = Color(0xFFE7F5EC),
    alert = Color(0xFFB45309), alertTint = Color(0xFFFDF3E4),
    danger = Color(0xFFB91C1C), dangerTint = Color(0xFFFCEBEB),
    line = Line, inkSoft = InkSoft,
    hero = NavyDeep, onHero = Color.White,
)
private val DarkSignals = Signals(
    match = Color(0xFF4ADE80), matchTint = Color(0xFF12301F),
    alert = Color(0xFFFBBF24), alertTint = Color(0xFF3A2A0C),
    danger = Color(0xFFF87171), dangerTint = Color(0xFF3B1414),
    line = Color(0xFF2A313C), inkSoft = Color(0xFF9AA4B2),
    hero = Color(0xFF13233D), onHero = Color.White,
)

val LocalSignals = staticCompositionLocalOf { LightSignals }

private val LightColors = lightColorScheme(
    primary = Navy, onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7F7), onPrimaryContainer = NavyDeep,
    secondary = Color(0xFF3D5A80), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6ECF4), onSecondaryContainer = Color(0xFF1B2B44),
    tertiary = Color(0xFF15803D), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE7F5EC), onTertiaryContainer = Color(0xFF0B3D1E),
    background = Paper, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFEEF1F5), onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFF2F4F7),
    surfaceContainerHigh = Color(0xFFECEFF3),
    surfaceContainerHighest = Color(0xFFE5E9EE),
    outline = Color(0xFFC9D0DA), outlineVariant = Line,
    error = Color(0xFFB91C1C), onError = Color.White,
    errorContainer = Color(0xFFFCEBEB), onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DB4F0), onPrimary = Color(0xFF0A1F3D),
    primaryContainer = Color(0xFF1F3B63), onPrimaryContainer = Color(0xFFDCE7F7),
    secondary = Color(0xFFA9BCD6), onSecondary = Color(0xFF14233A),
    secondaryContainer = Color(0xFF233247), onSecondaryContainer = Color(0xFFDCE5F2),
    tertiary = Color(0xFF4ADE80), onTertiary = Color(0xFF05250F),
    tertiaryContainer = Color(0xFF12301F), onTertiaryContainer = Color(0xFFC9F2D6),
    background = Color(0xFF0D1117), onBackground = Color(0xFFE6EAF0),
    surface = Color(0xFF151A21), onSurface = Color(0xFFE6EAF0),
    surfaceVariant = Color(0xFF1E252F), onSurfaceVariant = Color(0xFF9AA4B2),
    surfaceContainerLowest = Color(0xFF0B0F14),
    surfaceContainerLow = Color(0xFF12171D),
    surfaceContainer = Color(0xFF171D25),
    surfaceContainerHigh = Color(0xFF1D242D),
    surfaceContainerHighest = Color(0xFF242C36),
    outline = Color(0xFF3A4350), outlineVariant = Color(0xFF2A313C),
    error = Color(0xFFF87171), onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF3B1414), onErrorContainer = Color(0xFFFECACA),
)

private val base = FontFamily.Default
private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = base, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = base, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontFamily = base, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = base, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = base, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = base, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = base, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = base, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = base, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = base, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = base, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = base, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun JobRadarTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        // Runs before screens' own LightStatusBarIcons effects (parents are applied first)
        androidx.compose.runtime.DisposableEffect(dark) {
            (view.context as? Activity)?.window?.let { window ->
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
            onDispose { }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalSignals provides if (dark) DarkSignals else LightSignals) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object JR {
    val signals: Signals @Composable get() = LocalSignals.current
}

/** While on screen, status-bar icons are light (for screens with a dark navy header). */
@Composable
fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    androidx.compose.runtime.DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val c = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = c?.isAppearanceLightStatusBars
        c?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) c.isAppearanceLightStatusBars = before }
    }
}
