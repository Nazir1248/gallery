package com.simplemobiletools.gallery.pro.activities

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.format.DateFormat
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.setPadding
import androidx.exifinterface.media.ExifInterface
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import com.simplemobiletools.commons.extensions.beGone
import com.simplemobiletools.commons.extensions.beVisible
import com.simplemobiletools.commons.extensions.beVisibleIf
import com.simplemobiletools.commons.extensions.formatAsResolution
import com.simplemobiletools.commons.extensions.formatSize
import com.simplemobiletools.commons.extensions.getDoesFilePathExist
import com.simplemobiletools.commons.extensions.getDuration
import com.simplemobiletools.commons.extensions.getFileUri
import com.simplemobiletools.commons.extensions.getFilenameFromPath
import com.simplemobiletools.commons.extensions.getIsPathDirectory
import com.simplemobiletools.commons.extensions.getLatestMediaByDateId
import com.simplemobiletools.commons.extensions.getLatestMediaId
import com.simplemobiletools.commons.extensions.getLongValue
import com.simplemobiletools.commons.extensions.getParentPath
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.hideKeyboard
import com.simplemobiletools.commons.extensions.isGif
import com.simplemobiletools.commons.extensions.isGone
import com.simplemobiletools.commons.extensions.isImageFast
import com.simplemobiletools.commons.extensions.isMediaFile
import com.simplemobiletools.commons.extensions.isPortrait
import com.simplemobiletools.commons.extensions.isRawFast
import com.simplemobiletools.commons.extensions.isSvg
import com.simplemobiletools.commons.extensions.isVideoFast
import com.simplemobiletools.commons.extensions.isVideoSlow
import com.simplemobiletools.commons.extensions.isVisible
import com.simplemobiletools.commons.extensions.rescanPaths
import com.simplemobiletools.commons.extensions.showErrorToast
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.extensions.updateLastModified
import com.simplemobiletools.commons.helpers.FAVORITES
import com.simplemobiletools.commons.helpers.IS_FROM_GALLERY
import com.simplemobiletools.commons.helpers.SORT_BY_RANDOM
import com.simplemobiletools.commons.helpers.VIEW_TYPE_GRID
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.commons.models.FileDirItem
import com.simplemobiletools.commons.views.MyGridLayoutManager
import com.simplemobiletools.commons.views.MyRecyclerView
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.Util.CountryLocator
import com.simplemobiletools.gallery.pro.adapters.MediaAdapter
import com.simplemobiletools.gallery.pro.asynctasks.GetMediaAsynctask
import com.simplemobiletools.gallery.pro.databases.GalleryDatabase
import com.simplemobiletools.gallery.pro.databinding.ActivityMediaBinding
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.deleteDBPath
import com.simplemobiletools.gallery.pro.extensions.deleteFromMediaStorePath
import com.simplemobiletools.gallery.pro.extensions.getCachedMedia
import com.simplemobiletools.gallery.pro.extensions.getNavigationBarHeight
import com.simplemobiletools.gallery.pro.extensions.getStatusBarHeight
import com.simplemobiletools.gallery.pro.extensions.handleMediaManagementPrompt
import com.simplemobiletools.gallery.pro.extensions.isDownloadsFolder
import com.simplemobiletools.gallery.pro.extensions.loadImage
import com.simplemobiletools.gallery.pro.extensions.mediaDB
import com.simplemobiletools.gallery.pro.extensions.movePathsInRecycleBin
import com.simplemobiletools.gallery.pro.extensions.shareMediumPath
import com.simplemobiletools.gallery.pro.extensions.shareMediumPaths
import com.simplemobiletools.gallery.pro.extensions.tryDeleteFileDirItem
import com.simplemobiletools.gallery.pro.extensions.updateDBMediaPath
import com.simplemobiletools.gallery.pro.extensions.updateInMediaStore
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
import com.simplemobiletools.gallery.pro.helpers.TYPE_GIFS
import com.simplemobiletools.gallery.pro.helpers.TYPE_IMAGES
import com.simplemobiletools.gallery.pro.helpers.TYPE_PORTRAITS
import com.simplemobiletools.gallery.pro.helpers.TYPE_RAWS
import com.simplemobiletools.gallery.pro.helpers.TYPE_SVGS
import com.simplemobiletools.gallery.pro.helpers.TYPE_VIDEOS
import com.simplemobiletools.gallery.pro.helpers.getPermissionToRequest
import com.simplemobiletools.gallery.pro.interfaces.OnItemClickListener
import com.simplemobiletools.gallery.pro.models.Medium
import com.simplemobiletools.gallery.pro.models.ThumbnailItem
import com.simplemobiletools.gallery.pro.models.ThumbnailSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.internal.notify
import okhttp3.internal.notifyAll
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.lang.reflect.Array
import java.lang.reflect.Type
import java.util.Calendar
import java.util.Locale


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
    private var isCallOnCreate = false
    private lateinit var binding: ActivityMediaBinding
    private var isSelection = false
    private var isItemWithTouch = false
    private var isRunningMultiDelete = false
    private var isRunningRename = false
    private var isForceRefresh = false //TODO: when you release build at that moment change to "false"

    private val pathUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if(isRunningRename){
                return
            }
            Log.e("pathUpdateReceiver ", "call")
            val newPath = intent.getStringExtra("newPath")
            if (newPath != null) {
                val isFromSavedImage = intent.getBooleanExtra("isFromSavedImage",false)
                val originalPath = intent.getStringExtra("originalPath")
                if(isFromSavedImage && originalPath != null){
                    updateSavedImage(newPath,originalPath)
                }else{
                    updateAdapter(newPath)
                }
            }
            val updateMedia = intent.getBooleanExtra("updateMedia",false)
            if(updateMedia){
                getMedia()
            }

            val refreshMedia = intent.getBooleanExtra("refreshMedia",false)
            val refreshPath = intent.getStringExtra("refreshPath")
            if(refreshMedia && refreshPath != null){
                updateRotatedImage(refreshPath)
            }
        }
    }

    companion object {
        var mMedia = ArrayList<ThumbnailItem>()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        isMaterialActivity = true
        super.onCreate(savedInstanceState)
        binding = ActivityMediaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isCallOnCreate = true;
        val intentFilter = IntentFilter("com.update.PATH_UPDATED")
        registerReceiver(pathUpdateReceiver, intentFilter, RECEIVER_NOT_EXPORTED)

        val rootView = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime())
            val keyboardHeight = imeInsets.bottom

            if (keyboardHeight > 0) {
                Log.d("KeyboardHeight", "Keyboard height: $keyboardHeight")
            } else {
                Log.d("KeyboardHeight", "Keyboard is hidden")
            }
            if(binding.renameDialog.relRename.isVisible()){
                updateRenameBackViewPadding(keyboardHeight > 0,keyboardHeight)
            }

            insets
        }

        binding.llMorePopup.beGone()

        binding.mediaGrid.isFocusable = false
        val dummyData = Medium()
        dummyData.headerTitle = ""
        mMedia.add(dummyData)
        binding.mediaGrid.setItemViewCacheSize(10)
        binding.mediaGrid.adapter = null
        setupAdapter()
        binding.mediaGrid.isFocusable = true

        CoroutineScope(Dispatchers.IO).launch {
            val fromFile = readJsonFromFile(applicationContext)
            if (!fromFile.isNullOrEmpty()) {
                val gson = Gson()
                val type = object : TypeToken<List<Medium>>() {}.type
                mMedia = gson.fromJson<List<Medium>>(fromFile, type) as ArrayList<ThumbnailItem>
            }
            withContext(Dispatchers.Main) {
                setupAdapter()
            }
        }

//        Log.e("MediaActivity : ", currentFocus.toString() + " 0")

//        Log.e("MediaActivity : ", getStatusBarHeight(this).toString())
//        Log.e("MediaActivity : ", getNavigationBarHeight(this).toString())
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

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if(binding.deleteSingleDialog.relDelete.isVisible()){
                    closeDeletePopup()
                    return
                }
                if(binding.detailsDialog.relDetails.isVisible()){
                    removeFitWindow()
                    binding.detailsDialog.relDetails.visibility = View.GONE
                    return
                }
                if(binding.relLPMenu.isVisible()){
                    removeFitWindow()
                    binding.relLPMenu.visibility = View.GONE
                    requestFocusOnItem(selectedPos)
                    return
                }
                if(binding.llMorePopup.isVisible()){
                    closeMorePopup()
                    return
                }
                if(binding.relMultiDelete.isVisible()){
                    binding.tvHideMultiDelete.performClick()
                    return
                }
                if(binding.llSelectBottom.isVisible()){
                    binding.relSelectBack.performClick()
                    return
                }
                if(binding.renameDialog.relRename.isVisible()){
                    closeRenamePopup()
                    return
                }
                if(mIsGetImageIntent || mIsGetVideoIntent || mIsGetAnyIntent){
                    finishAffinity()
                }else{
                    finish()
                }
            }
        })

        binding.llLPMenuBack.setOnClickListener {
            removeFitWindow()
            binding.relLPMenu.visibility = View.GONE
            requestFocusOnItem(selectedPos)
        }

        binding.llLPDetails.setOnClickListener {
            binding.relLPMenu.visibility = View.GONE
            requestFocusOnItem(selectedPos)

            setDetailsData(this,selectedLPPath)
        }

        binding.detailsDialog.relDetails.setOnClickListener {
            removeFitWindow()
            binding.detailsDialog.relDetails.beGone()
        }

        binding.llLPDelete.setOnClickListener {
            binding.relLPMenu.visibility = View.GONE
            requestFocusOnItem(selectedPos)

            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.navigationBars())

            binding.deleteSingleDialog.relDelete.beVisible()
        }
        binding.deleteSingleDialog.tvCancel.setOnClickListener {
            closeDeletePopup()
        }
        binding.deleteSingleDialog.tvDelete.setOnClickListener {
            if(binding.llSelectBottom.isVisible()){
                if(isRunningMultiDelete){
                    binding.relMultiDelete.beVisible()
                }else{
                    closeDeletePopup()
                    val mediums = getMediaAdapter()?.getSelectedItems()
                    Log.e("Medium : ", mediums.toString())
                    if (mediums != null) {
                        handleMediaManagementPrompt {
                            multiDeleteConfirmed(mediums)
                        }
                    }
                }
            }else{
                checkDeleteConfirmation()
            }
        }

        binding.deleteSingleDialog.relDeleteBack.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeDeletePopup()
            }
            return@setOnTouchListener false
        }

        binding.llLPRename.setOnClickListener {
            binding.relLPMenu.visibility = View.GONE
            requestFocusOnItem(selectedPos)

            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.navigationBars())

            binding.renameDialog.relRename.beVisible()

            updateRenameBackViewPadding(false,0)

            val oldPath = selectedLPPath

            val fullName = oldPath.getFilenameFromPath()
            val dotAt = fullName.lastIndexOf(".")
            var name = fullName

            if (dotAt > 0) {
                name = fullName.substring(0, dotAt)
            }

            binding.renameDialog.edtFileName.post {
                binding.renameDialog.edtFileName.setText(name)
                binding.renameDialog.edtFileName.setSelection(name.length)
                binding.renameDialog.edtFileName.requestFocus()
            }

            binding.renameDialog.edtFileName.setOnFocusChangeListener { _, hasFocus ->
                if(!hasFocus){
                    hideKeyboard()
                }
            }
        }

        binding.renameDialog.tvCancel.setOnClickListener {
            closeRenamePopup()
        }

        binding.renameDialog.tvRename.setOnClickListener {
            checkMediaManagementAndRename(binding.renameDialog.edtFileName.text.toString())
        }

        binding.renameDialog.relRenameBack.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeRenamePopup()
            }
            return@setOnTouchListener false
        }

        binding.llLPShare.setOnClickListener {
            removeFitWindow()
            binding.relLPMenu.visibility = View.GONE
            requestFocusOnItem(selectedPos)

            shareMediumPath(selectedLPPath)
        }

        binding.llLPSelectMultiple.setOnClickListener {
            removeFitWindow()
            binding.relLPMenu.visibility = View.GONE
            requestFocusOnItem(selectedPos)

            updateSelection()

            val adapter = getMediaAdapter()
            if (adapter != null) {
                if(adapter.isSelection()){
                    binding.mediaGrid.suppressLayout(true)
                    adapter.toggleItemSelection(!adapter.isItemSelected(selectedLPPath),selectedPos)
                    requestFocusOnItem(selectedPos)
                }
            }
        }

        binding.llCamera.setOnClickListener {
            val intent = packageManager.getLaunchIntentForPackage("com.lighko.camera")
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } else {
                val defaultCameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                if (defaultCameraIntent.resolveActivity(packageManager) != null) {
                    startActivity(defaultCameraIntent)
                } else {
                    Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.relMore.setOnClickListener {
            if (binding.llMorePopup.isVisible()) {
                binding.llMorePopup.beGone()
            } else {
                updateMenuDetail()
                binding.llMorePopup.beVisible()
                binding.llSelect.isFocusable = true
                binding.menuFocusTop.isFocusableInTouchMode = true
                binding.menuFocusTop.isFocusable = true
                binding.menuFocusTop.requestFocus()
                binding.menuFocusTop.isFocusableInTouchMode = false
            }
        }

        binding.llSelect.setOnClickListener {
            binding.llMorePopup.beGone()
            updateSelection()
        }

        binding.relSelectBack.setOnClickListener {
            cancelSelection()
        }

        binding.llSelectShare.setOnClickListener {
            val count = getMediaAdapter()?.getSelectedCount() ?: 0
            if(count > 0){
                val paths = getMediaAdapter()?.getSelectedPaths()
                Log.e("Paths : ", paths.toString())
                if (paths != null) {
                    shareMediumPaths(paths)
                }
            }
        }

        binding.llSelectDelete.setOnClickListener {
            val count = getMediaAdapter()?.getSelectedCount() ?: 0
            if(count > 0){
                refreshWindows()

                addFitWindows()

                WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.navigationBars())

                binding.deleteSingleDialog.relDelete.beVisible()
            }

//            if(isRunningMultiDelete){
//                binding.relMultiDelete.beVisible()
//            }else{
//                val mediums = getMediaAdapter()?.getSelectedItems()
//                Log.e("Medium : ", mediums.toString())
//                if (mediums != null) {
//                    handleMediaManagementPrompt {
//                        multiDeleteConfirmed(mediums)
//                    }
//                }
//            }
        }

        binding.tvCancelMultiDelete.setOnClickListener {
            isRunningMultiDelete = false
            binding.relMultiDelete.beGone()
        }

        binding.tvHideMultiDelete.setOnClickListener {
            binding.relMultiDelete.beGone()
        }

        binding.llBackMultiDelete.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                binding.tvHideMultiDelete.performClick()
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
    }

    private fun updateSelection(){
        binding.mediaGrid.isFocusable = true

        isSelection = getMediaAdapter()?.isSelection() ?: false
        val totalCount = getMediaAdapter()?.getTotalItemCount() ?: 0
        val count = getMediaAdapter()?.getSelectedCount() ?: 0
        if(isSelection){
            if(totalCount != count){
                getMediaAdapter()?.selectAllItem()
            }else{
                getMediaAdapter()?.deSelectAllItem()
            }
        }else{
            if(totalCount > 0){
                getMediaAdapter()?.updateSelection()
                binding.relCameraMain.beGone()
                binding.llSelectBottom.beVisible()
                binding.tvSelected.beVisible()
                if(count > 0){
                    binding.relBottomShareDelete.beVisible()
                }else{
                    binding.relBottomShareDelete.beGone()
                }
            }
        }
        binding.mediaGrid.isFocusable = false
    }

    private fun cancelSelection(){
        binding.mediaGrid.isFocusable = true

        getMediaAdapter()?.updateSelection()
        binding.relCameraMain.beVisible()
        binding.llSelectBottom.beGone()
        binding.tvSelected.beGone()
        binding.relBottomShareDelete.beGone()
        getMediaAdapter()?.removeSelection()

        binding.mediaGrid.isFocusable = false
    }

    private fun requestFocusOnItem(position: Int) {
        binding.mediaGrid.clearFocus()

        binding.mediaGrid.post {

            val viewHolder = binding.mediaGrid.findViewHolderForAdapterPosition(position)
            viewHolder?.itemView?.let { itemView ->
                if(!isItemWithTouch){
                    itemView.isFocusableInTouchMode = true
                    itemView.isFocusable = true
                    itemView.requestFocus()
                    itemView.isFocusableInTouchMode = false
                }
                binding.mediaGrid.smoothScrollToPosition(position)
            }

            binding.mediaGrid.suppressLayout(false)
        }
    }

    private fun updateMenuDetail(){
        val isSelection = getMediaAdapter()?.isSelection() ?: false
        if(isSelection){
            val count = getMediaAdapter()?.getSelectedCount() ?: 0
            val totalCount = getMediaAdapter()?.getTotalItemCount() ?: 0
            Log.e("updateMenuDetail : ", "$count $totalCount")
            if(totalCount != count){
                binding.ivSelect.setImageResource(R.drawable.ic_menu_select_all)
                binding.tvSelect.text = "Select all"
            }else{
                binding.ivSelect.setImageResource(R.drawable.ic_menu_deselect_all)
                binding.tvSelect.text = "Deselect all"
            }
        }else{
            binding.ivSelect.setImageResource(R.drawable.ic_menu_select)
            binding.tvSelect.text = "Select"
        }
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

    override fun onStart() {
        super.onStart()
        mTempShowHiddenHandler.removeCallbacksAndMessages(null)
    }

    override fun onResume() {
        super.onResume()
        updateMenuColors()

        refreshWindows()

//        if (mShowAll) {
////            registerFileUpdateListener()
//            getMedia()
//        }

        ensureBackgroundThread {
            val media = mediaDB.getAll()
            if(media.isNotEmpty()){
                val mediaFetcher = MediaFetcher(this)
                mediaFetcher.sortMedia(media as ArrayList<Medium>, config.getFolderSorting(SHOW_ALL))
                val newMedia = mediaFetcher.groupMediaTitle(media, "")
                val oldMedia = mMedia.clone() as ArrayList<ThumbnailItem>
                Log.e("onResume ", "1 " + oldMedia.size + " " + newMedia.size)
                if(newMedia.isNotEmpty() && oldMedia.size != newMedia.size){
                    saveJsonToFile(this,Gson().toJson(newMedia))
                    gotMedia(newMedia as ArrayList<ThumbnailItem>,true)
                }
//                val newMedia1 = mediaFetcher.groupMediaTitle(media, "")
//                saveJsonToFile(this,Gson().toJson(newMedia1))
            }
//            else{
//                runOnUiThread {
//                    tryLoadGallery()
//                }
//            }
        }

//        media_refresh_layout.isEnabled = config.enablePullToRefresh
        getMediaAdapter()?.apply {
            dateFormat = config.dateFormat
            timeFormat = getTimeFormat()
        }

        // do not refresh Random sorted files after opening a fullscreen image and going Back
        val isRandomSorting = config.getFolderSorting(mPath) and SORT_BY_RANDOM != 0
        if (mMedia.isEmpty() || !isRandomSorting || (isRandomSorting && !mWasFullscreenViewOpen)) {
            tryLoadGallery()
        }
        isCallOnCreate = false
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

    override fun onPause() {
        super.onPause()
        mIsGettingMedia = false
//        media_refresh_layout.isRefreshing = false
        storeStateVariables()
        mLastMediaHandler.removeCallbacksAndMessages(null)

        if (mMedia.isEmpty()) {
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

    private fun addFitWindows(){
        updateMenuColors()

        window.navigationBarColor = Color.TRANSPARENT
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding.relGrid.setPadding(0,getStatusBarHeight(this),0,0)
        binding.relBottomBar.setPadding(0,0,0,getNavigationBarHeight(this))
    }

    private fun removeFitWindow(){
        updateMenuColors()

        WindowCompat.setDecorFitsSystemWindows(window, true)
        binding.relGrid.setPadding(0,0,0,0)
        binding.relBottomBar.setPadding(0,0,0,0)
    }

    private fun updateMenuColors() {
        updateStatusbarColor(resources.getColor(R.color.bg_app))
        updateNavigationBarColor(resources.getColor(R.color.bg_app))
    }

    private fun storeStateVariables() {
        mStoredTextColor = resources.getColor(com.simplemobiletools.commons.R.color.md_grey_black)
        mStoredPrimaryColor = resources.getColor(com.simplemobiletools.commons.R.color.md_grey_black)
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
//                setupGridLayoutManager()
            } else {
                toast(com.simplemobiletools.commons.R.string.no_storage_permissions)
                finish()
            }
        }
    }

    private fun getMediaAdapter() = binding.mediaGrid.adapter as? MediaAdapter

    private fun setupAdapter() {
        if(isDestroyed){
            return
        }
        if (!mShowAll && isDirEmpty()) {
            return
        }

//        Log.e("setupAdapter : ", mMedia.clone().toString())
        val currAdapter = binding.mediaGrid.adapter
        if (currAdapter == null) {
            MediaAdapter(
                this,
                mMedia.clone() as ArrayList<ThumbnailItem>,
                null,
                mIsGetImageIntent || mIsGetVideoIntent || mIsGetAnyIntent,
                mAllowPickingMultiple,
                mPath,
                binding.mediaGrid,
                this
            ) { it, adapterPosition ->
                if (it is Medium && !isFinishing) {
                    itemClicked(it.path, adapterPosition)
                }
            }.apply {
                setupZoomListener(mZoomListener)
                binding.mediaGrid.adapter = this
//                media_grid.isFocusable = false
            }
            setupGridLayoutManager()
            handleGridSpacing()
        } else {
            if(binding.relLPMenu.isGone()){
                (currAdapter as MediaAdapter).updateMedia(mMedia)
                handleGridSpacing()
            }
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
        if(isDestroyed){
            return
        }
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
                    Log.e("startAsyncTask ", "1 " + oldMedia.size + " " + newMedia.size)
                    mLoadingAsync = false
                    if(oldMedia.size != (newMedia.size + 1) || isForceRefresh){
                        Log.e("startAsyncTask ", "2")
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
                    }else{
                        mIsGettingMedia = false
                    }
                } catch (e: Exception) {
                    mLoadingAsync = false
                }
            }
        }

        mCurrAsyncTask!!.startFetching()
    }

    fun updateRotatedImage(newPath: String){
        if (isDestroyed) {
            return
        }
        ensureBackgroundThread {
            try {
                val file = File(newPath)
                if (!file.exists()) {
                    Log.e("updateRotatedImage", "File does not exist: $newPath")
                    return@ensureBackgroundThread
                }

                runOnUiThread {
                    val index = mMedia.indexOfFirst { it is Medium && it.path == newPath }
                    if (index != -1 && mMedia[index] is Medium) {
                        val oldMedium = mMedia[index] as Medium
                        mMedia[index] = oldMedium.copy(
                            path = newPath,
                            name = file.name,
                            modified = file.lastModified(),
                            size = file.length()
                        )
                    }

                    val adapter = getMediaAdapter()
                    if (adapter != null) {
                        adapter.notifyItemChanged(index)
                        adapter.rotatedImagePaths.add(newPath)
                        handleGridSpacing(mMedia)
                    }
                }
            } catch (e: Exception) {
                Log.e("updateRotatedImage", "Error: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    private fun updateSavedImage(newPath: String, originalPath: String){
        if (isDestroyed) {
            return
        }
        ensureBackgroundThread {
            try {
                val file = File(newPath)
                if (!file.exists()) {
                    Log.e("updateSavedImage", "File does not exist: $newPath")
                    return@ensureBackgroundThread
                }

                runOnUiThread {
                    val index = mMedia.indexOfFirst { it is Medium && it.path == originalPath }
                    if (index != -1 && mMedia[index] is Medium) {
                        val oldMedium = mMedia[index] as Medium
                        mMedia[index] = oldMedium.copy(
                            path = newPath,
                            name = file.name,
                            modified = file.lastModified(),
                            size = file.length()
                        )
                    }

                    val adapter = getMediaAdapter()
                    if (adapter != null) {
                        adapter.updateMedia(mMedia)
                        handleGridSpacing(mMedia)
                    }

//                    saveJsonToFile(this@MediaActivity, Gson().toJson(mMedia))
                }
            } catch (e: Exception) {
                Log.e("updateSavedImage", "Error: ${e.message}")
                e.printStackTrace()
            }
        }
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

        if(isDestroyed){
            return
        }
        ensureBackgroundThread {
            val media = mediaDB.getAll()
            if(media.isNotEmpty()){
                val mediaFetcher = MediaFetcher(this)
                mediaFetcher.sortMedia(media as ArrayList<Medium>, config.getFolderSorting(SHOW_ALL))
                val newMedia = mediaFetcher.groupMediaTitle(media, "")
                val oldMedia = mMedia.clone() as ArrayList<ThumbnailItem>
                if(newMedia.isNotEmpty() && oldMedia.size != newMedia.size){
                    saveJsonToFile(this,Gson().toJson(newMedia))
                    gotMedia(newMedia as ArrayList<ThumbnailItem>,true)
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
                binding.mediaEmptyTextPlaceholder.setText(com.simplemobiletools.commons.R.string.no_items_found)
                binding.mediaEmptyTextPlaceholder.beVisible()
            } else {
                finish()
            }

            true
        } else {
            false
        }
    }

    private fun setupGridLayoutManager() {
        val layoutManager = binding.mediaGrid.layoutManager as MyGridLayoutManager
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
        if(!isCallOnCreate){
            binding.mediaGrid.isFocusable = false
            binding.mediaGrid.adapter?.notifyDataSetChanged()
//            media_grid.post {
//                val viewHolder = media_grid.findViewHolderForAdapterPosition(2)
//                viewHolder?.itemView?.requestFocus()
//            }
        }
    }

    private fun handleGridSpacing(media: ArrayList<ThumbnailItem> = mMedia) {
        val viewType = config.getFolderViewType(if (mShowAll) SHOW_ALL else mPath)
        if (viewType == VIEW_TYPE_GRID) {
            val spanCount = config.mediaColumnCnt
            val spacing = 0
            val useGridPosition = media.firstOrNull() is ThumbnailSection

            var currentGridDecoration: GridSpacingItemDecoration? = null
            if (binding.mediaGrid.itemDecorationCount > 0) {
                currentGridDecoration =
                    binding.mediaGrid.getItemDecorationAt(0) as GridSpacingItemDecoration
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
                    binding.mediaGrid.removeItemDecoration(currentGridDecoration)
                }
                binding.mediaGrid.addItemDecoration(newGridDecoration)
            }
        }
    }

    private fun itemClicked(path: String, pos: Int) {
        isItemWithTouch = true
        hideKeyboard()
        val adapter = getMediaAdapter()
        if (adapter != null) {
            if(adapter.isSelection()){
                adapter.toggleItemSelection(!adapter.isItemSelected(path),pos)
                return
            }
        }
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
//                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
        }
    }

    private fun itemClicked(view: View, path: String, pos: Int) {
        isItemWithTouch = false
        hideKeyboard()
        val adapter = getMediaAdapter()
        if (adapter != null) {
            if(adapter.isSelection()){
                adapter.toggleItemSelection(!adapter.isItemSelected(path),pos)
                return
            }
        }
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
//                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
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
            binding.mediaEmptyTextPlaceholder.beVisibleIf(media.isEmpty() && !isFromCache)

            if (binding.mediaEmptyTextPlaceholder.isVisible()) {
                binding.mediaEmptyTextPlaceholder.text = getString(R.string.no_media_with_filters)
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
                    mediaDB.deleteAll()
                    mediaDB.insertAll(mediaToInsert)
                } catch (e: Exception) {
                }
            }.start()
        }

    }

    override fun onUpdateSelected(count: Int) {
        binding.tvSelected.text = "$count Selected"
        if(binding.llSelectBottom.isVisible()){
            if(count > 0){
                binding.relBottomShareDelete.beVisible()
            }else{
                binding.relBottomShareDelete.beGone()
            }
        }
    }

    override fun onItemClick(view: View, medium: String, position: Int) {
        itemClicked(view, medium, position)
    }

    override fun onItemLongPress(path: String, medium: Medium, position: Int, isDpad: Boolean) {
        Log.e("Selected Pos : ", position.toString())
        val adapter = getMediaAdapter()
        if (adapter != null) {
            if(adapter.isSelection()){
                adapter.toggleItemSelection(!adapter.isItemSelected(path),position)
                return
            }
        }

        isItemWithTouch = !isDpad
        addFitWindows()
        selectedPos = position
        selectedLPPath = path
        selectedLPMedium = medium
        binding.relLPMenu.visibility = View.VISIBLE
        binding.mediaGrid.suppressLayout(true)
        if(isDpad){
            binding.llLPShare.isFocusableInTouchMode = true
            binding.llLPShare.isFocusable = true
            binding.llLPShare.requestFocus()
            binding.llLPShare.isFocusableInTouchMode = false
        }else{
            binding.llLPMenuFocusTop.isFocusableInTouchMode = true
            binding.llLPMenuFocusTop.isFocusable = true
            binding.llLPMenuFocusTop.requestFocus()
            binding.llLPMenuFocusTop.isFocusableInTouchMode = false
        }
        loadImage(
            medium.type,
            path,
            binding.ivLPImage,
            false,
            false,
            false,
            3,
            medium.getKey(),
            ArrayList<String>()
        )

        getAddressOffline(path)
    }

    private var addressInfo = ""
    private var selectedLPPath = ""
    private var selectedLPMedium: Medium? = null
    private var selectedPos = -1
    private fun setDetailsData(context: Context?, path: String){
        binding.detailsDialog.relDetails.beVisible()
        binding.detailsDialog.llDuration.beGone()
        binding.detailsDialog.llLocation.beGone()
        if (context != null) {
            Glide.with(context).load(path).diskCacheStrategy(DiskCacheStrategy.ALL)
                .skipMemoryCache(false).into(binding.detailsDialog.mediumThumbnail)

            val fileDirItem =
                FileDirItem(path, path.getFilenameFromPath(), context.getIsPathDirectory(path))
            binding.detailsDialog.tvIvName.text = fileDirItem.name.toString()
            binding.detailsDialog.tvSize.text = fileDirItem.getProperSize(this, true).formatSize()
            binding.detailsDialog.tvResolution.text =
                fileDirItem.getResolution(this)?.formatAsResolution().toString()
            if (!fileDirItem.isDirectory) {
                val projection = arrayOf(MediaStore.Images.Media.DATE_MODIFIED)
                val uri = MediaStore.Files.getContentUri("external")
                val selection = "${MediaStore.MediaColumns.DATA} = ?"
                val selectionArgs = arrayOf(path)
                val cursor =
                    this.contentResolver.query(uri, projection, selection, selectionArgs, null)
                cursor?.use {
                    if (cursor.moveToFirst()) {
                        val dateModified =
                            cursor.getLongValue(MediaStore.Images.Media.DATE_MODIFIED) * 1000L
                        updateLastModified(path, dateModified)
                    } else {
                        updateLastModified(path, fileDirItem.getLastModified(this))
                    }
                }
                binding.detailsDialog.tvLastModified.text =
                    fileDirItem.getLastModified(this).formatDate(this)
            }
            binding.detailsDialog.tvPath.text = path

//            val address = getAddressFromLatLong(path)
//
//            if(address.isNotEmpty()){
//                llLocation.beVisible()
//                tvLocation.text = address
//            }

            if (addressInfo.isNotEmpty()) {
                binding.detailsDialog.llLocation.beVisible()
                binding.detailsDialog.tvLocation.text = addressInfo
            }else{
                getAddressOffline(path)
            }

            if(fileDirItem.path.isVideoSlow()){
                binding.detailsDialog.llDuration.beVisible()
                binding.detailsDialog.tvDuration.text = fileDirItem.getDuration(this)
            }
        }
    }

    private fun getAddressOffline(path: String) : String {
        var latitude : Double? = null
        var longitude :Double? = null

        val exif = try {
            ExifInterface(path)
        } catch (e: Exception) {
            return ""
        }

        val latLon = exif.latLong

        latLon?.let {
            if (it.isNotEmpty()){
                latitude = it[0]
                longitude = it[1]
            }
        }

        if (latitude == null){
            return ""
        }

        val thread: Thread = object : Thread() {
            override fun run() {
                try {
                    val countryLocator = CountryLocator(this@MediaActivity)
                    val country = countryLocator.getCountryFromLatLon(
                        latitude!!,
                        longitude!!
                    )
                    addressInfo = country
                }catch (e: IOException){
                    e.printStackTrace()
                }finally {
                    runOnUiThread {
                        if (binding.detailsDialog.relDetails.isVisible()) {
                            if (addressInfo.isNotEmpty()) {
                                binding.detailsDialog.llLocation.beVisible()
                                binding.detailsDialog.tvLocation.text = addressInfo
                            }
                        }
                    }
                }
            }
        }
        thread.start()

        return ""
    }

    private fun Long.formatDate(
        context: Context, dateFormat: String? = null, timeFormat: String? = null
    ): String {
        val cal = Calendar.getInstance(Locale.ENGLISH)
        val useDateFormat = "MMM dd yyyy"
        val useTimeFormat = timeFormat ?: context.getTimeFormat()
        cal.timeInMillis = this
        return DateFormat.format("$useDateFormat • $useTimeFormat", cal).toString()
    }

    private fun closeMorePopup() {
        binding.llMorePopup.beGone()
    }

    private fun updateRenameBackViewPadding(isUpdate: Boolean, updatePadding: Int){
        val padding = resources.getDimension(R.dimen.back_view_padding).toInt()
        if(isUpdate){
            binding.renameDialog.shadowContentView.setPadding(padding,padding,padding,updatePadding + 20)
        }else{
            binding.renameDialog.shadowContentView.setPadding(padding)
        }
    }

    private fun closeRenamePopup() {
        hideKeyboard()
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        binding.renameDialog.relRename.beGone()
        refreshWindows()

        binding.renameDialog.edtFileName.clearFocus()
        binding.mediaGrid.isFocusableInTouchMode = true
        binding.mediaGrid.isFocusable = true
        binding.mediaGrid.requestFocus()
        binding.mediaGrid.isFocusableInTouchMode = false
    }

    private fun closeDeletePopup() {
        removeFitWindow()
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        binding.deleteSingleDialog.relDelete.beGone()
        refreshWindows()
    }

    private fun checkDeleteConfirmation() {
        if (selectedLPPath.isEmpty()) {
            return
        }

        handleMediaManagementPrompt {
            deleteConfirmed()
        }
    }

    private fun deleteConfirmed() {
        val path = selectedLPPath
        if (getIsPathDirectory(path) || !path.isMediaFile()) {
            return
        }
//        try {
//            //remove deleted item from mMedia when open photos app in third party
//            ensureBackgroundThread {
//                mMedia.removeAll { it is Medium && it.path == path }
//            }
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
        val fileDirItem = selectedLPMedium?.toFileDirItem()
        if (fileDirItem != null) {
            handleDeletion(fileDirItem)
        }
    }

    private fun handleDeletion(fileDirItem: FileDirItem) {
        tryDeleteFileDirItem(fileDirItem, false, true) {
            if(selectedPos != -1){
                mMedia.removeAt(selectedPos)
                var isPrevThumb = false
                var isNextThumb = false
                val previousPos = selectedPos - 1
                if(previousPos >= 0 && previousPos < mMedia.size){
                    if(getMediaAdapter()?.isASectionTitle(previousPos) == true){
                        isPrevThumb = true
                    }
                }
                val nextPos = selectedPos + 1
                if(nextPos >= 0 && nextPos < mMedia.size){
                    if(getMediaAdapter()?.isASectionTitle(nextPos) == true){
                        isNextThumb = true
                    }
                }
                if(isPrevThumb && isNextThumb){
                    mMedia.removeAt(previousPos)
                }
                getMediaAdapter()?.updateMedia(mMedia)
            }
            closeDeletePopup()
            if (mMedia.isEmpty()) {
                deleteDirectoryIfEmpty()
//                finish()
            }
        }
    }

    private fun multiDeleteConfirmed(mediums: ArrayList<Medium>) {
        isRunningMultiDelete = true
        val totalCount = mediums.size
        var count = 0

        binding.relMultiDelete.beVisible()
        binding.tvCountMultiDelete.text = "0 / $totalCount"
        binding.tvPercentMultiDelete.text = "0%"
        binding.progressMultiDelete.setMax(totalCount)

        fun deleteNext(index: Int) {
            if (!isRunningMultiDelete || index >= totalCount) {
                Log.e("Delete : ", "Delete Done")
                isRunningMultiDelete = false
                cancelSelection()
                binding.relMultiDelete.beGone()
                getMediaAdapter()?.updateMedia(mMedia)

                if (mMedia.isEmpty()) {
                    deleteDirectoryIfEmpty()
//                    finish()
                }
                return
            }

            val medium = mediums[index]

            val selectedPos = mMedia.indexOfFirst { (it as? Medium)?.path?.hashCode() == medium.path.hashCode() }

            tryDeleteFileDirItem(medium.toFileDirItem(), false, true) {
                if (selectedPos != -1) {
                    mMedia.removeAt(selectedPos)

                    var isPrevThumb = false
                    var isNextThumb = false

                    val previousPos = selectedPos - 1
                    if (previousPos >= 0 && previousPos < mMedia.size) {
                        if (isASectionTitle(previousPos)) {
                            isPrevThumb = true
                        }
                    }

                    val nextPos = selectedPos + 1
                    if (nextPos >= 0 && nextPos < mMedia.size) {
                        if (isASectionTitle(nextPos)) {
                            isNextThumb = true
                        }
                    }

                    if (isPrevThumb && isNextThumb) {
                        mMedia.removeAt(previousPos)
                    }
                }

                count++
                binding.progressMultiDelete.setProgress(count)
                binding.tvCountMultiDelete.text = "$count / $totalCount"
                val percentage = (count.toDouble() / totalCount.toDouble()) * 100
                binding.tvPercentMultiDelete.text = "${percentage.toInt()}%"
                Log.e("Delete : ", "Delete $count")

                // ✅ Call next deletion only after current one completes
                deleteNext(index + 1)
            }
        }

        // Start the chain
        deleteNext(0)
    }

    private fun isASectionTitle(position: Int): Boolean {
        val tmbItem = mMedia.getOrNull(position)
        if (tmbItem is Medium) {
            if(tmbItem.headerTitle.isNotEmpty()){
                return true
            }
        }else if (tmbItem is ThumbnailSection){
            return mMedia.getOrNull(position) is ThumbnailSection
        }
        return false
    }

    private fun checkMediaManagementAndRename(newName: String) {
        handleMediaManagementPrompt {
            isRunningRename = true
            closeRenamePopup()
            val oldPath = selectedLPPath

            val fullName = oldPath.getFilenameFromPath()
            val dotAt = fullName.lastIndexOf(".")
            var extension = ""

            if (dotAt > 0) {
                extension = fullName.substring(dotAt + 1)
            }

            val newPath = "${oldPath.getParentPath()}/$newName.$extension"

            Log.d("Paths : ", "$oldPath $newPath")
            renameFile(oldPath, newPath)
        }
    }















//    private fun renameFile(oldPath: String, newPath: String) {
//        val currentTime = System.currentTimeMillis()
//        // Standard EXIF date format: "yyyy:MM:dd HH:mm:ss"
//        val exifDateFormat = java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", java.util.Locale.ENGLISH)
//        val formattedDate = exifDateFormat.format(java.util.Date(currentTime))
//        val newName = newPath.getFilenameFromPath()
//
//        ensureBackgroundThread {
//            updateInMediaStore(oldPath, newPath) {
//                val newFile = File(newPath)
//
//                // 1. Update the filesystem date
//                newFile.setLastModified(currentTime)
//
//                // 2. Overwrite Internal Metadata (The fix for screenshots)
//                try {
//                    // Ensure you use the Correct Constant Names (No underscores in TAG_DATETIME)
//                    val exif = androidx.exifinterface.media.ExifInterface(newPath)
//                    exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME, formattedDate)
//                    exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL, formattedDate)
//                    exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_DIGITIZED, formattedDate)
//                    exif.saveAttributes()
//                } catch (e: Exception) {
//                    Log.e("RenameFix", "Exif update failed: ${e.message}")
//                }
//
//                rescanPaths(arrayListOf(oldPath, newPath)) {
//                    // Wait a moment for the system scanner to see the new EXIF data
//                    Thread.sleep(500)
//
//                    deleteFromMediaStorePath(oldPath)
//                    deleteDBPath(oldPath)
//
//                    // 3. Create the object forcing Today's time
//                    val newMedium = Medium(
//                        id = null,
//                        name = newName,
//                        path = newPath,
//                        parentPath = newFile.parent ?: "",
//                        modified = currentTime,
//                        taken = currentTime,
//                        size = newFile.length(),
//                        type = getTypeFromPath(newPath),
//                        videoDuration = 0,
//                        isFavorite = false,
//                        deletedTS = 0L,
//                        mediaStoreId = 0L
//                    )
//
//                    // 4. Update internal DB
//                    mediaDB.insert(newMedium)
//                    isRunningRename = false
//
//                    runOnUiThread {
//                        // 5. Clean list and refresh UI
//                        mMedia.removeAll { it is Medium && it.path == oldPath }
//
//                        // This re-runs the grouping logic in MediaFetcher
//                        getMedia()
//
//                        getMediaAdapter()?.updateMedia(mMedia)
//                        handleGridSpacing(mMedia)
//                        toast("Renamed to $newName")
//                    }
//                }
//            }
//        }
//    }






    private fun renameFile(oldPath: String, newPath: String) {
//        val currentTimeMillis = System.currentTimeMillis()
//        val nowSeconds = currentTimeMillis / 1000
//        val newName = newPath.getFilenameFromPath()
//
//        ensureBackgroundThread {
//            val oldFile = File(oldPath)
//            val newFile = File(newPath)
//            val uri = getFileUri(oldPath)
//
//            if (oldFile.renameTo(newFile)) {
//                newFile.setLastModified(currentTimeMillis)
//
//                // 1. Force System MediaStore update
//                if (uri != null) {
//                    val values = ContentValues().apply {
//                        put(MediaStore.MediaColumns.DATA, newPath)
//                        put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
//                        put(MediaStore.MediaColumns.DATE_MODIFIED, nowSeconds)
//                        put(MediaStore.Images.Media.DATE_TAKEN, currentTimeMillis)
//                    }
//                    try { contentResolver.update(uri, values, null, null) } catch (e: Exception) {}
//                }
//
//                // 2. Room Database Sync
//                // Delete old path immediately to prevent Primary Key conflicts
//                mediaDB.deleteMediumPath(oldPath)
//
//                val newMedium = Medium(
//                    id = null,
//                    name = newName,
//                    path = newPath,
//                    parentPath = newFile.parent ?: "",
//                    modified = nowSeconds,
//                    taken = currentTimeMillis, // This fixes the Screenshot grouping issue
//                    size = newFile.length(),
//                    type = getTypeFromPath(newPath),
//                    videoDuration = if (newPath.isVideoFast()) (getDuration(newPath) ?: 0) else 0,
//                    isFavorite = false,
//                    deletedTS = 0L,
//                    mediaStoreId = 0L
//                )
//                mediaDB.insert(newMedium)
//
//                // 3. Handle UI and Cache on Main Thread
//                runOnUiThread {
//                    if (!isFinishing && !isDestroyed) {
//                        // Remove old item from current memory
//                        mMedia.removeAll { it is Medium && it.path == oldPath }
//
//                        // CRITICAL: Delete the JSON cache file so getMedia() pulls fresh data
//                        deleteFile(applicationContext)
//
//                        // Reset flags to allow a fresh fetch
//                        mIsGettingMedia = false
//                        isRunningRename = false
//
//                        // Re-run grouping logic
//                        getMedia()
//
//                        toast("Renamed to $newName")
//                    }
//                }
//
//                // 4. Background system rescan
//                rescanPaths(arrayListOf(newPath)) {}
//            }
//        }
    }






























    private fun getTypeFromPath(path: String): Int {
        return when {
            path.isVideoFast() -> TYPE_VIDEOS
            path.isGif() -> TYPE_GIFS
            path.isSvg() -> TYPE_SVGS
            path.isRawFast() -> TYPE_RAWS
            path.isPortrait() -> TYPE_PORTRAITS
            else -> TYPE_IMAGES
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
//        Log.e("MediaActivity : ", currentFocus.toString() + " 00")
//        Log.e("debug", "keyCode " + keyCode + " KeyEvent " + event.toString())
        val keyEvent = event as KeyEvent
        if (keyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
            onBackPressedDispatcher.onBackPressed()
            return false
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_SOFT_LEFT) {
            if(binding.deleteSingleDialog.relDelete.isVisible()){
                binding.deleteSingleDialog.tvCancel.performClick()
                return false
            }else if(binding.renameDialog.relRename.isVisible()){
                binding.renameDialog.tvCancel.performClick()
                return false
            }else if(binding.relMultiDelete.isVisible()){
                binding.tvCancelMultiDelete.performClick()
                return false
            }else if(binding.llSelectBottom.isVisible()){
                binding.llSelectShare.performClick()
                return false
            }else if(binding.relCameraMain.isVisible()){
                binding.llCamera.performClick()
                return false
            }
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_SOFT_RIGHT) {
            if(binding.deleteSingleDialog.relDelete.isVisible()){
                binding.deleteSingleDialog.tvDelete.performClick()
                return false
            }else if(binding.renameDialog.relRename.isVisible()){
                binding.renameDialog.tvRename.performClick()
                return false
            }else if(binding.relMultiDelete.isVisible()){
                binding.tvHideMultiDelete.performClick()
                return false
            }else if(binding.llSelectBottom.isVisible()){
                binding.llSelectDelete.performClick()
                return false
            }
        }
        if (keyEvent.keyCode == KeyEvent.KEYCODE_MENU) {
            if (binding.llMorePopup.isVisible()) {
                binding.llMorePopup.beGone()
            } else {
                updateMenuDetail()
                binding.llMorePopup.beVisible()
                binding.llSelect.isFocusableInTouchMode = true
                binding.llSelect.isFocusable = true
                binding.llSelect.requestFocus()
                binding.llSelect.isFocusableInTouchMode = false
            }
            return false
        }
        return false
    }
}