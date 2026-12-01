package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val KalarDarkColorScheme = darkColorScheme(
    primary = CinemaRed,
    onPrimary = PureWhite,
    primaryContainer = DarkBurgundy,
    onPrimaryContainer = PureWhite,
    secondary = LuxuryGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = GlassElevatedSurface,
    onSecondaryContainer = SilverText,
    tertiary = WarmGoldMuted,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DeepCinemaBg,
    onSurface = PureWhite,
    surfaceVariant = GlassDarkSurface,
    onSurfaceVariant = SilverText,
    surfaceContainerLow = DeepCinemaBg,
    surfaceContainer = GlassDarkSurface,
    surfaceContainerHigh = GlassElevatedSurface,
    outline = SubtleBorder,
    outlineVariant = GlassCardHighlight,
    error = RubyDanger,
    onError = PureWhite,
    errorContainer = RubyContainer,
    onErrorContainer = PureWhite
)

val KalarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KalarFlixTheme(
    language: AppLanguage = AppLanguage.KURDISH_SORANI,
    content: @Composable () -> Unit
) {
    val strings = when (language) {
        AppLanguage.KURDISH_SORANI -> KurdishSoraniStrings
        AppLanguage.ARABIC -> ArabicStrings
        AppLanguage.ENGLISH -> EnglishStrings
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = KalarDarkColorScheme,
            typography = Typography,
            shapes = KalarShapes,
            content = content
        )
    }
}
