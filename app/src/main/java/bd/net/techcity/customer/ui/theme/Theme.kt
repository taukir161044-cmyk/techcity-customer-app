package bd.net.techcity.customer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Brand {
    val Navy = Color(0xFF102A43)
    val NavyDeep = Color(0xFF091A2B)
    val NavyElevated = Color(0xFF1A3E5E)
    val NavySoft = Color(0xFFE6EEF6)
    val SlateBlue = Color(0xFF1E3A5F)

    val Sky = Color(0xFF2563EB)
    val SkySoft = Color(0xFFEAF2FF)
    val Teal = Color(0xFF0D9488)
    val TealSoft = Color(0xFFE6F7F5)

    val Green = Color(0xFF16A34A)
    val GreenBright = Color(0xFF4ADE80)
    val GreenSoft = Color(0xFFDCFCE7)
    val Amber = Color(0xFFD97706)
    val AmberBright = Color(0xFFFBBF24)
    val AmberSoft = Color(0xFFFEF3C7)
    val Red = Color(0xFFDC2626)
    val RedSoft = Color(0xFFFEE2E2)

    val Bg = Color(0xFFF5F7FB)
    val CardSurface = Color(0xFFFFFFFF)
    val CardSubtle = Color(0xFFF8FAFC)
    val CardBorder = Color(0xFFE5EAF2)
    val DividerLight = Color(0xFFEDF1F7)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF526071)
    val TextMuted = Color(0xFF8291A3)
}

private val LightColors = lightColorScheme(
    primary = Brand.Navy,
    onPrimary = Color.White,
    primaryContainer = Brand.NavySoft,
    onPrimaryContainer = Brand.Navy,
    secondary = Brand.Sky,
    onSecondary = Color.White,
    secondaryContainer = Brand.SkySoft,
    onSecondaryContainer = Brand.Navy,
    tertiary = Brand.Teal,
    onTertiary = Color.White,
    tertiaryContainer = Brand.TealSoft,
    onTertiaryContainer = Color(0xFF115E59),
    background = Brand.Bg,
    onBackground = Brand.TextPrimary,
    surface = Brand.CardSurface,
    onSurface = Brand.TextPrimary,
    surfaceVariant = Brand.CardSubtle,
    onSurfaceVariant = Brand.TextSecondary,
    outline = Brand.CardBorder,
    outlineVariant = Brand.DividerLight,
    error = Brand.Red,
    onError = Color.White,
    errorContainer = Brand.RedSoft,
    onErrorContainer = Brand.Red,
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun TechCityTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
