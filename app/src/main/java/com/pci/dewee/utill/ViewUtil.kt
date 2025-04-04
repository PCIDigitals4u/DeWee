package com.pci.dewee.utill

import android.content.Context
import android.view.View
import android.widget.Toast
import androidx.constraintlayout.widget.ConstraintLayout


fun Context.toast(message:String) =
    Toast.makeText(this,message, Toast.LENGTH_LONG).show()

fun Context.toastShort(message: String) =
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()



