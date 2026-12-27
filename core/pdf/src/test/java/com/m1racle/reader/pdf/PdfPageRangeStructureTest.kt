package com.m1racle.reader.pdf

import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDPageLabelRange
import com.tom_roush.pdfbox.pdmodel.common.PDPageLabels
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPopup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfPageRangeStructureTest {
    @Before
    fun initialize() {
        PdfBoxRuntime.ensureInit(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun reopenedPartRetainsNumberingAndOnlyTheRelevantOutlineBranch() {
        val bytes = PDDocument().use { source ->
            repeat(4) { source.addPage(PDPage()) }
            source.documentCatalog.pageLabels = PDPageLabels(source).apply {
                setLabelItem(0, label("r", "Intro-", 4))
                setLabelItem(2, label("D", "A-", 11))
            }
            val outline = PDDocumentOutline()
            val chapter = PDOutlineItem().apply {
                title = "Chapter"
                setDestination(source.getPage(0))
            }
            val subsection = PDOutlineItem().apply {
                title = "Section"
                isBold = true
                setDestination(PDPageXYZDestination().apply {
                    page = source.getPage(2)
                    top = 321
                    zoom = 1.5f
                })
            }
            outline.addLast(chapter)
            chapter.addLast(subsection)
            outline.addLast(PDOutlineItem().apply {
                title = "Outside"
                setDestination(source.getPage(3))
            })
            source.documentCatalog.documentOutline = outline

            PDDocument().use { destination ->
                destination.addPage(PDPage())
                destination.importPage(source.getPage(1))
                destination.importPage(source.getPage(2))
                PdfPageRangeStructure.preserve(source, destination, sourceStart0 = 1, destinationStart0 = 1)
                assertArrayEquals(
                    arrayOf("Intro-iv", "Intro-v", "A-11", "A-12"),
                    source.documentCatalog.pageLabels.labelsByPageIndices,
                )
                assertSame(source.getPage(0).cosObject, chapter.findDestinationPage(source).cosObject)
                ByteArrayOutputStream().also { destination.save(it) }.toByteArray()
            }
        }

        PDDocument.load(bytes).use { reopened ->
            assertArrayEquals(arrayOf("1", "Intro-v", "A-11"), reopened.documentCatalog.pageLabels.labelsByPageIndices)
            val chapter = reopened.documentCatalog.documentOutline.firstChild
            assertEquals("Chapter", chapter.title)
            assertNull(chapter.destination)
            assertNull(chapter.nextSibling)
            val subsection = chapter.firstChild
            val target = subsection.destination as PDPageXYZDestination
            assertEquals("Section", subsection.title)
            assertTrue(subsection.isBold)
            assertSame(reopened.getPage(2).cosObject, target.page.cosObject)
            assertEquals(321, target.top)
            assertEquals(1.5f, target.zoom, 0.01f)
        }
    }

    @Test
    fun reopenedPartReconnectsHiddenPopupsAndRepliesToTheCopiedAnnotation() {
        val bytes = PDDocument().use { source ->
            repeat(3) { source.addPage(PDPage()) }
            val first = source.getPage(0)
            val second = source.getPage(1)
            val last = source.getPage(2)
            val note = PDAnnotationText().apply { page = first }
            note.popup = PDAnnotationPopup().apply {
                page = first
                parent = note
            }
            first.annotations = listOf(note)

            val outside = PDAnnotationText().apply { page = last }
            last.annotations = listOf(outside)
            val reply = PDAnnotationText().apply {
                page = second
                inReplyTo = note
            }
            val detachedReply = PDAnnotationText().apply {
                page = second
                inReplyTo = outside
            }
            second.annotations = listOf(reply, detachedReply)

            PDDocument().use { destination ->
                destination.importPage(first)
                destination.importPage(second)
                PdfPageRangeStructure.preserve(source, destination, sourceStart0 = 0)
                assertSame(first.cosObject, note.popup.page.cosObject)
                assertSame(note.cosObject, reply.inReplyTo.cosObject)
                assertSame(outside.cosObject, detachedReply.inReplyTo.cosObject)
                ByteArrayOutputStream().also { destination.save(it) }.toByteArray()
            }
        }

        PDDocument.load(bytes).use { reopened ->
            val first = reopened.getPage(0)
            val note = first.annotations.single() as PDAnnotationText
            assertSame(note.cosObject, note.popup.parent.cosObject)
            assertSame(first.cosObject, note.popup.page.cosObject)
            val replies = reopened.getPage(1).annotations.map { it as PDAnnotationText }
            assertSame(note.cosObject, replies[0].inReplyTo.cosObject)
            assertNull(replies[1].inReplyTo)
        }
    }

    private fun label(style: String, prefix: String, start: Int) = PDPageLabelRange().apply {
        this.style = style
        this.prefix = prefix
        this.start = start
    }
}
