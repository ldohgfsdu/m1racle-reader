package com.m1racle.reader.pdf

import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDPageLabelRange
import com.tom_roush.pdfbox.pdmodel.common.PDPageLabels
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionGoTo
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPopup
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDNamedDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode
import java.util.IdentityHashMap

/** Rebuild page-indexed structures after importing a contiguous range into a new PDF. */
object PdfPageRangeStructure {
    fun preserve(
        source: PDDocument,
        destination: PDDocument,
        sourceStart0: Int,
        destinationStart0: Int = 0,
        checkActive: () -> Unit = {},
    ) {
        require(destinationStart0 in 0..destination.numberOfPages)
        val count = destination.numberOfPages - destinationStart0
        require(sourceStart0 >= 0 && sourceStart0.toLong() + count <= source.numberOfPages)
        if (count == 0) return

        val pages = ArrayList<PDPage>(count)
        val pageMap = IdentityHashMap<COSDictionary, PDPage>()
        repeat(count) { offset ->
            checkActive()
            val imported = destination.getPage(destinationStart0 + offset)
            pages += imported
            pageMap[source.getPage(sourceStart0 + offset).cosObject] = imported
        }
        val remap = DestinationRemapper(source, sourceStart0, pages, pageMap)
        preserveAnnotations(pages, pageMap, remap, checkActive)
        preserveLabels(source, destination, sourceStart0, destinationStart0, count, checkActive)
        preserveOutline(source, destination, remap, checkActive)
    }

    private fun preserveAnnotations(
        pages: List<PDPage>,
        pageMap: Map<COSDictionary, PDPage>,
        remap: DestinationRemapper,
        checkActive: () -> Unit,
    ) {
        val copies = IdentityHashMap<COSDictionary, PDAnnotation>()
        for (page in pages) {
            checkActive()
            val annotations = page.annotations
            if (annotations.isEmpty()) continue
            val entries = COSArray()
            for (original in annotations) {
                checkActive()
                val copy = PDAnnotation.createAnnotation(COSDictionary(original.cosObject))
                copy.page = page
                copies[original.cosObject] = copy
                entries.add(copy.cosObject)
            }
            page.cosObject.setItem(COSName.ANNOTS, entries)
        }

        // Some PDFs keep a popup only in its parent's Popup entry, outside Annots.
        for (parent in copies.values.toList()) {
            checkActive()
            val popup = parent.cosObject.getDictionaryObject(popupKey) as? COSDictionary ?: continue
            if (popup in copies || popup.getNameAsString(COSName.SUBTYPE) != "Popup") continue
            val originalPage = popup.getDictionaryObject(COSName.P) as? COSDictionary
            if (originalPage != null && pageMap[originalPage]?.cosObject !== parent.page?.cosObject) continue
            val copy = PDAnnotationPopup(COSDictionary(popup))
            copy.page = parent.page
            copies[popup] = copy
        }

        for (annotation in copies.values) {
            checkActive()
            val dictionary = annotation.cosObject
            relink(dictionary, popupKey, copies)
            relink(dictionary, replyKey, copies)
            if (annotation is PDAnnotationPopup) relink(dictionary, COSName.PARENT, copies)
            if (annotation is PDAnnotationLink) {
                annotation.destination?.let { retarget(dictionary, COSName.DEST, remap(it)) }
                val action = annotation.action as? PDActionGoTo ?: continue
                val target = action.destination?.let(remap::invoke)
                val actionCopy = target?.let { COSDictionary(action.cosObject).apply { setItem(COSName.D, it) } }
                retarget(dictionary, COSName.A, actionCopy)
            }
        }
    }

    private fun relink(
        dictionary: COSDictionary,
        key: COSName,
        copies: Map<COSDictionary, PDAnnotation>,
    ) {
        if (!dictionary.containsKey(key)) return
        val original = dictionary.getDictionaryObject(key) as? COSDictionary
        retarget(dictionary, key, original?.let(copies::get)?.cosObject)
    }

    private fun retarget(dictionary: COSDictionary, key: COSName, value: COSBase?) {
        if (value == null) dictionary.removeItem(key) else dictionary.setItem(key, value)
    }

    private fun preserveLabels(
        source: PDDocument,
        destination: PDDocument,
        sourceStart0: Int,
        destinationStart0: Int,
        count: Int,
        checkActive: () -> Unit,
    ) {
        val labels = source.documentCatalog.pageLabels ?: return
        val indices = labels.pageIndices
        val initialIndex = indices.floor(sourceStart0) ?: return
        val output = PDPageLabels(destination)
        for (index in indices.tailSet(initialIndex, true)) {
            if (index >= sourceStart0 + count) break
            checkActive()
            val firstPage = index.coerceAtLeast(sourceStart0)
            val range = PDPageLabelRange(COSDictionary(labels.getPageLabelRange(index).cosObject))
            if (range.style != null && firstPage > index) {
                range.start = Math.addExact(range.start, firstPage - index)
            }
            output.setLabelItem(destinationStart0 + firstPage - sourceStart0, range)
        }
        destination.documentCatalog.pageLabels = output
    }

    private fun preserveOutline(
        source: PDDocument,
        destination: PDDocument,
        remap: DestinationRemapper,
        checkActive: () -> Unit,
    ) {
        val original = source.documentCatalog.documentOutline ?: return
        val output = PDDocumentOutline()
        val visited = IdentityHashMap<COSDictionary, Unit>()
        val stack = ArrayDeque<OutlineBranch>()
        stack.addLast(OutlineBranch(original, output))
        while (stack.isNotEmpty()) {
            checkActive()
            val branch = stack.last()
            val child = branch.nextChild
            if (child != null && visited.put(child.cosObject, Unit) == null) {
                branch.nextChild = child.nextSibling
                stack.addLast(OutlineBranch(child, PDOutlineItem()))
                continue
            }

            stack.removeLast()
            val item = branch.source as? PDOutlineItem ?: continue
            val copy = branch.destination as PDOutlineItem
            val target = (item.destination ?: (item.action as? PDActionGoTo)?.destination)?.let(remap::invoke)
            if (target == null && !copy.hasChildren()) continue
            copy.title = item.title
            copy.isBold = item.isBold
            copy.isItalic = item.isItalic
            copy.setTextColor(item.textColor)
            if (target != null) copy.cosObject.setItem(COSName.DEST, target)
            stack.last().destination.addLast(copy)
            if (item.isNodeOpen) copy.openNode()
        }
        if (output.hasChildren()) {
            if (original.isNodeOpen) output.openNode()
            destination.documentCatalog.documentOutline = output
        }
    }

    private class OutlineBranch(val source: PDOutlineNode, val destination: PDOutlineNode) {
        var nextChild: PDOutlineItem? = source.firstChild
    }

    private class DestinationRemapper(
        private val source: PDDocument,
        private val sourceStart0: Int,
        private val pages: List<PDPage>,
        private val pageMap: Map<COSDictionary, PDPage>,
    ) {
        operator fun invoke(destination: PDDestination): COSArray? {
            val pageTarget = when (destination) {
                is PDPageDestination -> destination
                is PDNamedDestination -> source.documentCatalog.findNamedDestinationPage(destination)
                else -> null
            } ?: return null
            val imported = pageTarget.page?.let { pageMap[it.cosObject] }
                ?: pages.getOrNull(pageTarget.pageNumber - sourceStart0)
                ?: return null
            return COSArray().apply {
                addAll(pageTarget.cosObject)
                set(0, imported)
            }
        }
    }

    private val popupKey = COSName.getPDFName("Popup")
    private val replyKey = COSName.getPDFName("IRT")
}
