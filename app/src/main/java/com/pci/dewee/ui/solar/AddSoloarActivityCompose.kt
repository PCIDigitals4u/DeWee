package com.pci.dewee.ui.solar

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.exifinterface.media.ExifInterface
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.GPSTracker
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ----------------------------------------------------------------------------------------
// Image limits
// ----------------------------------------------------------------------------------------
private const val MAX_IMAGE_BYTES = 1_000_000   // 1 MB se kam
private const val MAX_IMAGE_SIDE = 1600         // lambi side max pixels

/** Simple holder used by every dropdown (State / District / Block). */
private data class SpinnerItem(val id: Int, val name: String)

/** Values coming from the Compose form, used to build the Room entity. */
private data class SolarForm(
    val stateId: Int,
    val districtId: Int,
    val blockId: Int,
    val isLinked: Boolean,
    val enterpriseName: String,
    val ownerName: String,
    val mobile: String,
    val village: String,
    val location: String
)

class AddSoloarActivityCompose : AppCompatActivity() {

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    var uuid = ""
    private var stringLatitude = ""
    private var stringLongituide = ""

    // ------------------------------------------------------------------------------------
    // onCreate
    // ------------------------------------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        uuid = UUID.randomUUID().toString()

        setContent {
            MaterialTheme {
                AddSolarScreen()
            }
        }
    }

    // ------------------------------------------------------------------------------------
    // Compose UI
    // ------------------------------------------------------------------------------------
    @Composable
    private fun AddSolarScreen() {
        val scope = rememberCoroutineScope()
        val context = this

        // ---- dropdown data ----
        var stateItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedState by remember { mutableStateOf<SpinnerItem?>(null) }
        var districtItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedDistrict by remember { mutableStateOf<SpinnerItem?>(null) }
        var blockItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedBlock by remember { mutableStateOf<SpinnerItem?>(null) }

        // ---- form fields ----
        var enterpriseName by rememberSaveable { mutableStateOf("") }
        var ownerName by rememberSaveable { mutableStateOf("") }
        var village by rememberSaveable { mutableStateOf("") }
        var mobile by rememberSaveable { mutableStateOf("") }
        var linked by rememberSaveable { mutableStateOf<Boolean?>(null) } // true = Yes, false = No
        var linkedLabel by remember { mutableStateOf("Linked to SHG? / क्या एसएचजी से जुड़े हैं? *") }
        var locationText by rememberSaveable { mutableStateOf("") }
        var versionText by remember { mutableStateOf("") }

        // ---- field errors ----
        var enterpriseError by remember { mutableStateOf<String?>(null) }
        var ownerError by remember { mutableStateOf<String?>(null) }
        var villageError by remember { mutableStateOf<String?>(null) }
        var mobileError by remember { mutableStateOf<String?>(null) }

        // ---- photo state ----
        // rememberSaveable survives configuration changes AND process death, unlike a plain
        // Activity field (camera app foreground hone par OS Activity kill kar sakta hai).
        var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
        var pendingFileName by rememberSaveable { mutableStateOf("") }
        var adarImageName by rememberSaveable { mutableStateOf("") }
        var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

        // Process death ke baad thumbnail dobara banao
        LaunchedEffect(pendingPhotoPath, adarImageName) {
            if (photoBitmap == null && adarImageName.isNotEmpty()) {
                val imagesDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                val savedFile = File(imagesDir, adarImageName)
                if (savedFile.exists()) {
                    photoBitmap = withContext(Dispatchers.IO) {
                        decodeSampledBitmap(savedFile.absolutePath, 1600, 1600)
                    }
                }
            }
        }

        // Camera launcher (replaces startActivityForResult / onActivityResult)
        val cameraLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->
            val path = pendingPhotoPath
            if (!success || path.isNullOrEmpty()) {
                Log.e("Camera", "Capture cancelled or path missing (path=$path, success=$success)")
                return@rememberLauncherForActivityResult
            }

            scope.launch {
                val photoFile = File(path)
                if (!photoFile.exists() || photoFile.length() == 0L) {
                    Log.e(
                        "Camera",
                        "File missing or empty at $path (exists=${photoFile.exists()}, size=${photoFile.length()})"
                    )
                    Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // resize + rotate + Lat/Long/Date stamp + <1MB compress, sab IO thread par
                val finalBitmap = withContext(Dispatchers.IO) { processCapturedPhoto(path) }

                if (finalBitmap != null) {
                    photoBitmap = finalBitmap
                    adarImageName = pendingFileName
                    previewBitmap = finalBitmap      // preview dialog khulega
                } else {
                    Log.e("Camera", "processCapturedPhoto returned null for $path")
                    Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // CAMERA permission camera launch karne se pehle
        val cameraPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                val uri = prepareCameraFile(
                    onPrepared = { path, name ->
                        pendingPhotoPath = path
                        pendingFileName = name
                    }
                )
                if (uri != null) cameraLauncher.launch(uri)
            } else {
                Toast.makeText(
                    context,
                    "Camera permission is required to attach a photo",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        fun launchCameraFlow() {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                val uri = prepareCameraFile(
                    onPrepared = { path, name ->
                        pendingPhotoPath = path
                        pendingFileName = name
                    }
                )
                if (uri != null) cameraLauncher.launch(uri)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        // ------------------------------------------------------------------------------
        // Initial loading (state / district / version / GPS / user label)
        // ------------------------------------------------------------------------------
        LaunchedEffect(Unit) {
            versionText = getVersion()

            val states = repository.getAllStates().map {
                SpinnerItem(it.StateId_pk, it.StateName.toString())
            }
            stateItems = states
            selectedState = states.firstOrNull()

            districtItems = repository.getDistrictsByState().map {
                SpinnerItem(it.DistrictId_pk, it.DistrictName.toString())
            }

            val languageLabel = repository.getUser()
            linkedLabel = when (languageLabel?.StateId) {
                1 -> "Linked to OJAS/SHG? / क्या ओजस/एसएचजी से जुड़े हैं? *"
                14 -> "Linked to J-Wire/SHG? / क्या जे-वायर/एसएचजी से जुड़े हैं? *"
                else -> "Linked to SHG? / क्या एसएचजी से जुड़े हैं? *"
            }
        }

        // GPS + address
        LaunchedEffect(Unit) {
            val gpsTracker = GPSTracker(context)
            if (gpsTracker.isGPSTrackingEnabled) {
                val latitude = gpsTracker.latitude
                val longitude = gpsTracker.longitude

                if (longitude != 0.0) {
                    val formatter = DecimalFormat("##.#######")
                    stringLatitude = formatter.format(latitude).toString()
                    stringLongituide = formatter.format(longitude).toString()
                    locationText = getFormattedAddress(
                        context,
                        stringLatitude.toDouble(),
                        stringLongituide.toDouble()
                    )
                } else {
                    gpsTracker.enableLoc()
                }
            } else {
                gpsTracker.enableLoc()
            }
        }

        // Blocks depend on selected district
        LaunchedEffect(selectedDistrict?.id) {
            selectedBlock = null
            val districtId = selectedDistrict?.id
            blockItems = if (districtId == null) {
                emptyList()
            } else {
                repository.getBlocksByDistrict(districtId).map {
                    SpinnerItem(it.BlockId_pk, it.BlockName.toString())
                }
            }
        }

        // ------------------------------------------------------------------------------
        // Validation (same rules as validateFields())
        // ------------------------------------------------------------------------------
        fun validateFields(): Boolean {
            var isValid = true

            if (locationText.isBlank()) {
                Toast.makeText(
                    context,
                    "Please select location or turn on gps to capture location",
                    Toast.LENGTH_SHORT
                ).show()
                return false
            }

            enterpriseError = null
            ownerError = null
            villageError = null
            mobileError = null

            if (enterpriseName.isEmpty()) {
                enterpriseError = "Please enter Enterprise Name"
                isValid = false
            }
            if (ownerName.isEmpty()) {
                ownerError = "Please enter Owner Name"
                isValid = false
            }
            if (village.isEmpty()) {
                villageError = "Please enter Site Address Line 1"
                isValid = false
            }
            if (selectedDistrict == null) {
                Toast.makeText(context, "Please select District", Toast.LENGTH_SHORT).show()
                isValid = false
            }
            if (selectedBlock == null) {
                Toast.makeText(context, "Please select Block", Toast.LENGTH_SHORT).show()
                isValid = false
            }
            if (mobile.isEmpty() || mobile.length != 10) {
                mobileError = "Enter valid 10-digit Mobile Number"
                isValid = false
            }
            if (linked == null) {
                Toast.makeText(context, "Please select if linked to OJAS/SHG", Toast.LENGTH_SHORT)
                    .show()
                isValid = false
            }
            if (adarImageName == "") {
                Toast.makeText(context, "Please attach a photo", Toast.LENGTH_SHORT).show()
                isValid = false
            }
            return isValid
        }

        fun currentForm() = SolarForm(
            stateId = selectedState?.id ?: 0,
            districtId = selectedDistrict?.id ?: 0,
            blockId = selectedBlock?.id ?: 0,
            isLinked = linked == true,
            enterpriseName = enterpriseName,
            ownerName = ownerName,
            mobile = mobile,
            village = village,
            location = locationText
        )

        // ------------------------------------------------------------------------------
        // UI
        // ------------------------------------------------------------------------------
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {

                // Top bar (backB + version text)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { finish() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Add Solar Enterprise",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = versionText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // Location (tvLocation)
                    Text(
                        text = if (locationText.isBlank()) "Fetching location..." else locationText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp),
                        fontSize = 13.sp
                    )

                    // State
                    DropdownField(
                        label = "State",
                        placeholder = "",
                        items = stateItems,
                        selected = selectedState,
                        onSelected = { selectedState = it }
                    )

                    // District
                    DropdownField(
                        label = "District",
                        placeholder = "Select District",
                        items = districtItems,
                        selected = selectedDistrict,
                        onSelected = { selectedDistrict = it }
                    )

                    // Block
                    DropdownField(
                        label = "Block",
                        placeholder = "Select Block",
                        items = blockItems,
                        selected = selectedBlock,
                        onSelected = { selectedBlock = it }
                    )

                    // Enterprise name
                    OutlinedTextField(
                        value = enterpriseName,
                        onValueChange = {
                            enterpriseName = it
                            enterpriseError = null
                        },
                        label = { Text("Name of Enterprise") },
                        isError = enterpriseError != null,
                        supportingText = { enterpriseError?.let { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Owner name
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = {
                            ownerName = it
                            ownerError = null
                        },
                        label = { Text("Name of Owner") },
                        isError = ownerError != null,
                        supportingText = { ownerError?.let { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Site address (village)
                    OutlinedTextField(
                        value = village,
                        onValueChange = {
                            village = it
                            villageError = null
                        },
                        label = { Text("Site Address Line 1") },
                        isError = villageError != null,
                        supportingText = { villageError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Mobile
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = {
                            if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                                mobile = it
                                mobileError = null
                            }
                        },
                        label = { Text("Mobile Number") },
                        isError = mobileError != null,
                        supportingText = { mobileError?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Linked radio group
                    Text(text = linkedLabel, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = linked == true, onClick = { linked = true })
                        Text("Yes", modifier = Modifier.clickable { linked = true })
                        Spacer(Modifier.padding(horizontal = 16.dp))
                        RadioButton(selected = linked == false, onClick = { linked = false })
                        Text("No", modifier = Modifier.clickable { linked = false })
                    }

                    // Geo-tag photo
                    Text(text = "Photo *", fontWeight = FontWeight.Medium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                RoundedCornerShape(8.dp)
                            )
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { launchCameraFlow() },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = photoBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Geo tagged photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text("Tap to capture photo")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Save as Draft
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (validateFields()) {
                                try {
                                    val dateFormat = SimpleDateFormat(
                                        "yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()
                                    )
                                    val currentDateTime = dateFormat.format(Date())
                                    val solarData = buildSolarData(
                                        form = currentForm(),
                                        adarImageName = adarImageName,
                                        otherTypeOfEnterprise = "",
                                        synDate = currentDateTime
                                    )
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                repository.insertSolarData(solarData)
                                            }
                                            Toast.makeText(
                                                context,
                                                "Draft Saved Successfully! 🎯",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            finish()
                                        } catch (e: Exception) {
                                            Log.e("SaveDraft", "insertSolarData failed", e)
                                            Toast.makeText(
                                                context,
                                                "Save failed: ${e.message}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    Log.e("SaveDraft", "buildSolarData/setup failed", e)
                                    Toast.makeText(
                                        context,
                                        "Save failed: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    ) { Text("Save as Draft") }
                }
            }
        }

        // ------------------------------------------------------------------------------
        // Image preview dialog (dialogPreviewImage)
        // File pehle hi resize + stamp + compress (<1MB) ho chuki hai, Confirm par kuch aur nahi karna.
        // ------------------------------------------------------------------------------
        previewBitmap?.let { bmp ->
            Dialog(
                onDismissRequest = { },
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                )
            ) {
                Surface(shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                onClick = { previewBitmap = null }
                            ) { Text("Cancel") }

                            Button(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    photoBitmap = bmp
                                    adarImageName = pendingFileName
                                    previewBitmap = null
                                }
                            ) { Text("Confirm") }
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------
    // Build Room entity
    // ------------------------------------------------------------------------------------
    private fun buildSolarData(
        form: SolarForm,
        adarImageName: String,
        otherTypeOfEnterprise: String,
        synDate: String
    ): AddSolarDataSaveRoom {
        return AddSolarDataSaveRoom(
            StateId = form.stateId,
            BlockId = form.blockId,
            CreatedBy = Prefs.getString("userId"),
            DistrictId = form.districtId,
            Iflinked = if (form.isLinked) "Yes" else "No",
            IsMobile = true,
            Latitude = stringLatitude.toDoubleOrNull() ?: 0.0,
            Location = form.location,
            Longitude = stringLongituide.toDoubleOrNull() ?: 0.0,
            NameofEnterprise = form.enterpriseName,
            NameofOwner = form.ownerName,

            // Existing
            Other_TypeofEnterprise = otherTypeOfEnterprise,
            TypeofEnterprise = 0,

            // New
            PrimaryMobileNo = form.mobile,
            SiteAddress = form.village,
            SolarShopEnterprisebase64 = adarImageName,
            SynDate = synDate,
            Version = getVersionReturn(),
            isExported = 0,
            uuid = uuid
        )
    }

    // ------------------------------------------------------------------------------------
    // Address
    // ------------------------------------------------------------------------------------
    private suspend fun getFormattedAddress(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)

                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val fullAddress = listOfNotNull(
                        address.thoroughfare,
                        address.subLocality,
                        address.locality,
                        address.subAdminArea,
                        address.adminArea,
                        address.postalCode,
                        address.countryName
                    ).filter { it.isNotBlank() }
                        .joinToString(", ")

                    "Lat: $latitude, Lng: $longitude\nAddress: $fullAddress"
                } else {
                    "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
                }
            } catch (e: IOException) {
                e.printStackTrace()
                "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
            }
        }
    }

    // ------------------------------------------------------------------------------------
    // Camera
    // ------------------------------------------------------------------------------------
    /**
     * Creates the target file and returns its FileProvider Uri (was takePicture1()).
     * Path/name Compose rememberSaveable state me [onPrepared] se jate hain.
     */
    private fun prepareCameraFile(onPrepared: (path: String, name: String) -> Unit): Uri? {
        val file = createFile()

        if (file == null || file.absolutePath.isNullOrEmpty()) {
            Log.e("Camera", "File creation failed.")
            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
            return null
        }

        Log.d("Camera", "File path: ${file.absolutePath}")
        onPrepared(file.absolutePath, file.name)

        val uri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            file
        )

        // Grant URI permissions to all camera apps
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val resInfoList =
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        if (intent.resolveActivity(packageManager) == null) {
            Toast.makeText(this, "No camera app found on this device.", Toast.LENGTH_SHORT).show()
            return null
        }

        return uri
    }

    private fun createFile(): File? {
        val isExternalStorageAvailable =
            Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED

        if (!isExternalStorageAvailable) {
            Log.e("Vsvsv", "External storage not available.")
            return null
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "IMG_FE_${timeStamp}.JPG"
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

        if (storageDir == null) {
            Log.e("fgga", "Storage directory is null.")
            return null
        }

        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }

        return File(storageDir, fileName)
    }

    // ------------------------------------------------------------------------------------
    // Version
    // ------------------------------------------------------------------------------------
    private fun getVersion(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            "v${pInfo.versionName}"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            ""
        }
    }

    private fun getVersionReturn(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
    }

    // ------------------------------------------------------------------------------------
    // Image decode / rotate / resize / stamp / compress helpers
    // ------------------------------------------------------------------------------------

    /**
     * Camera ki file ko resize + rotate + Lat/Long/Date stamp + compress karke usi file me
     * wapas likhta hai (size MAX_IMAGE_BYTES se kam). Return: preview ke liye final bitmap,
     * fail par null. IO thread par chalao.
     */
    private fun processCapturedPhoto(path: String): Bitmap? {
        val decoded = decodeSampledBitmap(path, MAX_IMAGE_SIDE, MAX_IMAGE_SIDE) ?: return null

        val resized = scaleToMaxSide(decoded, MAX_IMAGE_SIDE)
        if (resized !== decoded) decoded.recycle()

        // EXIF file overwrite hone se PEHLE padhna zaroori hai
        val rotated = try {
            getRotateImage(path, resized) ?: resized
        } catch (e: IOException) {
            Log.e("Camera", "EXIF read failed, using un-rotated bitmap", e)
            resized
        }
        if (rotated !== resized) resized.recycle()

        // image par Lat / Long / Date likho
        val stamped = drawStamp(rotated, stringLatitude, stringLongituide, Date())

        return try {
            val bytes = compressUnderLimit(stamped)
            FileOutputStream(File(path)).use {
                it.write(bytes)
                it.flush()
            }
            Log.d(
                "Camera",
                "Compressed photo: ${bytes.size / 1024} KB, ${stamped.width}x${stamped.height}"
            )
            stamped
        } catch (e: Throwable) {            // OutOfMemoryError bhi
            Log.e("Camera", "processCapturedPhoto failed", e)
            null
        }
    }

    /** Bitmap ke neeche black strip me "Lat / Long" aur "Date" likhta hai. */
    private fun drawStamp(src: Bitmap, lat: String, lng: String, time: Date): Bitmap {
        val bmp = if (src.isMutable) src else (src.copy(Bitmap.Config.ARGB_8888, true) ?: return src)
        if (bmp !== src) src.recycle()

        val la = lat.replace(',', '.').toDoubleOrNull()
        val lo = lng.replace(',', '.').toDoubleOrNull()
        val latLongText = if (la != null && lo != null)
            String.format(Locale.US, "Lat: %.6f   Long: %.6f", la, lo)
        else "Location not available"
        val dateText = "Date: " + SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(time)
        val lines = listOf(latLongText, dateText)

        val ts = bmp.width / 30f
        val pad = ts * 0.5f
        val lineH = ts * 1.3f
        val boxH = pad * 2 + lineH * lines.size

        val canvas = Canvas(bmp)
        canvas.drawRect(
            0f, bmp.height - boxH, bmp.width.toFloat(), bmp.height.toFloat(),
            Paint().apply { color = Color.argb(150, 0, 0, 0) }
        )
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = ts
        }
        lines.forEachIndexed { i, line ->
            canvas.drawText(line, pad, bmp.height - boxH + pad + ts + i * lineH, textPaint)
        }
        return bmp
    }

    /** Bitmap ko JPEG me compress karta hai jab tak size maxBytes se kam na ho jaye. */
    private fun compressUnderLimit(source: Bitmap, maxBytes: Int = MAX_IMAGE_BYTES): ByteArray {
        var bitmap = source
        var quality = 90
        val bos = ByteArrayOutputStream()
        try {
            while (true) {
                bos.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
                if (bos.size() <= maxBytes) break

                if (quality > 50) {
                    quality -= 10                       // pehle quality kam karo
                } else {
                    // quality kaafi kam ho gayi, ab resolution 20% kam karo
                    val w = (bitmap.width * 0.8f).toInt()
                    val h = (bitmap.height * 0.8f).toInt()
                    if (w < 480 || h < 480) break       // isse chhota nahi karenge
                    val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
                    if (bitmap !== source) bitmap.recycle()
                    bitmap = scaled
                    quality = 80
                }
            }
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
        return bos.toByteArray()
    }

    private fun scaleToMaxSide(src: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxSide) return src
        val ratio = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(
            src, (src.width * ratio).toInt(), (src.height * ratio).toInt(), true
        )
    }

    /**
     * Bounds pehle, phir downsampled decode, taaki badi photo par OutOfMemoryError na aaye.
     */
    private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOptions)

            var inSampleSize = 1
            val height = boundsOptions.outHeight
            val width = boundsOptions.outWidth
            if (height > reqHeight || width > reqWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while ((halfHeight / inSampleSize) >= reqHeight &&
                    (halfWidth / inSampleSize) >= reqWidth
                ) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            BitmapFactory.decodeFile(path, decodeOptions)
        } catch (e: OutOfMemoryError) {
            Log.e("Camera", "decodeSampledBitmap: OOM decoding $path", e)
            null
        } catch (e: Exception) {
            Log.e("Camera", "decodeSampledBitmap: failed decoding $path", e)
            null
        }
    }

    @Throws(IOException::class)
    fun getRotateImage(photoPath: String?, bitmap: Bitmap): Bitmap? {
        val ei = ExifInterface(photoPath!!)
        val orientation = ei.getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED
        )
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateImage(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateImage(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateImage(bitmap, 270f)
            ExifInterface.ORIENTATION_NORMAL -> bitmap
            else -> bitmap
        }
    }

    private fun rotateImage(source: Bitmap, angle: Float): Bitmap? {
        val matrix = Matrix()
        matrix.postRotate(angle)
        return Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true
        )
    }
}

// ----------------------------------------------------------------------------------------
// Searchable + sorted dropdown (replacement for Spinner)
// ----------------------------------------------------------------------------------------

private val NaturalChunk = Regex("\\d+|\\D+")

/** "Block 2" < "Block 10", case-insensitive natural order. */
private fun naturalCompare(a: String, b: String): Int {
    val x = NaturalChunk.findAll(a.trim()).map { it.value }.toList()
    val y = NaturalChunk.findAll(b.trim()).map { it.value }.toList()
    for (i in 0 until minOf(x.size, y.size)) {
        val p = x[i]
        val q = y[i]
        val c = if (p[0].isDigit() && q[0].isDigit()) {
            val n1 = p.trimStart('0').ifEmpty { "0" }
            val n2 = q.trimStart('0').ifEmpty { "0" }
            if (n1.length != n2.length) n1.length - n2.length else n1.compareTo(n2)
        } else p.compareTo(q, ignoreCase = true)
        if (c != 0) return c
    }
    return x.size - y.size
}

@Composable
private fun DropdownField(
    label: String,
    placeholder: String,
    items: List<SpinnerItem>,
    selected: SpinnerItem?,
    onSelected: (SpinnerItem) -> Unit,
    modifier: Modifier = Modifier,
    sortAlphabetically: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected?.name ?: placeholder,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )
        // Transparent overlay so a tap anywhere on the field opens the dialog
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )
    }

    if (expanded) {
        SearchableSelectDialog(
            title = label,
            items = items,
            sortAlphabetically = sortAlphabetically,
            onSelected = onSelected,
            onDismiss = { expanded = false }
        )
    }
}

@Composable
private fun SearchableSelectDialog(
    title: String,
    items: List<SpinnerItem>,
    sortAlphabetically: Boolean,
    onSelected: (SpinnerItem) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val ordered = remember(items, sortAlphabetically) {
        if (sortAlphabetically) items.sortedWith { a, b -> naturalCompare(a.name, b.name) }
        else items
    }
    val filtered = remember(ordered, query) {
        val q = query.trim()
        if (q.isEmpty()) ordered else ordered.filter { it.name.contains(q, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search / खोजें") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                if (filtered.isEmpty()) {
                    Text(
                        text = "No results found",
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
                        items(filtered) { item ->
                            Text(
                                text = item.name,
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelected(item)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                            HorizontalDivider() // use Divider() on older Material3
                        }
                    }
                }
            }
        }
    }
}