package com.pci.dewee_bihar.ui.login

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository

class JeevikaProfileActivity : ComponentActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        setContent {
            // null = show list. FormScreen.Add = fresh blank form.
            // FormScreen.Edit(profile) = form prefilled with that record.
            var screen by remember { mutableStateOf<JeevikaFormScreen>(JeevikaFormScreen.List) }

            when (val current = screen) {
                is JeevikaFormScreen.List -> {
                    JeevikaStaffListScreen(
                        locationRepository = repository,
                        onBack = { finish() },
                        onEditClick = { profile -> screen = JeevikaFormScreen.Edit(profile) },
                        onAddClick = { screen = JeevikaFormScreen.Add }
                    )
                }
                is JeevikaFormScreen.Add -> {
                    JeevikaStaffFormScreen(
                        editProfile = null,
                        onBackClick = { screen = JeevikaFormScreen.List },
                        onCancel = { screen = JeevikaFormScreen.List },
                        onSaved = { screen = JeevikaFormScreen.List }
                    )
                }
                is JeevikaFormScreen.Edit -> {
                    JeevikaStaffFormScreen(
                        editProfile = current.profile,
                        onBackClick = { screen = JeevikaFormScreen.List },
                        onCancel = { screen = JeevikaFormScreen.List },
                        onSaved = { screen = JeevikaFormScreen.List }
                    )
                }
            }
        }
    }
}

private sealed class JeevikaFormScreen {
    object List : JeevikaFormScreen()
    object Add : JeevikaFormScreen()
    data class Edit(val profile: CustomerProfileEntity) : JeevikaFormScreen()
}