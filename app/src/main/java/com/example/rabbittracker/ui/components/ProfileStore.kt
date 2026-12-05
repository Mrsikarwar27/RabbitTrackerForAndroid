package com.example.rabbittracker.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileOutputStream

object ProfileStore {
    private const val PREFS_NAME = "rabbit_prefs"
    private const val KEY_NAME = "profile_name"
    private const val KEY_PHOTO_PATH = "profile_photo_path"
    private const val PHOTO_FILE_NAME = "profile_photo.jpg"

    /**
     * Bumped whenever the profile photo file is rewritten at the same path.
     * Observers use it as a cache key so they re-decode the new contents.
     */
    var photoVersion by mutableIntStateOf(0)
        private set

    fun notifyPhotoChanged() {
        photoVersion++
    }

    fun saveProfile(context: Context, name: String, photoUri: Uri?) {
        val savedPath = photoUri?.let { savePhoto(context, it) }
        saveProfileWithPath(context, name, savedPath)
    }

    fun saveProfileWithPath(context: Context, name: String, photoPath: String?) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NAME, name.trim())

        if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
            editor.putString(KEY_PHOTO_PATH, photoPath)
        }

        editor.apply()
    }

    /** Copies the picked image into internal storage, downscaled to at most 512x512. */
    fun savePhoto(context: Context, uri: Uri): String? {
        val bitmap = loadBitmapFromUri(context, uri) ?: return null
        val scaled = scaleBitmap(bitmap, 512)
        val file = File(context.filesDir, PHOTO_FILE_NAME)

        return try {
            FileOutputStream(file).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, output)
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun getName(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_NAME, "") ?: ""
    }

    fun getPhotoPath(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_PHOTO_PATH, null)
        return if (path != null && File(path).exists()) path else null
    }

    private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds, 512, 512)
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        requestedWidth: Int,
        requestedHeight: Int
    ): Int {
        var sampleSize = 1
        val width = options.outWidth
        val height = options.outHeight

        while (width / (sampleSize * 2) >= requestedWidth &&
            height / (sampleSize * 2) >= requestedHeight
        ) {
            sampleSize *= 2
        }

        return sampleSize
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }

        val scale = maxDimension.toFloat() / maxOf(width, height)
        val newWidth = (width * scale).toInt().coerceAtLeast(1)
        val newHeight = (height * scale).toInt().coerceAtLeast(1)

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
