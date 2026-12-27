package com.m1racle.reader.pdfsplit.split

/**
 * One bookmark, flattened with its tree position kept.
 *
 * Only the start page is stored: a chapter's range depends on which chapters are
 * actually selected, so it cannot be decided here.
 */
data class OutlineNode(
    val index: Int,
    val title: String,
    val depth: Int,
    val parentIndex: Int,
    val startPage1: Int,
)

/**
 * Turns a bookmarked outline into split parts.
 *
 * Selecting a parent and one of its children at the same time would emit the
 * same pages twice, so selection is exclusive along the ancestor chain: picking a
 * node clears its ancestors and its descendants. Ranges then follow the selected
 * order, each ending right before the next selected anchor.
 */
object OutlinePlanner {

    fun toggle(
        selected: Set<Int>,
        target: Int,
        nodes: List<OutlineNode>,
    ): Set<Int> {
        val byIndex = nodes.associateBy { it.index }
        if (!byIndex.containsKey(target)) return selected

        if (target in selected) {
            return selected - target
        }

        val blocked = HashSet<Int>()
        // Ancestors
        var cursor = byIndex[target]?.parentIndex ?: -1
        var guard = 0
        while (cursor >= 0 && guard < 1000) {
            blocked += cursor
            cursor = byIndex[cursor]?.parentIndex ?: -1
            guard += 1
        }
        // Descendants
        val children = HashMap<Int, MutableList<Int>>()
        nodes.forEach { node ->
            if (node.parentIndex >= 0) {
                children.getOrPut(node.parentIndex) { ArrayList() } += node.index
            }
        }
        val stack = ArrayDeque<Int>()
        stack.addAll(children[target].orEmpty())
        while (stack.isNotEmpty()) {
            val current = stack.removeFirst()
            blocked += current
            stack.addAll(children[current].orEmpty())
        }
        return (selected - blocked) + target
    }

    /** True when the node has a selected ancestor, so it is already covered. */
    fun isCoveredByAncestor(
        selected: Set<Int>,
        target: Int,
        nodes: List<OutlineNode>,
    ): Boolean {
        val byIndex = nodes.associateBy { it.index }
        var cursor = byIndex[target]?.parentIndex ?: -1
        var guard = 0
        while (cursor >= 0 && guard < 1000) {
            if (cursor in selected) return true
            cursor = byIndex[cursor]?.parentIndex ?: -1
            guard += 1
        }
        return false
    }

    fun plan(
        nodes: List<OutlineNode>,
        selected: Set<Int>,
        totalPages: Int,
        sourceDisplayName: String,
    ): List<SplitPart> {
        if (nodes.isEmpty() || selected.isEmpty() || totalPages <= 0) return emptyList()
        val byIndex = nodes.associateBy { it.index }
        val anchors = selected
            .mapNotNull { byIndex[it] }
            .filter { it.startPage1 in 1..totalPages }
            .sortedWith(compareBy({ it.startPage1 }, { it.depth }))
            .distinctBy { it.startPage1 }
        if (anchors.isEmpty()) return emptyList()

        val base = PageRangeParser.sanitizeBase(sourceDisplayName)
        // The book name only stands in as a level when the outline really has
        // levels. A flat outline (one bookmark layer) is already consistent, and
        // putting the book name on every file would just be noise.
        val rootForOrphans = if (nodes.any { it.depth > 1 }) base else ""
        val used = mutableSetOf<String>()
        return anchors.mapIndexedNotNull { position, anchor ->
            val endPage1 = (anchors.getOrNull(position + 1)?.startPage1 ?: (totalPages + 1)) - 1
            if (endPage1 < anchor.startPage1) return@mapIndexedNotNull null
            val planned = PageRangeParser.planName(
                base = base,
                start = anchor.startPage1,
                end = endPage1,
                explicitName = fullTitle(anchor, byIndex, rootForOrphans),
                used = used,
            )
            SplitPart(
                index = position + 1,
                startPage1 = anchor.startPage1,
                endPage1 = endPage1,
                outputName = planned.name,
                sourceLine = anchor.index,
            )
        }
    }

    /**
     * Bookmark title prefixed with every ancestor, CJK levels glued into one
     * sentence: `第二篇第三章慢性阻塞性肺疾病第一节慢性支气管炎`.
     *
     * A file named after the leaf alone loses the branch it belongs to, and every
     * `第一节` in the book then collides with every other `第一节`.
     */
    internal fun fullTitle(
        anchor: OutlineNode,
        byIndex: Map<Int, OutlineNode>,
        root: String = "",
    ): String {
        val chain = ArrayList<String>()
        var cursor = anchor.index
        var guard = 0
        while (cursor >= 0 && guard < MAX_WALK) {
            val node = byIndex[cursor] ?: break
            // Bookmarks often carry a visual divider (`第一节 | 急性上呼吸道感染`);
            // `|` is illegal on Android filesystems and would surface as `_`.
            val title = node.title
                .replace(Regex("[|｜]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (title.isNotEmpty()) chain += title
            cursor = node.parentIndex
            guard += 1
        }
        if (chain.isEmpty()) return anchor.title.trim()
        chain.reverse()
        val joined = chain.reduce { acc, next -> acc + boundary(acc, next) + next }
        // A top-level bookmark (目录里的「中英文名词对照」这类) has no branch above
        // it, so it would drop out as a bare leaf among the `第X篇第X章` files and
        // look like a chapter whose parents were lost. Prefixing the book name
        // makes its level explicit: this one belongs to the whole book.
        val text = if (chain.size == 1 && root.isNotBlank() && !joined.startsWith(root)) {
            root + " " + joined
        } else {
            joined
        }
        return fitToFileName(text)
    }

    /**
     * CJK titles already read as one sentence (`第二篇` + `第三章…`), so no
     * separator is needed. Anything touching Latin/digits would be glued into a
     * single word (`ST01 实践技能ST01-CH01`), so that boundary gets one space.
     */
    private fun boundary(left: String, right: String): String {
        val l = left.lastOrNull() ?: return ""
        val r = right.firstOrNull() ?: return ""
        val ascii = { c: Char -> c.code < 0x2E80 }
        return if (ascii(l) || ascii(r)) " " else ""
    }

    /**
     * The filesystem cap is 255 bytes for the whole name; [PageRangeParser.MAX_NAME_BYTES]
     * leaves room for the `.pdf` tail and the `_2` de-duplication suffix. An over-long
     * path keeps both ends — the part/chapter at the front, the selected section at the
     * back — instead of cutting the tail off and reintroducing the ambiguity.
     */
    private fun fitToFileName(text: String): String {
        val limit = PageRangeParser.MAX_NAME_BYTES
        if (text.toByteArray(Charsets.UTF_8).size <= limit) return text
        val ellipsis = "…"
        val head = takeBytes(text, limit / 2, fromEnd = false)
        val tailBudget = limit - head.toByteArray(Charsets.UTF_8).size -
            ellipsis.toByteArray(Charsets.UTF_8).size
        val tail = takeBytes(text, tailBudget, fromEnd = true)
        return if (tail.isBlank()) head else head + ellipsis + tail
    }

    private fun takeBytes(text: String, maxBytes: Int, fromEnd: Boolean): String {
        if (maxBytes <= 0) return ""
        if (text.toByteArray(Charsets.UTF_8).size <= maxBytes) return text
        var take = text.length
        while (take > 0) {
            val slice = if (fromEnd) text.substring(text.length - take) else text.substring(0, take)
            if (slice.toByteArray(Charsets.UTF_8).size <= maxBytes) return slice.trim()
            take -= 1
        }
        return ""
    }

    private const val MAX_WALK = 1000

    /** All leaf-level chapter ranges at the requested depth, used for “全部拆分”. */
    fun planAtDepth(
        nodes: List<OutlineNode>,
        depth: Int,
        totalPages: Int,
        sourceDisplayName: String,
    ): List<SplitPart> {
        val wanted = nodes.filter { it.depth == depth }
        if (wanted.isEmpty()) return emptyList()
        return plan(
            nodes = nodes,
            selected = wanted.map { it.index }.toSet(),
            totalPages = totalPages,
            sourceDisplayName = sourceDisplayName,
        )
    }
}
