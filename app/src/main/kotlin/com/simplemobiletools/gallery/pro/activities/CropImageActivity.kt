package com.simplemobiletools.gallery.pro.activities

import android.app.Activity
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore.MediaColumns
import android.util.DisplayMetrics
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.common.math.IntMath.gcd
import com.simplemobiletools.commons.extensions.beGone
import com.simplemobiletools.commons.extensions.beVisible
import com.simplemobiletools.commons.extensions.isVisible
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.activities.SetWallpaperActivity.WallpaperType
import com.simplemobiletools.gallery.pro.databinding.ActivityCropImageBinding
import com.simplemobiletools.gallery.pro.extensions.getFileUriNew
import com.simplemobiletools.gallery.pro.extensions.getNavigationBarHeight
import com.simplemobiletools.gallery.pro.extensions.getStatusBarHeight
import com.simplemobiletools.gallery.pro.extensions.handleMediaManagementPrompt
import com.simplemobiletools.gallery.pro.extensions.isOnSdCard
import com.simplemobiletools.gallery.pro.helpers.IS_FOR_SET_WALLPAPER
import com.simplemobiletools.gallery.pro.helpers.MEDIUM
import com.simplemobiletools.gallery.pro.models.Medium
import java.io.File
import java.io.FileOutputStream
import java.io.IOException


class CropImageActivity : SimpleActivity() {

    private lateinit var binding: ActivityCropImageBinding
    private lateinit var mMedium: Medium
    private var saveAsCopy = false
    private var isForSetWallpaper = false
    private lateinit var originalFile: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCropImageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.llMorePopup.beGone()

        isForSetWallpaper = intent.getBooleanExtra(IS_FOR_SET_WALLPAPER,false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mMedium = intent.getSerializableExtra(MEDIUM,Medium::class.java)!!
        }else{
            @Suppress("DEPRECATION")
            mMedium = (intent.getSerializableExtra(MEDIUM) as Medium?)!!
        }

        val file = File(mMedium.path)
        originalFile = file
        Log.e("CropImageActivity: ",file.toString() + "")

        val uri = Uri.fromFile(file)

        Log.e("CropImageActivity: ",uri.toString())

        if(isForSetWallpaper){
            val displayMetrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(displayMetrics)
            val screenWidth = displayMetrics.widthPixels
            val screenHeight = displayMetrics.heightPixels
            val gcdValue = gcd(screenWidth, screenHeight)
            val aspectX = screenWidth / gcdValue
            val aspectY = screenHeight / gcdValue

            binding.cropImageView.setFixedAspectRatio(true)
            binding.cropImageView.setAspectRatio(aspectX,aspectY)
        }

        binding.cropImageView.setImageUriAsync(uri)

        binding.tvZoomOut.setOnClickListener {
            binding.cropImageView.zoomOut()
        }

        binding.tvZoomIn.setOnClickListener {
            binding.cropImageView.zoomIn()
        }

        binding.llCancel.setOnClickListener {
            closeMorePopup()

            onBackPressedDispatcher.onBackPressed()
        }

        binding.llSave.setOnClickListener {
            handleMediaManagementPrompt {
                closeMorePopup()

                ensureBackgroundThread {
                    saveAsCopy = false
                    saveImage()
                }
            }
        }

        binding.clMore.setOnClickListener {
            if (binding.llMorePopup.isVisible()) {
                binding.llMorePopup.beGone()
            } else {

                handleMoreMenuForWallpaper()

                binding.llMorePopup.beVisible()
                if(isForSetWallpaper){
                    binding.llSetWallpaper.isFocusable = true
                }else{
                    binding.llSave.isFocusable = true
                }
                binding.menuFocusTop.isFocusableInTouchMode = true
                binding.menuFocusTop.isFocusable = true
                binding.menuFocusTop.requestFocus()
                binding.menuFocusTop.isFocusableInTouchMode = false
            }
        }

        binding.llSaveAsCopy.setOnClickListener {
            handleMediaManagementPrompt {
                closeMorePopup()

                ensureBackgroundThread {
                    saveAsCopy = true
                    saveImage()
                }
            }
        }

//        binding.llSetWallpaper.setOnClickListener {
//            handleMediaManagementPrompt {
//                closeMorePopup()
//
//                SetWallpaperActivity.imageBitmap = binding.cropImageView.getCroppedImage()
//                Intent(this@CropImageActivity, SetWallpaperActivity::class.java).apply {
//                    activityLauncher.launch(this)
//                }
//
//            }
//        }

        binding.llSetWallpaper.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN &&
                (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) {
                closeMorePopup()

                addFitWindows()

                binding.relSWMenu.beVisible()
                binding.llHomeLockScreen.isFocusableInTouchMode = true
                binding.llHomeLockScreen.isFocusable = true
                binding.llHomeLockScreen.requestFocus()
                binding.llHomeLockScreen.isFocusableInTouchMode = false

                true
            } else {
                false
            }
        }

        binding.llSetWallpaper.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                closeMorePopup()

                addFitWindows()

                binding.relSWMenu.beVisible()
                binding.llHomeLockScreen.isFocusable = true
                binding.llSWMenuFocusTop.isFocusableInTouchMode = true
                binding.llSWMenuFocusTop.isFocusable = true
                binding.llSWMenuFocusTop.requestFocus()
                binding.llSWMenuFocusTop.isFocusableInTouchMode = false

            }
            return@setOnTouchListener false
        }

        binding.llHomeLockScreen.setOnClickListener {
            handleMediaManagementPrompt {
                closeSetWallpaperPopup()

                SetWallpaperActivity.imageBitmap = binding.cropImageView.getCroppedImage()
                SetWallpaperActivity.wallpaperType = WallpaperType.BOTH
//                Intent(this@CropImageActivity, SetWallpaperActivity::class.java).apply {
//                    activityLauncher.launch(this)
//                }
                setWallpaper(SetWallpaperActivity.wallpaperType)

            }
        }

        binding.llHomeScreen.setOnClickListener {
            handleMediaManagementPrompt {
                closeSetWallpaperPopup()

                SetWallpaperActivity.imageBitmap = binding.cropImageView.getCroppedImage()
                SetWallpaperActivity.wallpaperType = WallpaperType.HOME
//                Intent(this@CropImageActivity, SetWallpaperActivity::class.java).apply {
//                    activityLauncher.launch(this)
//                }
                setWallpaper(SetWallpaperActivity.wallpaperType)

            }
        }

        binding.llLockScreen.setOnClickListener {
            handleMediaManagementPrompt {
                closeSetWallpaperPopup()

                SetWallpaperActivity.imageBitmap = binding.cropImageView.getCroppedImage()
                SetWallpaperActivity.wallpaperType = WallpaperType.LOCK
//                Intent(this@CropImageActivity, SetWallpaperActivity::class.java).apply {
//                    activityLauncher.launch(this)
//                }
                setWallpaper(SetWallpaperActivity.wallpaperType)

            }
        }

        binding.llSWMenuBack.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeSetWallpaperPopup()
            }
            return@setOnTouchListener false
        }

        binding.llBackMenu.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeMorePopup()
            }
            return@setOnTouchListener false
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if(binding.llMorePopup.isVisible()){
                    closeMorePopup()
                }else if(binding.relSWMenu.isVisible()){
                    closeSetWallpaperPopup()
                }else{
                    if(binding.clProgressBar.isVisible()){
                        return
                    }
                    finish()
                }
            }
        })
    }

    private fun refreshWindows(){
//      when show navigation bar for add this line but when once hide navigation and tap anywhere to not working onClickListener so
        val windowInsetsController =
            WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
            view.onApplyWindowInsets(windowInsets)
        }
    }

    @Suppress("DEPRECATION")
    private fun addFitWindows(){
        window.navigationBarColor = Color.TRANSPARENT
        window.statusBarColor = Color.TRANSPARENT

        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding.cropImageView.setPadding(0, getStatusBarHeight(this),0,0)
        binding.clBottomBar.setPadding(0,0,0, getNavigationBarHeight(this))
    }

    private fun removeFitWindow(){

        WindowCompat.setDecorFitsSystemWindows(window, true)
        binding.cropImageView.setPadding(0,0,0,0)
        binding.clBottomBar.setPadding(0,0,0,0)
    }

//    private val activityLauncher = registerForActivityResult(
//        ActivityResultContracts.StartActivityForResult()
//    )
//    { result ->
//        if (result.resultCode == Activity.RESULT_OK) {
//            Toast.makeText(this, "Wallpaper set successfully", Toast.LENGTH_SHORT).show()
//            SetWallpaperActivity.imageBitmap = null
//            onBackPressedDispatcher.onBackPressed()
//        }
//    }

    private fun setWallpaper(type: WallpaperType) {
        SetWallpaperActivity.imageBitmap?.let { bitmap ->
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
                        Toast.makeText(this, "Wallpaper set successfully", Toast.LENGTH_SHORT).show()
                        SetWallpaperActivity.imageBitmap = null
                        onBackPressedDispatcher.onBackPressed()
                    }

                } catch (e: IOException) {
                    runOnUiThread {
                        binding.clProgressBar.beGone()
                        Toast.makeText(this@CropImageActivity, "Failed to set wallpaper", Toast.LENGTH_SHORT).show()
                        SetWallpaperActivity.imageBitmap = null
                    }
                    e.printStackTrace()
                }
            }
        }
    }

    private fun closeSetWallpaperPopup() {
        removeFitWindow()

        binding.relSWMenu.beGone()
    }

    private fun closeMorePopup() {
        binding.llMorePopup.beGone()
    }

    private fun handleMoreMenuForWallpaper(){
        if(isForSetWallpaper){
            binding.llSave.beGone()
            binding.llSaveAsCopy.beGone()
            binding.llSetWallpaper.beVisible()

            binding.menuFocusTop.nextFocusUpId = R.id.menuFocusTop
            binding.menuFocusTop.nextFocusDownId = R.id.llSetWallpaper
        }else{
            binding.llSave.beVisible()
            binding.llSaveAsCopy.beVisible()
            binding.llSetWallpaper.beGone()

            binding.menuFocusTop.nextFocusUpId = R.id.menuFocusTop
            binding.menuFocusTop.nextFocusDownId = R.id.llSave
        }
    }

    @Suppress("DEPRECATION")
    private fun saveImage() {
        try {
            runOnUiThread {
                binding.clProgressBar.beVisible()
            }
            val bitmapToSave = binding.cropImageView.getCroppedImage()
            val outputFile: File = if (saveAsCopy) {
                val parentDir = originalFile.parentFile ?: throw Exception("Invalid file path")
                val originalName = originalFile.nameWithoutExtension
                val extension = originalFile.extension
                var copyFile = File(parentDir, "${originalName}_copy.$extension")

                // Ensure unique filename if _copy already exists
                var index = 1
                while (copyFile.exists()) {
                    copyFile = File(parentDir, "${originalName}_copy$index.$extension")
                    index++
                }

                copyFile
            } else {
                originalFile
            }

            if (bitmapToSave != null) {
                FileOutputStream(outputFile).use {
                    val format = when (originalFile.extension.lowercase()) {
                        "png" -> Bitmap.CompressFormat.PNG
                        "webp" -> Bitmap.CompressFormat.WEBP
                        else -> Bitmap.CompressFormat.JPEG
                    }

                    bitmapToSave.compress(format, 100, it)
                }

                if(saveAsCopy){
                    copyExif(originalFile.absolutePath, outputFile.absolutePath)

                    val newTimestampMillis = System.currentTimeMillis()
                    if (!outputFile.setLastModified(newTimestampMillis)) {
                        println("Warning: Failed to set filesystem last modified time")
                    }

                    if(!isOnSdCard(outputFile.absolutePath)){
                        val uri = getFileUriNew(originalFile.absolutePath)

                        val newTimestamp = outputFile.lastModified() / 1000

                        val values = ContentValues().apply {
                            put(MediaColumns.DATE_MODIFIED, newTimestamp)
                        }
                        if (uri != null) {
                            contentResolver.update(uri, values, null, null)
                        }
                    }
                }
            }

            MediaScannerConnection.scanFile(
                this,
                arrayOf(outputFile.absolutePath),
                null,
                null
            )

            val resultIntent = Intent().apply {
                putExtra("SAVED_IMAGE_PATH", outputFile.absolutePath)
                putExtra("SAVE_AS_COPY", saveAsCopy)
            }
            setResult(RESULT_OK,resultIntent)

            if(!saveAsCopy){
                val broadcastIntent = Intent("com.update.PATH_UPDATED").apply {
                    putExtra("newPath", outputFile.absolutePath)
                    putExtra("originalPath", originalFile.absolutePath)
                    putExtra("isFromSavedImage", true)
                }
                sendBroadcast(broadcastIntent)
            }

            runOnUiThread {
                binding.clProgressBar.beGone()
                Toast.makeText(
                    this,
                    "Image Saved Successfully",
                    Toast.LENGTH_SHORT
                ).show()
            }
            finish()
        } catch (e: Exception) {
            e.printStackTrace()
            runOnUiThread {
                binding.clProgressBar.beGone()
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun copyExif(sourcePath: String, destPath: String) {
        try {
            val sourceExif = androidx.exifinterface.media.ExifInterface(sourcePath)
            val destExif = androidx.exifinterface.media.ExifInterface(destPath)

            val attributes = listOf(
                ExifInterface.TAG_APERTURE_VALUE,
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_EXPOSURE_TIME,
                ExifInterface.TAG_F_NUMBER,
                ExifInterface.TAG_FLASH,
                ExifInterface.TAG_FOCAL_LENGTH,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_GPS_ALTITUDE_REF,
                ExifInterface.TAG_GPS_DATESTAMP,
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_PROCESSING_METHOD,
                ExifInterface.TAG_GPS_TIMESTAMP,
                ExifInterface.TAG_IMAGE_LENGTH,
                ExifInterface.TAG_IMAGE_WIDTH,
                ExifInterface.TAG_ISO_SPEED_RATINGS,
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.TAG_SOFTWARE,
                ExifInterface.TAG_WHITE_BALANCE
            )

            for (attr in attributes) {
                val value = sourceExif.getAttribute(attr)
                if (value != null) {
                    destExif.setAttribute(attr, value)
                }
            }

            destExif.saveAttributes()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStart() {
        super.onStart()
    }

    override fun onResume() {
        super.onResume()

        refreshWindows()
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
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
            if(binding.relSWMenu.isVisible() || binding.llMorePopup.isVisible()){
                return false
            }
            binding.tvZoomOut.performClick()
            return false
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_SOFT_RIGHT) {
            if(binding.relSWMenu.isVisible() || binding.llMorePopup.isVisible()){
                return false
            }
            binding.tvZoomIn.performClick()
            return false
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_MENU) {
            if(binding.relSWMenu.isVisible()){
                return false
            }
            if (binding.llMorePopup.isVisible()) {
                binding.llMorePopup.beGone()
            } else {
                handleMoreMenuForWallpaper()

                binding.llMorePopup.beVisible()
                if(isForSetWallpaper){
                    binding.llSetWallpaper.isFocusableInTouchMode = true
                    binding.llSetWallpaper.isFocusable = true
                    binding.llSetWallpaper.requestFocus()
                    binding.llSetWallpaper.isFocusableInTouchMode = false
                }else{
                    binding.llSave.isFocusableInTouchMode = true
                    binding.llSave.isFocusable = true
                    binding.llSave.requestFocus()
                    binding.llSave.isFocusableInTouchMode = false
                }
            }
            return false
        }
        return false
    }
}
