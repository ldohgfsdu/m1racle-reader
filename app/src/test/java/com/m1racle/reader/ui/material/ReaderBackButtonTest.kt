package com.m1racle.reader.ui.material

import com.m1racle.reader.testing.ProductionSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderBackButtonTest {
    @Test
    fun `reader back button presses the whole control without a separate ripple`() {
        val pdf = source("ui/pdf/PdfViewerScreen.kt")
        val button = pdf.substring(
            pdf.indexOf("internal fun FloatingChromeButton("),
            pdf.indexOf("private fun Modifier.capsuleLocalPressHighlight("),
        )
        assertTrue(button.contains("pressed = pressed"))
        assertTrue(button.contains("indication = null"))
        assertFalse(button.contains("ripple"))
        assertTrue(button.indexOf("glassMaterial(") < button.indexOf("Icon("))
        val icon = button.substring(button.indexOf("Icon("))
        assertFalse(icon.contains("scaleX"))
        assertFalse(icon.contains("graphicsLayer"))
    }

    private fun source(relative: String): String =
        ProductionSource.text("com/m1racle/reader/$relative")
}
