// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.gallery.activities.SettingsActivity
import org.fossify.gallery.extensions.config
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** The folders, the photos of one of them and the settings. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class ScreensTest(dark: Boolean, corner: Int) : Screens(dark, corner) {
    @Test fun folders() = shoot("folders", main())

    @Test
    fun foldersList() {
        context.config.viewTypeFolders = VIEW_TYPE_LIST
        shoot("folders_list", main())
    }

    @Test
    fun foldersSelection() {
        val activity = main()
        activity.findViewById<RecyclerView>(R.id.directories_grid).layoutManager!!.findViewByPosition(1)!!.performLongClick()
        shoot("folders_selection", activity)
    }

    @Test fun photos() = shoot("photos", media())

    @Test
    fun photosList() {
        context.config.viewTypeFiles = VIEW_TYPE_LIST
        shoot("photos_list", media())
    }

    @Test
    fun photosSelection() {
        val activity = media()
        val list = activity.findViewById<RecyclerView>(R.id.media_grid)
        list.layoutManager!!.findViewByPosition(2)!!.performLongClick()
        settle()
        list.layoutManager!!.findViewByPosition(4)!!.performClick()
        shoot("photos_selection", activity)
    }

    @Test fun settings() = shoot("settings", open(SettingsActivity::class.java))
}
