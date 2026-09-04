package com.pci.dewee_bihar.ui

import android.app.Application
import com.pixplicity.easyprefs.library.Prefs

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize things here if needed

        Prefs.Builder()
            .setContext(this)
            .setMode(android.content.Context.MODE_PRIVATE)
            .setPrefsName(packageName)   // or any name you want for the prefs file
            .setUseDefaultSharedPreference(true)
            .build()
    }
}