package com.m1racle.reader.pdfsplit.split

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OutlinePlannerTest {

    /**
     * 20-page book:
     *   ST01 (p1, depth 1)
     *     ST01-CH01 心肺听诊 (p1, depth 2)
     *     ST01-CH02 X线 (p6, depth 2)
     *   ST02 (p12, depth 1)
     *     ST02-CH01 一般检查 (p12, depth 2)
     */
    private val nodes = listOf(
        OutlineNode(0, "ST01 实践技能", 1, -1, 1),
        OutlineNode(1, "ST01-CH01_心肺听诊", 2, 0, 1),
        OutlineNode(2, "ST01-CH02_普通X线", 2, 0, 6),
        OutlineNode(3, "ST02 体格检查", 1, -1, 12),
        OutlineNode(4, "ST02-CH01_一般检查", 2, 3, 12),
    )

    @Test
    fun `planning children yields one range per chapter`() {
        val parts = OutlinePlanner.plan(
            nodes = nodes,
            selected = setOf(1, 2, 4),
            totalPages = 20,
            sourceDisplayName = "贺银成.pdf",
        )
        assertEquals(3, parts.size)
        assertEquals(1, parts[0].startPage1)
        assertEquals(5, parts[0].endPage1)
        assertEquals(6, parts[1].startPage1)
        assertEquals(11, parts[1].endPage1)
        assertEquals(12, parts[2].startPage1)
        assertEquals(20, parts[2].endPage1)
        assertEquals("ST01 实践技能 ST01-CH01_心肺听诊.pdf", parts[0].outputName)
    }

    @Test
    fun `selecting a parent clears its selected children`() {
        val afterParent = OutlinePlanner.toggle(setOf(1, 2, 4), 0, nodes)
        // 0 becomes the selection, its children are dropped, unrelated 4 stays.
        assertEquals(setOf(0, 4), afterParent)
    }

    @Test
    fun `selecting a child clears its selected parent`() {
        val afterChild = OutlinePlanner.toggle(setOf(0, 4), 2, nodes)
        assertEquals(setOf(2, 4), afterChild)
    }

    @Test
    fun `toggle removes a node that is already selected`() {
        val selected = OutlinePlanner.toggle(setOf(2, 4), 2, nodes)
        assertEquals(setOf(4), selected)
    }

    @Test
    fun `a child under a selected parent is reported as covered`() {
        assertTrue(OutlinePlanner.isCoveredByAncestor(setOf(0), 2, nodes))
        assertFalse(OutlinePlanner.isCoveredByAncestor(setOf(1), 2, nodes))
    }

    @Test
    fun `parent and child never both contribute pages`() {
        val parts = OutlinePlanner.plan(
            nodes = nodes,
            selected = setOf(0, 1, 2),
            totalPages = 20,
            sourceDisplayName = "book.pdf",
        )
        val covered = parts.flatMap { it.startPage1..it.endPage1 }
        assertEquals(covered.size, covered.distinct().size)
    }

    @Test
    fun `planning at depth two covers the whole document when children tile it`() {
        val parts = OutlinePlanner.planAtDepth(nodes, 2, 20, "book.pdf")
        assertEquals(3, parts.size)
        assertEquals(20, parts.sumOf { it.pageCount })
    }

    @Test
    fun `duplicate chapter titles get distinct file names`() {
        val duplicated = listOf(
            OutlineNode(0, "病例分析", 1, -1, 1),
            OutlineNode(1, "病例分析", 1, -1, 10),
        )
        val parts = OutlinePlanner.plan(duplicated, setOf(0, 1), 20, "book.pdf")
        assertEquals(2, parts.size)
        assertEquals("病例分析.pdf", parts[0].outputName)
        assertEquals("病例分析_2.pdf", parts[1].outputName)
    }

    @Test
    fun `nothing selected means no output`() {
        assertTrue(OutlinePlanner.plan(nodes, emptySet(), 20, "book.pdf").isEmpty())
    }

    /**
     * 三層目錄，兩處都叫「第一節」。只取葉標題會得到兩個「第一節.pdf」，
     * 看不出屬於哪一章 —— 必須帶上完整祖先鏈。
     */
    private val threeLevel = listOf(
        OutlineNode(0, "第二篇", 1, -1, 1),
        OutlineNode(1, "第三章慢性阻塞性肺疾病", 2, 0, 54),
        OutlineNode(2, "第一节慢性支气管炎", 3, 1, 54),
        OutlineNode(3, "第二章急性上呼吸道感染和急性支气管炎", 2, 0, 49),
        OutlineNode(4, "第一节急性上呼吸道感染", 3, 3, 49),
        OutlineNode(5, "第二节急性气管支气管炎", 3, 3, 52),
    )

    @Test
    fun `leaf file names carry the whole ancestor chain`() {
        val parts = OutlinePlanner.plan(threeLevel, setOf(2), 100, "内科学.pdf")
        assertEquals(1, parts.size)
        assertEquals("第二篇第三章慢性阻塞性肺疾病第一节慢性支气管炎.pdf", parts[0].outputName)
    }

    @Test
    fun `same leaf title under different chapters stays distinguishable`() {
        val parts = OutlinePlanner.plan(threeLevel, setOf(2, 4), 100, "内科学.pdf")
        assertEquals(2, parts.size)
        assertEquals(
            "第二篇第二章急性上呼吸道感染和急性支气管炎第一节急性上呼吸道感染.pdf",
            parts[0].outputName,
        )
        assertEquals(
            "第二篇第三章慢性阻塞性肺疾病第一节慢性支气管炎.pdf",
            parts[1].outputName,
        )
        assertEquals(2, parts.map { it.outputName.lowercase() }.distinct().size)
    }

    @Test
    fun `depth three planning keeps parents in every name`() {
        val parts = OutlinePlanner.planAtDepth(threeLevel, 3, 100, "内科学.pdf")
        assertEquals(3, parts.size)
        parts.forEach { part ->
            assertTrue(part.outputName, part.outputName.startsWith("第二篇"))
            assertTrue(part.outputName, part.outputName.endsWith(".pdf"))
        }
    }

    @Test
    fun `an over-long path keeps both the part and the section`() {
        val deep = ArrayList<OutlineNode>()
        var parent = -1
        for (level in 1..8) {
            val title = "第${level}编" + "很长的章节名称".repeat(3)
            deep += OutlineNode(level - 1, title, level, parent, level)
            parent = level - 1
        }
        val parts = OutlinePlanner.plan(deep, setOf(deep.last().index), 50, "book.pdf")
        assertEquals(1, parts.size)
        val stem = parts[0].outputName.removeSuffix(".pdf")
        assertTrue("stem=$stem", stem.contains("…"))
        assertTrue("stem=$stem", stem.startsWith("第1编"))
        assertTrue("stem=$stem", stem.endsWith("很长的章节名称"))
        assertTrue(
            "bytes=${stem.toByteArray(Charsets.UTF_8).size}",
            stem.toByteArray(Charsets.UTF_8).size <= PageRangeParser.MAX_NAME_BYTES,
        )
    }

    @Test
    fun `a pipe inside a bookmark title becomes a space not an underscore`() {
        val piped = listOf(
            OutlineNode(0, "第二章 急性上呼吸道感染和急性支气管炎", 1, -1, 49),
            OutlineNode(1, "第一节 | 急性上呼吸道感染", 2, 0, 49),
        )
        val parts = OutlinePlanner.plan(piped, setOf(1), 100, "内科学.pdf")
        assertEquals(
            "第二章 急性上呼吸道感染和急性支气管炎第一节 急性上呼吸道感染.pdf",
            parts[0].outputName,
        )
        assertFalse(parts[0].outputName.contains("_"))
    }

    @Test
    fun `latin parents are separated from cjk children by one space`() {
        val parts = OutlinePlanner.plan(nodes, setOf(1, 2), 20, "book.pdf")
        assertEquals("ST01 实践技能 ST01-CH01_心肺听诊.pdf", parts[0].outputName)
        assertEquals("ST01 实践技能 ST01-CH02_普通X线.pdf", parts[1].outputName)
    }

    @Test
    fun `a three level chain keeps every level in order`() {
        val parts = OutlinePlanner.plan(threeLevel, setOf(5), 100, "内科学.pdf")
        assertEquals(
            "第二篇第二章急性上呼吸道感染和急性支气管炎第二节急性气管支气管炎.pdf",
            parts[0].outputName,
        )
    }

    @Test
    fun `a root bookmark carries the book name but keeps its own title`() {
        val parts = OutlinePlanner.plan(nodes, setOf(0), 20, "book.pdf")
        // No branch above it, so the book name stands in as its level.
        assertEquals("book ST01 实践技能.pdf", parts[0].outputName)
    }

    @Test
    fun `a flat outline keeps bare titles without the book name`() {
        val flat = listOf(
            OutlineNode(0, "第一章 绪论", 1, -1, 1),
            OutlineNode(1, "第二章 细胞", 1, -1, 40),
            OutlineNode(2, "中英文名词对照", 1, -1, 80),
        )
        val parts = OutlinePlanner.plan(flat, setOf(0, 1, 2), 100, "生理学.pdf")
        assertEquals(
            listOf("第一章 绪论.pdf", "第二章 细胞.pdf", "中英文名词对照.pdf"),
            parts.map { it.outputName },
        )
    }

    @Test
    fun `a top level appendix is named after the book not after a sibling chapter`() {
        val withAppendix = listOf(
            OutlineNode(0, "第一篇 呼吸系统", 1, -1, 1),
            OutlineNode(1, "第一章 慢性支气管炎", 2, 0, 1),
            OutlineNode(2, "中英文名词对照", 1, -1, 380),
        )
        val parts = OutlinePlanner.plan(withAppendix, setOf(1, 2), 400, "内科学（第10版）.pdf")
        assertEquals(2, parts.size)
        assertEquals("第一篇 呼吸系统第一章 慢性支气管炎.pdf", parts[0].outputName)
        assertEquals("内科学（第10版） 中英文名词对照.pdf", parts[1].outputName)
        assertFalse(parts[1].outputName.contains("呼吸系统"))
    }
}
