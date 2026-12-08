package com.pci.dewee.ui.refral

import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

// ---- Colors taken from the XML ----
private val PageBackground = Color(0xFFF5F5F5)             // ScrollView background
private val TopBarPurple = Color(0xFF6A1B9A)                // TODO: set to your real R.color.purple_700 if different
private val FieldStroke = Color(0xFF6A1B9A)                 // boxStrokeColor
private val FieldErrorStroke = Color(0xFFFF0000)
private val LabelBlack = Color(0xFF000000)
private val BoxTextColor = Color(0xFF333333)

// "Save & Sync" button has android:visibility="gone" in the XML.
// Set this to true to show it again (the whole sync logic is still here).
private const val SHOW_SAVE_AND_SYNC = false

// Same as android:digits="abc...ABC... " used for Address and Owner Name
private val LettersSpace: (Char) -> Boolean = { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' }

/** Holder used by every dropdown (State / Enterprise type / District / Block). */
private data class SpinnerItem(val id: Int, val name: String)

class AddReffralFormCompose : AppCompatActivity() {

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private var editReferralData: AddRefferalSaveModel? = null
    private var uuid = ""

    /** Referral Date "yyyy-MM-dd" format me save hoti hai. */
    private val referralDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    // ------------------------------------------------------------------------------------
    // onCreate
    // ------------------------------------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        // Edge-to-edge, transparent status bar with dark icons (same as the XML version)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true

        @Suppress("DEPRECATION")
        editReferralData = if (intent.hasExtra("referralData")) {
            intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        } else {
            null
        }

        // Keep the same uuid across rotation; reuse the saved one when editing
        uuid = savedInstanceState?.getString("uuid")
            ?: editReferralData?.uuid
                    ?: UUID.randomUUID().toString()

        setContent {
            MaterialTheme {
                ReferralScreen()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("uuid", uuid)
    }

    // ------------------------------------------------------------------------------------
    // Referral Date helpers (max 7 din peeche tak, future nahi)
    // ------------------------------------------------------------------------------------
    /** Sabse purani allowed date: aaj se 7 din pehle, din ki shuruaat. */
    private fun minReferralDateMillis(): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -MAX_BACKDATE_DAYS)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun showReferralDatePicker(current: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        try {
            if (current.isNotEmpty()) referralDateFormat.parse(current)?.let { cal.time = it }
        } catch (_: Exception) {
        }
        DatePickerDialog(
            this,
            { _, y, m, d -> onPicked("%04d-%02d-%02d".format(Locale.US, y, m + 1, d)) },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = minReferralDateMillis()
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    // ------------------------------------------------------------------------------------
    // Compose UI
    // ------------------------------------------------------------------------------------
    @Composable
    private fun ReferralScreen() {
        val context = this
        val scope = rememberCoroutineScope()
        val edit = editReferralData

        // ---- dropdown data ----
        var stateItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedState by remember { mutableStateOf<SpinnerItem?>(null) }
        var typeItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedType by remember { mutableStateOf<SpinnerItem?>(null) }
        var districtItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedDistrict by remember { mutableStateOf<SpinnerItem?>(null) }
        var blockItems by remember { mutableStateOf(emptyList<SpinnerItem>()) }
        var selectedBlock by remember { mutableStateOf<SpinnerItem?>(null) }

        // Block id to pre-select (edit mode) once the blocks of the district are loaded
        var pendingEditBlockId by remember { mutableStateOf(edit?.BlockId) }

        // ---- form fields (prefilled in edit mode) ----
        // Naya referral: default aaj ki date. Edit: purani date (purane records me khali ho sakti hai).
        var referralDate by rememberSaveable {
            mutableStateOf(
                if (edit != null) edit.ReferralDate.orEmpty()
                else referralDateFormat.format(Date())
            )
        }
        var ownerName by rememberSaveable { mutableStateOf(edit?.NameofOwner ?: "") }
        var address by rememberSaveable { mutableStateOf(edit?.Address ?: "") }
        var mobile by rememberSaveable { mutableStateOf(edit?.PrimaryMobileNo ?: "") }
        var versionText by remember { mutableStateOf("") }

        // ---- field errors ----
        var referralDateError by remember { mutableStateOf<String?>(null) }
        var ownerError by remember { mutableStateOf<String?>(null) }
        var addressError by remember { mutableStateOf<String?>(null) }
        var mobileError by remember { mutableStateOf<String?>(null) }

        var isUploading by remember { mutableStateOf(false) }

        // ------------------------------------------------------------------------------
        // Initial loading: version, states, enterprise types, districts
        // ------------------------------------------------------------------------------
        LaunchedEffect(Unit) {
            versionText = getVersion()

            val states = repository.getAllStates().map {
                SpinnerItem(it.StateId_pk, it.StateName.toString())
            }
            stateItems = states
            selectedState = states.firstOrNull() // spinner used to auto-select position 0

            val types = repository.getAllTypeOfEnterPrise().map {
                SpinnerItem(it.BusinessType_Id, it.BusinessTypeInEng.toString())
            }
            typeItems = types
            if (edit != null) {
                selectedType = types.firstOrNull { it.id == edit.TypeofEnterprise }
            }

            val districts = repository.getDistrictsByState().map {
                SpinnerItem(it.DistrictId_pk, it.DistrictName.toString())
            }
            districtItems = districts
            if (edit != null) {
                selectedDistrict = districts.firstOrNull { it.id == edit.DistrictId }
            }
        }

        // Blocks depend on the selected district
        LaunchedEffect(selectedDistrict?.id) {
            val districtId = selectedDistrict?.id
            if (districtId == null) {
                blockItems = emptyList()
                selectedBlock = null
            } else {
                val blocks = repository.getBlocksByDistrict(districtId).map {
                    SpinnerItem(it.BlockId_pk, it.BlockName)
                }
                blockItems = blocks
                val pending = pendingEditBlockId
                selectedBlock = if (pending != null) blocks.firstOrNull { it.id == pending } else null
                pendingEditBlockId = null
            }
        }

        // ------------------------------------------------------------------------------
        // Validation (same rules as validateForm())
        // ------------------------------------------------------------------------------
        fun validateForm(): Boolean {
            var isValid = true

            // Referral Date: required + max 7 din peeche tak (save ke samay check)
            if (referralDate.isEmpty()) {
                referralDateError = "Please select Referral Date"
                Toast.makeText(context, "Please select Referral Date", Toast.LENGTH_SHORT).show()
                isValid = false
            } else {
                // Edit me date na badli ho to purani date (7 din se purani ho tab bhi) chalegi
                val unchanged = edit?.ReferralDate == referralDate
                val picked = try {
                    referralDateFormat.parse(referralDate)?.time
                } catch (e: Exception) {
                    null
                }
                val outOfRange = picked == null ||
                        picked > System.currentTimeMillis() ||
                        (!unchanged && picked < minReferralDateMillis())
                if (outOfRange) {
                    val msg = "Referral Date aaj se maximum $MAX_BACKDATE_DAYS din purani ho sakti hai"
                    referralDateError = msg
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    isValid = false
                } else referralDateError = null
            }

            if (ownerName.trim().isEmpty()) {
                ownerError = "Please enter Owner Name"
                isValid = false
            } else ownerError = null

            if (selectedType == null) {
                Toast.makeText(context, "Please select Type of Enterprise", Toast.LENGTH_SHORT).show()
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

            if (address.trim().isEmpty()) {
                addressError = "Please enter Full Address"
                Toast.makeText(context, "Please enter Full Address", Toast.LENGTH_SHORT).show()
                isValid = false
            } else addressError = null

            val mob = mobile.trim()
            if (mob.isEmpty()) {
                mobileError = "Please enter Mobile Number"
                Toast.makeText(context, "Please enter Mobile Number", Toast.LENGTH_SHORT).show()
                isValid = false
            } else if (mob.length != 10) {
                mobileError = "Enter valid 10-digit Mobile Number"
                Toast.makeText(context, "Enter valid 10-digit Mobile Number", Toast.LENGTH_SHORT).show()
                isValid = false
            } else mobileError = null

            return isValid
        }

        fun buildReferral(): AddRefferalSaveModel {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            return AddRefferalSaveModel(
                StateId = selectedState?.id ?: 0,
                Address = address,
                BlockId = selectedBlock?.id ?: 0,
                CreatedBy = Prefs.getString("userId"),
                DistrictId = selectedDistrict?.id ?: 0,
                IsBeneficiaryProcessed = true,
                IsMobile = true,
                NameofOwner = ownerName,
                PrimaryMobileNo = mobile,
                SynDate = dateFormat.format(Date()),
                TypeofEnterprise = selectedType?.id ?: 0,
                Version = getVersionReturn(),
                uuid = uuid,
                isExported = 0,
                ReferralId = 0,
                ReferralDate = referralDate
            )
        }

        // ---- Save As Draft (local only) ----
        fun onSave() {
            if (!validateForm()) return
            val referralData = buildReferral()
            scope.launch {
                withContext(Dispatchers.IO) { repository.saveReffralLocalData(referralData) }
                Toast.makeText(context, "Data saved successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        // ---- Save & Sync (local save, then upload) ----
        fun onSaveAndSync() {
            if (!validateForm()) return
            val referralData = buildReferral()
            scope.launch {
                withContext(Dispatchers.IO) { repository.saveReffralLocalData(referralData) }

                if (!NetworkUtils.isNetworkAvailable(context)) {
                    Toast.makeText(context, "You don't have internet connection", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                isUploading = true
                try {
                    val dataResponse = withContext(Dispatchers.IO) {
                        RetrofitClient.instance.uploadReffralData("Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",referralData).execute()
                    }

                    if (dataResponse.isSuccessful) {
                        val responseBody = dataResponse.body()
                        if (responseBody != null && responseBody.success) {
                            referralData.ReferralId = responseBody.ReferralId_pk
                            withContext(Dispatchers.IO) {
                                repository.saveReffralLocalData(referralData)
                            }
                            Toast.makeText(context, responseBody.message, Toast.LENGTH_SHORT).show()
                            withContext(Dispatchers.IO) {
                                repository.updateIsExportedReffralData(referralData.uuid, 1)
                            }
                            Toast.makeText(context, "Data uploaded successfully!", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            if (responseBody != null) {
                                Toast.makeText(context, responseBody.message, Toast.LENGTH_SHORT).show()
                            }
                            isUploading = false
                        }
                    } else {
                        Toast.makeText(context, "Failed to upload data", Toast.LENGTH_SHORT).show()
                        isUploading = false
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    isUploading = false
                }
            }
        }

        // ------------------------------------------------------------------------------
        // UI  (matches activity_form_reffral.xml)
        // ------------------------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBackground)
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 10.dp)
        ) {
            // ---- Top bar (50dp, purple) ----
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(TopBarPurple)
            ) {
                IconButton(
                    onClick = { finish() },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(5.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Referral Entry Form",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 58.dp) // centred in the space right of the back button
                )
                Text(
                    text = versionText,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                )
            }

            // ---- Form body (margin 10dp) ----
            Column(modifier = Modifier.padding(10.dp)) {

                // NEW: Referral Date (max 7 din peeche tak)
                DateField(
                    label = "Referral Date / रेफरल की तारीख *",
                    value = referralDate,
                    error = referralDateError,
                    onClick = {
                        showReferralDatePicker(referralDate) {
                            referralDate = it
                            referralDateError = null
                        }
                    }
                )

                Label(" राज्य / STATE *")
                SpinnerStyleBox(
                    selectedLabel = selectedState?.name ?: "",
                    items = stateItems,
                    enabled = false, // android:enabled="false"
                    onSelected = { selectedState = it }
                )

                Label(" जनपद / DISTRICT *")
                SpinnerStyleBox(
                    selectedLabel = selectedDistrict?.name ?: "Select District",
                    items = districtItems,
                    onSelected = {
                        if (it.id != selectedDistrict?.id) selectedDistrict = it // triggers block reload
                    }
                )

                Label("ब्लॉक / Block *")
                SpinnerStyleBox(
                    selectedLabel = selectedBlock?.name ?: "Select Block",
                    items = blockItems,
                    onSelected = { selectedBlock = it }
                )

                // Address (etVillage) - letters and space only
                PurpleTextField(
                    label = " Address / पता *",
                    value = address,
                    error = addressError,
                    allowedChars = LettersSpace,
                    onValueChange = {
                        address = it
                        addressError = null
                    }
                )

                // Owner name (et_owner_name) - letters and space only
                PurpleTextField(
                    label = "Name of Owner / मालिक का नाम",
                    value = ownerName,
                    error = ownerError,
                    allowedChars = LettersSpace,
                    onValueChange = {
                        ownerName = it
                        ownerError = null
                    }
                )

                Label("Type of Enterprise / उद्यम का प्रकार *")
                SpinnerStyleBox(
                    selectedLabel = selectedType?.name ?: "Select Type Of Enterprise",
                    items = typeItems,
                    onSelected = { selectedType = it }
                )

                // Primary mobile (et_mobile_number) - phone, maxLength 10
                PurpleTextField(
                    label = "Primary Mobile Number / मुख्य मोबाइल नंबर",
                    value = mobile,
                    error = mobileError,
                    keyboardType = KeyboardType.Phone,
                    maxLength = 10,
                    onValueChange = {
                        mobile = it
                        mobileError = null
                    }
                )
            }

            // ---- Buttons (margin 16dp, each margin 5dp, corner 8dp) ----
            Row(modifier = Modifier.padding(16.dp)) {
                Button(
                    onClick = { onSave() },
                    enabled = !isUploading,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FieldStroke,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(5.dp)
                ) { Text("Save As Draft") }

                if (SHOW_SAVE_AND_SYNC) {
                    Button(
                        onClick = { onSaveAndSync() },
                        enabled = !isUploading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FieldStroke,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(5.dp)
                    ) { Text("Save & Sync") }
                }
            }
        }

        // Upload progress dialog (replaces ProgressDialog)
        if (isUploading) {
            Dialog(
                onDismissRequest = { },
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                )
            ) {
                Surface(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.padding(horizontal = 8.dp))
                        Text("Uploading data, please wait...")
                    }
                }
            }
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

    private companion object {
        const val MAX_BACKDATE_DAYS = 7
    }
}

// ----------------------------------------------------------------------------------------
// Reusable UI pieces
// ----------------------------------------------------------------------------------------

/** TextView label above a spinner (18sp, black, margin 5dp). */
@Composable
private fun Label(text: String) {
    Text(text, color = LabelBlack, fontSize = 18.sp, modifier = Modifier.padding(5.dp))
}

/** Read-only date field: tap karne par date picker khulta hai. */
@Composable
private fun DateField(
    label: String,
    value: String,
    error: String?,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) onClick()
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = { },
        readOnly = true,
        label = { Text(label) },
        isError = error != null,
        supportingText = { error?.let { Text(it, color = FieldErrorStroke) } },
        singleLine = true,
        trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, tint = FieldStroke) },
        interactionSource = interactionSource,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FieldStroke,
            unfocusedBorderColor = FieldStroke.copy(alpha = 0.6f),
            errorBorderColor = FieldErrorStroke,
            focusedLabelColor = FieldStroke,
            cursorColor = FieldStroke
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp)
    )
}

/** TextInputLayout equivalent: purple outlined field, margin 5dp, inline error. */
@Composable
private fun PurpleTextField(
    label: String,
    value: String,
    error: String?,
    keyboardType: KeyboardType = KeyboardType.Text,
    maxLength: Int? = null,
    allowedChars: ((Char) -> Boolean)? = null,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            var filtered = input
            if (allowedChars != null) filtered = filtered.filter(allowedChars)
            if (maxLength != null) filtered = filtered.take(maxLength)
            onValueChange(filtered)
        },
        label = { Text(label) },
        isError = error != null,
        supportingText = { error?.let { Text(it, color = FieldErrorStroke) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FieldStroke,
            unfocusedBorderColor = FieldStroke.copy(alpha = 0.6f),
            errorBorderColor = FieldErrorStroke,
            focusedLabelColor = FieldStroke,
            cursorColor = FieldStroke
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp)
    )
}

/** Spinner replacement: 50dp box, tap opens a searchable, sorted dialog. */
@Composable
private fun SpinnerStyleBox(
    selectedLabel: String,
    items: List<SpinnerItem>,
    enabled: Boolean = true,
    sortAlphabetically: Boolean = true,
    onSelected: (SpinnerItem) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (enabled) Color.White else Color(0xFFEEEEEE))
            .border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(4.dp))
            .then(if (enabled) Modifier.clickable { expanded = true } else Modifier)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = selectedLabel,
            color = BoxTextColor,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (enabled) {
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = BoxTextColor)
        }
    }

    if (enabled && expanded) {
        SearchableSelectDialog(
            items = items,
            sortAlphabetically = sortAlphabetically,
            onSelected = onSelected,
            onDismiss = { expanded = false }
        )
    }
}

// ---------------------------------------------------------------------------------------
// Searchable + sorted selection dialog
// ---------------------------------------------------------------------------------------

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
private fun SearchableSelectDialog(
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
        Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
            Column(modifier = Modifier.padding(12.dp)) {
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FieldStroke,
                        unfocusedBorderColor = FieldStroke.copy(alpha = 0.6f),
                        cursorColor = FieldStroke
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                if (filtered.isEmpty()) {
                    Text(
                        text = "No results found",
                        color = BoxTextColor,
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
                                color = BoxTextColor,
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelected(item)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                            HorizontalDivider(color = Color(0xFFEEEEEE)) // use Divider(...) on older Material3
                        }
                    }
                }
            }
        }
    }
}