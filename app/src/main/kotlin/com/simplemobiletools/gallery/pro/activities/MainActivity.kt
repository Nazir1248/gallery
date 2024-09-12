package com.simplemobiletools.gallery.pro.activities

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.Images
import android.provider.MediaStore.Video
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.simplemobiletools.commons.extensions.applyColorFilter
import com.simplemobiletools.commons.extensions.getAlertDialogBuilder
import com.simplemobiletools.commons.extensions.getDoesFilePathExist
import com.simplemobiletools.commons.extensions.getFileCount
import com.simplemobiletools.commons.extensions.getFilePublicUri
import com.simplemobiletools.commons.extensions.getLatestMediaByDateId
import com.simplemobiletools.commons.extensions.getLatestMediaId
import com.simplemobiletools.commons.extensions.getMimeType
import com.simplemobiletools.commons.extensions.getProperBackgroundColor
import com.simplemobiletools.commons.extensions.getProperSize
import com.simplemobiletools.commons.extensions.getStorageDirectories
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.hasOTGConnected
import com.simplemobiletools.commons.extensions.hasPermission
import com.simplemobiletools.commons.extensions.hideKeyboard
import com.simplemobiletools.commons.extensions.internalStoragePath
import com.simplemobiletools.commons.extensions.sdCardPath
import com.simplemobiletools.commons.extensions.setupDialogStuff
import com.simplemobiletools.commons.extensions.showErrorToast
import com.simplemobiletools.commons.extensions.toFileDirItem
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.helpers.DAY_SECONDS
import com.simplemobiletools.commons.helpers.FAVORITES
import com.simplemobiletools.commons.helpers.PERMISSION_MEDIA_LOCATION
import com.simplemobiletools.commons.helpers.PERMISSION_READ_MEDIA_VIDEO
import com.simplemobiletools.commons.helpers.PERMISSION_READ_STORAGE
import com.simplemobiletools.commons.helpers.SORT_USE_NUMERIC_VALUE
import com.simplemobiletools.commons.helpers.WAS_PROTECTION_HANDLED
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.commons.helpers.isNougatPlus
import com.simplemobiletools.commons.helpers.isRPlus
import com.simplemobiletools.commons.helpers.isTiramisuPlus
import com.simplemobiletools.gallery.pro.BuildConfig
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.databases.GalleryDatabase
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.tryDeleteFileDirItem
import com.simplemobiletools.gallery.pro.helpers.DIRECTORY
import com.simplemobiletools.gallery.pro.helpers.GET_ANY_INTENT
import com.simplemobiletools.gallery.pro.helpers.GET_IMAGE_INTENT
import com.simplemobiletools.gallery.pro.helpers.GET_VIDEO_INTENT
import com.simplemobiletools.gallery.pro.helpers.GROUP_BY_DATE_TAKEN_DAILY
import com.simplemobiletools.gallery.pro.helpers.GROUP_DESCENDING
import com.simplemobiletools.gallery.pro.helpers.MediaFetcher
import com.simplemobiletools.gallery.pro.helpers.PICKED_PATHS
import com.simplemobiletools.gallery.pro.helpers.RECYCLE_BIN
import com.simplemobiletools.gallery.pro.helpers.SHOW_ALL
import com.simplemobiletools.gallery.pro.helpers.SHOW_TEMP_HIDDEN_DURATION
import com.simplemobiletools.gallery.pro.helpers.TYPE_SVGS
import com.simplemobiletools.gallery.pro.helpers.getPermissionToRequest
import com.simplemobiletools.gallery.pro.jobs.NewPhotoFetcher
import kotlinx.android.synthetic.main.dialog_grant_all_files.view.grant_all_files_image
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream


class MainActivity : AppCompatActivity() {
    private val PICK_MEDIA = 2
    private val PICK_WALLPAPER = 3

    private var mIsPickImageIntent = false
    private var mIsPickVideoIntent = false
    private var mIsGetImageContentIntent = false
    private var mIsGetVideoContentIntent = false
    private var mIsGetAnyContentIntent = false
    private var mAllowPickingMultiple = true
    private var mIsThirdPartyIntent = false
    private var mIsGettingDirs = false
    private var mWasProtectionHandled = false
    private var mWasDefaultFolderChecked = false
    private var mWasMediaManagementPromptShown = false
    private var mLatestMediaId = 0L
    private var mLatestMediaDateId = 0L
    private var mDateFormat = ""
    private var mTimeFormat = ""
    private var mLastMediaHandler = Handler()
    private var mTempShowHiddenHandler = Handler()
    private var mLastMediaFetcher: MediaFetcher? = null


    override fun onCreate(savedInstanceState: Bundle?) {
//        isMaterialActivity = true
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

//        Log.e("MainActivity : ", currentFocus.toString() + " 0")

        checkAndRequestPermission()
//        CoroutineScope(Dispatchers.IO).launch {
//            startNewPhotoFetcher()
//        }

        if (savedInstanceState == null) {
            config.temporarilyShowHidden = false
            config.temporarilyShowExcluded = false
            config.tempSkipDeleteConfirmation = false
//            removeTempFolder()
            checkRecycleBinItems()
//            startNewPhotoFetcher()
        }

        mIsPickImageIntent = isPickImageIntent(intent)
        mIsPickVideoIntent = isPickVideoIntent(intent)
        mIsGetImageContentIntent = isGetImageContentIntent(intent)
        mIsGetVideoContentIntent = isGetVideoContentIntent(intent)
        mIsGetAnyContentIntent = isGetAnyContentIntent(intent)
        mIsThirdPartyIntent =
            mIsPickImageIntent || mIsPickVideoIntent || mIsGetImageContentIntent || mIsGetVideoContentIntent || mIsGetAnyContentIntent

        setupLatestMediaId()

        if (!config.wereFavoritesPinned) {
            config.addPinnedFolders(hashSetOf(FAVORITES))
            config.wereFavoritesPinned = true
        }

        if (!config.wasRecycleBinPinned) {
            config.addPinnedFolders(hashSetOf(RECYCLE_BIN))
            config.wasRecycleBinPinned = true
            config.saveFolderGrouping(SHOW_ALL, GROUP_BY_DATE_TAKEN_DAILY or GROUP_DESCENDING)
        }

        if (!config.wasSVGShowingHandled) {
            config.wasSVGShowingHandled = true
            if (config.filterMedia and TYPE_SVGS == 0) {
                config.filterMedia += TYPE_SVGS
            }
        }

        if (!config.wasSortingByNumericValueAdded) {
            config.wasSortingByNumericValueAdded = true
            config.sorting = config.sorting or SORT_USE_NUMERIC_VALUE
        }

//        registerFileUpdateListener()

//        showDialog()

        // just request the permission, tryLoadGallery will then trigger in onResume
//        handleMediaPermissions { success ->
//            if (!success) {
//                toast(R.string.no_storage_permissions)
//                finish()
//            }
//            tryLoadGallery()
//        }
    }

    private fun handleMediaPermissions(callback: (granted: Boolean) -> Unit) {
//        handlePermission(getPermissionToRequest()) { granted ->
//            callback(granted)
//            getAllMedia()
//            if (granted && isRPlus()) {
//                handlePermission(PERMISSION_MEDIA_LOCATION) {}
//                if (isTiramisuPlus()) {
//                    handlePermission(PERMISSION_READ_MEDIA_VIDEO) {}
//                }
//
////                if (!mWasMediaManagementPromptShown) {
////                    mWasMediaManagementPromptShown = true
////                    handleMediaManagementPrompt { }
////                }
//            }
//        }
    }

    override fun onStart() {
        super.onStart()
        mTempShowHiddenHandler.removeCallbacksAndMessages(null)
    }

    override fun onResume() {
        super.onResume()
        updateMenuColors()
        config.isThirdPartyIntent = false
        mDateFormat = config.dateFormat
        mTimeFormat = getTimeFormat()
//        tryLoadGallery()
    }

    override fun onPause() {
        super.onPause()
        mIsGettingDirs = false
        mLastMediaHandler.removeCallbacksAndMessages(null)
    }

    override fun onStop() {
        super.onStop()
        if (config.temporarilyShowHidden || config.tempSkipDeleteConfirmation || config.temporarilyShowExcluded) {
            mTempShowHiddenHandler.postDelayed({
                config.temporarilyShowHidden = false
                config.temporarilyShowExcluded = false
                config.tempSkipDeleteConfirmation = false
            }, SHOW_TEMP_HIDDEN_DURATION)
        } else {
            mTempShowHiddenHandler.removeCallbacksAndMessages(null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            config.temporarilyShowHidden = false
            config.temporarilyShowExcluded = false
            config.tempSkipDeleteConfirmation = false
            mTempShowHiddenHandler.removeCallbacksAndMessages(null)
            removeTempFolder()
//            unregisterFileUpdateListener()

            if (!config.showAll) {
                mLastMediaFetcher?.shouldStop = true
                GalleryDatabase.destroyInstance()
            }
        }
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == PICK_MEDIA && resultData != null) {
                val resultIntent = Intent()
                var resultUri: Uri? = null
                if (mIsThirdPartyIntent) {
                    when {
                        intent.extras?.containsKey(MediaStore.EXTRA_OUTPUT) == true && intent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0 -> {
                            resultUri = fillExtraOutput(resultData)
                        }
                        resultData.extras?.containsKey(PICKED_PATHS) == true -> fillPickedPaths(
                            resultData, resultIntent
                        )
                        else -> fillIntentPath(resultData, resultIntent)
                    }
                }

                if (resultUri != null) {
                    resultIntent.data = resultUri
                    resultIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                setResult(Activity.RESULT_OK, resultIntent)
                finish()
            } else if (requestCode == PICK_WALLPAPER) {
                setResult(Activity.RESULT_OK)
                finish()
            }
        }
        super.onActivityResult(requestCode, resultCode, resultData)
    }


    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(WAS_PROTECTION_HANDLED, mWasProtectionHandled)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        mWasProtectionHandled = savedInstanceState.getBoolean(WAS_PROTECTION_HANDLED, false)
    }

    private fun updateMenuColors() {
//        updateStatusbarColor(resources.getColor(R.color.bg_app))
    }


    private fun startNewPhotoFetcher() {
        if (isNougatPlus()) {
            val photoFetcher = NewPhotoFetcher()
            if (!photoFetcher.isScheduled(applicationContext)) {
                photoFetcher.scheduleJob(applicationContext)
            }
        }
    }

    private fun removeTempFolder() {
        if (config.tempFolderPath.isNotEmpty()) {
            val newFolder = File(config.tempFolderPath)
            if (getDoesFilePathExist(newFolder.absolutePath) && newFolder.isDirectory) {
                if (newFolder.getProperSize(true) == 0L && newFolder.getFileCount(true) == 0 && newFolder.list()
                        ?.isEmpty() == true
                ) {
                    toast(
                        String.format(getString(R.string.deleting_folder), config.tempFolderPath),
                        Toast.LENGTH_LONG
                    )
//                    tryDeleteFileDirItem(newFolder.toFileDirItem(applicationContext), true, true)
                }
            }
            config.tempFolderPath = ""
        }
    }

    private fun checkOTGPath() {
        ensureBackgroundThread {
            if (!config.wasOTGHandled && hasPermission(getPermissionToRequest()) && hasOTGConnected() && config.OTGPath.isEmpty()) {
                getStorageDirectories().firstOrNull {
                    it.trimEnd('/') != internalStoragePath && it.trimEnd(
                        '/'
                    ) != sdCardPath
                }?.apply {
                    config.wasOTGHandled = true
                    val otgPath = trimEnd('/')
                    config.OTGPath = otgPath
                    config.addIncludedFolder(otgPath)
                }
            }
        }
    }

    private fun checkDefaultSpamFolders() {
        if (!config.spamFoldersChecked) {
            val spamFolders = arrayListOf(
                "/storage/emulated/0/Android/data/com.facebook.orca/files/stickers"
            )

            val OTGPath = config.OTGPath
            spamFolders.forEach {
                if (getDoesFilePathExist(it, OTGPath)) {
                    config.addExcludedFolder(it)
                }
            }
            config.spamFoldersChecked = true
        }
    }

    private fun tryLoadGallery() {
        // avoid calling anything right after granting the permission, it will be called from onResume()
        val wasMissingPermission = !hasPermission(getPermissionToRequest())
        if(!wasMissingPermission){
            config.showAll = true
            if (config.showAll) {
                showAllMedia()
            }
        }else{
            handleMediaPermissions { success ->
                if (success) {
                    if (wasMissingPermission) {
                        return@handleMediaPermissions
                    }

//                if (!mWasDefaultFolderChecked) {
//                    openDefaultFolder()
//                    mWasDefaultFolderChecked = true
//                }
//
//                checkOTGPath()
//                checkDefaultSpamFolders()
                    config.showAll = true
                    if (config.showAll) {
                        showAllMedia()
                    }
                } else {
                    toast(R.string.no_storage_permissions)
                    finish()
                }
            }
        }
    }


    fun showAllMedia() {
        Intent(this, MediaActivity::class.java).apply {
            putExtra(DIRECTORY, "")

            if (mIsThirdPartyIntent) {
                handleMediaIntent(this)
            } else {
                hideKeyboard()
                startActivity(this)
                finish()
            }
        }
    }


    private fun isPickImageIntent(intent: Intent) =
        isPickIntent(intent) && (hasImageContentData(intent) || isImageType(intent))

    private fun isPickVideoIntent(intent: Intent) =
        isPickIntent(intent) && (hasVideoContentData(intent) || isVideoType(intent))

    private fun isPickIntent(intent: Intent) = intent.action == Intent.ACTION_PICK

    private fun isGetContentIntent(intent: Intent) =
        intent.action == Intent.ACTION_GET_CONTENT && intent.type != null

    private fun isGetImageContentIntent(intent: Intent) =
        isGetContentIntent(intent) && (intent.type!!.startsWith("image/") || intent.type == Images.Media.CONTENT_TYPE)

    private fun isGetVideoContentIntent(intent: Intent) =
        isGetContentIntent(intent) && (intent.type!!.startsWith("video/") || intent.type == Video.Media.CONTENT_TYPE)

    private fun isGetAnyContentIntent(intent: Intent) =
        isGetContentIntent(intent) && intent.type == "*/*"

    private fun hasImageContentData(intent: Intent) =
        (intent.data == Images.Media.EXTERNAL_CONTENT_URI || intent.data == Images.Media.INTERNAL_CONTENT_URI)

    private fun hasVideoContentData(intent: Intent) =
        (intent.data == Video.Media.EXTERNAL_CONTENT_URI || intent.data == Video.Media.INTERNAL_CONTENT_URI)

    private fun isImageType(intent: Intent) =
        (intent.type?.startsWith("image/") == true || intent.type == Images.Media.CONTENT_TYPE)

    private fun isVideoType(intent: Intent) =
        (intent.type?.startsWith("video/") == true || intent.type == Video.Media.CONTENT_TYPE)

    private fun fillExtraOutput(resultData: Intent): Uri? {
        val file = File(resultData.data!!.path!!)
        var inputStream: InputStream? = null
        var outputStream: OutputStream? = null
        try {
            val output = intent.extras!!.get(MediaStore.EXTRA_OUTPUT) as Uri
            inputStream = FileInputStream(file)
            outputStream = contentResolver.openOutputStream(output)
            inputStream.copyTo(outputStream!!)
        } catch (e: SecurityException) {
            showErrorToast(e)
        } catch (ignored: FileNotFoundException) {
            return getFilePublicUri(file, BuildConfig.APPLICATION_ID)
        } finally {
            inputStream?.close()
            outputStream?.close()
        }

        return null
    }

    private fun fillPickedPaths(resultData: Intent, resultIntent: Intent) {
        val paths = resultData.extras!!.getStringArrayList(PICKED_PATHS)
        val uris =
            paths!!.map { getFilePublicUri(File(it), BuildConfig.APPLICATION_ID) } as ArrayList
        val clipData =
            ClipData("Attachment", arrayOf("image/*", "video/*"), ClipData.Item(uris.removeAt(0)))

        uris.forEach {
            clipData.addItem(ClipData.Item(it))
        }

        resultIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        resultIntent.clipData = clipData
    }

    private fun fillIntentPath(resultData: Intent, resultIntent: Intent) {
        val data = resultData.data
        val path = if (data.toString().startsWith("/")) data.toString() else data!!.path
        val uri = getFilePublicUri(File(path!!), BuildConfig.APPLICATION_ID)
        val type = path.getMimeType()
        resultIntent.setDataAndTypeAndNormalize(uri, type)
        resultIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun handleMediaIntent(intent: Intent) {
        hideKeyboard()
        intent.apply {
            putExtra(GET_IMAGE_INTENT, mIsPickImageIntent || mIsGetImageContentIntent)
            putExtra(GET_VIDEO_INTENT, mIsPickVideoIntent || mIsGetVideoContentIntent)
            putExtra(GET_ANY_INTENT, mIsGetAnyContentIntent)
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, mAllowPickingMultiple)
            startActivityForResult(this, PICK_MEDIA)
        }
    }

    private fun openDefaultFolder() {
        if (config.defaultFolder.isEmpty()) {
            return
        }

        val defaultDir = File(config.defaultFolder)

        if ((!defaultDir.exists() || !defaultDir.isDirectory) && (config.defaultFolder != RECYCLE_BIN && config.defaultFolder != FAVORITES)) {
            config.defaultFolder = ""
            return
        }

        Intent(this, MediaActivity::class.java).apply {
            putExtra(DIRECTORY, config.defaultFolder)
            handleMediaIntent(this)
        }
    }

    private fun setupLatestMediaId() {
        ensureBackgroundThread {
            if (hasPermission(PERMISSION_READ_STORAGE)) {
                mLatestMediaId = getLatestMediaId()
                mLatestMediaDateId = getLatestMediaByDateId()
            }
        }
    }

    private fun checkRecycleBinItems() {
        if (config.useRecycleBin && config.lastBinCheck < System.currentTimeMillis() - DAY_SECONDS * 1000) {
            config.lastBinCheck = System.currentTimeMillis()
        }
    }

    private fun showDialog() {
        if (!config.showAll) {
            val view: View = layoutInflater.inflate(R.layout.dialog_grant_all_files, null)
            view.grant_all_files_image.applyColorFilter(R.color.white)
            getAlertDialogBuilder()
                .setPositiveButton(R.string.ok) { dialog, which -> showAllMedia() }
//                .setNegativeButton(R.string.cancel, null)
                .apply {
                    setupDialogStuff(view, this, cancelOnTouchOutside = false) { alertDialog -> }
                }
        }
    }
    private fun getAllMedia() {
//        if (!config.showAll) {
//            val handler = Handler(Looper.getMainLooper())
//            // Create a Runnable that calls the doSomething() method
//            val runnable = Runnable {
//                handlePermission(getPermissionToRequest()) { granted ->
//                    if (granted) {
//                        if (!config.showAll) {
//                            showAllMedia()
//                        }
//                    }
//                }
//
//            }
//            handler.postDelayed(runnable, 300)
//        }
    }

    // Check Android version and return the required permission
    private fun getRequiredPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
    }

    // Check if the required permission is granted
    private fun isPermissionGranted(): Boolean {
        val requiredPermission = getRequiredPermission()
        return ContextCompat.checkSelfPermission(this, requiredPermission) == PackageManager.PERMISSION_GRANTED
    }

    // Request permission if it's not granted
    private fun requestPermission() {
        val requiredPermission = getRequiredPermission()
        requestPermissionLauncher.launch(requiredPermission)
    }

    // Handle the permission request result
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            config.showAll = true
            if (config.showAll) {
                showAllMedia()
            }
        } else {
            toast(R.string.no_storage_permissions)
            finish()
        }
    }

    // Usage example (e.g. in onCreate or when performing an action that requires permission)
    private fun checkAndRequestPermission() {
        if (!isPermissionGranted()) {
            requestPermission()
        } else {
            config.showAll = true
            if (config.showAll) {
                showAllMedia()
            }
        }
    }
}
