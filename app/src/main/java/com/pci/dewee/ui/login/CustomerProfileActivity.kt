package com.pci.dewee.ui.login

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.setContent
import com.pci.dewee.ui.MyApp
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.AppDatabase.Companion.invoke
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.MyApi.Companion.invoke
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
            val app = application as MyApp // apna Application class daalein
            val viewModel: CustomerProfileViewModel = viewModel(
                factory = CustomerProfileViewModelFactory(app, repository) // apna repository instance
            )
            CustomerProfileScreen(repository)
        }
    }
}