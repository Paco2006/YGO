package com.duelscan.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.duelscan.app.domain.model.Accent
import com.duelscan.app.domain.model.ThemeMode

private fun dark(primary: Long, secondary: Long, container: Long, bg: Long, surface: Long) = darkColorScheme(
    primary = Color(primary), onPrimary = Color(0xFF15101F),
    primaryContainer = Color(container), onPrimaryContainer = Color(0xFFF7F2FF),
    secondary = Color(secondary), onSecondary = Color(0xFF15101F),
    secondaryContainer = Color(container), onSecondaryContainer = Color(0xFFF7F2FF),
    tertiary = Color(secondary), background = Color(bg), surface = Color(bg),
    surfaceContainerLow = Color(surface), surfaceContainer = Color(surface),
    surfaceContainerHigh = Color(surface), surfaceContainerHighest = Color(surface), surfaceVariant = Color(surface),
)

private fun light(primary: Long, secondary: Long, container: Long, bg: Long, surface: Long) = lightColorScheme(
    primary = Color(primary), onPrimary = Color.White,
    primaryContainer = Color(container), onPrimaryContainer = Color(0xFF1B1526),
    secondary = Color(secondary), onSecondary = Color.White,
    secondaryContainer = Color(container), onSecondaryContainer = Color(0xFF1B1526),
    tertiary = Color(secondary), background = Color(bg), surface = Color(bg),
    surfaceContainerLow = Color(surface), surfaceContainer = Color(surface),
    surfaceContainerHigh = Color(surface), surfaceContainerHighest = Color(surface), surfaceVariant = Color(surface),
)

private fun scheme(accent: Accent, isDark: Boolean): ColorScheme = when (accent) {
    Accent.BLUE_EYES ->
        if (isDark) dark(0xFF7FE3F5, 0xFFC5CED8, 0xFF12485A, 0xFF0C151B, 0xFF16242D)
        else light(0xFF00687A, 0xFF54616E, 0xFFBDEBF4, 0xFFF5FAFC, 0xFFE4EEF2)
    Accent.MILLENNIUM ->
        if (isDark) dark(0xFFFFC247, 0xFFE0A96D, 0xFF5A3D00, 0xFF100E0B, 0xFF1F1B15)
        else light(0xFF825500, 0xFF6F4E2A, 0xFFFFDEA8, 0xFFFFF9EF, 0xFFF4EAD8)
    else ->
        if (isDark) dark(0xFFC9A7FF, 0xFFF2C14E, 0xFF45277A, 0xFF130E1C, 0xFF211A30)
        else light(0xFF5B33A6, 0xFF7A5900, 0xFFE9DCFF, 0xFFFCF8FF, 0xFFF0E9F8)
}

@Composable
fun DuelTheme(mode: ThemeMode, accent: Accent, content: @Composable () -> Unit) {
    val isDark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        else -> true
    }
    val context = LocalContext.current
    var colors = if (accent == Accent.DYNAMIC && Build.VERSION.SDK_INT >= 31) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else scheme(accent, isDark)
    if (mode == ThemeMode.AMOLED) {
        val near = Color(0xFF0D0D0D)
        colors = colors.copy(
            background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
            surfaceContainerLow = near, surfaceContainer = near, surfaceContainerHigh = near,
            surfaceContainerHighest = Color(0xFF151515), surfaceVariant = near,
        )
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}
