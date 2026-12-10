package com.ghost.gallery.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ghost.gallery.R

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val GhostTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

data class WallpaperPreset(
    val label: String,
    val start: Color,
    val end: Color
)

object GhostPalettes {
    val NeonBackgrounds = listOf(
        Color(0xFF00F5FF),
        Color(0xFFFF2BD6),
        Color(0xFF39FF14),
        Color(0xFF9D00FF),
        Color(0xFFFF6A00),
        Color(0xFF1F51FF),
        Color(0xFFFFE600),
        Color(0xFF000000)
    )

    val WallpaperPresets = listOf(
        WallpaperPreset("Abyss", Color(0xFF0D0221), Color(0xFF0F4C75)),
        WallpaperPreset("Orchid", Color(0xFF2B0A3D), Color(0xFFFF2BD6)),
        WallpaperPreset("Cyber", Color(0xFF000000), Color(0xFF00F5FF)),
        WallpaperPreset("Matrix", Color(0xFF000000), Color(0xFF39FF14)),
        WallpaperPreset("Ember", Color(0xFF1A0000), Color(0xFFFF6A00)),
        WallpaperPreset("Nebula", Color(0xFF0B0B2B), Color(0xFF3A1C71))
    )

    val EditorColors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFF000000),
        Color(0xFFFF1744),
        Color(0xFFFF6A00),
        Color(0xFFFFE600),
        Color(0xFF39FF14),
        Color(0xFF00F5FF),
        Color(0xFF1F51FF),
        Color(0xFF9D00FF),
        Color(0xFFFF2BD6),
        Color(0xFF00BFA5),
        Color(0xFF795548),
        Color(0xFF607D8B),
        Color(0xFFFF8A80),
        Color(0xFFB388FF),
        Color(0xFF80D8FF)
    )
}

@Composable
fun GhostGalleryTheme(
    accentColor: Color,
    textColor: Color = Color.White,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color.Black,
        primaryContainer = accentColor.copy(alpha = 0.22f),
        onPrimaryContainer = textColor,
        secondary = Color(0xFF9D00FF),
        onSecondary = textColor,
        background = Color(0xFF07070B),
        onBackground = textColor,
        surface = Color(0xFF12121A),
        onSurface = textColor,
        surfaceVariant = Color(0xFF1D1D28),
        onSurfaceVariant = textColor.copy(alpha = 0.72f),
        outline = Color.White.copy(alpha = 0.16f),
        error = Color(0xFFFF4D6D),
        onError = Color.White
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = GhostTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides textColor) {
            content()
        }
    }
}
