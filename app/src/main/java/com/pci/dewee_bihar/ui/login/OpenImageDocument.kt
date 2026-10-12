package com.pci.dewee_bihar.ui.login

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts

/**
 * File manager (system picker) kholta hai, seedha Pictures/DeweeImages folder par.
 * Koi storage permission nahi chahiye, reinstall ke baad bhi chalta hai.
 */
class OpenImageDocument : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(
                    DocumentsContract.EXTRA_INITIAL_URI,
                    Uri.parse("content://com.android.externalstorage.documents/document/primary%3APictures%2FDeweeImages")
                )
            }
        }
}