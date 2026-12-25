package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.stringsFor

private val HijaziLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavySoft,
    onPrimaryContainer = NavyPrimary,
    secondary = GoldAccent,
    onSecondary = NavyDeep,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = GoldOnContainerLight,
    tertiary = AcademicEmerald,
    onTertiary = Color.White,
    tertiaryContainer = AcademicEmeraldSoft,
    onTertiaryContainer = Color(0xFF0A402C),
    background = IvoryBackground,
    onBackground = IvoryText,
    surface = IvorySurface,
    onSurface = IvoryText,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = IvoryTextMuted,
    outline = IvoryOutline,
    outlineVariant = Color(0xFFE6E3DA),
    error = AcademicCrimson,
    onError = Color.White,
    errorContainer = AcademicCrimsonSoft,
    onErrorContainer = Color(0xFF6B1818)
)

private val HijaziDarkColorScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = NavyDeep,
    primaryContainer = NavyContainer,
    onPrimaryContainer = Color(0xFFEBF1FC),
    secondary = GoldAccent,
    onSecondary = NavyDeep,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = Color(0xFFF6DE9C),
    tertiary = Color(0xFF5BD0A0),
    onTertiary = Color(0xFF062C1E),
    tertiaryContainer = Color(0xFF134332),
    onTertiaryContainer = Color(0xFFB4F0D6),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E3050),
    error = Color(0xFFF28B82),
    onError = Color(0xFF490D0D),
    errorContainer = Color(0xFF5C1E1E),
    onErrorContainer = Color(0xFFFAD2CF)
)

private val HijaziShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }
val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.EN) }

@Composable
fun HijaziTheme(
    language: AppLanguage = AppLanguage.EN,
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) HijaziDarkColorScheme else HijaziLightColorScheme
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides language.layoutDirection,
        LocalAppLanguage provides language,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = hijaziTypography(language.isRtl),
            shapes = HijaziShapes,
            content = content
        )
    }
}
