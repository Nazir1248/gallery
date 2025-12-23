package com.simplemobiletools.gallery.pro

import android.app.Application
import android.content.Context
import androidx.multidex.MultiDex
import com.simplemobiletools.commons.helpers.isNougatPlus
import com.simplemobiletools.gallery.pro.jobs.NewPhotoFetcher
import com.squareup.picasso.Downloader
import com.squareup.picasso.Picasso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response

class App : Application() {

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        MultiDex.install(this)
    }
    override fun onCreate() {
        super.onCreate()

        Picasso.setSingletonInstance(Picasso.Builder(this).downloader(object : Downloader {
            override fun load(request: Request) = Response.Builder().build()

            override fun shutdown() {}
        }).build())

        CoroutineScope(Dispatchers.IO).launch {
            startNewPhotoFetcher()
        }
    }

    private fun startNewPhotoFetcher() {
        if (isNougatPlus()) {
            val photoFetcher = NewPhotoFetcher()
            if (!photoFetcher.isScheduled(applicationContext)) {
                photoFetcher.scheduleJob(applicationContext)
            }
        }
    }
}
