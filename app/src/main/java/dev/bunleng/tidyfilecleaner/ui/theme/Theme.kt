package dev.bunleng.tidyfilecleaner.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Category accents and semantic colors that Material 3 does not model. */
@Immutable
data class TidyColors(
    val yellow: Color,
    val blue: Color,
    val coral: Color,
    val lilac: Color,
    val mint: Color,
    val orange: Color,
    /** Text/icons drawn on top of any accent color. Dark in both themes. */
    val onAccent: Color,
    val success: Color,
)

private val TidyAccents = TidyColors(
    yellow = AccentYellow, blue = AccentBlue, coral = AccentCoral,
    lilac = AccentLilac, mint = AccentMint, orange = AccentOrange,
    onAccent = Ink, success = AccentMint,
)

val LocalTidyColors = staticCompositionLocalOf { TidyAccents }

val MaterialTheme.tidy: TidyColors
    @Composable @ReadOnlyComposable get() = LocalTidyColors.current

private val LightColorScheme = lightColorScheme(
    primary = Ink, onPrimary = Paper,
    secondary = AccentYellow, onSecondary = Ink,
    tertiary = AccentBlue, onTertiary = Ink,
    background = Cream, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = Paper, onSurfaceVariant = Taupe,
    outline = Sand, outlineVariant = SandLight,
    error = DangerLight, onError = Paper,
    inverseSurface = Ink, inverseOnSurface = Paper, inversePrimary = AccentYellow,
    scrim = Ink,
)

private val DarkColorScheme = darkColorScheme(
    primary = Cream, onPrimary = Ink,
    secondary = AccentYellow, onSecondary = Ink,
    tertiary = AccentBlue, onTertiary = Ink,
    background = NightBackground, onBackground = NightText,
    surface = NightSurface, onSurface = NightText,
    surfaceVariant = NightSurface, onSurfaceVariant = NightTextMuted,
    outline = NightOutline, outlineVariant = NightOutlineVariant,
    error = DangerDark, onError = Ink,
    inverseSurface = NightCard, inverseOnSurface = NightText, inversePrimary = AccentYellow,
    scrim = Color.Black,
)

private val TidyShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
)

@Composable
fun TidyFileCleanerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off by default so the brand colors look the same on every device.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalTidyColors provides TidyAccents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = TidyShapes,
            content = content,
        )
    }
}
