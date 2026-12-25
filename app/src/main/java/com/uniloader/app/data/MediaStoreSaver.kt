package com.uniloader.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.uniloader.app.model.MediaKind
import com.uniloader.app.model.SaveLocation
import java.io.File

data class SavedMediaResult(
    val uri: Uri,
    val displayPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: MediaKind
)

object MediaStoreSaver {

    private const val SUBFOLDER = "UniLoader"

    fun detectKind(file: File, fallbackKind: MediaKind = MediaKind.VIDEO): MediaKind {
        return when (file.extension.lowercase()) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif" -> MediaKind.IMAGE
            "mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v" -> MediaKind.VIDEO
            "mp3", "m4a", "opus", "ogg", "wav", "flac", "aac" -> MediaKind.AUDIO
            "pdf", "zip", "rar", "7z", "apk", "txt", "doc", "docx" -> MediaKind.FILE
            else -> fallbackKind
        }
    }

    fun guessMimeType(file: File, kind: MediaKind): String {
        val ext = file.extension.lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic" -> "image/heic"
            "heif" -> "image/heif"
            "bmp" -> "image/bmp"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "avi" -> "video/x-msvideo"
            "3gp" -> "video/3gpp"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "opus" -> "audio/opus"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: when (kind) {
                    MediaKind.IMAGE -> "image/*"
                    MediaKind.AUDIO -> "audio/*"
                    MediaKind.VIDEO -> "video/*"
                    MediaKind.FILE -> "application/octet-stream"
                }
        }
    }

    /**
     * Saves photos, videos, audio, or generic files into Android MediaStore
     * so Gallery / Photos / Music update immediately without Termux:API.
     */
    fun saveToPublicMedia(
        context: Context,
        sourceFile: File,
        isAudioFallback: Boolean,
        location: SaveLocation,
        explicitKind: MediaKind? = null
    ): SavedMediaResult {
        val kind = explicitKind ?: detectKind(
            sourceFile,
            if (isAudioFallback) MediaKind.AUDIO else MediaKind.VIDEO
        )
        val mimeType = guessMimeType(sourceFile, kind)
        val fileName = sanitizeFileName(sourceFile.name)
        val sizeBytes = sourceFile.length()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStoreQ(context, sourceFile, fileName, mimeType, kind, location, sizeBytes)
        } else {
            saveLegacyPublic(context, sourceFile, fileName, mimeType, kind, location, sizeBytes)
        }
    }

    private fun saveViaMediaStoreQ(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        kind: MediaKind,
        location: SaveLocation,
        sizeBytes: Long
    ): SavedMediaResult {
        val resolver = context.contentResolver
        val (collection, relativeDir, prettyDir) = when {
            location == SaveLocation.DOWNLOADS || kind == MediaKind.FILE -> Triple(
                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER",
                "Download/$SUBFOLDER"
            )
            kind == MediaKind.IMAGE -> Triple(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                "${Environment.DIRECTORY_PICTURES}/$SUBFOLDER",
                "Pictures/$SUBFOLDER"
            )
            kind == MediaKind.AUDIO -> Triple(
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                "${Environment.DIRECTORY_MUSIC}/$SUBFOLDER",
                "Music/$SUBFOLDER"
            )
            else -> Triple(
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                "${Environment.DIRECTORY_MOVIES}/$SUBFOLDER",
                "Movies/$SUBFOLDER"
            )
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Failed to create MediaStore entry")

        try {
            resolver.openOutputStream(itemUri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Failed to open output stream")

            val publish = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, publish, null, null)
            return SavedMediaResult(
                uri = itemUri,
                displayPath = "$prettyDir/$fileName",
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                kind = kind
            )
        } catch (e: Exception) {
            resolver.delete(itemUri, null, null)
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyPublic(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        kind: MediaKind,
        location: SaveLocation,
        sizeBytes: Long
    ): SavedMediaResult {
        val baseDirType = when {
            location == SaveLocation.DOWNLOADS || kind == MediaKind.FILE -> Environment.DIRECTORY_DOWNLOADS
            kind == MediaKind.IMAGE -> Environment.DIRECTORY_PICTURES
            kind == MediaKind.AUDIO -> Environment.DIRECTORY_MUSIC
            else -> Environment.DIRECTORY_MOVIES
        }
        val targetDir = File(Environment.getExternalStoragePublicDirectory(baseDirType), SUBFOLDER)
        if (!targetDir.exists()) targetDir.mkdirs()

        var target = File(targetDir, fileName)
        var counter = 1
        val nameNoExt = target.nameWithoutExtension
        val ext = target.extension
        while (target.exists()) {
            target = File(
                targetDir,
                if (ext.isNotEmpty()) "${nameNoExt}_$counter.$ext" else "${nameNoExt}_$counter"
            )
            counter++
        }

        sourceFile.inputStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(target.absolutePath),
            arrayOf(mimeType),
            null
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            target
        )
        return SavedMediaResult(
            uri = uri,
            displayPath = "$baseDirType/$SUBFOLDER/${target.name}",
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            kind = kind
        )
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]+"), "_").trim(' ', '.')
        return cleaned.ifEmpty { "media_${System.currentTimeMillis()}" }.take(120)
    }
}
