package com.tourisain.shouj.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Covers are normalised, rotated, bounded and re-encoded once on import. The grid
 * then reads small, stable JPEGs instead of decoding camera-sized originals.
 */
object ImageStore {

    private val cache = object : LruCache<String, ImageBitmap>(48 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4) / 1024
    }

    suspend fun import(context: Context, uri: Uri, destinationDir: File): String? =
        withContext(Dispatchers.IO) {
            var temp: File? = null
            var decoded: Bitmap? = null
            var rotated: Bitmap? = null
            var scaled: Bitmap? = null
            var opaque: Bitmap? = null
            try {
                destinationDir.mkdirs()
                val tempFile = File.createTempFile("shouj-import-", ".img", context.cacheDir)
                temp = tempFile
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext null
                if (tempFile.length() == 0L) return@withContext null

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sample = 1
                while (max(bounds.outWidth / sample, bounds.outHeight / sample) > 2400) {
                    sample *= 2
                }
                decoded = BitmapFactory.decodeFile(
                    tempFile.absolutePath,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                ) ?: return@withContext null

                val matrix = Matrix()
                when (ExifInterface(tempFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> {
                        matrix.postRotate(90f)
                        matrix.postScale(-1f, 1f)
                    }
                    ExifInterface.ORIENTATION_TRANSVERSE -> {
                        matrix.postRotate(270f)
                        matrix.postScale(-1f, 1f)
                    }
                }
                rotated = if (matrix.isIdentity) {
                    decoded
                } else {
                    Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                }

                val limit = 1600f
                val ratio = min(1f, limit / max(rotated.width, rotated.height))
                scaled = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(
                        rotated,
                        (rotated.width * ratio).toInt().coerceAtLeast(1),
                        (rotated.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    rotated
                }

                val toEncode = if (scaled.hasAlpha()) {
                    opaque = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
                    Canvas(opaque).apply {
                        drawColor(Color.rgb(241, 239, 231))
                        drawBitmap(scaled, 0f, 0f, null)
                    }
                    opaque
                } else {
                    scaled
                }

                val target = File(destinationDir, "cover-${System.currentTimeMillis()}-${System.nanoTime() % 10000}.jpg")
                FileOutputStream(target).use { output ->
                    toEncode.compress(Bitmap.CompressFormat.JPEG, 92, output)
                }
                val path = target.absolutePath
                cache.remove(path)
                path
            } catch (_: Exception) {
                null
            } finally {
                if (opaque != null && opaque !== scaled) opaque.recycle()
                if (scaled != null && scaled !== rotated) scaled.recycle()
                if (rotated != null && rotated !== decoded) rotated.recycle()
                decoded?.recycle()
                temp?.delete()
            }
        }

    suspend fun load(path: String, maxDimension: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "$path@$maxDimension"
        synchronized(cache) { cache.get(key) }?.let { return@withContext it }

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDimension) {
                sample *= 2
            }
            val bitmap = BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            ) ?: return@runCatching null

            val image = bitmap.asImageBitmap()
            synchronized(cache) { cache.put(key, image) }
            image
        }.getOrNull()
    }

    fun evict(path: String) {
        synchronized(cache) {
            val keys = cache.snapshot().keys.filter { it.startsWith("$path@") }
            keys.forEach { cache.remove(it) }
        }
    }
}
