package com.simplemobiletools.gallery.pro.activities

import android.animation.Animator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.provider.MediaStore
import android.provider.MediaStore.Images
import android.text.format.DateFormat
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.View.GONE
import android.view.View.VISIBLE
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.NonNull
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.print.PrintHelper
import androidx.viewpager.widget.ViewPager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.simplemobiletools.commons.extensions.beGone
import com.simplemobiletools.commons.extensions.beVisible
import com.simplemobiletools.commons.extensions.formatAsResolution
import com.simplemobiletools.commons.extensions.formatSize
import com.simplemobiletools.commons.extensions.getDoesFilePathExist
import com.simplemobiletools.commons.extensions.getFilenameFromPath
import com.simplemobiletools.commons.extensions.getFinalUriFromPath
import com.simplemobiletools.commons.extensions.getImageResolution
import com.simplemobiletools.commons.extensions.getIsPathDirectory
import com.simplemobiletools.commons.extensions.getLongValue
import com.simplemobiletools.commons.extensions.getParentPath
import com.simplemobiletools.commons.extensions.getProperBackgroundColor
import com.simplemobiletools.commons.extensions.getResolution
import com.simplemobiletools.commons.extensions.getStringValue
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.getUriMimeType
import com.simplemobiletools.commons.extensions.handleLockedFolderOpening
import com.simplemobiletools.commons.extensions.hasPermission
import com.simplemobiletools.commons.extensions.hideKeyboard
import com.simplemobiletools.commons.extensions.isGif
import com.simplemobiletools.commons.extensions.isPortrait
import com.simplemobiletools.commons.extensions.isRawFast
import com.simplemobiletools.commons.extensions.isSvg
import com.simplemobiletools.commons.extensions.isVideoFast
import com.simplemobiletools.commons.extensions.isVideoSlow
import com.simplemobiletools.commons.extensions.onGlobalLayout
import com.simplemobiletools.commons.extensions.recycleBinPath
import com.simplemobiletools.commons.extensions.scanPathRecursively
import com.simplemobiletools.commons.extensions.showErrorToast
import com.simplemobiletools.commons.extensions.toast
import com.simplemobiletools.commons.extensions.tryGenericMimeType
import com.simplemobiletools.commons.extensions.updateLastModified
import com.simplemobiletools.commons.helpers.FAVORITES
import com.simplemobiletools.commons.helpers.IS_FROM_GALLERY
import com.simplemobiletools.commons.helpers.NOMEDIA
import com.simplemobiletools.commons.helpers.REAL_FILE_PATH
import com.simplemobiletools.commons.helpers.REQUEST_EDIT_IMAGE
import com.simplemobiletools.commons.helpers.SORT_BY_RANDOM
import com.simplemobiletools.commons.helpers.ensureBackgroundThread
import com.simplemobiletools.commons.models.FileDirItem
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.Util.Blur.BlurAlgorithm
import com.simplemobiletools.gallery.pro.Util.Blur.RenderEffectBlur
import com.simplemobiletools.gallery.pro.Util.Blur.RenderScriptBlur
import com.simplemobiletools.gallery.pro.adapters.MyPagerAdapter
import com.simplemobiletools.gallery.pro.asynctasks.GetMediaAsynctask
import com.simplemobiletools.gallery.pro.databinding.BottomDetailsDialogBinding
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.hideSystemUI
import com.simplemobiletools.gallery.pro.extensions.isDownloadsFolder
import com.simplemobiletools.gallery.pro.extensions.shareMediumPath
import com.simplemobiletools.gallery.pro.extensions.showSystemUI
import com.simplemobiletools.gallery.pro.fragments.VideoFragment
import com.simplemobiletools.gallery.pro.fragments.ViewPagerFragment
import com.simplemobiletools.gallery.pro.helpers.DefaultPageTransformer
import com.simplemobiletools.gallery.pro.helpers.GO_TO_NEXT_ITEM
import com.simplemobiletools.gallery.pro.helpers.GO_TO_PREV_ITEM
import com.simplemobiletools.gallery.pro.helpers.IS_VIEW_INTENT
import com.simplemobiletools.gallery.pro.helpers.MAX_PRINT_SIDE_SIZE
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
import kotlinx.android.synthetic.main.activity_medium.details
import kotlinx.android.synthetic.main.activity_medium.fragment_holder
import kotlinx.android.synthetic.main.activity_medium.llDuration
import kotlinx.android.synthetic.main.activity_medium.medium_thumbnail
import kotlinx.android.synthetic.main.activity_medium.relBack
import kotlinx.android.synthetic.main.activity_medium.share
import kotlinx.android.synthetic.main.activity_medium.tvDuration
import kotlinx.android.synthetic.main.activity_medium.tvIvName
import kotlinx.android.synthetic.main.activity_medium.tvLastModified
import kotlinx.android.synthetic.main.activity_medium.tvPath
import kotlinx.android.synthetic.main.activity_medium.tvResolution
import kotlinx.android.synthetic.main.activity_medium.tvSize
import kotlinx.android.synthetic.main.activity_medium.view_pager
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.Objects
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

//    @MainThread
//    override fun onBackPressed() {
//        onBackPressedDispatcher.onBackPressed()
//        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
//        finish()
//    }

    private fun onBackPress(){
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    private val onBackPressedCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackPress()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_medium)

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        window.decorView.setBackgroundColor(getProperBackgroundColor())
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
        window.statusBarColor = ContextCompat.getColor(this,R.color.bg_detail)
        window.setBackgroundDrawableResource(R.color.white)
    }

    private fun setupBlurView() {
//        blur.clipToOutline = true
//        blur.outlineProvider = object : ViewOutlineProvider() {
//            override fun getOutline(view: View, outline: Outline) {
//                blur.background.getOutline(outline)
//                outline.alpha = 1f
//            }
//        }

        val radius = 5f

        //set background, if your root layout doesn't have one
        val windowBackground = window.decorView.background
        val algorithm = getBlurAlgorithm()
        blur.setupWith(fragment_holder, algorithm)
            .setFrameClearDrawable(windowBackground)
            .setBlurRadius(radius)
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

            if(fileDirItem.path.isVideoSlow()){
                llDuration.beVisible()
                tvDuration.text = fileDirItem.getDuration(this)
            }
        }
    }

    private fun initNewUi() {
        relBack.setOnClickListener {
            onBackPress()
        }
        share.setOnClickListener { shareMediumPath(getCurrentPath()) }
        details.setOnClickListener {
//            showProperties()

            setupBlurView()

            setDetailsData(this,getCurrentPath())
        }
        blur.setOnClickListener {
            blur.beGone()
        }
    }


    override fun onResume() {
        super.onResume()
        updateMenuColors()
        if (!hasPermission(getPermissionToRequest())) {
            finish()
            return
        }
        setupOrientation()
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

    private fun initViewPager() {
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

        if (!getDoesFilePathExist(mPath) && getPortraitPath() == "") {
            finish()
            return
        }

//        hideSystemUI(true)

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
            showSystemUI(true)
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
            } else {
                (getCurrentFragment() as? VideoFragment)!!.playVideo()
            }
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

    private fun showProperties() {
        if (getCurrentMedium() != null) {
//            PropertiesDialog(this, getCurrentPath(), false)
            showDetailsDialog(this, getCurrentPath())
        }
    }

    private fun showDetailsDialog(context: Context?, path: String) {
        if (context != null) {
            val dialog = BottomSheetDialog(context, R.style.BottomSheetDialog)
            if (!dialog.isShowing) {
                val dialogBinding = BottomDetailsDialogBinding.inflate(LayoutInflater.from(context))
                dialog.setContentView(dialogBinding.root)
                val window = dialog.window

                val flags =
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                window?.decorView?.systemUiVisibility = flags
                dialog.window?.setFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                )

                dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED

                window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                window?.setBackgroundDrawableResource(android.R.color.transparent)
                Objects.requireNonNull(window)?.setLayout(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )

                Glide.with(context).load(path).diskCacheStrategy(DiskCacheStrategy.ALL)
                        .skipMemoryCache(false).into(dialogBinding.mediumThumbnail)

                val fileDirItem =
                        FileDirItem(path, path.getFilenameFromPath(), context.getIsPathDirectory(path))
                dialogBinding.tvIvName.text = fileDirItem.name.toString()
                dialogBinding.tvSize.text = fileDirItem.getProperSize(this, true).formatSize()
                dialogBinding.tvResolution.text =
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
                    dialogBinding.tvLastModified.text =
                            fileDirItem.getLastModified(this).formatDate(this)
                }
                dialogBinding.tvPath.text = path
                dialogBinding.btnOk.setOnClickListener {
                    dialog.dismiss()
                }
                dialog.show()
//                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            }
        }
    }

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


    private fun printFile() {
        sendPrintIntent(getCurrentPath())
    }

    private fun sendPrintIntent(path: String) {
        val printHelper = PrintHelper(this)
        printHelper.scaleMode = PrintHelper.SCALE_MODE_FIT
        printHelper.orientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        try {
            val resolution = path.getImageResolution(this)
            if (resolution == null) {
                toast(R.string.unknown_error_occurred)
                return
            }

            var requestedWidth = resolution.x
            var requestedHeight = resolution.y

            if (requestedWidth >= MAX_PRINT_SIDE_SIZE) {
                requestedHeight =
                        (requestedHeight / (requestedWidth / MAX_PRINT_SIDE_SIZE.toFloat())).toInt()
                requestedWidth = MAX_PRINT_SIDE_SIZE
            } else if (requestedHeight >= MAX_PRINT_SIDE_SIZE) {
                requestedWidth =
                        (requestedWidth / (requestedHeight / MAX_PRINT_SIDE_SIZE.toFloat())).toInt()
                requestedHeight = MAX_PRINT_SIDE_SIZE
            }

            val options =
                    RequestOptions().skipMemoryCache(true).diskCacheStrategy(DiskCacheStrategy.NONE)

            Glide.with(this).asBitmap().load(path).apply(options)
                    .listener(object : RequestListener<Bitmap> {
                        override fun onLoadFailed(
                                e: GlideException?,
                                model: Any?,
                                target: Target<Bitmap>?,
                                isFirstResource: Boolean
                        ): Boolean {
                            showErrorToast(e?.localizedMessage ?: "")
                            return false
                        }

                        override fun onResourceReady(
                                bitmap: Bitmap?,
                                model: Any?,
                                target: Target<Bitmap>?,
                                dataSource: DataSource?,
                                isFirstResource: Boolean
                        ): Boolean {
                            if (bitmap != null) {
                                printHelper.printBitmap(path.getFilenameFromPath(), bitmap)
                            }

                            return false
                        }
                    }).submit(requestedWidth, requestedHeight)
        } catch (e: Exception) {
        }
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

        val isPlaying = (getCurrentFragment() as? VideoFragment)?.mIsPlaying == true
        if (!ignorePlayingVideos && isPlaying && !isExternalIntent()) {
            return
        }

        refreshUI(media, refetchViewPagerPosition)
    }

    private fun refreshUI(media: ArrayList<Medium>, refetchViewPagerPosition: Boolean) {
        mPrevHashcode = media.hashCode()
        mMediaFiles = media

        if (refetchViewPagerPosition || mPos == -1) {
            mPos = getPositionInList(media)
            if (mPos == -1) {
                min(mPos, media.lastIndex)
            }
        }

        updatePagerItems(mMediaFiles.toMutableList())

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
//        checkSystemUI()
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

//    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
//        if (requestCode == REQUEST_EDIT_IMAGE && resultCode == Activity.RESULT_OK && resultData != null) {
//            mPos = -1
//            mPrevHashcode = 0
//            refreshViewPager()
//        } else if (requestCode == REQUEST_VIEW_VIDEO && resultCode == Activity.RESULT_OK && resultData != null) {
//            if (resultData.getBooleanExtra(GO_TO_NEXT_ITEM, false)) {
//                goToNextItem()
//            } else if (resultData.getBooleanExtra(GO_TO_PREV_ITEM, false)) {
//                goToPrevItem()
//            }
//        }
//        super.onActivityResult(requestCode, resultCode, resultData)
//    }

    private fun checkSystemUI() {
        if (mIsFullScreen) {
            hideSystemUI(true)
        } else {
            stopSlideshow()
            showSystemUI(true)
        }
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

    override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {}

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
}
