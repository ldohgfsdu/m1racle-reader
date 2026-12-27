package com.m1racle.reader.ui.material

import com.m1racle.reader.design.RadixColors
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val GlassReferenceSize = 56f
internal val GlassMaxBlur = 24.dp

/** Scale from the measured short edge, including when a panel is animating. */
internal fun glassOpticalScale(shortEdgeDp: Float, referenceDp: Float = GlassReferenceSize): Float =
    (shortEdgeDp / referenceDp).coerceIn(0.6f, 1.8f)

/** Soft frosted surfaces with a shallow rim for production surfaces. */
@Immutable
internal data class LiquidGlassStyle(
    val blur: Dp,
    val tint: Color,
    val lensHeight: Dp,
    val lensAmount: Dp,
    val shadowAlpha: Float,
    val shadow: Dp = 8.dp,
    val highlightWidth: Dp = 0.75.dp,
    val highlightAlpha: Float = 0.34f,
)

internal fun liquidGlassStyle(role: GlassMaterialRole, dark: Boolean): LiquidGlassStyle =
    when (role) {
        GlassMaterialRole.SelectionLens, GlassMaterialRole.DockLens -> LiquidGlassStyle(
            blur = 0.dp,
            tint = (if (dark) RadixColors.White else RadixColors.Black).copy(
                alpha = when {
                    role == GlassMaterialRole.SelectionLens -> .06f
                    dark -> .18f
                    else -> .08f
                },
            ),
            lensHeight = if (role == GlassMaterialRole.SelectionLens) 2.dp else 0.dp,
            lensAmount = if (role == GlassMaterialRole.SelectionLens) 4.dp else 0.dp,
            shadow = 0.dp,
            shadowAlpha = if (dark) 0.24f else 0.12f,
            highlightAlpha = 0f,
        )
        GlassMaterialRole.Dock -> LiquidGlassStyle(
            // Keep the moving page visible through the rail even without a press.
            blur = 5.dp,
            tint = if (dark) Color.Black.copy(alpha = .30f) else Color(0xFFF5F5F5).copy(alpha = .42f),
            lensHeight = 16.dp,
            lensAmount = 32.dp,
            shadow = 12.dp,
            shadowAlpha = 0.10f,
            highlightWidth = 0.5.dp,
            highlightAlpha = if (dark) .78f else .96f,
        )
        GlassMaterialRole.Control, GlassMaterialRole.Capsule -> LiquidGlassStyle(
            blur = 16.dp,
            tint = if (dark) RadixColors.GrayDark3.copy(alpha = 0.56f) else RadixColors.White.copy(alpha = 0.62f),
            lensHeight = 4.dp,
            lensAmount = 3.dp,
            shadowAlpha = if (dark) 0.24f else 0.12f,
        )
        GlassMaterialRole.Menu -> LiquidGlassStyle(
            blur = 20.dp,
            tint = if (dark) RadixColors.GrayDark3.copy(alpha = 0.78f) else RadixColors.White.copy(alpha = 0.72f),
            lensHeight = 4.dp,
            lensAmount = 2.dp,
            shadowAlpha = if (dark) 0.24f else 0.12f,
            highlightAlpha = 0.40f,
        )
        GlassMaterialRole.ExpandedMenu -> LiquidGlassStyle(
            blur = 22.dp,
            tint = if (dark) RadixColors.GrayDark3.copy(alpha = 0.84f) else RadixColors.White.copy(alpha = 0.80f),
            lensHeight = 4.dp,
            lensAmount = 2.dp,
            shadowAlpha = if (dark) 0.24f else 0.12f,
        )
        GlassMaterialRole.SettingsCard -> LiquidGlassStyle(
            blur = 14.dp,
            tint = if (dark) RadixColors.GrayDark3.copy(alpha = 0.84f) else RadixColors.White.copy(alpha = 0.82f),
            lensHeight = 4.dp,
            lensAmount = 2.dp,
            shadowAlpha = if (dark) 0.24f else 0.12f,
        )
        GlassMaterialRole.ProgressiveChrome -> error("The Markdown scroll edge uses a fixed gradient")
        GlassMaterialRole.Dialog -> error("A dialog uses the window-isolated plate")
    }

