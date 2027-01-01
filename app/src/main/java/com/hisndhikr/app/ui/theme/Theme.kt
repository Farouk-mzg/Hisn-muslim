package com.hisndhikr.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Premium Andalusian Navy, Gold & Warm Parchment palette
val NavyDeep = Color(0xFF0B1F45)
val NavyMid = Color(0xFF17366E)
val NavySoftContainer = Color(0xFFDCE6F8)
val StatusGreen = Color(0xFF1F9254)
val StatusRed = Color(0xFFD13C3C)
val GoldAccent = Color(0xFFC8972F)
val GoldSoftContainer = Color(0xFFF6E7C4)
val IvoryBackground = Color(0xFFF8F3E8)
val CreamCard = Color(0xFFFFFCF5)
val WarmSurfaceVariant = Color(0xFFEFE8D8)
val InkDark = Color(0xFF0F1C36)
val InkMuted = Color(0xFF56607A)
val BronzeOutline = Color(0xFFDFCD9F)
val WarningAmberBg = Color(0xFFFFF3DC)
val WarningAmberText = Color(0xFF7A520E)

private val HisnColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = Color(0xFFFAF6EC),
    primaryContainer = NavySoftContainer,
    onPrimaryContainer = NavyDeep,
    secondary = GoldAccent,
    onSecondary = InkDark,
    secondaryContainer = GoldSoftContainer,
    onSecondaryContainer = Color(0xFF4D3914),
    background = IvoryBackground,
    onBackground = InkDark,
    surface = CreamCard,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = BronzeOutline,
    surfaceContainerLowest = CreamCard,
    surfaceContainerLow = CreamCard,
    surfaceContainer = WarmSurfaceVariant,
    surfaceContainerHigh = WarmSurfaceVariant,
    surfaceContainerHighest = WarmSurfaceVariant
)

private val HisnTypography = Typography(
    headlineSmall = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 26.sp),
    titleSmall = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 23.sp),
    bodySmall = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = HisnFonts.DisplayUi, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp)
)

@Composable
fun HisnDhikrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HisnColorScheme,
        typography = HisnTypography,
        content = content
    )
}
