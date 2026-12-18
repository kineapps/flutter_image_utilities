// Copyright (c) 2021 KineApps. All rights reserved.
//
// This source code is licensed under the BSD-style license found in the
// LICENSE file in the root directory of this source tree.

package com.kineapps.flutter_image_utilities

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.*
import kotlin.math.min

private const val logTag = "ImageUtils"

data class Size(val width: Int?, val height: Int?)

/**
 * Save [sourceImagePath] to [destinationImagePath] as JPEG using specified [imageQuality]
 * 1-100, [maxWidth], [maxHeight].
 *
 * If [canScaleUp] is true and image is too small, scale it up.
 *
 * Saves JPEG to a temporary file if [destinationImagePath] is not specified.
 *
 * Returns the saved file. Throws exception on error.
 */
internal fun saveImageFileAsJpeg(
        sourceImagePath: String,
        destinationImagePath: String?,
        imageQuality: Int?,
        maxWidth: Int?,
        maxHeight: Int?,
        canScaleUp: Boolean,
        cacheDir: File
): File? {
    Log.d(logTag, "sourceImagePath=${sourceImagePath}, destinationImagePath=${destinationImagePath}," +
            " imageQuality=$imageQuality, maxWidth=${maxWidth}, maxHeight=${maxHeight}, canScaleUp=${canScaleUp}")

    // get destination file
    val destinationImageFile = if (destinationImagePath.isNullOrBlank()) {
        val timestamp =
                android.text.format.DateFormat.format("yyyyMMddhhmmss", Date()).toString()
        File(cacheDir, "$timestamp.jpg")
    } else {
        File(destinationImagePath)
    }

    // delete existing destination file
    if (destinationImageFile.exists()) {
        destinationImageFile.delete()
    }

    val quality =
            if (imageQuality == null || imageQuality < 1 || imageQuality > 100) {
                100
            } else {
                imageQuality
            }

    val sourceSize = decodeImageSize(sourceImagePath) ?: return null
    val maxSize = Size(maxWidth, maxHeight)
    val options = BitmapFactory.Options().apply { inSampleSize = getSampleSize(sourceSize, maxSize) }
    val bmp = BitmapFactory.decodeFile(sourceImagePath, options) ?: return null

    // The decoder rounds the dimensions of a sampled bitmap, so the destination size must be
    // calculated from the source size, not from the size of the bitmap.
    val destinationSize = getDestinationSize(sourceSize, maxSize, canScaleUp)
    Log.d(logTag, "Saving image to ${destinationImageFile.path}, quality=$quality, " +
            "sourceSize=$sourceSize, sampleSize=${options.inSampleSize}, destinationSize=$destinationSize")
    val scaledBmp = Bitmap.createScaledBitmap(
            bmp, destinationSize.width!!, destinationSize.height!!, false)
    val file = saveBitmapToFile(scaledBmp, destinationImageFile, quality)
    copyExifData(sourceImagePath, file.path)
    return file
}

/** Returns the size of the image without decoding its pixels, or null if it is not a valid image. */
private fun decodeImageSize(imagePath: String): Size? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(imagePath, options)
    return if (options.outWidth > 0 && options.outHeight > 0) {
        Size(options.outWidth, options.outHeight)
    } else {
        null
    }
}

private fun saveBitmapToFile(bitmap: Bitmap, destinationFile: File, imageQuality: Int): File {
    FileOutputStream(destinationFile).use { fileStream ->
        bitmap.compress(
                Bitmap.CompressFormat.JPEG,
                imageQuality,
                fileStream)
    }
    return destinationFile
}

/**
 * Returns the size of [sourceSize] scaled to fit [maxSize], keeping the aspect ratio.
 *
 * Returns [sourceSize] if it already fits and [canScaleUp] is false.
 */
internal fun getDestinationSize(sourceSize: Size, maxSize: Size, canScaleUp: Boolean): Size {
    val scaleFactor = getScaleFactor(sourceSize, maxSize)
    return if (scaleFactor < 1 || (scaleFactor > 1 && canScaleUp)) {
        Size((sourceSize.width!! * scaleFactor).toInt(), (sourceSize.height!! * scaleFactor).toInt())
    } else {
        sourceSize
    }
}

/**
 * Returns the largest power of two [sourceSize] can be divided by without getting smaller than
 * its size scaled to fit [maxSize]. Returns 1 if the image is not scaled down.
 */
internal fun getSampleSize(sourceSize: Size, maxSize: Size): Int =
        (1 / getScaleFactor(sourceSize, maxSize)).toInt().coerceAtLeast(1).takeHighestOneBit()

internal fun getScaleFactor(sourceSize: Size, targetSize: Size): Double {
    // e.g. source 1920*1080, target 1024*768 => 0.533, 0.711 => 0.533 => 1023 * 576
    // e.g. source 1024*768, target 1920*1080 => 1.875, 1.406 => 1.406 => 1440 * 1080
    val ratioX = (targetSize.width?.toDouble() ?: Double.MAX_VALUE) / sourceSize.width!!.toDouble()
    val ratioY = (targetSize.height?.toDouble() ?: Double.MAX_VALUE) / sourceSize.height!!.toDouble()
    return min(ratioX, ratioY)
}
