package com.m1racle.reader.ui.material

import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import com.m1racle.reader.data.settings.GlassMode

/**
 * Where glass is shown. Only the resolver may map this onto tint/shadow/lens.
 * APP_* = hub / settings. READER_* = document chrome. Same dark bit currently
 * yields the same numbers (R36.1 visual equivalence).
 */
enum class GlassEnvironment {
    APP_LIGHT,
    APP_DARK,
    READER_LIGHT,
    READER_DARK,
    ;

    val isDark: Boolean
        get() = this == APP_DARK || this == READER_DARK

    companion object {
        fun app(dark: Boolean): GlassEnvironment = if (dark) APP_DARK else APP_LIGHT

        fun reader(dark: Boolean): GlassEnvironment = if (dark) READER_DARK else READER_LIGHT
    }
}

/**
 * Device/window sampling ability. R36.1 does not change FULL_OPTICAL looks.
 * SOLID_FALLBACK is the cross-window / no-host path already used by Dialog.
 */
enum class GlassCapability {
    FULL_OPTICAL,
    BLUR_ONLY,
    SOLID_FALLBACK,
}

/** Shared physical direction, resolved only by GlassMaterialEngine. */
enum class GlassOpticalFamily {
    INTERACTIVE,
    CONTENT,
    PANEL,
    FALLBACK,
}

/**
 * Content glyphs are not a function of [GlassMaterialSpec.surfaceColor] alpha.
 * Whole-control hide/show uses a separate visibility alpha at the animation layer.
 */
data class GlassForegroundPolicy(
    val contentAlpha: Float = 1f,
    val mutedAlpha: Float,
)

object GlassCapabilityProbe {
    /** Window/shape constraints must be applied before choosing a material. */
    fun forSurface(
        device: GlassCapability,
        sampleBackdrop: Boolean,
        hasBackdrop: Boolean,
        supportsLens: Boolean,
    ): GlassCapability = when {
        !sampleBackdrop || !hasBackdrop || device == GlassCapability.SOLID_FALLBACK ->
            GlassCapability.SOLID_FALLBACK
        !supportsLens || device == GlassCapability.BLUR_ONLY -> GlassCapability.BLUR_ONLY
        else -> GlassCapability.FULL_OPTICAL
    }

    fun detect(
        sdk: Int,
        lowRam: Boolean,
        powerSave: Boolean,
        mode: GlassMode,
    ): GlassCapability = forMode(
        when {
            sdk < Build.VERSION_CODES.S -> GlassCapability.SOLID_FALLBACK
            sdk < Build.VERSION_CODES.TIRAMISU || lowRam || powerSave -> GlassCapability.BLUR_ONLY
            else -> GlassCapability.FULL_OPTICAL
        },
        mode,
    )

    internal fun forMode(device: GlassCapability, mode: GlassMode): GlassCapability = when {
        mode == GlassMode.Off -> GlassCapability.SOLID_FALLBACK
        mode == GlassMode.BlurOnly && device == GlassCapability.FULL_OPTICAL -> GlassCapability.BLUR_ONLY
        else -> device
    }
}

val LocalGlassEnvironment = staticCompositionLocalOf { GlassEnvironment.APP_LIGHT }

val LocalGlassCapability = staticCompositionLocalOf { GlassCapability.FULL_OPTICAL }

internal val LocalGlassMode = staticCompositionLocalOf { GlassMode.Auto }
