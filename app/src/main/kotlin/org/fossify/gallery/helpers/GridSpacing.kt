// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery.helpers

import android.graphics.Rect
import android.util.TypedValue
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.escale.EscaleTitles
import org.fossify.commons.views.MyRecyclerView

/**
 * Switches a list with `app:escaleCards` between Escale's grouped cards ([cards]) and pictures or
 * tiles that stand apart ([tiles]), as a folder can be seen both ways in the same list.
 */
class GridSpacing(private val list: MyRecyclerView) {
    private val cards = list.getItemDecorationAt(0)
    private val tiles = Tiles()

    fun cards() = show(cards)

    /**
     * [gap] dp between the tiles, and Escale's margin at the screen's edges unless they go up to it.
     * The first line has no gap over it: the search bar and the titles keep theirs.
     */
    fun tiles(gap: Int, edgeToEdge: Boolean) {
        val gapPx = dp(gap)
        val margin = if (edgeToEdge) 0 else dp(MARGIN)
        if (tiles.gap != gapPx || tiles.margin != margin) {
            tiles.gap = gapPx
            tiles.margin = margin
            list.post { list.invalidateItemDecorations() }
        }
        show(tiles)
    }

    private fun show(decoration: RecyclerView.ItemDecoration) {
        val shown = (0 until list.itemDecorationCount).map(list::getItemDecorationAt)
        if (decoration in shown) return
        shown.filter { it === cards || it === tiles }.forEach(list::removeItemDecoration)
        list.addItemDecoration(decoration)
    }

    private fun dp(value: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), list.resources.displayMetrics).toInt()

    private class Tiles : RecyclerView.ItemDecoration() {
        var gap = 0
        var margin = 0

        override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            val adapter = parent.adapter ?: return
            val grid = parent.layoutManager as? GridLayoutManager ?: return
            val titles = adapter as? EscaleTitles
            val position = parent.getChildAdapterPosition(view)
            val count = adapter.itemCount
            if (position !in 0 until count || titles?.isTitle(position) == true) return

            val columns = grid.spanCount
            val column = grid.spanSizeLookup.getSpanIndex(position, columns)
            val lineStart = position - column
            val first = lineStart == 0 || titles?.isTitle(lineStart - 1) == true

            // Columns stay equally wide although only the outer ones have a margin.
            val share = (2 * margin + (columns - 1) * gap) / columns
            val before = margin + column * (gap - share)
            val after = share - before
            val rtl = parent.layoutDirection == View.LAYOUT_DIRECTION_RTL
            if (grid.orientation == RecyclerView.HORIZONTAL) {
                val start = if (first) margin else gap
                val end = if (lineStart + columns >= count) margin else 0
                outRect.set(if (rtl) end else start, before, if (rtl) start else end, after)
            } else {
                outRect.set(if (rtl) after else before, if (first) 0 else gap, if (rtl) before else after, 0)
            }
        }
    }

    companion object {
        private const val MARGIN = 12

        /** Between the folders where they are not one group of cards. */
        const val FOLDER_GAP = 8
    }
}
