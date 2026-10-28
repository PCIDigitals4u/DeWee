package com.pci.dewee_bihar.ui.solar

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.location.Geocoder
import android.media.ExifInterface
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.GPSTracker
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/* -------------------------------------------------------------------------- */
/*  UI STATE                                                                  */
/* -------------------------------------------------------------------------- */

class SolarFormState {
    // location
    var location by mutableStateOf("")

    // text fields
    var enterpriseName by mutableStateOf("")
    var ownerName by mutableStateOf("")
    var village by mutableStateOf("")
    var mobile by mutableStateOf("")
    var otherService by mutableStateOf("")

    // errors
    var enterpriseNameError by mutableStateOf<String?>(null)
    var ownerNameError by mutableStateOf<String?>(null)
    var villageError by mutableStateOf<String?>(null)
    var mobileError by mutableStateOf<String?>(null)
    var otherServiceError by mutableStateOf<String?>(null)

    // spinners: names + ids kept in parallel lists
    var stateNames by mutableStateOf<List<String>>(emptyList())
    var stateIds by mutableStateOf<List<Int>>(emptyList())
    var stateIndex by mutableStateOf(0)

    // index 0 = "Select District"
    var districtNames by mutableStateOf(listOf("Select District"))
    var districtIds by mutableStateOf<List<Int>>(emptyList())
    var districtIndex by mutableStateOf(0)

    // index 0 = "Select Block"
    var blockNames by mutableStateOf(listOf("Select Block"))
    var blockIds by mutableStateOf<List<Int>>(emptyList())
    var blockIndex by mutableStateOf(0)

    var serviceNames by mutableStateOf<List<String>>(emptyList())
    var serviceIds by mutableStateOf<List<Int>>(emptyList())
    var serviceIndex by mutableStateOf(0)

    // radio: null = nothing selected
    var linked by mutableStateOf<Boolean?>(null)
    var linkedLabel by mutableStateOf("Linked to SHG? / क्या एसएचजी से जुड़े हैं? *")

    // photo
    var photoBitmap by mutableStateOf<Bitmap?>(null)
    var previewBitmap by mutableStateOf<Bitmap?>(null)

    var versionText by mutableStateOf("")

    val isOtherServiceVisible: Boolean
        get() {
            val name = serviceNames.getOrNull(serviceIndex) ?: return false
            return name.equals("Others Specify", true) || name.equals("Other", true)
        }

    val selectedStateId get() = stateIds.getOrNull(stateIndex) ?: 0
    val selectedDistrictId get() = if (districtIndex > 0) districtIds.getOrNull(districtIndex - 1) ?: 0 else 0
    val selectedBlockId get() = if (blockIndex > 0) blockIds.getOrNull(blockIndex - 1) ?: 0 else 0
    val selectedServiceId: Int? get() = serviceIds.getOrNull(serviceIndex)
}

/* -------------------------------------------------------------------------- */
/*  ACTIVITY                                                                  */
/* -------------------------------------------------------------------------- */

class AddSoloarActivityCompose : ComponentActivity() {

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private val form = SolarFormState()

    private var uuid = ""
    private var stringLatitude = ""
    private var stringLongituide = ""

    private var fileName: String = ""
    private var mCurrentPhotoPath: String? = null
    private var adarImageName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        uuid = UUID.randomUUID().toString()
        form.versionText = "v${getVersionReturn()}"

        loadStates()
        loadDistricts()
        loadSolarServices()
        loadLinkedLabel()
        captureGps()

        setContent {
            MaterialTheme {
                SolarFormScreen(
                    form = form,
                    onBack = { finish() },
                    onDistrictSelected = { index ->
                        form.districtIndex = index
                        form.blockIndex = 0
                        if (index > 0) loadBlocks(form.districtIds[index - 1])
                        else {
                            form.blockNames = listOf("Select Block")
                            form.blockIds = emptyList()
                        }
                    },
                    createPhotoUri = {
                        val file = createFile()
                        if (file == null) {
                            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
                            null
                        } else {
                            fileName = file.name
                            FileProvider.getUriForFile(this, "${applicationContext.packageName}.fileprovider", file)
                        }
                    },
                    onPhotoCaptured = { onPhotoCaptured() },
                    onConfirmPreview = { bitmap ->
                        form.photoBitmap = bitmap
                        saveCompressImageToSDCardNew(bitmap, 50)
                        adarImageName = fileName
                        form.previewBitmap = null
                    },
                    onSave = { if (validateFields()) saveOnly() }
                )
            }
        }
    }

    /* ------------------------------ data loading ------------------------------ */

    private fun loadStates() = lifecycleScope.launch {
        val list = repository.getAllStates()
        form.stateNames = list.map { it.StateName }
        form.stateIds = list.map { it.StateId_pk }
        form.stateIndex = 0
    }

    private fun loadDistricts() = lifecycleScope.launch {
        val list = repository.getDistrictsByState()
        form.districtNames = listOf("Select District") + list.map { it.DistrictName }
        form.districtIds = list.map { it.DistrictId_pk }
    }

    private fun loadBlocks(districtId: Int) = lifecycleScope.launch {
        val list = repository.getBlocksByDistrict(districtId)
        form.blockNames = listOf("Select Block") + list.map { it.BlockName }
        form.blockIds = list.map { it.BlockId_pk }
        form.blockIndex = 0
    }

    private fun loadSolarServices() = lifecycleScope.launch {
        val list = repository.getAllSolarService()
        form.serviceNames = list.map { it.TypeofSolarServicesName }
        form.serviceIds = list.map { it.TypeofSolarSId }
        form.serviceIndex = 0
    }

    private fun loadLinkedLabel() = lifecycleScope.launch {
        val user = repository.getUser()
        form.linkedLabel = when (user?.StateId) {
            1 -> "Linked to OJAS/SHG? / क्या ओजस/एसएचजी से जुड़े हैं? *"
            14 -> "Linked to J-Wire/SHG? / क्या जे-वायर/एसएचजी से जुड़े हैं? *"
            else -> "Linked to SHG? / क्या एसएचजी से जुड़े हैं? *"
        }
    }

    private fun captureGps() {
        val gpsTracker = GPSTracker(this)
        if (gpsTracker.isGPSTrackingEnabled) {
            val latitude = gpsTracker.latitude
            val longitude = gpsTracker.longitude
            if (longitude != 0.0) {
                val formatter = DecimalFormat("##.#######")
                stringLatitude = formatter.format(latitude).toString()
                stringLongituide = formatter.format(longitude).toString()
                lifecycleScope.launch {
                    form.location = getFormattedAddress(
                        this@AddSoloarActivityCompose,
                        stringLatitude.toDouble(),
                        stringLongituide.toDouble()
                    )
                }
            } else {
                gpsTracker.enableLoc()
            }
        } else {
            gpsTracker.enableLoc()
        }
    }

    /* ------------------------------ save logic ------------------------------ */

    private fun buildSolarData(): AddSolarDataSaveRoom {
        val currentDateTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        return AddSolarDataSaveRoom(
            StateId = form.selectedStateId,
            BlockId = form.selectedBlockId,
            CreatedBy = Prefs.getString("userId"),
            DistrictId = form.selectedDistrictId,
            Iflinked = if (form.linked == true) "Yes" else "No",
            IsMobile = true,
            Latitude = stringLatitude.toDouble(),
            Location = form.location,
            Longitude = stringLongituide.toDouble(),
            NameofEnterprise = form.enterpriseName,
            NameofOwner = form.ownerName,

            // Existing (kept same as original)
            Other_TypeofEnterprise = "",
            TypeofEnterprise = 0,

            // New
            TypeOfSolarServices = form.selectedServiceId,
            OtherTypeOfSolarServices = if (form.isOtherServiceVisible) form.otherService.trim() else "",

            PrimaryMobileNo = form.mobile,
            SiteAddress = form.village,
            SolarShopEnterprisebase64 = adarImageName,
            SynDate = currentDateTime,
            Version = getVersionReturn(),
            isExported = 0,
            uuid = uuid
        )
    }

    private fun saveOnly() {
        val solarData = buildSolarData()
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.insertSolarData(solarData) }
            Toast.makeText(this@AddSoloarActivityCompose, "Data Saved Successfully! 🎯", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    /* ------------------------------ validation ------------------------------ */

    private fun validateFields(): Boolean {
        var isValid = true

        if (form.location.isBlank()) {
            Toast.makeText(this, "Please select location or turn on gps to capture location", Toast.LENGTH_SHORT).show()
            return false
        }

        form.enterpriseNameError = null
        form.ownerNameError = null
        form.villageError = null
        form.mobileError = null
        form.otherServiceError = null

        if (form.enterpriseName.isEmpty()) {
            form.enterpriseNameError = "Please enter Enterprise Name"; isValid = false
        }
        if (form.ownerName.isEmpty()) {
            form.ownerNameError = "Please enter Owner Name"; isValid = false
        }
        if (form.village.isEmpty()) {
            form.villageError = "Please enter Site Address Line 1"; isValid = false
        }
        if (form.districtIndex == 0) {
            Toast.makeText(this, "Please select District", Toast.LENGTH_SHORT).show(); isValid = false
        }
        if (form.blockIndex == 0) {
            Toast.makeText(this, "Please select Block", Toast.LENGTH_SHORT).show(); isValid = false
        }
        if (form.serviceIndex == 0) {
            Toast.makeText(this, "Please select Type of Solar Services", Toast.LENGTH_SHORT).show(); isValid = false
        }
        if (form.isOtherServiceVisible && form.otherService.trim().isEmpty()) {
            form.otherServiceError = "Please enter Other Type of Solar Service"; isValid = false
        }
        if (form.mobile.isEmpty() || form.mobile.length != 10) {
            form.mobileError = "Enter valid 10-digit Mobile Number"; isValid = false
        }
        if (form.linked == null) {
            Toast.makeText(this, "Please select if linked to OJAS/SHG", Toast.LENGTH_SHORT).show(); isValid = false
        }
        if (adarImageName == "") {
            Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show(); isValid = false
        }
        return isValid
    }

    /* ------------------------------ camera / image ------------------------------ */

    private fun createFile(): File? {
        if (Environment.getExternalStorageState() != Environment.MEDIA_MOUNTED) {
            Log.e("Camera", "External storage not available.")
            return null
        }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val name = "IMG_FE_${timeStamp}.JPG"
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return null
        if (!storageDir.exists()) storageDir.mkdirs()
        return File(storageDir, name).apply { mCurrentPhotoPath = absolutePath }
    }

    private fun onPhotoCaptured() {
        val path = mCurrentPhotoPath
        val bitmap = path?.let { BitmapFactory.decodeFile(it) }
        val rotated = if (bitmap != null) getRotateImage(path, bitmap) else null
        if (rotated != null) {
            form.photoBitmap = rotated
            adarImageName = fileName
            form.previewBitmap = rotated   // opens preview dialog
        } else {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    @Throws(IOException::class)
    private fun getRotateImage(photoPath: String?, bitmap: Bitmap): Bitmap? {
        val ei = ExifInterface(photoPath!!)
        return when (ei.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateImage(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateImage(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateImage(bitmap, 270f)
            else -> bitmap
        }
    }

    private fun rotateImage(source: Bitmap, angle: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(angle) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap, quality: Int) {
        val imagesDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val file = File("$imagesDir/$fileName")
        if (file.exists()) {
            val bos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            try {
                file.outputStream().use { it.write(bos.toByteArray()); it.flush() }
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    /* ------------------------------ misc ------------------------------ */

    private suspend fun getFormattedAddress(context: Context, latitude: Double, longitude: Double): String =
        withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                if (!addresses.isNullOrEmpty()) {
                    val a = addresses[0]
                    val full = listOfNotNull(
                        a.thoroughfare, a.subLocality, a.locality,
                        a.subAdminArea, a.adminArea, a.postalCode, a.countryName
                    ).filter { it.isNotBlank() }.joinToString(", ")
                    "Lat: $latitude, Lng: $longitude\nAddress: $full"
                } else {
                    "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
                }
            } catch (e: IOException) {
                e.printStackTrace()
                "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
            }
        }

    private fun getVersionReturn(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName.toString()
    } catch (e: PackageManager.NameNotFoundException) {
        e.printStackTrace()
        "Unknown Version"
    }
}

/* -------------------------------------------------------------------------- */
/*  COMPOSE UI                                                                */
/* -------------------------------------------------------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolarFormScreen(
    form: SolarFormState,
    onBack: () -> Unit,
    onDistrictSelected: (Int) -> Unit,
    createPhotoUri: () -> android.net.Uri?,
    onPhotoCaptured: () -> Unit,
    onConfirmPreview: (Bitmap) -> Unit,
    onSave: () -> Unit
) {
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) onPhotoCaptured()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Solar Enterprise") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = { Text(form.versionText, modifier = Modifier.padding(end = 16.dp)) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Location (read-only)
            OutlinedTextField(
                value = form.location,
                onValueChange = {},
                readOnly = true,
                label = { Text("Location") },
                modifier = Modifier.fillMaxWidth()
            )

            FormDropdown("State", form.stateNames, form.stateIndex) { form.stateIndex = it }

            FormDropdown("District", form.districtNames, form.districtIndex, onSelected = onDistrictSelected)

            FormDropdown("Block", form.blockNames, form.blockIndex) { form.blockIndex = it }

            OutlinedTextField(
                value = form.enterpriseName,
                onValueChange = { form.enterpriseName = it; form.enterpriseNameError = null },
                label = { Text("Name of Enterprise *") },
                isError = form.enterpriseNameError != null,
                supportingText = { form.enterpriseNameError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = form.ownerName,
                onValueChange = { form.ownerName = it; form.ownerNameError = null },
                label = { Text("Name of Owner *") },
                isError = form.ownerNameError != null,
                supportingText = { form.ownerNameError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = form.village,
                onValueChange = { form.village = it; form.villageError = null },
                label = { Text("Site Address Line 1 *") },
                isError = form.villageError != null,
                supportingText = { form.villageError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            FormDropdown("Type of Solar Services", form.serviceNames, form.serviceIndex) {
                form.serviceIndex = it
                if (!form.isOtherServiceVisible) {
                    form.otherService = ""
                    form.otherServiceError = null
                }
            }

            if (form.isOtherServiceVisible) {
                OutlinedTextField(
                    value = form.otherService,
                    onValueChange = { form.otherService = it; form.otherServiceError = null },
                    label = { Text("Other Type of Solar Service *") },
                    isError = form.otherServiceError != null,
                    supportingText = { form.otherServiceError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = form.mobile,
                onValueChange = { if (it.length <= 10 && it.all(Char::isDigit)) { form.mobile = it; form.mobileError = null } },
                label = { Text("Mobile Number *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = form.mobileError != null,
                supportingText = { form.mobileError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            // Linked radio group
            Text(form.linkedLabel, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = form.linked == true, onClick = { form.linked = true })
                Text("Yes", modifier = Modifier.clickable { form.linked = true })
                Spacer(Modifier.width(24.dp))
                RadioButton(selected = form.linked == false, onClick = { form.linked = false })
                Text("No", modifier = Modifier.clickable { form.linked = false })
            }

            // Photo
            Text("Photo *", style = MaterialTheme.typography.bodyLarge)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(8.dp))
                    .clickable {
                        createPhotoUri()?.let { cameraLauncher.launch(it) }
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = form.photoBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Captured photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.AddAPhoto, contentDescription = "Take photo", modifier = Modifier.size(48.dp))
                }
            }

            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save") }
        }
    }

    // Preview dialog (replaces dialogPreviewImage)
    form.previewBitmap?.let { bmp ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Preview") },
            text = {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Preview",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = { TextButton(onClick = { onConfirmPreview(bmp) }) { Text("Confirm") } },
            dismissButton = { TextButton(onClick = { form.previewBitmap = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormDropdown(
    label: String,
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = items.getOrNull(selectedIndex) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEachIndexed { index, name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelected(index)
                        expanded = false
                    }
                )
            }
        }
    }
}