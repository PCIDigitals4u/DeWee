package com.pci.dewee.ui.login

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.pci.dewee.ui.MyApp
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.CustomerProfileEntity
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository

class CustomerProfileActivity : ComponentActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        setContent {
            // null = show list. non-null CustomerProfileEntity = editing that
            // record. A special "new" marker distinguishes "add new" from "not
            // shown" — simplest is a sealed state instead of overloading null.
            var screen by remember { mutableStateOf<FormScreen>(FormScreen.List) }

            when (val current = screen) {
                is FormScreen.List -> {
                    CustomerProfileListScreen(
                        locationRepository = repository,
                        onBack = { finish() },
                        onItemClick = { profile -> screen = FormScreen.Edit(profile) },
                        onEditClick = { profile -> screen = FormScreen.Edit(profile) },
                        onAddClick = { screen = FormScreen.Add }
                    )
                }
                is FormScreen.Add -> {
                    CustomerProfileScreen(
                        locationRepository = repository,
                        editProfile = null,
                        onBack = { screen = FormScreen.List },
                        onCancel = { screen = FormScreen.List },
                        onSaved = { screen = FormScreen.List }
                    )
                }
                is FormScreen.Edit -> {
                    CustomerProfileScreen(
                        locationRepository = repository,
                        editProfile = current.profile,
                        onBack = { screen = FormScreen.List },
                        onCancel = { screen = FormScreen.List },
                        onSaved = { screen = FormScreen.List }
                    )
                }
            }
        }
    }
}

private sealed class FormScreen {
    object List : FormScreen()
    object Add : FormScreen()
    data class Edit(val profile: CustomerProfileEntity) : FormScreen()
}