package com.simplemobiletools.gallery.pro.interfaces

import android.view.View
import com.simplemobiletools.commons.models.FileDirItem
import com.simplemobiletools.gallery.pro.models.Medium
import com.simplemobiletools.gallery.pro.models.ThumbnailItem

interface MediaOperationsListener {
    fun refreshItems()

    fun tryDeleteFiles(fileDirItems: ArrayList<FileDirItem>)

    fun selectedPaths(paths: ArrayList<String>)

    fun updateMediaGridDecoration(media: ArrayList<ThumbnailItem>)
}

interface OnItemClickListener {
    fun onItemClick(view: View, medium: String, position: Int)
    fun onItemLongPress(path: String, medium: Medium, position: Int, isDpad: Boolean)
    fun onUpdateSelected(count: Int)
}
