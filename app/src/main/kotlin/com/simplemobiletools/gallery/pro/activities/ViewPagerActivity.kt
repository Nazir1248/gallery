package com.simplemobiletools.gallery.pro.activities

import android.animation.Animator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.database.Cursor
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.location.Address
import android.location.Geocoder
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
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.NonNull
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.simplemobiletools.commons.extensions.getFilenameFromPath
import com.simplemobiletools.commons.extensions.getFinalUriFromPath
import com.simplemobiletools.commons.extensions.getIsPathDirectory
import com.simplemobiletools.commons.extensions.getLongValue
import com.simplemobiletools.commons.extensions.getParentPath
import com.simplemobiletools.commons.extensions.getResolution
import com.simplemobiletools.commons.extensions.getStringValue
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.getUriMimeType
import com.simplemobiletools.commons.extensions.handleLockedFolderOpening
import com.simplemobiletools.commons.extensions.hasPermission
import com.simplemobiletools.commons.extensions.hideKeyboard
import com.simplemobiletools.commons.extensions.isGif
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
import com.simplemobiletools.commons.extensions.scanPathRecursively
import com.simplemobiletools.commons.extensions.showErrorToast
import com.simplemobiletools.commons.extensions.statusBarHeight
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.extensions.tryGenericMimeType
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
import com.simplemobiletools.gallery.pro.adapters.MyPagerAdapter
import com.simplemobiletools.gallery.pro.asynctasks.GetMediaAsynctask
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.handleMediaManagementPrompt
import com.simplemobiletools.gallery.pro.extensions.isDownloadsFolder
import com.simplemobiletools.gallery.pro.extensions.movePathsInRecycleBin
import com.simplemobiletools.gallery.pro.extensions.shareMediumPath
import com.simplemobiletools.gallery.pro.extensions.tryDeleteFileDirItem
import com.simplemobiletools.gallery.pro.fragments.PhotoFragment
import com.simplemobiletools.gallery.pro.fragments.ViewPagerFragment
import com.simplemobiletools.gallery.pro.helpers.DefaultPageTransformer
import com.simplemobiletools.gallery.pro.helpers.GO_TO_NEXT_ITEM
import com.simplemobiletools.gallery.pro.helpers.GO_TO_PREV_ITEM
import com.simplemobiletools.gallery.pro.helpers.IS_VIEW_INTENT
import com.simplemobiletools.gallery.pro.helpers.MEDIUM
import com.simplemobiletools.gallery.pro.helpers.PATH
import com.simplemobiletools.gallery.pro.helpers.PORTRAIT_PATH
import com.simplemobiletools.gallery.pro.helpers.RECYCLE_BIN
import com.simplemobiletools.gallery.pro.helpers.ROTATE_BY_ASPECT_RATIO
import com.simplemobiletools.gallery.pro.helpers.ROTATE_BY_DEVICE_ROTATION
import com.simplemobiletools.gallery.pro.helpers.ROTATE_BY_SYSTEM_SETTING
import com.simplemobiletools.gallery.pro.helpers.SHOW_FAVORITES
import com.simplemobiletools.gallery.pro.helpers.SHOW_NEXT_ITEM
import com.simplemobiletools.gallery.pro.helpers.SHOW_PREV_ITEM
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
import com.squareup.picasso.BuildConfig
import kotlinx.android.synthetic.main.activity_medium.blur
import kotlinx.android.synthetic.main.activity_medium.blurDelete
import kotlinx.android.synthetic.main.activity_medium.llBackMenu
import kotlinx.android.synthetic.main.activity_medium.llDelete
import kotlinx.android.synthetic.main.activity_medium.llDetails
import kotlinx.android.synthetic.main.activity_medium.llDuration
import kotlinx.android.synthetic.main.activity_medium.llLocation
import kotlinx.android.synthetic.main.activity_medium.llMenuSet
import kotlinx.android.synthetic.main.activity_medium.llMorePopup
import kotlinx.android.synthetic.main.activity_medium.medium_thumbnail
import kotlinx.android.synthetic.main.activity_medium.menuFocusTop
import kotlinx.android.synthetic.main.activity_medium.relBack
import kotlinx.android.synthetic.main.activity_medium.relBottomBar
import kotlinx.android.synthetic.main.activity_medium.relDeleteBack
import kotlinx.android.synthetic.main.activity_medium.relMore
import kotlinx.android.synthetic.main.activity_medium.relVideoDuration
import kotlinx.android.synthetic.main.activity_medium.share
import kotlinx.android.synthetic.main.activity_medium.top_shadow
import kotlinx.android.synthetic.main.activity_medium.tvCancel
import kotlinx.android.synthetic.main.activity_medium.tvDelete
import kotlinx.android.synthetic.main.activity_medium.tvDuration
import kotlinx.android.synthetic.main.activity_medium.tvIvName
import kotlinx.android.synthetic.main.activity_medium.tvLastModified
import kotlinx.android.synthetic.main.activity_medium.tvLocation
import kotlinx.android.synthetic.main.activity_medium.tvPath
import kotlinx.android.synthetic.main.activity_medium.tvResolution
import kotlinx.android.synthetic.main.activity_medium.tvSize
import kotlinx.android.synthetic.main.activity_medium.tvVideoDuration
import kotlinx.android.synthetic.main.activity_medium.view_pager
import kotlinx.android.synthetic.main.pager_photo_item.ivZoomImage
import java.io.File
import java.io.IOException
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min


class ViewPagerActivity : SimpleActivity(), ViewPager.OnPageChangeListener,
    ViewPagerFragment.FragmentListener {
    private val REQUEST_VIEW_VIDEO = 1

    private var mPath = ""
    private var mDirectory = ""
    private var mIsFullScreen = false
    private var mPos = -1
    private var mShowAll = false
    private var mIsSlideshowActive = false
    private var mPrevHashcode = 0

    private var mSlideshowHandler = Handler()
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

//    @MainThread
//    override fun onBackPressed() {
//        onBackPressedDispatcher.onBackPressed()
//        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
//        finish()
//    }

    private fun onBackPress(){
        val zoom = (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.currentZoom
        var currentScale = 1F
        if(zoom != null){
            val df = DecimalFormat("0.0")
            currentScale = df.format(zoom).toFloat()
        }
        if(blur.isVisible()){
            blur.beGone()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                view_pager.isFocusable = true
                view_pager.requestFocus()
            }
        }else if(llMorePopup.isVisible()){
            closeMorePopup()
        }else if(blurDelete.isVisible()){
            closeDeletePopup()
        }else if(currentScale != 1F){
            (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.resetZoom()
        }else{
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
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
        setContentView(R.layout.activity_medium)

        //Some times when open this screen to automatically call dpad center action up event so prevent this call first time only
        Handler(Looper.getMainLooper()).postDelayed({
            isLoadPage = true
        },500)

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        top_shadow.layoutParams.height = statusBarHeight
        llMorePopup.beGone()

        checkNotchSupport()
        (MediaActivity.mMedia.clone() as ArrayList<ThumbnailItem>).filterIsInstanceTo(
                mMediaFiles,
                Medium::class.java
        )

        handlePermission(getPermissionToRequest()) {
            if (it) {
                initViewPager()
            } else {
                toast(R.string.no_storage_permissions)
                finish()
            }
        }

        initNewUi()
    }

    private fun updateMenuColors() {
        window.navigationBarColor = Color.TRANSPARENT
        window.statusBarColor = Color.TRANSPARENT
    }

    private fun initBottomActionsLayout() {
        relBottomBar.layoutParams.height = resources.getDimension(R.dimen.bottom_actions_height).toInt() + navigationBarHeight

        val rightMargin = resources.getDimension(R.dimen.more_bottom_padding).toInt()
        val bottomMargin = resources.getDimension(R.dimen.bottom_actions_height).toInt() + resources.getDimension(R.dimen.more_bottom_padding).toInt() + navigationBarHeight

        llMenuSet.setPadding(0,0,rightMargin,bottomMargin)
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

    private fun setupDeleteBlur() {

//        val radius = 5f
//
//        val windowBackground = window.decorView.background
//        val algorithm = getBlurAlgorithm()
//        blurDelete.setupWith(fragment_holder, algorithm)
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
        blur.beVisible()
        llDuration.beGone()
        llLocation.beGone()
        if (context != null) {
            Glide.with(context).load(path).diskCacheStrategy(DiskCacheStrategy.ALL)
                .skipMemoryCache(false).into(medium_thumbnail)

            val fileDirItem =
                FileDirItem(path, path.getFilenameFromPath(), context.getIsPathDirectory(path))
            tvIvName.text = fileDirItem.name.toString()
            tvSize.text = fileDirItem.getProperSize(this, true).formatSize()
            tvResolution.text =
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
                tvLastModified.text =
                    fileDirItem.getLastModified(this).formatDate(this)
            }
            tvPath.text = path

//            val address = getAddressFromLatLong(path)
//
//            if(address.isNotEmpty()){
//                llLocation.beVisible()
//                tvLocation.text = address
//            }

            if (addressInfo.isNotEmpty()) {
                llLocation.beVisible()
                tvLocation.text = addressInfo
            }else{
                getAddressOffline(path)
            }

            if(fileDirItem.path.isVideoSlow()){
                llDuration.beVisible()
                tvDuration.text = fileDirItem.getDuration(this)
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
                        if (blur.isVisible()) {
                            if (addressInfo.isNotEmpty()) {
                                llLocation.beVisible()
                                tvLocation.text = addressInfo
                            }
                        }
                    }
                }
            }
        }
        thread.start()

        return ""
    }

    @Suppress("DEPRECATION")
    private fun getAddressFromLatLong(path: String): String {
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

        if(!Geocoder.isPresent()){
            return ""
        }
        Log.e("Location : ", "$latitude $longitude")

        var fullAddress = ""

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val thread: Thread = object : Thread() {
                override fun run() {
                    val geocoder = Geocoder(this@ViewPagerActivity)
                    try {
                        geocoder.getFromLocation(latitude!!,
                            longitude!!,1, Geocoder.GeocodeListener { addressList ->
//                                Log.e("Location1 : ", "$addressList")
                                if(addressList.isNotEmpty()){
                                    val address = addressList[0]
                                    val name = address.featureName
                                    val city = address.locality
                                    val state = address.adminArea
                                    val country = address.countryName

                                    if (name.isNotEmpty()){
                                        fullAddress = name
                                    }
                                    if (city.isNotEmpty()){
                                        fullAddress += if (fullAddress.isEmpty())  city else ", $city"
                                    }
                                    if (state.isNotEmpty()){
                                        fullAddress += if (fullAddress.isEmpty())  state else ", $state"
                                    }
                                    if (country.isNotEmpty()){
                                        fullAddress += if (fullAddress.isEmpty())  country else ", $country"
                                    }
                                }
                            })
                    } catch (e: IOException) {
                        e.printStackTrace()
                    } finally {
                        runOnUiThread {
                            if(blur.isVisible()){
                                if(fullAddress.isNotEmpty()){
                                    llLocation.beVisible()
                                    tvLocation.text = fullAddress
                                }else{
                                    if(addressInfo.isEmpty()){
                                        val countryLocator = CountryLocator(this@ViewPagerActivity)
                                        val country = countryLocator.getCountryFromLatLon(
                                            latitude!!,
                                            longitude!!
                                        )
                                        if(country.isNotEmpty()){
                                            llLocation.beVisible()
                                            tvLocation.text = country
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            thread.start()
        }else{
            val thread: Thread = object : Thread() {
                override fun run() {
                    val geocoder = Geocoder(this@ViewPagerActivity)
                    try {
                        val addresses: List<Address>? = geocoder.getFromLocation(
                            latitude!!,
                            longitude!!,
                            1
                        )
//                        Log.e("Location1 : ", "$addresses")
                        addresses?.let { addressList ->
                            if (addressList.isNotEmpty()) {
                                val address = addressList[0]
                                val name = address.featureName
                                val city = address.locality
                                val state = address.adminArea
                                val country = address.countryName

                                if (name.isNotEmpty()){
                                    fullAddress = name
                                }
                                if (city.isNotEmpty()){
                                    fullAddress += if (fullAddress.isEmpty())  city else ", $city"
                                }
                                if (state.isNotEmpty()){
                                    fullAddress += if (fullAddress.isEmpty())  state else ", $state"
                                }
                                if (country.isNotEmpty()){
                                    fullAddress += if (fullAddress.isEmpty())  country else ", $country"
                                }

                            }
                        }
                    } catch (e: IOException) {
                        e.printStackTrace()
                    } finally {
                        runOnUiThread {
                            if(blur.isVisible()){
                                if(fullAddress.isNotEmpty()){
                                    llLocation.beVisible()
                                    tvLocation.text = fullAddress
                                }else{
                                    if(addressInfo.isEmpty()){
                                        val countryLocator = CountryLocator(this@ViewPagerActivity)
                                        val country = countryLocator.getCountryFromLatLon(
                                            latitude!!,
                                            longitude!!
                                        )
                                        if(country.isNotEmpty()){
                                            llLocation.beVisible()
                                            tvLocation.text = country
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            thread.start()
        }
        return fullAddress
    }

    private val DOUBLE_CLICK_TIME_DELTA: Long = 300 //milliseconds
    var lastClickTime: Long = 0
    var handler = Handler(Looper.getMainLooper())
    var r = Runnable {
        fragmentClicked()
    }
    private var dPadUpKeyPress = false
    private var dPadDownKeyPress = false
    private var dPadLeftKeyPress = false
    private var dPadRightKeyPress = false

    private fun initNewUi() {
        relBack.setOnClickListener {
            onBackPress()
        }
        share.setOnClickListener { shareMediumPath(getCurrentPath()) }
        blur.setOnClickListener {
            blur.beGone()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                view_pager.isFocusable = true
                view_pager.requestFocus()
            }
        }
        view_pager.setOnFocusChangeListener { v, hasFocus ->
            Handler(Looper.getMainLooper()).postDelayed({
                Log.e("ViewPager : ", "$hasFocus")
                isFocusViewPager = hasFocus
            },200)
        }
        view_pager.setOnKeyListener { v, keyCode, event ->
//            Log.e("ViewPager : ", "$keyCode  $event")
//            Log.e("ViewPager1 : ", "${event.isLongPress}")
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER) {
                if (event.action == MotionEvent.ACTION_DOWN) {
//                    fragmentClicked()
                    val clickTime = System.currentTimeMillis()
                    if (clickTime - lastClickTime < DOUBLE_CLICK_TIME_DELTA) {
                        handler.removeCallbacks(r)
                        (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.doubleTap()
                    } else {
                        handler.postDelayed(r,DOUBLE_CLICK_TIME_DELTA)
                    }
                    lastClickTime = clickTime
                }
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    if(!dPadUpKeyPress){
                        dPadUpKeyPress = true
                        (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.moveTop()
                        (getCurrentFragment() as? PhotoFragment)?.rotateImage()
                    }
                }
                if(event.action == MotionEvent.ACTION_UP){
                    dPadUpKeyPress = false
                }
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    if(!dPadDownKeyPress){
                        dPadDownKeyPress = true
                        (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.moveBottom()
                        val zoom = (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.currentZoom
                        if (zoom != null) {
                            if(zoom <= 1F){
                                llDetails.performClick()
                            }
                        }
                    }
                }
                if(event.action == MotionEvent.ACTION_UP){
                    dPadDownKeyPress = false
                }
            }
            if(!isFocusViewPager){
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        if(!dPadLeftKeyPress){
                            dPadLeftKeyPress = true
                            (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.moveLeft()
                            val zoom = (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.currentZoom
                            if (zoom != null) {
                                if(zoom <= 1F){
                                    view_pager.setCurrentItem(view_pager.currentItem - 1, true)
                                }
                            }
                        }
                    }
                    if(event.action == MotionEvent.ACTION_UP){
                        dPadLeftKeyPress = false
                    }
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        if(!dPadRightKeyPress){
                            dPadRightKeyPress = true
                            (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.moveRight()
                            val zoom = (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.currentZoom
                            if (zoom != null) {
                                if(zoom <= 1F){
                                    view_pager.setCurrentItem(view_pager.currentItem + 1, true)
                                }
                            }
                        }
                    }
                    if(event.action == MotionEvent.ACTION_UP){
                        dPadRightKeyPress = false
                    }
                }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                    if (event.action == MotionEvent.ACTION_UP && isLoadPage) {
                        val clickTime = System.currentTimeMillis()
                        if (clickTime - lastClickTime < DOUBLE_CLICK_TIME_DELTA) {
                            handler.removeCallbacks(r)
                            (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.doubleTap()
                        } else {
                            handler.postDelayed(r,DOUBLE_CLICK_TIME_DELTA)
                        }
                        lastClickTime = clickTime
                    }
                }
            }
            return@setOnKeyListener false
        }
        llDelete.setOnClickListener {
//            hideSystemUI()
            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.navigationBars())
            setupDeleteBlur()

            blurDelete.beVisible()
        }
        tvCancel.setOnClickListener {
            closeDeletePopup()
        }
        tvDelete.setOnClickListener {
            checkDeleteConfirmation()
        }

        relMore.setOnClickListener {
            if (llMorePopup.isVisible()) {
                llMorePopup.beGone()
            } else {
                llMorePopup.beVisible()
                llDetails.isFocusable = true
                menuFocusTop.isFocusableInTouchMode = true
                menuFocusTop.isFocusable = true
                menuFocusTop.requestFocus()
                menuFocusTop.isFocusableInTouchMode = false

                getAddressOffline(getCurrentPath())
            }
        }

        llDetails.setOnClickListener {
//            showProperties()
            llMorePopup.beGone()

            setupBlurView()

            setDetailsData(this,getCurrentPath())

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                view_pager.isFocusable = false
            }
        }

        llBackMenu.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeMorePopup()
            }
            return@setOnTouchListener false
        }

        relDeleteBack.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
            } else if (event.action == MotionEvent.ACTION_DOWN) {
                closeDeletePopup()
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
                relVideoDuration.beVisible()
                tvVideoDuration.text = fileDirItem.getDuration(this)
            }else{
                relVideoDuration.beGone()
            }
        },500)

        // when show navigation bar for add this line but when once hide navigation and tap anywhere to not working onClickListener so
        val windowInsetsController =
            WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
            view.onApplyWindowInsets(windowInsets)
        }

    }

    private fun closeMorePopup() {
        llMorePopup.beGone()
    }

    private fun closeDeletePopup() {
//        showSystemUI()
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        blurDelete.beGone()
    }

    override fun onResume() {
        super.onResume()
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
        if(action){
            try {
                mMedium = intent.getSerializableExtra(MEDIUM) as Medium
                mMediaFiles.add(mMedium)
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
            toast(R.string.unknown_error_occurred)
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
            handleLockedFolderOpening(mPath.getParentPath()) { success ->
                if (success) {
                    initContinue()
                } else {
                    finish()
                }
            }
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

        view_pager.onGlobalLayout {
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
        view_pager.offscreenPageLimit = 2

        if (config.blackBackground) {
            view_pager.background = ColorDrawable(Color.TRANSPARENT)
        }

//        if (config.hideSystemUI) {
//            view_pager.onGlobalLayout {
//                Handler(Looper.getMainLooper()).postDelayed({
//                    fragmentClicked()
//                }, HIDE_SYSTEM_UI_DELAY)
//            }
//        }

//        window.decorView.setOnSystemUiVisibilityChangeListener { visibility ->
//            mIsFullScreen = if (isNougatPlus() && isInMultiWindowMode) {
//                visibility and View.SYSTEM_UI_FLAG_LOW_PROFILE != 0
//            } else if (visibility and View.SYSTEM_UI_FLAG_LOW_PROFILE == 0) {
//                false
//            } else {
//                visibility and View.SYSTEM_UI_FLAG_FULLSCREEN != 0
//            }
//
//            checkSystemUI()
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


    private fun setupOrientation() {
        if (!mIsOrientationLocked) {
            if (config.screenRotation == ROTATE_BY_DEVICE_ROTATION) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
            } else if (config.screenRotation == ROTATE_BY_SYSTEM_SETTING) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    private fun updatePagerItems(media: MutableList<Medium>) {
        val pagerAdapter = MyPagerAdapter(this, supportFragmentManager, media)
        if (!isDestroyed) {
            pagerAdapter.shouldInitFragment = mPos < 5
            view_pager.apply {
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
        val oldPosition = view_pager.currentItem
        val newPosition = if (forward) oldPosition + 1 else oldPosition - 1
        if (newPosition == -1 || newPosition > view_pager.adapter!!.count - 1) {
            slideshowEnded(forward)
        } else {
            view_pager.setCurrentItem(newPosition, false)
        }
    }

    private fun animatePagerTransition(forward: Boolean) {
        val oldPosition = view_pager.currentItem
        val animator = ValueAnimator.ofInt(0, view_pager.width)
        animator.addListener(object : Animator.AnimatorListener {
            override fun onAnimationEnd(animation: Animator) {
                if (view_pager.isFakeDragging) {
                    try {
                        view_pager.endFakeDrag()
                    } catch (ignored: Exception) {
                        stopSlideshow()
                    }

                    if (view_pager.currentItem == oldPosition) {
                        slideshowEnded(forward)
                    }
                }
            }

            override fun onAnimationCancel(animation: Animator) {
                view_pager.endFakeDrag()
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
                if (view_pager?.isFakeDragging == true) {
                    val dragPosition = animation.animatedValue as Int
                    val dragOffset = dragPosition - oldDragPosition
                    oldDragPosition = dragPosition
                    try {
                        view_pager.fakeDragBy(dragOffset * (if (forward) -1f else 1f))
                    } catch (e: Exception) {
                        stopSlideshow()
                    }
                }
            }
        })

        view_pager.beginFakeDrag()
        animator.start()
    }

    private fun slideshowEnded(forward: Boolean) {
        if (config.loopSlideshow) {
            if (forward) {
                view_pager.setCurrentItem(0, false)
            } else {
                view_pager.setCurrentItem(view_pager.adapter!!.count - 1, false)
            }
        } else {
            stopSlideshow()
            toast(R.string.slideshow_ended)
        }
    }

    private fun stopSlideshow() {
        if (mIsSlideshowActive) {
            view_pager.setPageTransformer(false, DefaultPageTransformer())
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
            (view_pager.adapter as? MyPagerAdapter)?.getCurrentFragment(view_pager.currentItem)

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
        if (!isRandomSorting || isExternalIntent()) {
            GetMediaAsynctask(
                    applicationContext,
                    mDirectory,
                    isPickImage = false,
                    isPickVideo = false,
                    showAll = mShowAll
            ) {
                gotMedia(it, refetchViewPagerPosition = refetchPosition)
            }.execute()
        }
    }

    private fun gotMedia(
            thumbnailItems: ArrayList<ThumbnailItem>,
            ignorePlayingVideos: Boolean = false,
            refetchViewPagerPosition: Boolean = false
    ) {
        val media = thumbnailItems.asSequence().filter {
            it is Medium && !mIgnoredPaths.contains(it.path)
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
        mPos = 0
        for ((i, medium) in items.withIndex()) {
            if (medium.name == mPath.getFilenameFromPath()) {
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
        view_pager.adapter?.let {
            val newAlpha = if (mIsFullScreen) 0f else 1f
            top_shadow.animate().alpha(newAlpha).start()
            relBottomBar.animate().alpha(newAlpha).withStartAction {
                relBottomBar.beVisible()
            }.withEndAction {
                relBottomBar.beVisibleIf(newAlpha == 1f)
            }.start()
            if(isVideo){
                relVideoDuration.animate().alpha(newAlpha).withStartAction {
                    relVideoDuration.beVisible()
                }.withEndAction {
                    relVideoDuration.beVisibleIf(newAlpha == 1f)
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
        view_pager.setCurrentItem(view_pager.currentItem - 1, false)
    }

    override fun goToNextItem() {
        view_pager.setCurrentItem(view_pager.currentItem + 1, false)
    }

    override fun launchViewVideoIntent(path: String) {
        hideKeyboard()
        ensureBackgroundThread {
            val newUri = getFinalUriFromPath(path, BuildConfig.APPLICATION_ID)
                    ?: return@ensureBackgroundThread
            val mimeType = getUriMimeType(path, newUri)
            Intent().apply {
                action = Intent.ACTION_VIEW
                setDataAndType(newUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(IS_FROM_GALLERY, true)
                putExtra(REAL_FILE_PATH, path)
                putExtra(SHOW_PREV_ITEM, view_pager.currentItem != 0)
                putExtra(SHOW_NEXT_ITEM, view_pager.currentItem != mMediaFiles.lastIndex)

                try {
//                    startActivityForResult(this, REQUEST_VIEW_VIDEO)
                    viewVideoResultLauncher.launch(this)
                } catch (e: ActivityNotFoundException) {
                    if (!tryGenericMimeType(this, mimeType, newUri)) {
                        toast(R.string.no_app_found)
                    }
                } catch (e: Exception) {
                    showErrorToast(e)
                }
            }
        }
    }

    var viewVideoResultLauncher = registerForActivityResult<Intent, ActivityResult>(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            if (data != null) {
                if (data.getBooleanExtra(GO_TO_NEXT_ITEM, false)) {
                    goToNextItem()
                } else if (data.getBooleanExtra(GO_TO_PREV_ITEM, false)) {
                    goToPrevItem()
                }
            }
        }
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

    private fun getCurrentMedia() =
            if (mAreSlideShowMediaVisible || mRandomSlideshowStopped) mSlideshowMedia else mMediaFiles

    private fun getCurrentPath() = getCurrentMedium()?.path ?: ""

    override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
        addressInfo = ""
        Handler(Looper.getMainLooper()).postDelayed({
            val fileDirItem =
                FileDirItem(getCurrentPath(), getCurrentPath().getFilenameFromPath(), getIsPathDirectory(getCurrentPath()))
            isVideo = fileDirItem.path.isVideoSlow()
            if(fileDirItem.path.isVideoSlow()){
                relVideoDuration.beVisible()
                tvVideoDuration.text = fileDirItem.getDuration(this)
            }else{
                relVideoDuration.beGone()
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

//    private fun deleteConfirmed() {
//        val currentMedium = getCurrentMedium()
//        val path = currentMedium?.path ?: return
//        if (getIsPathDirectory(path) || !path.isMediaFile()) {
//            return
//        }
//
//        val fileDirItem = currentMedium.toFileDirItem()
//        handleDeletion(fileDirItem)
//    }
//
//    private fun handleDeletion(fileDirItem: FileDirItem) {
//        mIgnoredPaths.add(fileDirItem.path)
//        val media = mMediaFiles.filter { !mIgnoredPaths.contains(it.path) } as ArrayList<Medium>
//        if (media.isNotEmpty()) {
//            runOnUiThread {
//                refreshUI(media, false)
//            }
//        }
//
//        if (media.size == 1) {
//            onPageSelected(0)
//        }
//
//        val file = File(fileDirItem.path)
//        file.delete()
//
//        val fileDeleted = ((!file.exists() && file.length() == 0L) || file.delete())
//
////        var fileDeleted = tryFastDocumentDelete(fileDirItem.path, true)
////        if (!fileDeleted) {
////            val document = getDocumentFile(fileDirItem.path)
////            if (document != null && (fileDirItem.isDirectory == document.isDirectory)) {
////                try {
////                    fileDeleted = (document.isFile) && DocumentsContract.deleteDocument(applicationContext.contentResolver, document.uri)
////                } catch (ignored: Exception) {
////                }
////            }
////        }
//
//        if (fileDeleted) {
//            deleteFromMediaStore(fileDirItem.path) { needsRescan ->
//                if (needsRescan) {
//                    rescanAndDeletePath(fileDirItem.path) {
//                        runOnUiThread {
//                            mIgnoredPaths.remove(fileDirItem.path)
//                            blurDelete.beGone()
//                        }
//                    }
//                } else {
//                    runOnUiThread {
//                        mIgnoredPaths.remove(fileDirItem.path)
//                        blurDelete.beGone()
//                    }
//                }
//            }
//        }
//
////        tryDeleteFileDirItem(fileDirItem, false, true) {
////            mIgnoredPaths.remove(fileDirItem.path)
////            if (media.isEmpty()) {
////                deleteDirectoryIfEmpty()
////                finish()
////            }
////        }
//    }

    private fun deleteConfirmed(skipRecycleBin: Boolean) {
        val currentMedium = getCurrentMedium()
        val path = currentMedium?.path ?: return
        if (getIsPathDirectory(path) || !path.isMediaFile()) {
            return
        }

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
                        tryDeleteFileDirItem(fileDirItem, false, false) {
                            closeDeletePopup()
                            mIgnoredPaths.remove(fileDirItem.path)
                            if (media.isEmpty()) {
                                deleteDirectoryIfEmpty()
                                finish()
                            }
                        }
                    } else {
                        toast(R.string.unknown_error_occurred)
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
//        Log.e("OnKey : ", currentFocus.toString() + " 0")
//        Log.e("OnKey", "$event")
        if(blur.isVisible()){
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER) {
                if (event.action == MotionEvent.ACTION_UP) {
                    blur.beGone()
                }
                return true
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if(!dPadLeftKeyPress){
                    dPadLeftKeyPress = true
                    val zoom = (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.currentZoom
                    if (zoom != null) {
                        if(zoom > 1F){
                            (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.moveLeft()
                            return false
                        }
                    }
                }
                return false
            }
            if(event.action == MotionEvent.ACTION_UP){
                dPadLeftKeyPress = false
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if(!dPadRightKeyPress){
                    dPadRightKeyPress = true
                    val zoom = (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.currentZoom
                    if (zoom != null) {
                        if(zoom > 1F){
                            (getCurrentFragment() as? PhotoFragment)?.ivZoomImage?.moveRight()
                            return false
                        }
                    }
                }
                return false
            }
            if(event.action == MotionEvent.ACTION_UP){
                dPadRightKeyPress = false
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
