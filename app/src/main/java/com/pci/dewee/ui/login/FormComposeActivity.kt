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


// TODO: add the real import for AddRefferalSaveModel from wherever it lives in your project,
// e.g. import com.pci.dewee_bihar.ui.<package>.AddRefferalSaveModel

/**
 * Replaces FormActitvity. Business logic now lives in FormViewModel; the UI
 * lives in FormScreen (Composable). This class only:
 *  - extracts the same two intent extras the original Activity used
 *  - constructs the Repository the same way (Api + AppDatabase)
 *  - hosts the Compose tree
 *
 * Update `your.app.R` below to your project's actual R class import.
 */
class FormComposeActivity : ComponentActivity() {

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

        setContent {
            // Replace with your app's actual Compose theme wrapper.
            MaterialThemeWrapper {
                /*FormScreen(
                    repository = repository,
                    rawResources = rawResources,
                    addReferral = addReferral,
                    editData = editData,
                    onBack = { finish() },
                    onFinished = { finish() }
                )*/
                LeadFormScreen(
                    repository = repository,
                    onBack = { finish() },
                    onFinished = { finish() }
                )
            }
        }
    }
}

/**
 * Theme wrapper tinted to match activity_form.xml's purple (#6A1B9A) used for
 * the top bar and every section header. Swap for your project's real
 * `YourAppTheme { ... }` if you already have a Compose theme defined —
 * this exists only so FormScreen.kt's colors have somewhere consistent to
 * come from without requiring you to wire up a full Material3 theme first.
 */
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