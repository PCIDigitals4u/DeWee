package com.pci.dewee.ui.login.benifisheryFormSamrifhi


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.AppDatabase.Companion.invoke
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.MyApi.Companion.invoke
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository

class LeadFormActivity : ComponentActivity() {
    private lateinit var repository: Repository
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val editUuid = intent.getStringExtra("EditUuid")
        val db = AppDatabase(this)
        // repository / dao: FormComposeActivity me jaise bana rahe ho waise hi yahan banao
        repository = Repository(
            MyApi(NetworkConnectionInterceptor(this)),
            AppDatabase(this)
        )

            setContent {
                // yahan apni app ki theme laga do, jaise AppTheme { ... }
                LeadFormScreen(
                    repository = repository,
                    onBack = { finish() },
                    onFinished = { finish() },
                    smdDao = db.getDao(),        // ya jo bhi DAO getter ho
                    editUuid = editUuid
                )
            }
    }
}