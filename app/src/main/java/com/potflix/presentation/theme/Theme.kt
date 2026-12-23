package com.potflix.presentation.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.material.ripple.LocalRippleTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.RippleTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// SAMFLIX is dark only. Every role is set so Material components need no per-screen colours.
private val SamColorScheme = darkColorScheme(
    primary = SamAccent,
    onPrimary = SamOnAccent,
    primaryContainer = SamAccentPressed,
    onPrimaryContainer = SamOnAccent,
    secondary = SamAccent,
    onSecondary = SamOnAccent,
    secondaryContainer = SamSurfaceRaised,
    onSecondaryContainer = SamText,
    tertiary = SamAccent,
    onTertiary = SamOnAccent,
    background = SamBackground,
    onBackground = SamText,
    surface = SamSurface,
    onSurface = SamText,
    surfaceVariant = SamSurfaceRaised,
    onSurfaceVariant = SamTextMuted,
    surfaceContainerLowest = SamBackground,
    surfaceContainerLow = SamSurface,
    surfaceContainer = SamSurface,
    surfaceContainerHigh = SamSurfaceRaised,
    surfaceContainerHighest = SamSurfaceRaised,
    outline = SamOutline,
    outlineVariant = SamOutline,
    error = SamError,
    onError = SamOnAccent
)

@Composable
fun PotFlixTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(colorScheme = SamColorScheme, typography = Typography) {
        // On a TV the remote moves a highlight; Material's default is a faint 10% wash that's
        // hard to see from the sofa, so focused items get a strong white one instead (white, not
        // blue, so it also shows on blue buttons).
        val isTv = remember { com.potflix.util.TvUtils.isTelevision(view.context) }
        if (isTv) {
            CompositionLocalProvider(LocalRippleTheme provides TvRippleTheme, content = content)
        } else {
            content()
        }
    }
}

@Suppress("DEPRECATION_ERROR", "DEPRECATION")
private object TvRippleTheme : RippleTheme {
    @Composable
    override fun defaultColor(): Color = Color.White

    @Composable
    override fun rippleAlpha(): RippleAlpha =
        RippleAlpha(draggedAlpha = 0.16f, focusedAlpha = 0.28f, hoveredAlpha = 0.2f, pressedAlpha = 0.3f)
}
