package com.ai.assistance.operit.ui.common.markdown

import android.text.StaticLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import java.text.BreakIterator

/**
 * 一条消息里所有 Canvas 文字的划选状态。
 *
 * 正文是画在 Canvas 上的 StaticLayout，系统没法直接选。这里让每块 Canvas 把自己的
 * StaticLayout 登记进来，长按时按位置找到对应的字，再自己维护起止位置、画高亮。
 * 所有坐标都是"消息外层 Box"的局部坐标，滚动时一起动，不用跟着刷新。
 */
internal val LocalMessageTextSelection = staticCompositionLocalOf<MessageTextSelection?> { null }

internal class MessageTextSelection {
    class Block(
        val coordinates: () -> LayoutCoordinates?,
        val layouts: List<DrawInstruction.TextLayout>,
    )

    data class Pos(val blockId: Any, val index: Int, val offset: Int)

    private class Seg(
        val blockId: Any,
        val index: Int,
        val layout: StaticLayout,
        val topLeft: Offset,
    )

    private val blocks = LinkedHashMap<Any, Block>()

    /** 消息外层 Box，由界面设置 */
    var ownerCoordinates: LayoutCoordinates? = null

    var active by mutableStateOf(false)
        private set

    private var ranges by mutableStateOf<Map<Pair<Any, Int>, IntRange>>(emptyMap())

    var startHandle by mutableStateOf<Offset?>(null)
        private set
    var endHandle by mutableStateOf<Offset?>(null)
        private set

    /** 选区第一行的上沿，工具条放在它上面 */
    var toolbarTop by mutableStateOf<Offset?>(null)
        private set

    private var startPos: Pos? = null
    private var endPos: Pos? = null

    fun register(id: Any, block: Block) {
        blocks[id] = block
    }

    fun unregister(id: Any) {
        blocks.remove(id)
    }

    fun rangeFor(blockId: Any, index: Int): IntRange? {
        if (!active) return null
        return ranges[Pair(blockId, index)]
    }

    private fun segs(): List<Seg> {
        val owner = ownerCoordinates?.takeIf { it.isAttached } ?: return emptyList()
        val out = ArrayList<Seg>()
        blocks.forEach { (id, block) ->
            val c = block.coordinates()?.takeIf { it.isAttached } ?: return@forEach
            block.layouts.forEachIndexed { i, ins ->
                val topLeft = owner.localPositionOf(c, Offset(ins.x, ins.y))
                out += Seg(id, i, ins.layout, topLeft)
            }
        }
        out.sortWith(compareBy({ it.topLeft.y }, { it.topLeft.x }))
        return out
    }

    private fun hit(p: Offset, strict: Boolean): Pos? {
        val list = segs()
        var best: Seg? = null
        var bestDist = Float.MAX_VALUE
        for (s in list) {
            val top = s.topLeft.y
            val bottom = top + s.layout.height
            val d = when {
                p.y < top -> top - p.y
                p.y > bottom -> p.y - bottom
                else -> 0f
            }
            if (d < bestDist) {
                best = s
                bestDist = d
            }
        }
        val s = best ?: return null
        if (strict && bestDist > 12f) return null
        val ly = (p.y - s.topLeft.y).coerceIn(0f, (s.layout.height - 1).coerceAtLeast(0).toFloat())
        val line = s.layout.getLineForVertical(ly.toInt())
        val off = s.layout.getOffsetForHorizontal(line, p.x - s.topLeft.x)
        return Pos(s.blockId, s.index, off.coerceIn(0, s.layout.text.length))
    }

    /** 在 p 处开始选字（选中一个词）。p 不在任何文字上时返回 false。 */
    fun begin(p: Offset): Boolean {
        val pos = hit(p, strict = true) ?: return false
        val text = segs().firstOrNull { it.blockId === pos.blockId && it.index == pos.index }
            ?.layout?.text ?: return false
        if (text.isEmpty()) return false

        val at = pos.offset.coerceIn(0, text.length - 1)
        var start = 0
        var end = text.length
        try {
            val bi = BreakIterator.getWordInstance()
            bi.setText(text.toString())
            val following = bi.following(at)
            end = if (following == BreakIterator.DONE) text.length else following
            val previous = bi.previous()
            start = if (previous == BreakIterator.DONE) 0 else previous
        } catch (_: Exception) {
            start = at
            end = (at + 1).coerceAtMost(text.length)
        }
        if (end <= start) end = (start + 1).coerceAtMost(text.length)

        if (current !== this) current?.clear()
        current = this
        startPos = Pos(pos.blockId, pos.index, start)
        endPos = Pos(pos.blockId, pos.index, end)
        active = true
        recompute()
        return true
    }

    fun dragStart(p: Offset) {
        val pos = hit(p, strict = false) ?: return
        startPos = pos
        recompute()
    }

    fun dragEnd(p: Offset) {
        val pos = hit(p, strict = false) ?: return
        endPos = pos
        recompute()
    }

    fun selectAll() {
        val list = segs().filter { it.layout.text.isNotEmpty() }
        val first = list.firstOrNull() ?: return
        val last = list.last()
        if (current !== this) current?.clear()
        current = this
        startPos = Pos(first.blockId, first.index, 0)
        endPos = Pos(last.blockId, last.index, last.layout.text.length)
        active = true
        recompute()
    }

    fun clear() {
        if (current === this) current = null
        active = false
        startPos = null
        endPos = null
        ranges = emptyMap()
        startHandle = null
        endHandle = null
        toolbarTop = null
    }

    fun selectedText(): String {
        val list = segs()
        val sb = StringBuilder()
        list.forEach { seg ->
            val r = ranges[Pair(seg.blockId, seg.index)] ?: return@forEach
            val text = seg.layout.text
            val from = r.first.coerceIn(0, text.length)
            val to = (r.last + 1).coerceIn(from, text.length)
            if (to > from) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(text.subSequence(from, to).toString().replace("\uFFFC", ""))
            }
        }
        return sb.toString()
    }

    private fun handleFor(pos: Pos, list: List<Seg>, isEnd: Boolean): Offset? {
        val seg = list.firstOrNull { it.blockId === pos.blockId && it.index == pos.index } ?: return null
        val layout = seg.layout
        val len = layout.text.length
        if (len == 0) return Offset(seg.topLeft.x, seg.topLeft.y)
        val offset = pos.offset.coerceIn(0, len)
        val line = layout.getLineForOffset(if (isEnd) (offset - 1).coerceAtLeast(0) else offset.coerceAtMost(len - 1))
        val x =
            if (isEnd && offset >= layout.getLineEnd(line)) layout.getLineRight(line)
            else layout.getPrimaryHorizontal(offset)
        return Offset(seg.topLeft.x + x, seg.topLeft.y + layout.getLineBottom(line))
    }

    private fun recompute() {
        val s = startPos
        val e = endPos
        if (!active || s == null || e == null) {
            ranges = emptyMap()
            return
        }
        val list = segs()
        val si = list.indexOfFirst { it.blockId === s.blockId && it.index == s.index }
        val ei = list.indexOfFirst { it.blockId === e.blockId && it.index == e.index }
        if (si < 0 || ei < 0) {
            ranges = emptyMap()
            return
        }
        val swap = si > ei || (si == ei && s.offset > e.offset)
        val aIdx = if (swap) ei else si
        val bIdx = if (swap) si else ei
        val aOff = if (swap) e.offset else s.offset
        val bOff = if (swap) s.offset else e.offset

        val map = HashMap<Pair<Any, Int>, IntRange>()
        for (i in aIdx..bIdx) {
            val seg = list[i]
            val len = seg.layout.text.length
            val from = if (i == aIdx) aOff else 0
            val to = if (i == bIdx) bOff else len
            if (to > from) map[Pair(seg.blockId, seg.index)] = from..(to - 1)
        }
        ranges = map

        startHandle = handleFor(s, list, isEnd = false)
        endHandle = handleFor(e, list, isEnd = true)

        val firstSeg = list[aIdx]
        val firstLine = firstSeg.layout.getLineForOffset(aOff.coerceIn(0, (firstSeg.layout.text.length - 1).coerceAtLeast(0)))
        toolbarTop = Offset(
            firstSeg.topLeft.x + firstSeg.layout.getPrimaryHorizontal(aOff.coerceIn(0, firstSeg.layout.text.length)),
            firstSeg.topLeft.y + firstSeg.layout.getLineTop(firstLine),
        )
    }

    companion object {
        /** 同一时间只保留一条消息的选区 */
        private var current: MessageTextSelection? = null
    }
}
