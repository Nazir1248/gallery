package com.simplemobiletools.gallery.pro.adapters

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.KeyEvent
import android.view.Menu
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import com.bumptech.glide.Glide
import com.qtalk.recyclerviewfastscroller.RecyclerViewFastScroller
import com.simplemobiletools.commons.activities.BaseSimpleActivity
import com.simplemobiletools.commons.adapters.MyRecyclerViewAdapter
import com.simplemobiletools.commons.extensions.beVisible
import com.simplemobiletools.commons.extensions.beVisibleIf
import com.simplemobiletools.commons.extensions.getOTGPublicPath
import com.simplemobiletools.commons.extensions.getTimeFormat
import com.simplemobiletools.commons.extensions.hasOTGConnected
import com.simplemobiletools.commons.extensions.isPathOnOTG
import com.simplemobiletools.commons.views.MyRecyclerView
import com.simplemobiletools.commons.views.MySquareImageView
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.activities.MediaActivity
import com.simplemobiletools.gallery.pro.extensions.config
import com.simplemobiletools.gallery.pro.extensions.loadImage
import com.simplemobiletools.gallery.pro.helpers.SHOW_ALL
import com.simplemobiletools.gallery.pro.interfaces.MediaOperationsListener
import com.simplemobiletools.gallery.pro.models.Medium
import com.simplemobiletools.gallery.pro.models.ThumbnailItem
import com.simplemobiletools.gallery.pro.models.ThumbnailSection
import com.simplemobiletools.gallery.pro.views.CustomFontTextView


class MediaAdapter(
    activity: BaseSimpleActivity,
    var media: ArrayList<ThumbnailItem>,
    val listener: MediaOperationsListener?,
    val isAGetIntent: Boolean,
    val allowMultiplePicks: Boolean,
    val path: String,
    recyclerView: MyRecyclerView,
    var itemCLickListener: MediaActivity,
    itemClick: (Any,Int) -> Unit
) :
    MyRecyclerViewAdapter(activity, recyclerView, itemClick),
    RecyclerViewFastScroller.OnPopupTextUpdate {

    private val ITEM_SECTION = 0
    private val ITEM_MEDIUM_VIDEO_PORTRAIT = 1
    private val ITEM_MEDIUM_PHOTO = 2

    private val config = activity.config
    private var visibleItemPaths = ArrayList<String>()
    private var rotatedImagePaths = ArrayList<String>()
    private var currentMediaHash = media.hashCode()
    private val hasOTGConnected = activity.hasOTGConnected()

    private var scrollHorizontally = config.scrollHorizontally
    private var animateGifs = config.animateGifs
    private var cropThumbnails = config.cropThumbnails

    var sorting = config.getFolderSorting(if (config.showAll) SHOW_ALL else path)
    var dateFormat = config.dateFormat
    var timeFormat = activity.getTimeFormat()
    private var isSelection = false

    override fun getActionMenuId() = R.menu.cab_media

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {

        val layoutType = if (viewType == ITEM_SECTION) {
            R.layout.thumbnail_section
        } else {
            if (viewType == ITEM_MEDIUM_PHOTO) {
                R.layout.photo_item_grid
            } else {
                R.layout.video_item_grid
            }
        }
        return createViewHolder(layoutType, parent)
    }

    override fun onBindViewHolder(holder: MyRecyclerViewAdapter.ViewHolder, position: Int) {
        val tmbItem = media.getOrNull(position) ?: return

        val allowLongPress = false

        holder.bindView(tmbItem, tmbItem is Medium, allowLongPress) { itemView, adapterPosition ->
            if (tmbItem is Medium) {
                if(tmbItem.headerTitle.isNotEmpty()){
                    setupSection1(itemView, tmbItem)
                }else{
                    setupThumbnail(itemView, tmbItem, adapterPosition)
                }
            } else {
                setupSection(itemView, tmbItem as ThumbnailSection)
            }
        }
        bindViewHolder(holder)
    }

    override fun getItemCount() = media.size

    override fun getItemViewType(position: Int): Int {
        val tmbItem = media[position]
        return when {
            tmbItem is ThumbnailSection -> ITEM_SECTION
            (tmbItem as Medium).headerTitle.isNotEmpty() -> ITEM_SECTION
            (tmbItem as Medium).isVideo() || tmbItem.isPortrait() -> ITEM_MEDIUM_VIDEO_PORTRAIT
            else -> ITEM_MEDIUM_PHOTO
        }
    }

    override fun prepareActionMode(menu: Menu) {
        val selectedItems = getSelectedItems()
        if (selectedItems.isEmpty()) {
            return
        }
    }

    override fun actionItemPressed(id: Int) {
        if (selectedKeys.isEmpty()) {
            return
        }
    }

    override fun getSelectableItemCount() = media.filter { it is Medium }.size

    override fun getIsItemSelectable(position: Int) = !isASectionTitle(position)

    override fun getItemSelectionKey(position: Int) =
        (media.getOrNull(position) as? Medium)?.path?.hashCode()

    override fun getItemKeyPosition(key: Int) =
        media.indexOfFirst { (it as? Medium)?.path?.hashCode() == key }

    override fun onActionModeCreated() {}

    override fun onActionModeDestroyed() {}

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
//        if (!activity.isDestroyed) {
//            val itemView = holder.itemView
//            visibleItemPaths.remove(itemView.toString())
//            val tmb = itemView.medium_thumbnail
//            if (tmb != null) {
//                Glide.with(activity).clear(tmb)
//            }
//        }
    }

//    fun isASectionTitle(position: Int) = media.getOrNull(position) is ThumbnailSection

    fun isASectionTitle(position: Int): Boolean {
        val tmbItem = media.getOrNull(position)
        if (tmbItem is Medium) {
            if(tmbItem.headerTitle.isNotEmpty()){
                return true
            }
        }else if (tmbItem is ThumbnailSection){
            return media.getOrNull(position) is ThumbnailSection
        }
        return false
    }


    private fun getSelectedItems() =
        selectedKeys.mapNotNull { getItemWithKey(it) } as ArrayList<Medium>


    private fun getItemWithKey(key: Int): Medium? =
        media.firstOrNull { (it as? Medium)?.path?.hashCode() == key } as? Medium

    fun updateMedia(newMedia: ArrayList<ThumbnailItem>) {
        val thumbnailItems = newMedia.clone() as ArrayList<ThumbnailItem>
        if (thumbnailItems.hashCode() != currentMediaHash) {
            currentMediaHash = thumbnailItems.hashCode()
            media = thumbnailItems
            notifyDataSetChanged()
            finishActMode()
        }
    }

    fun updateSelection(){
        isSelection = !isSelection
    }

    fun isSelection(): Boolean{
        return isSelection
    }

    fun isItemSelected(path: String): Boolean{
        return selectedKeys.contains(path.hashCode())
    }

    fun toggleItemSelection(select: Boolean, pos: Int) {
        if (select && !getIsItemSelectable(pos)) {
            return
        }

        val itemKey = getItemSelectionKey(pos) ?: return
//        Log.e("toggleItemSelection : ", "call ${select} ${itemKey}")
        if ((select && selectedKeys.contains(itemKey)) || (!select && !selectedKeys.contains(itemKey))) {
            return
        }

        if (select) {
            selectedKeys.add(itemKey)
        } else {
            selectedKeys.remove(itemKey)
        }

        notifyItemChanged(pos)
    }

    fun selectAllItem() {
        val cnt = itemCount
        for (i in 0 until cnt) {
            toggleItemSelection(true, i)
        }
    }

    fun deSelectAllItem() {
        val cnt = itemCount
        for (i in 0 until cnt) {
            toggleItemSelection(false, i)
        }
    }

    private fun setupThumbnail(view: View, medium: Medium, position: Int) {
        val isSelected = selectedKeys.contains(medium.path.hashCode())
        val relMain = view.findViewById<RelativeLayout>(R.id.relMain)
        val relSelected = view.findViewById<RelativeLayout>(R.id.relSelected)
        val mediaItemHolder = view.findViewById<RelativeLayout>(R.id.media_item_holder)
        val playPortraitOutline = view.findViewById<ImageView>(R.id.play_portrait_outline)
        val mediumThumbnail = view.findViewById<MySquareImageView>(R.id.medium_thumbnail)

        val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
        val longHandler = Handler(Looper.getMainLooper())
        var isLongPressed = false

        view.apply {

            val sizeInDP = 5.5

            val marginInDp = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, sizeInDP.toFloat(), resources
                    .displayMetrics
            ).toInt()

            mediaItemHolder.setPadding(marginInDp, marginInDp, marginInDp, marginInDp)

            playPortraitOutline?.beVisibleIf(medium.isVideo() || medium.isPortrait())
            if (medium.isVideo()) {
                playPortraitOutline?.setImageResource(com.simplemobiletools.commons.R.drawable.ic_play_outline_vector)
                playPortraitOutline?.beVisible()
            }

            relSelected?.beVisibleIf(isSelected)

            var path = medium.path
            if (hasOTGConnected && context.isPathOnOTG(path)) {
                path = path.getOTGPublicPath(context)
            }

//            Glide.with(context).load(path).placeholder(R.drawable.bg_placeholder).into(medium_thumbnail)
            activity.loadImage(
                medium.type,
                path,
                mediumThumbnail,
                scrollHorizontally,
                animateGifs,
                cropThumbnails,
                3,
                medium.getKey(),
                rotatedImagePaths
            )

            relMain.setOnKeyListener(View.OnKeyListener { v, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            isLongPressed = false
                            longHandler.postDelayed({
                                isLongPressed = true
                                // Handle long press here
                                itemCLickListener.onItemLongPress(path,medium,position,true)
                            }, longPressTimeout)
                            true
                        }
                        KeyEvent.ACTION_UP -> {
                            longHandler.removeCallbacksAndMessages(null)
                            if (!isLongPressed) {
                                if(isSelection){
                                    toggleItemSelection(!isSelected, position)
                                }else{
                                    // Handle normal press here
                                    itemCLickListener.onItemClick(mediumThumbnail, path, true)
                                }
                            }
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
////                if(event.action == KeyEvent.ACTION_DOWN){
////                    if(keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER){
////                        itemCLickListener.onItemClick(mediumThumbnail, path, true)
////                        return@OnKeyListener true
////                    }
////                }
//                false
            })

            relMain.setOnLongClickListener {
                itemCLickListener.onItemLongPress(path,medium,position,false)
                true
            }
        }
    }

    private fun setupSection(view: View, section: ThumbnailSection) {
        val thumbnailSection = view.findViewById<CustomFontTextView>(R.id.thumbnail_section)
        view.apply {
            thumbnailSection.text = section.title
        }
    }

    private fun setupSection1(view: View, section: Medium) {
        val thumbnailSection = view.findViewById<CustomFontTextView>(R.id.thumbnail_section)
        view.apply {
            thumbnailSection.text = section.headerTitle
        }
    }

    override fun onChange(position: Int): String {
        var realIndex = position
        if (isASectionTitle(position)) {
            realIndex++
        }

        return (media[realIndex] as? Medium)?.getBubbleText(
            sorting,
            activity,
            dateFormat,
            timeFormat
        )
            ?: ""
    }

}
