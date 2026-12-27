package com.m1racle.reader.ui.reader

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.m1racle.reader.core.model.ReaderPagePolicy
import com.m1racle.reader.design.RadixColors
import com.m1racle.reader.ui.epub.EpubDeviceCorners
import com.m1racle.reader.ui.epub.EpubPageTurnLayer
import com.m1racle.reader.ui.epub.epubPageTurnLayer
import com.m1racle.reader.ui.epub.epubPaperEdge

internal val ReaderPageTurnSpec = spring<Float>(
    dampingRatio = 1f, stiffness = 400f, visibilityThreshold = 0.5f,
)

@Composable
internal fun ReaderSlidePager(
    state: PagerState,
    modifier: Modifier,
    enabled: Boolean = true,
    page: @Composable (Int) -> Unit,
) {
    HorizontalPager(
        state = state, beyondViewportPageCount = 1,
        userScrollEnabled = enabled,
        flingBehavior = PagerDefaults.flingBehavior(
            state = state, pagerSnapDistance = PagerSnapDistance.atMost(1),
            snapAnimationSpec = ReaderPageTurnSpec, snapPositionalThreshold = ReaderPagePolicy.SnapFraction,
        ),
        modifier = modifier,
    ) { page(it) }
}

/** Draw the entire sheet in screen space. The content's own zoom and input stay in local coordinates. */
internal fun Modifier.readerPaper(
    index: Int,
    corners: EpubDeviceCorners,
    dark: Boolean,
    background: Color,
    turn: (Float) -> EpubPageTurnLayer,
): Modifier {
    val lifted = if (dark) RadixColors.GrayDark3 else RadixColors.Gray2
    return zIndex(-index.toFloat())
        .graphicsLayer { translationX = turn(size.width).translationX }
        .graphicsLayer {
            shadowElevation = 12.dp.toPx() * turn(size.width).edgeShadow
            shape = corners.shape()
            clip = true
        }
        .drawBehind { drawRect(lerp(background, lifted, turn(size.width).paperLift)) }
        .epubPaperEdge(corners, dark) { turn(0f).edgeShadow }
}

internal fun PagerState.paperTurn(index: Int, reading: Int, width: Float) = epubPageTurnLayer(
    index - currentPage - currentPageOffsetFraction, currentPageOffsetFraction, currentPage, reading, width,
)

@Composable
internal fun ReaderPaperTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier = modifier, style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun ReaderPaperProgress(caption: String, modifier: Modifier = Modifier, visibility: Float = 0f) {
    Text(caption, modifier = modifier, style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .72f + .28f * visibility),
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}
