package app.beansontoast.pastille.images

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.UUID

class ImageImportException(val reason: String) : IOException(reason)

data class StoredImage(
    val fileName: String,
    val width: Int,
    val height: Int,
    val alreadyExisted: Boolean,
)

// Stores one shared image and says where it went; the repository's import goes through this.
fun interface ImageImporter {
    suspend fun import(uri: Uri): StoredImage
}

class ImageStore(private val appContext: Context) : ImageImporter {

    fun imagesDir(): File = File(appContext.filesDir, "images")

    fun fileFor(name: String): File = File(imagesDir(), name)

    fun delete(name: String) {
        runCatching { fileFor(name).delete() }
    }

    override suspend fun import(uri: Uri): StoredImage = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val dir = imagesDir().apply { mkdirs() }
        querySize(resolver, uri)?.let { size ->
            if (size > MAX_SOURCE_BYTES) throw ImageImportException("Image too large")
        }
        val declaredMime = try {
            resolver.getType(uri)?.substringBefore(';')?.trim()?.lowercase()
        } catch (_: Exception) {
            null
        }
        val sourceTmp = File(dir, ".tmp-${UUID.randomUUID()}")
        val outTmp = File(dir, ".tmp-${UUID.randomUUID()}")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            resolver.openInputStream(uri)?.use { raw ->
                DigestInputStream(raw, digest).use { stream ->
                    sourceTmp.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_SOURCE_BYTES) throw ImageImportException("Image too large")
                            output.write(buffer, 0, read)
                        }
                    }
                }
            } ?: throw ImageImportException("Unreadable image")
            val bounds = boundsOf(sourceTmp) ?: throw ImageImportException("Unreadable image")
            // A copy keeps the bytes, so trust what the decoder found over what the sender declared.
            val mime = bounds.outMimeType?.lowercase()?.takeIf { it.isNotBlank() }
                ?: declaredMime?.takeIf { it.isNotBlank() }
            val stem = hashStem(digest.digest())
            val present = dir.listFiles()?.filter { it.isFile }?.map { it.name } ?: emptyList()
            storedNameForStem(stem, present)?.let { existingName ->
                val existing = boundsOf(File(dir, existingName))
                    ?: throw ImageImportException("Unreadable image")
                return@withContext StoredImage(existingName, existing.outWidth, existing.outHeight, true)
            }
            val plan = storagePlan(
                mime = mime,
                width = bounds.outWidth,
                height = bounds.outHeight,
                bytes = sourceTmp.length(),
                animated = mime == "image/webp" && isAnimatedWebp(headerOf(sourceTmp)),
            )
            val ext = when (plan) {
                is StoragePlan.Refuse -> throw ImageImportException(plan.reason)
                StoragePlan.Copy -> {
                    sourceTmp.copyTo(outTmp, overwrite = true)
                    extensionFor(mime ?: "image/jpeg")
                }
                is StoragePlan.Transcode -> transcode(sourceTmp, outTmp, plan.maxEdge)
            }
            val fileName = "$stem.$ext"
            val target = File(dir, fileName)
            if (!outTmp.renameTo(target) && !target.exists()) {
                outTmp.copyTo(target)
            }
            val stored = boundsOf(target) ?: throw ImageImportException("Unreadable image")
            StoredImage(fileName, stored.outWidth, stored.outHeight, false)
        } finally {
            sourceTmp.delete()
            outTmp.delete()
        }
    }

    suspend fun sweepOrphans(referenced: Set<String>, now: Long) = withContext(Dispatchers.IO) {
        runCatching {
            val dir = imagesDir()
            val present = dir.listFiles()?.filter { it.isFile }?.map { it.name to it.lastModified() }
                ?: emptyList()
            orphans(present, referenced, now).forEach { File(dir, it).delete() }
        }
        runCatching {
            val shared = File(appContext.cacheDir, "shared")
            // Files, and the send-<uuid>/ folders "Send to another phone" builds its archive in.
            val files = shared.listFiles()?.map { it.name to it.lastModified() } ?: emptyList()
            staleShared(files, now).forEach { File(shared, it).deleteRecursively() }
        }
    }

    fun loadThumbnail(name: String, targetPx: Int): Bitmap? {
        val key = "$name@$targetPx"
        thumbnails(appContext).get(key)?.let { return it }
        val file = fileFor(name)
        if (!file.exists()) return null
        val bounds = boundsOf(file) ?: return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetPx &&
            bounds.outHeight / (sample * 2) >= targetPx
        ) {
            sample *= 2
        }
        val bitmap = try {
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        } catch (_: Exception) {
            null
        } ?: return null
        thumbnails(appContext).put(key, bitmap)
        return bitmap
    }

    // Returns the extension actually written: PNG when the decoded bitmap has alpha, else JPEG.
    private fun transcode(source: File, dest: File, maxEdge: Int): String {
        val bounds = boundsOf(source) ?: throw ImageImportException("Unreadable image")
        val (targetWidth, targetHeight) = targetSize(bounds.outWidth, bounds.outHeight, maxEdge)
        val decoded = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxEdge)
            },
        ) ?: throw ImageImportException("Unreadable image")
        var current = decoded
        try {
            if (current.width != targetWidth || current.height != targetHeight) {
                val scaled = Bitmap.createScaledBitmap(current, targetWidth, targetHeight, true)
                if (scaled !== current) {
                    current.recycle()
                    current = scaled
                }
            }
            val oriented = applyOrientation(current, source)
            if (oriented !== current) {
                current.recycle()
                current = oriented
            }
            val keepAlpha = current.hasAlpha()
            dest.outputStream().use { out ->
                if (keepAlpha) {
                    current.compress(Bitmap.CompressFormat.PNG, 100, out)
                } else {
                    current.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
            }
            return if (keepAlpha) "png" else "jpg"
        } finally {
            current.recycle()
        }
    }

    private fun headerOf(file: File): ByteArray = try {
        file.inputStream().use { stream ->
            val buffer = ByteArray(WEBP_HEADER_BYTES)
            var filled = 0
            while (filled < buffer.size) {
                val read = stream.read(buffer, filled, buffer.size - filled)
                if (read <= 0) break
                filled += read
            }
            buffer.copyOf(filled)
        }
    } catch (_: IOException) {
        ByteArray(0)
    }

    private fun applyOrientation(bitmap: Bitmap, source: File): Bitmap {
        val orientation = try {
            FileInputStream(source).use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        } catch (_: Exception) {
            return bitmap
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun boundsOf(file: File): BitmapFactory.Options? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            BitmapFactory.decodeFile(file.absolutePath, options)
        } catch (_: Exception) {
            return null
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        return options
    }

    private fun querySize(resolver: ContentResolver, uri: Uri): Long? {
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                cursor.getLong(0).takeIf { it >= 0 }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val MAX_EDGE = STORAGE_MAX_EDGE
        const val MAX_SOURCE_BYTES = 40L * 1024 * 1024

        @Volatile
        private var thumbnailCache: LruCache<String, Bitmap>? = null

        // One cache for every thumbnail, sized from the app's memory class.
        private fun thumbnails(context: Context): LruCache<String, Bitmap> =
            thumbnailCache ?: synchronized(this) {
                thumbnailCache ?: run {
                    val memoryClass = context.getSystemService(ActivityManager::class.java)?.memoryClass ?: 0
                    object : LruCache<String, Bitmap>(thumbnailCacheBytes(memoryClass)) {
                        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
                    }.also { thumbnailCache = it }
                }
            }

        fun forContext(context: Context): ImageStore =
            ImageStore(context.applicationContext)
    }
}
