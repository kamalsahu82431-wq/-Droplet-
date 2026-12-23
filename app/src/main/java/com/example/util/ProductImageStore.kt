package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Persists compressed product thumbnails in app-internal storage keyed by Firestore product ID.
 * Uses Android Photo Picker (zero storage permissions required).
 * Cloud multi-device photo sync requires enabling Firebase Storage in the Firebase Console.
 */
object ProductImageStore {
    private const val DIR_NAME = "product_images"
    private const val MAX_DIM_PX = 512

    private fun imageFile(context: Context, productId: String): File {
        val safeId = productId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifBlank { "default" }
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        return File(dir, "$safeId.jpg")
    }

    suspend fun saveFromUri(context: Context, productId: String, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: return@withContext Result.failure(IllegalStateException("फोटो लोड नहीं हो सकी।"))

                val scaled = scaleDown(decoded, MAX_DIM_PX)
                val target = imageFile(appContext, productId)
                FileOutputStream(target).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                if (scaled !== decoded) decoded.recycle()
                scaled.recycle()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun loadImageBitmap(context: Context, productId: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (productId.isBlank()) return@withContext null
            val file = imageFile(context.applicationContext, productId)
            if (!file.exists()) return@withContext null
            runCatching {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            }.getOrNull()
        }

    suspend fun deleteImage(context: Context, productId: String) =
        withContext(Dispatchers.IO) {
            val file = imageFile(context.applicationContext, productId)
            if (file.exists()) file.delete()
        }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }
}
