package com.m1racle.reader.pdf

import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfDocumentSearchTest {
    @Before
    fun initialize() {
        PdfBoxRuntime.ensureInit(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun findsAPhraseAcrossWrappedLinesOnItsActualPage() {
        PDDocument().use { document ->
            document.addPage(PDPage())
            addTextPage(document, "Review the Cardiac", "cycle in this chapter.")
            addTextPage(document, "Another cardiac cycle example.")

            val hits = (PdfDocumentSearch.find(document, "cardiac cycle") as PdfSearchResult.Matches).pages

            assertEquals(listOf(1, 2), hits.map { it.pageIndex })
            assertEquals("Cardiac cycle", hits.first().let { it.excerpt.substring(it.matchStart, it.matchEnd) })
            assertEquals(PdfSearchResult.Matches(emptyList()), PdfDocumentSearch.find(document, "missing"))
        }
    }

    @Test
    fun matchesChineseWordsAcrossLayoutSpacesAndNormalizesFullwidthText() {
        val text = PdfDocumentSearch.searchable("心　力\n衰 竭  ｔｅｓｔ")
        val term = PdfDocumentSearch.searchable("心力衰竭")

        assertEquals("心力衰竭 test", text)
        val hit = requireNotNull(PdfDocumentSearch.firstHit(0, text, term))
        assertEquals("心力衰竭", hit.excerpt.substring(hit.matchStart, hit.matchEnd))
    }

    @Test
    fun distinguishesPagesWithoutTextFromAMissingMatch() {
        PDDocument().use { document ->
            document.addPage(PDPage())
            assertSame(PdfSearchResult.NoText, PdfDocumentSearch.find(document, "text"))
        }
    }

    @Test
    fun honorsADocumentThatDisablesContentExtraction() {
        val bytes = ByteArrayOutputStream()
        PDDocument().use { document ->
            addTextPage(document, "Restricted text")
            val permission = AccessPermission().apply { setCanExtractContent(false) }
            document.protect(StandardProtectionPolicy("owner password", "", permission))
            document.save(bytes)
        }
        PDDocument.load(bytes.toByteArray()).use { document ->
            assertSame(PdfSearchResult.ExtractionDenied, PdfDocumentSearch.find(document, "Restricted"))
        }
    }

    @Test
    fun propagatesCancellationWhileExtractingAPage() {
        PDDocument().use { document ->
            addTextPage(document, "A searchable line with many characters")
            var checks = 0
            assertThrows(CancellationException::class.java) {
                PdfDocumentSearch.find(document, "line") {
                    if (++checks == 7) throw CancellationException()
                }
            }
        }
    }

    private fun addTextPage(document: PDDocument, vararg lines: String) {
        val page = PDPage()
        document.addPage(page)
        PDPageContentStream(document, page).use { stream ->
            stream.beginText()
            stream.setFont(PDType1Font.HELVETICA, 14f)
            stream.newLineAtOffset(40f, 700f)
            for (line in lines) {
                stream.showText(line)
                stream.newLineAtOffset(0f, -20f)
            }
            stream.endText()
        }
    }
}
