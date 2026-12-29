// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery.extensions

import android.annotation.SuppressLint
import android.app.Activity
import android.view.ViewGroup
import androidx.appcompat.view.menu.MenuBuilder
import androidx.appcompat.widget.ActionMenuView
import androidx.core.view.children

/**
 * The menu behind the three dots of a selection shows the icons of its items, like every other menu.
 * The bar gets its menu only after the app has prepared it, so this waits for that.
 */
@SuppressLint("RestrictedApi")
fun Activity.showSelectionMenuIcons() {
    window.decorView.post {
        val bar = findViewById<ViewGroup>(androidx.appcompat.R.id.action_mode_bar) ?: return@post
        bar.children.filterIsInstance<ActionMenuView>().forEach {
            (it.menu as? MenuBuilder)?.setOptionalIconsVisible(true)
        }
    }
}
