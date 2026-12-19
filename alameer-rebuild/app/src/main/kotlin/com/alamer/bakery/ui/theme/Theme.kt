package com.alamer.bakery.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

// لوحة الداكن المعتمدة — مستأنسة من التصميم البصري المرجعي (style.css):
// خلفية داكنة #14201A، أسطح #222، نص #FFF، لكنة عنبر #F1C471، أخضر #9ED29E، تحذير #FF9C9C
private val AlamerDark = darkColorScheme(
    primary = Color(0xFFF1C471),
    onPrimary = Color(0xFF14201A),
    secondary = Color(0xFF9ED29E),
    onSecondary = Color(0xFF14201A),
    tertiary = Color(0xFFB9D18B),
    background = Color(0xFF14201A),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF222222),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF333333),
    onSurfaceVariant = Color(0xFFB9C4B9),
    error = Color(0xFFFF9C9C),
    onError = Color(0xFF222222),
)

/** الثيم الداكن المعتمد — RTL إجباري دائماً (واجهة عربية من اليمين لليسار). */
@Composable
fun AlamerTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = AlamerDark,
            content = content,
        )
    }
}
