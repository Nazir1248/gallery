package com.simplemobiletools.gallery.pro.activities

import android.app.AlertDialog
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import com.simplemobiletools.commons.extensions.beGone
import com.simplemobiletools.commons.extensions.beVisible
import com.simplemobiletools.commons.extensions.isVisible
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.gallery.pro.databinding.ActivitySetWallpaperBinding
import com.simplemobiletools.gallery.pro.helpers.PATH
import java.io.File
import java.io.IOException


class SetWallpaperActivity : SimpleActivity() {

    private lateinit var binding: ActivitySetWallpaperBinding
    private var imageFile: File? = null

    companion object {
        var imageBitmap: Bitmap? = null
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetWallpaperBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )

//        val imageUriString = intent.getStringExtra(PATH)
//        if (imageUriString != null) {
//            val uri = Uri.parse(imageUriString)
//            imageFile = File(uri.path ?: "")
//
//            val inputStream = contentResolver.openInputStream(uri) ?: imageFile!!.inputStream()
//            imageBitmap = BitmapFactory.decodeStream(inputStream)
//            binding.ivImage.setImageBitmap(imageBitmap)
//            inputStream.close()
//
//            // imageFile?.delete()
//        }

        if(imageBitmap != null){
            binding.ivImage.setImageBitmap(imageBitmap)
        }

        binding.tvSetWallpaper.setOnClickListener {
            showWallpaperOptionsDialog()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                imageBitmap = null
                finish()
            }
        })
    }

    private fun showWallpaperOptionsDialog() {
        val options = arrayOf("Home screen", "Lock screen", "Home screen and lock screen")
        AlertDialog.Builder(this)
            .setTitle("Set wallpaper")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> setWallpaper(WallpaperType.HOME)
                    1 -> setWallpaper(WallpaperType.LOCK)
                    2 -> setWallpaper(WallpaperType.BOTH)
                }
            }
            .show()
    }

    private enum class WallpaperType {
        HOME, LOCK, BOTH
    }

    private fun setWallpaper(type: WallpaperType) {
        imageBitmap?.let { bitmap ->
            ensureBackgroundThread {
                try {
                    runOnUiThread {
                        binding.clProgressBar.beVisible()
                    }
                    val wallpaperManager = WallpaperManager.getInstance(this)

                    when (type) {
                        WallpaperType.HOME -> {
                            wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                        }
                        WallpaperType.LOCK -> {
                            wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                        }
                        WallpaperType.BOTH -> {
                            wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                        }
                    }

                    runOnUiThread {
                        binding.clProgressBar.beGone()
                    }

                    imageBitmap = null
                    setResult(RESULT_OK)
                    finish()
                } catch (e: IOException) {
                    runOnUiThread {
                        binding.clProgressBar.beGone()
                        Toast.makeText(this@SetWallpaperActivity, "Failed to set wallpaper", Toast.LENGTH_SHORT).show()
                    }
                    e.printStackTrace()
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val keyEvent = event as KeyEvent
        if(binding.clProgressBar.isVisible()){
            return false
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
            onBackPressedDispatcher.onBackPressed()
            return false
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_SOFT_LEFT) {
            binding.tvSetWallpaper.performClick()
            return false
        }
        return false
    }
}
