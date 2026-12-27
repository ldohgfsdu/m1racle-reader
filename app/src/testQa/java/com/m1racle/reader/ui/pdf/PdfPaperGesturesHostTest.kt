package com.m1racle.reader.ui.pdf

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.m1racle.reader.data.local.DocumentEntity
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class PdfPaperGesturesHostTest {
    @get:Rule val rule = createComposeRule()

    @Test fun edgeTapTurnsOneLoadedSheetWhileDoubleTapZoomKeepsThePage() {
        val doc = DocumentEntity("pdf", "paper.pdf", "file:///paper.pdf", "application/pdf",
            1, 1, 1, 0, 0, 0f, null, 0, "PDF")
        val pages = (0..2).associateWith { ImageBitmap(320, 460) }
        val index = mutableIntStateOf(0)
        val commits = mutableListOf<Int>()
        var calls = 0
        var scale = 1f
        rule.setContent {
            M1racleReaderTheme {
                PdfHorizontalPagedArea(
                    state = PdfViewerUiState.Ready(doc, index.intValue, 3, pages[index.intValue], false,
                        pageBitmaps = pages),
                    pageJump = null, onToggleChrome = { calls++ },
                    onPrevious = { fail("previous page was already loaded") },
                    onNext = { fail("next page was already loaded") },
                    onPageLabelClick = {}, onViewportWidthPx = {},
                    onPageChanged = { commits.add(it); index.intValue = it },
                    onZoomScaleSettled = { scale = it },
                )
            }
        }
        val surface = rule.onNodeWithTag("h1-horizontal-viewport")
        surface.performTouchInput { click(center) }
        rule.mainClock.advanceTimeBy(700)
        rule.runOnIdle { assertEquals(1, calls); assertTrue(commits.isEmpty()) }
        surface.performTouchInput { advanceEventTime(800); click(Offset(width * .8f, centerY)) }
        rule.mainClock.advanceTimeBy(1500)
        rule.runOnIdle { assertEquals(listOf(1), commits) }
        surface.performTouchInput { advanceEventTime(1800); doubleClick(Offset(width * .8f, centerY)) }
        rule.mainClock.advanceTimeBy(1000)
        rule.runOnIdle {
            assertTrue("double tap zoom must win", scale > 1f)
            assertEquals(listOf(1), commits)
            assertEquals(1, calls)
        }
    }
}
