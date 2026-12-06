package com.mindfulpace.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mindfulpace.app.domain.model.ThemeMode

private val MindfulLightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = PaperWhite,
    primaryContainer = SageContainerLight,
    onPrimaryContainer = SageOnContainerLight,
    secondary = ClaySecondary,
    onSecondary = PaperWhite,
    secondaryContainer = ClayContainerLight,
    onSecondaryContainer = ClayOnContainerLight,
    tertiary = SagePrimary,
    onTertiary = PaperWhite,
    background = LinenBackground,
    onBackground = CharcoalInk,
    surface = PaperWhite,
    onSurface = CharcoalInk,
    surfaceVariant = WarmStoneCard,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = PaperWhite,
    surfaceContainer = WarmStoneCard,
    surfaceContainerHigh = WarmStoneSubtle,
    outline = SoftOutlineLight,
    outlineVariant = Color(0xFFE5E0D7),
    // Keep even fallback error calm clay, never harsh red
    error = ClaySecondary,
    onError = PaperWhite,
    errorContainer = ClayContainerLight,
    onErrorContainer = ClayOnContainerLight
)

private val MindfulDarkColorScheme = darkColorScheme(
    primary = SoftSagePrimaryDark,
    onPrimary = Color(0xFF152014),
    primaryContainer = SageContainerDark,
    onPrimaryContainer = SageOnContainerDark,
    secondary = MutedClaySecondaryDark,
    onSecondary = Color(0xFF2E1810),
    secondaryContainer = ClayContainerDark,
    onSecondaryContainer = ClayOnContainerDark,
    tertiary = SoftSagePrimaryDark,
    onTertiary = Color(0xFF152014),
    background = DeepCharcoalBackground,
    onBackground = SoftLinenInk,
    surface = MutedCharcoalSurface,
    onSurface = SoftLinenInk,
    surfaceVariant = ElevatedCharcoalSurface,
    onSurfaceVariant = MutedLinenText,
    surfaceContainerLowest = DeepCharcoalBackground,
    surfaceContainerLow = MutedCharcoalSurface,
    surfaceContainer = MutedCharcoalSurface,
    surfaceContainerHigh = ElevatedCharcoalSurface,
    outline = SoftOutlineDark,
    outlineVariant = Color(0xFF2B312C),
    error = MutedClaySecondaryDark,
    onError = Color(0xFF2E1810),
    errorContainer = ClayContainerDark,
    onErrorContainer = ClayOnContainerDark
)

@Composable
fun MindfulPaceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) MindfulDarkColorScheme else MindfulLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MindfulPaceTypography,
        content = content
    )
}
