package com.m1racle.reader.pdf

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.StringWriter
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class PdfSearchHit(
    val pageIndex: Int,
    val excerpt: String,
    val matchStart: Int,
    val matchEnd: Int,
)

sealed interface PdfSearchResult {
    data class Matches(val pages: List<PdfSearchHit>) : PdfSearchResult
    data object NoText : PdfSearchResult
    data object ExtractionDenied : PdfSearchResult
}

object PdfDocumentSearch {
    suspend fun find(context: Context, uri: String, query: String): PdfSearchResult =
        withContext(Dispatchers.IO) {
            PdfBoxRuntime.open(context, Uri.parse(uri)).use { document ->
                find(document, query) { coroutineContext.ensureActive() }
            }
        }

    internal fun find(
        document: PDDocument,
        query: String,
        checkActive: () -> Unit = {},
    ): PdfSearchResult {
        checkActive()
        val needle = searchable(query)
        if (needle.isEmpty()) return PdfSearchResult.Matches(emptyList())
        if (!document.currentAccessPermission.canExtractContent()) return PdfSearchResult.ExtractionDenied

        val pageText = StringWriter()
        var hasText = false
        val hits = mutableListOf<PdfSearchHit>()
        val stripper = object : PDFTextStripper() {
            override fun processPage(page: PDPage) {
                checkActive()
                super.processPage(page)
            }

            override fun processTextPosition(text: TextPosition) {
                checkActive()
                super.processTextPosition(text)
            }

            override fun endPage(page: PDPage) {
                checkActive()
                val text = searchable(pageText.toString())
                pageText.buffer.setLength(0)
                if (text.isEmpty()) return
                hasText = true
                firstHit(currentPageNo - 1, text, needle)?.let(hits::add)
            }
        }
        stripper.sortByPosition = true
        stripper.writeText(document, pageText)
        checkActive()
        return if (hasText) PdfSearchResult.Matches(hits) else PdfSearchResult.NoText
    }

    internal fun firstHit(pageIndex: Int, text: String, needle: String): PdfSearchHit? {
        val match = text.indexOf(needle, ignoreCase = true)
        if (match < 0) return null
        val start = (match - 28).coerceAtLeast(0)
        val matchEnd = match + needle.length
        val end = (matchEnd + 48).coerceAtMost(text.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        return PdfSearchHit(
            pageIndex = pageIndex,
            excerpt = prefix + text.substring(start, end) + suffix,
            matchStart = prefix.length + match - start,
            matchEnd = prefix.length + matchEnd - start,
        )
    }

    private val whitespace = Regex("""[\s\p{Z}]+""")
    private val hanSeparator = Regex("""(?<=\p{IsHan}) (?=\p{IsHan})""")

    internal fun searchable(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFKC)
            .replace(whitespace, " ")
            .replace(hanSeparator, "")
            .trim()
}
