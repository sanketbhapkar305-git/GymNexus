package com.gymnexus.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymnexus.app.data.MemberStatus

object Pastel {
    val Lavender = Color(0xFFC9B8FF)
    val Mint = Color(0xFFA8E6CF)
    val Peach = Color(0xFFFFD3B6)
    val Coral = Color(0xFFFFAAA5)
    val Sky = Color(0xFFB5DEFF)
    val Butter = Color(0xFFFFF1A8)
    val Plum = Color(0xFF5B4B8A)
    val Ink = Color(0xFF2E2A3B)
    val Canvas = Color(0xFFFBF9FF)
    val Navy = Color(0xFF111827)
    val BrandSky = Color(0xFF38BDF8)
    val DeepSky = Color(0xFF0284C7)
    val Slate = Color(0xFF64748B)
    val CoralDeep = Color(0xFFD9534F)

    fun status(s: MemberStatus): Color = when (s) {
        MemberStatus.ACTIVE -> Mint
        MemberStatus.EXPIRING -> Peach
        MemberStatus.OVERDUE -> Coral
        MemberStatus.FROZEN -> Sky
        MemberStatus.NO_PLAN -> Color(0xFFE4E0EE)
    }

    fun statusLabel(s: MemberStatus): String = when (s) {
        MemberStatus.ACTIVE -> "Active"
        MemberStatus.EXPIRING -> "Expiring"
        MemberStatus.OVERDUE -> "Overdue"
        MemberStatus.FROZEN -> "Frozen"
        MemberStatus.NO_PLAN -> "No plan"
    }
}

private val Light = lightColorScheme(
    primary = Pastel.Plum, onPrimary = Color.White,
    primaryContainer = Pastel.Lavender, onPrimaryContainer = Pastel.Ink,
    secondary = Color(0xFF3E8E73), secondaryContainer = Pastel.Mint, onSecondaryContainer = Pastel.Ink,
    tertiary = Color(0xFFB4664A), tertiaryContainer = Pastel.Peach, onTertiaryContainer = Pastel.Ink,
    error = Color(0xFFC2504B), errorContainer = Pastel.Coral,
    background = Pastel.Canvas, onBackground = Pastel.Ink,
    surface = Color.White, onSurface = Pastel.Ink,
    surfaceVariant = Color(0xFFF1ECFF), onSurfaceVariant = Color(0xFF5E5872),
    surfaceContainer = Color(0xFFF6F2FF), surfaceContainerHigh = Color(0xFFF1ECFF),
    outline = Color(0xFFCFC7E6)
)

private val Dark = darkColorScheme(
    primary = Pastel.Lavender, onPrimary = Pastel.Ink,
    primaryContainer = Color(0xFF433865), onPrimaryContainer = Color(0xFFEDE6FF),
    secondary = Pastel.Mint, secondaryContainer = Color(0xFF2B5A4B),
    tertiary = Pastel.Peach, tertiaryContainer = Color(0xFF6B4636),
    background = Color(0xFF17141F), onBackground = Color(0xFFECE8F5),
    surface = Color(0xFF211D2B), onSurface = Color(0xFFECE8F5),
    surfaceVariant = Color(0xFF2C2738), onSurfaceVariant = Color(0xFFC9C2DA),
    surfaceContainer = Color(0xFF25212F), surfaceContainerHigh = Color(0xFF2C2738),
    outline = Color(0xFF4A4459)
)

private val Type = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun GymNexusTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, shapes = AppShapes, content = content)
}
