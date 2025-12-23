package com.simplemobiletools.gallery.pro.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import com.simplemobiletools.commons.extensions.getFilenameFromUri
import com.simplemobiletools.commons.extensions.getParentPath
import com.simplemobiletools.commons.extensions.hideKeyboard
import com.simplemobiletools.commons.extensions.isGif
import com.simplemobiletools.commons.extensions.isImageFast
import com.simplemobiletools.commons.extensions.isPortrait
import com.simplemobiletools.commons.extensions.isRawFast
import com.simplemobiletools.commons.extensions.isSvg
import com.simplemobiletools.commons.extensions.isVideoFast
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.helpers.IS_FROM_GALLERY
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.showSystemUI
import com.simplemobiletools.gallery.pro.fragments.ViewPagerFragment
import com.simplemobiletools.gallery.pro.helpers.IS_VIEW_INTENT
import com.simplemobiletools.gallery.pro.helpers.MEDIUM
import com.simplemobiletools.gallery.pro.helpers.PATH
import com.simplemobiletools.gallery.pro.helpers.SHOW_FAVORITES
import com.simplemobiletools.gallery.pro.helpers.SKIP_AUTHENTICATION
import com.simplemobiletools.gallery.pro.helpers.TYPE_GIFS
import com.simplemobiletools.gallery.pro.helpers.TYPE_IMAGES
import com.simplemobiletools.gallery.pro.helpers.TYPE_PORTRAITS
import com.simplemobiletools.gallery.pro.helpers.TYPE_RAWS
import com.simplemobiletools.gallery.pro.helpers.TYPE_SVGS
import com.simplemobiletools.gallery.pro.helpers.TYPE_VIDEOS
import com.simplemobiletools.gallery.pro.helpers.getPermissionToRequest
import com.simplemobiletools.gallery.pro.models.Medium
import java.io.File

open class PhotoVideoActivity : SimpleActivity(), ViewPagerFragment.FragmentListener {
    private var mMedium: Medium? = null
    private var mIsFullScreen = false
    private var mIsFromGallery = false
    private var mFragment: ViewPagerFragment? = null
    private var mUri: Uri? = null

    var mIsVideo = false

    public override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_holder)
        handlePermission(getPermissionToRequest()) {
            if (it) {
                checkIntent(savedInstanceState)
            } else {
                toast(com.simplemobiletools.commons.R.string.no_storage_permissions)
                finish()
            }
        }
    }

    private fun checkIntent(savedInstanceState: Bundle? = null) {
//        if (intent.data == null && intent.action == Intent.ACTION_VIEW) {
//            hideKeyboard()
//            startActivity(Intent(this, MediaActivity::class.java))
//            finish()
//            return
//        }

        mUri = intent.data ?: return
//        val uri = mUri.toString()
//        if (uri.startsWith("content:/") && uri.contains("/storage/") && !intent.getBooleanExtra(IS_IN_RECYCLE_BIN, false)) {
//            val guessedPath = uri.substring(uri.indexOf("/storage/"))
//            if (getDoesFilePathExist(guessedPath)) {
//                val extras = intent.extras ?: Bundle()
//                extras.apply {
//                    putString(REAL_FILE_PATH, guessedPath)
//                    intent.putExtras(this)
//                }
//            }
//        }

        var filename = getFilenameFromUri(mUri!!)
        mIsFromGallery = intent.getBooleanExtra(IS_FROM_GALLERY, false)
//        if (mIsFromGallery && filename.isVideoFast() && config.openVideosOnSeparateScreen) {
//            launchVideoPlayer()
//            return
//        }

//        if (intent.extras?.containsKey(REAL_FILE_PATH) == true) {
//            val realPath = intent.extras!!.getString(REAL_FILE_PATH)
//            if (realPath != null && getDoesFilePathExist(realPath)) {
//                val isFileFolderHidden = (File(realPath).isHidden || File(realPath.getParentPath(), NOMEDIA).exists() || realPath.contains("/."))
//                val preventShowingHiddenFile = (isRPlus() && !isExternalStorageManager()) && isFileFolderHidden
//                if (!preventShowingHiddenFile) {
//                    if (realPath.getFilenameFromPath().contains('.') || filename.contains('.')) {
//                        if (isFileTypeVisible(realPath)) {
//
//                            sendViewPagerIntent(realPath)
//                            finish()
//                            return
//                        }
//                    } else {
//                        filename = realPath.getFilenameFromPath()
//                    }
//                }
//            }
//        }
//
//        if (mUri!!.scheme == "file") {
//            if (filename.contains('.')) {
//                rescanPaths(arrayListOf(mUri!!.path!!))
//                sendViewPagerIntent(mUri!!.path!!)
//                finish()
//            }
//            return
//        } else {
//            val realPath = applicationContext.getRealPathFromURI(mUri!!) ?: ""
//            val isFileFolderHidden = (File(realPath).isHidden || File(realPath.getParentPath(), NOMEDIA).exists() || realPath.contains("/."))
//            val preventShowingHiddenFile = (isRPlus() && !isExternalStorageManager()) && isFileFolderHidden
//            if (!preventShowingHiddenFile) {
//                if (realPath != mUri.toString() && realPath.isNotEmpty() && mUri!!.authority != "mms" && filename.contains('.') && getDoesFilePathExist(realPath)) {
//                    if (isFileTypeVisible(realPath)) {
//                        rescanPaths(arrayListOf(mUri!!.path!!))
//                        sendViewPagerIntent(realPath)
//                        finish()
//                        return
//                    }
//                }
//            }
//        }


        checkNotchSupport()
        showSystemUI(true)
        val bundle = Bundle()
        val file = File(mUri.toString())
        val intentType = intent.type ?: ""
        val type = when {
            filename.isVideoFast() || intentType.startsWith("video/") -> TYPE_VIDEOS
            filename.isGif() || intentType.equals("image/gif", true) -> TYPE_GIFS
            filename.isRawFast() -> TYPE_RAWS
            filename.isSvg() -> TYPE_SVGS
            file.isPortrait() -> TYPE_PORTRAITS
            else -> TYPE_IMAGES
        }

        mIsVideo = type == TYPE_VIDEOS
        mMedium = Medium(null, filename, mUri.toString(), mUri!!.path!!.getParentPath(), 0, 0, file.length(), type, 0, false, 0L, 0)
        bundle.putSerializable(MEDIUM, mMedium)

        if (savedInstanceState == null) {
            Log.e("Media1 : ", "${mUri}")
            sendViewPagerIntent(mUri.toString())
//            mFragment = PhotoFragment()
//            mFragment!!.listener = this
//            mFragment!!.arguments = bundle
//            supportFragmentManager.beginTransaction().replace(R.id.fragment_placeholder, mFragment!!).commit()
        }
    }

    private fun sendViewPagerIntent(path: String) {
        openViewPager(path)
//        ensureBackgroundThread {
//            if (isPathPresentInMediaStore(path)) {
//                openViewPager(path)
//            } else {
//                rescanPath(path) {
//                    openViewPager(path)
//                }
//            }
//        }
    }

    private fun openViewPager(path: String) {
        runOnUiThread {
            Log.e("Media2 : ", path)
            hideKeyboard()
            try {
                Intent(this, ViewPagerActivity::class.java).apply {
                    putExtra(SKIP_AUTHENTICATION, intent.getBooleanExtra(SKIP_AUTHENTICATION, false))
                    putExtra(SHOW_FAVORITES, intent.getBooleanExtra(SHOW_FAVORITES, false))
                    putExtra(IS_VIEW_INTENT, true)
                    putExtra(IS_FROM_GALLERY, mIsFromGallery)
                    putExtra(PATH, path)
                    putExtra(MEDIUM, mMedium)
                    putExtra("action", true)
                    grantUriPermission(packageName, Uri.parse(path),
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(this)
                    finish()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                finish()
            }
        }
//        if (!intent.getBooleanExtra(IS_FROM_GALLERY, false)) {
//            MediaActivity.mMedia.clear()
//        }
//        runOnUiThread {
//            hideKeyboard()
//            Intent(this, ViewPagerActivity::class.java).apply {
//                putExtra(SKIP_AUTHENTICATION, intent.getBooleanExtra(SKIP_AUTHENTICATION, false))
//                putExtra(SHOW_FAVORITES, intent.getBooleanExtra(SHOW_FAVORITES, false))
//                putExtra(IS_VIEW_INTENT, true)
//                putExtra(IS_FROM_GALLERY, mIsFromGallery)
//                putExtra(PATH, path)
//                startActivity(this)
//            }
//        }
    }

    private fun isPathPresentInMediaStore(path: String): Boolean {
        val uri = MediaStore.Files.getContentUri("external")
        val selection = "${MediaStore.Images.Media.DATA} = ?"
        val selectionArgs = arrayOf(path)

        try {
            val cursor = contentResolver.query(uri, null, selection, selectionArgs, null)
            cursor?.use {
                return cursor.moveToFirst()
            }
        } catch (e: Exception) {
        }

        return false
    }

    private fun isFileTypeVisible(path: String): Boolean {
        val filter = config.filterMedia
        return !(path.isImageFast() && filter and TYPE_IMAGES == 0 ||
            path.isVideoFast() && filter and TYPE_VIDEOS == 0 ||
            path.isGif() && filter and TYPE_GIFS == 0 ||
            path.isRawFast() && filter and TYPE_RAWS == 0 ||
            path.isSvg() && filter and TYPE_SVGS == 0 ||
            path.isPortrait() && filter and TYPE_PORTRAITS == 0)
    }


    override fun fragmentClicked() {

    }

    override fun videoEnded() = false

    override fun goToPrevItem() {}

    override fun goToNextItem() {}

    override fun launchViewVideoIntent(path: String) {}

    override fun isSlideShowActive() = false
}
