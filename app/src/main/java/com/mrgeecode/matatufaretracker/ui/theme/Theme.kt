package com.mrgeecode.matatufaretracker.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = FareYellow,
    onPrimary = FareBlack,
    secondary = FareGreen,
    onSecondary = Color.White,
    background = Color.White,
    surface = FareLightGray,
    error = FareRed
)

private val DarkColors = darkColorScheme(
    primary = FareYellowDark,
    onPrimary = Color.White,
    secondary = FareGreen,
    onSecondary = Color.White,
    background = FareBlack,
    surface = Color(0xFF2A2A2A),
    error = FareRed
)

@Composable
fun MatatuFareTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Was `true` — that let Android 12+ dynamic (wallpaper-based) colors silently
    // override the yellow/black brand palette. Brand identity should win by default;
    // only opt into dynamic color deliberately (e.g. behind a settings toggle).
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}