package local.gallery.android

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import org.fossify.gallery.activities.MediaActivity
import org.fossify.gallery.activities.SplashActivity
import org.fossify.gallery.activities.ViewPagerActivity
import org.fossify.gallery.helpers.DIRECTORY
import org.fossify.gallery.helpers.PATH
import java.io.File

/**
 * Where Escale opens the gallery, as in the other apps it works with: at the file or folder in `path`, or at the
 * start. The pages ask for a locked folder's password themselves.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("path")?.takeIf { intent.action == ACTION_OPEN && File(it).exists() }
        startActivity(
            when {
                path == null -> Intent(this, SplashActivity::class.java)
                File(path).isDirectory -> Intent(this, MediaActivity::class.java).putExtra(DIRECTORY, path)
                else -> Intent(this, ViewPagerActivity::class.java).putExtra(PATH, path)
            }
        )
        finish()
    }

    private companion object {
        const val ACTION_OPEN = "local.gallery.action.OPEN"
    }
}
