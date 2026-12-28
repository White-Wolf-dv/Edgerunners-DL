package com.edgerunners.dl.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LocalCyberColors = staticCompositionLocalOf { NightCityDarkTokens }
private val LocalFxActive = staticCompositionLocalOf { true }

object CyberTheme {
    val colors: CyberColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalCyberColors.current

    val fxActive: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalFxActive.current
}

fun isSystemReduceMotionEnabled(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    scale <= 0.01f
}.getOrDefault(false)

@Composable
fun EdgerunnersTheme(
    isDark: Boolean,
    fxEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val tokens = if (isDark) NightCityDarkTokens else CorpLightTokens
    val reduceMotion = remember(context) { isSystemReduceMotionEnabled(context) }
    val effectiveFx = fxEnabled && !reduceMotion

    val materialScheme = remember(tokens) {
        if (tokens.isDark) {
            darkColorScheme(
                primary = tokens.hazard,
                onPrimary = tokens.onHazard,
                secondary = tokens.accent,
                onSecondary = tokens.onAccent,
                background = tokens.bg,
                onBackground = tokens.text,
                surface = tokens.panel,
                onSurface = tokens.text,
                surfaceVariant = tokens.panelElevated,
                onSurfaceVariant = tokens.muted,
                error = tokens.danger,
                onError = tokens.onDanger,
                outline = tokens.line,
            )
        } else {
            lightColorScheme(
                primary = tokens.activeControlBg,
                onPrimary = tokens.activeControlInk,
                secondary = tokens.accent,
                onSecondary = tokens.onAccent,
                background = tokens.bg,
                onBackground = tokens.text,
                surface = tokens.panel,
                onSurface = tokens.text,
                surfaceVariant = tokens.panelElevated,
                onSurfaceVariant = tokens.muted,
                error = tokens.danger,
                onError = tokens.onDanger,
                outline = tokens.line,
            )
        }
    }

    CompositionLocalProvider(
        LocalCyberColors provides tokens,
        LocalFxActive provides effectiveFx,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content,
        )
    }
}
