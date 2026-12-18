package dev.swish.cleaner.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.swish.cleaner.R

/** Used on Android 11 and below, where there is no system accent colour to follow. */
private val FallbackDark = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283141),
    secondaryContainer = Color(0xFF3F4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFFE2BBE8),
    onTertiary = Color(0xFF442A4C),
    tertiaryContainer = Color(0xFF5D4265),
    onTertiaryContainer = Color(0xFFFFD7FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** Keeps the accent colours but swaps every surface for true black / near-black (OLED friendly). */
private fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF1E1E1E),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C0C0C),
    surfaceContainer = Color(0xFF131313),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222),
    surfaceVariant = Color(0xFF1A1A1A),
    outlineVariant = Color(0xFF2E2E2E),
)

private val SwishShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@OptIn(ExperimentalTextApi::class)
private fun variableFont(res: Int, weight: FontWeight) = Font(
    resId = res,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Outfit for display and headings: geometric and friendly. */
private val DisplayFont = FontFamily(
    variableFont(R.font.outfit_variable, FontWeight.Normal),
    variableFont(R.font.outfit_variable, FontWeight.Medium),
    variableFont(R.font.outfit_variable, FontWeight.SemiBold),
    variableFont(R.font.outfit_variable, FontWeight.Bold),
)

/** Figtree for everything you read: clean and highly legible at small sizes. */
private val BodyFont = FontFamily(
    variableFont(R.font.figtree_variable, FontWeight.Normal),
    variableFont(R.font.figtree_variable, FontWeight.Medium),
    variableFont(R.font.figtree_variable, FontWeight.SemiBold),
    variableFont(R.font.figtree_variable, FontWeight.Bold),
)

private val base = Typography()
private val SwishTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp),
    displayMedium = base.displayMedium.copy(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    displaySmall = base.displaySmall.copy(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold),
    headlineLarge = base.headlineLarge.copy(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = DisplayFont, fontWeight = FontWeight.Medium),
    titleLarge = base.titleLarge.copy(fontFamily = DisplayFont, fontWeight = FontWeight.Medium),
    titleMedium = base.titleMedium.copy(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontFamily = BodyFont, fontWeight = FontWeight.Normal),
    bodyMedium = base.bodyMedium.copy(fontFamily = BodyFont, fontWeight = FontWeight.Normal),
    bodySmall = base.bodySmall.copy(fontFamily = BodyFont, fontWeight = FontWeight.Normal),
    labelLarge = base.labelLarge.copy(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold),
)

/**
 * Material 3 Expressive, always dark on pure black, tinted by the system accent colour
 * (Material You) where the device provides one.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwishTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        FallbackDark
    }
    MaterialExpressiveTheme(
        colorScheme = scheme.amoled(),
        motionScheme = MotionScheme.expressive(),
        shapes = SwishShapes,
        typography = SwishTypography,
        content = content,
    )
}
