package com.m1racle.reader.ui.hub

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.m1racle.reader.ui.theme.M1racleMotion
import androidx.compose.animation.core.EaseOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.m1racle.reader.ui.material.*
import com.m1racle.reader.ui.home.HomeDesignTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

internal val LocalDockVisualTranslation = staticCompositionLocalOf<() -> Float> { { 0f } }

internal fun dockSlotAt(x: Float, width: Float, rtl: Boolean): Int {
    if (width <= 0f) return 0
    val last = HubDestination.entries.lastIndex
    val physical = (x / (width / HubDestination.entries.size)).toInt().coerceIn(0, last)
    return if (rtl) last - physical else physical
}

internal fun dockLensStretch(velocity: Float): Float =
    (velocity / 20f).coerceIn(-1f, 1f)

// Optics lead the pickup. The two axes settle independently after release.
private val DockOpticalPress = spring(1f, 1000f, 0.001f)
private val DockHorizontalPickup = spring(0.6f, 250f, 0.001f)
private val DockVerticalPickup = spring(0.7f, 250f, 0.001f)
internal const val DockPressedScale = .90f
internal fun dockLensPickupScale(progress: Float): Float =
    1f + (DockPressedScale - 1f) * progress.coerceIn(-.3f, 1.3f)
internal fun dockLensScaleX(strain: Float): Float = 1f / (1f - (strain * .75f).coerceIn(-.2f, .2f))
internal fun dockLensScaleY(strain: Float): Float = 1f - (strain * .10f).coerceIn(-.09f, .09f)
internal fun dockPanelOffset(drag: Float, width: Float, limit: Float): Float =
    if (width <= 0f) 0f else limit * drag.sign * EaseOut.transform((abs(drag) / width).coerceIn(0f, 1f))

@Composable
internal fun RowScope.OpticalDockTab(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.weight(1f).fillMaxHeight().selectable(
                selected = selected, role = Role.Tab, interactionSource = null,
                indication = null, onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        content = content,
    )
}

/** Product-owned navigation interaction using the same renderer as PDF chrome.
 * Navigation owns selection. Pointer state is temporary and commits once on up.
 * The import slot is excluded from this gesture, so its own click remains native.
 */
@Composable
internal fun OpticalDockTabs(
    selectedSlot: Int,
    onTabSelected: (Int) -> Unit,
    containerHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(
        tabBackdrops: List<LayerBackdrop>,
        sampleLens: Boolean,
        pressedSlot: Int,
    ) -> Unit,
) {
    val haptics by rememberUpdatedState(LocalHapticFeedback.current)
    val owner by rememberUpdatedState(selectedSlot)
    val commit by rememberUpdatedState(onTabSelected)
    val position = remember { Animatable(selectedSlot.toFloat()) }
    var settleFrom by remember { mutableStateOf<Float?>(null) }
    var held by remember { mutableStateOf(false) }
    var preview by remember { mutableFloatStateOf(selectedSlot.toFloat()) }
    var pickupOrigin by remember { mutableFloatStateOf(selectedSlot.toFloat()) }
    var strain by remember { mutableFloatStateOf(0f) }
    var lastMovement by remember { mutableLongStateOf(0L) }
    val pressTarget = if (held) 1f else 0f
    val press = animateFloatAsState(pressTarget, DockOpticalPress, label = "dock-lens-press")
    val pickupX = animateFloatAsState(pressTarget, DockHorizontalPickup, label = "dock-lens-width")
    val pickupY = animateFloatAsState(pressTarget, DockVerticalPickup, label = "dock-lens-height")
    // A tap picks up the current lens and carries it to the pressed tab.
    // Once pickup finishes, dragging follows the finger without extra lag.
    val logicalPosition = remember { derivedStateOf {
        if (held) pickupOrigin + (preview - pickupOrigin) * press.value.coerceIn(0f, 1f)
        else settleFrom ?: position.value
    } }
    val panelReturn = remember { Animatable(0f) }
    LaunchedEffect(held) {
        if (!held) {
            panelReturn.animateTo(0f, M1racleMotion.normal)
        }
    }
    val pressedSlot by remember { derivedStateOf { if (held) preview.roundToInt() else -1 } }
    val scope = rememberCoroutineScope()
    val deformation = animateFloatAsState(strain,
        if (held) M1racleMotion.normal else spring(1f, 3600f, .001f), label = "dock-lens-velocity")
    LaunchedEffect(held) {
        if (held) {
            snapshotFlow { lastMovement }.collectLatest {
                delay(80)
                strain = 0f
            }
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dockBackdrop = rememberLayerBackdrop()
    // Record each visible tab once so its selected foreground stays sharp
    // over the sampled rail, including during a drag between two tabs.
    val tabBackdrops = listOf(rememberLayerBackdrop(), rememberLayerBackdrop(),
        rememberLayerBackdrop(), rememberLayerBackdrop())
    val dark = LocalGlassEnvironment.current.isDark
    val accent = if (dark) Color.White else Color.Black
    val selection = liquidGlassStyle(GlassMaterialRole.DockLens, dark).tint
    val tintPaint = remember(accent) { Paint().apply { colorFilter = ColorFilter.tint(accent) } }
    val root = LocalGlassBackdropHost.current?.root
    val sampleLens = root != null && LocalGlassCapability.current == GlassCapability.FULL_OPTICAL
    // Capture the visible dock once. The lens is a sibling and can never be
    // recorded into its own source; there is no substitute rail or foreground.
    val capsule = remember { RoundedCornerShape(50) }
    LaunchedEffect(selectedSlot, held) {
        if (!held) {
            settleFrom?.let { position.snapTo(it); settleFrom = null }
            position.animateTo(selectedSlot.toFloat(), spring(dampingRatio = .86f, stiffness = 480f))
        }
    }
    BoxWithConstraints(modifier.height(containerHeight).pointerInput(rtl) {
        awaitEachGesture {
            var releasedSlot: Int? = null
            try {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val inset = HomeDesignTokens.DockContentPadding.toPx()
                val width = (size.width - 2f * inset).coerceAtLeast(1f)
                val startSlot = dockSlotAt(down.position.x - inset, width, rtl)
                if (!down.isConsumed) {
                    down.consume()
                    pickupOrigin = logicalPosition.value
                    held = true
                    preview = startSlot.toFloat()
                    scope.launch { panelReturn.snapTo(0f) }
                    var previous = down
                    var tracking = true
                    while (tracking) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || event.changes.count { it.pressed } > 1 || change.isConsumed) {
                            event.changes.forEach { it.consume() }
                            tracking = false
                        } else if (!change.pressed) {
                            // Resolve the destination without moving the rendered lens on UP.
                            releasedSlot = dockSlotAt(change.position.x - inset, width, rtl)
                                .takeIf { change.position.x in 0f..size.width.toFloat() && change.position.y in 0f..size.height.toFloat() }
                            change.consume()
                            tracking = false
                        } else {
                            val direction = if (rtl) -1f else 1f
                            val slotWidth = width / HubDestination.entries.size
                            val drag = change.position.x - down.position.x
                            val movement = change.position.x - previous.position.x
                            if (movement != 0f) {
                                preview = (startSlot + drag / slotWidth * direction).coerceIn(0f, HubDestination.entries.lastIndex.toFloat())
                                scope.launch { panelReturn.snapTo(drag) }
                                val seconds = (change.uptimeMillis - previous.uptimeMillis).coerceAtLeast(1) / 1000f
                                strain = dockLensStretch(movement / slotWidth / seconds)
                                lastMovement = change.uptimeMillis
                            }
                            change.consume()
                            previous = change
                        }
                    }
                }
            } finally {
                if (held) {
                    // Continue from the rendered position even after a short
                    // tap, rather than jumping to an unfinished pickup target.
                    settleFrom = logicalPosition.value
                    held = false
                    strain = 0f
                }
            }
            releasedSlot?.takeUnless { it == owner }?.let { slot ->
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                commit(slot)
            }
        }
    }) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val maxFollow = with(density) { 4.dp.toPx() }
        val growth = with(density) { 4.dp.toPx() }
        val panelOffset = remember(widthPx, maxFollow) { derivedStateOf {
            dockPanelOffset(panelReturn.value, widthPx, maxFollow)
        } }
        val translation = remember(panelOffset) { { panelOffset.value } }
        val dockWidth = maxWidth
        val railHeightPx = with(density) { containerHeight.roundToPx().toFloat() }
        val lensScale = remember(pickupX, pickupY, deformation) { derivedStateOf {
            // Release the drag stretch with the gesture. Bound the residual velocity
            // separately so a fast release cannot spring outside the rail.
            Offset(dockLensPickupScale(pickupX.value) * dockLensScaleX(
                if (held) deformation.value else deformation.value.coerceIn(-.05f, .05f),
            ),
                // End the drag squeeze on release while the width and pickup springs settle.
                dockLensPickupScale(pickupY.value) * dockLensScaleY(
                    if (held) deformation.value else deformation.value.coerceIn(-.10f, .10f),
                ))
        } }
        CompositionLocalProvider(LocalDockVisualTranslation provides translation) {
        // Resolve under the page host, before the capture masks it. The visible
        // dock samples only the page, never the layer that records the dock.
        val dockMaterial = Modifier.fillMaxSize().glassMaterial(
            GlassMaterialRole.Dock, capsule,
            pressed = held, interactionProgress = press, sourceBackdrop = root,
            layerBlock = remember(panelOffset, growth, press) { {
                translationX = panelOffset.value
                val scale = 1f + growth / size.width * press.value
                scaleX = scale
                scaleY = scale
            } },
        )
        // Include the actual rail's small outward pickup and shadow in the
        // recorded bounds. The visible dock and its hitboxes keep their size.
        GlassBackdropSource(dockBackdrop,
            Modifier.requiredSize(dockWidth + 32.dp, containerHeight + 32.dp),
            enabled = sampleLens,
        ) {
            Box(Modifier.align(Alignment.Center).size(dockWidth, containerHeight)) {
                Box(dockMaterial.testTag("dock-material").clip(capsule))
            }
        }
        val slotWidth = (maxWidth - HomeDesignTokens.DockContentPadding * 2) / HubDestination.entries.size
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val lensOffset = remember(slotWidthPx, density) { derivedStateOf {
            val logical = logicalPosition.value
            with(density) { HomeDesignTokens.DockContentPadding.toPx() } + logical * slotWidthPx
        } }
        val lensBounds = Modifier.align(Alignment.CenterStart)
            .offset { IntOffset(lensOffset.value.roundToInt(), 0) }
            .size(slotWidth, containerHeight - 8.dp)
        val lensTransform: GraphicsLayerScope.() -> Unit =
            remember(lensScale, panelOffset, lensOffset, rtl, railHeightPx) {
                {
                    // Restore fractions lost to integer placement before sampling.
                    val x = lensOffset.value
                    val remainder = (x - x.roundToInt()) * if (rtl) -1f else 1f
                    translationX = panelOffset.value + remainder
                    val verticalInset = (railHeightPx - size.height) / 2f
                    translationY = verticalInset - verticalInset.roundToInt()
                    scaleX = lensScale.value.x
                    scaleY = lensScale.value.y
                }
            }
        if (!sampleLens) {
            // The ordinary indicator sits under the one row of accessible labels.
            Box(
                lensBounds.graphicsLayer(lensTransform)
                    .background(selection, capsule)
                    .testTag("dock-selection").clearAndSetSemantics {},
            )
        }
        Row(Modifier.fillMaxSize().padding(horizontal = HomeDesignTokens.DockContentPadding)) {
            content(tabBackdrops, sampleLens, pressedSlot)
        }
        if (!sampleLens) return@CompositionLocalProvider
        // Cancel the rail's pickup expansion only in the lens's optical image.
        // This is a transform of the actual captured material, not another rail.
        // The pivot is the rail center expressed in the inverse-transformed
        // lens coordinates; it works at either end and throughout a drag.
        val sampleRail: DrawScope.(DrawScope.() -> Unit) -> Unit =
            remember(widthPx, railHeightPx, slotWidthPx, growth, press, lensOffset, lensScale, rtl) { { drawSource ->
                val physicalLeft = if (rtl) widthPx - lensOffset.value - size.width else lensOffset.value
                val pivot = Offset(center.x + (widthPx / 2f - physicalLeft - center.x) / lensScale.value.x,
                    center.y)
                val undoPickup = 1f / (1f + growth / widthPx * press.value)
                // Preserve the full pill's proportions. Anchor its projection
                // at the corresponding rail position, including either cap;
                // shrinking around the lens center pushes end caps too far in.
                val fraction = ((lensOffset.value - HomeDesignTokens.DockContentPadding.toPx()) /
                    (HubDestination.entries.lastIndex * slotWidthPx)).coerceIn(0f, 1f)
                val anchorX = widthPx * if (rtl) 1f - fraction else fraction
                val projectionPivot = Offset(center.x +
                    (anchorX - physicalLeft - center.x) / lensScale.value.x, center.y)
                // Scale the capture uniformly and leave room for the lens
                // to sample beyond the cap before reaching its outer rim.
                val opticalFit = 1f + (size.height / railHeightPx - 1f) * press.value
                val inward = if (rtl) 2f * fraction - 1f else 1f - 2f * fraction
                val capInset = 3.dp.toPx() * press.value * inward / lensScale.value.x
                withTransform({
                    translate(left = capInset)
                    scale(undoPickup, undoPickup, pivot)
                    scale(opticalFit, opticalFit, projectionPivot)
                }) { drawSource() }
            } }
        val sampledRail = rememberBackdrop(dockBackdrop, sampleRail)
        val tintedTabs = tabBackdrops.map { source ->
            val tintPixels: DrawScope.(DrawScope.() -> Unit) -> Unit =
                remember(tintPaint) { { drawSource ->
                    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), tintPaint)
                    try {
                        drawSource()
                    } finally { drawContext.canvas.restore() }
                } }
            rememberBackdrop(source, tintPixels)
        }
        val foregroundSource = rememberCombinedBackdrop(*tintedTabs.toTypedArray())
        Box(lensBounds) {
            Box(Modifier.matchParentSize().glassMaterial(GlassMaterialRole.DockLens, capsule,
                pressed = held, sourceBackdrop = root, interactionProgress = press,
                layerBlock = lensTransform, dockLensLayer = DockLensLayer.Page,
            ))
            Box(Modifier.matchParentSize()
                .glassMaterial(GlassMaterialRole.DockLens, capsule,
                    pressed = held, sourceBackdrop = sampledRail, interactionProgress = press,
                    layerBlock = lensTransform, dockLensLayer = DockLensLayer.Rail,
                    foregroundBackdrop = foregroundSource,
                )
                .testTag("dock-selection").clearAndSetSemantics {})
        }
        }
    }
}


