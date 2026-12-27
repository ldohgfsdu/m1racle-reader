package com.m1racle.reader.ui.home

import com.m1racle.reader.ui.theme.M1racleCornerRadius
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Home reading-entry tokens.
 * GlassPolicy: floating navigation and reading controls only. Hero and list rows are solid.
 */
object HomeDesignTokens {
    /** Unified page rail: brand text, section title, cards all at 24dp. */
    val PageHorizontal = 24.dp
    val PageMaxWidth = 560.dp
    val CardGap = 12.dp

    /** "最近文件" → first card: section reads continuous with the list. */
    val HeaderToFirstCardGap = 2.dp

    val AppNameToSubtitle = 8.dp
    val SubtitleToSectionGap = 16.dp


    val RadiusCard = M1racleCornerRadius.card
    val CardShape = RoundedCornerShape(RadiusCard)

    /**
     * Utility actions use the platform-positioned solid menu with the shared corner.
     */
    val MenuCorner = 12.dp
    val MenuShape = RoundedCornerShape(MenuCorner)

    val AppNameSize = 18.sp
    val AppNameLine = 26.sp
    val AppSubtitleSize = 12.sp
    val SectionTitleSize = 14.sp

    // ── H2.2 Reading Hub ────────────────────────────────────────────────────

    /**
     * Continue Reading hero uses L2 [M1racleSurface.hero], never glass.
     */
    val HeroCorner = RadiusCard
    val HeroShape = RoundedCornerShape(HeroCorner)
    val HeroPaddingH = 20.dp
    val HeroPaddingV = 20.dp
    val HeroCaptionSize = 12.sp
    val HeroTitleSize = 18.sp
    val HeroTitleLine = 26.sp
    val HeroMetaSize = 12.sp

    /**
     * 底部悬浮 Glass Dock（与阅读控件共用轻折射磨砂配方）：
     * 悬浮胶囊，四入口，内容以底部 inset 避让——永不遮挡内容。
     */
    val DockIconSize = 23.dp
    val DockLabelStyle
        @Composable get() = MaterialTheme.typography.labelSmall.copy(
            fontSize = DockLabelSize, lineHeight = DockLabelSize, fontWeight = FontWeight.Medium)
    val DockHeight
        @Composable get(): androidx.compose.ui.unit.Dp {
            val labelHeight = rememberTextMeasurer().measure("首页", DockLabelStyle, maxLines = 1).size.height
            val density = LocalDensity.current
            // Normal labels use the compact reference rail. Enlarged accessibility
            // text also reserves 4dp of breathing room inside the padded touch area.
            val clearance = if (density.fontScale > 1.3f) 20.dp else 12.dp
            return with(density) { maxOf(59.dp, DockIconSize + (labelHeight + 2).toDp() + clearance) }
        }
    val DockBottomGap = 6.dp
    /** Scroll content clears the Dock; system navigation inset is applied by the page. */
    val DockContentClearance
        @Composable get() = DockHeight + DockBottomGap + 24.dp
    val DockHorizontalMargin = 14.dp
    val DockLabelSize = 12.sp
    val DockItemWeight: Float = 1f
    val DockMaxWidth = 440.dp
    val DockContentPadding = 4.dp
}

