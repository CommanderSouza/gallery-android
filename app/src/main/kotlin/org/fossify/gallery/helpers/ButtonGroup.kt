// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery.helpers

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import org.fossify.commons.R as CommonsR

/**
 * Escale's connected button group, for a choice of a view or a tool: 2 dp between the buttons,
 * `large` corners at the ends of the group and `small` ones inside, and the chosen one filled.
 */
object ButtonGroup {
    /** Draws the visible children of [group], given in a horizontal LinearLayout. Again when one comes or goes. */
    fun draw(group: LinearLayout) {
        val res = group.resources
        val outer = res.getDimension(CommonsR.dimen.escale_corner_large)
        val inner = res.getDimension(CommonsR.dimen.escale_corner_small)
        val gap = res.getDimensionPixelSize(CommonsR.dimen.tiny_margin)
        val rtl = res.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val buttons = group.children.filter { it.isVisible }.toList()
        buttons.forEachIndexed { n, button ->
            val start = if (n == 0) outer else inner
            val end = if (n == buttons.lastIndex) outer else inner
            button.background = background(button, if (rtl) end else start, if (rtl) start else end)
            button.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginStart = if (n == 0) 0 else gap }
        }
        group.doOnNextLayout { fit(buttons) }
    }

    /** Leaves out the symbols where the words are cut short, on a small phone or with large text. */
    private fun fit(buttons: List<View>) {
        val parts = buttons.filterIsInstance<ViewGroup>().flatMap { it.children }
        if (parts.any { it is TextView && (it.layout?.getEllipsisCount(0) ?: 0) > 0 }) {
            parts.filterIsInstance<ImageView>().forEach { it.post { it.isVisible = false } }
        }
    }

    /** Fills [chosen] and no other of [buttons]. */
    fun choose(buttons: List<View>, chosen: View?) = buttons.forEach { it.isSelected = it === chosen }

    /** A tonal button by itself that stays on: filled while it is. */
    fun setOn(button: ImageView, on: Boolean) {
        val (background, content) =
            if (on) CommonsR.color.escale_primary to CommonsR.color.escale_on_primary
            else CommonsR.color.escale_secondary_container to CommonsR.color.escale_on_secondary_container
        button.backgroundTintList = ColorStateList.valueOf(button.context.getColor(background))
        button.imageTintList = ColorStateList.valueOf(button.context.getColor(content))
    }

    private fun background(button: View, left: Float, right: Float): RippleDrawable {
        val radii = floatArrayOf(left, left, right, right, right, right, left, left)
        fun shape(color: Int) = GradientDrawable().apply { setColor(color); cornerRadii = radii }
        val context = button.context
        val states = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_selected), shape(context.getColor(CommonsR.color.escale_primary)))
            addState(intArrayOf(), shape(context.getColor(CommonsR.color.escale_surface_bright)))
        }
        val ripple = ColorStateList.valueOf(context.getColor(CommonsR.color.you_ripple_color))
        return RippleDrawable(ripple, states, shape(-1))
    }
}
