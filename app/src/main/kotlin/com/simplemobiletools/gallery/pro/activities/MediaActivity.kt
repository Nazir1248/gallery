package com.simplemobiletools.gallery.pro.activities

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import com.simplemobiletools.commons.extensions.beVisible
import com.simplemobiletools.commons.extensions.beVisibleIf
import com.simplemobiletools.commons.extensions.getDoesFilePathExist
import com.simplemobiletools.commons.extensions.getFilenameFromPath
import com.simplemobiletools.commons.extensions.getLatestMediaByDateId
import com.simplemobiletools.commons.extensions.getLatestMediaId
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.handleLockedFolderOpening
import com.simplemobiletools.commons.extensions.hideKeyboard
import com.simplemobiletools.commons.extensions.isVisible
import com.simplemobiletools.commons.extensions.showErrorToast
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.helpers.FAVORITES
import com.simplemobiletools.commons.helpers.IS_FROM_GALLERY
import com.simplemobiletools.commons.helpers.SORT_BY_RANDOM
import com.simplemobiletools.commons.helpers.VIEW_TYPE_GRID
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.commons.models.FileDirItem
import com.simplemobiletools.commons.views.MyGridLayoutManager
import com.simplemobiletools.commons.views.MyRecyclerView
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.adapters.MediaAdapter
import com.simplemobiletools.gallery.pro.asynctasks.GetMediaAsynctask
import com.simplemobiletools.gallery.pro.databases.GalleryDatabase
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.getCachedMedia
import com.simplemobiletools.gallery.pro.extensions.isDownloadsFolder
import com.simplemobiletools.gallery.pro.extensions.mediaDB
import com.simplemobiletools.gallery.pro.extensions.tryDeleteFileDirItem
import com.simplemobiletools.gallery.pro.helpers.DIRECTORY
import com.simplemobiletools.gallery.pro.helpers.GET_ANY_INTENT
import com.simplemobiletools.gallery.pro.helpers.GET_IMAGE_INTENT
import com.simplemobiletools.gallery.pro.helpers.GET_VIDEO_INTENT
import com.simplemobiletools.gallery.pro.helpers.GridSpacingItemDecoration
import com.simplemobiletools.gallery.pro.helpers.MediaFetcher
import com.simplemobiletools.gallery.pro.helpers.PATH
import com.simplemobiletools.gallery.pro.helpers.RECYCLE_BIN
import com.simplemobiletools.gallery.pro.helpers.SHOW_ALL
import com.simplemobiletools.gallery.pro.helpers.SHOW_FAVORITES
import com.simplemobiletools.gallery.pro.helpers.SHOW_RECYCLE_BIN
import com.simplemobiletools.gallery.pro.helpers.SHOW_TEMP_HIDDEN_DURATION
import com.simplemobiletools.gallery.pro.helpers.getPermissionToRequest
import com.simplemobiletools.gallery.pro.interfaces.OnItemClickListener
import com.simplemobiletools.gallery.pro.models.Medium
import com.simplemobiletools.gallery.pro.models.ThumbnailItem
import com.simplemobiletools.gallery.pro.models.ThumbnailSection
import kotlinx.android.synthetic.main.activity_media.media_empty_text_placeholder
import kotlinx.android.synthetic.main.activity_media.media_grid
import org.json.JSONArray
import java.io.File
import java.lang.reflect.Array
import java.lang.reflect.Type


class MediaActivity : SimpleActivity(), OnItemClickListener {
    private val LAST_MEDIA_CHECK_PERIOD = 3000L

    private var mPath = ""
    private var mIsGetImageIntent = false
    private var mIsGetVideoIntent = false
    private var mIsGetAnyIntent = false
    private var mIsGettingMedia = false
    private var mAllowPickingMultiple = false
    private var mShowAll = false
    private var mLoadedInitialPhotos = false
    private var mWasFullscreenViewOpen = false
    private var mLatestMediaId = 0L
    private var mLatestMediaDateId = 0L
    private var mLastMediaHandler = Handler(Looper.getMainLooper())
    private var mTempShowHiddenHandler = Handler(Looper.getMainLooper())
    private var mCurrAsyncTask: GetMediaAsynctask? = null
    private var mZoomListener: MyRecyclerView.MyZoomListener? = null

    private var mStoredAnimateGifs = true
    private var mStoredCropThumbnails = true
    private var mStoredShowFileTypes = true
    private var mStoredRoundedCorners = false
    private var mStoredMarkFavoriteItems = true
    private var mStoredTextColor = 0
    private var mStoredPrimaryColor = 0
    private var mStoredThumbnailSpacing = 0
    private var mLoadingAsync = false

    private val pathUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val newPath = intent.getStringExtra("newPath")
            if (newPath != null) {
                updateAdapter(newPath)
            }
        }
    }

    companion object {
        var mMedia = ArrayList<ThumbnailItem>()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        isMaterialActivity = true
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_media)

        Log.e("MediaActivity : ", "start")

//        val fromFile = readJsonFromFile1(this)
//        if(fromFile != null){
//            val gson = Gson()
//            val type = object : TypeToken<List<Medium>>() {}.type
////            Log.e("MediaActivity : ", gson.fromJson<List<Medium>>(fromFile, type).toString())
//            mMedia = gson.fromJson<List<Medium>>(fromFile, type) as ArrayList<ThumbnailItem>
//            Log.e("MediaActivity : ", "done")
//        }

        val intentFilter = IntentFilter("com.update.PATH_UPDATED")
        registerReceiver(pathUpdateReceiver, intentFilter)

//        if (mShowAll) {
////            registerFileUpdateListener()
//            getMedia()
//        }

//        Log.e("MediaActivity : ", currentFocus.toString() + " 0")

        intent.apply {
            mIsGetImageIntent = getBooleanExtra(GET_IMAGE_INTENT, false)
            mIsGetVideoIntent = getBooleanExtra(GET_VIDEO_INTENT, false)
            mIsGetAnyIntent = getBooleanExtra(GET_ANY_INTENT, false)
            mAllowPickingMultiple = getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
        }

//        media_refresh_layout.setOnRefreshListener { getMedia() }
        try {
            mPath = intent.getStringExtra(DIRECTORY) ?: ""
        } catch (e: Exception) {
            showErrorToast(e)
            finish()
            return
        }

        storeStateVariables()

        media_grid.adapter = null
        setupAdapter()

//        val readData = readJsonFromFile(this)
//        if(readData != null){
//            val jsonConvert = JSONArray(readData.toString())
//            jsonArrayToList(jsonConvert)
//        }
    }

    class MixedListDeserializer : JsonDeserializer<Any> {
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): Any {
            val jsonObject = json.asJsonObject

            // Determine which class to deserialize into based on available fields
            return if (jsonObject.has("title")) {
                context.deserialize<ThumbnailSection>(json, ThumbnailSection::class.java)
            } else {
                context.deserialize<Medium>(json, Medium::class.java)
            }
        }
    }

    private fun Map<String, Any>.toThumbnailSection(): ThumbnailSection {
        return ThumbnailSection(
            title = this["title"] as? String ?: ""
        )
    }

    private fun Map<String, Any>.toMedium(): Medium {
        return Medium(
            id = this["id"] as? Long,
            name = this["name"] as String,
            path = this["path"] as String,
            parentPath = this["parentPath"] as String,
            modified = this["modified"] as? Long ?: (this["modified"] as Int).toLong(),
            taken = this["taken"] as? Long ?: (this["taken"] as Int).toLong(),
            size = this["size"] as? Long ?: (this["size"] as Int).toLong(),
            type = this["type"] as Int,
            videoDuration = this["videoDuration"] as Int,
            isFavorite = this["isFavorite"] as Boolean,
            deletedTS = this["deletedTS"] as? Long ?: (this["deletedTS"] as Int).toLong(),
            mediaStoreId = this["mediaStoreId"] as? Long ?: (this["mediaStoreId"] as Int).toLong(),
            gridPosition = this["gridPosition"] as Int
        )
    }

    private fun saveJsonToFile(context: Context, jsonData: String) {
        deleteFile(context)
        context.openFileOutput("myData.json", Context.MODE_PRIVATE).use { outputStream ->
            outputStream.write(jsonData.toByteArray())
        }
    }

    // Reading from internal storage
    private fun readJsonFromFile(context: Context): String? {
        return try {
            context.openFileInput("myData.json").use { inputStream ->
                inputStream.bufferedReader().use { reader ->
                    reader.readText()
                }
            }
        } catch (e: Exception) {
            null // Handle file not found or other exceptions
        }
    }

    // Function to delete a file
    private fun deleteFile(context: Context) {
        val file = File(context.filesDir, "myData.json")
        if (file.exists()) {
            file.delete()
        }
    }

    private fun saveJsonToFile1(context: Context, jsonData: String) {
        deleteFile1(context)
        context.openFileOutput("myData1.json", Context.MODE_PRIVATE).use { outputStream ->
            outputStream.write(jsonData.toByteArray())
        }
    }

    // Reading from internal storage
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

    // Function to delete a file
    private fun deleteFile1(context: Context) {
        val file = File(context.filesDir, "myData1.json")
        if (file.exists()) {
            file.delete()
        }
    }

    override fun onStart() {
        super.onStart()
        mTempShowHiddenHandler.removeCallbacksAndMessages(null)
    }

    override fun onResume() {
        super.onResume()
        updateMenuColors()

//        if (
//            mStoredThumbnailSpacing != config.thumbnailSpacing
//            || mStoredRoundedCorners != config.fileRoundedCorners
//            || mStoredMarkFavoriteItems != config.markFavoriteItems
//        ) {
//            media_grid.adapter = null
//            setupAdapter()
//        }

        ensureBackgroundThread {
            if(mediaDB.getAll().isNotEmpty()){
                val media = mediaDB.getAll()
                val mediaFetcher = MediaFetcher(this)
                mediaFetcher.sortMedia(media as ArrayList<Medium>, config.getFolderSorting(SHOW_ALL))
                val newMedia1 = mediaFetcher.groupMediaTitle(media, "")
                saveJsonToFile1(this,Gson().toJson(newMedia1))
                val newMedia = mediaFetcher.groupMedia(media, "")
                if(newMedia.isNotEmpty()){
                    gotMedia(newMedia,true)
                }
            }
        }

//        media_refresh_layout.isEnabled = config.enablePullToRefresh
        getMediaAdapter()?.apply {
            dateFormat = config.dateFormat
            timeFormat = getTimeFormat()
        }

        // do not refresh Random sorted files after opening a fullscreen image and going Back
        val isRandomSorting = config.getFolderSorting(mPath) and SORT_BY_RANDOM != 0
        if (mMedia.isEmpty() || !isRandomSorting || (isRandomSorting && !mWasFullscreenViewOpen)) {
            handleLockedFolderOpening(mPath) { success ->
                if (success) {
                    tryLoadGallery()
                } else {
                    finish()
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        mIsGettingMedia = false
//        media_refresh_layout.isRefreshing = false
        storeStateVariables()
        mLastMediaHandler.removeCallbacksAndMessages(null)

        if (!mMedia.isNotEmpty()) {
            mCurrAsyncTask?.stopFetching()
        }
    }

    override fun onStop() {
        super.onStop()

        if (config.temporarilyShowHidden || config.tempSkipDeleteConfirmation) {
            mTempShowHiddenHandler.postDelayed({
                config.temporarilyShowHidden = false
                config.tempSkipDeleteConfirmation = false
            }, SHOW_TEMP_HIDDEN_DURATION)
        } else {
            mTempShowHiddenHandler.removeCallbacksAndMessages(null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (config.showAll && !isChangingConfigurations) {
            config.temporarilyShowHidden = false
            config.tempSkipDeleteConfirmation = false
//            unregisterFileUpdateListener()
            GalleryDatabase.destroyInstance()
        }

        mTempShowHiddenHandler.removeCallbacksAndMessages(null)
        unregisterReceiver(pathUpdateReceiver)
    }


    private fun updateMenuColors() {
        updateStatusbarColor(resources.getColor(R.color.bg_app))
        updateNavigationBarColor(resources.getColor(R.color.bg_app))
    }

    private fun storeStateVariables() {
        mStoredTextColor = resources.getColor(R.color.md_grey_black)
        mStoredPrimaryColor = resources.getColor(R.color.md_grey_black)
        config.apply {
            mStoredAnimateGifs = animateGifs
            mStoredCropThumbnails = cropThumbnails
            mStoredShowFileTypes = showThumbnailFileTypes
            mStoredMarkFavoriteItems = markFavoriteItems
            mStoredThumbnailSpacing = thumbnailSpacing
            mStoredRoundedCorners = fileRoundedCorners
            mShowAll = showAll && mPath != RECYCLE_BIN
        }
    }

    private fun tryLoadGallery() {
        handlePermission(getPermissionToRequest()) {
            if (it) {
                getMedia()
                setupGridLayoutManager()
            } else {
                toast(R.string.no_storage_permissions)
                finish()
            }
        }
    }

    private fun getMediaAdapter() = media_grid.adapter as? MediaAdapter

    private fun setupAdapter() {
        if (!mShowAll && isDirEmpty()) {
            return
        }

        Log.e("setupAdapter : ", mMedia.clone().toString())
        val currAdapter = media_grid.adapter
        if (currAdapter == null) {
            MediaAdapter(
                this,
                mMedia.clone() as ArrayList<ThumbnailItem>,
                null,
                mIsGetImageIntent || mIsGetVideoIntent || mIsGetAnyIntent,
                mAllowPickingMultiple,
                mPath,
                media_grid,
                this
            ) {
                if (it is Medium && !isFinishing) {
                    itemClicked(it.path)
                }
            }.apply {
                setupZoomListener(mZoomListener)
                media_grid.adapter = this
//                media_grid.isFocusable = false
            }
            setupGridLayoutManager()
            handleGridSpacing()
        } else {
            (currAdapter as MediaAdapter).updateMedia(mMedia)
            handleGridSpacing()
        }
    }

    private fun checkLastMediaChanged() {
        if (isDestroyed) {
            return
        }

        mLastMediaHandler.removeCallbacksAndMessages(null)
        mLastMediaHandler.postDelayed({
            ensureBackgroundThread {
                val mediaId = getLatestMediaId()
                val mediaDateId = getLatestMediaByDateId()
                if (mLatestMediaId != mediaId || mLatestMediaDateId != mediaDateId) {
                    mLatestMediaId = mediaId
                    mLatestMediaDateId = mediaDateId
                    runOnUiThread {
                        getMedia()
                    }
                } else {
                    checkLastMediaChanged()
                }
            }
        }, LAST_MEDIA_CHECK_PERIOD)
    }

    private fun deleteDirectoryIfEmpty() {
        if (config.deleteEmptyFolders) {
            val fileDirItem = FileDirItem(mPath, mPath.getFilenameFromPath(), true)
            if (!fileDirItem.isDownloadsFolder() && fileDirItem.isDirectory) {
                ensureBackgroundThread {
                    if (fileDirItem.getProperFileCount(this, true) == 0) {
                        tryDeleteFileDirItem(fileDirItem, true, true)
                    }
                }
            }
        }
    }

    private fun getMedia() {
        if (mIsGettingMedia) {
            return
        }

        mIsGettingMedia = true
//        if (mLoadedInitialPhotos) {
//            startAsyncTask()
//        } else {
//            getCachedMedia(mPath, mIsGetVideoIntent, mIsGetImageIntent) {
//                if (it.isEmpty()) {
////                    runOnUiThread {
////                        media_refresh_layout.isRefreshing = true
////                    }
//                } else {
//                    gotMedia(it, true)
//                }
//                startAsyncTask()
//            }
//        }
        startAsyncTask()

        mLoadedInitialPhotos = true
    }

    private fun startAsyncTask() {
        mLoadingAsync = true
        mCurrAsyncTask?.stopFetching()
        mCurrAsyncTask = GetMediaAsynctask(
            applicationContext,
            mPath,
            mIsGetImageIntent,
            mIsGetVideoIntent,
            mShowAll
        ) {
            ensureBackgroundThread {
                val oldMedia = mMedia.clone() as ArrayList<ThumbnailItem>
                val newMedia = it
                try {
                    Log.e("startAsyncTask ", "1")
                    mLoadingAsync = false
                    if(oldMedia.size != newMedia.size){
                        gotMedia(newMedia, false)

                        // remove cached files that are no longer valid for whatever reason
                        val newPaths = newMedia.mapNotNull { it as? Medium }.map { it.path }
                        oldMedia.mapNotNull { it as? Medium }.filter { !newPaths.contains(it.path) }.forEach {
                            if (mPath == FAVORITES && getDoesFilePathExist(it.path)) {
//                            favoritesDB.deleteFavoritePath(it.path)
                                mediaDB.updateFavorite(it.path, false)
                            } else {
                                mediaDB.deleteMediumPath(it.path)
                            }
                        }
                    }
                } catch (e: Exception) {
                    mLoadingAsync = false
                }
            }
        }

        mCurrAsyncTask!!.startFetching()
    }

    private fun updateAdapter(path: String) {
//        runOnUiThread {
//
//            val type = when {
//                path.isVideoFast() -> TYPE_VIDEOS
//                path.isGif() -> TYPE_GIFS
//                path.isRawFast() -> TYPE_RAWS
//                path.isSvg() -> TYPE_SVGS
//                path.isPortrait() -> TYPE_PORTRAITS
//                else -> TYPE_IMAGES
//            }
//
//            val isFavorite = false
//            val videoDuration = if (type == TYPE_VIDEOS) getDuration(path) ?: 0 else 0
//            val medium = Medium(
//                null, path.getFilenameFromPath(), path, path.getParentPath(), System.currentTimeMillis(), System.currentTimeMillis(),
//                File(path).length(), type, videoDuration, isFavorite, 0L, 0L
//            )
//            if(!mLoadingAsync){
//                return@runOnUiThread
//            }
//            val mediaFetcher = MediaFetcher(this)
//            Log.e("mMedia1 : ", mMedia.size.toString())
//            var media = ArrayList<Medium>()
////            mMedia.add(0,ThumbnailSection("Today"))
////            mMedia.add(1,medium)
//            if(mMedia.isNotEmpty()){
//                if(mMedia[0] is ThumbnailSection){
//                    val thumbSec = mMedia[0] as ThumbnailSection
//                    if(thumbSec.title != "Today"){
//                        mMedia.add(0,ThumbnailSection("Today"))
//                    }
//                }
//            }
//            mMedia.add(1,medium)
////            media.add(medium)
////            media.addAll(mMedia.clone() as ArrayList<Medium>)
//            val newMedia = mediaFetcher.groupMedia(mMedia.clone() as ArrayList<Medium>, path)
//            Log.e("mMedia2 : ", newMedia.size.toString())
////            setupAdapter()
//            gotMedia(newMedia,false)
//        }

        ensureBackgroundThread {
            val media = mediaDB.getAll()
            if(media.isNotEmpty()){
                val mediaFetcher = MediaFetcher(this)
                mediaFetcher.sortMedia(media as ArrayList<Medium>, config.getFolderSorting(SHOW_ALL))
                val newMedia = mediaFetcher.groupMedia(media, "")
                val oldMedia = mMedia.clone() as ArrayList<ThumbnailItem>
                if(newMedia.isNotEmpty() && oldMedia.size != newMedia.size){
                    gotMedia(newMedia,true)
                }
            }
        }
    }

    private fun isDirEmpty(): Boolean {
        return if (mMedia.size <= 0 && config.filterMedia > 0) {
            if (mPath != FAVORITES && mPath != RECYCLE_BIN) {
                deleteDirectoryIfEmpty()
            }

            if (mPath == RECYCLE_BIN) {
                media_empty_text_placeholder.setText(R.string.no_items_found)
                media_empty_text_placeholder.beVisible()
            } else {
                finish()
            }

            true
        } else {
            false
        }
    }

    private fun setupGridLayoutManager() {
        val layoutManager = media_grid.layoutManager as MyGridLayoutManager
        layoutManager.orientation = RecyclerView.VERTICAL
//            media_refresh_layout.layoutParams = RelativeLayout.LayoutParams(
//                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
//            )

        layoutManager.spanCount = config.mediaColumnCnt
        val adapter = getMediaAdapter()
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return if (adapter?.isASectionTitle(position) == true) {
                    layoutManager.spanCount
                } else {
                    1
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            media_grid.isFocusable = false
        } else {
            media_grid.focusable = View.NOT_FOCUSABLE
        }
    }

    private fun handleGridSpacing(media: ArrayList<ThumbnailItem> = mMedia) {
        val viewType = config.getFolderViewType(if (mShowAll) SHOW_ALL else mPath)
        if (viewType == VIEW_TYPE_GRID) {
            val spanCount = config.mediaColumnCnt
            val spacing = config.thumbnailSpacing
            val useGridPosition = media.firstOrNull() is ThumbnailSection

            var currentGridDecoration: GridSpacingItemDecoration? = null
            if (media_grid.itemDecorationCount > 0) {
                currentGridDecoration =
                    media_grid.getItemDecorationAt(0) as GridSpacingItemDecoration
                currentGridDecoration.items = media
            }

            val newGridDecoration = GridSpacingItemDecoration(
                spanCount,
                spacing,
                config.scrollHorizontally,
                config.fileRoundedCorners,
                media,
                useGridPosition
            )
            if (currentGridDecoration.toString() != newGridDecoration.toString()) {
                if (currentGridDecoration != null) {
                    media_grid.removeItemDecoration(currentGridDecoration)
                }
                media_grid.addItemDecoration(newGridDecoration)
            }
        }
    }

    private fun itemClicked(path: String) {
        hideKeyboard()
        if (mIsGetImageIntent || mIsGetVideoIntent || mIsGetAnyIntent) {
            Intent().apply {
                data = Uri.parse(path)
                setResult(Activity.RESULT_OK, this)
            }
            finish()
        } else {
            mWasFullscreenViewOpen = true
            Intent(this, ViewPagerActivity::class.java).apply {
                putExtra(PATH, path)
                putExtra(SHOW_ALL, mShowAll)
                putExtra(SHOW_FAVORITES, mPath == FAVORITES)
                putExtra(SHOW_RECYCLE_BIN, mPath == RECYCLE_BIN)
                putExtra(IS_FROM_GALLERY, true)
                grantUriPermission(packageName, Uri.parse(path),
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(this)
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
        }
    }

    private fun itemClicked(view: View, path: String, hide: Boolean) {
        hideKeyboard()
        if (mIsGetImageIntent || mIsGetVideoIntent || mIsGetAnyIntent) {
            Intent().apply {
                data = Uri.parse(path)
                setResult(Activity.RESULT_OK, this)
            }
            finish()
        } else {
            mWasFullscreenViewOpen = true
            Intent(this, ViewPagerActivity::class.java).apply {
                putExtra(PATH, path)
                putExtra(SHOW_ALL, mShowAll)
                putExtra(SHOW_FAVORITES, mPath == FAVORITES)
                putExtra(SHOW_RECYCLE_BIN, mPath == RECYCLE_BIN)
                putExtra(IS_FROM_GALLERY, true)
                grantUriPermission(packageName, Uri.parse(path),
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(this)
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
        }
    }

    private fun gotMedia(media: ArrayList<ThumbnailItem>, isFromCache: Boolean) {
//        saveJsonToFile(this,Gson().toJson(media))
        mIsGettingMedia = false
        checkLastMediaChanged()
        mMedia = media

        runOnUiThread {
//            media_refresh_layout.isRefreshing = false
            media_empty_text_placeholder.beVisibleIf(media.isEmpty() && !isFromCache)

            if (media_empty_text_placeholder.isVisible()) {
                media_empty_text_placeholder.text = getString(R.string.no_media_with_filters)
            }
//            media_fastscroller.beVisibleIf(media_empty_text_placeholder.isGone())
            setupAdapter()
        }

        mLatestMediaId = getLatestMediaId()
        mLatestMediaDateId = getLatestMediaByDateId()
        if (!isFromCache) {
            val mediaToInsert = (mMedia).filter { it is Medium && it.deletedTS == 0L }.map { it as Medium }
            Thread {
                try {
                    mediaDB.insertAll(mediaToInsert)
                } catch (e: Exception) {
                }
            }.start()
        }

    }


    override fun onItemClick(view: View, medium: String, hide: Boolean) {
        itemClicked(view, medium, hide)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
//        Log.e("MediaActivity : ", currentFocus.toString() + " 00")
//        Log.e("debug", "keyCode " + keyCode + " KeyEvent " + event.toString())
        val keyEvent = event as KeyEvent
        if (keyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
            onBackPressedDispatcher.onBackPressed()
            return false
        }
        return false
    }
}