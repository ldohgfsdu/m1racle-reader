package com.m1racle.reader.ui.theme

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import com.m1racle.reader.design.RadixColors

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.m1racle.reader.data.settings.GlassMode
import com.m1racle.reader.ui.material.GlassCapabilityProbe
import com.m1racle.reader.ui.material.GlassEnvironment
import com.m1racle.reader.ui.material.LocalGlassCapability
import com.m1racle.reader.ui.material.LocalGlassEnvironment
import com.m1racle.reader.ui.material.LocalGlassMode

/**
 * Fixed brand schemes — **dynamic color is intentionally off**.
 * Light and dark use the official Radix Gray scales.
 * Wallpaper / Material You must not tint the chrome.
 */
val LocalReaderDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = PaperPrimary,
    onPrimary = PaperOnPrimary,
    primaryContainer = PaperPrimaryContainer,
    onPrimaryContainer = PaperOnPrimaryContainer,
    secondary = PaperSecondary,
    onSecondary = PaperOnSecondary,
    secondaryContainer = PaperSecondaryContainer,
    onSecondaryContainer = PaperOnSecondaryContainer,
    tertiary = PaperTertiary,
    onTertiary = PaperOnTertiary,
    tertiaryContainer = PaperTertiaryContainer,
    onTertiaryContainer = PaperOnTertiaryContainer,
    background = PaperBackground,
    onBackground = PaperOnBackground,
    surface = PaperSurface,
    onSurface = PaperOnSurface,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperOnSurfaceVariant,
    surfaceContainerLowest = PaperSurfaceContainerLowest,
    surfaceContainerLow = PaperSurfaceContainerLow,
    surfaceContainer = PaperSurfaceContainer,
    surfaceContainerHigh = PaperSurfaceContainerHigh,
    surfaceContainerHighest = PaperSurfaceContainerHighest,
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = PaperError,
    onError = PaperOnError,
    errorContainer = PaperErrorContainer,
    onErrorContainer = PaperOnErrorContainer,
    scrim = PaperScrim,
    inverseSurface = InkSurface,
    inverseOnSurface = InkOnSurface,
    inversePrimary = InkPrimary,
    surfaceTint = PaperPrimary,
    surfaceBright = PaperSurface,
    surfaceDim = PaperSurfaceContainerHighest,
)

private val DarkColorScheme = darkColorScheme(
    primary = InkPrimary,
    onPrimary = InkOnPrimary,
    primaryContainer = InkPrimaryContainer,
    onPrimaryContainer = InkOnPrimaryContainer,
    secondary = InkSecondary,
    onSecondary = InkOnSecondary,
    secondaryContainer = InkSecondaryContainer,
    onSecondaryContainer = InkOnSecondaryContainer,
    tertiary = InkTertiary,
    onTertiary = InkOnTertiary,
    tertiaryContainer = InkTertiaryContainer,
    onTertiaryContainer = InkOnTertiaryContainer,
    background = InkBackground,
    onBackground = InkOnBackground,
    surface = InkSurface,
    onSurface = InkOnSurface,
    surfaceVariant = InkSurfaceVariant,
    onSurfaceVariant = InkOnSurfaceVariant,
    surfaceContainerLowest = InkSurfaceContainerLowest,
    surfaceContainerLow = InkSurfaceContainerLow,
    surfaceContainer = InkSurfaceContainer,
    surfaceContainerHigh = InkSurfaceContainerHigh,
    surfaceContainerHighest = InkSurfaceContainerHighest,
    outline = InkOutline,
    outlineVariant = InkOutlineVariant,
    error = InkError,
    onError = InkOnError,
    errorContainer = InkErrorContainer,
    onErrorContainer = InkOnErrorContainer,
    scrim = InkScrim,
    inverseSurface = PaperSurface,
    inverseOnSurface = PaperOnSurface,
    inversePrimary = PaperPrimary,
    surfaceTint = InkPrimary,
    surfaceBright = InkSurfaceContainerHighest,
    surfaceDim = InkBackground,
)

private val LightExtra = M1racleReaderExtraColors(pdfCanvas = PaperPdfCanvas)
private val DarkExtra = M1racleReaderExtraColors(
    pdfCanvas = InkPdfCanvas,
    link = RadixColors.BlueDark11,
    warning = RadixColors.AmberDark11,
    success = RadixColors.GreenDark11,
    highlight = RadixColors.AmberDark4,
    highlightText = RadixColors.AmberDark12,
)

@Composable
fun M1racleReaderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /**
     * Reserved for a future settings toggle ("跟随系统取色").
     * Always false for now — fixed graphite / paper palettes only.
     */
    dynamicColor: Boolean = false,
    glassMode: GlassMode = GlassMode.Auto,
    content: @Composable () -> Unit,
) {
    // dynamicColor deliberately ignored: no Material You / wallpaper tints.
    @Suppress("UNUSED_VARIABLE")
    val ignoreDynamic = dynamicColor

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extra = if (darkTheme) DarkExtra else LightExtra
    val surface = m1racleSurface(darkTheme)

    val context = LocalContext.current.applicationContext
    val lowRam = remember(context) {
        context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    }
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var powerSave by remember(powerManager) { mutableStateOf(powerManager?.isPowerSaveMode == true) }
    DisposableEffect(context, powerManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                powerSave = powerManager?.isPowerSaveMode == true
            }
        }
        // POWER_SAVE_MODE_CHANGED is sent by the system only.
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        powerSave = powerManager?.isPowerSaveMode == true
        onDispose { context.unregisterReceiver(receiver) }
    }
    val glassCapability = GlassCapabilityProbe.detect(Build.VERSION.SDK_INT, lowRam, powerSave, glassMode)
    CompositionLocalProvider(
        LocalM1racleReaderExtraColors provides extra,
        LocalReaderDarkTheme provides darkTheme,
        LocalContentColor provides colorScheme.onSurface,
        LocalM1racleTypography provides DefaultM1racleTypography,
        LocalM1racleSurface provides surface,
        LocalGlassEnvironment provides GlassEnvironment.app(darkTheme),
        LocalGlassCapability provides glassCapability,
        LocalGlassMode provides glassMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = M1racleReaderTypography,
            content = content,
        )
    }
}
