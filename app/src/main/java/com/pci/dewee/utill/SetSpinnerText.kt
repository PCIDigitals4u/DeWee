package com.pci.dewee.utill

import android.widget.Spinner
import androidx.appcompat.widget.AppCompatSpinner

class SetSpinnerText(spin: AppCompatSpinner, text: String) {
    init {
        for (i in 0 until spin.adapter.count) {
            if (spin.adapter.getItem(i).toString() == text) {
                 spin.setSelection(i)

            }
        }
    }
}