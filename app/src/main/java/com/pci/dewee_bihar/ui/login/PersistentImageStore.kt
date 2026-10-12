package com.pci.dewee_bihar.ui.login

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * Photo ke liye 3 kaam:
 *
 * 1) stampInPlace : image ke neeche "Lat / Long / Date" likh kar usi file ko overwrite karta hai
 * 2) publish      : EXIF (GPS + date) daal kar image ko Pictures/DeweeImages me copy karta hai
 *                   (ye folder app uninstall par delete nahi hota)
 * 3) getFile      : upload / preview ke liye image dhundta hai
 *                   (pehle public folder, nahi mile to app ka private folder)
 *
 * Manifest:
 *   <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
 *   <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
 *   <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28" />
 *
 * Gradle: implementation("androidx.exifinterface:exifinterface:1.3.7")
 */
object PersistentImageStore {

    private const val FOLDER = "DeweeImages"
    private const val MAX_SIDE = 2048

    // File hamesha .jpg ke naam se save hoti hai (lookup bhi isi naam se hota hai)
    private fun storedName(imageName: String) = imageName.substringBeforeLast('.') + ".jpg"

    private fun publicDir() = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER
    )

    // ─────────────────────────────────────────────────────────
    // 1) STAMP: image ke andar Lat / Long / Date likho (file overwrite)
    // ─────────────────────────────────────────────────────────
    suspend fun stampInPlace(
        source: File,
        lat: Double?,
        lng: Double?,
        timeMillis: Long
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2

            val decoded = BitmapFactory.decodeFile(
                source.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return@withContext false

            // rotation image me hi pakka kar do (neeche naya JPEG bina orientation tag ke banega)
            val rotated = rotateIfRequired(source, decoded)
            val bmp = if (rotated.isMutable) rotated
            else rotated.copy(Bitmap.Config.ARGB_8888, true).also { rotated.recycle() }

            val latLongText = if (lat != null && lng != null)
                String.format(Locale.US, "Lat: %.6f   Long: %.6f", lat, lng)
            else "Location not available"
            val dateText = "Date: " + SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
                .format(Date(timeMillis))
            val lines = listOf(latLongText, dateText)

            val ts = bmp.width / 30f
            val pad = ts * 0.5f
            val lineH = ts * 1.3f
            val boxH = pad * 2 + lineH * lines.size

            val canvas = Canvas(bmp)
            canvas.drawRect(
                0f, bmp.height - boxH, bmp.width.toFloat(), bmp.height.toFloat(),
                Paint().apply { color = Color.argb(150, 0, 0, 0) }
            )
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = ts
            }
            lines.forEachIndexed { i, line ->
                canvas.drawText(line, pad, bmp.height - boxH + pad + ts + i * lineH, textPaint)
            }

            // pehle temp me likho, phir original ko replace karo (beech me fail ho to original bacha rahe)
            val tmp = File(source.parentFile, source.name + ".stamp.tmp")
            FileOutputStream(tmp).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bmp.recycle()
            if (!tmp.copyTo(source, overwrite = true).exists()) return@withContext false
            tmp.delete()
            true
        } catch (e: Throwable) {
            false
        }
    }

    // ─────────────────────────────────────────────────────────
    // 2) PUBLISH: EXIF (GPS + date) + Pictures/DeweeImages me copy
    // ─────────────────────────────────────────────────────────
    suspend fun publish(
        context: Context,
        file: File,
        imageName: String,
        lat: Double?,
        lng: Double?,
        timeMillis: Long
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            // EXIF
            try {
                ExifInterface(file.absolutePath).apply {
                    if (lat != null && lng != null) setLatLong(lat, lng)
                    val exifDate = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(Date(timeMillis))
                    setAttribute(ExifInterface.TAG_DATETIME, exifDate)
                    setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, exifDate)
                    saveAttributes()
                }
            } catch (_: Exception) {
            }

            val name = storedName(imageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // purani same naam ki file ho to hatao (reinstall ke baad delete na ho paye to koi baat nahi)
                findUri(context, imageName)?.let {
                    try {
                        context.contentResolver.delete(it, null, null)
                    } catch (_: Exception) {
                    }
                }
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$FOLDER"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val dir = publicDir().apply { mkdirs() }
                val target = File(dir, name)
                file.copyTo(target, overwrite = true)
                MediaScannerConnection.scanFile(
                    context, arrayOf(target.absolutePath), arrayOf("image/jpeg"), null
                )
            }
            true
        } catch (e: Throwable) {
            false
        }
    }

    // ─────────────────────────────────────────────────────────
    // 3) READ: pehle public folder, nahi mile to app ka private folder
    //    (IO thread par call karo)
    // ─────────────────────────────────────────────────────────
    fun getFile(context: Context, imageName: String): File? {
        val name = storedName(imageName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            findUri(context, imageName)?.let { uri ->
                try {
                    val out = File(context.cacheDir, "restored_$name")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { input.copyTo(it) }
                    }
                    if (out.exists() && out.length() > 0) return out
                } catch (_: Exception) {
                }
            }
        } else {
            File(publicDir(), name).takeIf { it.exists() && it.length() > 0 }?.let { return it }
        }

        val privateFile = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), imageName)
        return privateFile.takeIf { it.exists() && it.length() > 0 }
    }

    private fun findUri(context: Context, imageName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val selection =
            "${MediaStore.Images.Media.DISPLAY_NAME} = ? AND ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(storedName(imageName), "${Environment.DIRECTORY_PICTURES}/$FOLDER%")
        return try {
            context.contentResolver.query(
                collection, arrayOf(MediaStore.Images.Media._ID), selection, args, null
            )?.use { c ->
                if (c.moveToFirst()) ContentUris.withAppendedId(collection, c.getLong(0)) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun rotateIfRequired(file: File, bitmap: Bitmap): Bitmap {
        val degrees = try {
            when (ExifInterface(file.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (e: Exception) {
            0f
        }
        if (degrees == 0f) return bitmap
        val r = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height,
            Matrix().apply { postRotate(degrees) }, true
        )
        if (r !== bitmap) bitmap.recycle()
        return r
    }
}