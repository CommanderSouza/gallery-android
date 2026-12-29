// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import android.app.WallpaperManager
import com.zomato.photofilters.imageprocessors.NativeImageProcessor
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowWallpaperManager

/** The editor's filters without their native library: the curves do their work, the rest leaves the photo as it is. */
@Suppress("unused", "UNUSED_PARAMETER")
@Implements(NativeImageProcessor::class)
class ShadowFilters {
    @Implementation
    fun applyRGBCurve(pixels: IntArray, rgb: IntArray, width: Int, height: Int) = applyChannelCurves(pixels, rgb, rgb, rgb, width, height)

    @Implementation
    fun applyChannelCurves(pixels: IntArray, red: IntArray, green: IntArray, blue: IntArray, width: Int, height: Int): IntArray {
        for (i in pixels.indices) {
            val p = pixels[i]
            pixels[i] = p and 0xFF000000.toInt() or (red[p shr 16 and 0xFF] shl 16) or (green[p shr 8 and 0xFF] shl 8) or blue[p and 0xFF]
        }
        return pixels
    }

    @Implementation
    fun doBrightness(pixels: IntArray, value: Int, width: Int, height: Int) = pixels

    @Implementation
    fun doContrast(pixels: IntArray, value: Float, width: Int, height: Int) = pixels

    @Implementation
    fun doColorOverlay(pixels: IntArray, depth: Int, red: Float, green: Float, blue: Float, width: Int, height: Int) = pixels

    @Implementation
    fun doSaturation(pixels: IntArray, level: Float, width: Int, height: Int) = pixels
}

/** The crop view asks the graphics card how large a photo may be, and there is none here. */
@Suppress("unused")
@Implements(className = "com.canhub.cropper.BitmapUtils")
class ShadowCrop {
    @Implementation
    fun getMaxTextureSize() = 4096
}

/** The size that a wallpaper should have comes from the system, which leaves it out here. */
@Suppress("unused")
@Implements(WallpaperManager::class)
class ShadowWallpaper : ShadowWallpaperManager() {
    @Implementation
    fun getDesiredMinimumWidth() = 1080

    @Implementation
    fun getDesiredMinimumHeight() = 2400
}
