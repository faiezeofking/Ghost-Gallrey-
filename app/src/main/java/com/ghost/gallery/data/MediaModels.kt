package com.ghost.gallery.data

import android.net.Uri
import java.io.File

data class MediaItemModel(
    val uri: Uri,
    val isVideo: Boolean,
    val bucket: String,
    val name: String,
    val dateAddedSec: Long,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val file: File? = null
)

data class AlbumGroup(
    val name: String,
    val items: List<MediaItemModel>
) {
    val coverUri: Uri? get() = items.firstOrNull()?.uri
    val photoCount: Int get() = items.count { !it.isVideo }
    val videoCount: Int get() = items.count { it.isVideo }
}

enum class GalleryTab(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    ALBUMS("Albums")
}

enum class GalleryScreen {
    MAIN,
    HIDDEN_GATE,
    HIDDEN,
    RECENT,
    SETTINGS
}
