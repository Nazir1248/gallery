package com.simplemobiletools.gallery.pro.extensions
import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.drawable.PictureDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.*
import android.provider.MediaStore.Files
import android.provider.MediaStore.Images
import android.util.Log
import android.widget.ImageView
import androidx.annotation.RequiresApi
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.signature.ObjectKey
import com.simplemobiletools.commons.extensions.*
import com.simplemobiletools.commons.helpers.*
import com.simplemobiletools.commons.views.MySquareImageView
import com.simplemobiletools.gallery.pro.R
import com.simplemobiletools.gallery.pro.databases.GalleryDatabase
import com.simplemobiletools.gallery.pro.helpers.*
import com.simplemobiletools.gallery.pro.interfaces.*
import com.simplemobiletools.gallery.pro.models.*
import com.simplemobiletools.gallery.pro.svg.SvgSoftwareLayerSetter
import com.squareup.picasso.Picasso
import pl.droidsonroids.gif.GifDrawable
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.abs


val Context.audioManager get() = getSystemService(Context.AUDIO_SERVICE) as AudioManager

val Context.mediaDB: MediumDao get() = GalleryDatabase.getInstance(applicationContext).MediumDao()

fun Context.getHumanizedFilename(path: String): String {
    val humanized = humanizePath(path)
    return humanized.substring(humanized.lastIndexOf("/") + 1)
}

val Context.config: Config get() = Config.newInstance(applicationContext)

val Context.recycleBin: File get() = filesDir
val cornerRadius = 30

fun Context.movePinnedDirectoriesToFront(dirs: ArrayList<Directory>): ArrayList<Directory> {
    val foundFolders = ArrayList<Directory>()
    val pinnedFolders = config.pinnedFolders

    dirs.forEach {
        if (pinnedFolders.contains(it.path)) {
            foundFolders.add(it)
        }
    }

    dirs.removeAll(foundFolders)
    dirs.addAll(0, foundFolders)
    if (config.tempFolderPath.isNotEmpty()) {
        val newFolder = dirs.firstOrNull { it.path == config.tempFolderPath }
        if (newFolder != null) {
            dirs.remove(newFolder)
            dirs.add(0, newFolder)
        }
    }

    if (config.showRecycleBinAtFolders && config.showRecycleBinLast) {
        val binIndex = dirs.indexOfFirst { it.isRecycleBin() }
        if (binIndex != -1) {
            val bin = dirs.removeAt(binIndex)
            dirs.add(bin)
        }
    }
    return dirs
}

@Suppress("UNCHECKED_CAST")
fun Context.getSortedDirectories(source: ArrayList<Directory>): ArrayList<Directory> {
    val sorting = config.directorySorting
    val dirs = source.clone() as ArrayList<Directory>

    if (sorting and SORT_BY_RANDOM != 0) {
        dirs.shuffle()
        return movePinnedDirectoriesToFront(dirs)
    } else if (sorting and SORT_BY_CUSTOM != 0) {
        val newDirsOrdered = ArrayList<Directory>()
        config.customFoldersOrder.split("|||").forEach { path ->
            val index = dirs.indexOfFirst { it.path == path }
            if (index != -1) {
                val dir = dirs.removeAt(index)
                newDirsOrdered.add(dir)
            }
        }

        dirs.mapTo(newDirsOrdered, { it })
        return newDirsOrdered
    }

    dirs.sortWith(Comparator { o1, o2 ->
        o1 as Directory
        o2 as Directory

        var result = when {
            sorting and SORT_BY_NAME != 0 -> {
                if (o1.sortValue.isEmpty()) {
                    o1.sortValue = o1.name.toLowerCase()
                }

                if (o2.sortValue.isEmpty()) {
                    o2.sortValue = o2.name.toLowerCase()
                }

                if (sorting and SORT_USE_NUMERIC_VALUE != 0) {
                    AlphanumericComparator().compare(
                            o1.sortValue.normalizeString().toLowerCase(),
                            o2.sortValue.normalizeString().toLowerCase()
                    )
                } else {
                    o1.sortValue.normalizeString().toLowerCase()
                            .compareTo(o2.sortValue.normalizeString().toLowerCase())
                }
            }

            sorting and SORT_BY_PATH != 0 -> {
                if (o1.sortValue.isEmpty()) {
                    o1.sortValue = o1.path.toLowerCase()
                }

                if (o2.sortValue.isEmpty()) {
                    o2.sortValue = o2.path.toLowerCase()
                }

                if (sorting and SORT_USE_NUMERIC_VALUE != 0) {
                    AlphanumericComparator().compare(
                            o1.sortValue.toLowerCase(),
                            o2.sortValue.toLowerCase()
                    )
                } else {
                    o1.sortValue.toLowerCase().compareTo(o2.sortValue.toLowerCase())
                }
            }
            sorting and SORT_BY_PATH != 0 -> AlphanumericComparator().compare(
                    o1.sortValue.toLowerCase(),
                    o2.sortValue.toLowerCase()
            )
            sorting and SORT_BY_SIZE != 0 -> (o1.sortValue.toLongOrNull()
                    ?: 0).compareTo(o2.sortValue.toLongOrNull() ?: 0)
            sorting and SORT_BY_DATE_MODIFIED != 0 -> (o1.sortValue.toLongOrNull() ?: 0).compareTo(
                    o2.sortValue.toLongOrNull() ?: 0
            )
            else -> (o1.sortValue.toLongOrNull() ?: 0).compareTo(o2.sortValue.toLongOrNull() ?: 0)
        }

        if (sorting and SORT_DESCENDING != 0) {
            result *= -1
        }
        result
    })

    return movePinnedDirectoriesToFront(dirs)
}

fun Context.getNoMediaFoldersSync(): ArrayList<String> {
    val folders = ArrayList<String>()

    val uri = Files.getContentUri("external")
    val projection = arrayOf(Files.FileColumns.DATA)
    val selection = "${Files.FileColumns.MEDIA_TYPE} = ? AND ${Files.FileColumns.TITLE} LIKE ?"
    val selectionArgs = arrayOf(Files.FileColumns.MEDIA_TYPE_NONE.toString(), "%$NOMEDIA%")
    val sortOrder = "${Files.FileColumns.DATE_MODIFIED} DESC"
    val OTGPath = config.OTGPath

    var cursor: Cursor? = null
    try {
        cursor = contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
        if (cursor?.moveToFirst() == true) {
            do {
                val path = cursor.getStringValue(Files.FileColumns.DATA) ?: continue
                val noMediaFile = File(path)
                if (getDoesFilePathExist(
                                noMediaFile.absolutePath,
                                OTGPath
                        ) && noMediaFile.name == NOMEDIA
                ) {
                    noMediaFile.parent?.let { folders.add(it) }
                }
            } while (cursor.moveToNext())
        }
    } catch (ignored: Exception) {
    } finally {
        cursor?.close()
    }

    return folders
}

fun Context.loadImage(
        type: Int, path: String, target: MySquareImageView, horizontalScroll: Boolean, animateGifs: Boolean, cropThumbnails: Boolean,
        roundCorners: Int, signature: ObjectKey, skipMemoryCacheAtPaths: ArrayList<String>? = null
) {
    target.isHorizontalScrolling = horizontalScroll
    if (type == TYPE_IMAGES || type == TYPE_VIDEOS || type == TYPE_RAWS || type == TYPE_PORTRAITS) {
        if (type == TYPE_IMAGES && path.isPng()) {
            loadPng(path, target, cropThumbnails, roundCorners, signature, skipMemoryCacheAtPaths)
        } else {
            loadJpg(path, target, cropThumbnails, roundCorners, signature, skipMemoryCacheAtPaths)
        }
    }else if (type == TYPE_SVGS) {
        loadSVG(path, target, cropThumbnails, roundCorners, signature)
    }
}

fun Context.loadPng(
        path: String,
        target: MySquareImageView,
        cropThumbnails: Boolean,
        roundCorners: Int,
        signature: ObjectKey,
        skipMemoryCacheAtPaths: ArrayList<String>? = null
) {
    val options = RequestOptions()
            .signature(signature)
            .skipMemoryCache(skipMemoryCacheAtPaths?.contains(path) == true)
            .priority(Priority.LOW)
            .placeholder(R.drawable.bg_placeholder)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .dontAnimate()

    if (cropThumbnails) options.centerCrop() else options.fitCenter()
    var builder = Glide.with(this)
            .asBitmap()
            .load(path)
            .apply(options)
            .listener(object : RequestListener<Bitmap> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    targetBitmap: Target<Bitmap>,
                    isFirstResource: Boolean
                ): Boolean {
                    tryLoadingWithPicasso(path, target, cropThumbnails, roundCorners, signature)
                    return true
                }

                override fun onResourceReady(
                    resource: Bitmap,
                    model: Any,
                    targetBitmap: Target<Bitmap>?,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {
                    return false
                }
            })

    if (roundCorners != ROUNDED_CORNERS_NONE) {
        val cornerSize = if (roundCorners == ROUNDED_CORNERS_SMALL) com.simplemobiletools.commons.R.dimen.rounded_corner_radius_small else com.simplemobiletools.commons.R.dimen.rounded_corner_radius_big
        val cornerRadius = resources.getDimension(cornerSize).toInt()
        builder = builder.transform(CenterCrop(), RoundedCorners(cornerRadius))
    }

    builder.into(target)
}

fun Context.loadJpg(
        path: String,
        target: MySquareImageView,
        cropThumbnails: Boolean,
        roundCorners: Int,
        signature: ObjectKey,
        skipMemoryCacheAtPaths: ArrayList<String>? = null
) {
    val options = RequestOptions()
            .signature(signature)
            .skipMemoryCache(skipMemoryCacheAtPaths?.contains(path) == true)
            .priority(Priority.LOW)
            .placeholder(R.drawable.bg_placeholder)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .dontAnimate()

    if (cropThumbnails) options.centerCrop() else options.fitCenter()
    var builder = Glide.with(this)
            .load(path)
            .apply(options)

    if (roundCorners != ROUNDED_CORNERS_NONE) {
        val cornerSize = if (roundCorners == ROUNDED_CORNERS_SMALL) com.simplemobiletools.commons.R.dimen.rounded_corner_radius_small else com.simplemobiletools.commons.R.dimen.rounded_corner_radius_big
        val cornerRadius = resources.getDimension(cornerSize).toInt()
        builder = builder.transform(CenterCrop(), RoundedCorners(cornerRadius))
    }

    builder.into(target)
}

fun Context.loadStaticGIF(
        path: String,
        target: MySquareImageView,
        cropThumbnails: Boolean,
        roundCorners: Int,
        signature: ObjectKey,
        skipMemoryCacheAtPaths: ArrayList<String>? = null
) {
    val options = RequestOptions()
            .signature(signature)
            .skipMemoryCache(skipMemoryCacheAtPaths?.contains(path) == true)
            .priority(Priority.LOW)
            .encodeFormat(Bitmap.CompressFormat.WEBP)
            .downsample(DownsampleStrategy.AT_MOST)
            .placeholder(R.drawable.bg_placeholder)
            .format(DecodeFormat.PREFER_RGB_565)
            .dontAnimate()
    if (cropThumbnails) options.centerCrop() else options.fitCenter()
    var builder = Glide.with(this)
            .asBitmap() // make sure the GIF wont animate
            .load(path)
            .apply(options)

    if (roundCorners != ROUNDED_CORNERS_NONE) {
        val cornerSize = if (roundCorners == ROUNDED_CORNERS_SMALL) com.simplemobiletools.commons.R.dimen.rounded_corner_radius_small else com.simplemobiletools.commons.R.dimen.rounded_corner_radius_big
        val cornerRadius = resources.getDimension(cornerSize).toInt()
        builder = builder.transform(CenterCrop(), RoundedCorners(cornerRadius))
    }

    builder.into(target)
}

fun Context.loadSVG(path: String, target: MySquareImageView, cropThumbnails: Boolean, roundCorners: Int, signature: ObjectKey) {
    target.scaleType = if (cropThumbnails) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER

    val options = RequestOptions().signature(signature)
            .encodeFormat(Bitmap.CompressFormat.WEBP)
            .downsample(DownsampleStrategy.AT_MOST)
            .format(DecodeFormat.PREFER_RGB_565)
            .dontAnimate()
    var builder = Glide.with(this)
            .`as`(PictureDrawable::class.java)
            .listener(SvgSoftwareLayerSetter())
            .load(path)
            .apply(options)
            .placeholder(R.drawable.bg_placeholder)
            .transition(DrawableTransitionOptions.withCrossFade())

    if (roundCorners != ROUNDED_CORNERS_NONE) {
        val cornerSize = if (roundCorners == ROUNDED_CORNERS_SMALL) com.simplemobiletools.commons.R.dimen.rounded_corner_radius_small else com.simplemobiletools.commons.R.dimen.rounded_corner_radius_big
        val cornerRadius = resources.getDimension(cornerSize).toInt()
        builder = builder.transform(CenterCrop(), RoundedCorners(cornerRadius))
    }

    builder.into(target)
}

// intended mostly for Android 11 issues, that fail loading PNG files bigger than 10 MB
fun Context.tryLoadingWithPicasso(path: String, view: MySquareImageView, cropThumbnails: Boolean, roundCorners: Int, signature: ObjectKey) {
    var pathToLoad = "file://$path"
    pathToLoad = pathToLoad.replace("%", "%25").replace("#", "%23")

    try {
        var builder = Picasso.get()
                .load(pathToLoad)
                .stableKey(signature.toString())
                .placeholder(R.drawable.bg_placeholder)

        builder = if (cropThumbnails) {
            builder.centerCrop().fit()
        } else {
            builder.centerInside()
        }

        if (roundCorners != ROUNDED_CORNERS_NONE) {
            val cornerSize = if (roundCorners == ROUNDED_CORNERS_SMALL) com.simplemobiletools.commons.R.dimen.rounded_corner_radius_small else com.simplemobiletools.commons.R.dimen.rounded_corner_radius_big
            val cornerRadius = resources.getDimension(cornerSize).toInt()
            builder = builder.transform(PicassoRoundedCornersTransformation(cornerRadius.toFloat()))
        }

        builder.into(view)
    } catch (e: Exception) {
    }
}

fun Context.getCachedMedia(
        path: String,
        getVideosOnly: Boolean = false,
        getImagesOnly: Boolean = false,
        callback: (ArrayList<ThumbnailItem>) -> Unit
) {
    ensureBackgroundThread {
        val mediaFetcher = MediaFetcher(this)
        val foldersToScan =
                if (path.isEmpty()) mediaFetcher.getFoldersToScan() else arrayListOf(path)
        var media = ArrayList<Medium>()

        if (path == FAVORITES) {
            media.addAll(mediaDB.getFavorites())
        }

        if (path == RECYCLE_BIN) {
            media.addAll(getUpdatedDeletedMedia())
        }

        if (config.filterMedia and TYPE_PORTRAITS != 0) {
            val foldersToAdd = ArrayList<String>()
            for (folder in foldersToScan) {
                val allFiles = File(folder).listFiles() ?: continue
                allFiles.filter { it.name.startsWith("img_", true) && it.isDirectory }.forEach {
                    foldersToAdd.add(it.absolutePath)
                }
            }
            foldersToScan.addAll(foldersToAdd)
        }

        val shouldShowHidden = config.shouldShowHidden
        foldersToScan.filter { path.isNotEmpty() || !config.isFolderProtected(it) }.forEach {
            try {
                val currMedia = mediaDB.getMediaFromPath(it)
                media.addAll(currMedia)
            } catch (ignored: Exception) {
            }
        }

        if (!shouldShowHidden) {
            media = media.filter { !it.path.contains("/.") } as ArrayList<Medium>
        }

        val filterMedia = config.filterMedia
        media = (when {
            getVideosOnly -> media.filter { it.type == TYPE_VIDEOS }
            getImagesOnly -> media.filter { it.type == TYPE_IMAGES }
            else -> media.filter {
                (filterMedia and TYPE_IMAGES != 0 && it.type == TYPE_IMAGES) ||
                        (filterMedia and TYPE_VIDEOS != 0 && it.type == TYPE_VIDEOS) ||
                        (filterMedia and TYPE_GIFS != 0 && it.type == TYPE_GIFS) ||
                        (filterMedia and TYPE_RAWS != 0 && it.type == TYPE_RAWS) ||
                        (filterMedia and TYPE_SVGS != 0 && it.type == TYPE_SVGS) ||
                        (filterMedia and TYPE_PORTRAITS != 0 && it.type == TYPE_PORTRAITS)
            }
        }) as ArrayList<Medium>

        val pathToUse = if (path.isEmpty()) SHOW_ALL else path
        mediaFetcher.sortMedia(media, config.getFolderSorting(pathToUse))
        val grouped = mediaFetcher.groupMediaTitle(media, pathToUse)
        callback(grouped.clone() as ArrayList<ThumbnailItem>)
        val OTGPath = config.OTGPath

        try {
            val mediaToDelete = ArrayList<Medium>()
            // creating a new thread intentionally, do not reuse the common background thread
            Thread {
                media.filter { !getDoesFilePathExist(it.path, OTGPath) }.forEach {
                    if (it.path.startsWith(recycleBinPath)) {
                        deleteDBPath(it.path)
                    } else {
                        mediaToDelete.add(it)
                    }
                }

                if (mediaToDelete.isNotEmpty()) {
                    try {
                        mediaDB.deleteMedia(*mediaToDelete.toTypedArray())

//                        mediaToDelete.filter { it.isFavorite }.forEach {
//                            favoritesDB.deleteFavoritePath(it.path)
//                        }
                    } catch (ignored: Exception) {
                    }
                }
            }.start()
        } catch (ignored: Exception) {
        }
    }
}

fun Context.getFavoritePaths(): ArrayList<String> {
    return ArrayList();

}

// based on https://github.com/sannies/mp4parser/blob/master/examples/src/main/java/com/google/code/mp4parser/example/PrintStructure.java
fun Context.parseFileChannel(
        path: String,
        fc: FileChannel,
        level: Int,
        start: Long,
        end: Long,
        callback: () -> Unit
) {
    val FILE_CHANNEL_CONTAINERS = arrayListOf("moov", "trak", "mdia", "minf", "udta", "stbl")
    try {
        var iteration = 0
        var currEnd = end
        fc.position(start)
        if (currEnd <= 0) {
            currEnd = start + fc.size()
        }

        while (currEnd - fc.position() > 8) {
            // just a check to avoid deadloop at some videos
            if (iteration++ > 50) {
                return
            }

            val begin = fc.position()
            val byteBuffer = ByteBuffer.allocate(8)
            fc.read(byteBuffer)
            byteBuffer.rewind()
            val size = IsoTypeReader.readUInt32(byteBuffer)
            val type = IsoTypeReader.read4cc(byteBuffer)
            val newEnd = begin + size

            if (type == "uuid") {
                val fis = FileInputStream(File(path))
                fis.skip(begin)

                val sb = StringBuilder()
                val buffer = ByteArray(1024)
                while (sb.length < size) {
                    val n = fis.read(buffer)
                    if (n != -1) {
                        sb.append(String(buffer, 0, n))
                    } else {
                        break
                    }
                }

                val xmlString = sb.toString().toLowerCase()
                if (xmlString.contains("gspherical:projectiontype>equirectangular") || xmlString.contains("gspherical:projectiontype=\"equirectangular\"")) {
                    callback.invoke()
                }
                return
            }

            if (FILE_CHANNEL_CONTAINERS.contains(type)) {
                parseFileChannel(path, fc, level + 1, begin + 8, newEnd, callback)
            }

            fc.position(newEnd)
        }
    } catch (ignored: Exception) {
    }
}

fun Context.addPathToDB(path: String) {
    ensureBackgroundThread {
        if (!getDoesFilePathExist(path)) {
            return@ensureBackgroundThread
        }

        val type = when {
            path.isVideoFast() -> TYPE_VIDEOS
            path.isGif() -> TYPE_GIFS
            path.isRawFast() -> TYPE_RAWS
            path.isSvg() -> TYPE_SVGS
            path.isPortrait() -> TYPE_PORTRAITS
            else -> TYPE_IMAGES
        }

        try {
            val isFavorite = false
            val videoDuration = if (type == TYPE_VIDEOS) getDuration(path) ?: 0 else 0
            val medium = Medium(
                null, path.getFilenameFromPath(), path, path.getParentPath(), System.currentTimeMillis(), System.currentTimeMillis(),
                File(path).length(), type, videoDuration, isFavorite, 0L, 0L
            )

            mediaDB.insert(medium)

            val intent = Intent("com.update.PATH_UPDATED")
            intent.putExtra("newPath", path)
            sendBroadcast(intent)
        } catch (ignored: Exception) {
            ignored.printStackTrace()
        }
    }
}

fun Context.getFileDateTaken(path: String): Long {
    val projection = arrayOf(
            Images.Media.DATE_TAKEN
    )

    val uri = Files.getContentUri("external")
    val selection = "${Images.Media.DATA} = ?"
    val selectionArgs = arrayOf(path)

    try {
        val cursor = contentResolver.query(uri, projection, selection, selectionArgs, null)
        cursor?.use {
            if (cursor.moveToFirst()) {
                return cursor.getLongValue(Images.Media.DATE_TAKEN)
            }
        }
    } catch (ignored: Exception) {
    }

    return 0L
}

// remove the "recycle_bin" from the file path prefix, replace it with real bin path /data/user...
fun Context.getUpdatedDeletedMedia(): ArrayList<Medium> {
    val media = try {
        mediaDB.getDeletedMedia() as ArrayList<Medium>
    } catch (ignored: Exception) {
        ArrayList()
    }

    media.forEach {
        it.path = File(recycleBinPath, it.path.removePrefix(RECYCLE_BIN)).toString()
    }
    return media
}

fun Context.deleteDBPath(path: String) {
    deleteMediumWithPath(path.replaceFirst(recycleBinPath, RECYCLE_BIN))
}

fun Context.deleteMediumWithPath(path: String) {
    try {
        mediaDB.deleteMediumPath(path)
    } catch (ignored: Exception) {
        ignored.printStackTrace()
    }
}

fun Context.updateDBMediaPath(oldPath: String, newPath: String) {
    val newFilename = newPath.getFilenameFromPath()
    val newParentPath = newPath.getParentPath()
    try {
        mediaDB.updateMedium(newFilename, newPath, newParentPath, oldPath)
    } catch (ignored: Exception) {
    }
}
fun Context.updateInMediaStore(oldPath: String, newPath: String, callback: (() -> Unit)? = null) {
    try {

        if (!areSameVolume(oldPath, newPath)) {
            Log.d("updateInMediaStore : ", "Cannot rename across volumes: $oldPath to $newPath")
            return
        }
        val uri = getFileUriNew(oldPath)

        if (uri == null) {
            Log.d("updateInMediaStore : ", "File not found in MediaStore: $oldPath")
            return
        }

        val isOwnedByApp = isFileOwnedByApp(uri)

        if (isOwnedByApp) {
            renameFileAndUpdateMediaStore(uri, oldPath, newPath){
                callback?.invoke()
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun Context.getFileUriNew(filePath: String): Uri? {
    val projection = arrayOf(MediaColumns._ID, MediaColumns.DATA)
    val selection = "${MediaColumns.DATA} = ?"
    val selectionArgs = arrayOf(filePath)

    contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        projection,
        selection,
        selectionArgs,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaColumns._ID))
//            val storedPath = cursor.getString(cursor.getColumnIndexOrThrow(MediaColumns.DATA))
//            println("Found file in MediaStore: ID=$id, StoredPath=$storedPath")
            return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
        }
    }
    return null
}

private fun Context.isFileOwnedByApp(uri: Uri): Boolean {
    contentResolver.query(uri, arrayOf(MediaColumns.IS_PENDING), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val isPending = cursor.getInt(cursor.getColumnIndexOrThrow(MediaColumns.IS_PENDING))
            return isPending == 0 // If IS_PENDING is 0, the file is likely owned by your app
        }
    }
    return false
}

private fun Context.renameFileAndUpdateMediaStore(uri: Uri, oldPath: String, newPath: String, callback: (() -> Unit)? = null) {
    val oldFile = File(oldPath)
    val newFile = File(newPath)
    if (oldFile.renameTo(newFile)) {

//        val newTimestampMillis = System.currentTimeMillis()
//        if (!newFile.setLastModified(newTimestampMillis)) {
//            println("Warning: Failed to set filesystem last modified time")
//        }

        if(!isOnSdCard(newPath)){
            val newTimestamp = newFile.lastModified() / 1000

            val values = ContentValues().apply {
                put(MediaColumns.DATA, newPath)
                put(MediaColumns.DISPLAY_NAME, newPath.getFilenameFromPath())
                put(MediaColumns.TITLE, newPath.getFilenameFromPath())
                put(MediaColumns.DATE_MODIFIED, newTimestamp)
            }
            val rowsUpdated = contentResolver.update(uri, values, null, null)
            if (rowsUpdated > 0) {
                Log.d("renameFileAndUpdateMediaStore : ", "MediaStore updated successfully for $newPath")

//                val updatedTimestamp = getDateModified(uri)
//                if (updatedTimestamp != null && updatedTimestamp == newTimestamp) {
//                    println("DATE_MODIFIED successfully updated to $updatedTimestamp")
//                } else if (updatedTimestamp != null && abs(updatedTimestamp - newTimestamp) <= 2) {
//                    println("DATE_MODIFIED is close enough: Expected $newTimestamp, Found $updatedTimestamp")
//                } else {
//                    println("DATE_MODIFIED not updated. Expected: $newTimestamp, Found: $updatedTimestamp")
//                }
                callback?.invoke()
            }
        }else{
            callback?.invoke()
        }
    } else {
        Log.d("renameFileAndUpdateMediaStore : ", "Failed to rename file from $oldPath to $newPath")
    }
}

private fun Context.getDateModified(uri: Uri): Long? {
    contentResolver.query(uri, arrayOf(MediaColumns.DATE_MODIFIED), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val dateModified = cursor.getLong(cursor.getColumnIndexOrThrow(MediaColumns.DATE_MODIFIED))
            return dateModified
        }
    }
    return null
}
private fun areSameVolume(oldPath: String, newPath: String): Boolean {
    return try {
        val oldRoot = File(oldPath).canonicalPath.split("/")[2]
        val newRoot = File(newPath).canonicalPath.split("/")[2]
        oldRoot == newRoot
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
fun isOnSdCard(filePath: String): Boolean {
    return filePath.startsWith("/storage/") && !filePath.startsWith("/storage/emulated/0")
}
fun Context.deleteFromMediaStorePath(filePath: String) {
    try {
        val uri = getFileUriNew(filePath)
        if (uri != null) {
            val rowsDeleted = contentResolver.delete(uri, null, null)
            if (rowsDeleted > 0) {
                Log.d("deleteFromMediaStorePath : ", "Successfully deleted MediaStore entry for $filePath")
            } else {
                Log.d("deleteFromMediaStorePath : ", "No MediaStore entry found to delete for $filePath")
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}