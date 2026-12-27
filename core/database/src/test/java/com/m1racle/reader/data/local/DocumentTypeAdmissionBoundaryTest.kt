package com.m1racle.reader.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Boundary cases beyond the shared name/MIME grid. */
class DocumentTypeAdmissionBoundaryTest {

    private fun admitted(mime: String?, name: String): Boolean =
        DocumentType.isAllowedImport(mime, name, name)

    @Test
    fun trailingDotNameHasNoExtensionSoTheMimeDecides() {
        assertTrue(admitted("application/pdf", "book."))
        assertTrue(admitted("application/x-pdf", "book."))
        assertTrue(admitted("text/plain", "book."))
        assertTrue(admitted("application/epub+zip", "book."))
        assertFalse(admitted(null, "book."))
    }

    @Test
    fun pdfNameWithEpubMimeIsRefusedBecauseBothSidesAreExplicit() {
        assertFalse(admitted("application/epub+zip", "book.pdf"))
    }

    @Test
    fun pdfNameWithGenericContainerMimeStaysAdmitted() {
        assertTrue(admitted("application/zip", "book.pdf"))
        assertTrue(admitted("application/x-zip-compressed", "book.pdf"))
        assertTrue(admitted("application/octet-stream", "book.pdf"))
        assertTrue(admitted("text/plain", "book.pdf"))
        assertTrue(admitted(null, "book.pdf"))
    }

    @Test
    fun pdfNameIsAdmittedUnderEveryNonEpubMime() {
        val mimes = listOf(
            "application/pdf",
            "application/x-pdf",
            "application/zip",
            "application/x-zip-compressed",
            "application/x-zip",
            "text/markdown",
            "text/plain",
            "application/octet-stream",
            "image/jpeg",
            "text/html",
            "application/msword",
            null,
        )
        for (mime in mimes) {
            assertTrue("$mime + book.pdf must be admitted", admitted(mime, "book.pdf"))
        }
    }

    @Test
    fun compoundAndBareDotPdfNamesAreAdmitted() {
        assertTrue(admitted("application/pdf", "a.tar.pdf"))
        assertTrue(admitted("application/pdf", ".pdf"))
        assertTrue(admitted("text/plain", ".pdf"))
    }

    @Test
    fun doubleTrailingDotDropsThePdfIdentity() {
        assertTrue(admitted("application/pdf", "book.pdf."))
        assertTrue(admitted("text/plain", "book.pdf."))
        assertFalse(admitted(null, "book.pdf."))
    }

    @Test
    fun nonPdfNamesAreRefusedEvenWhenTheMimeSaysPdf() {
        for (name in listOf("book.epub", "notes.md", "notes.markdown", "notes.txt", "pack.zip")) {
            assertFalse("$name under application/pdf must be refused", admitted("application/pdf", name))
        }
    }

    @Test
    fun extensionlessNameNeedsSupportedMime() {
        assertTrue(admitted("application/pdf", "README"))
        assertTrue(admitted("text/plain", "README"))
        assertFalse(admitted("application/octet-stream", "README"))
        assertFalse(admitted(null, "README"))
    }

    @Test
    fun concreteFileNamesDetermineTheStoredTypeEvenWithGenericContainerMime() {
        for ((name, type) in mapOf(
            "book.PDF" to DocumentType.PDF, "book.EpUb" to DocumentType.EPUB,
            "notes.md" to DocumentType.MARKDOWN, "notes.markdown" to DocumentType.MARKDOWN,
            "notes.TXT" to DocumentType.MARKDOWN, "教材.zip" to DocumentType.MARKDOWN_PACKAGE,
        )) {
            for (mime in listOf(null, "application/x-zip", "application/zip", "application/octet-stream")) {
                org.junit.Assert.assertEquals(type, DocumentType.importType(mime, name, "1234"))
                org.junit.Assert.assertEquals(type, DocumentType.importType(mime, null, name))
            }
        }
    }
}
