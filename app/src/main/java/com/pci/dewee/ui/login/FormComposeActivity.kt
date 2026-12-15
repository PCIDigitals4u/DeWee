/*
package com.pci.dewee.ui.login

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.pci.dewee.R
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.LeadFormScreen
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pixplicity.easyprefs.library.Prefs

class FormComposeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            isAppearanceLightStatusBars = true
        }

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        val appDatabase = AppDatabase(this)
        val repository = Repository(api, appDatabase)

        val addReferral = intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        val editData = intent.getSerializableExtra("EditData") as? TblBeneficiary

        val rawResources = FormRawResources(
            businessInstallationJson = R.raw.business_installation,
            natureSpaceJson = R.raw.nature_space,
            solarInstallationJson = R.raw.solar_installation,
            spaceAvailableJson = R.raw.space_available
        )

        // SMD role ko Lead form, baaki sabko purana form
        val isSMD = Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)

        setContent {
            MaterialThemeWrapper {
                if (isSMD) {
                    LeadFormScreen(
                        repository = repository,
                        onBack = { finish() },
                        onFinished = { finish() }
                    )
                } else {
                    FormScreen(
                        repository = repository,
                        rawResources = rawResources,
                        addReferral = addReferral,
                        editData = editData,
                        onBack = { finish() },
                        onFinished = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialThemeWrapper(content: @Composable () -> Unit) {
    val purple = Color(0xFF6A1B9A)
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = purple,
            secondary = purple
        )
    ) {
        content()
    }
}*/

package com.pci.dewee.ui.login

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.pci.dewee.R
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.SamridhiScreen
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pixplicity.easyprefs.library.Prefs

class FormComposeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            isAppearanceLightStatusBars = true
        }

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        val appDatabase = AppDatabase(this)
        val repository = Repository(api, appDatabase)

        val addReferral = intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        val editData = intent.getSerializableExtra("EditData") as? TblBeneficiary

        val rawResources = FormRawResources(
            businessInstallationJson = R.raw.business_installation,
            natureSpaceJson = R.raw.nature_space,
            solarInstallationJson = R.raw.solar_installation,
            spaceAvailableJson = R.raw.space_available
        )

        // SMD role ko Samridhi flow, baaki sabko purana form
        val isSMD = Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)

        setContent {
            MaterialThemeWrapper {
                if (isSMD) {
                    SamridhiScreen(
                        repository = repository,
                        onExit = { finish() }
                    )
                } else {
                    FormScreen(
                        repository = repository,
                        rawResources = rawResources,
                        addReferral = addReferral,
                        editData = editData,
                        onBack = { finish() },
                        onFinished = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialThemeWrapper(content: @Composable () -> Unit) {
    val purple = Color(0xFF6A1B9A)
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = purple,
            secondary = purple
        )
    ) {
        content()
    }
}