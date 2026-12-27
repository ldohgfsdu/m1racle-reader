@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.m1racle.reader.ui.viewer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.m1racle.reader.core.model.ReaderPagePolicy
import com.m1racle.reader.data.settings.ReaderSettings
import com.m1racle.reader.ui.epub.rememberEpubDeviceCorners
import com.m1racle.reader.ui.reader.*
import com.m1racle.reader.ui.theme.LocalReaderDarkTheme
import com.m1racle.reader.ui.viewer.components.ReaderTypography
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal data class TextPageAnchor(val index: Int, val offset: Int)
internal data class TextPageBreak(val next: TextPageAnchor?, val bottom: Int)

/** Prefer complete blocks. Long paragraphs break on a measured line. Oversized non-text
 * blocks retain one line of context so a table row or image spanning the cut stays readable. */
internal fun textPageBreak(
    height: Int, count: Int, index: Int, top: Int, size: Int, line: Int,
    paragraphCut: Int? = null,
): TextPageBreak {
    if (height <= 0 || index !in 0 until count) return TextPageBreak(null, 0)
    val end = top + size
    if (end <= height) return TextPageBreak(
        if (index + 1 < count) TextPageAnchor(index + 1, 0) else null, height,
    )
    if (top > 0 && (size <= height || height - top < 2 * line)) {
        return TextPageBreak(TextPageAnchor(index, 0), top)
    }
    if (paragraphCut != null && top + paragraphCut in 1..height) {
        return TextPageBreak(TextPageAnchor(index, paragraphCut), top + paragraphCut)
    }
    val overlap = line.coerceIn(0, height / 3)
    return TextPageBreak(TextPageAnchor(index, (height - top - overlap).coerceAtLeast(1)), height)
}

internal val LocalParagraphLayout = staticCompositionLocalOf<((Int, TextLayoutResult) -> Unit)?> { null }

private fun LazyListState.pageBreak(
    layouts: Map<Int, TextLayoutResult>, height: Int, line: Int, topPadding: Int,
): TextPageBreak {
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull { it.offset < height }
        ?: return TextPageBreak(null, height)
    val available = height - last.offset - topPadding
    val text = layouts[last.index]
    if (text != null && last.offset + last.size > height && available >= text.size.height &&
        last.size <= text.size.height + topPadding + line
    ) {
        // Only the inter-paragraph gap would spill onto the next page.
        return textPageBreak(height, info.totalItemsCount, last.index, last.offset,
            topPadding + text.size.height, line)
    }
    val cut = if (text != null && available in 1 until text.size.height) {
        val lineIndex = text.getLineForVerticalPosition(available.toFloat())
        topPadding + text.getLineTop(lineIndex).roundToInt()
    } else null
    return textPageBreak(height, info.totalItemsCount, last.index, last.offset, last.size, line, cut)
}

private fun LazyListState.anchor() = TextPageAnchor(firstVisibleItemIndex, firstVisibleItemScrollOffset)

/**
 * Only the committed list owns application anchors. The two neighbouring sheets measure
 * the same rich blocks in isolated lists, so cancelling a drag never changes a bookmark,
 * selection, editor line, or saved position. No whole-book bitmap or plain-text copy.
 */
@Composable
internal fun TextReaderPager(
    state: LazyListState,
    settings: ReaderSettings,
    title: String,
    headerCount: Int,
    chromeHidden: Boolean,
    allowTurn: Boolean,
    onTurn: () -> Unit,
    onCenter: (() -> Unit)?,
    blocks: LazyListScope.() -> Unit,
) {
    val density = LocalDensity.current
    val corners = rememberEpubDeviceCorners()
    val background = MaterialTheme.colorScheme.background
    val dark = LocalReaderDarkTheme.current
    val scope = rememberCoroutineScope()
    val insets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    val line = with(density) { ReaderTypography.bodyLineHeight(settings).roundToPx() }
    val gap = with(density) { 2.dp.roundToPx() }
    val footer = with(density) { MaterialTheme.typography.labelSmall.lineHeight.toDp() } + 24.dp
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(insets)) {
        val top = ReaderTypography.topBarHeight + ReaderTypography.contentTopGap
        val bodyHeight = (maxHeight - top - footer).coerceAtLeast(1.dp)
        val height = with(density) { bodyHeight.roundToPx() }
        val layouts = remember(state, constraints, settings, density) { mutableStateMapOf<Int, TextLayoutResult>() }
        val record = remember(layouts, headerCount) {
            { index: Int, result: TextLayoutResult -> layouts[index + headerCount] = result; Unit }
        }
        val pageEnd by remember(state, layouts, height, line, gap) {
            derivedStateOf { state.pageBreak(layouts, height, line, gap) }
        }
        val origin = state.anchor()
        val previous = remember(state, layouts) { LinkedHashMap<TextPageAnchor, TextPageAnchor>() }
        val prior = if (origin == TextPageAnchor(0, 0)) null else previous[origin]
            ?: TextPageAnchor(origin.index, origin.offset - (height - line).coerceAtLeast(1))
        val next = pageEnd.next
        val center = if (prior == null) 0 else 1
        val pages = listOfNotNull(prior, origin, next)
        // Pager indices are local to this viewport. They must not be restored across reflow.
        val pager = remember(pages, layouts) { PagerState(currentPage = center) { pages.size } }
        val currentOnTurn by rememberUpdatedState(onTurn)
        LaunchedEffect(pager) {
            snapshotFlow {
                if (!pager.isScrollInProgress && pager.currentPageOffsetFraction == 0f) pager.currentPage else null
            }.collect { settled ->
                if (settled == null || settled == center || state.anchor() != origin) return@collect
                val destination = pages.getOrNull(settled) ?: return@collect
                if (settled > center) {
                    previous[destination] = origin
                    if (previous.size > 256) previous.remove(previous.keys.first())
                }
                currentOnTurn()
                state.scrollToItem(destination.index, destination.offset)
            }
        }
        LaunchedEffect(origin, layouts) {
            layouts.keys.toList().filter { it < origin.index || it > origin.index + 128 }.forEach(layouts::remove)
        }
        val tap: ((Float, Float) -> Unit)? = if (onCenter == null) null else { x, width ->
            val direction = if (allowTurn) ReaderPagePolicy.direction(x, width) else 0
            val target = center + direction
            if (direction == 0) onCenter()
            else if (target in pages.indices && !pager.isScrollInProgress) {
                scope.launch { pager.animateScrollToPage(target, animationSpec = ReaderPageTurnSpec) }
            }
        }
        ReaderSlidePager(pager, Modifier.fillMaxSize().testTag("text-pager")
            .passiveReaderPageTap(tap), enabled = allowTurn) { index ->
            val anchor = pages.getOrNull(index) ?: return@ReaderSlidePager
            val active = index == center
            val list = if (active) state else remember(anchor) { LazyListState(anchor.index, anchor.offset) }
            Box(Modifier.fillMaxSize()
                .readerPaper(index, corners, dark, background) { pager.paperTurn(index, center, it) }
                .then(if (active) Modifier else Modifier.clearAndSetSemantics {})) {
                if (chromeHidden) ReaderPaperTitle(title, Modifier.align(Alignment.TopCenter)
                    .padding(top = 18.dp, start = 24.dp, end = 24.dp))
                CompositionLocalProvider(LocalParagraphLayout provides if (active) record else null) {
                    LazyColumn(
                        state = list,
                        userScrollEnabled = false,
                        modifier = Modifier.align(Alignment.TopCenter)
                            .widthIn(max = ReaderTypography.contentMaxWidthDp.dp).fillMaxWidth()
                            .padding(top = top).height(bodyHeight)
                            .padding(horizontal = settings.contentPaddingLevel.horizontalDp)
                            .drawWithContent {
                                val bottom = if (active) pageEnd.bottom.toFloat() else size.height
                                clipRect(bottom = bottom) { this@drawWithContent.drawContent() }
                            },
                        contentPadding = PaddingValues(bottom = (bodyHeight - 1.dp).coerceAtLeast(0.dp)),
                        content = blocks,
                    )
                }
                val progress by remember(list, active, next) {
                    derivedStateOf {
                        when {
                            list.layoutInfo.totalItemsCount == 0 -> null
                            active && next == null -> 1f
                            else -> readingProgressOf(list)
                        }
                    }
                }
                progress?.let { fraction ->
                    ReaderPaperProgress("${(fraction * 100).roundToInt()}%",
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
                }
            }
        }
    }
}
