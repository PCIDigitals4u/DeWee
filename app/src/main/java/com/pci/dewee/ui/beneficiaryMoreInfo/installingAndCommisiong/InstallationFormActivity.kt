package com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DatePickerDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
import android.media.ExifInterface
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.pci.dewee.R
import com.pci.dewee.databinding.LayoutInstallationInfoBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class InstallationFormActivity : AppCompatActivity() {
    var beneficiaryuuid = ""
    var uuid = ""

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: LayoutInstallationInfoBinding
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = LayoutInstallationInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true


        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding.backB.setOnClickListener {
            finish()
        }
        val intent = intent
        beneficiaryuuid = intent.getStringExtra("beneficiaryId") as String
        uuid = UUID.randomUUID().toString()
        setupDatePickers()
        setupDynamicFieldVisibility()
        setupWarrantyFieldTriggers()
        binding.saveButton.setOnClickListener {
            if (validateForm()) {
                saveFormData()
            }
        }
        binding.generateFieldsBtn.setOnClickListener {
            val number = binding.numberInput.text.toString().toIntOrNull()
            if (number == null || number <= 0) {
                Toast.makeText(this, "Please enter a valid number", Toast.LENGTH_SHORT).show()
            } else {
                addDynamicFields(number)
            }
        }
        binding.saveandsyncButton.setOnClickListener {
            if (validateForm()) {
                val dynamicNames = getDynamicFieldValues()
                val form = InstalltionEntity(
                    uuid = uuid,
                    installationDate = binding.editInstallationDate.text.toString(),
                    vendorName = binding.editVendorName.text?.toString(),
                    commissioningDate = binding.editCommissioningDate.text.toString(),
                    trainingDate = binding.editTrainingDate.text.toString(),
                    ghgEmission = binding.editGHGEmission.text.toString(),
                    womenCount = binding.editWomenCount.text.toString(),
                    inverterName = binding.editInverterName.text?.toString(),
                    inverterWarranty = binding.editInverterWarranty.text?.toString(),
                    batteryName = binding.editBatteryName.text?.toString(),
                    batteryWarranty = binding.editBatteryWarranty.text?.toString(),
                    solarName = binding.editSolarName.text?.toString(),
                    solarWarranty = binding.editSolarWarranty.text?.toString(),
                    vfbMotorName = binding.editvfgmotorName.text?.toString(),
                    vfbWarranty = binding.editvfbWarranty.text?.toString(),
                    maintenanceDue = binding.editMaintenanceDue.text.toString(),
                    customerContact = binding.editCustomerContact.text.toString(),
                    handoverDate = binding.editHandoverDate.text.toString(),
                    recordDate = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                    ).format(Date()),
                    isExported = 0,
                    beneficiaryID = beneficiaryuuid,
                    enterpriseImagePath = adarImageName,
                    NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
                    NameofWomenEntrepreneurs = dynamicNames
                )

                lifecycleScope.launch {
                    repository.insertInstallment(form)
                    val uploadJson = createInstallationJsonOrNull(form)
                    Log.d("UploadJSON", uploadJson.toString())
                    if (NetworkUtils.isNetworkAvailable(this@InstallationFormActivity)) {
                        try {
                            DialogUtilNew.displayProgress(
                                this@InstallationFormActivity, "Please wait, Data is uploading..."
                            )

                            val response = repository.uploadInstallmentData(uploadJson!!)

                            if (response.data != null && response.data.success) {
                                withContext(Dispatchers.IO) {
                                    repository.updateIsExportedInstallmentData(form.uuid, 1)
                                }
                                DialogUtilNew.stopProgressDisplayNew(
                                    this@InstallationFormActivity, ""
                                )
                                toast(response.data.message)
                                finish()
                            } else {
                                toast(response.data?.message ?: "Upload failed.")
                                DialogUtilNew.stopProgressDisplay()
                            }

                        } catch (e: ApiException) {
                            toast(e.message ?: "API Error")
                            DialogUtilNew.stopProgressDisplay()
                        } catch (e: NoInternetException) {
                            toast(e.message ?: "No internet")
                            DialogUtilNew.stopProgressDisplay()
                        } catch (e: Exception) {
                            toast("Error in calling upload data")
                            DialogUtilNew.stopProgressDisplay()
                        }
                    } else {
                        Toast.makeText(
                            this@InstallationFormActivity,
                            "You don't have internet connection, data saved locally.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

            }

        }
        lifecycleScope.launch {
            val formData = repository.getAllInstallnmentData(beneficiaryuuid)
            if (formData != null) {
                populateForm(formData)

//                adarImageName =fetchImageFromSDCard(formData.EnterpriseImagePath)


                if (formData.isExported == 1) {
                    disableAllInstallationForm() // Optional - to disable form
                } else {
                    if (formData.enterpriseImagePath != "") {
                        adarImageName = formData.enterpriseImagePath
                        binding.imvGeoTagDisplay.setImageBitmap(fetchImageBase64(formData.enterpriseImagePath))
                    }
                }
            }
        }
        getVersion()
        binding.imvGeoTagDisplay.setOnClickListener {
            takePicture1(0)
        }
    }

    private fun takePicture1(imageNumber: Int) {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val file = createFile()
        fileNameOld = file.name
        fileName = file.name
        Log.e("", "takePicture1 fileName: $fileName")
        Log.e("", "takePicture1 fileNameOld: $fileNameOld")
        val uri = FileProvider.getUriForFile(
            this@InstallationFormActivity, "${this.packageName}.fileprovider", file
        )
        when (imageNumber) {
            CAMERA_REQUEST_CODE -> {
                intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
                startActivityForResult(intent, CAMERA_REQUEST_CODE)
            }


        }
    }

    var fileName: String = ""
    var fileNameOld: String = ""
    private var mCurrentPhotoPath: String? = null

    @Throws(IOException::class)
    private fun createFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        fileName = "IMG_FE_${timeStamp}.JPG"
        fileNameOld = "IMG_FE_${timeStamp}.JPG"
        Log.e("", "createFile fileName: $fileName")
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "IMG_FE_${timeStamp}_", /* prefix */
            ".JPG", /* suffix */
            storageDir /* directory */
        ).apply {
            // Save a file: path for use with ACTION_VIEW intents
            mCurrentPhotoPath = absolutePath
        }

    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val versionString = pInfo.versionName
            binding.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }


    private fun setupWarrantyFieldTriggers() {
        binding.editInverterName.addTextChangedListener {
            binding.layoutInverterWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }

        binding.editBatteryName.addTextChangedListener {
            binding.layoutBatteryWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }

        binding.editSolarName.addTextChangedListener {
            binding.layoutSolarWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }
        binding.editvfgmotorName.addTextChangedListener {
            binding.layoutvfbWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }
    }

    private fun setupDatePickers() {
        binding.editInstallationDate.setOnClickListener {
            showDatePicker { date ->
                binding.editInstallationDate.setText(date)
                binding.layoutVendorName.visibility = View.VISIBLE
            }
        }

        binding.editCommissioningDate.setOnClickListener {
            showDatePicker { date -> binding.editCommissioningDate.setText(date) }
        }

        binding.editTrainingDate.setOnClickListener {
            showDatePicker { date -> binding.editTrainingDate.setText(date) }
        }

        binding.editHandoverDate.setOnClickListener {
            showDatePicker { date -> binding.editHandoverDate.setText(date) }
        }
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, y, m, d ->
            val selectedDate = Calendar.getInstance().apply { set(y, m, d) }
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            onDateSelected(sdf.format(selectedDate.time))
        }, year, month, day).show()
    }

    private fun setupDynamicFieldVisibility() {
        // Show Vendor Name when Installation Date is filled
        binding.editInstallationDate.doAfterTextChanged {
            binding.layoutVendorName.isVisible = !it.isNullOrBlank()
        }

    }

    private fun validateForm(): Boolean {
        if (binding.editInstallationDate.text.isNullOrBlank()) {
            toast("Please select Date of Installation")
            return false
        }

        if (binding.editVendorName.text.isNullOrBlank()) {
            toast("Please enter Vendor Name")
            return false
        }

        if (binding.editCommissioningDate.text.isNullOrBlank()) {
            toast("Please select Date of Commissioning")
            return false
        }

        if (binding.editTrainingDate.text.isNullOrBlank()) {
            toast("Please select Date of Training")
            return false
        }

        if (binding.editGHGEmission.text.isNullOrBlank()) {
            toast("Please enter GHG Emission Offset")
            return false
        }

        if (binding.editWomenCount.text.isNullOrBlank()) {
            toast("Please enter number of SHG women benefitted")
            return false
        }

        if (binding.editMaintenanceDue.text.isNullOrBlank()) {
            toast("Please enter Annual Maintenance Due")
            return false
        }

        if (binding.editCustomerContact.text.isNullOrBlank()) {
            toast("Please enter Customer Service Contact")
            return false
        }

        if (binding.editHandoverDate.text.isNullOrBlank()) {
            toast("Please select Handover Form Completion Date")
            return false
        }

        if (adarImageName.isBlank()) {
            Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show()
            return false
        }

        // ✅ Validate dynamic fields based on women count
        val expectedCount = binding.numberInput.text.toString().trim().toIntOrNull()
        if (expectedCount == null || expectedCount <= 0) {
            toast("Please enter a valid number of  women entrepreneurs")
            return false
        }

        val dynamicContainer = binding.dynamicFieldsContainer
        var actualCount = 0
        for (i in 1..expectedCount) {
            val editText = dynamicContainer.findViewWithTag<TextInputEditText>("dynamicEditText$i")
            val inputLayout = editText?.parent?.parent as? TextInputLayout

            val text = editText?.text?.toString()?.trim() ?: ""

            if (text.isEmpty()) {
                inputLayout?.error = "Please enter name $i"
            } else {
                inputLayout?.error = null
                actualCount++
            }
        }

        if (actualCount != expectedCount) {
            toast("Please enter exactly $expectedCount names of SHG women")
            return false
        }

        return true
    }


    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun saveFormData() {
        val dynamicNames = getDynamicFieldValues()
        val form = InstalltionEntity(
            uuid = uuid,
            installationDate = binding.editInstallationDate.text.toString(),
            vendorName = binding.editVendorName.text?.toString(),
            commissioningDate = binding.editCommissioningDate.text.toString(),
            trainingDate = binding.editTrainingDate.text.toString(),
            ghgEmission = binding.editGHGEmission.text.toString(),
            womenCount = binding.editWomenCount.text.toString(),
            inverterName = binding.editInverterName.text?.toString(),
            inverterWarranty = binding.editInverterWarranty.text?.toString(),
            batteryName = binding.editBatteryName.text?.toString(),
            batteryWarranty = binding.editBatteryWarranty.text?.toString(),
            solarName = binding.editSolarName.text?.toString(),
            solarWarranty = binding.editSolarWarranty.text?.toString(),
            vfbMotorName = binding.editvfgmotorName.text?.toString(),
            vfbWarranty = binding.editvfbWarranty.text?.toString(),
            maintenanceDue = binding.editMaintenanceDue.text.toString(),
            customerContact = binding.editCustomerContact.text.toString(),
            handoverDate = binding.editHandoverDate.text.toString(),
            recordDate = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
            ).format(Date()),
            isExported = 0,
            beneficiaryID = beneficiaryuuid,
            enterpriseImagePath = adarImageName,
            NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
            NameofWomenEntrepreneurs = dynamicNames

        )

        // Save to DB
        Coroutines.main {
            repository.insertInstallment(form)
            toast("Form saved locally")
            finish()
        }
    }

    private fun populateForm(data: InstalltionEntity) {
        binding.editInstallationDate.setText(data.installationDate)
        binding.editVendorName.setText(data.vendorName)
        binding.editCommissioningDate.setText(data.commissioningDate)
        binding.editTrainingDate.setText(data.trainingDate)
        binding.editGHGEmission.setText(data.ghgEmission)
        binding.editWomenCount.setText(data.womenCount)
        binding.editInverterName.setText(data.inverterName)
        binding.editInverterWarranty.setText(data.inverterWarranty)
        binding.editBatteryName.setText(data.batteryName)
        binding.editBatteryWarranty.setText(data.batteryWarranty)
        binding.editSolarName.setText(data.solarName)
        binding.editSolarWarranty.setText(data.solarWarranty)
        binding.editvfgmotorName.setText(data.vfbMotorName)
        binding.editvfbWarranty.setText(data.vfbWarranty)
        binding.editMaintenanceDue.setText(data.maintenanceDue)
        binding.editCustomerContact.setText(data.customerContact)
        binding.editHandoverDate.setText(data.handoverDate)
        binding.numberInput.setText(data.NoofWomenEntrepreneurs.toString())
        populateDynamicFieldsFromData(data.NameofWomenEntrepreneurs)

        // Conditionally show hidden fields
        binding.layoutVendorName.visibility =
            if (!data.vendorName.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutInverterWarranty.visibility =
            if (!data.inverterWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutBatteryWarranty.visibility =
            if (!data.batteryWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutSolarWarranty.visibility =
            if (!data.solarWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutvfbWarranty.visibility =
            if (!data.vfbWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
    }

    private fun disableAllInstallationForm() {
        // Disable all views inside the layoutInstallationForm
        disableAllViews(binding.layoutInstallationForm)

        // Hide action buttons
        binding.saveButton.visibility = View.GONE
        binding.saveandsyncButton.visibility = View.GONE
    }

    // Recursively disable all views
    private fun disableAllViews(view: View) {
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                disableAllViews(view.getChildAt(i))
            }
        } else {
            view.isEnabled = false
            view.isFocusable = false
            view.isClickable = false
        }
    }


    private suspend fun createInstallationJsonOrNull(form: InstalltionEntity): JSONObject? {
        val isFormEmpty =
            form.vendorName.isNullOrBlank() && form.installationDate.isBlank() && form.commissioningDate!!.isBlank() && form.trainingDate!!.isBlank() && form.ghgEmission!!.isBlank() && form.womenCount!!.isBlank() && form.inverterName.isNullOrBlank() && form.inverterWarranty.isNullOrBlank() && // also used for WarrantyPeriodInstallation
                    form.batteryName.isNullOrBlank() && form.batteryWarranty.isNullOrBlank() && form.solarName.isNullOrBlank() && form.solarWarranty.isNullOrBlank() && form.vfbMotorName.isNullOrBlank() && form.vfbWarranty.isNullOrBlank() && form.maintenanceDue!!.isBlank() && form.customerContact!!.isBlank() && form.handoverDate!!.isBlank()

        if (isFormEmpty) {
            Toast.makeText(
                this, "Please fill at least one field before uploading.", Toast.LENGTH_SHORT
            ).show()
            return null
        }

        return JSONObject().apply {
            put("BeneficiaryId", form.beneficiaryID)
            put("NameofVendor", form.vendorName ?: JSONObject.NULL)
            put("DateofInstallation", form.installationDate)
            put("DateofCommissioning", form.commissioningDate)
            put("DateofTraining", form.trainingDate)
            put("GHGEmissionYearlyKgs", form.ghgEmission)
            put("Numberofwomenemployed", form.womenCount)

            put("AnnualMaintenanceDue", form.maintenanceDue)
            put("ServiceContact", form.customerContact)
            put("CompletionDate", form.handoverDate)
            put("uuid", form.uuid)
            put("SynDate", getCurrentTimestamp())
            put("IsMobile", 1)
            put("CreatedBy", Prefs.getString("userId"))
            put("InverterWarranty", form.inverterWarranty ?: JSONObject.NULL)
            put("InverterName", form.inverterName ?: JSONObject.NULL)
            put("BatteryName", form.batteryName ?: JSONObject.NULL)
            put("BatteryWarranty", form.batteryWarranty ?: JSONObject.NULL)
            put("SolarName", form.solarName ?: JSONObject.NULL)
            put("SolarWarranty", form.solarWarranty ?: JSONObject.NULL)
            put("VfbMotorName", form.vfbMotorName ?: JSONObject.NULL)
            put("VfbWarranty", form.vfbWarranty ?: JSONObject.NULL)
            put("Version", getVersionReturn())
            put("EnterpriseImagePath", fetchImageFromSDCard(form.enterpriseImagePath))
            put("NoofWomenEntrepreneurs", form.NoofWomenEntrepreneurs)
            put("NameofWomenEntrepreneurs", form.NameofWomenEntrepreneurs)
        }
    }

    private suspend fun fetchImageFromSDCard(imageName: String): String {
        var WorkPhotoBase64 = ""
        var imgFile: File? = null
        val imagesDir: File? =
            applicationContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")

        val compressedImageFile = Compressor.compress(applicationContext, imgFile) {
            quality(50)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            WorkPhotoBase64 = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)

        }
//        }
        return WorkPhotoBase64
    }

    private fun getCurrentTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
        return formatter.format(Date())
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

    var adarImageName = ""
    private val CAMERA_REQUEST_CODE = 0

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK) {
            val bitmap: Bitmap = BitmapFactory.decodeFile(mCurrentPhotoPath)
            val bb = getRotateImage(mCurrentPhotoPath, bitmap)
            dialogPreviewImage(bb!!, CAMERA_REQUEST_CODE)
        }
    }

    private fun fetchImageBase64(imageName: String): Bitmap {
        var bitmapm: Bitmap? = null
        var imgFile: File? = null
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")
        if (imgFile.exists()) {
            bitmapm = BitmapFactory.decodeFile(imgFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm?.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)

        }

        return bitmapm!!
    }

    @Throws(IOException::class)
    fun getRotateImage(photoPath: String?, bitmap: Bitmap): Bitmap? {
        val ei = ExifInterface(photoPath!!)
        val orientation = ei.getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED
        )
        var rotatedBitmap: Bitmap? = null
        rotatedBitmap = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateImage(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateImage(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateImage(bitmap, 270f)
            ExifInterface.ORIENTATION_NORMAL -> bitmap
            else -> bitmap
        }
        return rotatedBitmap
    }

    private fun rotateImage(source: Bitmap, angle: Float): Bitmap? {
        val matrix = Matrix()
        matrix.postRotate(angle)
        return Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true
        )
    }

    @SuppressLint("SetTextI18n")
    private fun dialogPreviewImage(bitmap: Bitmap, ids: Int) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCancelable(false)
        dialog.setContentView(R.layout.dialog_image_layout)
        dialog.window?.setBackgroundDrawable(ColorDrawable(0))
        dialog.window?.attributes?.windowAnimations = R.style.DialogAnimation
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val container: RelativeLayout = dialog.findViewById(R.id.container)
        val imageViewPre: ImageView = dialog.findViewById(R.id.imageViewPre)
        val cancelButton: AppCompatButton = dialog.findViewById(R.id.cancelButton)
        val confirmButton: AppCompatButton = dialog.findViewById(R.id.confirmButton)

        imageViewPre.setImageBitmap(bitmap)


        confirmButton.setOnClickListener {
//            toastShort("कृपया प्रतीक्षा करें...")
            val bitmapl = getScreenShotFromView(container)
            if (bitmapl != null) {
                // Current Site
                if (ids == CAMERA_REQUEST_CODE) {
                    binding?.imvGeoTagDisplay?.setImageBitmap(bitmapl)
                    saveCompressImageToSDCardNew(bitmapl, 50)
                    adarImageName = fileName

                    // Proposed Site
                }

                dialog.dismiss()
            } else {
                toast("Failed to capture image")
            }
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
        val window: Window = dialog.window!!
        window.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        window.setGravity(Gravity.CENTER)
    }

    private fun getScreenShotFromView(view: RelativeLayout): Bitmap? {
        var screenshot: Bitmap? = null
        try {
            val screenBtmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            screenshot = screenBtmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(screenshot)
            view.draw(canvas)
        } catch (e: Exception) {
            Log.e("", "Failed to capture screenshot because:" + e.message)
        }
        return screenshot
    }

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap, quality: Int) {

        var file: File? = null
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        file = File("$imagesDir/$fileName")
        if (file.exists()) {
            fileName = file.name
            Log.e("ffs", "saveCompressImageToSDCardNew createFile: $fileName")
            val uri = FileProvider.getUriForFile(
                this, "${this.packageName}.fileprovider", file
            )

            val bos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            val bitmapdata = bos.toByteArray()

            var fos: FileOutputStream? = null
            try {
                fos = FileOutputStream(file)
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
            }
            try {
                fos!!.write(bitmapdata)
                fos.flush()
                fos.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    private fun addDynamicFields(count: Int) {
        binding.dynamicFieldsContainer.removeAllViews() // clear old fields

        for (i in 1..count) {
            val textInputLayout = TextInputLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 8.dpToPx()
                }
                hint = "Enter Name $i"
            }

            val editText = TextInputEditText(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
                inputType = android.text.InputType.TYPE_CLASS_TEXT
                tag = "dynamicEditText$i"
            }

            textInputLayout.addView(editText)
            binding.dynamicFieldsContainer.addView(textInputLayout)
        }
    }

    // Extension to convert dp to pixels
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun getDynamicFieldValues(): String {
        val enteredNames = mutableListOf<String>()

        // Iterate over each child of the container
        for (i in 0 until binding.dynamicFieldsContainer.childCount) {
            val textInputLayout = binding.dynamicFieldsContainer.getChildAt(i) as? TextInputLayout
            val editText = textInputLayout?.editText
            val text = editText?.text?.toString()?.trim()

            if (!text.isNullOrEmpty()) {
                enteredNames.add(text)
            }
        }

        return enteredNames.joinToString(separator = ",")
    }
    private fun populateDynamicFieldsFromData(existingData: String) {
        // Split the comma-separated data into a list of names
        val names = existingData.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        // Clear any previous dynamic fields
        binding.dynamicFieldsContainer.removeAllViews()

        // Create one field per name and set its value
        for ((index, name) in names.withIndex()) {
            val textInputLayout = TextInputLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 8.dpToPx()
                }
                hint = "Enter Name ${index + 1}"
            }

            val editText = TextInputEditText(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                inputType = android.text.InputType.TYPE_CLASS_TEXT
                tag = "dynamicEditText${index + 1}"

                setText(name) // set existing name
            }

            textInputLayout.addView(editText)
            binding.dynamicFieldsContainer.addView(textInputLayout)
        }
    }

}


