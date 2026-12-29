// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import android.graphics.Point
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.dialogs.ChangeFileThumbnailStyleDialog
import org.fossify.gallery.dialogs.ChangeFolderThumbnailStyleDialog
import org.fossify.gallery.dialogs.ChangeGroupingDialog
import org.fossify.gallery.dialogs.ChangeSortingDialog
import org.fossify.gallery.dialogs.ChangeViewTypeDialog
import org.fossify.gallery.dialogs.DeleteWithRememberDialog
import org.fossify.gallery.dialogs.FilterMediaDialog
import org.fossify.gallery.dialogs.ManageBottomActionsDialog
import org.fossify.gallery.dialogs.OtherAspectRatioDialog
import org.fossify.gallery.dialogs.PickDirectoryDialog
import org.fossify.gallery.dialogs.ResizeWithPathDialog
import org.fossify.gallery.dialogs.SlideshowDialog
import org.fossify.gallery.fragments.PlaybackSpeedFragment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** The dialogs and the sheet over the photos. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class DialogsTest(dark: Boolean, corner: Int) : Screens(dark, corner) {
    private fun dialog(file: String, show: (SimpleActivity) -> Unit) {
        show(media())
        shootScreen("dialog_$file")
    }

    @Test fun sorting() = dialog("sorting") { ChangeSortingDialog(it, false, true, SamplePhotos.folder("Camera")) {} }

    @Test fun grouping() = dialog("grouping") { ChangeGroupingDialog(it, SamplePhotos.folder("Camera")) {} }

    @Test fun viewType() = dialog("view_type") { ChangeViewTypeDialog(it, false, SamplePhotos.folder("Camera")) {} }

    @Test fun filter() = dialog("filter") { FilterMediaDialog(it) {} }

    @Test fun folderStyle() = dialog("folder_style") { ChangeFolderThumbnailStyleDialog(it) {} }

    @Test fun fileStyle() = dialog("file_style") { ChangeFileThumbnailStyleDialog(it) }

    @Test fun slideshow() = dialog("slideshow") { SlideshowDialog(it) {} }

    @Test fun bottomActions() = dialog("bottom_actions") { ManageBottomActionsDialog(it) {} }

    @Test
    fun pickFolder() {
        main() // The list of folders, which it only reads.
        dialog("pick_folder") { PickDirectoryDialog(it, SamplePhotos.folder("Camera"), true, true, true, false) {} }
    }

    @Test fun delete() = dialog("delete") { DeleteWithRememberDialog(it, "Move 2 items into the recycle bin?", true) { _, _ -> } }

    @Test fun resize() = dialog("resize") { ResizeWithPathDialog(it, Point(4000, 3000), SamplePhotos.file("Sunset.jpg")) { _, _ -> } }

    @Test fun aspectRatio() = dialog("aspect_ratio") { OtherAspectRatioDialog(it, null) {} }

    @Test
    fun playbackSpeed() {
        val sheet = PlaybackSpeedFragment()
        viewer("VID_climb.mp4").supportFragmentManager.beginTransaction().add(sheet, null).commit()
        shootScreen("playback_speed")
    }

    companion object {
        /** Two of the four looks: these screens are made of the same parts as those of the other tests. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "dark={0} corner={1}")
        fun cases() = listOf(arrayOf<Any>(false, 24), arrayOf<Any>(true, 0))
    }
}
