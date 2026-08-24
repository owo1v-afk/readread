package com.readread.app.logic

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle

class BookPager(
    private val chaptersTexts: List<List<String>>,
    private val widthPx: Int,
    private val heightPx: Float,
    private val paraSpacingPx: Float
) {
    private val cache = arrayOfNulls<List<Page>>(chaptersTexts.size)

    fun pagesFor(measurer: TextMeasurer, index: Int, style: TextStyle): List<Page> {
        cache[index]?.let { return it }
        return putPages(index, run {
            val texts = chaptersTexts[index]
            paginate(measureParas(measurer, texts, style, widthPx), heightPx, paraSpacingPx, texts)
        })
    }

    fun putPages(index: Int, pages: List<Page>): List<Page> {
        cache[index] = pages
        return pages
    }

    fun warmed(index: Int): Boolean = cache[index] != null

    fun totalPages(): Int = cache.sumOf { it?.size ?: 0 }

    fun cumulative(): IntArray {
        val arr = IntArray(chaptersTexts.size + 1)
        for (i in chaptersTexts.indices) arr[i + 1] = arr[i] + (cache[i]?.size ?: 0)
        return arr
    }

    fun locate(globalPage: Int): Pair<Int, Int>? {
        if (!allWarmed()) return null
        val cum = cumulative()
        val target = globalPage.coerceIn(0, (cum.last() - 1).coerceAtLeast(0))
        for (i in chaptersTexts.indices) {
            if (target < cum[i + 1]) return i to (target - cum[i])
        }
        return null
    }

    fun allWarmed(): Boolean = cache.all { it != null }
}
