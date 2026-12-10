package com.ghost.gallery.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaRepository {

    private val videoExtensions = setOf("mp4", "mkv", "3gp", "webm", "mov", "m4v")

    fun hiddenDir(context: Context): File =
        File(context.filesDir, "hidden").apply { mkdirs() }

    fun wallpaperFile(context: Context): File =
        File(context.filesDir, "wallpaper.jpg")

    fun saveWallpaperFromUri(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                wallpaperFile(context).outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadMedia(context: Context, trashed: Boolean): List<MediaItemModel> {
        val out = ArrayList<MediaItemModel>()
        val projection = arrayOf(
            FileColumns._ID,
            FileColumns.MEDIA_TYPE,
            FileColumns.BUCKET_DISPLAY_NAME,
            FileColumns.DISPLAY_NAME,
            FileColumns.DATE_ADDED,
            FileColumns.SIZE,
            MediaStore.MediaColumns.DURATION
        )
        val args = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${FileColumns.MEDIA_TYPE} IN (${FileColumns.MEDIA_TYPE_IMAGE}, ${FileColumns.MEDIA_TYPE_VIDEO})"
            )
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${FileColumns.DATE_ADDED} DESC")
            putInt(
                MediaStore.QUERY_ARG_MATCH_TRASHED,
                if (trashed) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE
            )
        }
        try {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                args,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(FileColumns._ID)
                val typeIdx = cursor.getColumnIndexOrThrow(FileColumns.MEDIA_TYPE)
                val bucketIdx = cursor.getColumnIndexOrThrow(FileColumns.BUCKET_DISPLAY_NAME)
                val nameIdx = cursor.getColumnIndexOrThrow(FileColumns.DISPLAY_NAME)
                val dateIdx = cursor.getColumnIndexOrThrow(FileColumns.DATE_ADDED)
                val sizeIdx = cursor.getColumnIndexOrThrow(FileColumns.SIZE)
                val durIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)

                while (cursor.moveToNext()) {
                    val isVideo = cursor.getInt(typeIdx) == FileColumns.MEDIA_TYPE_VIDEO
                    val baseUri = if (isVideo) {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    }
                    val uri = ContentUris.withAppendedId(baseUri, cursor.getLong(idIdx))
                    out.add(
                        MediaItemModel(
                            uri = uri,
                            isVideo = isVideo,
                            bucket = cursor.getString(bucketIdx) ?: "Other",
                            name = cursor.getString(nameIdx) ?: "media",
                            dateAddedSec = cursor.getLong(dateIdx),
                            sizeBytes = cursor.getLong(sizeIdx),
                            durationMs = if (durIdx >= 0) cursor.getLong(durIdx) else 0L
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission revoked mid-query
        }
        return out
    }

    fun loadHidden(context: Context): List<MediaItemModel> {
        val files = hiddenDir(context).listFiles() ?: emptyArray()
        return files.sortedByDescending { it.lastModified() }.map { file ->
            val ext = file.extension.lowercase(Locale.ROOT)
            val displayName = file.name.substringAfter('_', file.name)
            MediaItemModel(
                uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file),
                isVideo = ext in videoExtensions,
                bucket = "Hidden",
                name = displayName,
                dateAddedSec = file.lastModified() / 1000L,
                sizeBytes = file.length(),
                file = file
            )
        }
    }

    fun hide(context: Context, list: List<MediaItemModel>): List<File> {
        val copied = mutableListOf<File>()
        for (item in list) {
            val safeName = item.name.replace("/", "_")
            val dest = File(hiddenDir(context), "${System.nanoTime()}_$safeName")
            try {
                context.contentResolver.openInputStream(item.uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                if (dest.exists() && dest.length() > 0L) {
                    copied.add(dest)
                } else {
                    dest.delete()
                }
            } catch (_: Exception) {
                dest.delete()
            }
        }
        return copied
    }

    fun unhide(context: Context, item: MediaItemModel): Boolean {
        val file = item.file ?: return false
        val name = file.name.substringAfter('_', file.name)
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: if (item.isVideo) "video/mp4" else "image/jpeg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                (if (item.isVideo) "Movies" else "Pictures") + "/Ghost Gallery"
            )
        }
        val collection = if (item.isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val targetUri = context.contentResolver.insert(collection, values) ?: return false
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            }
            file.delete()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyToAlbum(context: Context, item: MediaItemModel, album: String): Uri? {
        val cleanAlbum = album.trim().replace("/", "")
        if (cleanAlbum.isEmpty()) return null
        val ext = item.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: if (item.isVideo) "video/mp4" else "image/jpeg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, item.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                (if (item.isVideo) "Movies" else "Pictures") + "/$cleanAlbum"
            )
        }
        val collection = if (item.isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val targetUri = context.contentResolver.insert(collection, values) ?: return null
        return try {
            context.contentResolver.openInputStream(item.uri)?.use { input ->
                context.contentResolver.openOutputStream(targetUri)?.use { output ->
                    input.copyTo(output)
                }
            }
            targetUri
        } catch (_: Exception) {
            try {
                context.contentResolver.delete(targetUri, null, null)
            } catch (_: Exception) {
            }
            null
        }
    }

    fun saveEditedBitmap(context: Context, bitmap: Bitmap): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "GG_${System.currentTimeMillis()}.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Ghost Gallery")
        }
        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null
        return try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
            }
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun saveEditedVideo(context: Context, file: File): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "GG_${System.currentTimeMillis()}.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/Ghost Gallery")
        }
        val uri = context.contentResolver.insert(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null
        return try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            }
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSec = ms / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun formatDate(epochSec: Long): String {
        if (epochSec <= 0L) return ""
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochSec * 1000L))
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
        }
    }
}
