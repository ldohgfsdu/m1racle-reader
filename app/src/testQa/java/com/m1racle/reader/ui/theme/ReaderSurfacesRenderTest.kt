package com.m1racle.reader.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import com.m1racle.reader.ui.material.GlassMaterialRole
import com.m1racle.reader.ui.material.glassMaterial
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.m1racle.reader.ui.epub.EpubReaderMenu
import com.m1racle.reader.ui.epub.EpubReaderTopBar
import com.m1racle.reader.ui.hub.GlassDock
import com.m1racle.reader.ui.hub.HubDestination
import com.m1racle.reader.ui.hub.HubDockMotionProvider
import com.m1racle.reader.ui.material.GlassCapability
import com.m1racle.reader.ui.material.LocalGlassCapability
import com.m1racle.reader.ui.pdf.PdfCapsuleData
import com.m1racle.reader.ui.pdf.PdfChrome
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
class ReaderSurfacesRenderTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pdfChromeHasSymmetricIndependentButtonsAndCollapsedTextMenuHasNoInnerPlate() {
        val dark = mutableStateOf(false)
        val page = mutableStateOf("pdf")
        val open = mutableStateOf(false)
        lateinit var view: View
        rule.setContent {
            M1racleReaderTheme(darkTheme = dark.value) {
                CompositionLocalProvider(LocalGlassCapability provides GlassCapability.SOLID_FALLBACK) {
                    view = LocalView.current
                    Box(Modifier.size(320.dp, 480.dp).background(MaterialTheme.colorScheme.background).testTag("screen")) {
                        when (page.value) {
                            "pdf" -> PdfChrome(PdfCapsuleData("PDF", "3 / 120", 2), {}, {}) {}
                            "text" -> {
                                // Matching empty glass provides the expected pixels including its soft shadow.
                                Box(Modifier.align(Alignment.Center).size(96.dp, 48.dp)
                                    .glassMaterial(GlassMaterialRole.Control, RoundedCornerShape(24.dp))
                                    .testTag("reference-glass"))
                                EpubReaderTopBar({})
                                EpubReaderMenu(open.value, false, { open.value = false }, {},
                                    { open.value = true }, {}, {})
                            }
                            else -> HubDockMotionProvider(HubDestination.HOME) { GlassDock({}, {}) }
                        }
                    }
                }
            }
        }
        val directory = File(System.getenv("READER_UI_EVIDENCE") ?: "build/reports/ui-radix").apply { mkdirs() }
        for (night in listOf(false, true)) {
            for (screen in listOf("pdf", "text", "dock")) {
                rule.runOnIdle { dark.value = night; page.value = screen }
                rule.waitForIdle()
                val bounds = rule.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
                if (screen == "pdf") {
                    val pill = rule.onNodeWithTag("pdf-location-capsule").fetchSemanticsNode().boundsInRoot
                    val more = rule.onNodeWithTag("pdf-more-button").fetchSemanticsNode().boundsInRoot
                    val back = rule.onNodeWithContentDescription("返回").fetchSemanticsNode().boundsInRoot
                    assertEquals(bounds.center.x, pill.center.x, .5f)
                    assertEquals(pill.center.y, more.center.y, .5f)
                    assertEquals(more.center.y, back.center.y, .5f)
                    assertEquals(bounds.center.x, (more.center.x + back.center.x) / 2f, .5f)
                    assertTrue(back.right + 8 <= pill.left && pill.right + 8 <= more.left)
                    rule.onNodeWithTag("epub-menu-tab-settings").assertDoesNotExist()
                }
                val capsule = if (screen == "text") {
                    rule.onNodeWithTag("epub-menu-tab-settings").performClick()
                    rule.onNodeWithTag("epub-segment-selection").assertIsDisplayed()
                    rule.onNodeWithTag("epub-menu-dismiss-area").performTouchInput { click(percentOffset(.02f, .9f)) }
                    rule.waitForIdle()
                    rule.onNodeWithTag("epub-segment-selection").assertDoesNotExist()
                    rule.onNodeWithTag("epub-menu-capsule").fetchSemanticsNode().boundsInRoot
                } else null
                val reference = if (screen == "text")
                    rule.onNodeWithTag("reference-glass").fetchSemanticsNode().boundsInRoot else null
                rule.runOnIdle {
                    val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    view.draw(Canvas(image))
                    val file = File(directory, "chrome-$screen-${if (night) "dark" else "light"}.png")
                    file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    if (capsule != null && reference != null) {
                        // Compare the whole strip between the icons to the same unlined glass.
                        // An inset fill, including one left by a dismissed menu, changes these pixels.
                        for (dy in 2..45) for (dx in -3..3) {
                            val expected = image.getPixel(reference.center.x.toInt() + dx, reference.top.toInt() + dy)
                            val actual = image.getPixel(capsule.center.x.toInt() + dx, capsule.top.toInt() + dy)
                            assertEquals("glass night=$night at ($dx,$dy)", expected, actual)
                        }
                    }
                    image.recycle()
                }
            }
        }
    }
}
