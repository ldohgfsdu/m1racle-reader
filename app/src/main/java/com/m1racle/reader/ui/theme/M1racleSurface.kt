package com.m1racle.reader.ui.theme

import androidx.compose.ui.graphics.lerp
import com.m1racle.reader.design.RadixColors
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Hub panels share one elevated surface. Keep the actual reading paper independent. */
@Immutable
data class M1racleSurface(
    val hubCanvas: Color,
    val background: Color,
    val list: Color,
    val hero: Color,
    val overlay: Color,
)

object M1racleCornerRadius {
    val control = 8.dp
    val card = 18.dp
    val container = 22.dp
}

/** Elevation is reserved for floating menus that overlap other content. */
object M1racleElevation {
    val none = 0.dp
    val overlay = 2.dp
}

/**
 * The only places glass may appear. Lists, file rows, hero, PDF pages,
 * and the add button are not in this set.
 */
enum class M1racleGlassUsage {
    Toolbar,
    Dock,
    Menu,
}

object M1racleGlassPolicy {
    val allowed = setOf(
        M1racleGlassUsage.Toolbar,
        M1racleGlassUsage.Dock,
        M1racleGlassUsage.Menu,
    )

    fun allows(usage: M1racleGlassUsage): Boolean = usage in allowed
}

fun m1racleSurface(dark: Boolean): M1racleSurface =
    if (dark) DarkM1racleSurface else LightM1racleSurface

private val LightM1racleSurface = M1racleSurface(
    hubCanvas = lerp(RadixColors.Gray3, RadixColors.Blue2, 0.34f),
    background = PaperBackground,
    list = PaperBackground,
    hero = PaperSurfaceContainerLow,
    overlay = PaperSurface,
)

private val DarkM1racleSurface = M1racleSurface(
    hubCanvas = InkBackground,
    background = InkBackground,
    list = InkBackground,
    hero = InkSurfaceContainerLow,
    overlay = InkSurface,
)

val LocalM1racleSurface = staticCompositionLocalOf { LightM1racleSurface }
