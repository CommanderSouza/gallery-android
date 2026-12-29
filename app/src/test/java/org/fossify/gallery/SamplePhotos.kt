// SPDX-License-Identifier: GPL-3.0-or-later
package org.fossify.gallery

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.provider.BaseColumns
import android.provider.MediaStore.MediaColumns
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/** Made-up photos on the phone's storage, and Android's media store that knows them. */
object SamplePhotos {
    private class Look(val sky: Int, val glow: Int, val sun: Int, val far: Int, val near: Int)

    private val looks = listOf(
        Look(0xFF7FB6DE.toInt(), 0xFFD8ECF7.toInt(), 0xFFFFE08A.toInt(), 0xFF7FA06B.toInt(), 0xFF3F6B4A.toInt()),
        Look(0xFF5B4B8A.toInt(), 0xFFF2A65A.toInt(), 0xFFFFD6A0.toInt(), 0xFF6B4E71.toInt(), 0xFF2E2A45.toInt()),
        Look(0xFFBFD4DC.toInt(), 0xFFF4F1EA.toInt(), 0xFFFFFFFF.toInt(), 0xFF9FB3B8.toInt(), 0xFF5D737A.toInt()),
        Look(0xFF2B5F8C.toInt(), 0xFF8FC7D9.toInt(), 0xFFFFF2C2.toInt(), 0xFFD9B98A.toInt(), 0xFFA97E4F.toInt()),
        Look(0xFFE58B73.toInt(), 0xFFFBD9B5.toInt(), 0xFFFFF0DA.toInt(), 0xFFB65F57.toInt(), 0xFF6E3440.toInt()),
        Look(0xFF1D2B4A.toInt(), 0xFF415C87.toInt(), 0xFFE9EEF7.toInt(), 0xFF2A3E5F.toInt(), 0xFF10192C.toInt()),
    )

    /** Folder to file names; the first is the newest. */
    private val folders = linkedMapOf(
        "DCIM/Camera" to listOf(
            "Morning at the lake.jpg", "VID_climb.mp4", "The view from the top.jpg", "Waving.gif", "Coffee.jpg", "Tent.jpg",
            "Old bridge.jpg", "Sunset.jpg", "Night walk.jpg", "Fog.jpg", "Beach.jpg", "Garden.jpg", "Road.jpg", "VID_rain.mp4", "Field.jpg",
        ),
        "Pictures/Screenshots" to listOf("Screenshot 1.png", "Screenshot 2.png", "Screenshot 3.png"),
        "Pictures/Climbing on Saturdays" to listOf("Wall.jpg", "Rope.jpg", "Summit.jpg", "Hut.jpg"),
        "Pictures/Recipes" to listOf("Bread.jpg", "Soup.jpg"),
        "Pictures/House" to listOf("Kitchen.jpg", "Balcony.jpg", "Stairs.jpg", "Window.jpg", "Door.jpg"),
        "Movies/Birthdays" to listOf("VID_cake.mp4", "Candles.jpg"),
    )

    private val root: File get() = Environment.getExternalStorageDirectory()
    private val taken = LinkedHashMap<String, Long>()

    fun folder(name: String) = File(root, folders.keys.first { it.endsWith(name) }).absolutePath
    fun file(name: String) = taken.keys.first { it.endsWith("/$name") }

    /** Puts them on the storage; with [none], a phone without photos. Call it before the activity is made. */
    fun use(context: Context, none: Boolean = false) {
        taken.clear()
        root.deleteRecursively()
        root.mkdirs()
        val day = LocalDate.of(2026, 12, 20).atTime(16, 20).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (!none) folders.entries.forEachIndexed { f, (folder, files) ->
            val directory = File(root, folder).apply { mkdirs() }
            files.forEachIndexed { i, name ->
                val file = File(directory, name)
                val tall = i % 4 == 2
                file.outputStream().use {
                    // A video's picture is read as Glide would read a photo's: by its bytes, not its name.
                    picture(if (tall) 600 else 800, if (tall) 800 else 600, f * 2 + i).compress(Bitmap.CompressFormat.JPEG, 90, it)
                }
                // Five a day, so that the long list has several days.
                val time = day - f * 3 * DAY - i / 5 * DAY - i * 60_000L
                file.setLastModified(time)
                taken[file.absolutePath] = time
            }
        }
        val info = ProviderInfo().apply { authority = "media"; packageName = "com.android.providers.media"; name = "Media"; exported = true }
        shadowOf(context.packageManager).addOrUpdateProvider(info)
        Robolectric.buildContentProvider(Store::class.java).create(info)
    }

    /** A sun over hills, in one of a few lights. */
    fun picture(width: Int, height: Int, n: Int): Bitmap {
        val look = looks[n % looks.size]
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val w = width.toFloat()
        val h = height.toFloat()
        Canvas(bitmap).apply {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(0f, 0f, 0f, h * 0.7f, look.sky, look.glow, Shader.TileMode.CLAMP)
            drawRect(0f, 0f, w, h, paint)
            paint.shader = null
            drawCircle(w * (0.25f + n % 3 * 0.25f), h * 0.32f, w * 0.08f, paint.apply { color = look.sun })
            drawCircle(w * (0.1f + n % 4 * 0.2f), h * 1.15f, w * 0.65f, paint.apply { color = look.far })
            drawCircle(w * (0.95f - n % 5 * 0.12f), h * 1.3f, w * 0.7f, paint.apply { color = look.near })
        }
        return bitmap
    }

    private const val DAY = 24 * 60 * 60 * 1000L

    class Store : ContentProvider() {
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, order: String?): Cursor {
            val columns = projection ?: arrayOf(BaseColumns._ID, MediaColumns.DATA)
            val cursor = MatrixCursor(columns)
            val prefixes = args.orEmpty().filter { it.startsWith("/") }.map { it.removeSuffix("%") }
            taken.entries.forEachIndexed { i, (path, time) ->
                if (prefixes.isNotEmpty() && prefixes.none(path::startsWith)) return@forEachIndexed
                cursor.addRow(columns.map { value(it, path, time, i) })
            }
            return cursor
        }

        private fun value(column: String, path: String, time: Long, id: Int): Any? = when (column) {
            BaseColumns._ID -> id + 1L
            MediaColumns.DATA -> path
            MediaColumns.DISPLAY_NAME -> path.substringAfterLast('/')
            MediaColumns.DATE_MODIFIED, MediaColumns.DATE_ADDED -> time / 1000
            MediaColumns.DATE_TAKEN -> time
            MediaColumns.SIZE -> File(path).length()
            MediaColumns.DURATION -> if (path.endsWith(".mp4")) 83_000L + id * 7_000 else 0L
            else -> null
        }

        override fun query(uri: Uri, projection: Array<out String>?, queryArgs: Bundle?, signal: CancellationSignal?) =
            query(uri, projection, null, null, null)

        override fun onCreate() = true
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<out String>?) = 0
    }
}
