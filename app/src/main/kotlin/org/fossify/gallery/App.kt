package org.fossify.gallery

import android.content.res.Configuration
import com.github.ajalt.reprint.core.Reprint
import com.squareup.picasso.Downloader
import com.squareup.picasso.Picasso
import local.gallery.android.ShareWithEscale
import okhttp3.Request
import okhttp3.Response
import org.fossify.commons.FossifyApp
import org.fossify.commons.escale.EscaleLookReceiver
import org.fossify.gallery.helpers.MyWidgetProvider

class App : FossifyApp(), EscaleLookReceiver.Listener {

    override val isAppLockFeatureAvailable = true

    override fun onCreate() {
        super.onCreate()
        Reprint.initialize(this)
        ShareWithEscale.follow(this)
        Picasso.setSingletonInstance(Picasso.Builder(this).downloader(object : Downloader {
            override fun load(request: Request) = Response.Builder().build()

            override fun shutdown() {}
        }).build())
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        MyWidgetProvider.updateAll(this)
    }

    override fun onEscaleLookChanged() = MyWidgetProvider.updateAll(this)
}
