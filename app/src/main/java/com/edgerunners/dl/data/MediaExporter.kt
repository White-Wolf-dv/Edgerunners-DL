package com.edgerunners.dl.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.edgerunners.dl.domain.DownloadKind
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

data class ExportedMedia(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
)

/**
 * Exports staged media files into public `Downloads/EdgerunnersDL/{Video|Audio}`
 * using Scoped Storage (`MediaStore.Downloads`) on Android 10+ so no broad storage
 * permission is needed, and triggers MediaScanner on older versions.
 */
class MediaExporter(private val context: Context) {

    fun export(sourceFile: File, kind: DownloadKind, fallbackTitle: String): ExportedMedia {
        val ext = sourceFile.extension.lowercase(Locale.US).ifBlank {
            if (kind == DownloadKind.AUDIO) "m4a" else "mp4"
        }
        val safeBase = UrlValidator.sanitizeFilename(sourceFile.nameWithoutExtension.ifBlank { fallbackTitle })
        val displayName = "$safeBase.$ext"
        val mimeType = resolveMimeType(ext, kind)
        val subFolder = if (kind == DownloadKind.AUDIO) "Audio" else "Video"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportWithMediaStore(sourceFile, displayName, mimeType, subFolder)
        } else {
            exportLegacy(sourceFile, displayName, mimeType, subFolder)
        }
    }

    private fun exportWithMediaStore(
        sourceFile: File,
        displayName: String,
        mimeType: String,
        subFolder: String,
    ): ExportedMedia {
        val resolver = context.contentResolver
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/EdgerunnersDL/$subFolder/"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, displayName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("خطا در ثبت فایل در پوشه Downloads.")

        try {
            resolver.openOutputStream(itemUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("دسترسی به جریان نوشتن فایل ممکن نشد.")

            val done = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(itemUri, done, null, null)
            return ExportedMedia(
                uriString = itemUri.toString(),
                displayName = displayName,
                mimeType = mimeType,
            )
        } catch (e: Exception) {
            runCatching { resolver.delete(itemUri, null, null) }
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun exportLegacy(
        sourceFile: File,
        displayName: String,
        mimeType: String,
        subFolder: String,
    ): ExportedMedia {
        val baseDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val targetDir = File(baseDir, "EdgerunnersDL/$subFolder")
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw IOException("دسترسی نوشتن در پوشه Downloads مجاز نیست. مجوز حافظه (Storage) را در تنظیمات برنامه فعال کنید.")
        }

        var dest = File(targetDir, displayName)
        var counter = 1
        while (dest.exists()) {
            val base = displayName.substringBeforeLast('.')
            val ext = displayName.substringAfterLast('.', "")
            dest = File(targetDir, if (ext.isNotEmpty()) "$base ($counter).$ext" else "$base ($counter)")
            counter++
        }

        try {
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(dest).use { out ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            }
        } catch (e: SecurityException) {
            throw IOException("مجوز ذخیره فایل داده نشده است. از تنظیمات برنامه مجوز حافظه را فعال کنید.", e)
        } catch (e: FileNotFoundException) {
            throw IOException("خطا در نوشتن فایل در Downloads. مجوز حافظه و فضای خالی گوشی را بررسی کنید.", e)
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(dest.absolutePath),
            arrayOf(mimeType),
            null,
        )

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
        return ExportedMedia(
            uriString = uri.toString(),
            displayName = dest.name,
            mimeType = mimeType,
        )
    }

    fun buildOpenIntent(uriString: String, mimeType: String?): Intent {
        val uri = Uri.parse(uriString)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareIntent(uriString: String, mimeType: String?, title: String): Intent {
        val uri = Uri.parse(uriString)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "اشتراک‌گذاری فایل").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun resolveMimeType(ext: String, kind: DownloadKind): String {
        val mapped = when (ext) {
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> if (kind == DownloadKind.AUDIO) "audio/webm" else "video/webm"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "opus" -> "audio/opus"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        }
        return mapped ?: if (kind == DownloadKind.AUDIO) "audio/*" else "video/*"
    }
}
