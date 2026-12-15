package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.Manifest
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.repositry.ConsentRepository
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.ConsentGate
import com.pci.dewee.ui.login.FormUiState
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SamridhiScreen(
    repository: Repository,
    onExit: () -> Unit,
    appDao: AppDao? = null          // null = dropdowns me hardcoded options
) {
    val context = LocalContext.current
    val consentDao = remember { AppDatabase(context.applicationContext).consentDao() }
    val consentRepository = remember { ConsentRepository(consentDao) }
    val userId = remember { Prefs.getString("userId") }
    val version = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.toString()
    }

    val consents = remember {
        consentDao.observeByType(userId, TYPE_SMD).map { list ->
            list.map {
                SmdConsentRow(
                    uuid = it.uuid,
                    leadName = it.leadName,
                    address = it.address,
                    leadUuid = Prefs.getString("smd_lead_${it.uuid}", "").ifBlank { null }
                )
            }
        }
    }

    SamridhiFlow(
        consents = consents,
        linkLead = { consentUuid, leadUuid ->
            Prefs.putString("smd_lead_$consentUuid", leadUuid)
            consentDao.markLinked(consentUuid)      // list refresh bhi isi se hoti hai
        },
        repository = repository,
        smdDao = appDao,
        onExit = onExit
    ) { onSaved, onBack ->
        SmdConsent(repository, consentRepository, userId, version, onSaved, onBack)
    }
}

@Composable
private fun SmdConsent(
    repository: Repository,
    consentRepository: ConsentRepository,
    userId: String,
    version: String,
    onSaved: (String) -> Unit,
    onBack: () -> Unit
) {
    // Referral se aaye ho to owner ka naam consent me bhi pehle se bhara aaye
    val preset = rememberIntentPreset()
    var state by remember { mutableStateOf(FormUiState(nameOfOwnerConcent = preset["10"].orEmpty())) }
    var status by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun fetchLocation() {
        scope.launch {
            status = "लोकेशन खोजी जा रही है…"
            val loc = consentRepository.getCurrentLocation(context)
            if (loc == null) {
                status = "लोकेशन नहीं मिली। दोबारा कोशिश के लिए टैप करें।"
                return@launch
            }
            val address = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    Geocoder(context, Locale.getDefault())
                        .getFromLocation(loc.latitude, loc.longitude, 1)
                        ?.firstOrNull()?.getAddressLine(0)
                }.getOrNull().orEmpty()
            }
            state = state.copy(
                latitude = loc.latitude.toString(),
                longitude = loc.longitude.toString(),
                locationText = "Lat: ${loc.latitude}, Lng: ${loc.longitude}",
                address = address
            )
        }
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { fetchLocation() }

    fun askLocation() = permission.launch(
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    LaunchedEffect(Unit) {
        val name = repository.getUser()?.Name?.toString().orEmpty()
        state = state.copy(investigatorName = name)
        askLocation()
    }

    ConsentGate(
        state = state,
        locationStatus = status,
        recordingDenied = false,
        onRetryRecording = {},
        onRetryLocation = { askLocation() },
        onNameChange = { state = state.copy(nameOfOwnerConcent = it) },
        onAddressChange = {},
        consentRepository = consentRepository,
        userId = userId,
        createdBy = userId,
        version = version,
        onBack = onBack,
        onConsentSaved = {},
        typeOfApplication = TYPE_SMD,
        onConsentSavedWithId = onSaved
    )
}