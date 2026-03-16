package com.pci.dewee.utill

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Environment
import android.util.Log
import androidx.lifecycle.MutableLiveData
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.DecimalFormat


class AppConstant {
    companion object {
        const val domain = "https://deweemis.pcidigitals.in/APIService/"
        const val loginMethodNewPhase2 = "Token" // change as per sammi requirment
        var androidDeviceId = ""
        var imageUploadedOrNot = 99
        var dataUploadedOrNotInst = 0
        var successDialogView = false
        val formatter = DecimalFormat("#.##")
        fun compressBitmap(bitmap: Bitmap, mSizeKb: Int): Bitmap {
            val stream = ByteArrayOutputStream()
            var quality = 100 // Start with maximum quality

            do {
                stream.reset() // Reset the stream for each iteration
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                quality -= 10 // Reduce quality by 10 for the next iteration
            } while (stream.toByteArray().size > mSizeKb * 1024.0 && quality > 0)
            val siKb: Double = stream.toByteArray().size / 1024.0
            Log.e("TAG", "Save KB set compressBitmap: $siKb")
            return BitmapFactory.decodeByteArray(stream.toByteArray(), 0, stream.size())

            // Optional: Resize the bitmap if needed
//            return resizeBitmap(compressedBit, 800, 800)
        }
    }
}