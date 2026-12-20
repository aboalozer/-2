package com.alamer.bakery.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val AlamerPrimary = Color(0xFF205B44)
val AlamerGold = Color(0xFFE7B75F)
val AlamerGoldText = Color(0xFF4C3911)
val AlamerOuterBackground = Color(0xFFE7EBE7)
val AlamerBackground = Color(0xFFF7F8F4)
val AlamerSurface = Color(0xFFFFFFFF)
val AlamerBorder = Color(0xFFE2E8DF)
val AlamerMuted = Color(0xFF84938A)
val AlamerMutedSecondary = Color(0xFF718178)
val AlamerLineText = Color(0xFF52675A)
val AlamerHeaderSubtitle = Color(0xFFD3E6DB)
val AlamerStepper = Color(0xFFEDF3ED)
val AlamerDangerMuted = Color(0xFF9B6855)
val AlamerDisabled = Color(0xFFAEBCB3)

val AlamerCardShape = RoundedCornerShape(14.dp)
val AlamerSmallShape = RoundedCornerShape(13.dp)

private val AlamerLight = lightColorScheme(
    primary = AlamerPrimary,
    onPrimary = Color.White,
    secondary = AlamerGold,
    onSecondary = AlamerGoldText,
    background = AlamerBackground,
    onBackground = Color(0xFF233830),
    surface = AlamerSurface,
    onSurface = Color(0xFF233830),
    surfaceVariant = AlamerStepper,
    onSurfaceVariant = AlamerLineText,
    outline = AlamerBorder,
    error = AlamerDangerMuted,
)

@Composable
fun AlamerTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = AlamerLight,
            shapes = androidx.compose.material3.Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(10.dp),
                medium = AlamerCardShape,
                large = RoundedCornerShape(15.dp),
            ),
            content = content,
        )
    }
}
