package com.m1racle.reader.ui.viewer

import com.m1racle.reader.core.model.ReaderPagePolicy
import com.m1racle.reader.pdf.PageTap
import com.m1racle.reader.pdf.ZoomPageOverlayMath
import com.m1racle.reader.ui.epub.EpubPageTap
import com.m1racle.reader.ui.epub.epubPageTap
import org.junit.Assert.*
import org.junit.Test

class ReaderPagingPolicyTest {
    @Test fun paperEdgesHaveOneMeaningUnlessZoomOrMovementOwnsTheGesture() {
        val widths = listOf(320f, 411f, 840f)
        for (width in widths) for (percent in listOf(0, 15, 27, 30, 50, 70, 73, 84, 100)) {
            val x = width * percent / 100f
            val direction = if (percent < 28) -1 else if (percent > 72) 1 else 0
            assertEquals(direction, ReaderPagePolicy.direction(x, width))
            assertEquals(listOf(EpubPageTap.Previous, EpubPageTap.ToggleChrome, EpubPageTap.Next)[direction + 1],
                epubPageTap(x, width))
            assertEquals(listOf(PageTap.PREVIOUS, PageTap.NONE, PageTap.NEXT)[direction + 1],
                ZoomPageOverlayMath.pageTap(x, width, false, 1f))
            assertEquals(PageTap.NONE, ZoomPageOverlayMath.pageTap(x, width, true, 1f))
            assertEquals(PageTap.NONE, ZoomPageOverlayMath.pageTap(x, width, false, 2f))
        }
        assertEquals(0, ReaderPagePolicy.direction(10f, 0f))
    }

    @Test fun partialBlockMovesIntactAndExactBoundaryDoesNotDuplicateIt() {
        assertEquals(TextPageBreak(TextPageAnchor(8, 0), 460), textPageBreak(500, 20, 8, 460, 100, 25))
        assertEquals(TextPageBreak(TextPageAnchor(9, 0), 500), textPageBreak(500, 20, 8, 400, 100, 25))
        assertNull(textPageBreak(500, 9, 8, 400, 100, 25).next)
    }

    @Test fun paragraphBreakUsesRealLineAndKeepsTheSameBlockForEditing() {
        val first = textPageBreak(500, 2, 1, 80, 1080, 24, 412)
        assertEquals(TextPageBreak(TextPageAnchor(1, 412), 492), first)
        val second = textPageBreak(500, 2, 1, -412, 1080, 24, 892)
        assertEquals(TextPageBreak(TextPageAnchor(1, 892), 480), second)
        assertNull(textPageBreak(500, 2, 1, -892, 1080, 24).next)
    }

    @Test fun oversizeTablesAlwaysAdvanceAndOverlapByOneLine() {
        var offset = 0
        repeat(9) {
            val result = textPageBreak(420, 1, 0, -offset, 3500, 24)
            if (it == 8) assertNull(result.next) else {
                assertEquals(offset + 396, result.next!!.offset)
                offset = result.next.offset
            }
        }
    }
}
