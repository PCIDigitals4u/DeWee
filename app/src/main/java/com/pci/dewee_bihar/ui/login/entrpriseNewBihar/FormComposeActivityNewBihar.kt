package com.pci.dewee_bihar.ui.login.entrpriseNewBihar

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
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.FormRawResources
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel

/**
 * Replaces FormActitvity. Business logic now lives in FormViewModel; the UI
 * lives in FormScreen (Composable). This class only:
 *  - extracts the same two intent extras the original Activity used
 *  - constructs the Repository the same way (Api + AppDatabase)
 *  - hosts the Compose tree
 *
 * Update `your.app.R` below to your project's actual R class import.
 */
class FormComposeActivityNewBihar : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Same status-bar behavior as the original onCreate(): edge-to-edge content,
        // transparent status bar, dark (non-white) status bar icons — the original set
        // isAppearanceLightStatusBars = false then immediately overwrote it to true,
        // so true (dark icons) is the actual effective behavior being preserved here.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            isAppearanceLightStatusBars = true
        }

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi.Companion(networkConnectionInterceptor)
        val appDatabase = AppDatabase.Companion(this)
        val repository = Repository(api, appDatabase)

        val addReferral = intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        val editData = intent.getSerializableExtra("EditData") as? TblBeneficiaryNewBihar

        val rawResources = FormRawResources(
            businessInstallationJson = R.raw.business_installation,
            natureSpaceJson = R.raw.nature_space,
            solarInstallationJson = R.raw.solar_installation,
            spaceAvailableJson = R.raw.space_available
        )

        setContent {
            // Replace with your app's actual Compose theme wrapper.
            MaterialThemeWrapper {
                FormScreenBiharNew (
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