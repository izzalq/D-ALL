package com.example.dl_all.data.storage

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.net.toUri
import com.example.dl_all.R
import com.example.dl_all.domain.model.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Scoped Storage compliant writer saving ALL media (MP4, MP3, and Images) into a dedicated
 * folder inside the public Download directory: `Download/<AppName>/`.
 */
class MediaStoreWriter(private val context: Context) {

    val projectFolderName: String = context.getString(R.string.app_name)
        .replace(Regex("""[\\/:*?"<>|]"""), "_")
        .trim()
        .ifBlank { "DL-ALL" }

    val displayPath: String = "Download/$projectFolderName/"

    suspend fun saveMedia(
        title: String,
        format: MediaFormat,
        bytes: ByteArray
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = title
                .replace(Regex("""[^a-zA-Z0-9._ -]"""), "_")
                .trim()
                .take(48)
                .ifBlank { "media_download" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.${format.extension}"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$projectFolderName/"
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val itemUri = resolver.insert(collection, values)
                    ?: error("MediaStore.Downloads could not allocate URI for $fileName")

                resolver.openOutputStream(itemUri)?.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                } ?: error("Failed to open output stream for $fileName")

                val finalizeValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(itemUri, finalizeValues, null, null)
                itemUri
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val projectDir = File(downloadsDir, projectFolderName).apply {
                    if (!exists()) mkdirs()
                }
                val outputFile = File(projectDir, fileName)
                outputFile.writeBytes(bytes)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outputFile.absolutePath),
                    arrayOf(format.mimeType),
                    null
                )
                outputFile.toUri()
            }
        }
    }
}
