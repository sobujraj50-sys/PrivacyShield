package io.github.sobujraj50sys.privacyshield.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object C {
    val Bg = Color(0xFF0B0D1A)
    val Surface = Color(0xFF141831)
    val Card = Color(0xFF1A1F3D)
    val CardHigh = Color(0xFF232951)
    val Accent = Color(0xFF8B6CFF)
    val AccentSoft = Color(0xFFA991FF)
    val Text = Color(0xFFF3F2FF)
    val Muted = Color(0xFF9A9CC0)
    val Good = Color(0xFF3DDC97)
    val Warn = Color(0xFFFFB547)
    val Bad = Color(0xFFFF5C7A)
    val Line = Color(0xFF2A3060)
}

private val scheme = darkColorScheme(
    primary = C.Accent,
    onPrimary = Color.White,
    secondary = C.AccentSoft,
    background = C.Bg,
    onBackground = C.Text,
    surface = C.Surface,
    onSurface = C.Text,
    surfaceVariant = C.Card,
    onSurfaceVariant = C.Muted,
    error = C.Bad,
    outline = C.Line,
)

private val type = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun PrivacyShieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
