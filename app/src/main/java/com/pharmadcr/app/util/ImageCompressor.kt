package com.pharmadcr.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ImageCompressor {

    private const val MAX_DIMENSION = 1600
    private const val JPEG_QUALITY = 85

    // Physically rotates a newly captured camera JPEG upright so previews never appear sideways
    fun normalizeOrientationInPlace(photoFile: File) {
        if (!photoFile.exists()) return
        try {
            val orientation = ExifInterface(photoFile.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val angle = rotationAngleFromExif(orientation)
            if (angle == 0f) return

            val decoded = BitmapFactory.decodeFile(photoFile.absolutePath) ?: return
            val matrix = Matrix().apply { postRotate(angle) }
            val rotated = Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height, matrix, true
            )

            FileOutputStream(photoFile).use { out ->
                rotated.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }

            if (rotated !== decoded) {
                decoded.recycle()
            }
            rotated.recycle()
        } catch (_: Exception) {
            // Keep original file if EXIF rewrite fails
        }
    }

    // Resizes and compresses photo to a lightweight JPEG before Cloudinary upload
    fun compressForUpload(context: Context, sourcePath: String): File {
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists()) return sourceFile

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)

            val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
                ?: return sourceFile

            val oriented = fixOrientation(decoded, sourceFile.absolutePath)
            val outputFile = File(
                context.cacheDir,
                "upload_${System.currentTimeMillis()}.jpg"
            )

            FileOutputStream(outputFile).use { out ->
                oriented.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }

            if (oriented !== decoded) {
                decoded.recycle()
            }
            oriented.recycle()

            outputFile
        } catch (_: Exception) {
            sourceFile
        }
    }

    private fun calculateSampleSize(width: Int, height: Int): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= MAX_DIMENSION) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    private fun fixOrientation(bitmap: Bitmap, filePath: String): Bitmap {
        val orientation = try {
            ExifInterface(filePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val angle = rotationAngleFromExif(orientation)
        if (angle == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(angle) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun rotationAngleFromExif(orientation: Int): Float {
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }
}
