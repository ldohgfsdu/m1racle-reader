package com.m1racle.reader.ui.pdf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.m1racle.reader.pdf.PdfSearchHit
import com.m1racle.reader.pdf.PdfSearchResult
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34])
class PdfFindTextDialogTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun presentsTheMatchingExcerptAndNavigatesToItsPage() {
        var selectedPage: Int? = null
        rule.setContent {
            M1racleReaderTheme {
                PdfFindTextDialog(
                    find = { query ->
                        assertEquals("test", query)
                        PdfSearchResult.Matches(listOf(PdfSearchHit(6, "A test result", 2, 6)))
                    },
                    onPageSelected = { selectedPage = it },
                    onDismiss = {},
                )
            }
        }

        rule.onNode(hasSetTextAction()).performTextInput("test")
        rule.mainClock.advanceTimeBy(350)
        rule.onNodeWithText("A test result").assertIsDisplayed()
        rule.onNodeWithText("第 7 页").assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(6, selectedPage) }
    }
}
