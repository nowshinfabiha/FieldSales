package com.corecraft.fieldsales.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.corecraft.fieldsales.Rules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

object PhotoUtils {

    /**
     * Shrinks the camera photo in place: downscale to [Rules.PHOTO_MAX_EDGE_PX], bake in the
     * EXIF rotation (phones store portrait shots sideways plus a rotation tag, and re-encoding
     * would drop the tag), and save as JPEG. Runs once at capture time so the stored file is
     * already small and upright. On any error the original file is left as it was.
     */
    suspend fun shrinkInPlace(file: File) = withContext(Dispatchers.IO) {
        try {
            val maxEdge = Rules.PHOTO_MAX_EDGE_PX

            // 1. Read only the dimensions, to pick a cheap power-of-two subsample.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) sample *= 2

            // 2. Decode (subsampled) and read the rotation tag BEFORE we overwrite the file.
            val decoded = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@withContext
            val degrees = when (
                ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            // 3. Exact scale to the target edge, plus rotation.
            val scale = maxEdge.toFloat() / max(decoded.width, decoded.height)
            val matrix = Matrix().apply {
                if (scale < 1f) postScale(scale, scale)
                if (degrees != 0f) postRotate(degrees)
            }
            val result = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

            file.outputStream().use { result.compress(Bitmap.CompressFormat.JPEG, Rules.PHOTO_JPEG_QUALITY, it) }
            if (result !== decoded) decoded.recycle()
            result.recycle()
        } catch (_: Exception) {
            // Keep the original photo; a big file is better than no proof.
        }
    }
}
