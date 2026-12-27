package com.m1racle.reader.ui.home

import com.m1racle.reader.markdown.DocumentListTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Stored titles and file-name fallback for existing library entries. */
class DocumentListDisplayTitleTest {

    @Test
    fun storedTitle_stripsLeadingEmojiWithoutParsing() {
        assertEquals(
            "墨阅 M1racleReader｜PRD",
            DocumentListTitle.normalizeListDisplayTitle(
                "📄 墨阅 M1racleReader｜PRD",
                "prd.md",
            ),
        )
    }

    @Test
    fun nullTitle_fallsBackToFileStem() {
        assertEquals(
            "notes",
            DocumentListTitle.normalizeListDisplayTitle(null, "notes.markdown"),
        )
    }

    @Test
    fun blankTitle_neverReturnsEmpty() {
        assertEquals(
            "未命名文档",
            DocumentListTitle.normalizeListDisplayTitle(null, ""),
        )
        assertEquals(
            "未命名文档",
            DocumentListTitle.normalizeListDisplayTitle("   ", "   "),
        )
    }

    @Test
    fun pairedInlineMarkersAreUnwrapped() {
        assertEquals(
            "第一章 概述",
            DocumentListTitle.normalizeListDisplayTitle("**第一章 概述**", "a.md"),
        )
        assertEquals(
            "代码示例",
            DocumentListTitle.normalizeListDisplayTitle("`代码示例`", "a.md"),
        )
        assertEquals(
            "已废弃",
            DocumentListTitle.normalizeListDisplayTitle("~~已废弃~~", "a.md"),
        )
        assertEquals(
            "重点",
            DocumentListTitle.normalizeListDisplayTitle("*重点*", "a.md"),
        )
    }

    @Test
    fun underscoresAreLeftAlone() {
        // Underscores appear in real names; unwrapping them would corrupt text.
        assertEquals(
            "my_notes_v2",
            DocumentListTitle.normalizeListDisplayTitle("my_notes_v2", "a.md"),
        )
        assertEquals(
            "a__b",
            DocumentListTitle.normalizeListDisplayTitle("a__b", "a.md"),
        )
    }

    @Test
    fun unpairedMarkerIsLeftAlone() {
        assertEquals("~~未闭合", DocumentListTitle.normalizeListDisplayTitle("~~未闭合", "a.md"))
        assertEquals("新版 资料", DocumentListTitle.extractDocumentTitle("# 新版 ~~资料~~", "a.md"))
        assertEquals(
            "**未闭合",
            DocumentListTitle.normalizeListDisplayTitle("**未闭合", "a.md"),
        )
    }

    @Test
    fun hasUsableTitle_falseForEmojiOnly() {
        assertFalse(DocumentListTitle.hasUsableDocumentTitle("🚀", "a.md"))
        assertTrue(DocumentListTitle.hasUsableDocumentTitle("📄 Hello", "a.md"))
        assertFalse(DocumentListTitle.hasUsableDocumentTitle(null, "a.md"))
    }

    @Test
    fun fileStem_txtAndMarkdown() {
        assertEquals("readme", DocumentListTitle.fileNameStem("readme.TXT"))
        assertEquals("doc", DocumentListTitle.fileNameStem("doc.markdown"))
        assertEquals("book", DocumentListTitle.fileNameStem("book.md"))
    }

    @Test
    fun whitespaceIsCollapsed() {
        assertEquals("a b c", DocumentListTitle.normalizeWhitespace("  a \n b\t\tc  "))
    }
}
