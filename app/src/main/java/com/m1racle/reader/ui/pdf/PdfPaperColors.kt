package com.m1racle.reader.ui.pdf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.m1racle.reader.ui.material.QaGlass
import com.m1racle.reader.ui.material.qaPdfInvertPages
import com.m1racle.reader.ui.theme.LocalReaderDarkTheme

/** Same transform for the preview and every high-resolution tile; annotations stay above it. */
internal val PdfInversionFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    -1f, 0f, 0f, 0f, 255f,
    0f, -1f, 0f, 0f, 255f,
    0f, 0f, -1f, 0f, 255f,
    0f, 0f, 0f, 1f, 0f,
)))

/**
 * In-memory mirror of the persisted page-inversion preference.
 *
 * It is observable so every surface that reads [pdfPaperFilter] recomposes when the
 * menu toggles it; PdfReadingPrefs stays the persistence layer, this is the single
 * read point for the render path.
 */
internal object PdfPageInversion {
    var enabled by mutableStateOf(true)
}

@Composable
internal fun pdfPaperFilter(): ColorFilter? =
    if (PdfPageInversion.enabled &&
        qaPdfInvertPages(LocalReaderDarkTheme.current, QaGlass.selection)
    ) PdfInversionFilter else null
