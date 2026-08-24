package com.readread.app.logic

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints

data class Chunk(
    val text: String,
    val startChar: Int,
    val newPara: Boolean,
    val paraIdx: Int
)

data class Page(
    val chunks: List<Chunk>,
    val startChar: Int
)

data class ParaLines(
    val lines: List<Pair<Int, Int>>,
    val lineH: Float,
    val baseOffset: Int
)

fun measureParas(
    measurer: TextMeasurer,
    paragraphs: List<String>,
    style: TextStyle,
    widthPx: Int
): List<ParaLines> {
    val out = ArrayList<ParaLines>(paragraphs.size)
    var base = 0
    for (p in paragraphs) {
        if (p.isBlank()) {
            base += 1
            continue
        }
        val lr = measurer.measure(
            text = p,
            style = style,
            maxLines = Int.MAX_VALUE,
            softWrap = true,
            constraints = Constraints(maxWidth = widthPx)
        )
        val lc = lr.lineCount
        val lines = ArrayList<Pair<Int, Int>>(lc)
        for (l in 0 until lc) {
            val start = lr.getLineStart(l)
            val end = if (l == lc - 1) lr.layoutInput.text.length else lr.getLineStart(l + 1)
            lines.add(start to end)
        }
        val lineH = if (lc > 0) lr.size.height.toFloat() / lc else style.lineHeight.value * 1f
        out.add(ParaLines(lines, lineH, base))
        base += p.length + 1
    }
    return out
}

fun paginate(
    paras: List<ParaLines>,
    pageHeightPx: Float,
    paraSpacingPx: Float,
    texts: List<String>
): List<Page> {
    val pages = ArrayList<Page>()
    var curChunks = ArrayList<Chunk>()
    var curH = 0f
    var lastParaIdx = -1

    fun flush() {
        if (curChunks.isNotEmpty()) {
            pages.add(Page(curChunks.toList(), curChunks.first().startChar))
            curChunks = ArrayList()
            curH = 0f
        }
    }

    for ((pi, pl) in paras.withIndex()) {
        val text = texts.getOrNull(pi) ?: continue
        for ((li, range) in pl.lines.withIndex()) {
            val need = pl.lineH + (if (li == 0 && lastParaIdx != -1) paraSpacingPx else 0f)
            if (curH + need > pageHeightPx && curChunks.isNotEmpty()) flush()
            if (li == 0 && lastParaIdx != -1 && curChunks.isNotEmpty()) curH += paraSpacingPx
            val end = range.second.coerceAtMost(text.length)
            val piece = text.substring(range.first, end).trimEnd()
            curChunks.add(
                Chunk(
                    piece,
                    pl.baseOffset + range.first,
                    li == 0,
                    pi
                )
            )
            curH += pl.lineH
            lastParaIdx = pi
        }
    }
    flush()
    if (pages.isEmpty()) pages.add(Page(emptyList(), 0))
    return pages
}
