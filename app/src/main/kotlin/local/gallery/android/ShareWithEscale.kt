package local.gallery.android

import android.content.ContentUris
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import android.util.Size
import local.escale.integration.EscaleProvider
import org.fossify.commons.extensions.getParentPath
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.helpers.APP_PASSWORD_PROTECTION
import org.fossify.commons.helpers.PROTECTED_FOLDER_TYPE
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.getPermissionToRequest
import org.fossify.gallery.extensions.shouldFolderBeVisible
import org.fossify.gallery.helpers.EXCLUDED_FOLDERS
import org.fossify.gallery.helpers.INCLUDED_FOLDERS

/**
 * What Escale's search and its widget of recent photos can ask here:
 *
 * - `recent`, with a `limit`: the newest photos and videos.
 * - `search`, with the words in arg and a `limit`: those with the words in their names, and folders the same way.
 * - `thumbnail`, with an id in arg and a `size` in pixels: a small picture of it.
 *
 * Folders that are hidden, excluded or locked are left out of all three. With a lock on the whole app, `locked`
 * is true and nothing is shared.
 */
class ShareWithEscale : EscaleProvider() {
    private class Item(val id: String, val path: String, val name: String, val video: Boolean, val added: Long)
    private class Folder(val path: String, val name: String, val cover: String) {
        var count = 0
    }

    override fun answer(context: Context, method: String, arg: String?, extras: Bundle?): Bundle? {
        val limit = extras?.getInt("limit", 10) ?: 10
        return when (method) {
            "recent" -> share(context) { photos(context, emptyList(), limit) }
            "search" -> share(context) {
                val words = arg.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isNotEmpty()) {
                    photos(context, words, limit)
                    folders(context, words)
                }
            }
            "thumbnail" -> share(context) { thumbnail(context, arg?.substringBefore('-')?.toLongOrNull() ?: return@share, extras?.getInt("size") ?: 0) }
            else -> null
        }
    }

    private fun share(context: Context, fill: Bundle.() -> Unit) = Bundle().apply {
        val ready = context.hasPermission(getPermissionToRequest())
        val locked = context.config.isAppPasswordProtectionOn
        putBoolean("ready", ready)
        putBoolean("locked", locked)
        if (ready && !locked) fill()
    }

    private fun Bundle.photos(context: Context, words: List<String>, limit: Int) {
        val found = mutableListOf<Item>()
        val shared = Shared(context)
        media(context, FileColumns.DISPLAY_NAME, words) { c ->
            val item = Item(c.id(), c.getString(1), c.getString(2).orEmpty(), c.isVideo(), c.getLong(5) * 1000)
            if (item.path.getParentPath() in shared) found += item
            found.size < limit
        }
        putStringArray("ids", found.map { it.id }.toTypedArray())
        putStringArray("paths", found.map { it.path }.toTypedArray())
        putStringArray("names", found.map { it.name }.toTypedArray())
        putBooleanArray("videos", found.map { it.video }.toBooleanArray())
        putLongArray("added", found.map { it.added }.toLongArray())
    }

    private fun Bundle.folders(context: Context, words: List<String>) {
        val found = linkedMapOf<String, Folder>()
        val shared = Shared(context)
        media(context, FileColumns.BUCKET_DISPLAY_NAME, words) { c ->
            val path = c.getString(1).getParentPath()
            if (path in shared) found.getOrPut(path) { Folder(path, c.getString(4).orEmpty(), c.id()) }.count++
            true
        }
        val top = found.values.sortedByDescending { it.name.startsWith(words.first(), true) }.take(FOLDERS)
        putStringArray("folderPaths", top.map { it.path }.toTypedArray())
        putStringArray("folderNames", top.map { it.name }.toTypedArray())
        putStringArray("folderCovers", top.map { it.cover }.toTypedArray())
        putIntArray("folderCounts", top.map { it.count }.toIntArray())
    }

    private fun Bundle.thumbnail(context: Context, id: Long, size: Int) {
        media(context, null, emptyList(), id) { c ->
            if (c.getString(1).getParentPath() in Shared(context)) {
                val table = if (c.isVideo()) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                val side = size.coerceIn(32, 512)
                // A file that is broken or gone has no picture, and Escale draws an icon for it
                val picture = runCatching { context.contentResolver.loadThumbnail(ContentUris.withAppendedId(table, id), Size(side, side), null) }
                putParcelable("thumbnail", picture.getOrNull())
            }
            false
        }
    }

    /** Photos and videos with all [words] in [column], newest first, until [each] returns false. */
    private fun media(context: Context, column: String?, words: List<String>, id: Long? = null, each: (Cursor) -> Boolean) {
        val where = mutableListOf("${FileColumns.MEDIA_TYPE} IN (${FileColumns.MEDIA_TYPE_IMAGE}, ${FileColumns.MEDIA_TYPE_VIDEO})")
        val args = mutableListOf<String>()
        for (word in words) {
            where += "$column LIKE ? ESCAPE '\\'"
            args += "%" + word.replace(Regex("[\\\\%_]")) { "\\" + it.value } + "%"
        }
        if (id != null) {
            where += "${FileColumns._ID} = ?"
            args += id.toString()
        }
        val columns = arrayOf(
            FileColumns._ID, FileColumns.DATA, FileColumns.DISPLAY_NAME, FileColumns.MEDIA_TYPE, FileColumns.BUCKET_DISPLAY_NAME, FileColumns.DATE_ADDED,
            FileColumns.DATE_MODIFIED,
        )
        context.contentResolver.query(
            MediaStore.Files.getContentUri("external"), columns, where.joinToString(" AND "), args.toTypedArray(),
            "${FileColumns.DATE_ADDED} DESC, ${FileColumns._ID} DESC",
        )?.use { while (it.moveToNext()) if (it.getString(1) != null && !each(it)) break }
    }

    /** Android's number for the file and when it changed, so that a picture kept for the id is never an old one. */
    private fun Cursor.id() = "${getLong(0)}-${getLong(6)}"

    private fun Cursor.isVideo() = getInt(3) == FileColumns.MEDIA_TYPE_VIDEO

    /** The folders that may be shared, each looked at once. */
    private class Shared(context: Context) {
        private val config = context.config
        private val excluded = config.excludedFolders
        private val included = config.includedFolders
        private val known = HashMap<String, Boolean>()
        private val noMedia = HashMap<String, Boolean>()

        operator fun contains(folder: String) = known.getOrPut(folder) {
            !config.isFolderProtected(folder) && "/." !in folder &&
                folder.shouldFolderBeVisible(excluded, included, false, noMedia) { path, has -> noMedia[path] = has }
        }
    }

    companion object {
        private const val FOLDERS = 3

        /** Kept here, as the preferences hold on to it only weakly. */
        private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

        /** Has Escale ask again when a folder or the app is locked, or a folder is excluded or included. */
        fun follow(context: Context) {
            listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == null || key in setOf(EXCLUDED_FOLDERS, INCLUDED_FOLDERS, APP_PASSWORD_PROTECTION) || key.startsWith(PROTECTED_FOLDER_TYPE)) changed(context)
            }.also { context.getSharedPrefs().registerOnSharedPreferenceChangeListener(it) }
        }
    }
}
