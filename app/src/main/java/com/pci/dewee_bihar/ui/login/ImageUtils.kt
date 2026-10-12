package com.pci.dewee_bihar.ui.login

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ImageUtils {

    const val MAX_IMAGE_BYTES = 1_000_000   // 1 MB se kam
    const val MAX_IMAGE_SIDE = 1600         // lambi side max pixels

    /**
     * Camera ki file ko resize + rotate + compress karke usi file me wapas likhta hai
     * (size MAX_IMAGE_BYTES se kam). Return: preview ke liye final bitmap, fail par null.
     * IO thread par chalao.
     */
    fun processCapturedPhoto(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists() || file.length() == 0L) {
            Log.e("ImageUtils", "File missing or empty: $path")
            return null
        }

        val decoded = decodeSampledBitmap(path, MAX_IMAGE_SIDE, MAX_IMAGE_SIDE) ?: return null

        val resized = scaleToMaxSide(decoded, MAX_IMAGE_SIDE)
        if (resized !== decoded) decoded.recycle()

        // EXIF file overwrite hone se PEHLE padhna zaroori hai
        val rotated = rotateByExif(path, resized)
        if (rotated !== resized) resized.recycle()

        return try {
            val bytes = compressUnderLimit(rotated)
            FileOutputStream(file).use {
                it.write(bytes)
                it.flush()
            }
            Log.d("ImageUtils", "Compressed photo: ${bytes.size / 1024} KB, ${rotated.width}x${rotated.height}")
            rotated
        } catch (e: Throwable) {            // OutOfMemoryError bhi
            Log.e("ImageUtils", "processCapturedPhoto failed", e)
            null
        }
    }

    /**
     * Upload ke liye base64. Agar file 1 MB se badi ho (purana draft), pehle compress karta hai.
     * NO_WRAP = koi newline nahi.
     */
    fun fileToBase64(path: String): String {
        val file = File(path)
        if (!file.exists() || file.length() == 0L) return ""
        if (file.length() > MAX_IMAGE_BYTES) processCapturedPhoto(path)
        if (!file.exists() || file.length() == 0L) return ""
        return Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    }

    /** Bitmap ko JPEG me compress karta hai jab tak size maxBytes se kam na ho jaye. */
    fun compressUnderLimit(source: Bitmap, maxBytes: Int = MAX_IMAGE_BYTES): ByteArray {
        var bitmap = source
        var quality = 90
        val bos = ByteArrayOutputStream()
        try {
            while (true) {
                bos.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
                if (bos.size() <= maxBytes) break

                if (quality > 50) {
                    quality -= 10                       // pehle quality kam karo
                } else {
                    // quality kaafi kam ho gayi, ab resolution 20% kam karo
                    val w = (bitmap.width * 0.8f).toInt()
                    val h = (bitmap.height * 0.8f).toInt()
                    if (w < 480 || h < 480) break       // isse chhota nahi karenge
                    val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
                    if (bitmap !== source) bitmap.recycle()
                    bitmap = scaled
                    quality = 80
                }
            }
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
        return bos.toByteArray()
    }

    fun scaleToMaxSide(src: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxSide) return src
        val ratio = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(
            src, (src.width * ratio).toInt(), (src.height * ratio).toInt(), true
        )
    }

    /** Bounds pehle, phir downsampled decode, taaki badi photo par OutOfMemoryError na aaye. */
    fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var inSampleSize = 1
            val halfHeight = bounds.outHeight / 2
            val halfWidth = bounds.outWidth / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            BitmapFactory.decodeFile(path, options)
        } catch (e: OutOfMemoryError) {
            Log.e("ImageUtils", "OOM decoding $path", e)
            null
        } catch (e: Exception) {
            Log.e("ImageUtils", "decode failed $path", e)
            null
        }
    }

    /** EXIF orientation ke hisab se bitmap rotate karta hai; fail par original hi return. */
    fun rotateByExif(path: String, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED
            )
            val angle = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> return bitmap
            }
            val matrix = Matrix().apply { postRotate(angle) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            Log.e("ImageUtils", "EXIF read failed, using un-rotated bitmap", e)
            bitmap
        }
    }
}