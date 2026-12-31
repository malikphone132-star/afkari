package com.afkari.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

data class StoredMedia(
    val absolutePath: String,
    val relativePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long = 0L
)

class MediaStorageManager(private val context: Context) {
    private val appContext = context.applicationContext

    private val mediaRootDir: File by lazy {
        File(appContext.filesDir, "afkari_media").apply { mkdirs() }
    }
    private val imagesDir: File by lazy { File(mediaRootDir, "images").apply { mkdirs() } }
    private val audioDir: File by lazy { File(mediaRootDir, "audio").apply { mkdirs() } }
    private val filesDir: File by lazy { File(mediaRootDir, "files").apply { mkdirs() } }
    private val cameraCacheDir: File by lazy {
        File(appContext.cacheDir, "camera_cache").apply { mkdirs() }
    }
    private val exportCacheDir: File by lazy {
        File(appContext.cacheDir, "export_cache").apply { mkdirs() }
    }

    // Memory-bounded bitmap cache (1/8 of max heap, capped at 24 MB)
    private val maxCacheBytes = ((Runtime.getRuntime().maxMemory() / 8L).coerceAtMost(24L * 1024L * 1024L)).toInt()
    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheBytes.coerceAtLeast(4 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun getMediaRoot(): File = mediaRootDir

    fun resolveFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val candidate = File(path)
        if (candidate.isAbsolute) return candidate
        return File(mediaRootDir, path)
    }

    fun getFileProviderUri(file: File): Uri {
        val authority = "${appContext.packageName}.fileprovider"
        return FileProvider.getUriForFile(appContext, authority, file)
    }

    /**
     * Copies an internal media file to export_cache with a readable filename and real
     * extension so receiving apps (WhatsApp, Files, Telegram, etc.) see the right name & type.
     */
    suspend fun prepareShareableFile(
        filePath: String?,
        desiredName: String?,
        mimeType: String?,
        fallbackExt: String
    ): Pair<Uri, String>? = withContext(Dispatchers.IO) {
        val source = resolveFile(filePath) ?: return@withContext null
        if (!source.exists() || !source.isFile || source.length() == 0L) return@withContext null
        cleanOldExportCache()

        val realExt = source.extension.lowercase().ifBlank {
            resolveExtension(desiredName.orEmpty(), mimeType.orEmpty(), fallbackExt)
        }
        val baseRaw = desiredName?.trim().orEmpty()
            .let { if (it.lowercase().endsWith(".$realExt")) it.dropLast(realExt.length + 1) else it }
            .ifBlank { source.nameWithoutExtension }
        val safeBase = sanitizeFileName(baseRaw, fallback = "afkari_item")
        val targetFile = uniqueFileInDir(exportCacheDir, safeBase, realExt)

        runCatching {
            source.inputStream().buffered().use { input ->
                FileOutputStream(targetFile).buffered().use { output ->
                    input.copyTo(output)
                }
            }
            val resolvedMime = mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(realExt)
                ?: "*/*"
            getFileProviderUri(targetFile) to resolvedMime
        }.getOrNull()
    }

    suspend fun writeTempTextFile(desiredBaseName: String, content: String): Uri =
        withContext(Dispatchers.IO) {
            cleanOldExportCache()
            val safeBase = sanitizeFileName(desiredBaseName, fallback = "afkari_note")
            val targetFile = uniqueFileInDir(exportCacheDir, safeBase, "txt")
            targetFile.writeText(content, Charsets.UTF_8)
            getFileProviderUri(targetFile)
        }

    private fun cleanOldExportCache() {
        runCatching {
            val cutoff = System.currentTimeMillis() - 6L * 60L * 60L * 1000L
            exportCacheDir.listFiles()?.forEach {
                if (it.lastModified() < cutoff) it.delete()
            }
        }
    }

    private fun uniqueFileInDir(dir: File, baseName: String, ext: String): File {
        var candidate = File(dir, "$baseName.$ext")
        var idx = 2
        while (candidate.exists()) {
            candidate = File(dir, "${baseName}_$idx.$ext")
            idx++
        }
        return candidate
    }

    fun createCameraTempFile(): Pair<File, Uri> {
        // Clean stale temp camera files older than 2 hours
        runCatching {
            val cutoff = System.currentTimeMillis() - 2L * 60L * 60L * 1000L
            cameraCacheDir.listFiles()?.forEach {
                if (it.lastModified() < cutoff) it.delete()
            }
        }
        val file = File(cameraCacheDir, "cam_${UUID.randomUUID()}.jpg")
        return file to getFileProviderUri(file)
    }

    fun createAudioOutputFile(): File {
        return File(audioDir, "rec_${UUID.randomUUID()}.m4a")
    }

    fun toRelativePath(file: File): String {
        val rootPath = mediaRootDir.absolutePath.trimEnd(File.separatorChar) + File.separator
        return if (file.absolutePath.startsWith(rootPath)) {
            file.absolutePath.removePrefix(rootPath)
        } else {
            file.absolutePath
        }
    }

    suspend fun importImageFromUri(uri: Uri, fallbackName: String = "صورة مرفقة"): StoredMedia =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(uri) ?: fallbackName
            val mimeType = appContext.contentResolver.getType(uri) ?: "image/jpeg"
            val ext = resolveExtension(displayName, mimeType, "jpg")
            val dest = File(imagesDir, "img_${UUID.randomUUID()}.$ext")
            copyUriToFile(uri, dest, MAX_IMAGE_BYTES)
            StoredMedia(
                absolutePath = dest.absolutePath,
                relativePath = toRelativePath(dest),
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = dest.length()
            )
        }

    suspend fun importCameraFile(tempFile: File): StoredMedia =
        withContext(Dispatchers.IO) {
            if (!tempFile.exists() || tempFile.length() == 0L) {
                throw IllegalStateException("لم يتم التقاط الصورة")
            }
            val dest = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
            tempFile.inputStream().use { input ->
                FileOutputStream(dest).use { output ->
                    copyStream(input, output, MAX_IMAGE_BYTES)
                }
            }
            runCatching { tempFile.delete() }
            StoredMedia(
                absolutePath = dest.absolutePath,
                relativePath = toRelativePath(dest),
                displayName = "صورة مرفقة - كاميرا الهاتف",
                mimeType = "image/jpeg",
                sizeBytes = dest.length()
            )
        }

    suspend fun importAttachmentFromUri(uri: Uri): StoredMedia =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(uri) ?: "ملف مرفق"
            val mimeType = appContext.contentResolver.getType(uri) ?: "application/octet-stream"
            val ext = resolveExtension(displayName, mimeType, "bin")
            val dest = File(filesDir, "file_${UUID.randomUUID()}.$ext")
            copyUriToFile(uri, dest, MAX_FILE_BYTES)
            StoredMedia(
                absolutePath = dest.absolutePath,
                relativePath = toRelativePath(dest),
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = dest.length()
            )
        }

    suspend fun finalizeAudioFile(file: File, fallbackDurationMs: Long): StoredMedia =
        withContext(Dispatchers.IO) {
            val measuredDuration = readAudioDurationMs(file).takeIf { it > 0L } ?: fallbackDurationMs
            StoredMedia(
                absolutePath = file.absolutePath,
                relativePath = toRelativePath(file),
                displayName = "تسجيل صوتي - ملاحظة صوتية",
                mimeType = "audio/mp4",
                sizeBytes = file.length(),
                durationMs = measuredDuration
            )
        }

    fun deleteFileSafely(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = resolveFile(path) ?: return
            if (file.exists()) {
                file.delete()
            }
            evictBitmapCache(path)
        }
    }

    fun clearBitmapCache() {
        bitmapCache.evictAll()
    }

    private fun evictBitmapCache(path: String) {
        val snapshot = bitmapCache.snapshot().keys.toList()
        snapshot.filter { it.startsWith(path) }.forEach { bitmapCache.remove(it) }
    }

    suspend fun loadScaledBitmap(path: String?, reqWidth: Int, reqHeight: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = resolveFile(path) ?: return@withContext null
            if (!file.exists() || file.length() == 0L) return@withContext null
            val key = "${file.absolutePath}@${reqWidth}x$reqHeight"
            bitmapCache.get(key)?.let { cached ->
                if (!cached.isRecycled) return@withContext cached
            }
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                val options = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return@runCatching null
                val rotated = applyExifOrientation(file, decoded)
                bitmapCache.put(key, rotated)
                rotated
            }.getOrNull()
        }

    private fun readAudioDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (rawH > reqH || rawW > reqW) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun applyExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        val degrees = runCatching {
            val exif = ExifInterface(file.absolutePath)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun copyUriToFile(uri: Uri, dest: File, maxBytes: Long) {
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("تعذّر قراءة الملف المحدد")
            input.use { ins ->
                FileOutputStream(dest).use { outs ->
                    copyStream(ins, outs, maxBytes)
                }
            }
        } catch (t: Throwable) {
            runCatching { if (dest.exists()) dest.delete() }
            throw t
        }
    }

    private fun copyStream(input: InputStream, output: FileOutputStream, maxBytes: Long) {
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("حجم الملف كبير جداً (الحد الأقصى ${maxBytes / (1024 * 1024)} م.ب)")
            }
            output.write(buffer, 0, read)
        }
        output.flush()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    internal fun resolveExtension(displayName: String, mimeType: String, fallback: String): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
        if (fromName.isNotEmpty() && fromName.length <= 8 && fromName.all { it.isLetterOrDigit() }) {
            return fromName
        }
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        return if (!fromMime.isNullOrBlank()) fromMime else fallback
    }

    companion object {
        const val MAX_IMAGE_BYTES = 25L * 1024L * 1024L
        const val MAX_FILE_BYTES = 100L * 1024L * 1024L

        fun sanitizeFileName(raw: String, maxLen: Int = 48, fallback: String = "afkari"): String {
            val cleaned = raw
                .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .trim('.')
                .take(maxLen)
                .trim()
            return cleaned.ifBlank { fallback }
        }
    }
}
