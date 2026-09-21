package com.pci.dewee.ui.solar

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.exifinterface.media.ExifInterface
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.GPSTracker
import com.pci.dewee.utill.toast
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

    var fileName: String = ""
    var fileNameOld: String = ""
    private var mCurrentPhotoPath: String? = null
    var adarImageName = ""

    // ------------------------------------------------------------------------------------
    // onCreate
    // ------------------------------------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        // Edge to edge + transparent status bar with dark icons (same as the XML version)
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

        // ---- photo ----
        var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

        // Camera launcher (replaces startActivityForResult / onActivityResult)
        val cameraLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->
            if (success) {
                scope.launch {
                    val rotated = withContext(Dispatchers.IO) {
                        val path = mCurrentPhotoPath
                        val bitmap = BitmapFactory.decodeFile(path)
                        if (bitmap != null) getRotateImage(path, bitmap) else null
                    }
                    if (rotated != null) {
                        photoBitmap = rotated
                        adarImageName = fileName
                        previewBitmap = rotated          // opens preview dialog
                    } else {
                        Toast.makeText(
                            this@AddSoloarActivityCompose,
                            "Failed to load image",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        // ------------------------------------------------------------------------------
        // Initial loading (state / district / version / GPS / user label)
        // ------------------------------------------------------------------------------
        LaunchedEffect(Unit) {
            versionText = getVersion()

            // States (Spinner auto-selected first item in XML version)
            val states = repository.getAllStates().map {
                SpinnerItem(it.StateId_pk, it.StateName.toString())
            }
            stateItems = states
            selectedState = states.firstOrNull()

            // Districts
            districtItems = repository.getDistrictsByState().map {
                SpinnerItem(it.DistrictId_pk, it.DistrictName.toString())
            }

            // Label depends on user state
            val languageLabel = repository.getUser()
            linkedLabel = when (languageLabel?.StateId) {
                1 -> "Linked to OJAS/SHG? / क्या ओजस/एसएचजी से जुड़े हैं? *"
                14 -> "Linked to J-Wire/SHG? / क्या जे-वायर/एसएचजी से जुड़े हैं? *"
                else -> "Linked to SHG? / क्या एसएचजी से जुड़े हैं? *"
            }
        }

        // GPS + address
        LaunchedEffect(Unit) {
            val gpsTracker = GPSTracker(this@AddSoloarActivityCompose)
            if (gpsTracker.isGPSTrackingEnabled) {
                val latitude = gpsTracker.latitude
                val longitude = gpsTracker.longitude

                if (longitude != 0.0) { // Ensure valid GPS coordinates
                    val formatter = DecimalFormat("##.#######")
                    stringLatitude = formatter.format(latitude).toString()
                    stringLongituide = formatter.format(longitude).toString()
                    locationText = getFormattedAddress(
                        this@AddSoloarActivityCompose,
                        stringLatitude.toDouble(),
                        stringLongituide.toDouble()
                    )
                } else {
                    gpsTracker.enableLoc() // Prompt user to enable location if GPS data is invalid
                }
            } else {
                gpsTracker.enableLoc() // Prompt user to enable location if GPS is off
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
                    this,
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
                Toast.makeText(this, "Please select District", Toast.LENGTH_SHORT).show()
                isValid = false
            }
            if (selectedBlock == null) {
                Toast.makeText(this, "Please select Block", Toast.LENGTH_SHORT).show()
                isValid = false
            }
            if (mobile.isEmpty() || mobile.length != 10) {
                mobileError = "Enter valid 10-digit Mobile Number"
                isValid = false
            }
            if (linked == null) {
                Toast.makeText(this, "Please select if linked to OJAS/SHG", Toast.LENGTH_SHORT)
                    .show()
                isValid = false
            }
            if (adarImageName == "") {
                Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show()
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
                            .clickable {
                                val uri = prepareCameraUri()
                                if (uri != null) cameraLauncher.launch(uri)
                            },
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

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (validateFields()) {
                                    val dateFormat = SimpleDateFormat(
                                        "yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()
                                    )
                                    val currentDateTime = dateFormat.format(Date())
                                    val solarData = buildSolarData(
                                        form = currentForm(),
                                        otherTypeOfEnterprise = "",
                                        synDate = currentDateTime
                                    )
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            repository.insertSolarData(solarData)
                                        }
                                        Toast.makeText(
                                            this@AddSoloarActivityCompose,
                                            "Draft Saved Successfully! 🎯",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    }
                                }
                            }
                        ) { Text("Save as Draft") }
                    }
                }
            }
        }

        // ------------------------------------------------------------------------------
        // Image preview dialog (dialogPreviewImage)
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
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                saveCompressImageToSDCardNew(bmp, 50)
                                            }
                                            photoBitmap = bmp
                                            adarImageName = fileName
                                            previewBitmap = null
                                        } catch (e: Exception) {
                                            toast("Failed to capture image")
                                        }
                                    }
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
    /** Creates the target file and returns its FileProvider Uri (was takePicture1()). */
    private fun prepareCameraUri(): Uri? {
        val file = createFile()

        if (file == null || file.absolutePath.isNullOrEmpty()) {
            Log.e("Camera", "File creation failed.")
            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
            return null
        }

        fileNameOld = file.name
        fileName = file.name

        Log.d("Camera", "File path: ${file.absolutePath}")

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

        return File(storageDir, fileName).apply {
            mCurrentPhotoPath = absolutePath
        }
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
    // Image helpers
    // ------------------------------------------------------------------------------------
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

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap, quality: Int) {
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val file = File("$imagesDir/$fileName")
        if (file.exists()) {
            fileName = file.name
            Log.e("ffs", "saveCompressImageToSDCardNew createFile: $fileName")

            val bos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            val bitmapdata = bos.toByteArray()

            try {
                FileOutputStream(file).use { fos ->
                    fos.write(bitmapdata)
                    fos.flush()
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }
}

// ----------------------------------------------------------------------------------------
// Reusable dropdown (replacement for Spinner)
// ----------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(
    label: String,
    placeholder: String,
    items: List<SpinnerItem>,
    selected: SpinnerItem?,
    onSelected: (SpinnerItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected?.name ?: placeholder,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.name) },
                    onClick = {
                        onSelected(item)
                        expanded = false
                    }
                )
            }
        }
    }
}