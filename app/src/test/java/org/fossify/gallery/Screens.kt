// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.net.Uri
import android.os.Binder
import android.os.Looper
import android.os.Process
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.request.RequestOptions
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.squareup.picasso.Picasso
import org.fossify.commons.helpers.REAL_FILE_PATH
import org.fossify.gallery.activities.EditActivity
import org.fossify.gallery.activities.MainActivity
import org.fossify.gallery.activities.MediaActivity
import org.fossify.gallery.activities.ViewPagerActivity
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.helpers.DIRECTORY
import org.fossify.gallery.helpers.PATH
import org.junit.After
import org.junit.Before
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowEnvironment
import java.io.File
import java.time.Duration

/**
 * Screens drawn on the JVM with the photos of [SamplePhotos], in light and dark and with Escale's
 * square and round corners. `gradle :app:recordRoborazziDebug` redraws src/test/screenshots.
 */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36], qualifiers = "w400dp-h800dp-xhdpi",
    shadows = [ShadowFilters::class, ShadowCrop::class, ShadowWallpaper::class],
    // What loads native libraries, which do not exist here: Robolectric leaves that out of the classes it changes.
    instrumentedPackages = [
        "com.zomato.photofilters", "com.canhub.cropper", "com.bumptech.glide.integration.webp", "com.awxkee.jxlcoder", "org.aomedia.avif", "com.github.penfeizhou.animation",
        "pl.droidsonroids.gif", "org.fossify.gallery.activities",
    ],
)
abstract class Screens(private val dark: Boolean, private val corner: Int) {
    protected val context: Context get() = ApplicationProvider.getApplicationContext()
    private val name = (if (dark) "dark" else "light") + "_r$corner"

    @Before
    fun setUp() {
        if (dark) RuntimeEnvironment.setQualifiers("+night")
        val app = shadowOf(context as Application)
        app.grantPermissions(
            Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.ACCESS_MEDIA_LOCATION, Manifest.permission.POST_NOTIFICATIONS,
        )
        SampleLook.use(context, corner)
        ShadowEnvironment.addExternalDir("sdcard")
        val packages = shadowOf(context.packageManager)
        setOf(Process.myUid(), Binder.getCallingUid()).forEach { packages.setPackagesForUid(it, context.packageName) }
        // The permission for all files, as the app asks for it.
        shadowOf(context.getSystemService(AppOpsManager::class.java))
            .setMode(MANAGE_EXTERNAL_STORAGE, Binder.getCallingUid(), context.packageName, AppOpsManager.MODE_ALLOWED)
        // Bitmaps in graphics memory do not exist here.
        Glide.init(context, GlideBuilder().setDefaultRequestOptions(RequestOptions().disallowHardwareConfig()))
        SamplePhotos.use(context)
    }

    /** What outlives a test: the database, the list of photos and Picasso, which the app sets at start. */
    @After
    fun tearDown() {
        GalleryDatabase.destroyInstance()
        MediaActivity.mMedia.clear()
        Picasso::class.java.getDeclaredField("singleton").apply { isAccessible = true }.set(null, null)
    }

    protected fun <T : Activity> open(type: Class<T>, intent: Intent = Intent(context, type)): T =
        Robolectric.buildActivity(type, intent).setup().get().also { settle() }

    protected fun main() = open(MainActivity::class.java)

    protected fun media(folder: String = "Camera") =
        open(MediaActivity::class.java, Intent(context, MediaActivity::class.java).putExtra(DIRECTORY, SamplePhotos.folder(folder)))

    protected fun viewer(file: String) =
        open(ViewPagerActivity::class.java, Intent(context, ViewPagerActivity::class.java).putExtra(PATH, SamplePhotos.file(file)))

    protected fun editor(): EditActivity {
        val file = SamplePhotos.file("Sunset.jpg")
        return open(EditActivity::class.java, Intent(context, EditActivity::class.java).setData(Uri.fromFile(File(file))).putExtra(REAL_FILE_PATH, file))
    }

    protected fun settle() = repeat(30) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100)); Thread.sleep(30) }

    /** The lists fade their rows in; a picture taken at once would show none. */
    private fun still(v: View) {
        v.clearAnimation()
        if (v is ViewGroup) {
            v.layoutAnimation = null
            for (i in 0 until v.childCount) still(v.getChildAt(i))
        }
    }

    /** Photos fade in from the first time that they are drawn, so that happens before the picture. */
    private fun draw(v: View) {
        v.draw(Canvas(createBitmap(v.width, v.height)))
        settle()
    }

    protected fun shoot(file: String, activity: Activity) {
        settle()
        // Lists filled after the first layout need one more pass.
        activity.window.decorView.requestLayout()
        settle()
        still(activity.window.decorView)
        draw(activity.window.decorView)
        activity.window.decorView.captureRoboImage(path(file), roborazziOptions = SMALLER)
    }

    /** A dialog lies in a window of its own, which only a picture of the whole screen has. */
    @OptIn(ExperimentalRoborazziApi::class)
    protected fun shootScreen(file: String) {
        settle()
        WindowInspector.getGlobalWindowViews().forEach { still(it); draw(it) }
        captureScreenRoboImage(path(file), roborazziOptions = SMALLER)
    }

    private fun path(file: String) = "src/test/screenshots/${file}_$name.png"

    companion object {
        private const val MANAGE_EXTERNAL_STORAGE = 92

        /** One pixel for each dp keeps the repository small, and still shows what is off. */
        private val SMALLER by lazy { RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)) }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "dark={0} corner={1}")
        fun cases() = listOf(arrayOf<Any>(false, 0), arrayOf<Any>(false, 24), arrayOf<Any>(true, 0), arrayOf<Any>(true, 24))
    }
}
