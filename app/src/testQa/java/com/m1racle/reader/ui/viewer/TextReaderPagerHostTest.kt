package com.m1racle.reader.ui.viewer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.m1racle.reader.data.settings.ReaderSettings
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class TextReaderPagerHostTest {
    @get:Rule val rule = createComposeRule()
    private val list = LazyListState()
    private var turns = 0
    private var centers = 0
    private val enabled = mutableStateOf(true)

    private fun open() {
        rule.setContent {
            M1racleReaderTheme {
                Box(Modifier.size(360.dp, 540.dp)) {
                    TextReaderPager(list, ReaderSettings.Default, "Reader", 0, true, enabled.value,
                        onTurn = { turns++ }, onCenter = { centers++ }) {
                        items(40) { Text("Block $it", Modifier.fillMaxWidth().height(80.dp)) }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test fun edgeTapAndSwipeCommitOnlyAfterSettlingAndBackReturnsToSameAnchor() {
        open()
        val pager = rule.onNodeWithTag("text-pager")
        pager.performTouchInput { click(center) }
        rule.runOnIdle { assertEquals(1, centers); assertEquals(0, turns) }
        pager.performTouchInput { click(Offset(width * .85f, centerY)) }
        rule.waitForIdle()
        val first = rule.runOnIdle {
            assertEquals(1, turns)
            assertTrue(list.firstVisibleItemIndex in 1..5)
            list.firstVisibleItemIndex
        }
        pager.performTouchInput { swipeLeft() }
        rule.runOnIdle { assertEquals(2, turns); assertEquals(first * 2, list.firstVisibleItemIndex) }
        pager.performTouchInput { swipeRight() }
        rule.runOnIdle { assertEquals(first, list.firstVisibleItemIndex); assertEquals(3, turns) }
        pager.performTouchInput { click(Offset(width * .15f, centerY)) }
        rule.runOnIdle { assertEquals(0, list.firstVisibleItemIndex); assertEquals(4, turns) }
    }

    @Test fun paragraphSpanningSeveralPagesCanReachTheEndAndReturnLineForLine() {
        val paragraph = (1..72).joinToString("\n") { "Line $it" }
        rule.setContent {
            M1racleReaderTheme {
                Box(Modifier.size(360.dp, 540.dp)) {
                    TextReaderPager(list, ReaderSettings.Default, "Reader", 0, true, true,
                        onTurn = { turns++ }, onCenter = { centers++ }) {
                        item {
                            val measured = LocalParagraphLayout.current
                            Text(paragraph, Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 14.dp),
                                onTextLayout = { result -> measured?.invoke(0, result) })
                        }
                    }
                }
            }
        }
        val pager = rule.onNodeWithTag("text-pager")
        val history = mutableListOf(0)
        while (rule.runOnIdle { readingProgressOf(list) < 1f }) {
            pager.performTouchInput { click(Offset(width * .85f, centerY)) }
            rule.runOnIdle {
                assertEquals(0, list.firstVisibleItemIndex)
                assertTrue(list.firstVisibleItemScrollOffset > history.last())
                history.add(list.firstVisibleItemScrollOffset)
                assertTrue(history.size <= 12)
            }
        }
        assertTrue(history.size >= 3)
        pager.performTouchInput { click(Offset(width * .85f, centerY)) }
        rule.runOnIdle { assertEquals(history.size - 1, turns) }
        for (anchor in history.dropLast(1).asReversed()) {
            pager.performTouchInput { click(Offset(width * .15f, centerY)) }
            rule.runOnIdle { assertEquals(anchor, list.firstVisibleItemScrollOffset) }
        }
    }

    @Test fun lockedSelectionAndCancelledTurnsDoNotAdvance() {
        open()
        val pager = rule.onNodeWithTag("text-pager")
        pager.performTouchInput { down(center); moveBy(Offset(-width * .1f, 0f), 500); cancel() }
        rule.runOnIdle { assertEquals(0, turns); enabled.value = false }
        pager.performTouchInput { swipeLeft() }
        rule.runOnIdle { assertEquals(0, turns); assertEquals(0, list.firstVisibleItemIndex) }
    }
}
