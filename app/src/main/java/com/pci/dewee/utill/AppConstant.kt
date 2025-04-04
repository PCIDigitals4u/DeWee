package com.pci.dewee.utill

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.util.Log
import androidx.lifecycle.MutableLiveData
import java.io.File


class AppConstant {
    companion object {
        const val domain = "https://deweemis.pcidigitals.in/APIService/"
        const val loginMethodNewPhase2 = "Token" // change as per sammi requirment
        var androidDeviceId = ""
        var successDialogView = false
    }
}