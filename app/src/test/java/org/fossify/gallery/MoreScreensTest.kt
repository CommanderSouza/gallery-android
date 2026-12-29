// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.widget.ActionMenuView
import androidx.appcompat.widget.Toolbar
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.gallery.activities.ExcludedFoldersActivity
import org.fossify.gallery.activities.SearchActivity
import org.fossify.gallery.activities.SetWallpaperActivity
import org.fossify.gallery.activities.VideoPlayerActivity
import org.fossify.gallery.activities.WidgetConfigureActivity
import org.fossify.gallery.databinding.BottomVideoTimeHolderBinding
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.EXT_NAME
import org.fossify.gallery.helpers.EXT_PATH
import org.fossify.gallery.helpers.EXT_RESOLUTION
import org.fossify.gallery.helpers.EXT_SIZE
import org.fossify.gallery.helpers.FOLDER_STYLE_SQUARE
import org.fossify.gallery.helpers.GROUP_BY_LAST_MODIFIED_DAILY
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

/** What the settings change about the folders, photos and the viewer, their menus and the smaller screens. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class MoreScreensTest(dark: Boolean, corner: Int) : Screens(dark, corner) {
    private fun menu(file: String, activity: Activity, toolbar: Int) {
        activity.findViewById<Toolbar>(toolbar).showOverflowMenu()
        shootScreen(file)
    }

    private fun pinAndLock() {
        context.config.pinnedFolders = setOf(SamplePhotos.folder("Climbing on Saturdays"))
        context.config.addFolderProtection(SamplePhotos.folder("Birthdays"), "hash", PROTECTION_PIN)
    }

    @Test
    fun foldersSquare() {
        context.config.folderStyle = FOLDER_STYLE_SQUARE
        pinAndLock()
        shoot("folders_square", main())
    }

    @Test
    fun foldersLocked() {
        pinAndLock()
        shoot("folders_locked", main())
    }

    @Test
    fun foldersSideways() {
        context.config.scrollHorizontally = true
        shoot("folders_sideways", main())
    }

    @Test fun foldersMenu() = menu("folders_menu", main(), org.fossify.commons.R.id.top_toolbar)

    @Test
    fun foldersSelectionMenu() {
        val activity = main()
        activity.findViewById<RecyclerView>(R.id.directories_grid).layoutManager!!.findViewByPosition(1)!!.performLongClick()
        settle()
        activity.findViewById<ViewGroup>(androidx.appcompat.R.id.action_mode_bar).children.filterIsInstance<ActionMenuView>().first().showOverflowMenu()
        shootScreen("folders_selection_menu")
    }

    @Test
    fun foldersNone() {
        SamplePhotos.use(context, none = true)
        shoot("folders_none", main())
    }

    @Test
    fun photosDays() {
        context.config.groupBy = GROUP_BY_LAST_MODIFIED_DAILY
        context.config.displayFileNames = true
        shoot("photos_days", media())
    }

    @Test
    fun photosDaysList() {
        context.config.groupBy = GROUP_BY_LAST_MODIFIED_DAILY
        context.config.viewTypeFiles = VIEW_TYPE_LIST
        shoot("photos_days_list", media())
    }

    @Test
    fun photosSquare() {
        context.config.fileRoundedCorners = false
        shoot("photos_square", media())
    }

    @Test fun photosMenu() = menu("photos_menu", media(), org.fossify.commons.R.id.top_toolbar)

    @Test
    fun search() {
        val activity = open(SearchActivity::class.java)
        activity.findViewById<EditText>(org.fossify.commons.R.id.top_toolbar_search).setText("sun")
        shoot("search", activity)
    }

    @Test
    fun photoDetails() {
        context.config.showExtendedDetails = true
        context.config.extendedDetails = EXT_NAME or EXT_PATH or EXT_SIZE or EXT_RESOLUTION
        context.config.visibleBottomActions = 0x7FFF
        shoot("photo_details", viewer("The view from the top.jpg"))
    }

    @Test fun photoMenu() = menu("photo_menu", viewer("The view from the top.jpg"), R.id.medium_viewer_toolbar)

    /** Nothing plays videos here, so this shows what a playing one does. */
    private fun playing(file: String) {
        val activity = viewer("VID_climb.mp4")
        BottomVideoTimeHolderBinding.bind(activity.findViewById(R.id.bottom_video_time_holder)).apply {
            listOf(videoControls, videoPlaybackSpeed, videoPrevFile, videoTogglePlayPause, videoNextFile, videoToggleMute).forEach { it.beVisible() }
            videoPlaybackSpeed.text = "1.25x"
        }
        shoot(file, activity)
    }

    @Test fun videoPlaying() = playing("video_playing")

    @Test
    @Config(qualifiers = SMALL, fontScale = 1.3f)
    fun smallVideo() = playing("small_video")

    @Test
    @Config(qualifiers = SMALL, fontScale = 1.3f)
    fun smallEditor() = shoot("small_editor", editor())

    @Test
    @Config(qualifiers = SMALL, fontScale = 1.3f)
    fun smallFolders() = shoot("small_folders", main())

    @Test
    fun videoPlayer() {
        val intent = Intent(context, VideoPlayerActivity::class.java).setData(Uri.fromFile(File(SamplePhotos.file("VID_climb.mp4"))))
        shoot("video_player", open(VideoPlayerActivity::class.java, intent))
    }

    @Test
    fun wallpaper() {
        val intent = Intent(context, SetWallpaperActivity::class.java).setData(Uri.fromFile(File(SamplePhotos.file("Sunset.jpg"))))
        shoot("wallpaper", open(SetWallpaperActivity::class.java, intent))
    }

    @Test
    fun excludedFolders() {
        context.config.addExcludedFolders(setOf(SamplePhotos.folder("Screenshots"), SamplePhotos.folder("Recipes")))
        shoot("excluded_folders", open(ExcludedFoldersActivity::class.java))
    }

    @Test fun excludedFoldersNone() = shoot("excluded_folders_none", open(ExcludedFoldersActivity::class.java))

    @Test
    fun widgetConfig() {
        main() // The list of folders, which it only reads.
        val intent = Intent(context, WidgetConfigureActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 1)
        shoot("widget_config", open(WidgetConfigureActivity::class.java, intent))
    }

    companion object {
        /** A small phone in Portuguese, whose words are longer; with large text. */
        private const val SMALL = "pt-rBR-w320dp-h600dp-xhdpi"

        /** Two of the four looks: these screens are made of the same parts as those of the other tests. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "dark={0} corner={1}")
        fun cases() = listOf(arrayOf<Any>(false, 24), arrayOf<Any>(true, 0))
    }
}
