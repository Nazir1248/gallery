package com.simplemobiletools.gallery.pro.activities

import android.animation.Animator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.database.Cursor
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.Images
import android.text.format.DateFormat
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.NonNull
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.setPadding
import androidx.exifinterface.media.ExifInterface
import androidx.viewpager.widget.ViewPager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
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
import com.simplemobiletools.commons.extensions.getLongValue
import com.simplemobiletools.commons.extensions.getParentPath
import com.simplemobiletools.commons.extensions.getResolution
import com.simplemobiletools.commons.extensions.getStringValue
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.hasPermission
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
import com.simplemobiletools.commons.extensions.navigationBarHeight
import com.simplemobiletools.commons.extensions.onGlobalLayout
import com.simplemobiletools.commons.extensions.recycleBinPath
import com.simplemobiletools.commons.extensions.rescanPaths
import com.simplemobiletools.commons.extensions.scanPathRecursively
import com.simplemobiletools.commons.extensions.showErrorToast
import com.simplemobiletools.commons.extensions.statusBarHeight
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.extensions.updateLastModified
import com.simplemobiletools.commons.helpers.FAVORITES
import com.simplemobiletools.commons.helpers.IS_FROM_GALLERY
import com.simplemobiletools.commons.helpers.NOMEDIA
import com.simplemobiletools.commons.helpers.REAL_FILE_PATH
import com.simplemobiletools.commons.helpers.SORT_BY_RANDOM
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.commons.models.FileDirItem
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.Util.Blur.BlurAlgorithm
import com.simplemobiletools.gallery.pro.Util.Blur.RenderEffectBlur
import com.simplemobiletools.gallery.pro.Util.Blur.RenderScriptBlur
import com.simplemobiletools.gallery.pro.Util.CountryLocator
import com.simplemobiletools.gallery.pro.activities.MediaActivity.Companion.mMedia
import com.simplemobiletools.gallery.pro.adapters.MyPagerAdapter
import com.simplemobiletools.gallery.pro.asynctasks.GetMediaAsynctask
import com.simplemobiletools.gallery.pro.databinding.ActivityMediumBinding
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.deleteDBPath
import com.simplemobiletools.gallery.pro.extensions.deleteFromMediaStorePath
import com.simplemobiletools.gallery.pro.extensions.handleMediaManagementPrompt
import com.simplemobiletools.gallery.pro.extensions.isDownloadsFolder
import com.simplemobiletools.gallery.pro.extensions.mediaDB
import com.simplemobiletools.gallery.pro.extensions.movePathsInRecycleBin
import com.simplemobiletools.gallery.pro.extensions.setAs
import com.simplemobiletools.gallery.pro.extensions.setAsWallpaper
import com.simplemobiletools.gallery.pro.extensions.shareMediumPath
import com.simplemobiletools.gallery.pro.extensions.tryDeleteFileDirItem
import com.simplemobiletools.gallery.pro.extensions.updateDBMediaPath
import com.simplemobiletools.gallery.pro.extensions.updateInMediaStore
import com.simplemobiletools.gallery.pro.fragments.PhotoFragment
import com.simplemobiletools.gallery.pro.fragments.ViewPagerFragment
import com.simplemobiletools.gallery.pro.helpers.DefaultPageTransformer
import com.simplemobiletools.gallery.pro.helpers.IS_FOR_SET_WALLPAPER
import com.simplemobiletools.gallery.pro.helpers.IS_VIEW_INTENT
import com.simplemobiletools.gallery.pro.helpers.MEDIUM
import com.simplemobiletools.gallery.pro.helpers.PATH
import com.simplemobiletools.gallery.pro.helpers.PORTRAIT_PATH
import com.simplemobiletools.gallery.pro.helpers.RECYCLE_BIN
import com.simplemobiletools.gallery.pro.helpers.ROTATE_BY_ASPECT_RATIO
import com.simplemobiletools.gallery.pro.helpers.ROTATE_BY_DEVICE_ROTATION
import com.simplemobiletools.gallery.pro.helpers.ROTATE_BY_SYSTEM_SETTING
import com.simplemobiletools.gallery.pro.helpers.SHOW_FAVORITES
import com.simplemobiletools.gallery.pro.helpers.SHOW_RECYCLE_BIN
import com.simplemobiletools.gallery.pro.helpers.SKIP_AUTHENTICATION
import com.simplemobiletools.gallery.pro.helpers.SLIDESHOW_ANIMATION_NONE
import com.simplemobiletools.gallery.pro.helpers.SLIDESHOW_ANIMATION_SLIDE
import com.simplemobiletools.gallery.pro.helpers.SLIDESHOW_DEFAULT_INTERVAL
import com.simplemobiletools.gallery.pro.helpers.SLIDESHOW_FADE_DURATION
import com.simplemobiletools.gallery.pro.helpers.SLIDESHOW_SLIDE_DURATION
import com.simplemobiletools.gallery.pro.helpers.TYPE_GIFS
import com.simplemobiletools.gallery.pro.helpers.TYPE_IMAGES
import com.simplemobiletools.gallery.pro.helpers.TYPE_PORTRAITS
import com.simplemobiletools.gallery.pro.helpers.TYPE_RAWS
import com.simplemobiletools.gallery.pro.helpers.TYPE_SVGS
import com.simplemobiletools.gallery.pro.helpers.TYPE_VIDEOS
import com.simplemobiletools.gallery.pro.helpers.getPermissionToRequest
import com.simplemobiletools.gallery.pro.models.Medium
import com.simplemobiletools.gallery.pro.models.ThumbnailItem
import java.io.File
import java.io.IOException
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min


class ViewPagerActivity : SimpleActivity(), ViewPager.OnPageChangeListener,
    ViewPagerFragment.FragmentListener {

    private var mPath = ""
    private var mImageName = ""
    private var mDirectory = ""
    private var mIsFullScreen = false
    private var mPos = -1
    private var mShowAll = false
    private var mIsSlideshowActive = false
    private var mPrevHashcode = 0

    private var mSlideshowHandler = Handler(Looper.getMainLooper())
    private var mSlideshowInterval = SLIDESHOW_DEFAULT_INTERVAL
    private var mSlideshowMoveBackwards = false
    private var mSlideshowMedia = mutableListOf<Medium>()
    private var mAreSlideShowMediaVisible = false
    private var mRandomSlideshowStopped = false

    private var mIsOrientationLocked = false

    private var mMediaFiles = ArrayList<Medium>()
    private var mIgnoredPaths = ArrayList<String>()

    private var addressInfo = ""

    private var isFocusViewPager = false
    private var isLoadPage = false
    private var isVideo = false
    private var action = false

    private lateinit var mMedium: Medium
    private lateinit var binding: ActivityMediumBinding

//    @MainThread
//    override fun onBackPressed() {
//        onBackPressedDispatcher.onBackPressed()
//        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
//        finish()
//    }

    private fun onBackPress(){
        val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
        var currentScale = 1F
        if(zoom != null){
            val df = DecimalFormat("0.0")
            currentScale = df.format(zoom).toFloat()
        }
        if(binding.detailsDialog.relDetails.isVisible()){
            binding.detailsDialog.relDetails.beGone()
            binding.viewPager.isFocusable = true
            binding.viewPager.requestFocus()
        }else if(binding.llMorePopup.isVisible()){
            closeMorePopup()
        }else if(binding.deleteSingleDialog.relDelete.isVisible()){
            closeDeletePopup()
        }else if(binding.renameDialog.relRename.isVisible()){
            closeRenamePopup()
        }else if(currentScale != 1F){
            (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.resetZoom()
        }else if(binding.relEditMenu.isVisible()){
            binding.relEditMenu.beGone()
        }else{
//            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }

    private val onBackPressedCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackPress()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMediumBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //Some times when open this screen to automatically call dpad center action up event so prevent this call first time only
        Handler(Looper.getMainLooper()).postDelayed({
            isLoadPage = true
        },500)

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

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        binding.tvZoomInfo.text = "Double press \"OK\" to zoom in"

        binding.topShadow.layoutParams.height = statusBarHeight
        binding.llMorePopup.beGone()

        checkNotchSupport()
//        (MediaActivity.mMedia.clone() as ArrayList<ThumbnailItem>).filterIsInstanceTo(
//                mMediaFiles,
//                Medium::class.java
//        )
        mMediaFiles = (MediaActivity.mMedia).filter { it is Medium && it.deletedTS == 0L && it.headerTitle.isEmpty() }.map { it as Medium } as ArrayList<Medium>

        handlePermission(getPermissionToRequest()) {
            if (it) {
                initViewPager()
            } else {
                toast(com.simplemobiletools.commons.R.string.no_storage_permissions)
                finish()
            }
        }

        initNewUi()
    }

    private fun updateZoomInfo(){
        val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
        var currentScale = 1F
        if(zoom != null){
            val df = DecimalFormat("0.0")
            currentScale = df.format(zoom).toFloat()
        }
        if(currentScale > 1F){
            binding.tvZoomInfo.text = "Double press \"OK\" to zoom out"
        }else{
            binding.tvZoomInfo.text = "Double press \"OK\" to zoom in"
        }
    }

    private fun updateMenuColors() {
        window.navigationBarColor = Color.TRANSPARENT
        window.statusBarColor = Color.TRANSPARENT
    }

    private fun initBottomActionsLayout() {
        binding.relBottomBar.layoutParams.height = resources.getDimension(R.dimen.bottom_actions_height).toInt() + navigationBarHeight

//        val rightMargin = resources.getDimension(R.dimen.more_bottom_padding).toInt()
        val bottomMargin = resources.getDimension(R.dimen.bottom_actions_height).toInt() + resources.getDimension(R.dimen.more_bottom_padding).toInt() + navigationBarHeight

        binding.llMenuSet.setPadding(0,0,0,bottomMargin)
    }

    private fun setupBlurView() {
//        blur.clipToOutline = true
//        blur.outlineProvider = object : ViewOutlineProvider() {
//            override fun getOutline(view: View, outline: Outline) {
//                blur.background.getOutline(outline)
//                outline.alpha = 1f
//            }
//        }

//        val radius = 5f
//
//        //set background, if your root layout doesn't have one
//        val windowBackground = window.decorView.background
//        val algorithm = getBlurAlgorithm()
//        blur.setupWith(fragment_holder, algorithm)
//            .setFrameClearDrawable(windowBackground)
//            .setBlurRadius(radius)
    }

    @NonNull
    private fun getBlurAlgorithm(): BlurAlgorithm {
        val algorithm: BlurAlgorithm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffectBlur()
        } else {
            RenderScriptBlur(this)
        }
        return algorithm
    }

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
                    val countryLocator = CountryLocator(this@ViewPagerActivity)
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

    private val doubleClickTime: Long = 300 //milliseconds
    private var lastClickTime: Long = 0
    private var handler = Handler(Looper.getMainLooper())
    private var runnerClicked = Runnable {
        fragmentClicked()
    }

    private fun initNewUi() {
        binding.relBack.setOnClickListener {
            onBackPress()
        }
        binding.llShare.setOnClickListener { shareMediumPath(getCurrentPath()) }
        binding.detailsDialog.relDetails.setOnClickListener {
            binding.detailsDialog.relDetails.beGone()
            binding.viewPager.isFocusable = true
            binding.viewPager.requestFocus()
        }
        binding.viewPager.setOnFocusChangeListener { v, hasFocus ->
            Handler(Looper.getMainLooper()).postDelayed({
                Log.e("ViewPager : ", "$hasFocus")
                isFocusViewPager = hasFocus
            },200)
        }
        binding.viewPager.setOnKeyListener { v, keyCode, event ->
//            Log.e("ViewPager : ", "$keyCode  $event")
//            Log.e("ViewPager1 : ", "${event.isLongPress}")
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER) {
                if (event.action == MotionEvent.ACTION_DOWN) {
//                    fragmentClicked()
                    val clickTime = System.currentTimeMillis()
                    if (clickTime - lastClickTime < doubleClickTime) {
                        handler.removeCallbacks(runnerClicked)
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.doubleTap()
                    } else {
                        handler.postDelayed(runnerClicked,doubleClickTime)
                    }
                    lastClickTime = clickTime
                }
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveTop()
                    (getCurrentFragment() as? PhotoFragment)?.rotateImage()
                }
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveBottom()
                    val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
                    if (zoom != null) {
                        if(zoom <= 1F){
                            binding.llDetails.performClick()
                        }
                    }
                }
            }
            if(!isFocusViewPager){
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    if (event.action == MotionEvent.ACTION_UP) {
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveLeft()
                        val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
                        if (zoom != null) {
                            if(zoom <= 1F){
                                binding.viewPager.setCurrentItem(binding.viewPager.currentItem - 1, true)
                            }
                        }
                    }
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    if (event.action == MotionEvent.ACTION_UP) {
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveRight()
                        val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
                        if (zoom != null) {
                            if(zoom <= 1F){
                                binding.viewPager.setCurrentItem(binding.viewPager.currentItem + 1, true)
                            }
                        }
                    }
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    if (event.action == MotionEvent.ACTION_UP) {
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveTop()
                        (getCurrentFragment() as? PhotoFragment)?.rotateImage()
                    }
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (event.action == MotionEvent.ACTION_UP) {
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveBottom()
                        val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
                        if (zoom != null) {
                            if(zoom <= 1F){
                                binding.llDetails.performClick()
                            }
                        }
                    }
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                    if (event.action == MotionEvent.ACTION_UP && isLoadPage) {
                        val clickTime = System.currentTimeMillis()
                        if (clickTime - lastClickTime < doubleClickTime) {
                            handler.removeCallbacks(runnerClicked)
                            (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.doubleTap()
                        } else {
                            handler.postDelayed(runnerClicked,doubleClickTime)
                        }
                        lastClickTime = clickTime
                    }
                }
            }
            return@setOnKeyListener false
        }
        binding.llEdit.setOnClickListener {

            handleEditMenuForVideo()

            binding.relEditMenu.beVisible()
            binding.llEditRename.isFocusable = true
            binding.llEditMenuFocusTop.isFocusableInTouchMode = true
            binding.llEditMenuFocusTop.isFocusable = true
            binding.llEditMenuFocusTop.requestFocus()
            binding.llEditMenuFocusTop.isFocusableInTouchMode = false
        }
        binding.llEditMenuBack.setOnClickListener {
            binding.relEditMenu.beGone()
        }
        binding.llEditRename.setOnClickListener {
            binding.relEditMenu.beGone()

            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.navigationBars())

            binding.renameDialog.relRename.beVisible()

            updateRenameBackViewPadding(false,0)

            val oldPath = getCurrentPath()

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

        binding.llEditRotate.setOnClickListener {
            binding.relEditMenu.beGone()

            (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveTop()
            (getCurrentFragment() as? PhotoFragment)?.rotateImage()
        }

        binding.llEditCrop.setOnClickListener {
            binding.relEditMenu.beGone()

            try {
                Intent(this, CropImageActivity::class.java).apply {
                    putExtra(MEDIUM, getCurrentMedium())
                    activityLauncher.launch(this)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        binding.renameDialog.tvCancel.setOnClickListener {
            closeRenamePopup()
        }

        binding.renameDialog.tvRename.setOnClickListener {
            checkMediaManagementAndRename(binding.renameDialog.edtFileName.text.toString())
        }

        binding.llDelete.setOnClickListener {
            binding.llMorePopup.beGone()

            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.navigationBars())

            binding.deleteSingleDialog.relDelete.beVisible()
        }
        binding.deleteSingleDialog.tvCancel.setOnClickListener {
            closeDeletePopup()
        }
        binding.deleteSingleDialog.tvDelete.setOnClickListener {
            checkDeleteConfirmation()
        }

        binding.relMore.setOnClickListener {
            if (binding.llMorePopup.isVisible()) {
                binding.llMorePopup.beGone()
            } else {

                handleMoreMenuForVideo()

                binding.llMorePopup.beVisible()
                binding.llDetails.isFocusable = true
                binding.menuFocusTop.isFocusableInTouchMode = true
                binding.menuFocusTop.isFocusable = true
                binding.menuFocusTop.requestFocus()
                binding.menuFocusTop.isFocusableInTouchMode = false

                getAddressOffline(getCurrentPath())
            }
        }

        binding.llDetails.setOnClickListener {
//            showProperties()
            binding.llMorePopup.beGone()

            setupBlurView()

            setDetailsData(this,getCurrentPath())

            binding.viewPager.isFocusable = false
        }

        binding.llSetContactPhoto.setOnClickListener {
            binding.llMorePopup.beGone()

            setAs(getCurrentPath())
        }

        binding.llSetWallpaper.setOnClickListener {
            binding.llMorePopup.beGone()

//            setAsWallpaper(getCurrentPath())

            try {
                Intent(this, CropImageActivity::class.java).apply {
                    putExtra(MEDIUM, getCurrentMedium())
                    putExtra(IS_FOR_SET_WALLPAPER, true)
                    activityLauncher.launch(this)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        binding.llBackMenu.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeMorePopup()
            }
            return@setOnTouchListener false
        }

        binding.deleteSingleDialog.relDeleteBack.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeDeletePopup()
            }
            return@setOnTouchListener false
        }

        binding.renameDialog.relRenameBack.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeRenamePopup()
            }
            return@setOnTouchListener false
        }

//
//        view_pager.isFocusableInTouchMode = true
//        view_pager.isFocusable = true
//        view_pager.requestFocus()

        Handler(Looper.getMainLooper()).postDelayed({
            val fileDirItem =
                FileDirItem(getCurrentPath(), getCurrentPath().getFilenameFromPath(), getIsPathDirectory(getCurrentPath()))
            isVideo = fileDirItem.path.isVideoSlow()
            if(fileDirItem.path.isVideoSlow()){
                binding.relVideoDuration.beVisible()
                binding.tvVideoDuration.text = fileDirItem.getDuration(this)
            }else{
                binding.relVideoDuration.beGone()
            }
        },500)
    }

    private val activityLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    )
    { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data: Intent? = result.data
            data?.let {
                val savedImagePath = it.getStringExtra("SAVED_IMAGE_PATH")
                val saveAsCopy = it.getBooleanExtra("SAVE_AS_COPY", false)
                savedImagePath?.let { path ->
                    ensureBackgroundThread {
                        if (!saveAsCopy) {
                            val currentMedium = getCurrentMedium()
                            currentMedium?.let { medium ->
                                medium.path = path
                                medium.name = File(path).name
                                medium.modified = File(path).lastModified()
                                medium.size = File(path).length()
                            }

                            runOnUiThread {
                                refreshUI(mMediaFiles, false)
                            }
                        }
                    }
                }
            }
        }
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
        binding.viewPager.isFocusableInTouchMode = true
        binding.viewPager.isFocusable = true
        binding.viewPager.requestFocus()
        binding.viewPager.isFocusableInTouchMode = false
    }

    private fun closeMorePopup() {
        binding.llMorePopup.beGone()
    }

    private fun closeDeletePopup() {
//        showSystemUI()
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        binding.deleteSingleDialog.relDelete.beGone()
        refreshWindows()
    }

    private fun handleEditMenuForVideo(){
        if(isVideo){
            binding.llEditCrop.beGone()
            binding.llEditRotate.nextFocusLeftId = R.id.llEditRotate
            binding.llEditRotate.nextFocusRightId = R.id.llEditRotate
            binding.llEditRotate.nextFocusUpId = R.id.llEditRename
            binding.llEditRotate.nextFocusDownId = R.id.llEditRotate
        }else{
            binding.llEditCrop.beVisible()
            binding.llEditRotate.nextFocusLeftId = R.id.llEditRotate
            binding.llEditRotate.nextFocusRightId = R.id.llEditRotate
            binding.llEditRotate.nextFocusUpId = R.id.llEditRename
            binding.llEditRotate.nextFocusDownId = R.id.llEditCrop
        }
    }

    private fun handleMoreMenuForVideo(){
        val mScreenWidth = Resources.getSystem().displayMetrics.widthPixels
        if(isVideo){
            val width = resources.getDimension(R.dimen.more_width_video).toInt()
            binding.llMenu.layoutParams.width = width

            binding.llSetContactPhoto.beGone()
            binding.llSetWallpaper.beGone()
            binding.llDelete.nextFocusLeftId = R.id.llDelete
            binding.llDelete.nextFocusRightId = R.id.llDelete
            binding.llDelete.nextFocusUpId = R.id.llDetails
            binding.llDelete.nextFocusDownId = R.id.llDelete
        }else{
            val width = resources.getDimension(R.dimen.more_width_image).toInt()
            val padding = resources.getDimension(R.dimen.more_width_image_padding).toInt()
            val availableWidth = mScreenWidth - (padding * 2)
            Log.d("handleMoreMenuForVideo : ", "$mScreenWidth $width $padding $availableWidth")
            if(availableWidth < width){
                binding.llMenu.layoutParams.width = availableWidth
            }else{
                binding.llMenu.layoutParams.width = width
            }

            binding.llSetContactPhoto.beVisible()
            binding.llSetWallpaper.beVisible()
            binding.llDelete.nextFocusLeftId = R.id.llDelete
            binding.llDelete.nextFocusRightId = R.id.llDelete
            binding.llDelete.nextFocusUpId = R.id.llDetails
            binding.llDelete.nextFocusDownId = R.id.llSetContactPhoto

            binding.llSetContactPhoto.nextFocusLeftId = R.id.llSetContactPhoto
            binding.llSetContactPhoto.nextFocusRightId = R.id.llSetContactPhoto
            binding.llSetContactPhoto.nextFocusUpId = R.id.llDelete
            binding.llSetContactPhoto.nextFocusDownId = R.id.llSetWallpaper
        }
    }

    private fun refreshWindows(){
        // when show navigation bar for add this line but when once hide navigation and tap anywhere to not working onClickListener so
        val windowInsetsController =
            WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
            view.onApplyWindowInsets(windowInsets)
        }
    }

    override fun onResume() {
        super.onResume()

        refreshWindows()

        updateMenuColors()
        if (!hasPermission(getPermissionToRequest())) {
            finish()
            return
        }
        setupOrientation()

        initBottomActionsLayout()
    }

    override fun onPause() {
        super.onPause()
        stopSlideshow()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (intent.extras?.containsKey(IS_VIEW_INTENT) == true) {
            config.temporarilyShowHidden = false
        }

        if (config.isThirdPartyIntent) {
            config.isThirdPartyIntent = false

            if (intent.extras == null || isExternalIntent()) {
                mMediaFiles.clear()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun initViewPager() {
        action = intent.getBooleanExtra("action", false)
        Log.e("Media3 : ", action.toString())
        Log.e("Media3.1 : ", "${mMediaFiles.size}")
        mImageName = ""
        if(action){
            try {
                mMedium = intent.getSerializableExtra(MEDIUM) as Medium
                mImageName = mMedium.name
                if(!isAvailableInMedia(mMediaFiles)){
                    mMediaFiles.add(mMedium)
                }
                mPath = intent.getStringExtra(PATH) ?: ""
                Log.e("Media4 : ", "$mMediaFiles")
                Log.e("Media41 : ", "${mPath.getFilenameFromPath()}")

                // make sure "Open Recycle Bin" works well with "Show all folders content"
                mShowAll =
                    config.showAll && (mPath.isNotEmpty() && !mPath.startsWith(recycleBinPath))
            } catch (e: Exception) {
                showErrorToast(e)
                finish()
                return
            }
        }else{
            val uri = intent.data
            if (uri != null) {
                var cursor: Cursor? = null
                try {
                    val proj = arrayOf(Images.Media.DATA)
                    cursor = contentResolver.query(uri, proj, null, null, null)
                    if (cursor?.moveToFirst() == true) {
                        mPath = cursor.getStringValue(Images.Media.DATA)
                    }
                } finally {
                    cursor?.close()
                }
            } else {
                try {
                    mPath = intent.getStringExtra(PATH) ?: ""

                    // make sure "Open Recycle Bin" works well with "Show all folders content"
                    mShowAll =
                        config.showAll && (mPath.isNotEmpty() && !mPath.startsWith(recycleBinPath))
                } catch (e: Exception) {
                    showErrorToast(e)
                    finish()
                    return
                }
            }
        }

        if (intent.extras?.containsKey(REAL_FILE_PATH) == true) {
            mPath = intent.extras!!.getString(REAL_FILE_PATH)!!
        }

        if (mPath.isEmpty()) {
//            toast(com.simplemobiletools.commons.R.string.unknown_error_occurred)
            finish()
            return
        }

        if (mPath.isPortrait() && getPortraitPath() == "") {
            val newIntent = Intent(this, ViewPagerActivity::class.java)
            newIntent.putExtras(intent!!.extras!!)
            newIntent.putExtra(PORTRAIT_PATH, mPath)
            newIntent.putExtra(
                    PATH, "${mPath.getParentPath().getParentPath()}/${mPath.getFilenameFromPath()}"
            )

            startActivity(newIntent)
            finish()
            return
        }

        if (!getDoesFilePathExist(mPath) && getPortraitPath() == "" && !action) {
            Log.e("Media5 : ", "${!getDoesFilePathExist(mPath)}")
            finish()
            return
        }

        showSystemUI()

        if (intent.getBooleanExtra(SKIP_AUTHENTICATION, false)) {
            initContinue()
        } else {
            initContinue()
        }
    }

    private fun initContinue() {
        if (intent.extras?.containsKey(IS_VIEW_INTENT) == true) {
            if (isShowHiddenFlagNeeded()) {
                if (!config.isHiddenPasswordProtectionOn) {
                    config.temporarilyShowHidden = true
                }
            }

            config.isThirdPartyIntent = true
        }

        val isShowingFavorites = intent.getBooleanExtra(SHOW_FAVORITES, false)
        val isShowingRecycleBin = intent.getBooleanExtra(SHOW_RECYCLE_BIN, false)
        mDirectory = when {
            isShowingFavorites -> FAVORITES
            isShowingRecycleBin -> RECYCLE_BIN
            else -> mPath.getParentPath()
        }

        binding.viewPager.onGlobalLayout {
            if (!isDestroyed) {
                if (mMediaFiles.isNotEmpty()) {
                    gotMedia(
                            mMediaFiles as ArrayList<ThumbnailItem>, refetchViewPagerPosition = true
                    )
                }
            }
        }

        // show the selected image asap, while loading the rest in the background to allow swiping between them. Might be needed at third party intents
        if (mMediaFiles.isEmpty() && mPath.isNotEmpty() && mDirectory != FAVORITES) {
            val filename = mPath.getFilenameFromPath()
            val folder = mPath.getParentPath()
            val type = getTypeFromPath(mPath)
            val medium = Medium(null, filename, mPath, folder, 0, 0, 0, type, 0, false, 0L, 0L)
            mMediaFiles.add(medium)
            gotMedia(mMediaFiles as ArrayList<ThumbnailItem>, refetchViewPagerPosition = true)
        }

        refreshViewPager(true)
        binding.viewPager.offscreenPageLimit = 2

        if (config.blackBackground) {
            binding.viewPager.background = ColorDrawable(Color.TRANSPARENT)
        }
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


    private fun setupOrientation() {
        if (!mIsOrientationLocked) {
            if (config.screenRotation == ROTATE_BY_DEVICE_ROTATION) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
            } else if (config.screenRotation == ROTATE_BY_SYSTEM_SETTING) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    private fun getPagerAdapter() = binding.viewPager.adapter as? MyPagerAdapter

    private fun updatePagerItems(media: MutableList<Medium>) {
        val pagerAdapter = MyPagerAdapter(this, supportFragmentManager, media)
        if (!isDestroyed) {
            pagerAdapter.shouldInitFragment = mPos < 5
            binding.viewPager.apply {
                // must remove the listener before changing adapter, otherwise it might cause `mPos` to be set to 0
                removeOnPageChangeListener(this@ViewPagerActivity)
                adapter = pagerAdapter
                pagerAdapter.shouldInitFragment = true
                addOnPageChangeListener(this@ViewPagerActivity)
                currentItem = mPos
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                    focusable = View.NOT_FOCUSABLE
//                }
            }
        }
    }


    private fun goToNextMedium(forward: Boolean) {
        val oldPosition = binding.viewPager.currentItem
        val newPosition = if (forward) oldPosition + 1 else oldPosition - 1
        if (newPosition == -1 || newPosition > binding.viewPager.adapter!!.count - 1) {
            slideshowEnded(forward)
        } else {
            binding.viewPager.setCurrentItem(newPosition, false)
        }
    }

    private fun animatePagerTransition(forward: Boolean) {
        val oldPosition = binding.viewPager.currentItem
        val animator = ValueAnimator.ofInt(0, binding.viewPager.width)
        animator.addListener(object : Animator.AnimatorListener {
            override fun onAnimationEnd(animation: Animator) {
                if (binding.viewPager.isFakeDragging) {
                    try {
                        binding.viewPager.endFakeDrag()
                    } catch (ignored: Exception) {
                        stopSlideshow()
                    }

                    if (binding.viewPager.currentItem == oldPosition) {
                        slideshowEnded(forward)
                    }
                }
            }

            override fun onAnimationCancel(animation: Animator) {
                binding.viewPager.endFakeDrag()
            }

            override fun onAnimationStart(animation: Animator) {}

            override fun onAnimationRepeat(animation: Animator) {}
        })

        if (config.slideshowAnimation == SLIDESHOW_ANIMATION_SLIDE) {
            animator.interpolator = DecelerateInterpolator()
            animator.duration = SLIDESHOW_SLIDE_DURATION
        } else {
            animator.duration = SLIDESHOW_FADE_DURATION
        }

        animator.addUpdateListener(object : ValueAnimator.AnimatorUpdateListener {
            var oldDragPosition = 0
            override fun onAnimationUpdate(animation: ValueAnimator) {
                if (binding.viewPager?.isFakeDragging == true) {
                    val dragPosition = animation.animatedValue as Int
                    val dragOffset = dragPosition - oldDragPosition
                    oldDragPosition = dragPosition
                    try {
                        binding.viewPager.fakeDragBy(dragOffset * (if (forward) -1f else 1f))
                    } catch (e: Exception) {
                        stopSlideshow()
                    }
                }
            }
        })

        binding.viewPager.beginFakeDrag()
        animator.start()
    }

    private fun slideshowEnded(forward: Boolean) {
        if (config.loopSlideshow) {
            if (forward) {
                binding.viewPager.setCurrentItem(0, false)
            } else {
                binding.viewPager.setCurrentItem(binding.viewPager.adapter!!.count - 1, false)
            }
        } else {
            stopSlideshow()
            toast(R.string.slideshow_ended)
        }
    }

    private fun stopSlideshow() {
        if (mIsSlideshowActive) {
            binding.viewPager.setPageTransformer(false, DefaultPageTransformer())
            mIsSlideshowActive = false
            showSystemUI()
            mSlideshowHandler.removeCallbacksAndMessages(null)
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            mAreSlideShowMediaVisible = false

            if (config.slideshowRandomOrder) {
                mRandomSlideshowStopped = true
            }
        }
    }

    private fun scheduleSwipe() {
        mSlideshowHandler.removeCallbacksAndMessages(null)
        if (mIsSlideshowActive) {
            if (getCurrentMedium()!!.isImage() || getCurrentMedium()!!.isGIF() || getCurrentMedium()!!.isPortrait()) {
                mSlideshowHandler.postDelayed({
                    if (mIsSlideshowActive && !isDestroyed) {
                        swipeToNextMedium()
                    }
                }, mSlideshowInterval * 1000L)
            }
//            else {
//                (getCurrentFragment() as? VideoFragment)!!.playVideo()
//            }
        }
    }

    private fun swipeToNextMedium() {
        if (config.slideshowAnimation == SLIDESHOW_ANIMATION_NONE) {
            goToNextMedium(!mSlideshowMoveBackwards)
        } else {
            animatePagerTransition(!mSlideshowMoveBackwards)
        }
    }


    private fun getPortraitPath() = intent.getStringExtra(PORTRAIT_PATH) ?: ""

    private fun isShowHiddenFlagNeeded(): Boolean {
        val file = File(mPath)
        if (file.isHidden) {
            return true
        }

        var parent = file.parentFile ?: return false
        while (true) {
            if (parent.isHidden || parent.list()?.any { it.startsWith(NOMEDIA) } == true) {
                return true
            }

            if (parent.absolutePath == "/") {
                break
            }
            parent = parent.parentFile ?: return false
        }

        return false
    }

    private fun getCurrentFragment() =
            (binding.viewPager.adapter as? MyPagerAdapter)?.getCurrentFragment(binding.viewPager.currentItem)

    fun Long.formatDate(
            context: Context, dateFormat: String? = null, timeFormat: String? = null
    ): String {
        val cal = Calendar.getInstance(Locale.ENGLISH)
//        DateFormat.format(dateFormat, cal).toString()
//        val useDateFormat = dateFormat ?: context.baseConfig.dateFormat
        val useDateFormat = "MMM dd yyyy"
        val useTimeFormat = timeFormat ?: context.getTimeFormat()
        cal.timeInMillis = this
        return DateFormat.format("$useDateFormat • $useTimeFormat", cal).toString()
    }

    private fun isDirEmpty(media: ArrayList<Medium>): Boolean {
        return if (media.isEmpty()) {
            deleteDirectoryIfEmpty()
            finish()
            true
        } else {
            false
        }
    }


    private fun refreshViewPager(refetchPosition: Boolean = false) {
        val isRandomSorting = config.getFolderSorting(mDirectory) and SORT_BY_RANDOM != 0
        Log.e("refreshViewPager : ", "${isRandomSorting} ${isExternalIntent()}")
        if (isExternalIntent()) {
            GetMediaAsynctask(
                    applicationContext,
                    mDirectory,
                    isPickImage = false,
                    isPickVideo = false,
                    showAll = mShowAll
            ) {
                Log.e("refreshViewPager : ", "1")
//                if(!action){
//                    gotMedia(it, refetchViewPagerPosition = refetchPosition)
//                }
                gotMedia(it, refetchViewPagerPosition = refetchPosition)
            }.startFetching()
        }
    }

    private fun gotMedia(
            thumbnailItems: ArrayList<ThumbnailItem>,
            ignorePlayingVideos: Boolean = false,
            refetchViewPagerPosition: Boolean = false
    ) {
        val media = thumbnailItems.asSequence().filter {
            it is Medium && !mIgnoredPaths.contains(it.path) && it.headerTitle.isEmpty()
        }.map { it as Medium }.toMutableList() as ArrayList<Medium>

        if (isDirEmpty(media) || media.hashCode() == mPrevHashcode) {
            return
        }

//        val isPlaying = (getCurrentFragment() as? VideoFragment)?.mIsPlaying == true
//        if (!ignorePlayingVideos && isPlaying && !isExternalIntent()) {
//            return
//        }

        refreshUI(media, refetchViewPagerPosition)
    }

    private fun refreshUI(media: ArrayList<Medium>, refetchViewPagerPosition: Boolean) {
        mPrevHashcode = media.hashCode()
        mMediaFiles = media

        if (refetchViewPagerPosition || mPos == -1) {
            mPos = if(action){
                getPositionInNameList(media)
            }else{
                getPositionInList(media)
            }
            if (mPos == -1) {
                min(mPos, media.lastIndex)
            }
        }

        Log.e("Media6 : ", "${mMediaFiles.toMutableList()}")
        updatePagerItems(mMediaFiles.toMutableList())

//        initBottomActionsLayout()

    }

    private fun getPositionInNameList(items: MutableList<Medium>): Int {
//        mPos = 0
//        for ((i, medium) in items.withIndex()) {
//            if (medium.name == mPath.getFilenameFromPath()) {
//                return i
//            }
//        }
//        return mPos
        mPos = 0
        for ((i, medium) in items.withIndex()) {
            if (medium.name == mImageName) {
                return i
            }
        }
        return mPos
    }

    private fun getPositionInList(items: MutableList<Medium>): Int {
        mPos = 0
        for ((i, medium) in items.withIndex()) {
            val portraitPath = getPortraitPath()
            if (portraitPath != "") {
                val portraitPaths = File(portraitPath).parentFile?.list()
                if (portraitPaths != null) {
                    for (path in portraitPaths) {
                        if (medium.name == path) {
                            return i
                        }
                    }
                }
            } else if (medium.path.equals(mPath, true)) {
                return i
            }
        }
        return mPos
    }

    private fun isAvailableInMedia(items: MutableList<Medium>): Boolean {
        for ((i, medium) in items.withIndex()) {
            if (medium.name == mImageName) {
                return true
            }
        }
        return false
    }

    private fun deleteDirectoryIfEmpty() {
        if (config.deleteEmptyFolders) {
            val fileDirItem = FileDirItem(
                    mDirectory, mDirectory.getFilenameFromPath(), File(mDirectory).isDirectory
            )
            if (!fileDirItem.isDownloadsFolder() && fileDirItem.isDirectory) {
                ensureBackgroundThread {
                    if (fileDirItem.getProperFileCount(this, true) == 0) {
                        scanPathRecursively(mDirectory)
                    }
                }
            }
        }
    }

    override fun fragmentClicked() {
        mIsFullScreen = !mIsFullScreen
        checkSystemUI()
        fullscreenToggled()
    }

    private fun fullscreenToggled() {
        binding.viewPager.adapter?.let {
            val newAlpha = if (mIsFullScreen) 0f else 1f
            binding.topShadow.animate().alpha(newAlpha).start()
            binding.relBottomZoomInfo.animate().alpha(newAlpha).withStartAction {
                binding.relBottomZoomInfo.beVisible()
            }.withEndAction {
                binding.relBottomZoomInfo.beVisibleIf(newAlpha == 1f)
            }.start()
            binding.relBottomBar.animate().alpha(newAlpha).withStartAction {
                binding.relBottomBar.beVisible()
            }.withEndAction {
                binding.relBottomBar.beVisibleIf(newAlpha == 1f)
            }.start()
            if(isVideo){
                binding.relVideoDuration.animate().alpha(newAlpha).withStartAction {
                    binding.relVideoDuration.beVisible()
                }.withEndAction {
                    binding.relVideoDuration.beVisibleIf(newAlpha == 1f)
                }.start()
            }
        }
    }

    override fun videoEnded(): Boolean {
        if (mIsSlideshowActive) {
            swipeToNextMedium()
        }
        return mIsSlideshowActive
    }

    override fun isSlideShowActive() = mIsSlideshowActive

    override fun goToPrevItem() {
        binding.viewPager.setCurrentItem(binding.viewPager.currentItem - 1, false)
    }

    override fun goToNextItem() {
        binding.viewPager.setCurrentItem(binding.viewPager.currentItem + 1, false)
    }

    override fun launchViewVideoIntent(path: String) {
        hideKeyboard()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        initBottomActionsLayout()
    }

    private fun checkSystemUI() {
        if (mIsFullScreen) {
            hideSystemUI()
        } else {
            stopSlideshow()
            showSystemUI()
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun showSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
    }


    private fun getCurrentMedium(): Medium? {
        return if (getCurrentMedia().isEmpty() || mPos == -1) {
            null
        } else {
            getCurrentMedia()[min(mPos, getCurrentMedia().lastIndex)]
        }
    }

    private fun getCurrentMedia() = mMediaFiles

    private fun getCurrentPath() = getCurrentMedium()?.path ?: ""

    override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
        addressInfo = ""
        Handler(Looper.getMainLooper()).postDelayed({
            val fileDirItem =
                FileDirItem(getCurrentPath(), getCurrentPath().getFilenameFromPath(), getIsPathDirectory(getCurrentPath()))
            isVideo = fileDirItem.path.isVideoSlow()
            if(fileDirItem.path.isVideoSlow()){
                binding.relVideoDuration.beVisible()
                binding.tvVideoDuration.text = fileDirItem.getDuration(this)
            }else{
                binding.relVideoDuration.beGone()
            }
        },200)
    }

    override fun onPageSelected(position: Int) {
        if (mPos != position) {
            mPos = position
            scheduleSwipe()
        }
    }

    override fun onPageScrollStateChanged(state: Int) {
        if (state == ViewPager.SCROLL_STATE_IDLE && getCurrentMedium() != null) {
            checkOrientation()
        }
    }

    private fun isExternalIntent(): Boolean {
        return !intent.getBooleanExtra(IS_FROM_GALLERY, false)
    }

    @SuppressLint("SourceLockedOrientationActivity")
    private fun checkOrientation() {
        if (!mIsOrientationLocked && config.screenRotation == ROTATE_BY_ASPECT_RATIO) {
            var flipSides = false
            try {
                val pathToLoad = getCurrentPath()
                val exif = ExifInterface(pathToLoad)
                val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, -1)
                flipSides = orientation == ExifInterface.ORIENTATION_ROTATE_90 || orientation == ExifInterface.ORIENTATION_ROTATE_270
            } catch (e: Exception) {
            }
            val resolution = applicationContext.getResolution(getCurrentPath()) ?: return
            val width = if (flipSides) resolution.y else resolution.x
            val height = if (flipSides) resolution.x else resolution.y
            if (width > height) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else if (width < height) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    private fun checkDeleteConfirmation() {
        if (getCurrentMedium() == null) {
            return
        }

        handleMediaManagementPrompt {
            deleteConfirmed(true)
        }
    }

    private fun deleteConfirmed(skipRecycleBin: Boolean) {
        val currentMedium = getCurrentMedium()
        val path = currentMedium?.path ?: return
        if (getIsPathDirectory(path) || !path.isMediaFile()) {
            return
        }
//        try {
//            //remove deleted item from mMedia when open photos app in third party
//            ensureBackgroundThread {
//                (MediaActivity.mMedia).removeAll { it is Medium && it.path == path }
//            }
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
        val fileDirItem = currentMedium.toFileDirItem()
        if (config.useRecycleBin && !skipRecycleBin && !getCurrentMedium()!!.getIsInRecycleBin()) {
            checkManageMediaOrHandleSAFDialogSdk30(fileDirItem.path) {
                if (!it) {
                    return@checkManageMediaOrHandleSAFDialogSdk30
                }

                mIgnoredPaths.add(fileDirItem.path)
                val media = mMediaFiles.filter { !mIgnoredPaths.contains(it.path) } as ArrayList<Medium>
                if (media.isNotEmpty()) {
                    runOnUiThread {
                        refreshUI(media, false)
                    }
                }

                if (media.size == 1) {
                    onPageSelected(0)
                }

                movePathsInRecycleBin(arrayListOf(path)) {
                    if (it) {
                        tryDeleteFileDirItem(fileDirItem, false, true) {
                            closeDeletePopup()
                            mIgnoredPaths.remove(fileDirItem.path)
                            if (media.isEmpty()) {
                                deleteDirectoryIfEmpty()
                                finish()
                            }
                        }
                    } else {
                        toast(com.simplemobiletools.commons.R.string.unknown_error_occurred)
                    }
                }
            }
        } else {
            handleDeletion(fileDirItem)
        }
    }

    private fun handleDeletion(fileDirItem: FileDirItem) {
        checkManageMediaOrHandleSAFDialogSdk30(fileDirItem.path) {
            if (!it) {
                return@checkManageMediaOrHandleSAFDialogSdk30
            }

            mIgnoredPaths.add(fileDirItem.path)
            val media = mMediaFiles.filter { !mIgnoredPaths.contains(it.path) } as ArrayList<Medium>
            if (media.isNotEmpty()) {
                runOnUiThread {
                    refreshUI(media, false)
                }
            }

            if (media.size == 1) {
                onPageSelected(0)
            }

            tryDeleteFileDirItem(fileDirItem, false, true) {
                closeDeletePopup()
                mIgnoredPaths.remove(fileDirItem.path)
                if (media.isEmpty()) {
                    deleteDirectoryIfEmpty()
                    finish()
                }
            }
        }
    }

    private fun checkMediaManagementAndRename(newName: String) {
        handleMediaManagementPrompt {
            closeRenamePopup()
            val oldPath = getCurrentPath()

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





















//
//
//
//
//    private fun renameFile(oldPath: String, newPath: String) {
//        val currentTimeMillis = System.currentTimeMillis()
//        val nowSeconds = currentTimeMillis / 1000
//
//        ensureBackgroundThread {
//            val oldFile = File(oldPath)
//            val newFile = File(newPath)
//
//            if (oldFile.renameTo(newFile)) {
//                newFile.setLastModified(currentTimeMillis)
//
//                // Force internal DB synchronization
//                mediaDB.deleteMediumPath(oldPath)
//                updateDBMediaPath(oldPath, newPath)
//                mediaDB.updateMediumDate(newPath, currentTimeMillis)
//
//                // Clear system MediaStore record to force a fresh identity
//                deleteFromMediaStorePath(oldPath)
//
//                runOnUiThread {
//                    if (!isFinishing && !isDestroyed) {
//                        val currentMedium = mMediaFiles.getOrNull(mPos)
//                        currentMedium?.apply {
//                            path = newPath
//                            name = newPath.getFilenameFromPath()
//                            modified = nowSeconds
//                            taken = currentTimeMillis
//                        }
//
//                        mPath = newPath
//                        mImageName = newFile.name
//                        getPagerAdapter()?.notifyDataSetChanged()
//
//                        // CRITICAL: Notify MediaActivity to reload from DB and re-group
//                        val intent = Intent("com.update.PATH_UPDATED")
//                        intent.putExtra("updateMedia", true)
//                        intent.putExtra("newPath", newPath)
//                        sendBroadcast(intent)
//
//                        toast("Renamed successfully")
//                    }
//                }
//                rescanPaths(arrayListOf(newPath)) {}
//            }
//        }
//    }









    private fun renameFile(oldPath: String, newPath: String) {
        val currentTimeMillis = System.currentTimeMillis()
        val nowSeconds = currentTimeMillis / 1000

        ensureBackgroundThread {
            val oldFile = File(oldPath)
            val newFile = File(newPath)
            val uri = getFileUri(oldPath)

            if (oldFile.renameTo(newFile)) {
                newFile.setLastModified(currentTimeMillis)

                // 1. Force System MediaStore update (so other apps see it too)
                if (uri != null) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DATA, newPath)
                        put(MediaStore.MediaColumns.DISPLAY_NAME, newPath.getFilenameFromPath())
                        put(MediaStore.MediaColumns.DATE_MODIFIED, nowSeconds)
                        put(MediaStore.Images.Media.DATE_TAKEN, currentTimeMillis)
                        if (newPath.isVideoFast()) {
                            put(MediaStore.Video.Media.DATE_TAKEN, currentTimeMillis)
                        }
                    }
                    try {
                        contentResolver.update(uri, values, null, null)
                    } catch (e: Exception) { e.printStackTrace() }
                }

                // 2. CRITICAL: Delete JSON cache so MediaActivity is forced to reload from Room
                val jsonFile = File(filesDir, "myData.json")
                if (jsonFile.exists()) { jsonFile.delete() }

                // 3. Room Database Atomic Swap (Delete old, Insert fresh for "Today" section)
                mediaDB.deleteMediumPath(oldPath)

                val newMedium = Medium(
                    id = null,
                    name = newPath.getFilenameFromPath(),
                    path = newPath,
                    parentPath = newFile.parent ?: "",
                    modified = nowSeconds,
                    taken = currentTimeMillis, // This forces it into "Today" grouping
                    size = newFile.length(),
                    type = getTypeFromPath(newPath),
                    videoDuration = if (newPath.isVideoFast()) (getDuration(newPath) ?: 0) else 0,
                    isFavorite = false,
                    deletedTS = 0L,
                    mediaStoreId = 0L
                )
                mediaDB.insert(newMedium)

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        val currentMedium = mMediaFiles.getOrNull(mPos)
                        currentMedium?.apply {
                            path = newPath
                            name = newPath.getFilenameFromPath()
                            modified = nowSeconds
                            taken = currentTimeMillis
                        }
                        getPagerAdapter()?.notifyDataSetChanged()

                        // Notify MediaActivity to re-run getMedia() and clear its local list
                        val intent = Intent("com.update.PATH_UPDATED")
                        intent.putExtra("updateMedia", true)
                        intent.putExtra("newPath", newPath)
                        sendBroadcast(intent)
                        toast("Renamed and moved to Today")
                    }
                }
                rescanPaths(arrayListOf(newPath)) {}
            }
        }
    }

    fun refreshRotateImage(newPath: String) {
        if (isDestroyed) return
        handleMediaManagementPrompt {
            val currentTimeMillis = System.currentTimeMillis()
            val nowSeconds = currentTimeMillis / 1000

            ensureBackgroundThread {
                try {
                    val file = File(newPath)
                    if (file.exists()) {
                        file.setLastModified(currentTimeMillis)

                        // 1. Force MediaStore update
                        val uri = getFileUri(newPath)
                        if (uri != null) {
                            val values = ContentValues().apply {
                                put(MediaStore.MediaColumns.DATE_MODIFIED, nowSeconds)
                                put(MediaStore.Images.Media.DATE_TAKEN, currentTimeMillis)
                            }
                            contentResolver.update(uri, values, null, null)
                        }

                        // 2. Clear App JSON Cache
                        val jsonFile = File(filesDir, "myData.json")
                        if (jsonFile.exists()) { jsonFile.delete() }

                        // 3. Room DB Swap (Delete and Insert to ensure "Today" logic)
                        val oldMedium = mMediaFiles.getOrNull(mPos)
                        mediaDB.deleteMediumPath(newPath)

                        val freshMedium = Medium(
                            id = null,
                            name = file.name,
                            path = newPath,
                            parentPath = file.parent ?: "",
                            modified = nowSeconds,
                            taken = currentTimeMillis,
                            size = file.length(),
                            type = getTypeFromPath(newPath),
                            videoDuration = if (newPath.isVideoFast()) (getDuration(newPath) ?: 0) else 0,
                            isFavorite = oldMedium?.isFavorite ?: false,
                            deletedTS = 0L,
                            mediaStoreId = 0L
                        )
                        mediaDB.insert(freshMedium)

                        runOnUiThread {
                            val currentItem = mMediaFiles.getOrNull(mPos)
                            if (currentItem?.path == newPath) {
                                currentItem.modified = nowSeconds
                                currentItem.taken = currentTimeMillis
                            }

                            val intent = Intent("com.update.PATH_UPDATED")
                            intent.putExtra("updateMedia", true)
                            sendBroadcast(intent)
                            toast("Image Saved to Today")
                        }
                        rescanPaths(arrayListOf(newPath)) {}
                    }
                } catch (e: Exception) { e.printStackTrace() }
            }
        }
    }






































//
//    fun refreshRotateImage(newPath: String) {
//        if (isDestroyed) return
//
//        // Add the permission prompt wrapper here
//        handleMediaManagementPrompt {
//            val currentTime = System.currentTimeMillis()
//            val nowSeconds = currentTime / 1000
//            val exifDateFormat = java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", java.util.Locale.ENGLISH)
//            val formattedDate = exifDateFormat.format(java.util.Date(currentTime))
//
//            ensureBackgroundThread {
//                try {
//                    val file = File(newPath)
//                    if (file.exists()) {
//                        // This is where the FileNotFoundException happens if permission is missing
//                        file.setLastModified(currentTime)
//                    }
//
//                    // Update EXIF metadata
//                    try {
//                        val exif = androidx.exifinterface.media.ExifInterface(newPath)
//                        exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME, formattedDate)
//                        exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL, formattedDate)
//                        exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_DIGITIZED, formattedDate)
//                        exif.saveAttributes()
//                    } catch (e: Exception) {
//                        Log.e("RotationFix", "Exif update failed: ${e.message}")
//                    }
//
//                    // Update MediaStore
//                    val uri = getFileUri(newPath)
//                    if (uri != null) {
//                        val values = ContentValues().apply {
//                            put(MediaStore.MediaColumns.DATE_MODIFIED, nowSeconds)
//                            put(MediaStore.Images.Media.DATE_TAKEN, currentTime)
//                            put(MediaStore.Images.Media.DATE_ADDED, nowSeconds)
//                        }
//                        contentResolver.update(uri, values, null, null)
//                    }
//
//                    // Update App Database
//                    mediaDB.updateMediumDate(newPath, currentTime)
//
//                    runOnUiThread {
//                        // Update local object
//                        val currentMedium = mMediaFiles.getOrNull(mPos)
//                        if (currentMedium != null && currentMedium.path == newPath) {
//                            currentMedium.modified = nowSeconds
//                        }
//
//                        // Notify grid activity to move to Today section
//                        val intent = Intent("com.update.PATH_UPDATED")
//                        intent.putExtra("refreshPath", newPath)
//                        intent.putExtra("refreshMedia", true)
//                        intent.putExtra("updateMedia", true)
//                        sendBroadcast(intent)
//
//                        toast("Image saved to Today")
//                    }
//
//                    rescanPaths(arrayListOf(newPath)) {}
//
//                } catch (e: Exception) {
//                    Log.e("RotationFix", "Error: ${e.message}")
//                    runOnUiThread {
//                        showErrorToast(e)
//                    }
//                }
//            }
//        }
//    }
























    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
//        Log.e("OnKey : ", currentFocus.toString() + " 0")
//        Log.e("OnKey", "$event")
//        if(blur.isVisible()){
//            if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER) {
//                if (event.action == MotionEvent.ACTION_UP) {
//                    blur.beGone()
//                }
//                return true
//            }
//        }
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER) {
            if (event.action == MotionEvent.ACTION_UP) {
                if(binding.detailsDialog.relDetails.isVisible()){
                    binding.detailsDialog.relDetails.beGone()
                    binding.viewPager.isFocusable = true
                    binding.viewPager.requestFocus()
                    return false
                }
            }
        }
        if(binding.detailsDialog.relDetails.isVisible()){
            return super.dispatchKeyEvent(event)
        }
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
                if (zoom != null) {
                    if(zoom > 1F){
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveLeft()
                        return false
                    }
                }
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val zoom = (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.currentZoom
                if (zoom != null) {
                    if(zoom > 1F){
                        (getCurrentFragment() as? PhotoFragment)?.binding?.ivZoomImage?.moveRight()
                        return false
                    }
                }
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_SOFT_LEFT) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if(binding.deleteSingleDialog.relDelete.isVisible()){
                    binding.deleteSingleDialog.tvCancel.performClick()
                }else if(binding.renameDialog.relRename.isVisible()){
                    binding.renameDialog.tvCancel.performClick()
                }else if(binding.relEditMenu.isGone()){

                    handleEditMenuForVideo()

                    binding.relEditMenu.beVisible()
                    binding.llEditRename.isFocusableInTouchMode = true
                    binding.llEditRename.isFocusable = true
                    binding.llEditRename.requestFocus()
                    binding.llEditRename.isFocusableInTouchMode = false
                }
                return false
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_SOFT_RIGHT) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if(binding.deleteSingleDialog.relDelete.isVisible()){
                    binding.deleteSingleDialog.tvDelete.performClick()
                }else if(binding.renameDialog.relRename.isVisible()){
                    binding.renameDialog.tvRename.performClick()
                }else{
                    binding.llShare.performClick()
                }
                return false
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_MENU) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if (binding.llMorePopup.isVisible()) {
                    binding.llMorePopup.beGone()
                } else {

                    handleMoreMenuForVideo()

                    binding.llMorePopup.beVisible()
                    binding.llDetails.isFocusableInTouchMode = true
                    binding.llDetails.isFocusable = true
                    binding.llDetails.requestFocus()
                    binding.llDetails.isFocusableInTouchMode = false

                    getAddressOffline(getCurrentPath())
                }
                return false
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
