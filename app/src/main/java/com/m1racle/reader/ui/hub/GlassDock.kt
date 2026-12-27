package com.m1racle.reader.ui.hub

import com.m1racle.reader.ui.theme.M1racleReaderTheme
import com.m1racle.reader.ui.material.GlassMaterialRole
import com.m1racle.reader.ui.material.glassMaterial
import androidx.compose.foundation.shape.CircleShape
import com.m1racle.reader.design.RadixColors
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.m1racle.reader.R
import com.m1racle.reader.ui.home.HomeDesignTokens
import com.m1racle.reader.ui.material.LocalGlassEnvironment
import com.m1racle.reader.ui.theme.M1racleMotion
import com.m1racle.reader.ui.material.QaCoolapk
import com.m1racle.reader.ui.material.QaGlass
import com.m1racle.reader.ui.material.qaCoolapkImportGlyph
import com.m1racle.reader.ui.material.qaCoolapkImportTint
import com.m1racle.reader.ui.material.coolapk
import com.m1racle.reader.ui.material.qaDockSelectedText
import com.m1racle.reader.ui.material.qaGlassPrimaryText

/**
 * Hub page frame. The navigation owner captures the page for its sibling dock.
 */
@Composable
fun HubGlassShell(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().background(M1racleReaderTheme.surface.hubCanvas).hubPageWidth()) {
        content()
    }
}

@Composable
internal fun Modifier.hubPageWidth(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .wrapContentWidth()
        .widthIn(max = HomeDesignTokens.PageMaxWidth)

private data class DockEntry(
    val destination: HubDestination,
    val selectedIcon: ImageVector,
    val labelRes: Int,
)

private val dockEntries = listOf(
    DockEntry(HubDestination.HOME, Icons.Filled.Home, R.string.hub_nav_home),
    DockEntry(HubDestination.LIBRARY, Icons.AutoMirrored.Filled.MenuBook, R.string.hub_nav_library),
    DockEntry(HubDestination.BOOKMARKS, Icons.Filled.Bookmarks, R.string.hub_nav_bookmarks),
    DockEntry(HubDestination.SETTINGS, Icons.Filled.Settings, R.string.hub_nav_settings),
)

/** The action is a sibling of the four destinations and never participates in navigation drags. */
@Composable
fun GlassDock(
    onSelect: (HubDestination) -> Unit,
    onImportDocument: () -> Unit,
    importing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val motion = LocalHubDockMotion.current
    // QA variant 2 (Coolapk) changes material only; geometry is always production.
    val dockHeight = HomeDesignTokens.DockHeight
    val dockBottomGap = HomeDesignTokens.DockBottomGap
    val dockMargin = HomeDesignTokens.DockHorizontalMargin
    Box(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .padding(horizontal = dockMargin)
                .padding(bottom = dockBottomGap)
                .widthIn(max = HomeDesignTokens.DockMaxWidth).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OpticalDockTabs(
                selectedSlot = motion.selected.ordinal,
                onTabSelected = { slot -> onSelect(HubDestination.entries[slot]) },
                containerHeight = dockHeight,
                modifier = Modifier.weight(1f).selectableGroup().testTag("dock-capsule"),
            ) { tabBackdrops, sampleLens, pressedSlot ->
                dockEntries.forEachIndexed { index, entry ->
                    OpticalDockTab(
                        onClick = { if (entry.destination != motion.selected) onSelect(entry.destination) },
                        selected = entry.destination == motion.selected,
                    ) {
                        DockTabVisual(entry, selected = entry.destination == motion.selected,
                            backdrop = tabBackdrops[index], sampleLens = sampleLens, pressed = index == pressedSlot)
                    }
                }
            }
            DockImportAction(onImportDocument, enabled = !importing, modifier = Modifier.size(minOf(dockHeight, 54.dp)))
        }
    }
}

/**
 * The independent action uses the same live material as the rail.
 * QA variant 2 retains its own material comparison.
 */
internal fun dockImportFill(
    enabled: Boolean,
    coolapk: Boolean,
    dark: Boolean,
): Color = when {
    !enabled -> (if (dark) RadixColors.GrayDark6 else RadixColors.Gray6).copy(alpha = .32f)
    coolapk -> qaCoolapkImportTint(dark)
    else -> Color.Transparent
}

@Composable
private fun DockImportAction(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val coolapk = QaGlass.selection.coolapk
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) (if (coolapk) QaCoolapk.ImportPressScale else .92f) else 1f,
        if (!coolapk) M1racleMotion.normal
        else if (pressed) androidx.compose.animation.core.tween(QaCoolapk.PressInMillis,
            easing = androidx.compose.animation.core.LinearOutSlowInEasing)
        else androidx.compose.animation.core.spring(QaCoolapk.ReleaseDampingRatio, QaCoolapk.ReleaseStiffness),
        label = "dock-import-press")
    val dark = LocalGlassEnvironment.current.isDark
    val importingDescription = stringResource(R.string.home_importing)
    val description = stringResource(R.string.import_file)
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .glassMaterial(GlassMaterialRole.Dock, CircleShape, pressed = pressed)
            .clip(CircleShape)
            .testTag("dock-import")
            .semantics {
                if (!enabled) {
                    contentDescription = description
                    stateDescription = importingDescription
                    liveRegion = LiveRegionMode.Polite
                }
            }
            .clickable(enabled = enabled, interactionSource = interaction, indication = null,
                role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().testTag("dock-import-surface")
            .background(dockImportFill(enabled, coolapk, dark), CircleShape),
            contentAlignment = Alignment.Center) {
            val glyphColor = if (coolapk && enabled) qaCoolapkImportGlyph(dark) else MaterialTheme.colorScheme.onSurface
            if (!enabled) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp).testTag("dock-import-progress")
                        .clearAndSetSemantics { },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    strokeWidth = 2.dp,
                )
            } else Canvas(Modifier.size(24.dp).semantics { contentDescription = description }) {
                val arm = 7.dp.toPx()
                val stroke = 2.5.dp.toPx()
                drawLine(glyphColor, center.copy(x = center.x - arm), center.copy(x = center.x + arm),
                    strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(glyphColor, center.copy(y = center.y - arm), center.copy(y = center.y + arm),
                    strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun DockTabVisual(
    entry: DockEntry,
    selected: Boolean,
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop,
    sampleLens: Boolean,
    pressed: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val visualTranslation = LocalDockVisualTranslation.current
    val dark = LocalGlassEnvironment.current.isDark
    val qa = QaGlass.selection
    // QA-only: night lens B uses white bold selected labels; variants pin unselected text.
    val qaSelected = if (selected) qaDockSelectedText(qa.dockNightLens, dark) else null
    val color = if (!sampleLens && selected) {
        if (dark) Color.White else Color.Black
    } else {
        // Keep the glyph mask opaque for the selection pass. Tinting a translucent
        // glyph a second time would leave the selected icon dim on dark glass.
        qaGlassPrimaryText(qa.variant, dark) ?: androidx.compose.ui.graphics.lerp(
            scheme.surface, scheme.onSurface, .85f,
        ).copy(alpha = scheme.onSurface.alpha)
    }
    // QA 档 3: selected label is pure black / white bold (blue only on the icon);
    // every label is Medium so it holds up over blurred content.
    val unified = qa.variant == com.m1racle.reader.ui.material.QaGlassVariant.UNIFIED
    val labelColor = if (unified && selected) qaGlassPrimaryText(qa.variant, dark) ?: color else color
    val iconScale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) .85f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = .72f, stiffness = 600f),
        label = "dock-tab-press",
    )
    com.m1racle.reader.ui.material.GlassBackdropSource(backdrop,
        modifier = modifier.graphicsLayer {
            translationX = visualTranslation()
        },
        enabled = sampleLens,
    ) {
    Column(
        modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp),
    ) {
        Icon(
            imageVector = entry.selectedIcon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(HomeDesignTokens.DockIconSize)
                .testTag("dock-icon-${entry.destination.name}"),
        )
        Text(
            text = stringResource(entry.labelRes),
            style = HomeDesignTokens.DockLabelStyle.let { base ->
                // Night lens B: bold selected label. Label size is production in every variant.
                val sized = base
                when {
                    qaSelected != null || (unified && selected) -> sized.copy(fontWeight = FontWeight.Bold)
                    unified -> sized.copy(fontWeight = FontWeight.Medium)
                    selected -> sized.copy(fontWeight = FontWeight.SemiBold)
                    else -> sized
                }
            },
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    }
}

