package id.my.bluemerry.nativeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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

@Composable
fun BlueMerryTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
