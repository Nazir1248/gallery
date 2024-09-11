package com.simplemobiletools.gallery.pro

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.multidex.MultiDex
import com.github.ajalt.reprint.core.Reprint
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.simplemobiletools.commons.extensions.checkUseEnglish
import com.simplemobiletools.gallery.pro.activities.MediaActivity
import com.simplemobiletools.gallery.pro.models.Medium
import com.simplemobiletools.gallery.pro.models.ThumbnailItem
import com.squareup.picasso.Downloader
import com.squareup.picasso.Picasso
import okhttp3.Request
import okhttp3.Response

class App : Application() {

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        MultiDex.install(this)
    }
    override fun onCreate() {
        super.onCreate()
        checkUseEnglish()
//        Reprint.initialize(this)
        Picasso.setSingletonInstance(Picasso.Builder(this).downloader(object : Downloader {
            override fun load(request: Request) = Response.Builder().build()

            override fun shutdown() {}
        }).build())

        val fromFile = readJsonFromFile1(this)
        if(fromFile != null){
            val gson = Gson()
            val type = object : TypeToken<List<Medium>>() {}.type
            MediaActivity.mMedia = gson.fromJson<List<Medium>>(fromFile, type) as ArrayList<ThumbnailItem>
            Log.e("App : ", "done")
        }
    }

    private fun readJsonFromFile1(context: Context): String? {
        return try {
            context.openFileInput("myData1.json").use { inputStream ->
                inputStream.bufferedReader().use { reader ->
                    reader.readText()
                }
            }
        } catch (e: Exception) {
            null // Handle file not found or other exceptions
        }
    }
}
