// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** A photo, a video and the editor. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class ViewerTest(dark: Boolean, corner: Int) : Screens(dark, corner) {
    @Test fun photo() = shoot("photo", viewer("The view from the top.jpg"))

    @Test fun video() = shoot("video", viewer("VID_climb.mp4"))

    @Test fun editorTransform() = shoot("editor_transform", editor())

    @Test
    fun editorFilters() {
        val activity = editor()
        activity.findViewById<View>(R.id.bottom_primary_filter).performClick()
        shoot("editor_filters", activity)
    }

    @Test
    fun editorDraw() {
        val activity = editor()
        activity.findViewById<View>(R.id.bottom_primary_draw).performClick()
        shoot("editor_draw", activity)
    }
}
