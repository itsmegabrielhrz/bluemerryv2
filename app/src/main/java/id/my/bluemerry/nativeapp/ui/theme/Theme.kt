package id.my.bluemerry.nativeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val BmBlue = Color(0xFF0066FF)
val BmBlueDark = Color(0xFF004ECC)
val BmCyan = Color(0xFF00C2D1)
val BmPing = Color(0xFFE11D48)
val BmGold = Color(0xFFF59E0B)
val BmVerifiedBlue = Color(0xFF1D9BF0)
val BmOnline = Color(0xFF22C55E)
val BmBusy = Color(0xFFEF4444)
val BmAway = Color(0xFFF59E0B)
val BmOffline = Color(0xFF94A3B8)

// Classic BBM Old (BlackBerry OS 6/7) palette
val BbmHeaderTop = Color(0xFF4B5058)
val BbmHeaderDark = Color(0xFF23272C)
val BbmHeaderBottom = Color(0xFF14171A)
val BbmBlue = Color(0xFF0073B7)
val BbmGreenRead = Color(0xFF239B42)
val BbmMineBubble = Color(0xFFD7ECFF)
val BbmMineBorder = Color(0xFF7EB2DC)
val BbmPeerBubble = Color(0xFFFFFFFF)
val BbmPeerBorder = Color(0xFFB5BEC9)
val BbmBgSteel = Color(0xFFD6DCE4)
val BbmPingRed = Color(0xFFC8102E)

// Classic BBM Old Dark palette
val BbmDarkBg = Color(0xFF111418)
val BbmDarkSurface = Color(0xFF1B2026)
val BbmDarkSurfaceVar = Color(0xFF242A32)
val BbmDarkMineBubble = Color(0xFF134168)
val BbmDarkMineBorder = Color(0xFF2B74B3)
val BbmDarkPeerBubble = Color(0xFF222831)
val BbmDarkPeerBorder = Color(0xFF3A4350)

val LocalAppThemeMode = staticCompositionLocalOf { "dark" }
val LocalIsBbmClassic = staticCompositionLocalOf { false }
val LocalIsBbmDark = staticCompositionLocalOf { false }

private val DarkColors = darkColorScheme(
    primary = BmBlue,
    onPrimary = Color.White,
    secondary = BmCyan,
    onSecondary = Color(0xFF071121),
    background = Color(0xFF071121),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0E1C33),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF152847),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1E3557),
    error = BmPing
)

private val LightColors = lightColorScheme(
    primary = BmBlue,
    onPrimary = Color.White,
    secondary = BmCyan,
    onSecondary = Color.White,
    background = Color(0xFFF1F6FD),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEFF5FE),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFDCE7F5),
    error = BmPing
)

private val BbmClassicColors = lightColorScheme(
    primary = BbmBlue,
    onPrimary = Color.White,
    secondary = Color(0xFF22A7F0),
    onSecondary = Color.White,
    background = BbmBgSteel,
    onBackground = Color(0xFF111317),
    surface = Color(0xFFF7F9FB),
    onSurface = Color(0xFF111317),
    surfaceVariant = Color(0xFFE5EAF0),
    onSurfaceVariant = Color(0xFF4A525E),
    outline = Color(0xFFAEB7C3),
    error = BbmPingRed
)

private val BbmClassicDarkColors = darkColorScheme(
    primary = Color(0xFF2294DC),
    onPrimary = Color.White,
    secondary = Color(0xFF22A7F0),
    onSecondary = Color(0xFF0F1114),
    background = BbmDarkBg,
    onBackground = Color(0xFFEEF2F6),
    surface = BbmDarkSurface,
    onSurface = Color(0xFFEEF2F6),
    surfaceVariant = BbmDarkSurfaceVar,
    onSurfaceVariant = Color(0xFF9AA5B4),
    outline = Color(0xFF353E4A),
    error = BbmPingRed
)

@Composable
fun BlueMerryTheme(
    themeMode: String = "dark",
    content: @Composable () -> Unit
) {
    val isBbmLight = themeMode == "bbm_classic"
    val isBbmDark = themeMode == "bbm_classic_dark"
    val isBbm = isBbmLight || isBbmDark
    val colors = when (themeMode) {
        "light" -> LightColors
        "bbm_classic" -> BbmClassicColors
        "bbm_classic_dark" -> BbmClassicDarkColors
        else -> DarkColors
    }
    CompositionLocalProvider(
        LocalAppThemeMode provides themeMode,
        LocalIsBbmClassic provides isBbm,
        LocalIsBbmDark provides isBbmDark
    ) {
        MaterialTheme(
            colorScheme = colors,
            content = content
        )
    }
}
